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
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.block.HandCrankedGeneratorBlock;
import net.shadowmage.ancientwarfare.core.tile.HandCrankedGeneratorBlockEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class HandCrankedGeneratorRenderer implements BlockEntityRenderer<HandCrankedGeneratorBlockEntity> {
    // TextureAtlasSprite coordinates are normalized to a 16x16 sprite grid,
    // regardless of the source PNG resolution.
    private static final UvRegion ALL_UV = new UvRegion(0.0F, 0.0F, 16.0F, 16.0F);

    public HandCrankedGeneratorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(HandCrankedGeneratorBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (blockEntity.getLevel() == null) {
            return;
        }
        BlockState state = blockEntity.getBlockState();
        Direction facing = state.hasProperty(HandCrankedGeneratorBlock.FACING) ? state.getValue(HandCrankedGeneratorBlock.FACING) : Direction.NORTH;
        TextureAtlasSprite texture = sprite();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.cutout());
        float angle = blockEntity.getCrankActiveTicks() > 0
                ? ((blockEntity.getLevel().getGameTime() + partialTick) * 30.0F) % 360.0F
                : 0.0F;

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawFor(facing)));

        poseStack.pushPose();
        poseStack.translate(0.0D, 0.4375D, 0.25D);
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        poseStack.translate(0.0D, -0.4375D, -0.25D);
        renderTopWheel(poseStack, consumer, texture, packedLight);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0D, 0.0D, -0.453125D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-angle));
        poseStack.translate(0.0D, 0.0D, 0.453125D);
        renderFrontGear(poseStack, consumer, texture, packedLight);
        poseStack.popPose();

        poseStack.popPose();
    }

    private void renderTopWheel(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite texture, int packedLight) {
        renderModelCuboid(poseStack, consumer, texture, 5.0F, 14.5F, 8.5F, 11.0F, 15.5F, 14.5F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 11.0F, 14.5F, 9.5F, 12.0F, 15.5F, 13.5F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 4.0F, 14.5F, 9.5F, 5.0F, 15.5F, 13.5F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 6.0F, 14.5F, 14.5F, 10.0F, 15.5F, 15.5F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 6.0F, 14.5F, 7.5F, 10.0F, 15.5F, 8.5F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 10.0F, 15.5F, 9.5F, 11.0F, 16.5F, 10.5F, packedLight);
    }

    private void renderFrontGear(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite texture, int packedLight) {
        renderModelCuboid(poseStack, consumer, texture, 6.0F, 6.0F, 0.0F, 10.0F, 10.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 7.0F, 10.0F, 0.0F, 9.0F, 12.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 7.0F, 4.0F, 0.0F, 9.0F, 6.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 4.0F, 7.0F, 0.0F, 6.0F, 9.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 10.0F, 7.0F, 0.0F, 12.0F, 9.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 10.0F, 10.0F, 0.0F, 11.0F, 11.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 5.0F, 10.0F, 0.0F, 6.0F, 11.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 5.0F, 5.0F, 0.0F, 6.0F, 6.0F, 1.0F, packedLight);
        renderModelCuboid(poseStack, consumer, texture, 10.0F, 5.0F, 0.0F, 11.0F, 6.0F, 1.0F, packedLight);
    }

    private void renderModelCuboid(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite texture,
                                   float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int packedLight) {
        renderCuboid(poseStack, consumer, texture,
                minX / 16.0F - 0.5F, minY / 16.0F - 0.5F, minZ / 16.0F - 0.5F,
                maxX / 16.0F - 0.5F, maxY / 16.0F - 0.5F, maxZ / 16.0F - 0.5F, packedLight);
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
        ResourceLocation texture = new ResourceLocation(AncientWarfareCore.MOD_ID, "block/automation/hand_cranked_generator");
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);
    }

    private void renderCuboid(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite sprite,
                              float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int packedLight) {
        PoseStack.Pose pose = poseStack.last();
        int light = packedLight == 0 ? LightTexture.FULL_BRIGHT : packedLight;
        quad(pose, consumer, sprite, ALL_UV, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0, 0, 1, light);
        quad(pose, consumer, sprite, ALL_UV, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0, 0, -1, light);
        quad(pose, consumer, sprite, ALL_UV, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0, 1, 0, light);
        quad(pose, consumer, sprite, ALL_UV, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0, -1, 0, light);
        quad(pose, consumer, sprite, ALL_UV, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1, 0, 0, light);
        quad(pose, consumer, sprite, ALL_UV, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1, 0, 0, light);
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
        return Mth.ceil(64.0F);
    }

    private record UvRegion(float u0, float v0, float u1, float v1) {
    }
}
