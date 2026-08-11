package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.entity.BardNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.CombatNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.CourierNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionArcherNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionArcherEliteNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionBardNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionCavalryNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionCivilianFemaleNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionCivilianMaleNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionLeaderEliteNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionLeaderNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionMountedArcherNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionPriestNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSiegeEngineerNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSpellcasterNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSoldierNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionSoldierEliteNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.FactionTraderNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.NpcBaseEntity;
import net.shadowmage.ancientwarfare.core.entity.PriestNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.SiegeEngineerNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.TraderNpcEntity;
import net.shadowmage.ancientwarfare.core.entity.WorkerNpcEntity;
import org.joml.Matrix4f;
import org.joml.Matrix3f;

import java.util.ArrayList;
import java.util.List;

public final class AWCoreClientEntityRenderers {
    private AWCoreClientEntityRenderers() {}

    public static void registerRenderers() {
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("chest_pushcart")), ChestPushcartGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("ballista_mobile")), BallistaMobileGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("ballista_boat")), BallistaBoatGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("ballista_turret_stand")), BallistaTurretStandGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("ballista_stand_fixed")), BallistaTurretStandGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("ballista_bolt")), BallistaBoltRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("trebuchet_mobile")), TrebuchetMobileGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("trebuchet_fixed")), TrebuchetFixedGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("trebuchet_turret")), TrebuchetTurretGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("giant_trebuchet")), GiantTrebuchetGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("catapult_mobile")), CatapultMobileGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("catapult_turret_stand")), CatapultTurretStandGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("catapult_boat")), CatapultBoatGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("transport_boat")), TransportBoatGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("catapult_shot")), CatapultShotRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("cannon_turret_stand")), CannonTurretStandGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("cannon_mobile")), CannonMobileGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("cannon_shot")), CannonShotRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("battering_ram")), BatteringRamGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("hwacha")), HwachaGeoRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.id("hwacha_rocket")), HwachaRocketRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.DYNAMIC_GATE), GateEntityRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.WORKER_NPC), WorkerRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.COMBAT_NPC), CombatRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.COURIER_NPC), CourierRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.TRADER_NPC), TraderRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.BARD_NPC), BardRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.PRIEST_NPC), PriestRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.SIEGE_ENGINEER_NPC), SiegeEngineerRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_SOLDIER_NPC), FactionSoldierRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_SOLDIER_ELITE_NPC), FactionSoldierEliteRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_ARCHER_NPC), FactionArcherRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_ARCHER_ELITE_NPC), FactionArcherEliteRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_CAVALRY_NPC), FactionCavalryRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_MOUNTED_ARCHER_NPC), FactionMountedArcherRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_LEADER_NPC), FactionLeaderRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_LEADER_ELITE_NPC), FactionLeaderEliteRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_SIEGE_ENGINEER_NPC), FactionSiegeEngineerRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_CIVILIAN_MALE_NPC), FactionCivilianMaleRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_CIVILIAN_FEMALE_NPC), FactionCivilianFemaleRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_PRIEST_NPC), FactionPriestRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_SPELLCASTER_NPC), FactionSpellcasterRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_BARD_NPC), FactionBardRenderer::new);
        EntityRenderers.register(AWCoreRegistryAccess.entityType(AWCoreIds.FACTION_TRADER_NPC), FactionTraderRenderer::new);
    }

    private abstract static class BaseNpcRenderer<T extends NpcBaseEntity> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final HumanoidModel<T> wideModel;
        private final HumanoidModel<T> slimModel;

        private BaseNpcRenderer(EntityRendererProvider.Context context, HumanoidModel<T> wideModel, HumanoidModel<T> slimModel) {
            super(context, wideModel, 0.5F);
            this.wideModel = wideModel;
            this.slimModel = slimModel;
            addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
            addLayer(new HumanoidArmorLayer<>(
                    this,
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                    context.getModelManager()));
        }

        @Override
        public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
            model = entity.isAlexModel() ? slimModel : wideModel;
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            renderStatusIcons(entity, poseStack, bufferSource, packedLight);
        }

        private void renderStatusIcons(T entity, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
            if (entityRenderDispatcher.camera == null
                    || entityRenderDispatcher.distanceToSqr(entity) > 64.0D * 64.0D
                    || Minecraft.getInstance().player == null
                    || !Minecraft.getInstance().player.hasLineOfSight(entity)) {
                return;
            }

            List<ResourceLocation> icons = statusIcons(entity.getStatusIconFlags());
            if (icons.isEmpty()) {
                return;
            }

            // The 1.12 renderer used 16x16 icons, a 20-pixel stride, and a
            // 1.6 multiplier on the base 1/60 world scale.
            float scale = 0.016666668F * 1.6F;
            float startX = -(icons.size() * 10.0F / 2.0F) * scale;
            float y = entity.getBbHeight() + 0.5F;
            poseStack.pushPose();
            poseStack.translate(0.0D, y, 0.0D);
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            poseStack.scale(-scale, -scale, scale);
            VertexConsumer consumer;
            for (int i = 0; i < icons.size(); i++) {
                ResourceLocation icon = icons.get(i);
                consumer = bufferSource.getBuffer(RenderType.entityTranslucent(icon));
                float x = startX / scale + i * 20.0F;
                drawIcon(poseStack, consumer, x, -16.0F, packedLight);
            }
            poseStack.popPose();
        }

        private List<ResourceLocation> statusIcons(int flags) {
            List<ResourceLocation> icons = new ArrayList<>();
            addIcon(icons, flags, NpcBaseEntity.STATUS_ATTACK, "task_attack");
            addIcon(icons, flags, NpcBaseEntity.STATUS_UPKEEP, "task_upkeep");
            addIcon(icons, flags, NpcBaseEntity.STATUS_UPKEEP_2, "task_upkeep2");
            addIcon(icons, flags, NpcBaseEntity.STATUS_HOME, "task_home");
            addIcon(icons, flags, NpcBaseEntity.STATUS_WORK, "task_work");
            addIcon(icons, flags, NpcBaseEntity.STATUS_PATROL, "task_patrol");
            addIcon(icons, flags, NpcBaseEntity.STATUS_GUARD, "task_guard");
            addIcon(icons, flags, NpcBaseEntity.STATUS_FOLLOW, "task_follow");
            addIcon(icons, flags, NpcBaseEntity.STATUS_WANDER, "task_wander");
            addIcon(icons, flags, NpcBaseEntity.STATUS_MOVE, "task_move");
            addIcon(icons, flags, NpcBaseEntity.STATUS_ALARM, "task_alarm");
            addIcon(icons, flags, NpcBaseEntity.STATUS_FLEE, "task_flee");
            addIcon(icons, flags, NpcBaseEntity.STATUS_SLEEP, "task_sleep");
            addIcon(icons, flags, NpcBaseEntity.STATUS_RAIN, "task_rain");
            return icons;
        }

        private void addIcon(List<ResourceLocation> icons, int flags, int flag, String name) {
            if ((flags & flag) != 0) icons.add(aiIcon(name));
        }

        private ResourceLocation aiIcon(String name) {
            return AWCoreIds.id("textures/entity/npc/ai/" + name + ".png");
        }

        private void drawIcon(PoseStack poseStack, VertexConsumer consumer, float x, float y, int packedLight) {
            PoseStack.Pose pose = poseStack.last();
            Matrix4f matrix = pose.pose();
            Matrix3f normal = pose.normal();
            float left = x - 8.0F;
            float right = x + 8.0F;
            float top = y;
            float bottom = y + 16.0F;
            iconVertex(consumer, matrix, normal, left, bottom, 0.0F, 1.0F, 1.0F, packedLight);
            iconVertex(consumer, matrix, normal, right, bottom, 1.0F, 1.0F, 1.0F, packedLight);
            iconVertex(consumer, matrix, normal, right, top, 1.0F, 0.0F, 1.0F, packedLight);
            iconVertex(consumer, matrix, normal, left, top, 0.0F, 0.0F, 1.0F, packedLight);
        }

        private void iconVertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                                float x, float y, float u, float v, float normalZ, int packedLight) {
            consumer.vertex(matrix, x, y, 0.0F)
                    .color(255, 255, 255, 255)
                    .uv(u, v)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(packedLight)
                    .normal(normal, 0.0F, 0.0F, normalZ)
                    .endVertex();
        }
    }

    private static class WorkerRenderer extends BaseNpcRenderer<WorkerNpcEntity> {
        private WorkerRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(WorkerNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class CombatRenderer extends BaseNpcRenderer<CombatNpcEntity> {
        private CombatRenderer(EntityRendererProvider.Context context) {
            super(context, new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(CombatNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class CourierRenderer extends BaseNpcRenderer<CourierNpcEntity> {
        private CourierRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(CourierNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class TraderRenderer extends BaseNpcRenderer<TraderNpcEntity> {
        private TraderRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(TraderNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class BardRenderer extends BaseNpcRenderer<BardNpcEntity> {
        private BardRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(BardNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class PriestRenderer extends BaseNpcRenderer<PriestNpcEntity> {
        private PriestRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(PriestNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class SiegeEngineerRenderer extends BaseNpcRenderer<SiegeEngineerNpcEntity> {
        private SiegeEngineerRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(SiegeEngineerNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionSoldierRenderer extends BaseNpcRenderer<FactionSoldierNpcEntity> {
        private FactionSoldierRenderer(EntityRendererProvider.Context context) {
            super(context, new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionSoldierNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionSoldierEliteRenderer extends BaseNpcRenderer<FactionSoldierEliteNpcEntity> {
        private FactionSoldierEliteRenderer(EntityRendererProvider.Context context) {
            super(context, new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionSoldierEliteNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionArcherRenderer extends BaseNpcRenderer<FactionArcherNpcEntity> {
        private FactionArcherRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionArcherNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionArcherEliteRenderer extends BaseNpcRenderer<FactionArcherEliteNpcEntity> {
        private FactionArcherEliteRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionArcherEliteNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionCavalryRenderer extends BaseNpcRenderer<FactionCavalryNpcEntity> {
        private FactionCavalryRenderer(EntityRendererProvider.Context context) {
            super(context, new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionCavalryNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionMountedArcherRenderer extends BaseNpcRenderer<FactionMountedArcherNpcEntity> {
        private FactionMountedArcherRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionMountedArcherNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionLeaderRenderer extends BaseNpcRenderer<FactionLeaderNpcEntity> {
        private FactionLeaderRenderer(EntityRendererProvider.Context context) {
            super(context, new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionLeaderNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionLeaderEliteRenderer extends BaseNpcRenderer<FactionLeaderEliteNpcEntity> {
        private FactionLeaderEliteRenderer(EntityRendererProvider.Context context) {
            super(context, new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new ShieldingHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionLeaderEliteNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionSiegeEngineerRenderer extends BaseNpcRenderer<FactionSiegeEngineerNpcEntity> {
        private FactionSiegeEngineerRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionSiegeEngineerNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionCivilianMaleRenderer extends BaseNpcRenderer<FactionCivilianMaleNpcEntity> {
        private FactionCivilianMaleRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionCivilianMaleNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionCivilianFemaleRenderer extends BaseNpcRenderer<FactionCivilianFemaleNpcEntity> {
        private FactionCivilianFemaleRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionCivilianFemaleNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionPriestRenderer extends BaseNpcRenderer<FactionPriestNpcEntity> {
        private FactionPriestRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionPriestNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionSpellcasterRenderer extends BaseNpcRenderer<FactionSpellcasterNpcEntity> {
        private FactionSpellcasterRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionSpellcasterNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionBardRenderer extends BaseNpcRenderer<FactionBardNpcEntity> {
        private FactionBardRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionBardNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class FactionTraderRenderer extends BaseNpcRenderer<FactionTraderNpcEntity> {
        private FactionTraderRenderer(EntityRendererProvider.Context context) {
            super(context, new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), new NpcHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)));
        }

        @Override
        public ResourceLocation getTextureLocation(FactionTraderNpcEntity entity) {
            return NpcSkinRegistry.textureFor(entity);
        }
    }

    private static class ShieldingHumanoidModel<T extends NpcBaseEntity> extends NpcHumanoidModel<T> {
        private ShieldingHumanoidModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        }
    }
}




