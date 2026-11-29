package com.yision.fluidlogistics.client.content.logistics.fluidPackager.repackager;

import com.yision.fluidlogistics.client.AllPartialModels;
import com.yision.fluidlogistics.client.content.logistics.fluidPackager.FluidPackagerRenderer;
import com.yision.fluidlogistics.content.logistics.fluidPackager.repackager.FluidRepackagerBlockEntity;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;

/**
 * 流体解封器的方块实体渲染（对应原版 FluidRepackagerRenderer）。
 * 复用 FluidPackagerRenderer，仅把托盘模型换成 repackager 版本，且托盘不会中途隐藏。
 */
public class FluidRepackagerRenderer extends FluidPackagerRenderer<FluidRepackagerBlockEntity> {

	public FluidRepackagerRenderer(Context context) {
		super(context, AllPartialModels.FLUID_REPACKAGER_TRAY, false);
	}
}
