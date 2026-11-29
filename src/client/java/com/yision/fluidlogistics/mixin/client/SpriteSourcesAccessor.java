package com.yision.fluidlogistics.mixin.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问 {@link SpriteSources} 私有的 ID_MAPPER，用于注册自定义图集精灵源。
 */
@Mixin(SpriteSources.class)
public interface SpriteSourcesAccessor {

	@Accessor("ID_MAPPER")
	static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpriteSource>> fluidlogistics$getMapper() {
		throw new UnsupportedOperationException();
	}
}
