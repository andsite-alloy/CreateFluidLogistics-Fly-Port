package com.yision.fluidlogistics;

import com.yision.fluidlogistics.client.AllPartialModels;
import com.yision.fluidlogistics.client.content.fluids.copperBucket.CopperBucketModel;
import com.yision.fluidlogistics.client.content.fluids.copperBucket.CopperBucketSpriteSource;
import com.yision.fluidlogistics.client.content.fluids.faucet.FaucetRenderer;
import com.yision.fluidlogistics.client.content.fluids.fluidPump.FluidPumpRenderer;
import com.yision.fluidlogistics.client.content.fluids.multiFluidTank.MultiFluidTankRenderer;
import com.yision.fluidlogistics.client.content.logistics.fluidPackager.FluidPackagerRenderer;
import com.yision.fluidlogistics.client.content.logistics.fluidPackager.repackager.FluidRepackagerRenderer;
import com.yision.fluidlogistics.client.content.processing.snowGolemFreezer.SnowGolemFreezerRenderer;
import com.yision.fluidlogistics.content.logistics.fluidPackager.FluidPackagerBlockEntity;
import com.yision.fluidlogistics.mixin.client.ItemModelsAccessor;
import com.yision.fluidlogistics.mixin.client.SpriteSourcesAccessor;
import com.yision.fluidlogistics.registry.AllBlockEntities;
import com.zurrtum.create.client.AllBlockEntityRenders;

import net.fabricmc.api.ClientModInitializer;

public class FluidLogisticsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// 强制触发 PartialModel 注册（须在模型烘焙前完成）
		AllPartialModels.register();

		// 注册自定义图集精灵源与物品模型类型（须在资源重载/模型烘焙前完成）
		SpriteSourcesAccessor.fluidlogistics$getMapper()
			.put(FluidLogistics.asResource("copper_bucket"), CopperBucketSpriteSource.CODEC);
		ItemModelsAccessor.fluidlogistics$getMapper()
			.put(FluidLogistics.asResource("copper_bucket"), CopperBucketModel.Unbaked.MAP_CODEC);

		AllBlockEntityRenders.render(AllBlockEntities.MULTI_FLUID_TANK, MultiFluidTankRenderer::new);
		AllBlockEntityRenders.render(AllBlockEntities.FLUID_PUMP, FluidPumpRenderer::new);
		AllBlockEntityRenders.render(AllBlockEntities.FAUCET, FaucetRenderer::new);
		AllBlockEntityRenders.render(AllBlockEntities.SNOW_GOLEM_FREEZER, SnowGolemFreezerRenderer::new);
		AllBlockEntityRenders.render(AllBlockEntities.FLUID_PACKAGER,
			FluidPackagerRenderer<FluidPackagerBlockEntity>::new);
		AllBlockEntityRenders.render(AllBlockEntities.FLUID_REPACKAGER, FluidRepackagerRenderer::new);
	}
}
