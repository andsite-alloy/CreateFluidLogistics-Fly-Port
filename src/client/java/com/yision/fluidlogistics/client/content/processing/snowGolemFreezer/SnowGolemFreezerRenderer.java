package com.yision.fluidlogistics.client.content.processing.snowGolemFreezer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.zurrtum.create.catnip.math.AngleHelper;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.yision.fluidlogistics.client.AllPartialModels;
import com.yision.fluidlogistics.content.processing.snowGolemFreezer.SnowGolemFreezerBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * 雪傀儡冷冻机的方块实体渲染（对应原版 SnowGolemFreezerRenderer 的简化版）。
 * 渲染雪傀儡头部（惰性/常态/南瓜）与冷焰。原版继承 BlazeBurner 状态机，
 * 这里改用本移植简化后的 coolingLevel / pumpkinHead 状态。
 */
public class SnowGolemFreezerRenderer
	implements BlockEntityRenderer<SnowGolemFreezerBlockEntity, SnowGolemFreezerRenderer.FreezerRenderState> {

	public SnowGolemFreezerRenderer(Context context) {
	}

	@Override
	public FreezerRenderState createRenderState() {
		return new FreezerRenderState();
	}

	@Override
	public void extractRenderState(SnowGolemFreezerBlockEntity be, FreezerRenderState state, float tickProgress,
		Vec3 cameraPos, @Nullable CrumblingOverlay crumblingOverlay) {
		BlockEntityRenderState.extractBase(be, state, crumblingOverlay);

		Level level = be.getLevel();
		BlockState blockState = be.getBlockState();
		boolean cooling = be.isCooling();
		boolean pumpkin = be.hasPumpkinHead();
		boolean smallHead = !pumpkin && !cooling;

		CardinalLighting cardinalLighting = SmartBlockEntityRenderer.getCardinalLighting(level);

		PartialModel headModel = pumpkin ? AllPartialModels.SNOW_GOLEM_FREEZER_PUMPKIN
			: smallHead ? AllPartialModels.SNOW_GOLEM_FREEZER_INERT : AllPartialModels.SNOW_GOLEM_FREEZER_IDLE;
		state.head = CachedBuffers.partial(headModel, blockState)
			.cardinalLighting(cardinalLighting)
			.light(LightCoordsUtil.FULL_BRIGHT)
			.extractRenderState();

		// 朝玩家方向平滑转向（渲染状态对象在帧间复用，字段可平滑累积）
		float target = 0;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && !player.isInvisible()) {
			double dx = player.getX() - (be.getBlockPos().getX() + 0.5);
			double dz = player.getZ() - (be.getBlockPos().getZ() + 0.5);
			target = AngleHelper.deg(-Mth.atan2(dz, dx)) - 90;
		}
		state.headAngle = state.headAngle + Mth.wrapDegrees(target - state.headAngle) * 0.2f;

		float time = AnimationTickHolder.getRenderTime(level);
		float offset = Mth.sin((time / 16f) % Mth.TWO_PI) / (cooling ? 64 : 16);
		state.headY = offset;

		if (cooling && level != null && !level.getBlockState(be.getBlockPos().above()).isAir()) {
			state.flame = CachedBuffers.partial(AllPartialModels.SNOW_GOLEM_FREEZER_FLAME, blockState)
				.cardinalLighting(cardinalLighting)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.extractRenderState();
		}
	}

	@Override
	public void submit(FreezerRenderState state, PoseStack matrices, SubmitNodeCollector queue,
		CameraRenderState cameraState) {
		if (state.head == null)
			return;
		matrices.pushPose();
		Pose pose = matrices.last();
		if (state.headAngle != 0)
			pose.rotateAround(Axis.YP.rotation(AngleHelper.rad(state.headAngle)), 0.5f, 0.5f, 0.5f);
		if (state.flame != null)
			state.flame.submit(matrices, queue);
		pose.translate(0, state.headY, 0);
		state.head.submit(matrices, queue);
		matrices.popPose();
	}

	public static class FreezerRenderState extends BlockEntityRenderState {
		public @Nullable SuperByteBufferRenderState head;
		public @Nullable SuperByteBufferRenderState flame;
		public float headAngle;
		public float headY;
	}
}
