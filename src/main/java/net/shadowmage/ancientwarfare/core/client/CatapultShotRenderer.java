package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.CatapultShotEntity;
import net.shadowmage.ancientwarfare.core.item.CatapultAmmoType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class CatapultShotRenderer extends EntityRenderer<CatapultShotEntity> {
    private static final ResourceLocation TEXTURE = AWCoreIds.id("textures/entity/projectile/ballista_bolt.png");

    public CatapultShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CatapultShotEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float size = sizeForWeight(entity.getAmmoType().weight());
        int color = colorForKind(entity.getAmmoType().kind());
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        renderCuboid(poseStack, consumer, -size, -size, -size, size, size, size, color, packedLight);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(CatapultShotEntity entity) {
        return TEXTURE;
    }

    private static float sizeForWeight(int weight) {
        return switch (weight) {
            case 45 -> 0.42F;
            case 30 -> 0.34F;
            case 15 -> 0.27F;
            default -> 0.22F;
        };
    }

    private static int colorForKind(CatapultAmmoType.Kind kind) {
        return switch (kind) {
            case STONE -> 0x77746B;
            case FLAME -> 0xD94A1E;
            case PEBBLE -> 0xA9A59A;
            case CLUSTER -> 0x5F5B52;
            case EXPLOSIVE -> 0xE28A22;
            case HIGH_EXPLOSIVE -> 0xF2B447;
            case NAPALM -> 0xB63A18;
        };
    }

    private static void renderCuboid(PoseStack poseStack, VertexConsumer consumer,
                                     float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                                     int color, int packedLight) {
        PoseStack.Pose pose = poseStack.last();
        quad(pose, consumer, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0, 0, 1, color, packedLight);
        quad(pose, consumer, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0, 0, -1, color, packedLight);
        quad(pose, consumer, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0, 1, 0, color, packedLight);
        quad(pose, consumer, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0, -1, 0, color, packedLight);
        quad(pose, consumer, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1, 0, 0, color, packedLight);
        quad(pose, consumer, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1, 0, 0, color, packedLight);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer consumer,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float normalX, float normalY, float normalZ, int color, int packedLight) {
        vertex(pose, consumer, x1, y1, z1, 0.0F, 0.0F, normalX, normalY, normalZ, color, packedLight);
        vertex(pose, consumer, x2, y2, z2, 1.0F, 0.0F, normalX, normalY, normalZ, color, packedLight);
        vertex(pose, consumer, x3, y3, z3, 1.0F, 1.0F, normalX, normalY, normalZ, color, packedLight);
        vertex(pose, consumer, x4, y4, z4, 0.0F, 1.0F, normalX, normalY, normalZ, color, packedLight);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer,
                               float x, float y, float z, float u, float v,
                               float normalX, float normalY, float normalZ, int color, int packedLight) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, x, y, z)
                .color((color >> 16) & 255, (color >> 8) & 255, color & 255, 255)
                .uv(u, v)
                .overlayCoords(0)
                .uv2(packedLight)
                .normal(normal, normalX, normalY, normalZ)
                .endVertex();
    }
}
