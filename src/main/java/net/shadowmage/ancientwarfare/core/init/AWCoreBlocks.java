package net.shadowmage.ancientwarfare.core.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.block.AdvancedSpawnerBlock;
import net.shadowmage.ancientwarfare.core.block.AdvancedLootChestBlock;
import net.shadowmage.ancientwarfare.core.block.AutomationWorksiteBlock;
import net.shadowmage.ancientwarfare.core.block.AwtTownMarkerBlock;
import net.shadowmage.ancientwarfare.core.block.DraftingStationBlock;
import net.shadowmage.ancientwarfare.core.block.StructureScannerBlock;
import net.shadowmage.ancientwarfare.core.block.SurvivalStructureBuilderBlock;
import net.shadowmage.ancientwarfare.core.item.SurvivalStructureBuilderItem;
import net.shadowmage.ancientwarfare.core.block.BenchStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.ChunkLoaderBlock;
import net.shadowmage.ancientwarfare.core.block.EngineeringStationBlock;
import net.shadowmage.ancientwarfare.core.block.FlywheelControllerBlock;
import net.shadowmage.ancientwarfare.core.block.FlywheelStorageBlock;
import net.shadowmage.ancientwarfare.core.block.FourPartStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.GateProxyBlock;
import net.shadowmage.ancientwarfare.core.block.HandCrankedGeneratorBlock;
import net.shadowmage.ancientwarfare.core.block.HorizontalFourPartStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.LitStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.ProtectionFlagBlock;
import net.shadowmage.ancientwarfare.core.block.ResearchStationBlock;
import net.shadowmage.ancientwarfare.core.block.StaticGateBlock;
import net.shadowmage.ancientwarfare.core.block.StructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.StructureContainerBlock;
import net.shadowmage.ancientwarfare.core.block.TableStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.TallStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.ThreePartStructureDecorBlock;
import net.shadowmage.ancientwarfare.core.block.TorqueGeneratorBlock;
import net.shadowmage.ancientwarfare.core.block.TorqueTransportBlock;
import net.shadowmage.ancientwarfare.core.block.TownHallBlock;
import net.shadowmage.ancientwarfare.core.block.UndeadCemeterySkullMarkerBlock;
import net.shadowmage.ancientwarfare.core.block.WarehouseBlock;
import net.shadowmage.ancientwarfare.core.block.WarehouseStockLinkerBlock;
import net.shadowmage.ancientwarfare.core.block.WindmillBladeBlock;
import net.shadowmage.ancientwarfare.core.block.WindmillBladeRunningBlock;
import net.shadowmage.ancientwarfare.core.block.MailboxBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueGeneratorKind;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTransportKind;
import net.shadowmage.ancientwarfare.core.structure.AwtTownBlockItem;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplateBlockItem;
import net.shadowmage.ancientwarfare.core.item.AdvancedLootChestBlockItem;
import net.shadowmage.ancientwarfare.core.item.ProtectionFlagBlockItem;
import net.shadowmage.ancientwarfare.core.tile.AnimalFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.CropFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.FishFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.FruitFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.QuarryBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.TreeFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.StructureContainerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseControlBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseCraftingStationBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.AutoCraftingBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseInterfaceBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockLinkerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockViewerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStorageBlockEntity;

import java.util.Map;

