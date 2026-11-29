package com.yision.fluidlogistics.client.content.fluids.multiFluidTank;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.catnip.animation.LerpedFloat;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.yision.fluidlogistics.content.fluids.multiFluidTank.MultiFluidTankBlock;
import com.yision.fluidlogistics.content.fluids.multiFluidTank.MultiFluidTankBlockEntity;
import com.yision.fluidlogistics.content.fluids.multiFluidTank.SmartMultiFluidTank;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * 多流体储罐的流体层级渲染（对应原版 MultiFluidTankRenderer）。
 * 每个非空槽位按填充高度自下而上堆叠渲染一层流体。
 */
public class MultiFluidTankRenderer
	implements BlockEntityRenderer<MultiFluidTankBlockEntity, MultiFluidTankRenderer.TankRenderState> {

	protected final FluidStateModelSet fluidStateModelSet;

	public MultiFluidTankRenderer(Context context) {
		fluidStateModelSet = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
	}

	@Override
	public TankRenderState createRenderState() {
		return new TankRenderState();
	}

	@Override
	public boolean shouldRender(MultiFluidTankBlockEntity be, Vec3 cameraPosition) {
		return be.isController() && BlockEntityRenderer.super.shouldRender(be, cameraPosition);
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public void extractRenderState(MultiFluidTankBlockEntity be, TankRenderState state, float tickProgress,
		Vec3 cameraPos, @Nullable CrumblingOverlay crumblingOverlay) {
		if (be.getWindowStyle() == MultiFluidTankBlock.WindowStyle.NONE)
			return;
		if (be.getTankInventory().isEmpty())
			return;
		LerpedFloat[] fluidLevel = be.getFluidLevel();
		if (fluidLevel == null)
			return;

		BlockEntityRenderState.extractBase(be, state, crumblingOverlay);
		Level world = be.getLevel();
		state.lightCoords = world != null
			? net.minecraft.util.LightCoordsUtil.getLightCoords(world, state.blockPos)
			: net.minecraft.util.LightCoordsUtil.FULL_BRIGHT;

		float capHeight = 1 / 4f;
		float tankHullWidth = 1 / 16f + 1 / 128f;
		float minPuddleHeight = 1 / 16f;
		float totalHeight = be.getHeight() - 2 * capHeight - minPuddleHeight;

		SmartMultiFluidTank tank = be.getTankInventory();
		FluidStack[] fluidStacks = tank.getFluids();

		BlockAndTintGetter renderWorld = world instanceof BlockAndTintGetter getter ? getter : null;

		List<FluidLayer> layers = new ArrayList<>();
		float accHeight = 0;
		for (int i = 0; i < fluidStacks.length; i++) {
			FluidStack fluidStack = fluidStacks[i];
			if (fluidStack.isEmpty())
				continue;
			float level = fluidLevel[i].getValue(tickProgress);
			if (level < 1 / (512f * totalHeight))
				continue;
			float clampedLevel = Mth.clamp(level * totalHeight, 0, totalHeight);

			float xMin = tankHullWidth;
			float xMax = xMin + be.getWidth() - 2 * tankHullWidth;
			float yMin = totalHeight + capHeight + minPuddleHeight - clampedLevel;
			float yMax = yMin + clampedLevel;
			float zMin = tankHullWidth;
			float zMax = zMin + be.getWidth() - 2 * tankHullWidth;

			FluidRenderState fluid = FluidRenderHelper.extractFluidRenderState(
				renderWorld,
				state.blockPos,
				fluidStateModelSet,
				fluidStack.getFluid(),
				fluidStack.getComponentChanges(),
				xMin,
				yMin,
				zMin,
				xMax,
				yMax,
				zMax,
				state.lightCoords,
				false,
				true
			);
			layers.add(new FluidLayer(clampedLevel - totalHeight + accHeight, fluid));
			accHeight += clampedLevel;
		}

		state.layers = layers;
	}

	@Override
	public void submit(TankRenderState state, PoseStack matrices, SubmitNodeCollector queue,
		CameraRenderState cameraState) {
		for (FluidLayer layer : state.layers) {
			matrices.pushPose();
			matrices.translate(0, layer.translateY(), 0);
			layer.fluid().submit(matrices, queue);
			matrices.popPose();
		}
	}

	public static class TankRenderState extends BlockEntityRenderState {
		public List<FluidLayer> layers = List.of();
	}

	public record FluidLayer(float translateY, FluidRenderState fluid) {
	}
}
