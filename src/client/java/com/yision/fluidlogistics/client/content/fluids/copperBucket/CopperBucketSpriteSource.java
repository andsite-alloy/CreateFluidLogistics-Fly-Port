package com.yision.fluidlogistics.client.content.fluids.copperBucket;

import java.io.IOException;
import java.io.Reader;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import com.yision.fluidlogistics.FluidLogistics;
import com.yision.fluidlogistics.registry.AllItems;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * 铜桶的图集精灵源（对应原版 CopperBucketSpriteSource）。
 * 遍历所有流体，为每个拥有桶物品的流体生成「铜桶 + 该流体」的合成精灵。
 * 由 assets/minecraft/atlases/blocks.json 注入 minecraft:blocks 图集。
 */
public final class CopperBucketSpriteSource implements SpriteSource {

	private static final int BUCKET_COLOR_TOLERANCE = 18;

	private static final CopperBucketSpriteSource INSTANCE = new CopperBucketSpriteSource();
	public static final MapCodec<CopperBucketSpriteSource> CODEC = MapCodec.unit(INSTANCE);

	private static final Identifier EMPTY_BUCKET_SPRITE = Identifier.withDefaultNamespace("item/bucket");
	private static final Identifier COPPER_BUCKET_SPRITE = FluidLogistics.asResource("item/copper_bucket/copper_bucket");

	private CopperBucketSpriteSource() {
	}

	@Override
	public void run(ResourceManager resourceManager, Output output) {
		Optional<Resource> emptyBucket = getTexture(resourceManager, EMPTY_BUCKET_SPRITE);
		Optional<Resource> copperBucket = getTexture(resourceManager, COPPER_BUCKET_SPRITE);
		if (emptyBucket.isEmpty() || copperBucket.isEmpty()) {
			FluidLogistics.LOGGER.warn("Cannot generate copper bucket sprites: a base bucket texture is missing");
			return;
		}

		Set<Item> seenBuckets = Collections.newSetFromMap(new IdentityHashMap<>());
		BuiltInRegistries.FLUID.forEach(fluid -> {
			Item bucket = fluid.getBucket();
			if (bucket == Items.AIR || bucket == AllItems.COPPER_BUCKET || !seenBuckets.add(bucket))
				return;

			Identifier bucketId = BuiltInRegistries.ITEM.getKey(bucket);
			layerSprites(resourceManager, bucketId).forEach((tintIndex, sourceSprite) -> {
				getTexture(resourceManager, sourceSprite).ifPresent(sourceTexture -> {
					Identifier generatedSprite = generatedSprite(bucketId, tintIndex);
					output.add(generatedSprite, loader -> compose(generatedSprite, sourceTexture,
						emptyBucket.get(), copperBucket.get()));
				});
			});
		});
	}

	@Nullable
	private static SpriteContents compose(Identifier generatedSprite, Resource sourceTexture, Resource emptyBucketTexture,
		Resource copperBucketTexture) {
		try (NativeImage sourceImage = NativeImage.read(sourceTexture.open());
			NativeImage emptyBucket = NativeImage.read(emptyBucketTexture.open());
			NativeImage copperBucket = NativeImage.read(copperBucketTexture.open())) {
			int width = sourceImage.getWidth();
			int height = sourceImage.getHeight();
			if (width != emptyBucket.getWidth() || height != emptyBucket.getHeight()
				|| width != copperBucket.getWidth() || height != copperBucket.getHeight()) {
				FluidLogistics.LOGGER.debug("Skipping copper bucket sprite {} because its frame is not {}x{}",
					sourceTexture.sourcePackId(), emptyBucket.getWidth(), emptyBucket.getHeight());
				return null;
			}

			Set<Integer> emptyBucketColors = new HashSet<>();
			for (int y = 0; y < emptyBucket.getHeight(); y++) {
				for (int x = 0; x < emptyBucket.getWidth(); x++) {
					emptyBucketColors.add(emptyBucket.getPixel(x, y));
				}
			}

			NativeImage result = new NativeImage(width, height, false);
			try {
				for (int y = 0; y < height; y++) {
					for (int x = 0; x < width; x++) {
						int sourcePixel = sourceImage.getPixel(x, y);
						boolean protectedFluidPixel = isProtectedFluidPixel(x, y);
						int resultPixel = !protectedFluidPixel && matchesBucketColor(sourcePixel, emptyBucketColors)
							? copperBucket.getPixel(x, y)
							: sourcePixel;
						result.setPixel(x, y, resultPixel);
					}
				}

				return new SpriteContents(generatedSprite, new FrameSize(width, height), result);
			} catch (RuntimeException exception) {
				result.close();
				throw exception;
			}
		} catch (IOException exception) {
			FluidLogistics.LOGGER.warn("Unable to generate copper bucket sprite from {}", sourceTexture.sourcePackId(),
				exception);
			return null;
		}
	}