public final class AWCoreBlocks {
    public static final DeferredRegister<Block> REGISTER = DeferredRegister.create(ForgeRegistries.BLOCKS, AncientWarfareCore.MOD_ID);
    public static final RegistryObject<Block> MAILBOX = REGISTER.register("mailbox", () -> new MailboxBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD)));

    public static final RegistryObject<Block> ENGINEERING_STATION = REGISTER.register("engineering_station",
            () -> new EngineeringStationBlock(stationProperties()));
    public static final RegistryObject<Block> RESEARCH_STATION = REGISTER.register("research_station",
            () -> new ResearchStationBlock(stationProperties()));
    public static final RegistryObject<Block> CROP_FARM = REGISTER.register("crop_farm",
            () -> new AutomationWorksiteBlock(worksiteProperties(), CropFarmBlockEntity::new));
    public static final RegistryObject<Block> ANIMAL_FARM = REGISTER.register("animal_farm",
            () -> new AutomationWorksiteBlock(worksiteProperties(), AnimalFarmBlockEntity::new));
    public static final RegistryObject<Block> TREE_FARM = REGISTER.register("tree_farm",
            () -> new AutomationWorksiteBlock(worksiteProperties(), TreeFarmBlockEntity::new));
    public static final RegistryObject<Block> FISH_FARM = REGISTER.register("fish_farm",
            () -> new AutomationWorksiteBlock(worksiteProperties(), FishFarmBlockEntity::new));
    public static final RegistryObject<Block> FRUIT_FARM = REGISTER.register("fruit_farm",
            () -> new AutomationWorksiteBlock(worksiteProperties(), FruitFarmBlockEntity::new));
    public static final RegistryObject<Block> QUARRY = REGISTER.register("quarry",
            () -> new AutomationWorksiteBlock(worksiteProperties(), QuarryBlockEntity::new));
    public static final RegistryObject<Block> WAREHOUSE_CONTROL = REGISTER.register("warehouse_control",
            () -> new WarehouseBlock(worksiteProperties(), WarehouseControlBlockEntity::new));
    public static final RegistryObject<Block> WAREHOUSE_STORAGE_SMALL = REGISTER.register("warehouse_storage_small",
            () -> new WarehouseBlock(worksiteProperties(), (pos, state) -> new WarehouseStorageBlockEntity(pos, state, 27)));
    public static final RegistryObject<Block> WAREHOUSE_STORAGE_MEDIUM = REGISTER.register("warehouse_storage_medium",
            () -> new WarehouseBlock(worksiteProperties(), (pos, state) -> new WarehouseStorageBlockEntity(pos, state, 45)));
    public static final RegistryObject<Block> WAREHOUSE_STORAGE_LARGE = REGISTER.register("warehouse_storage_large",
            () -> new WarehouseBlock(worksiteProperties(), (pos, state) -> new WarehouseStorageBlockEntity(pos, state, 54)));
    public static final RegistryObject<Block> WAREHOUSE_INTERFACE = REGISTER.register("warehouse_interface",
            () -> new WarehouseBlock(worksiteProperties(), WarehouseInterfaceBlockEntity::new));
    public static final RegistryObject<Block> WAREHOUSE_CRAFTING = REGISTER.register("warehouse_crafting",
            () -> new WarehouseBlock(worksiteProperties(), WarehouseCraftingStationBlockEntity::new));
    public static final RegistryObject<Block> AUTO_CRAFTING = REGISTER.register("auto_crafting",
            () -> new WarehouseBlock(worksiteProperties(), AutoCraftingBlockEntity::new));
    public static final RegistryObject<Block> WAREHOUSE_STOCK_VIEWER = REGISTER.register("warehouse_stock_viewer",
            () -> new WarehouseBlock(worksiteProperties(), WarehouseStockViewerBlockEntity::new));
    public static final RegistryObject<Block> WAREHOUSE_STOCK_LINKER = REGISTER.register("warehouse_stock_linker",
            () -> new WarehouseStockLinkerBlock(worksiteProperties(), WarehouseStockLinkerBlockEntity::new));
    public static final RegistryObject<Block> TORQUE_SHAFT_LIGHT = REGISTER.register("torque_shaft_light",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.SHAFT, TorqueTier.LIGHT));
    public static final RegistryObject<Block> TORQUE_SHAFT_MEDIUM = REGISTER.register("torque_shaft_medium",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.SHAFT, TorqueTier.MEDIUM));
    public static final RegistryObject<Block> TORQUE_SHAFT_HEAVY = REGISTER.register("torque_shaft_heavy",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.SHAFT, TorqueTier.HEAVY));
    public static final RegistryObject<Block> TORQUE_JUNCTION_LIGHT = REGISTER.register("torque_junction_light",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.JUNCTION, TorqueTier.LIGHT));
    public static final RegistryObject<Block> TORQUE_JUNCTION_MEDIUM = REGISTER.register("torque_junction_medium",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.JUNCTION, TorqueTier.MEDIUM));
    public static final RegistryObject<Block> TORQUE_JUNCTION_HEAVY = REGISTER.register("torque_junction_heavy",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.JUNCTION, TorqueTier.HEAVY));
    public static final RegistryObject<Block> TORQUE_DISTRIBUTOR_LIGHT = REGISTER.register("torque_distributor_light",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.DISTRIBUTOR, TorqueTier.LIGHT));
    public static final RegistryObject<Block> TORQUE_DISTRIBUTOR_MEDIUM = REGISTER.register("torque_distributor_medium",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.DISTRIBUTOR, TorqueTier.MEDIUM));
    public static final RegistryObject<Block> TORQUE_DISTRIBUTOR_HEAVY = REGISTER.register("torque_distributor_heavy",
            () -> new TorqueTransportBlock(torqueProperties(), TorqueTransportKind.DISTRIBUTOR, TorqueTier.HEAVY));
    public static final RegistryObject<Block> HAND_CRANKED_GENERATOR = REGISTER.register("hand_cranked_generator",
            () -> new HandCrankedGeneratorBlock(torqueProperties()));
    public static final RegistryObject<Block> STIRLING_GENERATOR = REGISTER.register("stirling_generator",
            () -> new TorqueGeneratorBlock(torqueProperties(), TorqueGeneratorKind.STIRLING));
    public static final RegistryObject<Block> WATERWHEEL_GENERATOR = REGISTER.register("waterwheel_generator",
            () -> new TorqueGeneratorBlock(torqueProperties(), TorqueGeneratorKind.WATERWHEEL));
    public static final RegistryObject<Block> WINDMILL_GENERATOR = REGISTER.register("windmill_generator",
            () -> new TorqueGeneratorBlock(torqueProperties(), TorqueGeneratorKind.WINDMILL));
    public static final RegistryObject<Block> WINDMILL_BLADE = REGISTER.register("windmill_blade",
            () -> new WindmillBladeBlock(torqueProperties()));
    public static final RegistryObject<Block> WINDMILL_BLADE_RUNNING = REGISTER.register("windmill_blade_running",
            () -> new WindmillBladeRunningBlock(torqueProperties().noLootTable()));
    public static final RegistryObject<Block> CHUNK_LOADER_SIMPLE = REGISTER.register("chunk_loader_simple",
            () -> new ChunkLoaderBlock(worksiteProperties()));
    public static final RegistryObject<Block> TOWN_HALL = REGISTER.register("town_hall",
            () -> new TownHallBlock(stationProperties()));
    public static final RegistryObject<Block> FLYWHEEL_CONTROLLER_LIGHT = REGISTER.register("flywheel_controller_light",
            () -> new FlywheelControllerBlock(torqueProperties(), TorqueTier.LIGHT));
    public static final RegistryObject<Block> FLYWHEEL_CONTROLLER_MEDIUM = REGISTER.register("flywheel_controller_medium",
            () -> new FlywheelControllerBlock(torqueProperties(), TorqueTier.MEDIUM));
    public static final RegistryObject<Block> FLYWHEEL_CONTROLLER_HEAVY = REGISTER.register("flywheel_controller_heavy",
            () -> new FlywheelControllerBlock(torqueProperties(), TorqueTier.HEAVY));
    public static final RegistryObject<Block> FLYWHEEL_STORAGE_LIGHT = REGISTER.register("flywheel_storage_light",
            () -> new FlywheelStorageBlock(torqueProperties(), TorqueTier.LIGHT));
    public static final RegistryObject<Block> FLYWHEEL_STORAGE_MEDIUM = REGISTER.register("flywheel_storage_medium",
            () -> new FlywheelStorageBlock(torqueProperties(), TorqueTier.MEDIUM));
    public static final RegistryObject<Block> FLYWHEEL_STORAGE_HEAVY = REGISTER.register("flywheel_storage_heavy",
            () -> new FlywheelStorageBlock(torqueProperties(), TorqueTier.HEAVY));
    public static final RegistryObject<Block> SCISSOR_SEAT = REGISTER.register("scissor_seat",
            () -> new StructureDecorBlock(structureWoodProperties(), scissorSeatShapes()));
    public static final RegistryObject<Block> TRIBAL_STOOL = REGISTER.register("tribal_stool",
            () -> new StructureDecorBlock(structureWoodProperties(), tribalStoolShapes()));
    public static final RegistryObject<Block> WOODEN_THRONE = REGISTER.register("wooden_throne",
            () -> new TallStructureDecorBlock(structureWoodProperties(), woodenThroneLowerShapes(), woodenThroneUpperShapes()));
    public static final RegistryObject<Block> GOLDEN_IDOL = REGISTER.register("golden_idol",
            () -> new TallStructureDecorBlock(structureMetalProperties(), fullBlockShapes(), fullBlockShapes()));
    public static final RegistryObject<Block> GOLDEN_THRONE = REGISTER.register("golden_throne",
            () -> new TallStructureDecorBlock(structureMetalProperties(), goldenThroneLowerShapes(), goldenThroneUpperShapes(), true));
    public static final RegistryObject<Block> ORC_TOTEM_1 = REGISTER.register("orc_totem_1",
            () -> new StructureDecorBlock(structureStoneProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> ORC_TOTEM_2 = REGISTER.register("orc_totem_2",
            () -> new StructureDecorBlock(structureStoneProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> ORC_TOTEM_2_LIT = REGISTER.register("orc_totem_2_lit",
            () -> new StructureDecorBlock(structureStoneProperties().lightLevel(state -> 14), fullBlockShapes()));
    public static final RegistryObject<Block> GOBLIN_TOTEM_1 = REGISTER.register("goblin_totem_1",
            () -> new StructureDecorBlock(structureStoneProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> GOBLIN_TOTEM_2 = REGISTER.register("goblin_totem_2",
            () -> new StructureDecorBlock(structureStoneProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> GOBLIN_TOTEM_2_LIT = REGISTER.register("goblin_totem_2_lit",
            () -> new StructureDecorBlock(structureStoneProperties().lightLevel(state -> 14), fullBlockShapes()));
    public static final RegistryObject<Block> IRON_CAGE = REGISTER.register("iron_cage",
            () -> new FourPartStructureDecorBlock(structureMetalProperties()));
    public static final RegistryObject<Block> GIBBET = REGISTER.register("gibbet",
            () -> new FourPartStructureDecorBlock(structureWoodProperties()));
    public static final RegistryObject<Block> WOODEN_POST = REGISTER.register("wooden_post",
            () -> new FourPartStructureDecorBlock(structureWoodProperties()));
    public static final RegistryObject<Block> STOOL = REGISTER.register("stool",
            () -> new StructureDecorBlock(structureWoodProperties(), stoolShapes()));
    public static final RegistryObject<Block> TABLE = REGISTER.register("table",
            () -> new TableStructureDecorBlock(structureWoodProperties()));
    public static final RegistryObject<Block> CHAIR = REGISTER.register("chair",
            () -> new StructureDecorBlock(structureWoodProperties(), chairShapes()));
    public static final RegistryObject<Block> BENCH = REGISTER.register("bench",
            () -> new BenchStructureDecorBlock(structureWoodProperties()));
    public static final RegistryObject<Block> TRIBAL_CHAIR = REGISTER.register("tribal_chair",
            () -> new TallStructureDecorBlock(structureWoodProperties(), tribalChairLowerShapes(), tribalChairUpperShapes()));
    public static final RegistryObject<Block> ALTAR_LECTERN = REGISTER.register("altar_lectern",
            () -> new StructureDecorBlock(structureWoodProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> ALTAR_SUN = REGISTER.register("altar_sun",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), fullBlockShapes()));
    public static final RegistryObject<Block> FIRE_PIT = REGISTER.register("fire_pit",
            () -> new LitStructureDecorBlock(structureStoneProperties().noOcclusion().lightLevel(state -> 15), firePitShape()));
    public static final RegistryObject<Block> FIRE_PIT_LOG = REGISTER.register("fire_pit_log",
            () -> new LitStructureDecorBlock(structureWoodProperties().lightLevel(state -> 15), firePitShape()));
    public static final RegistryObject<Block> FIRE_PIT_SQUARE = REGISTER.register("fire_pit_square",
            () -> new LitStructureDecorBlock(structureStoneProperties().noOcclusion().lightLevel(state -> 15), firePitShape()));
    public static final RegistryObject<Block> BRAZIER_FLAME = REGISTER.register("brazier_flame",
            () -> new LitStructureDecorBlock(structureStoneProperties().noOcclusion().lightLevel(state -> 15), brazierFlameShape()));
    public static final RegistryObject<Block> BRAZIER_EMBER = REGISTER.register("brazier_ember",
            () -> new LitStructureDecorBlock(structureStoneProperties().noOcclusion().lightLevel(state -> 6), brazierEmberShape()));
    public static final RegistryObject<Block> COIN_STACK_COPPER = REGISTER.register("coin_stack_copper",
            () -> new LitStructureDecorBlock(structureMetalProperties(), coinStackShape()));
    public static final RegistryObject<Block> COIN_STACK_SILVER = REGISTER.register("coin_stack_silver",
            () -> new LitStructureDecorBlock(structureMetalProperties(), coinStackShape()));
    public static final RegistryObject<Block> COIN_STACK_GOLD = REGISTER.register("coin_stack_gold",
            () -> new LitStructureDecorBlock(structureMetalProperties(), coinStackShape()));
    public static final RegistryObject<Block> COIN_STACK_ANCIENT = REGISTER.register("coin_stack_ancient",
            () -> new LitStructureDecorBlock(structureMetalProperties(), coinStackShape()));
    public static final RegistryObject<Block> STRETCHING_RACK = REGISTER.register("stretching_rack",
            () -> new HorizontalFourPartStructureDecorBlock(structureWoodProperties()));
    public static final RegistryObject<Block> GRAVESTONE_1 = REGISTER.register("gravestone_1",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> GRAVESTONE_2 = REGISTER.register("gravestone_2",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> GRAVESTONE_3 = REGISTER.register("gravestone_3",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> GRAVESTONE_4 = REGISTER.register("gravestone_4",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> GRAVESTONE_5 = REGISTER.register("gravestone_5",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> GRAVESTONE_6 = REGISTER.register("gravestone_6",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> GRAVESTONE_7 = REGISTER.register("gravestone_7",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> GRAVESTONE_8 = REGISTER.register("gravestone_8",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), gravestoneShapes()));
    public static final RegistryObject<Block> ALTAR_SHORT_CLOTH = REGISTER.register("altar_short_cloth",
            () -> new LitStructureDecorBlock(structureWoodProperties(), fullBlockShape()));
    public static final RegistryObject<Block> ALTAR_LONG_CLOTH = REGISTER.register("altar_long_cloth",
            () -> new LitStructureDecorBlock(structureWoodProperties(), fullBlockShape()));
    public static final RegistryObject<Block> ALTAR_CANDLE = REGISTER.register("altar_candle",
            () -> new LitStructureDecorBlock(structureMetalProperties().lightLevel(state -> 12), Block.box(6, 0, 6, 10, 10, 10)));
    public static final RegistryObject<Block> STAKE = REGISTER.register("stake",
            () -> new ThreePartStructureDecorBlock(structureWoodProperties()));
    public static final RegistryObject<Block> TOTEM_PART_BASE = REGISTER.register("totem_part_base",
            () -> new StructureDecorBlock(structureWoodProperties(), totemShapes()));
    public static final RegistryObject<Block> TOTEM_PART_MID = REGISTER.register("totem_part_mid",
            () -> new StructureDecorBlock(structureWoodProperties(), totemShapes()));
    public static final RegistryObject<Block> TOTEM_PART_MID_ALT = REGISTER.register("totem_part_mid_alt",
            () -> new StructureDecorBlock(structureWoodProperties(), totemShapes()));
    public static final RegistryObject<Block> TOTEM_PART_TOP = REGISTER.register("totem_part_top",
            () -> new StructureDecorBlock(structureWoodProperties(), totemShapes()));
    public static final RegistryObject<Block> TOTEM_PART_WINGS = REGISTER.register("totem_part_wings",
            () -> new StructureDecorBlock(structureWoodProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> TOTEM_PART_IRMINSUL_BASE = REGISTER.register("totem_part_irminsul_base",
            () -> new StructureDecorBlock(structureWoodProperties(), totemShapes()));
    public static final RegistryObject<Block> TOTEM_PART_IRMINSUL_MID = REGISTER.register("totem_part_irminsul_mid",
            () -> new StructureDecorBlock(structureWoodProperties(), totemShapes()));
    public static final RegistryObject<Block> TOTEM_PART_IRMINSUL_TOP = REGISTER.register("totem_part_irminsul_top",
            () -> new StructureDecorBlock(structureWoodProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> TOTEM_PART_IRMINSUL_SIDE = REGISTER.register("totem_part_irminsul_side",
            () -> new StructureDecorBlock(structureWoodProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> TOTEM_PART_ELEPHANT_BODY = REGISTER.register("totem_part_elephant_body",
            () -> new StructureDecorBlock(structureWoodProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> TOTEM_PART_ELEPHANT_LEFT = REGISTER.register("totem_part_elephant_left",
            () -> new StructureDecorBlock(structureWoodProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> TOTEM_PART_ELEPHANT_RIGHT = REGISTER.register("totem_part_elephant_right",
            () -> new StructureDecorBlock(structureWoodProperties(), fullBlockShapes()));
    public static final RegistryObject<Block> XOLTEC_IDOL_BODY_LEFT = REGISTER.register("xoltec_idol_body_left",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), fullBlockShapes()));
    public static final RegistryObject<Block> XOLTEC_IDOL_BODY_RIGHT = REGISTER.register("xoltec_idol_body_right",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), fullBlockShapes()));
    public static final RegistryObject<Block> XOLTEC_IDOL_HEAD_LEFT = REGISTER.register("xoltec_idol_head_left",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), fullBlockShapes()));
    public static final RegistryObject<Block> XOLTEC_IDOL_HEAD_RIGHT = REGISTER.register("xoltec_idol_head_right",
            () -> new StructureDecorBlock(structureStoneProperties().noOcclusion(), fullBlockShapes()));
    public static final RegistryObject<Block> LOOT_BASKET = REGISTER.register("loot_basket",
            () -> new StructureContainerBlock(structureWoodProperties(), Block.box(1, 0, 1, 15, 10, 15), (pos, state) -> new StructureContainerBlockEntity(pos, state, StructureContainerBlockEntity.LOOT_BASKET_SIZE)));
    public static final RegistryObject<Block> URN = REGISTER.register("urn",
            () -> new StructureContainerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(0.4F).sound(SoundType.DECORATED_POT).noOcclusion(), Block.box(2, 0, 2, 14, 15, 14), (pos, state) -> new StructureContainerBlockEntity(pos, state, StructureContainerBlockEntity.URN_SIZE)));
    public static final RegistryObject<Block> WOODEN_COFFIN = REGISTER.register("wooden_coffin",
            () -> new StructureContainerBlock(structureWoodProperties(), Block.box(1, 0, 2, 15, 8, 14), (pos, state) -> new StructureContainerBlockEntity(pos, state, StructureContainerBlockEntity.COFFIN_SIZE)));
    public static final RegistryObject<Block> STONE_COFFIN = REGISTER.register("stone_coffin",
            () -> new StructureContainerBlock(structureStoneProperties().noOcclusion(), Block.box(1, 0, 2, 15, 8, 14), (pos, state) -> new StructureContainerBlockEntity(pos, state, StructureContainerBlockEntity.COFFIN_SIZE)));
    public static final RegistryObject<Block> ADVANCED_LOOT_CHEST = REGISTER.register("advanced_loot_chest",
            () -> new AdvancedLootChestBlock(structureWoodProperties(), () -> AWCoreBlockEntities.ADVANCED_LOOT_CHEST.get()));
    public static final RegistryObject<Block> ADVANCED_SPAWNER = REGISTER.register("advanced_spawner",
            () -> new AdvancedSpawnerBlock(structureStoneProperties().noOcclusion()));
    public static final RegistryObject<Block> PROTECTION_FLAG = REGISTER.register("protection_flag",
            () -> new ProtectionFlagBlock(structureWoodProperties().lightLevel(state -> 13).strength(2.0F, 3600000.0F)));
    public static final RegistryObject<Block> GATE_VERTICAL_WOODEN = REGISTER.register("gate_vertical_wooden",
            () -> new StaticGateBlock(structureWoodProperties().strength(3.0F), false));
    public static final RegistryObject<Block> GATE_VERTICAL_IRON = REGISTER.register("gate_vertical_iron",
            () -> new StaticGateBlock(structureMetalProperties().strength(5.0F), true));
    public static final RegistryObject<Block> GATE_SINGLE_WOOD = REGISTER.register("gate_single_wood",
            () -> new StaticGateBlock(structureWoodProperties().strength(3.0F), false));
    public static final RegistryObject<Block> GATE_SINGLE_IRON = REGISTER.register("gate_single_iron",
            () -> new StaticGateBlock(structureMetalProperties().strength(5.0F), true));
    public static final RegistryObject<Block> GATE_DOUBLE_WOOD = REGISTER.register("gate_double_wood",
            () -> new StaticGateBlock(structureWoodProperties().strength(3.0F), false));
    public static final RegistryObject<Block> GATE_DOUBLE_IRON = REGISTER.register("gate_double_iron",
            () -> new StaticGateBlock(structureMetalProperties().strength(5.0F), true));
    public static final RegistryObject<Block> GATE_DRAWBRIDGE = REGISTER.register("gate_drawbridge",
            () -> new StaticGateBlock(structureWoodProperties().strength(3.0F), false));
    public static final RegistryObject<Block> GATE_PROXY = REGISTER.register("gate_proxy",
            () -> new GateProxyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0F, 3600000.0F).noOcclusion().noLootTable()));
    public static final RegistryObject<Block> UNDEAD_CEMETERY_FILL_SKULL_1 = REGISTER.register("undead_cemetery_fill_skull_1",
            () -> new UndeadCemeterySkullMarkerBlock(structureStoneProperties().noOcclusion()));
    public static final RegistryObject<Block> AWT_TOWN_MARKER = REGISTER.register("awt_town_marker",
            () -> new AwtTownMarkerBlock(structureStoneProperties().noOcclusion()));
    public static final RegistryObject<Block> STRUCTURE_SCANNER_BLOCK = REGISTER.register("structure_scanner_block",
            () -> new StructureScannerBlock(structureWoodProperties()));
    public static final RegistryObject<Block> DRAFTING_STATION = REGISTER.register("drafting_station",
            () -> new DraftingStationBlock(stationProperties()));
    public static final RegistryObject<Block> STRUCTURE_BUILDER_TICKED = REGISTER.register("structure_builder_ticked",
            () -> new SurvivalStructureBuilderBlock(structureStoneProperties()));

    static {
        blockItem("mailbox", MAILBOX);
        blockItem("engineering_station", ENGINEERING_STATION);
        blockItem("research_station", RESEARCH_STATION);
        blockItem("crop_farm", CROP_FARM);
        blockItem("animal_farm", ANIMAL_FARM);
        blockItem("tree_farm", TREE_FARM);
        blockItem("fish_farm", FISH_FARM);
        blockItem("fruit_farm", FRUIT_FARM);
        blockItem("quarry", QUARRY);
        blockItem("warehouse_control", WAREHOUSE_CONTROL);
        blockItem("warehouse_storage_small", WAREHOUSE_STORAGE_SMALL);
        blockItem("warehouse_storage_medium", WAREHOUSE_STORAGE_MEDIUM);
        blockItem("warehouse_storage_large", WAREHOUSE_STORAGE_LARGE);
        blockItem("warehouse_interface", WAREHOUSE_INTERFACE);
        blockItem("warehouse_crafting", WAREHOUSE_CRAFTING);
        blockItem("auto_crafting", AUTO_CRAFTING);
        blockItem("warehouse_stock_viewer", WAREHOUSE_STOCK_VIEWER);
        blockItem("warehouse_stock_linker", WAREHOUSE_STOCK_LINKER);
        blockItem("torque_shaft_light", TORQUE_SHAFT_LIGHT);
        blockItem("torque_shaft_medium", TORQUE_SHAFT_MEDIUM);
        blockItem("torque_shaft_heavy", TORQUE_SHAFT_HEAVY);
        blockItem("torque_junction_light", TORQUE_JUNCTION_LIGHT);
        blockItem("torque_junction_medium", TORQUE_JUNCTION_MEDIUM);
        blockItem("torque_junction_heavy", TORQUE_JUNCTION_HEAVY);
        blockItem("torque_distributor_light", TORQUE_DISTRIBUTOR_LIGHT);
        blockItem("torque_distributor_medium", TORQUE_DISTRIBUTOR_MEDIUM);
        blockItem("torque_distributor_heavy", TORQUE_DISTRIBUTOR_HEAVY);
        blockItem("hand_cranked_generator", HAND_CRANKED_GENERATOR);
        blockItem("stirling_generator", STIRLING_GENERATOR);
        blockItem("waterwheel_generator", WATERWHEEL_GENERATOR);
        blockItem("windmill_generator", WINDMILL_GENERATOR);
        blockItem("windmill_blade", WINDMILL_BLADE);
        blockItem("chunk_loader_simple", CHUNK_LOADER_SIMPLE);
        blockItem("town_hall", TOWN_HALL);
        blockItem("flywheel_controller_light", FLYWHEEL_CONTROLLER_LIGHT);
        blockItem("flywheel_controller_medium", FLYWHEEL_CONTROLLER_MEDIUM);
        blockItem("flywheel_controller_heavy", FLYWHEEL_CONTROLLER_HEAVY);
        blockItem("flywheel_storage_light", FLYWHEEL_STORAGE_LIGHT);
        blockItem("flywheel_storage_medium", FLYWHEEL_STORAGE_MEDIUM);
        blockItem("flywheel_storage_heavy", FLYWHEEL_STORAGE_HEAVY);
        blockItem("scissor_seat", SCISSOR_SEAT);
        blockItem("tribal_stool", TRIBAL_STOOL);
        blockItem("wooden_throne", WOODEN_THRONE);
        blockItem("golden_idol", GOLDEN_IDOL);
        blockItem("golden_throne", GOLDEN_THRONE);
        blockItem("orc_totem_1", ORC_TOTEM_1);
        blockItem("orc_totem_2", ORC_TOTEM_2);
        blockItem("orc_totem_2_lit", ORC_TOTEM_2_LIT);
        blockItem("goblin_totem_1", GOBLIN_TOTEM_1);
        blockItem("goblin_totem_2", GOBLIN_TOTEM_2);
        blockItem("goblin_totem_2_lit", GOBLIN_TOTEM_2_LIT);
        blockItem("iron_cage", IRON_CAGE);
        blockItem("gibbet", GIBBET);
        blockItem("wooden_post", WOODEN_POST);
        blockItem("stool", STOOL);
        blockItem("table", TABLE);
        blockItem("chair", CHAIR);
        blockItem("bench", BENCH);
        blockItem("tribal_chair", TRIBAL_CHAIR);
        blockItem("altar_lectern", ALTAR_LECTERN);
        blockItem("altar_sun", ALTAR_SUN);
        blockItem("fire_pit", FIRE_PIT);
        blockItem("fire_pit_log", FIRE_PIT_LOG);
        blockItem("fire_pit_square", FIRE_PIT_SQUARE);
        blockItem("brazier_flame", BRAZIER_FLAME);
        blockItem("brazier_ember", BRAZIER_EMBER);
        blockItem("coin_stack_copper", COIN_STACK_COPPER);
        blockItem("coin_stack_silver", COIN_STACK_SILVER);
        blockItem("coin_stack_gold", COIN_STACK_GOLD);
        blockItem("coin_stack_ancient", COIN_STACK_ANCIENT);
        blockItem("stretching_rack", STRETCHING_RACK);
        blockItem("gravestone_1", GRAVESTONE_1);
        blockItem("gravestone_2", GRAVESTONE_2);
        blockItem("gravestone_3", GRAVESTONE_3);
        blockItem("gravestone_4", GRAVESTONE_4);
        blockItem("gravestone_5", GRAVESTONE_5);
        blockItem("gravestone_6", GRAVESTONE_6);
        blockItem("gravestone_7", GRAVESTONE_7);
        blockItem("gravestone_8", GRAVESTONE_8);
        blockItem("altar_short_cloth", ALTAR_SHORT_CLOTH);
        blockItem("altar_long_cloth", ALTAR_LONG_CLOTH);
        blockItem("altar_candle", ALTAR_CANDLE);
        blockItem("stake", STAKE);
        blockItem("totem_part_base", TOTEM_PART_BASE);
        blockItem("totem_part_mid", TOTEM_PART_MID);
        blockItem("totem_part_mid_alt", TOTEM_PART_MID_ALT);
        blockItem("totem_part_top", TOTEM_PART_TOP);
        blockItem("totem_part_wings", TOTEM_PART_WINGS);
        blockItem("totem_part_irminsul_base", TOTEM_PART_IRMINSUL_BASE);
        blockItem("totem_part_irminsul_mid", TOTEM_PART_IRMINSUL_MID);
        blockItem("totem_part_irminsul_top", TOTEM_PART_IRMINSUL_TOP);
        blockItem("totem_part_irminsul_side", TOTEM_PART_IRMINSUL_SIDE);
        blockItem("totem_part_elephant_body", TOTEM_PART_ELEPHANT_BODY);
        blockItem("totem_part_elephant_left", TOTEM_PART_ELEPHANT_LEFT);
        blockItem("totem_part_elephant_right", TOTEM_PART_ELEPHANT_RIGHT);
        blockItem("xoltec_idol_body_left", XOLTEC_IDOL_BODY_LEFT);
        blockItem("xoltec_idol_body_right", XOLTEC_IDOL_BODY_RIGHT);
        blockItem("xoltec_idol_head_left", XOLTEC_IDOL_HEAD_LEFT);
        blockItem("xoltec_idol_head_right", XOLTEC_IDOL_HEAD_RIGHT);
        blockItem("loot_basket", LOOT_BASKET);
        blockItem("urn", URN);
        blockItem("wooden_coffin", WOODEN_COFFIN);
        blockItem("stone_coffin", STONE_COFFIN);
        AWCoreItems.REGISTER.register("advanced_loot_chest",
                () -> new AdvancedLootChestBlockItem(ADVANCED_LOOT_CHEST.get(), new Item.Properties()));
        blockItem("advanced_spawner", ADVANCED_SPAWNER);
        AWCoreItems.REGISTER.register("protection_flag",
                () -> new ProtectionFlagBlockItem(PROTECTION_FLAG.get(), new Item.Properties()));
        blockItem("gate_vertical_wooden", GATE_VERTICAL_WOODEN);
        blockItem("gate_vertical_iron", GATE_VERTICAL_IRON);
        blockItem("gate_single_wood", GATE_SINGLE_WOOD);
        blockItem("gate_single_iron", GATE_SINGLE_IRON);
        blockItem("gate_double_wood", GATE_DOUBLE_WOOD);
        blockItem("gate_double_iron", GATE_DOUBLE_IRON);
        blockItem("gate_drawbridge", GATE_DRAWBRIDGE);
        AWCoreItems.REGISTER.register("undead_cemetery_fill_skull_1", () -> new AwsTemplateBlockItem(UNDEAD_CEMETERY_FILL_SKULL_1.get(), new Item.Properties()));
        AWCoreItems.REGISTER.register("awt_town_marker", () -> new AwtTownBlockItem(AWT_TOWN_MARKER.get(), new Item.Properties()));
        blockItem("structure_scanner_block", STRUCTURE_SCANNER_BLOCK);
        blockItem("drafting_station", DRAFTING_STATION);
        AWCoreItems.REGISTER.register("structure_builder_ticked", () -> new SurvivalStructureBuilderItem(STRUCTURE_BUILDER_TICKED.get(), new Item.Properties()));
    }

    private AWCoreBlocks() {}

    private static BlockBehaviour.Properties stationProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion();
    }

    private static BlockBehaviour.Properties worksiteProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD);
    }

    private static BlockBehaviour.Properties torqueProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F).sound(SoundType.METAL).noOcclusion();
    }

    private static BlockBehaviour.Properties structureWoodProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion();
    }

    private static BlockBehaviour.Properties structureMetalProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.0F).sound(SoundType.METAL).noOcclusion();
    }

    private static BlockBehaviour.Properties structureStoneProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F).sound(SoundType.STONE);
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> fullBlockShapes() {
        var shape = Block.box(0, 0, 0, 16, 16, 16);
        return Map.of(
                net.minecraft.core.Direction.NORTH, shape,
                net.minecraft.core.Direction.SOUTH, shape,
                net.minecraft.core.Direction.EAST, shape,
                net.minecraft.core.Direction.WEST, shape);
    }

    private static net.minecraft.world.phys.shapes.VoxelShape fullBlockShape() {
        return Block.box(0, 0, 0, 16, 16, 16);
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> totemShapes() {
        var shape = Block.box(3, 0, 3, 13, 16, 13);
        return Map.of(
                net.minecraft.core.Direction.NORTH, shape,
                net.minecraft.core.Direction.SOUTH, shape,
                net.minecraft.core.Direction.EAST, shape,
                net.minecraft.core.Direction.WEST, shape);
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> tribalStoolShapes() {
        var zAxis = Block.box(0, 0, 1, 16, 10, 15);
        var xAxis = Block.box(1, 0, 0, 15, 10, 16);
        return Map.of(
                net.minecraft.core.Direction.NORTH, zAxis,
                net.minecraft.core.Direction.SOUTH, zAxis,
                net.minecraft.core.Direction.EAST, xAxis,
                net.minecraft.core.Direction.WEST, xAxis);
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> scissorSeatShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, StructureDecorBlock.shape(
                        Block.box(3, 0, 3, 13, 8, 12),
                        Block.box(1.5, 11, 12.5, 14.5, 15.5, 13.5),
                        Block.box(2, 8, 2, 3, 11, 13),
                        Block.box(13, 8, 2, 14, 11, 13)),
                net.minecraft.core.Direction.SOUTH, StructureDecorBlock.shape(
                        Block.box(3, 0, 4, 13, 8, 13),
                        Block.box(1.5, 11, 2.5, 14.5, 15.5, 3.5),
                        Block.box(2, 8, 3, 3, 11, 14),
                        Block.box(13, 8, 3, 14, 11, 14)),
                net.minecraft.core.Direction.EAST, StructureDecorBlock.shape(
                        Block.box(4, 0, 3, 13, 8, 13),
                        Block.box(2.5, 11, 1.5, 3.5, 15.5, 14.5),
                        Block.box(3, 8, 2, 14, 11, 3),
                        Block.box(3, 8, 13, 14, 11, 14)),
                net.minecraft.core.Direction.WEST, StructureDecorBlock.shape(
                        Block.box(3, 0, 3, 12, 8, 13),
                        Block.box(12.5, 11, 1.5, 13.5, 15.5, 14.5),
                        Block.box(2, 8, 2, 13, 11, 3),
                        Block.box(2, 8, 13, 13, 11, 14)));
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> stoolShapes() {
        var shape = Block.box(3, 0, 3, 13, 9, 13);
        return Map.of(
                net.minecraft.core.Direction.NORTH, shape,
                net.minecraft.core.Direction.SOUTH, shape,
                net.minecraft.core.Direction.EAST, shape,
                net.minecraft.core.Direction.WEST, shape);
    }

    private static net.minecraft.world.phys.shapes.VoxelShape firePitShape() {
        return Block.box(0, 0, 0, 16, 4, 16);
    }

    private static net.minecraft.world.phys.shapes.VoxelShape brazierFlameShape() {
        return Block.box(0, 0, 0, 16, 10, 16);
    }

    private static net.minecraft.world.phys.shapes.VoxelShape brazierEmberShape() {
        return Block.box(0, 0, 0, 16, 14, 16);
    }

    private static net.minecraft.world.phys.shapes.VoxelShape coinStackShape() {
        return Block.box(0, 0, 0, 16, 16, 16);
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> chairShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, Block.box(1, 0, 0, 15, 16, 15),
                net.minecraft.core.Direction.SOUTH, Block.box(1, 0, 1, 15, 16, 16),
                net.minecraft.core.Direction.EAST, Block.box(1, 0, 1, 16, 16, 15),
                net.minecraft.core.Direction.WEST, Block.box(0, 0, 1, 15, 16, 15));
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> gravestoneShapes() {
        var zAxis = Block.box(0, 0, 6, 16, 19, 10);
        var xAxis = Block.box(6, 0, 0, 10, 19, 16);
        return Map.of(
                net.minecraft.core.Direction.NORTH, zAxis,
                net.minecraft.core.Direction.SOUTH, zAxis,
                net.minecraft.core.Direction.EAST, xAxis,
                net.minecraft.core.Direction.WEST, xAxis);
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> woodenThroneLowerShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, Block.box(0, 0, 1, 16, 16, 16),
                net.minecraft.core.Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 15),
                net.minecraft.core.Direction.EAST, Block.box(0, 0, 0, 15, 16, 16),
                net.minecraft.core.Direction.WEST, Block.box(1, 0, 0, 16, 16, 16));
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> woodenThroneUpperShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, Block.box(0, 0, 13, 16, 16, 16),
                net.minecraft.core.Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 3),
                net.minecraft.core.Direction.EAST, Block.box(0, 0, 0, 3, 16, 16),
                net.minecraft.core.Direction.WEST, Block.box(13, 0, 0, 16, 16, 16));
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> goldenThroneLowerShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, Block.box(0, 0, 1, 16, 16, 15),
                net.minecraft.core.Direction.SOUTH, Block.box(0, 0, 1, 16, 16, 15),
                net.minecraft.core.Direction.EAST, Block.box(1, 0, 0, 15, 16, 16),
                net.minecraft.core.Direction.WEST, Block.box(1, 0, 0, 15, 16, 16));
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> goldenThroneUpperShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, Block.box(0, 0, 13, 16, 16, 15),
                net.minecraft.core.Direction.SOUTH, Block.box(0, 0, 1, 16, 16, 3),
                net.minecraft.core.Direction.EAST, Block.box(1, 0, 0, 3, 16, 16),
                net.minecraft.core.Direction.WEST, Block.box(13, 0, 0, 15, 16, 16));
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> tribalChairLowerShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, Block.box(1, 0, 0, 15, 16, 15),
                net.minecraft.core.Direction.SOUTH, Block.box(1, 0, 1, 15, 16, 16),
                net.minecraft.core.Direction.EAST, Block.box(1, 0, 1, 16, 16, 15),
                net.minecraft.core.Direction.WEST, Block.box(0, 0, 1, 15, 16, 15));
    }

    private static Map<net.minecraft.core.Direction, net.minecraft.world.phys.shapes.VoxelShape> tribalChairUpperShapes() {
        return Map.of(
                net.minecraft.core.Direction.NORTH, Block.box(1, 0, 12, 15, 14, 16),
                net.minecraft.core.Direction.SOUTH, Block.box(1, 0, 0, 15, 14, 4),
                net.minecraft.core.Direction.EAST, Block.box(0, 0, 1, 4, 14, 15),
                net.minecraft.core.Direction.WEST, Block.box(12, 0, 1, 16, 14, 15));
    }

    private static void blockItem(String name, RegistryObject<Block> block) {
        AWCoreItems.REGISTER.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }
}
