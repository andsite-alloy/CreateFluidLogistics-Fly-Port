package com.yision.fluidlogistics.client.content.fluids.faucet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.yision.fluidlogistics.content.fluids.faucet.FaucetBlock;
import com.yision.fluidlogistics.content.fluids.faucet.FaucetBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * 基础水龙头的流体流渲染（对应原版 FaucetRenderer 的简化版）。
 * 打开且有待渲染流体时，在水龙头下方绘制一条流柱。
 */
public class FaucetRenderer implements BlockEntityRenderer<FaucetBlockEntity, FaucetRenderer.FaucetRenderState> {

	private static final float STREAM_MIN = 6f / 16f;
	private static final float STREAM_MAX = 10f / 16f;
	private static final float STREAM_TOP = 4f / 16f;
	private static final float STREAM_BOTTOM = -8f / 16f;

	protected final FluidStateModelSet fluidStateModelSet;

	public FaucetRenderer(Context context) {
		fluidStateModelSet = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
	}

	@Override
	public FaucetRenderState createRenderState() {
		return new FaucetRenderState();
	}

	@Override
	public void extractRenderState(FaucetBlockEntity be, FaucetRenderState state, float tickProgress, Vec3 cameraPos,
		@Nullable CrumblingOverlay crumblingOverlay) {
		if (!be.hasFluidToRender() || !be.getBlockState().getValue(FaucetBlock.OPEN))
			return;
		FluidStack fluidStack = be.getRenderingFluid();
		if (fluidStack.isEmpty())
			return;

		BlockEntityRenderState.extractBase(be, state, crumblingOverlay);
		state.lightCoords = be.getLevel() != null
			? LightCoordsUtil.getLightCoords(be.getLevel(), state.blockPos)
			: LightCoordsUtil.FULL_BRIGHT;

		BlockAndTintGetter renderWorld = be.getLevel() instanceof BlockAndTintGetter getter ? getter : null;

		state.fluid = FluidRenderHelper.extractFluidRenderState(
			renderWorld,
			state.blockPos,
			fluidStateModelSet,
			fluidStack.getFluid(),
			fluidStack.getComponentChanges(),
			STREAM_MIN,
			STREAM_BOTTOM,
			STREAM_MIN,
			STREAM_MAX,
			STREAM_TOP,
			STREAM_MAX,
			state.lightCoords,
			true,
			true
		);

		state.yRot = switch (be.getBlockState().getValue(FaucetBlock.FACING)) {
			case SOUTH -> 180f;
			case WEST -> 270f;
			case EAST -> 90f;
			default -> 0f;
		};
	}

	@Override
	public void submit(FaucetRenderState state, PoseStack matrices, SubmitNodeCollector queue,
		CameraRenderState cameraState) {
		if (state.fluid == null)
			return;
		matrices.pushPose();
		Pose pose = matrices.last();
		if (state.yRot != 0)
			pose.rotateAround(Axis.YP.rotationDegrees(state.yRot), 0.5f, 0f, 0.5f);
		state.fluid.submit(matrices, queue);
		matrices.popPose();
	}

	public static class FaucetRenderState extends BlockEntityRenderState {
		public @Nullable FluidRenderState fluid;
		public float yRot;
	}
}
