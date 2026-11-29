package com.yision.fluidlogistics.mixin.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问 {@link ItemModels} 私有的 ID_MAPPER，用于注册自定义物品模型类型。
 */
@Mixin(ItemModels.class)
public interface ItemModelsAccessor {

	@Accessor("ID_MAPPER")
	static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemModel.Unbaked>> fluidlogistics$getMapper() {
		throw new UnsupportedOperationException();
	}
}
