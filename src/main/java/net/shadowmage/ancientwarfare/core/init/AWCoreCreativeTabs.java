package net.shadowmage.ancientwarfare.core.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.npc.BardInstrumentType;
import net.shadowmage.ancientwarfare.core.common.npc.CoinMetal;
import net.shadowmage.ancientwarfare.core.item.BackpackItem;
import net.shadowmage.ancientwarfare.core.item.BardInstrumentItem;
import net.shadowmage.ancientwarfare.core.item.CoinItem;
import net.shadowmage.ancientwarfare.core.item.NpcSpawnerItem;
import net.shadowmage.ancientwarfare.core.item.ProtectionFlagBlockItem;
import net.shadowmage.ancientwarfare.core.common.npc.FactionRegistry;
import net.shadowmage.ancientwarfare.core.item.ResearchNoteItem;
import net.shadowmage.ancientwarfare.core.research.ResearchGoal;
import net.shadowmage.ancientwarfare.core.research.ResearchRegistry;
import net.shadowmage.ancientwarfare.core.structure.AwtTemplateIndex;
import net.shadowmage.ancientwarfare.core.structure.AwtTownBlockItem;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplateBlockItem;
import net.shadowmage.ancientwarfare.core.structure.AwsTemplateIndex;

public final class AWCoreCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AncientWarfareCore.MOD_ID);

    public static final RegistryObject<CreativeModeTab> CORE = REGISTER.register("core", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ancientwarfare.core"))
            .icon(() -> AWCoreItems.MANUAL.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(AWCoreItems.MANUAL.get());
                output.accept(AWCoreItems.INFO_TOOL.get());
                output.accept(AWCoreItems.RESEARCH_BOOK.get());
                for (ResearchGoal goal : ResearchRegistry.all()) {
                    output.accept(ResearchNoteItem.create(goal.id()));
                }
                for (int level = 0; level <= BackpackItem.MAX_LEVEL; level++) {
                    output.accept(BackpackItem.create(level));
                }
                output.accept(AWCoreItems.STEEL_INGOT.get());
                output.accept(AWCoreItems.WOODEN_QUILL.get());
                output.accept(AWCoreItems.STONE_QUILL.get());
                output.accept(AWCoreItems.IRON_QUILL.get());
                output.accept(AWCoreItems.GOLD_QUILL.get());
                output.accept(AWCoreItems.DIAMOND_QUILL.get());
                output.accept(AWCoreItems.WOODEN_HAMMER.get());
                output.accept(AWCoreItems.STONE_HAMMER.get());
                output.accept(AWCoreItems.IRON_HAMMER.get());
                output.accept(AWCoreItems.GOLD_HAMMER.get());
                output.accept(AWCoreItems.DIAMOND_HAMMER.get());
                output.accept(AWCoreBlocks.ENGINEERING_STATION.get());
                output.accept(AWCoreBlocks.MAILBOX.get());
                output.accept(AWCoreBlocks.RESEARCH_STATION.get());
                output.accept(AWCoreItems.WOODEN_GEAR.get());
                output.accept(AWCoreItems.IRON_GEAR.get());
                output.accept(AWCoreItems.STEEL_GEAR.get());
                output.accept(AWCoreItems.WOODEN_SHAFT.get());
                output.accept(AWCoreItems.IRON_SHAFT.get());
                output.accept(AWCoreItems.STEEL_SHAFT.get());
                output.accept(AWCoreItems.WOODEN_BEARINGS.get());
                output.accept(AWCoreItems.IRON_BEARINGS.get());
                output.accept(AWCoreItems.STEEL_BEARINGS.get());
            })
            .build());


    public static final RegistryObject<CreativeModeTab> VEHICLES = REGISTER.register("vehicles", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ancientwarfare.vehicles"))
            .icon(() -> AWCoreItems.CHEST_PUSHCART.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(AWCoreItems.CHEST_PUSHCART.get());
                output.accept(AWCoreItems.CHEST_PUSHCART_IRON_BAND_1.get());
                output.accept(AWCoreItems.CHEST_PUSHCART_IRON_BAND_2.get());
                output.accept(AWCoreItems.CHEST_PUSHCART_IRON.get());
                output.accept(AWCoreItems.CHEST_PUSHCART_STEEL.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_IRON_BAND_1.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_IRON_BAND_2.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_IRON.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_STEEL.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_FIXED.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_FIXED_IRON_BAND_1.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_FIXED_IRON_BAND_2.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_FIXED_IRON.get());
                output.accept(AWCoreItems.BALLISTA_MOBILE_FIXED_STEEL.get());
                output.accept(AWCoreItems.BALLISTA_BOAT.get());
                output.accept(AWCoreItems.BALLISTA_BOAT_IRON_BAND_1.get());
                output.accept(AWCoreItems.BALLISTA_BOAT_IRON_BAND_2.get());
                output.accept(AWCoreItems.BALLISTA_BOAT_IRON.get());
                output.accept(AWCoreItems.BALLISTA_BOAT_STEEL.get());
                output.accept(AWCoreItems.BALLISTA_TURRET_STAND.get());
                output.accept(AWCoreItems.BALLISTA_TURRET_STAND_IRON_BAND_1.get());
                output.accept(AWCoreItems.BALLISTA_TURRET_STAND_IRON_BAND_2.get());
                output.accept(AWCoreItems.BALLISTA_TURRET_STAND_IRON.get());
                output.accept(AWCoreItems.BALLISTA_TURRET_STAND_STEEL.get());
                output.accept(AWCoreItems.BALLISTA_STAND_FIXED.get());
                output.accept(AWCoreItems.BALLISTA_STAND_FIXED_IRON_BAND_1.get());
                output.accept(AWCoreItems.BALLISTA_STAND_FIXED_IRON_BAND_2.get());
                output.accept(AWCoreItems.BALLISTA_STAND_FIXED_IRON.get());
                output.accept(AWCoreItems.BALLISTA_STAND_FIXED_STEEL.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_IRON_BAND_1.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_IRON_BAND_2.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_IRON.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_STEEL.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_FIXED.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_FIXED_IRON_BAND_1.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_FIXED_IRON_BAND_2.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_FIXED_IRON.get());
                output.accept(AWCoreItems.CATAPULT_MOBILE_FIXED_STEEL.get());
                output.accept(AWCoreItems.TREBUCHET_MOBILE.get());
                output.accept(AWCoreItems.TREBUCHET_MOBILE_IRON_BAND_1.get());
                output.accept(AWCoreItems.TREBUCHET_MOBILE_IRON_BAND_2.get());
                output.accept(AWCoreItems.TREBUCHET_MOBILE_IRON.get());
                output.accept(AWCoreItems.TREBUCHET_MOBILE_STEEL.get());
                output.accept(AWCoreItems.TREBUCHET_FIXED.get());
                output.accept(AWCoreItems.TREBUCHET_FIXED_IRON_BAND_1.get());
                output.accept(AWCoreItems.TREBUCHET_FIXED_IRON_BAND_2.get());
                output.accept(AWCoreItems.TREBUCHET_FIXED_IRON.get());
                output.accept(AWCoreItems.TREBUCHET_FIXED_STEEL.get());
                output.accept(AWCoreItems.TREBUCHET_TURRET.get());
                output.accept(AWCoreItems.TREBUCHET_TURRET_IRON_BAND_1.get());
                output.accept(AWCoreItems.TREBUCHET_TURRET_IRON_BAND_2.get());
                output.accept(AWCoreItems.TREBUCHET_TURRET_IRON.get());
                output.accept(AWCoreItems.TREBUCHET_TURRET_STEEL.get());
                output.accept(AWCoreItems.GIANT_TREBUCHET.get());
                output.accept(AWCoreItems.GIANT_TREBUCHET_IRON_BAND_1.get());
                output.accept(AWCoreItems.GIANT_TREBUCHET_IRON_BAND_2.get());
                output.accept(AWCoreItems.GIANT_TREBUCHET_IRON.get());
                output.accept(AWCoreItems.GIANT_TREBUCHET_STEEL.get());
                output.accept(AWCoreItems.CATAPULT_TURRET_STAND.get());
                output.accept(AWCoreItems.CATAPULT_TURRET_STAND_IRON_BAND_1.get());
                output.accept(AWCoreItems.CATAPULT_TURRET_STAND_IRON_BAND_2.get());
                output.accept(AWCoreItems.CATAPULT_TURRET_STAND_IRON.get());
                output.accept(AWCoreItems.CATAPULT_TURRET_STAND_STEEL.get());
                output.accept(AWCoreItems.CATAPULT_STAND_FIXED.get());
                output.accept(AWCoreItems.CATAPULT_STAND_FIXED_IRON_BAND_1.get());
                output.accept(AWCoreItems.CATAPULT_STAND_FIXED_IRON_BAND_2.get());
                output.accept(AWCoreItems.CATAPULT_STAND_FIXED_IRON.get());
                output.accept(AWCoreItems.CATAPULT_STAND_FIXED_STEEL.get());
                output.accept(AWCoreItems.CATAPULT_BOAT.get());
                output.accept(AWCoreItems.CATAPULT_BOAT_IRON_BAND_1.get());
                output.accept(AWCoreItems.CATAPULT_BOAT_IRON_BAND_2.get());
                output.accept(AWCoreItems.CATAPULT_BOAT_IRON.get());
                output.accept(AWCoreItems.CATAPULT_BOAT_STEEL.get());
                output.accept(AWCoreItems.TRANSPORT_BOAT.get());
                output.accept(AWCoreItems.TRANSPORT_BOAT_IRON_BAND_1.get());
                output.accept(AWCoreItems.TRANSPORT_BOAT_IRON_BAND_2.get());
                output.accept(AWCoreItems.TRANSPORT_BOAT_IRON.get());
                output.accept(AWCoreItems.TRANSPORT_BOAT_STEEL.get());
                output.accept(AWCoreItems.CANNON_TURRET_STAND.get());
                output.accept(AWCoreItems.CANNON_TURRET_STAND_IRON_BAND_1.get());
                output.accept(AWCoreItems.CANNON_TURRET_STAND_IRON_BAND_2.get());
                output.accept(AWCoreItems.CANNON_TURRET_STAND_IRON.get());
                output.accept(AWCoreItems.CANNON_TURRET_STAND_STEEL.get());
                output.accept(AWCoreItems.CANNON_STAND_FIXED.get());
                output.accept(AWCoreItems.CANNON_STAND_FIXED_IRON_BAND_1.get());
                output.accept(AWCoreItems.CANNON_STAND_FIXED_IRON_BAND_2.get());
                output.accept(AWCoreItems.CANNON_STAND_FIXED_IRON.get());
                output.accept(AWCoreItems.CANNON_STAND_FIXED_STEEL.get());
                output.accept(AWCoreItems.CANNON_MOBILE.get());
                output.accept(AWCoreItems.CANNON_MOBILE_IRON_BAND_1.get());
            output.accept(AWCoreItems.CANNON_MOBILE_IRON_BAND_2.get());
            output.accept(AWCoreItems.CANNON_MOBILE_IRON.get());
            output.accept(AWCoreItems.CANNON_MOBILE_STEEL.get());
            output.accept(AWCoreItems.BATTERING_RAM.get());
            output.accept(AWCoreItems.BATTERING_RAM_IRON_BAND_1.get());
            output.accept(AWCoreItems.BATTERING_RAM_IRON_BAND_2.get());
            output.accept(AWCoreItems.BATTERING_RAM_IRON.get());
            output.accept(AWCoreItems.BATTERING_RAM_STEEL.get());
            output.accept(AWCoreItems.HWACHA.get());
            output.accept(AWCoreItems.HWACHA_IRON_BAND_1.get());
            output.accept(AWCoreItems.HWACHA_IRON_BAND_2.get());
            output.accept(AWCoreItems.HWACHA_IRON.get());
            output.accept(AWCoreItems.HWACHA_STEEL.get());
                output.accept(AWCoreItems.FLAME_CHARGE.get());
                output.accept(AWCoreItems.EXPLOSIVE_CHARGE.get());
                output.accept(AWCoreItems.ROCKET_CHARGE.get());
                output.accept(AWCoreItems.CLUSTER_CHARGE.get());
                output.accept(AWCoreItems.NAPALM_CHARGE.get());
                output.accept(AWCoreItems.CLAY_CASING.get());
                output.accept(AWCoreItems.IRON_CASING.get());
                output.accept(AWCoreItems.MOBILITY_UNIT.get());
                output.accept(AWCoreItems.TURRET_COMPONENTS.get());
                output.accept(AWCoreItems.TORSION_UNIT.get());
                output.accept(AWCoreItems.COUNTER_WEIGHT_UNIT.get());
                output.accept(AWCoreItems.POWDER_CASE.get());
                output.accept(AWCoreItems.EQUIPMENT_BAY.get());
                output.accept(AWCoreItems.ROUGH_WOOD.get());
                output.accept(AWCoreItems.TREATED_WOOD.get());
                output.accept(AWCoreItems.IRONSHOD_WOOD.get());
                output.accept(AWCoreItems.IRON_CORE_WOOD.get());
                output.accept(AWCoreItems.ROUGH_IRON.get());
                output.accept(AWCoreItems.FINE_IRON.get());
                output.accept(AWCoreItems.TEMPERED_IRON.get());
                output.accept(AWCoreItems.MINOR_ALLOY.get());
                output.accept(AWCoreItems.MAJOR_ALLOY.get());
                output.accept(AWCoreItems.ARMOR_STONE.get());
                output.accept(AWCoreItems.ARMOR_IRON.get());
                output.accept(AWCoreItems.ARMOR_OBSIDIAN.get());
                output.accept(AWCoreItems.VEHICLE_UPGRADE_SPEED.get());
                output.accept(AWCoreItems.VEHICLE_UPGRADE_AIM.get());
                output.accept(AWCoreItems.VEHICLE_UPGRADE_RELOAD.get());
                output.accept(AWCoreItems.VEHICLE_UPGRADE_POWER.get());
                output.accept(AWCoreItems.VEHICLE_UPGRADE_TURRET_PITCH.get());
                output.accept(AWCoreItems.VEHICLE_UPGRADE_PITCH_UP.get());
                output.accept(AWCoreItems.VEHICLE_UPGRADE_PITCH_DOWN.get());
                output.accept(AWCoreItems.AMMO_STONE_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_STONE_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_STONE_SHOT_30.get());
                output.accept(AWCoreItems.AMMO_STONE_SHOT_45.get());
                output.accept(AWCoreItems.AMMO_FLAME_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_FLAME_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_FLAME_SHOT_30.get());
                output.accept(AWCoreItems.AMMO_FLAME_SHOT_45.get());
                output.accept(AWCoreItems.AMMO_PEBBLE_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_PEBBLE_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_PEBBLE_SHOT_30.get());
                output.accept(AWCoreItems.AMMO_PEBBLE_SHOT_45.get());
                output.accept(AWCoreItems.AMMO_CLUSTER_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_CLUSTER_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_CLUSTER_SHOT_30.get());
                output.accept(AWCoreItems.AMMO_CLUSTER_SHOT_45.get());
                output.accept(AWCoreItems.AMMO_EXPLOSIVE_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_EXPLOSIVE_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_EXPLOSIVE_SHOT_30.get());
                output.accept(AWCoreItems.AMMO_EXPLOSIVE_SHOT_45.get());
                output.accept(AWCoreItems.AMMO_HIGH_EXPLOSIVE_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_HIGH_EXPLOSIVE_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_HIGH_EXPLOSIVE_SHOT_30.get());
                output.accept(AWCoreItems.AMMO_HIGH_EXPLOSIVE_SHOT_45.get());
                output.accept(AWCoreItems.AMMO_NAPALM_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_NAPALM_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_NAPALM_SHOT_30.get());
                output.accept(AWCoreItems.AMMO_NAPALM_SHOT_45.get());
                output.accept(AWCoreItems.AMMO_BALLISTA_BOLT.get());
            output.accept(AWCoreItems.AMMO_BALLISTA_BOLT_IRON.get());
            output.accept(AWCoreItems.AMMO_BALLISTA_BOLT_FLAME.get());
            output.accept(AWCoreItems.AMMO_BALLISTA_BOLT_EXPLOSIVE.get());
            output.accept(AWCoreItems.AMMO_HWACHA_ROCKET.get());
            output.accept(AWCoreItems.AMMO_HWACHA_ROCKET_FLAME.get());
            output.accept(AWCoreItems.AMMO_HWACHA_ROCKET_EXPLOSIVE.get());
            output.accept(AWCoreItems.AMMO_HWACHA_ROCKET_AIRBURST.get());
            output.accept(AWCoreItems.AMMO_IRON_SHOT_5.get());
                output.accept(AWCoreItems.AMMO_IRON_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_IRON_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_IRON_SHOT_25.get());
                output.accept(AWCoreItems.AMMO_GRAPE_SHOT_5.get());
                output.accept(AWCoreItems.AMMO_GRAPE_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_GRAPE_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_GRAPE_SHOT_25.get());
                output.accept(AWCoreItems.AMMO_CANISTER_SHOT_5.get());
                output.accept(AWCoreItems.AMMO_CANISTER_SHOT_10.get());
                output.accept(AWCoreItems.AMMO_CANISTER_SHOT_15.get());
                output.accept(AWCoreItems.AMMO_CANISTER_SHOT_25.get());
            })
            .build());
    public static final RegistryObject<CreativeModeTab> NPC = REGISTER.register("npc", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ancientwarfare.npc"))
            .icon(NpcSpawnerItem::createWorker)
            .displayItems((parameters, output) -> {
                output.accept(AWCoreItems.WOODEN_COMMAND_BATON.get());
                output.accept(AWCoreItems.STONE_COMMAND_BATON.get());
                output.accept(AWCoreItems.IRON_COMMAND_BATON.get());
                output.accept(AWCoreItems.GOLD_COMMAND_BATON.get());
                output.accept(AWCoreItems.DIAMOND_COMMAND_BATON.get());
                output.accept(AWCoreBlocks.TOWN_HALL.get());
                output.accept(AWCoreItems.WORK_ORDER.get());
                output.accept(AWCoreItems.ROUTING_ORDER.get());
                output.accept(AWCoreItems.TRADE_ORDER.get());
                output.accept(AWCoreItems.UPKEEP_ORDER.get());
                output.accept(AWCoreItems.COMBAT_ORDER.get());
                output.accept(AWCoreItems.WOODEN_SPEAR.get());
                output.accept(AWCoreItems.STONE_SPEAR.get());
                output.accept(AWCoreItems.IRON_SPEAR.get());
                output.accept(AWCoreItems.GOLDEN_SPEAR.get());
                output.accept(AWCoreItems.DIAMOND_SPEAR.get());
                output.accept(AWCoreItems.OBSIDIAN_SPEAR.get());
                output.accept(AWCoreItems.ICE_SPEAR.get());
                output.accept(AWCoreItems.WOODEN_HALBERD.get());
                output.accept(AWCoreItems.STONE_HALBERD.get());
                output.accept(AWCoreItems.IRON_HALBERD.get());
                output.accept(AWCoreItems.GOLDEN_HALBERD.get());
                output.accept(AWCoreItems.DIAMOND_HALBERD.get());
                output.accept(AWCoreItems.WOODEN_LANCE.get());
                output.accept(AWCoreItems.STONE_LANCE.get());
                output.accept(AWCoreItems.IRON_LANCE.get());
                output.accept(AWCoreItems.GOLDEN_LANCE.get());
                output.accept(AWCoreItems.DIAMOND_LANCE.get());
                output.accept(AWCoreItems.WOODEN_CLEAVER.get());
                output.accept(AWCoreItems.STONE_CLEAVER.get());
                output.accept(AWCoreItems.IRON_CLEAVER.get());
                output.accept(AWCoreItems.GOLDEN_CLEAVER.get());
                output.accept(AWCoreItems.DIAMOND_CLEAVER.get());
                output.accept(AWCoreItems.SICKLE.get());
                output.accept(AWCoreItems.PITCHFORK.get());
                output.accept(AWCoreItems.SCYTHE.get());
                output.accept(AWCoreItems.DEATH_SCYTHE.get());
                output.accept(AWCoreItems.GIANT_CLUB.get());
                output.accept(AWCoreItems.MACUAHUITL.get());
                output.accept(AWCoreItems.WOODEN_SHIELD.get());
                output.accept(AWCoreItems.STONE_SHIELD.get());
                output.accept(AWCoreItems.IRON_SHIELD.get());
                output.accept(AWCoreItems.GOLD_SHIELD.get());
                output.accept(AWCoreItems.DIAMOND_SHIELD.get());
                output.accept(AWCoreItems.SHIELD_TRIBAL_1.get());
                output.accept(AWCoreItems.SHIELD_TRIBAL_2.get());
                output.accept(AWCoreItems.SHIELD_ROUND_1.get());
                output.accept(AWCoreItems.SHIELD_ROUND_2.get());
                output.accept(AWCoreItems.SHIELD_ROUND_3.get());
                output.accept(AWCoreItems.SHIELD_ROUND_4.get());
                output.accept(AWCoreItems.SHIELD_ROUND_5.get());
                output.accept(AWCoreItems.SHIELD_ROUND_6.get());
                output.accept(AWCoreItems.SHIELD_WITCHBANE_1.get());
                output.accept(AWCoreItems.SHIELD_WITCHBANE_2.get());
                output.accept(AWCoreItems.SHIELD_BUFFLOKA.get());
                for (CoinMetal metal : CoinMetal.values()) {
                    output.accept(CoinItem.create(metal));
                }
                output.accept(AWCoreItems.FOOD_BUNDLE.get());
                for (BardInstrumentType type : BardInstrumentType.values()) {
                    output.accept(BardInstrumentItem.create(type));
                }
                output.accept(NpcSpawnerItem.createWorker());
                output.accept(NpcSpawnerItem.createCombat());
                output.accept(NpcSpawnerItem.createCourier());
                output.accept(NpcSpawnerItem.createTrader());
                output.accept(NpcSpawnerItem.createBard());
                output.accept(NpcSpawnerItem.createPriest());
                output.accept(NpcSpawnerItem.createSiegeEngineer());
                for (var stack : NpcSpawnerItem.createFactionCreativeStacks()) {
                    output.accept(stack);
                }
            })
            .build());

    public static final RegistryObject<CreativeModeTab> AUTOMATION = REGISTER.register("automation", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ancientwarfare.automation"))
            .icon(() -> AWCoreBlocks.CROP_FARM.get().asItem().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(AWCoreBlocks.CROP_FARM.get());
                output.accept(AWCoreBlocks.ANIMAL_FARM.get());
                output.accept(AWCoreBlocks.TREE_FARM.get());
                output.accept(AWCoreBlocks.FISH_FARM.get());
                output.accept(AWCoreBlocks.FRUIT_FARM.get());
                output.accept(AWCoreBlocks.QUARRY.get());
                output.accept(AWCoreBlocks.WAREHOUSE_CONTROL.get());
                output.accept(AWCoreBlocks.WAREHOUSE_STORAGE_SMALL.get());
                output.accept(AWCoreBlocks.WAREHOUSE_STORAGE_MEDIUM.get());
                output.accept(AWCoreBlocks.WAREHOUSE_STORAGE_LARGE.get());
                output.accept(AWCoreBlocks.WAREHOUSE_INTERFACE.get());
                output.accept(AWCoreBlocks.WAREHOUSE_CRAFTING.get());
                output.accept(AWCoreBlocks.AUTO_CRAFTING.get());
                output.accept(AWCoreBlocks.WAREHOUSE_STOCK_VIEWER.get());
                output.accept(AWCoreBlocks.WAREHOUSE_STOCK_LINKER.get());
                output.accept(AWCoreBlocks.TORQUE_SHAFT_LIGHT.get());
                output.accept(AWCoreBlocks.TORQUE_SHAFT_MEDIUM.get());
                output.accept(AWCoreBlocks.TORQUE_SHAFT_HEAVY.get());
                output.accept(AWCoreBlocks.TORQUE_JUNCTION_LIGHT.get());
                output.accept(AWCoreBlocks.TORQUE_JUNCTION_MEDIUM.get());
                output.accept(AWCoreBlocks.TORQUE_JUNCTION_HEAVY.get());
                output.accept(AWCoreBlocks.TORQUE_DISTRIBUTOR_LIGHT.get());
                output.accept(AWCoreBlocks.TORQUE_DISTRIBUTOR_MEDIUM.get());
                output.accept(AWCoreBlocks.TORQUE_DISTRIBUTOR_HEAVY.get());
                output.accept(AWCoreBlocks.HAND_CRANKED_GENERATOR.get());
                output.accept(AWCoreBlocks.STIRLING_GENERATOR.get());
                output.accept(AWCoreBlocks.WATERWHEEL_GENERATOR.get());
                output.accept(AWCoreBlocks.WINDMILL_GENERATOR.get());
                output.accept(AWCoreBlocks.WINDMILL_BLADE.get());
                output.accept(AWCoreBlocks.CHUNK_LOADER_SIMPLE.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_SIZE_MEDIUM.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_SIZE_LARGE.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_QUARRY_MEDIUM.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_QUARRY_LARGE.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_ENCHANTED_TOOLS_1.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_ENCHANTED_TOOLS_2.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_TOOL_QUALITY_1.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_TOOL_QUALITY_2.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_TOOL_QUALITY_3.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_BASIC_CHUNK_LOADER.get());
                output.accept(AWCoreItems.WORKSITE_UPGRADE_QUARRY_CHUNK_LOADER.get());
                output.accept(AWCoreBlocks.FLYWHEEL_CONTROLLER_LIGHT.get());
                output.accept(AWCoreBlocks.FLYWHEEL_CONTROLLER_MEDIUM.get());
                output.accept(AWCoreBlocks.FLYWHEEL_CONTROLLER_HEAVY.get());
                output.accept(AWCoreBlocks.FLYWHEEL_STORAGE_LIGHT.get());
                output.accept(AWCoreBlocks.FLYWHEEL_STORAGE_MEDIUM.get());
                output.accept(AWCoreBlocks.FLYWHEEL_STORAGE_HEAVY.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> STRUCTURE = REGISTER.register("structure", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ancientwarfare.structure"))
            .icon(() -> AWCoreBlocks.SCISSOR_SEAT.get().asItem().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(AWCoreItems.STRUCTURE_SCANNER.get());
                output.accept(AWCoreBlocks.STRUCTURE_SCANNER_BLOCK.get());
                output.accept(AWCoreBlocks.DRAFTING_STATION.get());
                output.accept(AWCoreBlocks.STRUCTURE_BUILDER_TICKED.get());
                output.accept(AWCoreBlocks.SCISSOR_SEAT.get());
                output.accept(AWCoreBlocks.TRIBAL_STOOL.get());
                output.accept(AWCoreBlocks.WOODEN_THRONE.get());
                output.accept(AWCoreBlocks.GOLDEN_IDOL.get());
                output.accept(AWCoreBlocks.GOLDEN_THRONE.get());
                output.accept(AWCoreBlocks.ORC_TOTEM_1.get());
                output.accept(AWCoreBlocks.ORC_TOTEM_2.get());
                output.accept(AWCoreBlocks.ORC_TOTEM_2_LIT.get());
                output.accept(AWCoreBlocks.GOBLIN_TOTEM_1.get());
                output.accept(AWCoreBlocks.GOBLIN_TOTEM_2.get());
                output.accept(AWCoreBlocks.GOBLIN_TOTEM_2_LIT.get());
                output.accept(AWCoreBlocks.IRON_CAGE.get());
                output.accept(AWCoreBlocks.GIBBET.get());
                output.accept(AWCoreBlocks.WOODEN_POST.get());
                output.accept(AWCoreBlocks.STOOL.get());
                output.accept(AWCoreBlocks.TABLE.get());
                output.accept(AWCoreBlocks.CHAIR.get());
                output.accept(AWCoreBlocks.BENCH.get());
                output.accept(AWCoreBlocks.TRIBAL_CHAIR.get());
                output.accept(AWCoreBlocks.ALTAR_LECTERN.get());
                output.accept(AWCoreBlocks.ALTAR_SUN.get());
                output.accept(AWCoreBlocks.FIRE_PIT.get());
                output.accept(AWCoreBlocks.FIRE_PIT_LOG.get());
                output.accept(AWCoreBlocks.FIRE_PIT_SQUARE.get());
                output.accept(AWCoreBlocks.BRAZIER_FLAME.get());
                output.accept(AWCoreBlocks.BRAZIER_EMBER.get());
                output.accept(AWCoreBlocks.COIN_STACK_COPPER.get());
                output.accept(AWCoreBlocks.COIN_STACK_SILVER.get());
                output.accept(AWCoreBlocks.COIN_STACK_GOLD.get());
                output.accept(AWCoreBlocks.COIN_STACK_ANCIENT.get());
                output.accept(AWCoreBlocks.STRETCHING_RACK.get());
                output.accept(AWCoreBlocks.GRAVESTONE_1.get());
                output.accept(AWCoreBlocks.GRAVESTONE_2.get());
                output.accept(AWCoreBlocks.GRAVESTONE_3.get());
                output.accept(AWCoreBlocks.GRAVESTONE_4.get());
                output.accept(AWCoreBlocks.GRAVESTONE_5.get());
                output.accept(AWCoreBlocks.GRAVESTONE_6.get());
                output.accept(AWCoreBlocks.GRAVESTONE_7.get());
                output.accept(AWCoreBlocks.GRAVESTONE_8.get());
                output.accept(AWCoreBlocks.ALTAR_SHORT_CLOTH.get());
                output.accept(AWCoreBlocks.ALTAR_LONG_CLOTH.get());
                output.accept(AWCoreBlocks.ALTAR_CANDLE.get());
                output.accept(AWCoreBlocks.STAKE.get());
                output.accept(AWCoreBlocks.TOTEM_PART_BASE.get());
                output.accept(AWCoreBlocks.TOTEM_PART_MID.get());
                output.accept(AWCoreBlocks.TOTEM_PART_MID_ALT.get());
                output.accept(AWCoreBlocks.TOTEM_PART_TOP.get());
                output.accept(AWCoreBlocks.TOTEM_PART_WINGS.get());
                output.accept(AWCoreBlocks.TOTEM_PART_IRMINSUL_BASE.get());
                output.accept(AWCoreBlocks.TOTEM_PART_IRMINSUL_MID.get());
                output.accept(AWCoreBlocks.TOTEM_PART_IRMINSUL_TOP.get());
                output.accept(AWCoreBlocks.TOTEM_PART_IRMINSUL_SIDE.get());
                output.accept(AWCoreBlocks.TOTEM_PART_ELEPHANT_BODY.get());
                output.accept(AWCoreBlocks.TOTEM_PART_ELEPHANT_LEFT.get());
                output.accept(AWCoreBlocks.TOTEM_PART_ELEPHANT_RIGHT.get());
                output.accept(AWCoreBlocks.XOLTEC_IDOL_BODY_LEFT.get());
                output.accept(AWCoreBlocks.XOLTEC_IDOL_BODY_RIGHT.get());
                output.accept(AWCoreBlocks.XOLTEC_IDOL_HEAD_LEFT.get());
                output.accept(AWCoreBlocks.XOLTEC_IDOL_HEAD_RIGHT.get());
                output.accept(AWCoreBlocks.LOOT_BASKET.get());
                output.accept(AWCoreBlocks.URN.get());
                output.accept(AWCoreBlocks.WOODEN_COFFIN.get());
                output.accept(AWCoreBlocks.STONE_COFFIN.get());
                output.accept(AWCoreBlocks.ADVANCED_LOOT_CHEST.get());
                output.accept(AWCoreBlocks.ADVANCED_SPAWNER.get());
                FactionRegistry.factionNames().stream().sorted().forEach(faction ->
                        output.accept(ProtectionFlagBlockItem.create(AWCoreBlocks.PROTECTION_FLAG.get(), faction)));
                output.accept(AWCoreItems.GATE_SPAWNER.get());
                output.accept(AWCoreItems.GATE_SPAWNER_IRON.get());
                output.accept(AWCoreItems.GATE_SPAWNER_SINGLE_WOOD.get());
                output.accept(AWCoreItems.GATE_SPAWNER_SINGLE_IRON.get());
                output.accept(AWCoreItems.GATE_SPAWNER_DOUBLE_WOOD.get());
                output.accept(AWCoreItems.GATE_SPAWNER_DOUBLE_IRON.get());
                output.accept(AWCoreItems.GATE_SPAWNER_DRAWBRIDGE.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> AWS_TEMPLATES = REGISTER.register("aws_templates", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ancientwarfare.aws_templates"))
            .icon(() -> AwsTemplateBlockItem.create(AWCoreBlocks.UNDEAD_CEMETERY_FILL_SKULL_1.get(), AwsTemplateIndex.defaultTemplate()))
            .displayItems((parameters, output) -> {
                var templates = AwsTemplateIndex.allTemplates();
                if (templates.isEmpty()) {
                    output.accept(AWCoreBlocks.UNDEAD_CEMETERY_FILL_SKULL_1.get());
                }
                for (String template : templates) {
                    output.accept(AwsTemplateBlockItem.create(AWCoreBlocks.UNDEAD_CEMETERY_FILL_SKULL_1.get(), template));
                }
            })
            .build());

    public static final RegistryObject<CreativeModeTab> AWT_TOWNS = REGISTER.register("awt_towns", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ancientwarfare.awt_towns"))
            .icon(() -> AwtTownBlockItem.create(AWCoreBlocks.AWT_TOWN_MARKER.get(), AwtTemplateIndex.defaultTemplate()))
            .displayItems((parameters, output) -> {
                var templates = AwtTemplateIndex.allTemplates();
                if (templates.isEmpty()) {
                    output.accept(AWCoreBlocks.AWT_TOWN_MARKER.get());
                }
                for (String template : templates) {
                    output.accept(AwtTownBlockItem.create(AWCoreBlocks.AWT_TOWN_MARKER.get(), template));
                }
            })
            .build());

    private AWCoreCreativeTabs() {}
}







