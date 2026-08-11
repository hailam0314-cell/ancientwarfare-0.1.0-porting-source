package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.block.TorqueGeneratorBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueGeneratorKind;
import net.shadowmage.ancientwarfare.core.tile.TorqueGeneratorBlockEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class WaterwheelGeneratorRenderer implements BlockEntityRenderer<TorqueGeneratorBlockEntity> {
    // TextureAtlasSprite coordinates are normalized to a 16x16 sprite grid.
    private static final UvRegion WOOD_UV = new UvRegion(0.0F, 0.0F, 16.0F, 16.0F);
    private static final UvRegion SAIL_UV = new UvRegion(0.0F, 0.0F, 16.0F, 16.0F);

    public WaterwheelGeneratorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TorqueGeneratorBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (blockEntity.getLevel() == null
                || !(blockEntity.getBlockState().getBlock() instanceof TorqueGeneratorBlock block)) {
            return;
        }

        TorqueGeneratorKind kind = block.getKind();
        if (kind != TorqueGeneratorKind.WATERWHEEL && kind != TorqueGeneratorKind.WINDMILL) {
            return;
        }

        TextureAtlasSprite texture = sprite();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.cutout());
        Direction facing = blockEntity.getBlockState().getValue(TorqueGeneratorBlock.FACING);

        if (kind == TorqueGeneratorKind.WINDMILL) {
            renderWindmill(blockEntity, consumer, poseStack, facing, packedLight, partialTick);
            return;
        }

        // Keep the wheel still until the generator has a valid water setup.
        float angle = blockEntity.hasValidWaterwheelStructureForRender()
                ? ((blockEntity.getLevel().getGameTime() + partialTick) * 5.0F) % 360.0F
                : 0.0F;

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawFor(facing)));

        renderBase(consumer, poseStack, texture, packedLight);

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(angle));
        renderAxle(consumer, poseStack, texture, packedLight);
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.0D, -0.82D);
        renderWheel(consumer, poseStack, texture, packedLight);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.0D, 0.34D);
        renderGear(consumer, poseStack, texture, packedLight);
        poseStack.popPose();
        poseStack.popPose();

        poseStack.popPose();
    }

    private void renderWindmill(TorqueGeneratorBlockEntity blockEntity, VertexConsumer consumer, PoseStack poseStack, Direction facing, int packedLight, float partialTick) {
        TextureAtlasSprite frameTexture = windmillGeneratorSprite();
        TextureAtlasSprite bladeTexture = windmillBladeSprite();
        int bladeCount = blockEntity.countWindmillBladesForRender();
        boolean valid = bladeCount >= 8;
        float angle = valid ? ((blockEntity.getLevel().getGameTime() + partialTick) * 7.5F) % 360.0F : 0.0F;
        float bladeScale = Mth.clampedMap(bladeCount, 8.0F, 48.0F, 0.72F, 1.42F);

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawFor(facing)));

        renderWindmillBlock(consumer, poseStack, frameTexture, packedLight);
        if (valid) {
            poseStack.pushPose();
            poseStack.translate(0.0D, 0.0D, -0.58D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(angle));
            renderWindmillRotor(consumer, poseStack, frameTexture, bladeTexture, packedLight, bladeScale);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private void renderWindmillBlock(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite texture, int packedLight) {
        renderCuboid(poseStack, consumer, texture, -0.425F, -0.7875F, -0.3F, 0.425F, -0.6875F, 0.45F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.45F, -0.6875F, -0.2375F, -0.34375F, -0.5625F, 0.48125F, packedLight);
        renderCuboid(poseStack, consumer, texture, 0.34375F, -0.6875F, -0.2375F, 0.45F, -0.5625F, 0.48125F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.2375F, -0.58125F, 0.2375F, 0.2375F, -0.05F, 0.5F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.28125F, -0.05625F, 0.2125F, 0.28125F, 0.04375F, 0.525F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.28125F, -0.625F, 0.2125F, 0.28125F, -0.53125F, 0.525F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.375F, -0.575F, -0.2F, -0.25625F, 0.125F, -0.0625F, packedLight);
        renderCuboid(poseStack, consumer, texture, 0.25625F, -0.575F, -0.2F, 0.375F, 0.125F, -0.0625F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.4F, 0.09375F, -0.225F, 0.4F, 0.2375F, -0.0375F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.3875F, -0.5375F, -0.21875F, 0.3875F, -0.425F, -0.04375F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.2125F, -0.5125F, -0.7125F, 0.2125F, -0.0625F, -0.3125F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.1375F, -0.4375F, -0.76875F, 0.1375F, -0.1375F, -0.7F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.1F, -0.4F, -0.84375F, 0.1F, -0.175F, -0.74375F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.14375F, -0.5125F, 0.4875F, 0.14375F, -0.1875F, 0.75F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.08125F, -0.4375F, 0.73125F, 0.08125F, -0.2625F, 1.03125F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.175F, 0.05F, 0.1125F, 0.175F, 0.15F, 0.40625F, packedLight);
        renderRotatedCuboidZ(consumer, poseStack, texture, -0.325F, -0.5375F, -0.125F, -0.25F, 0.0125F, 0.35F, -16.0F, -0.2875F, -0.2625F, 0.1125F, packedLight);
        renderRotatedCuboidZ(consumer, poseStack, texture, 0.25F, -0.5375F, -0.125F, 0.325F, 0.0125F, 0.35F, 16.0F, 0.2875F, -0.2625F, 0.1125F, packedLight);
    }

    private void renderWindmillRotor(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite frameTexture, TextureAtlasSprite bladeTexture, int packedLight, float bladeScale) {
        renderCuboid(poseStack, consumer, frameTexture, -0.12F, -0.12F, -0.08F, 0.12F, 0.12F, 0.08F, packedLight);
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 90.0F));
            renderCuboid(poseStack, consumer, frameTexture, -0.04F, 0.08F, -0.035F, 0.04F, 1.55F * bladeScale, 0.035F, packedLight);
            renderCuboid(poseStack, consumer, bladeTexture, 0.06F, 0.36F * bladeScale, -0.025F, 0.38F, 1.48F * bladeScale, 0.025F, packedLight);
            poseStack.popPose();
        }
    }

    private void renderRotatedCuboidZ(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite texture,
                                      float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                                      float angle, float originX, float originY, float originZ, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(originX, originY, originZ);
        poseStack.mulPose(Axis.ZP.rotationDegrees(angle));
        poseStack.translate(-originX, -originY, -originZ);
        renderCuboid(poseStack, consumer, texture, minX, minY, minZ, maxX, maxY, maxZ, packedLight);
        poseStack.popPose();
    }

    private void renderBase(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite texture, int packedLight) {
        renderCuboid(poseStack, consumer, texture, -0.5F, -0.5F, -0.5F, 0.5F, -0.4375F, 0.5F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.1875F, -0.4375F, -0.42F, 0.1875F, 0.1875F, -0.3F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.42F, -0.4375F, -0.42F, -0.3F, 0.4375F, -0.3F, packedLight);
        renderCuboid(poseStack, consumer, texture, 0.3F, -0.4375F, -0.42F, 0.42F, 0.4375F, -0.3F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.42F, 0.375F, -0.42F, 0.42F, 0.5F, -0.3F, packedLight);
    }

    private void renderAxle(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite texture, int packedLight) {
        renderCuboid(poseStack, consumer, texture, -0.08F, -0.08F, -1.28F, 0.08F, 0.08F, 0.54F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.13F, -0.13F, -0.92F, 0.13F, 0.13F, -0.72F, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.12F, -0.12F, 0.22F, 0.12F, 0.12F, 0.46F, packedLight);
    }

    private void renderWheel(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite texture, int packedLight) {
        renderCuboid(poseStack, consumer, texture, -0.08F, -0.08F, -0.1F, 0.08F, 0.08F, 0.1F, packedLight);
        for (int i = 0; i < 8; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 45.0F));
            renderCuboid(poseStack, consumer, texture, -0.045F, 0.08F, -0.08F, 0.045F, 0.95F, 0.08F, packedLight);
            renderCuboid(poseStack, consumer, texture, -0.24F, 0.82F, -0.11F, 0.24F, 1.04F, 0.11F, packedLight);
            poseStack.popPose();
        }
        renderRing(consumer, poseStack, texture, 0.82F, packedLight);
        renderRing(consumer, poseStack, texture, 1.04F, packedLight);
    }

    private void renderGear(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite texture, int packedLight) {
        renderCuboid(poseStack, consumer, texture, -0.11F, -0.11F, -0.08F, 0.11F, 0.11F, 0.08F, packedLight);
        renderRing(consumer, poseStack, texture, 0.34F, packedLight);
        renderRing(consumer, poseStack, texture, 0.48F, packedLight);
        for (int i = 0; i < 12; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 30.0F));
            renderCuboid(poseStack, consumer, texture, -0.07F, 0.45F, -0.1F, 0.07F, 0.62F, 0.1F, packedLight);
            renderCuboid(poseStack, consumer, texture, -0.035F, 0.11F, -0.065F, 0.035F, 0.43F, 0.065F, packedLight);
            poseStack.popPose();
        }
    }

    private void renderRing(VertexConsumer consumer, PoseStack poseStack, TextureAtlasSprite texture, float radius, int packedLight) {
        for (int i = 0; i < 16; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 22.5F));
            renderCuboid(poseStack, consumer, texture, -0.11F, radius - 0.035F, -0.09F, 0.11F, radius + 0.035F, 0.09F, packedLight);
            poseStack.popPose();
        }
    }

    private float yawFor(Direction facing) {
        return switch (facing) {
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            case EAST -> 90.0F;
            default -> 0.0F;
        };
    }

    private TextureAtlasSprite sprite() {
        ResourceLocation texture = new ResourceLocation(AncientWarfareCore.MOD_ID, "block/automation/waterwheel_generator");
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);
    }

    private TextureAtlasSprite windmillGeneratorSprite() {
        ResourceLocation texture = new ResourceLocation(AncientWarfareCore.MOD_ID, "block/automation/windmill_generator");
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);
    }

    private TextureAtlasSprite windmillBladeSprite() {
        ResourceLocation texture = new ResourceLocation(AncientWarfareCore.MOD_ID, "block/automation/windmill_blade");
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);
    }

    private void renderCuboid(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite sprite,
                              float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int packedLight) {
        PoseStack.Pose pose = poseStack.last();
        int light = packedLight == 0 ? LightTexture.FULL_BRIGHT : packedLight;
        quad(pose, consumer, sprite, WOOD_UV, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0, 0, 1, light);
        quad(pose, consumer, sprite, WOOD_UV, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0, 0, -1, light);
        quad(pose, consumer, sprite, WOOD_UV, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0, 1, 0, light);
        quad(pose, consumer, sprite, WOOD_UV, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0, -1, 0, light);
        quad(pose, consumer, sprite, WOOD_UV, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1, 0, 0, light);
        quad(pose, consumer, sprite, WOOD_UV, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1, 0, 0, light);
    }

    private void quad(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, UvRegion uv,
                      float x1, float y1, float z1, float x2, float y2, float z2,
                      float x3, float y3, float z3, float x4, float y4, float z4,
                      float normalX, float normalY, float normalZ, int packedLight) {
        vertex(pose, consumer, sprite, x1, y1, z1, uv.u0, uv.v0, normalX, normalY, normalZ, packedLight);
        vertex(pose, consumer, sprite, x2, y2, z2, uv.u1, uv.v0, normalX, normalY, normalZ, packedLight);
        vertex(pose, consumer, sprite, x3, y3, z3, uv.u1, uv.v1, normalX, normalY, normalZ, packedLight);
        vertex(pose, consumer, sprite, x4, y4, z4, uv.u0, uv.v1, normalX, normalY, normalZ, packedLight);
    }

    private void vertex(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite,
                        float x, float y, float z, float u, float v,
                        float normalX, float normalY, float normalZ, int packedLight) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(sprite.getU(u), sprite.getV(v))
                .uv2(packedLight)
                .normal(normal, normalX, normalY, normalZ)
                .endVertex();
    }

    @Override
    public int getViewDistance() {
        return Mth.ceil(96.0F);
    }

    private record UvRegion(float u0, float v0, float u1, float v1) {
    }
}
