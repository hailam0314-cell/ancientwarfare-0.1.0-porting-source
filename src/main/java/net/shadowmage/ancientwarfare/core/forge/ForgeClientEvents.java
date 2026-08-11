package net.shadowmage.ancientwarfare.core.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.client.AWCoreClientEntityRenderers;
import net.shadowmage.ancientwarfare.core.client.AWCoreClientScreens;
import net.shadowmage.ancientwarfare.core.client.BardMusicLibrary;
import net.shadowmage.ancientwarfare.core.client.FlywheelStorageRenderer;
import net.shadowmage.ancientwarfare.core.client.FlywheelControllerGeoRenderer;
import net.shadowmage.ancientwarfare.core.client.HandCrankedGeneratorGeoRenderer;
import net.shadowmage.ancientwarfare.core.client.ProtectionFlagRenderer;
import net.shadowmage.ancientwarfare.core.client.TorqueTransportMixedRenderer;
import net.shadowmage.ancientwarfare.core.client.TorqueGeneratorGeoRenderer;
import net.shadowmage.ancientwarfare.core.client.WindmillBladeGeoRenderer;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.npc.BardInstrumentType;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcDefaultsRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.item.BardInstrumentItem;
import net.shadowmage.ancientwarfare.core.item.CoinItem;
import net.shadowmage.ancientwarfare.core.item.NpcSpawnerItem;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlocks;

@Mod.EventBusSubscriber(modid = AncientWarfareCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeClientEvents {
    private ForgeClientEvents() {}

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            AWCoreClientScreens.registerScreens();
            AWCoreClientEntityRenderers.registerRenderers();
            BlockEntityRenderers.register(AWCoreBlockEntities.TORQUE_TRANSPORT.get(), TorqueTransportMixedRenderer::new);
            BlockEntityRenderers.register(AWCoreBlockEntities.FLYWHEEL_STORAGE.get(), FlywheelStorageRenderer::new);
            BlockEntityRenderers.register(AWCoreBlockEntities.FLYWHEEL_CONTROLLER.get(), context -> new FlywheelControllerGeoRenderer());
            BlockEntityRenderers.register(AWCoreBlockEntities.TORQUE_GENERATOR.get(), context -> new TorqueGeneratorGeoRenderer());
            BlockEntityRenderers.register(AWCoreBlockEntities.HAND_CRANKED_GENERATOR.get(), context -> new HandCrankedGeneratorGeoRenderer());
            BlockEntityRenderers.register(AWCoreBlockEntities.WINDMILL_BLADE.get(), context -> new WindmillBladeGeoRenderer());
            BlockEntityRenderers.register(AWCoreBlockEntities.PROTECTION_FLAG.get(), ProtectionFlagRenderer::new);
            BardMusicLibrary.musicFolder();
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.TOWN_HALL.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.IRON_CAGE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.GIBBET.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.FIRE_PIT.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.FIRE_PIT_LOG.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.FIRE_PIT_SQUARE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.BRAZIER_FLAME.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.BRAZIER_EMBER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.STRETCHING_RACK.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.ALTAR_SHORT_CLOTH.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.ALTAR_LONG_CLOTH.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.ALTAR_CANDLE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.STAKE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.TOTEM_PART_WINGS.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.TOTEM_PART_IRMINSUL_SIDE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.TOTEM_PART_ELEPHANT_BODY.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.TOTEM_PART_ELEPHANT_LEFT.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.TOTEM_PART_ELEPHANT_RIGHT.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(AWCoreBlocks.ADVANCED_SPAWNER.get(), RenderType.cutout());
            ItemProperties.register(AWCoreItems.BARD_INSTRUMENT.get(), AWCoreIds.id("instrument"), (stack, level, entity, seed) -> {
                BardInstrumentType type = BardInstrumentItem.getType(stack);
                return switch (type) {
                    case LUTE -> 0.0F;
                    case FLUTE -> 0.25F;
                    case HARP -> 0.5F;
                    case DRUM -> 0.75F;
                };
            });
            ItemProperties.register(AWCoreItems.NPC_SPAWNER.get(), AWCoreIds.id("npc_type"), (stack, level, entity, seed) -> {
                String type = NpcSpawnerItem.getNpcType(stack);
                return switch (type) {
                    case NpcSpawnerItem.FACTION_TYPE -> NpcSpawnerItem.getFactionRoleIconValue(stack);
                    case NpcDefinitionRegistry.COMBAT -> 0.1F;
                    case NpcDefinitionRegistry.COURIER -> 0.2F;
                    case NpcDefinitionRegistry.TRADER -> 0.3F;
                    case NpcDefinitionRegistry.BARD -> 0.4F;
                    case NpcDefinitionRegistry.PRIEST -> 0.5F;
                    case NpcDefinitionRegistry.SIEGE_ENGINEER -> 1.2F;
                    default -> 0.0F;
                };
            });
        });
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? CoinItem.getMetal(stack).color() : 0xFFFFFF, AWCoreItems.COIN.get());
        event.register((stack, tintIndex) -> {
            if (!NpcSpawnerItem.isFactionSpawner(stack)) {
                return 0xFFFFFF;
            }
            if (tintIndex == 1) {
                return FactionNpcDefaultsRegistry.factionColor(NpcSpawnerItem.getFaction(stack));
            }
            if (tintIndex == 2) {
                return 0xEF5757;
            }
            return 0xFFFFFF;
        }, AWCoreItems.NPC_SPAWNER.get());
    }
}