	private static boolean isProtectedFluidPixel(int x, int y) {
		return y == 3 && x >= 4 && x <= 11
			|| y == 4 && x >= 3 && x <= 12
			|| y == 5 && x >= 5 && x <= 10;
	}

	private static boolean matchesBucketColor(int pixel, Set<Integer> bucketColors) {
		for (int bucketColor : bucketColors) {
			if ((pixel >>> 24) != (bucketColor >>> 24))
				continue;
			if (Math.abs((pixel & 0xFF) - (bucketColor & 0xFF)) <= BUCKET_COLOR_TOLERANCE
				&& Math.abs((pixel >>> 8 & 0xFF) - (bucketColor >>> 8 & 0xFF)) <= BUCKET_COLOR_TOLERANCE
				&& Math.abs((pixel >>> 16 & 0xFF) - (bucketColor >>> 16 & 0xFF)) <= BUCKET_COLOR_TOLERANCE)
				return true;
		}
		return false;
	}

	private static Optional<Resource> getTexture(ResourceManager resourceManager, Identifier sprite) {
		return resourceManager.getResource(TEXTURE_ID_CONVERTER.idToFile(sprite));
	}

	public static Identifier sourceSprite(Identifier bucketId) {
		return Identifier.fromNamespaceAndPath(bucketId.getNamespace(), "item/" + bucketId.getPath());
	}

	public static Identifier generatedSprite(Identifier bucketId, int tintIndex) {
		return FluidLogistics.asResource("item/copper_bucket_generated/" + bucketId.getNamespace()
			+ "/" + bucketId.getPath() + "/layer" + tintIndex);
	}

	static Map<Integer, Identifier> layerSprites(ResourceManager resourceManager, Identifier bucketId) {
		Map<String, String> textures = new LinkedHashMap<>();
		Identifier itemModel = Identifier.fromNamespaceAndPath(bucketId.getNamespace(), "item/" + bucketId.getPath());
		collectModelTextures(resourceManager, itemModel, textures, new HashSet<>());

		Map<Integer, Identifier> sprites = new LinkedHashMap<>();
		textures.forEach((key, value) -> {
			int tintIndex = layerIndex(key);
			if (tintIndex < 0)
				return;
			resolveTexture(value, textures, new HashSet<>()).ifPresent(sprite -> sprites.put(tintIndex, sprite));
		});
		sprites.putIfAbsent(0, sourceSprite(bucketId));
		return Map.copyOf(sprites);
	}

	private static void collectModelTextures(ResourceManager resourceManager, Identifier modelId,
		Map<String, String> textures, Set<Identifier> visitedModels) {
		if (!visitedModels.add(modelId))
			return;

		Identifier modelFile = Identifier.fromNamespaceAndPath(modelId.getNamespace(),
			"models/" + modelId.getPath() + ".json");
		Optional<Resource> modelResource = resourceManager.getResource(modelFile);
		if (modelResource.isEmpty())
			return;

		try (Reader reader = modelResource.get().openAsReader()) {
			JsonObject model = JsonParser.parseReader(reader).getAsJsonObject();
			JsonElement parent = model.get("parent");
			if (parent != null && parent.isJsonPrimitive()) {
				Identifier parentId = Identifier.tryParse(parent.getAsString());
				if (parentId != null && !parentId.getPath().startsWith("builtin/"))
					collectModelTextures(resourceManager, parentId, textures, visitedModels);
			}

			JsonElement modelTextures = model.get("textures");
			if (modelTextures != null && modelTextures.isJsonObject()) {
				for (Map.Entry<String, JsonElement> entry : modelTextures.getAsJsonObject().entrySet()) {
					if (entry.getValue().isJsonPrimitive())
						textures.put(entry.getKey(), entry.getValue().getAsString());
				}
			}
		} catch (IOException | RuntimeException exception) {
			FluidLogistics.LOGGER.debug("Unable to resolve bucket model textures from {}", modelFile, exception);
		}
	}

	private static Optional<Identifier> resolveTexture(String value, Map<String, String> textures,
		Set<String> visitedTextures) {
		String resolved = value;
		while (resolved.startsWith("#")) {
			String key = resolved.substring(1);
			if (!visitedTextures.add(key))
				return Optional.empty();
			resolved = textures.get(key);
			if (resolved == null)
				return Optional.empty();
		}
		return Optional.ofNullable(Identifier.tryParse(resolved));
	}

	private static int layerIndex(String key) {
		if (!key.startsWith("layer") || key.length() == 5)
			return -1;
		for (int index = 5; index < key.length(); index++) {
			if (!Character.isDigit(key.charAt(index)))
				return -1;
		}
		try {
			return Integer.parseInt(key.substring(5));
		} catch (NumberFormatException exception) {
			return -1;
		}
	}

	@Override
	public MapCodec<CopperBucketSpriteSource> codec() {
		return CODEC;
	}
}
