package com.yision.fluidlogistics.client;

import java.util.EnumMap;
import java.util.Map;

import com.yision.fluidlogistics.FluidLogistics;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;

import net.minecraft.core.Direction;

/**
 * 本模组的 PartialModel 注册表（对应原版 AllPartialModels）。
 * 所有 PartialModel 通过 {@link PartialModel#of} 在静态初始化时注册到全局 {@code PartialModel.ALL}，
 * 由 Create-Fly 的 BlockStateModelLoaderMixin 统一烘焙。
 */
public final class AllPartialModels {

	public static final PartialModel SNOW_GOLEM_FREEZER_INERT = block("snow_golem_freezer/snow_golem/inert");
	public static final PartialModel SNOW_GOLEM_FREEZER_IDLE = block("snow_golem_freezer/snow_golem/head");
	public static final PartialModel SNOW_GOLEM_FREEZER_PUMPKIN = block("snow_golem_freezer/snow_golem/pumpkin");
	public static final PartialModel SNOW_GOLEM_FREEZER_FLAME = block("snow_golem_freezer/flame");

	public static final PartialModel FLUID_PACKAGER_TRAY = block("fluid_packager/tray");
	public static final PartialModel FLUID_PACKAGER_HATCH_OPEN = block("fluid_packager/hatch_open");
	public static final PartialModel FLUID_PACKAGER_HATCH_CLOSED = block("fluid_packager/hatch_closed");
	public static final PartialModel FLUID_REPACKAGER_TRAY = block("fluid_repackager/tray");

	public static final Map<Direction, PartialModel> FAUCET_SOURCE_INTERFACE = new EnumMap<>(Direction.class);

	static {
		FAUCET_SOURCE_INTERFACE.put(Direction.NORTH, block("faucet/source_interface/north"));
		FAUCET_SOURCE_INTERFACE.put(Direction.SOUTH, block("faucet/source_interface/south"));
		FAUCET_SOURCE_INTERFACE.put(Direction.EAST, block("faucet/source_interface/east"));
		FAUCET_SOURCE_INTERFACE.put(Direction.WEST, block("faucet/source_interface/west"));
	}

	private AllPartialModels() {
	}

	private static PartialModel block(String path) {
		return PartialModel.of(FluidLogistics.asResource("block/" + path));
	}

	/**
	 * 空方法：仅用于在客户端初始化阶段强制触发本类静态初始化，
	 * 确保所有 PartialModel 在模型烘焙前被注册。
	 */
	public static void register() {
	}
}
