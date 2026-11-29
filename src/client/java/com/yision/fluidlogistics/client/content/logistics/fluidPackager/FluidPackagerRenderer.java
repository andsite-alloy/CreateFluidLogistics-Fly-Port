package com.yision.fluidlogistics.client.content.logistics.fluidPackager;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.Radians;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.logistics.packager.PackagerBlock;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.yision.fluidlogistics.client.AllPartialModels;
import com.yision.fluidlogistics.content.logistics.fluidPackager.FluidPackagerBlockEntity;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * 流体封装器/解封器的方块实体渲染（对应原版 FluidPackagerRenderer）。
 * 渲染舱口（开/关）与滑出的托盘，以及托盘上的包裹物品。
 */
public class FluidPackagerRenderer<T extends PackagerBlockEntity>
	implements BlockEntityRenderer<T, FluidPackagerRenderer.PackagerRenderState> {

	protected final ItemModelResolver itemModelManager;
	protected final PartialModel trayModel;
	protected final boolean hideTrayAfterHalfway;

	public FluidPackagerRenderer(Context context) {
		this(context, AllPartialModels.FLUID_PACKAGER_TRAY, true);
	}

	protected FluidPackagerRenderer(Context context, PartialModel trayModel, boolean hideTrayAfterHalfway) {
		this.itemModelManager = context.itemModelResolver();
		this.trayModel = trayModel;
		this.hideTrayAfterHalfway = hideTrayAfterHalfway;
	}

	@Override
	public PackagerRenderState createRenderState() {
		return new PackagerRenderState();
	}

	@Override
	public void extractRenderState(T be, PackagerRenderState state, float tickProgress, Vec3 cameraPos,
		@Nullable CrumblingOverlay crumblingOverlay) {
		Level level = be.getLevel();
		ItemStack renderedBox = be.getRenderedBox();
		float trayOffset = be.getTrayOffset(tickProgress);

		BlockEntityRenderState.extractBase(be, state, crumblingOverlay);
		state.lightCoords = level != null
			? LightCoordsUtil.getLightCoords(level, state.blockPos)
			: LightCoordsUtil.FULL_BRIGHT;
		BlockState blockState = be.getBlockState();

		Direction facing = be.getBlockState().getValue(PackagerBlock.FACING).getOpposite();
		CardinalLighting cardinalLighting = SmartBlockEntityRenderer.getCardinalLighting(level);

		state.hatchOffset = Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(0.49999f);
		state.hatchYRadians = Radians.horizontal(facing);
		state.hatchXRadians = Radians.vertical(facing);
		state.hatch = CachedBuffers.partial(getHatchModel(be), blockState)
			.cardinalLighting(cardinalLighting)
			.light(state.lightCoords)
			.extractRenderState();

		state.trayOffset = Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(trayOffset);
		state.trayYRot = facing.toYRot();
		if (!hideTrayAfterHalfway || trayOffset <= 0.5f) {
			state.tray = CachedBuffers.partial(trayModel, blockState)
				.cardinalLighting(cardinalLighting)
				.light(state.lightCoords)
				.extractRenderState();
		}

		if (renderedBox.isEmpty() || (hideTrayAfterHalfway && trayOffset > 0.5f))
			return;

		ItemStackRenderState item = state.item = new ItemStackRenderState();
		itemModelManager.appendItemLayers(item, renderedBox, ItemDisplayContext.FIXED, level, null, 0);
	}

	@Override
	public void submit(PackagerRenderState state, PoseStack matrices, SubmitNodeCollector queue,
		CameraRenderState cameraState) {
		if (state.hatch != null) {
			matrices.pushPose();
			Pose pose = matrices.last();
			Vec3 offset = state.hatchOffset;
			pose.translate((float) offset.x, (float) offset.y, (float) offset.z);
			if (state.hatchYRadians != 0)
				pose.rotateAround(Axis.YP.rotation(state.hatchYRadians), 0.5f, 0.5f, 0.5f);
			if (state.hatchXRadians != 0)
				pose.rotateAround(Axis.XP.rotation(state.hatchXRadians), 0.5f, 0.5f, 0.5f);
			state.hatch.submit(matrices, queue);
			matrices.popPose();

			if (state.tray != null) {
				matrices.pushPose();
				pose = matrices.last();
				offset = state.trayOffset;
				pose.translate((float) offset.x, (float) offset.y, (float) offset.z);
				if (state.trayYRot != 0)
					pose.rotateAround(Axis.YP.rotation(Mth.DEG_TO_RAD * state.trayYRot), 0.5f, 0.5f, 0.5f);
				state.tray.submit(matrices, queue);
				matrices.popPose();
			}
		}
		if (state.item != null) {
			Pose pose = matrices.last();
			Vec3 offset = state.trayOffset;
			pose.translate((float) offset.x, (float) offset.y, (float) offset.z);
			pose.translate(0.5f, 0.5f, 0.5f);
			if (state.trayYRot != 0)
				pose.rotate(Axis.YP, Mth.DEG_TO_RAD * state.trayYRot);
			pose.translate(0, 0.125f, 0);
			pose.scale(1.49f, 1.49f, 1.49f);
			state.item.submit(matrices, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		}
	}

	protected PartialModel getHatchModel(T be) {
		return isHatchOpen(be)
			? AllPartialModels.FLUID_PACKAGER_HATCH_OPEN
			: AllPartialModels.FLUID_PACKAGER_HATCH_CLOSED;
	}

	protected static boolean isHatchOpen(PackagerBlockEntity be) {
		return be.animationTicks > (be.animationInward ? 1 : 5)
			&& be.animationTicks < PackagerBlockEntity.CYCLE - (be.animationInward ? 5 : 1);
	}

	public static class PackagerRenderState extends BlockEntityRenderState {
		public @Nullable SuperByteBufferRenderState hatch;
		public Vec3 hatchOffset = Vec3.ZERO;
		public float hatchYRadians;
		public float hatchXRadians;
		public @Nullable SuperByteBufferRenderState tray;
		public Vec3 trayOffset = Vec3.ZERO;
		public float trayYRot;
		public @Nullable ItemStackRenderState item;
	}
}
