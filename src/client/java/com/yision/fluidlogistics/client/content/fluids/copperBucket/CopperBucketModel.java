package com.yision.fluidlogistics.client.content.fluids.copperBucket;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.yision.fluidlogistics.content.fluids.copperBucket.CopperBucketItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 铜桶的物品模型（对应原版 CopperBucketModel）。
 * 把铜桶（空桶 item/generated）的贴图在运行时替换为 {@link CopperBucketSpriteSource}
 * 生成的「铜桶 + 流体」精灵。MC 26.3 的物品模型已改为 ItemModel/ItemQuads 体系，
 * 因此用烘焙好的基础四边面 + 运行时贴图替换实现。
 */
public class CopperBucketModel implements ItemModel {

	private final List<BakedQuad> baseQuads;
	private final ModelRenderProperties properties;
	private final Supplier<Vector3fc[]> extents;
	private final Matrix4fc transformation;

	private CopperBucketModel(List<BakedQuad> baseQuads, ModelRenderProperties properties, Matrix4fc transformation) {
		this.baseQuads = baseQuads;
		this.properties = properties;
		this.transformation = transformation;
		Vector3fc[] extentsArray = CuboidItemModelWrapper.computeExtents(baseQuads);
		this.extents = () -> extentsArray;
	}

	@SuppressWarnings("deprecation")
	@Override
	public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver,
		ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
		List<BakedQuad> quads = baseQuads;
		Object identity = this;

		FluidStack fluid = CopperBucketItem.getFluid(stack);
		if (!fluid.isEmpty()) {
			Item bucketItem = fluid.getFluid().getBucket();
			if (bucketItem != Items.AIR && bucketItem != stack.getItem()) {
				Identifier bucketId = BuiltInRegistries.ITEM.getKey(bucketItem);
				TextureAtlas atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager()
					.getTexture(TextureAtlas.LOCATION_BLOCKS);
				TextureAtlasSprite replacement = atlas
					.getSprite(CopperBucketSpriteSource.generatedSprite(bucketId, 0));
				if (!replacement.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
					quads = swapSprites(baseQuads, replacement);
					identity = replacement;
				}
			}
		}

		LayerRenderState layer = output.newLayer();
		layer.setQuads(ItemQuads.split(quads));
		layer.setLocalTransform(transformation);
		layer.setExtents(extents);
		properties.applyToLayer(layer, displayContext);
		output.appendModelIdentityElement(identity);
	}

	private static List<BakedQuad> swapSprites(List<BakedQuad> quads, TextureAtlasSprite replacement) {
		List<BakedQuad> result = new ArrayList<>(quads.size());
		for (BakedQuad quad : quads) {
			result.add(swapSprite(quad, replacement));
		}
		return result;
	}

	private static BakedQuad swapSprite(BakedQuad quad, TextureAtlasSprite replacement) {
		TextureAtlasSprite original = quad.materialInfo().sprite();
		MaterialInfo info = quad.materialInfo();
		// 生成精灵位于方块图集（atlases/blocks.json），而基础贴图在物品图集，
		// 必须按替换后精灵的图集重算渲染类型，否则会用错误的 atlas sheet 采样导致贴图错乱。
		Material.Baked baked = new Material.Baked(replacement, replacement.transparency().hasTranslucent());
		MaterialInfo newInfo = MaterialInfo.of(baked, replacement.transparency(), info.tintIndex(),
			info.shadeDirectionOverride(), info.lightEmission());
		return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
			remapUV(quad.packedUV0(), original, replacement), remapUV(quad.packedUV1(), original, replacement),
			remapUV(quad.packedUV2(), original, replacement), remapUV(quad.packedUV3(), original, replacement),
			quad.direction(), newInfo);
	}

	private static long remapUV(long packedUV, TextureAtlasSprite original, TextureAtlasSprite replacement) {
		float u = UVPair.unpackU(packedUV);
		float v = UVPair.unpackV(packedUV);
		float su = (u - original.getU0()) / (original.getU1() - original.getU0());
		float sv = (v - original.getV0()) / (original.getV1() - original.getV0());
		return UVPair.pack(replacement.getU(su), replacement.getV(sv));
	}

	public record Unbaked(Identifier model) implements ItemModel.Unbaked {

		public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("model").forGetter(Unbaked::model)).apply(instance, Unbaked::new));

		@Override
		public void resolveDependencies(ResolvableModel.Resolver resolver) {
			resolver.markDependency(this.model);
		}

		@Override
		public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
			ModelBaker baker = context.blockModelBaker();
			ResolvedModel resolvedModel = baker.getModel(this.model);
			TextureSlots textureSlots = resolvedModel.getTopTextureSlots();
			QuadCollection quadCollection = resolvedModel.bakeTopGeometry(textureSlots, baker,
				BlockModelRotation.IDENTITY);
			ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, resolvedModel,
				textureSlots);
			return new CopperBucketModel(quadCollection.getAll(), properties, transformation);
		}

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}
	}
}
