package net.shadowmage.ancientwarfare.core.init;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.tile.AdvancedSpawnerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.AnimalFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.ChunkLoaderBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.CropFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.EngineeringStationBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.FishFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.FlywheelControllerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.FlywheelStorageBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.FruitFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.GateProxyBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.DraftingStationBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.SurvivalStructureBuilderBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.HandCrankedGeneratorBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.ProtectionFlagBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.QuarryBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.ResearchStationBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.StructureContainerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.AdvancedLootChestBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.TorqueGeneratorBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WindmillBladeBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.TorqueTransportBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.TownHallBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.TreeFarmBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseControlBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseCraftingStationBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.AutoCraftingBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseInterfaceBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockLinkerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockViewerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStorageBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.MailboxBlockEntity;

public final class AWCoreBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AncientWarfareCore.MOD_ID);
    public static final RegistryObject<BlockEntityType<MailboxBlockEntity>> MAILBOX = REGISTER.register("mailbox", () -> BlockEntityType.Builder.of(MailboxBlockEntity::new, AWCoreBlocks.MAILBOX.get()).build(null));

    public static final RegistryObject<BlockEntityType<EngineeringStationBlockEntity>> ENGINEERING_STATION = REGISTER.register(
            "engineering_station",
            () -> BlockEntityType.Builder.of(EngineeringStationBlockEntity::new, AWCoreBlocks.ENGINEERING_STATION.get()).build(null));

    public static final RegistryObject<BlockEntityType<ResearchStationBlockEntity>> RESEARCH_STATION = REGISTER.register(
            "research_station",
            () -> BlockEntityType.Builder.of(ResearchStationBlockEntity::new, AWCoreBlocks.RESEARCH_STATION.get()).build(null));

    public static final RegistryObject<BlockEntityType<CropFarmBlockEntity>> CROP_FARM = REGISTER.register(
            "crop_farm",
            () -> BlockEntityType.Builder.of(CropFarmBlockEntity::new, AWCoreBlocks.CROP_FARM.get()).build(null));

    public static final RegistryObject<BlockEntityType<AnimalFarmBlockEntity>> ANIMAL_FARM = REGISTER.register(
            "animal_farm",
            () -> BlockEntityType.Builder.of(AnimalFarmBlockEntity::new, AWCoreBlocks.ANIMAL_FARM.get()).build(null));

    public static final RegistryObject<BlockEntityType<TreeFarmBlockEntity>> TREE_FARM = REGISTER.register(
            "tree_farm",
            () -> BlockEntityType.Builder.of(TreeFarmBlockEntity::new, AWCoreBlocks.TREE_FARM.get()).build(null));

    public static final RegistryObject<BlockEntityType<FishFarmBlockEntity>> FISH_FARM = REGISTER.register(
            "fish_farm",
            () -> BlockEntityType.Builder.of(FishFarmBlockEntity::new, AWCoreBlocks.FISH_FARM.get()).build(null));

    public static final RegistryObject<BlockEntityType<FruitFarmBlockEntity>> FRUIT_FARM = REGISTER.register(
            "fruit_farm",
            () -> BlockEntityType.Builder.of(FruitFarmBlockEntity::new, AWCoreBlocks.FRUIT_FARM.get()).build(null));

    public static final RegistryObject<BlockEntityType<QuarryBlockEntity>> QUARRY = REGISTER.register(
            "quarry",
            () -> BlockEntityType.Builder.of(QuarryBlockEntity::new, AWCoreBlocks.QUARRY.get()).build(null));

    public static final RegistryObject<BlockEntityType<WarehouseControlBlockEntity>> WAREHOUSE_CONTROL = REGISTER.register(
            "warehouse_control",
            () -> BlockEntityType.Builder.of(WarehouseControlBlockEntity::new, AWCoreBlocks.WAREHOUSE_CONTROL.get()).build(null));

    public static final RegistryObject<BlockEntityType<WarehouseStorageBlockEntity>> WAREHOUSE_STORAGE = REGISTER.register(
            "warehouse_storage",
            () -> BlockEntityType.Builder.of(WarehouseStorageBlockEntity::new,
                    AWCoreBlocks.WAREHOUSE_STORAGE_SMALL.get(), AWCoreBlocks.WAREHOUSE_STORAGE_MEDIUM.get(), AWCoreBlocks.WAREHOUSE_STORAGE_LARGE.get()).build(null));

    public static final RegistryObject<BlockEntityType<WarehouseInterfaceBlockEntity>> WAREHOUSE_INTERFACE = REGISTER.register(
            "warehouse_interface",
            () -> BlockEntityType.Builder.of(WarehouseInterfaceBlockEntity::new, AWCoreBlocks.WAREHOUSE_INTERFACE.get()).build(null));

    public static final RegistryObject<BlockEntityType<WarehouseCraftingStationBlockEntity>> WAREHOUSE_CRAFTING = REGISTER.register(
            "warehouse_crafting",
            () -> BlockEntityType.Builder.of(WarehouseCraftingStationBlockEntity::new, AWCoreBlocks.WAREHOUSE_CRAFTING.get()).build(null));

    public static final RegistryObject<BlockEntityType<AutoCraftingBlockEntity>> AUTO_CRAFTING = REGISTER.register(
            "auto_crafting",
            () -> BlockEntityType.Builder.of(AutoCraftingBlockEntity::new, AWCoreBlocks.AUTO_CRAFTING.get()).build(null));

    public static final RegistryObject<BlockEntityType<WarehouseStockViewerBlockEntity>> WAREHOUSE_STOCK_VIEWER = REGISTER.register(
            "warehouse_stock_viewer",
            () -> BlockEntityType.Builder.of(WarehouseStockViewerBlockEntity::new, AWCoreBlocks.WAREHOUSE_STOCK_VIEWER.get()).build(null));

    public static final RegistryObject<BlockEntityType<WarehouseStockLinkerBlockEntity>> WAREHOUSE_STOCK_LINKER = REGISTER.register(
            "warehouse_stock_linker",
            () -> BlockEntityType.Builder.of(WarehouseStockLinkerBlockEntity::new, AWCoreBlocks.WAREHOUSE_STOCK_LINKER.get()).build(null));

    public static final RegistryObject<BlockEntityType<TorqueTransportBlockEntity>> TORQUE_TRANSPORT = REGISTER.register(
            "torque_transport",
            () -> BlockEntityType.Builder.of(TorqueTransportBlockEntity::new,
                    AWCoreBlocks.TORQUE_SHAFT_LIGHT.get(), AWCoreBlocks.TORQUE_SHAFT_MEDIUM.get(), AWCoreBlocks.TORQUE_SHAFT_HEAVY.get(),
                    AWCoreBlocks.TORQUE_JUNCTION_LIGHT.get(), AWCoreBlocks.TORQUE_JUNCTION_MEDIUM.get(), AWCoreBlocks.TORQUE_JUNCTION_HEAVY.get(),
                    AWCoreBlocks.TORQUE_DISTRIBUTOR_LIGHT.get(), AWCoreBlocks.TORQUE_DISTRIBUTOR_MEDIUM.get(), AWCoreBlocks.TORQUE_DISTRIBUTOR_HEAVY.get()).build(null));

    public static final RegistryObject<BlockEntityType<HandCrankedGeneratorBlockEntity>> HAND_CRANKED_GENERATOR = REGISTER.register(
            "hand_cranked_generator",
            () -> BlockEntityType.Builder.of(HandCrankedGeneratorBlockEntity::new, AWCoreBlocks.HAND_CRANKED_GENERATOR.get()).build(null));

    public static final RegistryObject<BlockEntityType<TorqueGeneratorBlockEntity>> TORQUE_GENERATOR = REGISTER.register(
            "torque_generator",
            () -> BlockEntityType.Builder.of(TorqueGeneratorBlockEntity::new,
                    AWCoreBlocks.STIRLING_GENERATOR.get(), AWCoreBlocks.WATERWHEEL_GENERATOR.get(), AWCoreBlocks.WINDMILL_GENERATOR.get()).build(null));

    public static final RegistryObject<BlockEntityType<WindmillBladeBlockEntity>> WINDMILL_BLADE = REGISTER.register(
            "windmill_blade", () -> BlockEntityType.Builder.of(WindmillBladeBlockEntity::new,
                    AWCoreBlocks.WINDMILL_BLADE_RUNNING.get()).build(null));

    public static final RegistryObject<BlockEntityType<ChunkLoaderBlockEntity>> CHUNK_LOADER_SIMPLE = REGISTER.register(
            "chunk_loader_simple",
            () -> BlockEntityType.Builder.of(ChunkLoaderBlockEntity::new, AWCoreBlocks.CHUNK_LOADER_SIMPLE.get()).build(null));

    public static final RegistryObject<BlockEntityType<TownHallBlockEntity>> TOWN_HALL = REGISTER.register(
            "town_hall",
            () -> BlockEntityType.Builder.of(TownHallBlockEntity::new, AWCoreBlocks.TOWN_HALL.get()).build(null));

    public static final RegistryObject<BlockEntityType<FlywheelControllerBlockEntity>> FLYWHEEL_CONTROLLER = REGISTER.register(
            "flywheel_controller",
            () -> BlockEntityType.Builder.of(FlywheelControllerBlockEntity::new,
                    AWCoreBlocks.FLYWHEEL_CONTROLLER_LIGHT.get(), AWCoreBlocks.FLYWHEEL_CONTROLLER_MEDIUM.get(), AWCoreBlocks.FLYWHEEL_CONTROLLER_HEAVY.get()).build(null));

    public static final RegistryObject<BlockEntityType<FlywheelStorageBlockEntity>> FLYWHEEL_STORAGE = REGISTER.register(
            "flywheel_storage",
            () -> BlockEntityType.Builder.of(FlywheelStorageBlockEntity::new,
                    AWCoreBlocks.FLYWHEEL_STORAGE_LIGHT.get(), AWCoreBlocks.FLYWHEEL_STORAGE_MEDIUM.get(), AWCoreBlocks.FLYWHEEL_STORAGE_HEAVY.get()).build(null));

    public static final RegistryObject<BlockEntityType<StructureContainerBlockEntity>> STRUCTURE_CONTAINER = REGISTER.register(
            "structure_container",
            () -> BlockEntityType.Builder.of(StructureContainerBlockEntity::new,
                    AWCoreBlocks.LOOT_BASKET.get(), AWCoreBlocks.URN.get(), AWCoreBlocks.WOODEN_COFFIN.get(),
                    AWCoreBlocks.STONE_COFFIN.get()).build(null));

    public static final RegistryObject<BlockEntityType<AdvancedLootChestBlockEntity>> ADVANCED_LOOT_CHEST = REGISTER.register(
            "advanced_loot_chest",
            () -> BlockEntityType.Builder.of(AdvancedLootChestBlockEntity::new, AWCoreBlocks.ADVANCED_LOOT_CHEST.get()).build(null));

    public static final RegistryObject<BlockEntityType<AdvancedSpawnerBlockEntity>> ADVANCED_SPAWNER = REGISTER.register(
            "advanced_spawner",
            () -> BlockEntityType.Builder.of(AdvancedSpawnerBlockEntity::new, AWCoreBlocks.ADVANCED_SPAWNER.get()).build(null));

    public static final RegistryObject<BlockEntityType<ProtectionFlagBlockEntity>> PROTECTION_FLAG = REGISTER.register(
            "protection_flag",
            () -> BlockEntityType.Builder.of(ProtectionFlagBlockEntity::new, AWCoreBlocks.PROTECTION_FLAG.get()).build(null));

    public static final RegistryObject<BlockEntityType<GateProxyBlockEntity>> GATE_PROXY = REGISTER.register(
            "gate_proxy",
            () -> BlockEntityType.Builder.of(GateProxyBlockEntity::new, AWCoreBlocks.GATE_PROXY.get()).build(null));
    public static final RegistryObject<BlockEntityType<DraftingStationBlockEntity>> DRAFTING_STATION = REGISTER.register(
            "drafting_station", () -> BlockEntityType.Builder.of(DraftingStationBlockEntity::new, AWCoreBlocks.DRAFTING_STATION.get()).build(null));
    public static final RegistryObject<BlockEntityType<SurvivalStructureBuilderBlockEntity>> STRUCTURE_BUILDER_TICKED = REGISTER.register(
            "structure_builder_ticked", () -> BlockEntityType.Builder.of(SurvivalStructureBuilderBlockEntity::new, AWCoreBlocks.STRUCTURE_BUILDER_TICKED.get()).build(null));

    private AWCoreBlockEntities() {}
}
