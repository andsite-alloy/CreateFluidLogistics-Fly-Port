package com.yision.fluidlogistics.client.content.fluids.fluidPump;

import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer.KineticRenderState;
import com.yision.fluidlogistics.content.fluids.fluidPump.FluidPumpBlock;
import com.yision.fluidlogistics.content.fluids.fluidPump.FluidPumpBlockEntity;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 流体泵的转轴渲染（对应原版 FluidPumpRenderer）。
 * 泵体由 blockstate 模型渲染，这里只渲染随转速旋转的传动轴。
 */
public class FluidPumpRenderer extends KineticBlockEntityRenderer<FluidPumpBlockEntity, KineticRenderState> {

	public FluidPumpRenderer(Context context) {
		super(context);
	}

	@Override
	protected BlockState getRenderedBlockState(FluidPumpBlockEntity be) {
		return shaft(FluidPumpBlock.getShaftAxis(be.getBlockState()));
	}
}
