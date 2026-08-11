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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.block.FlywheelStorageBlock;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.tile.FlywheelStorageBlockEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class FlywheelStorageRenderer implements BlockEntityRenderer<FlywheelStorageBlockEntity> {
    private static final UvRegion FRAME_UV = new UvRegion(0.0F, 0.0F, 8.0F, 8.0F);
    private static final UvRegion FRAME_DARK_UV = new UvRegion(8.0F, 0.0F, 16.0F, 8.0F);
    private static final UvRegion COLUMN_UV = new UvRegion(0.0F, 8.0F, 8.0F, 16.0F);
    private static final UvRegion COLUMN_DARK_UV = new UvRegion(8.0F, 8.0F, 16.0F, 16.0F);

    public FlywheelStorageRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FlywheelStorageBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (blockEntity.getLevel() == null) {
            return;
        }
        TextureAtlasSprite texture = sprite("flywheel_storage_" + tierName(blockEntity.getTier()));
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.cutout());
        float angle = ((blockEntity.getLevel().getGameTime() + partialTick) * 7.5F) % 360.0F;

        StorageVisual visual = getStorageVisual(blockEntity);
        if (visual.largeLayer != LargeLayer.NONE && visual.largeLayer != LargeLayer.CENTER) {
            return;
        }

        if (visual.largeLayer == LargeLayer.CENTER) {
            renderLargeStorage(texture, consumer, poseStack, packedLight, angle, visual.hasLayerBelow, visual.hasLayerAbove);
            return;
        }

        renderSmallStorage(texture, consumer, poseStack, packedLight, angle, visual.hasLayerBelow, visual.hasLayerAbove);
    }

    private void renderSmallStorage(TextureAtlasSprite texture, VertexConsumer consumer, PoseStack poseStack, int packedLight,
                                    float angle, boolean hasLayerBelow, boolean hasLayerAbove) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        renderFrame(poseStack, consumer, texture, -0.5F, -0.5F, -0.5F, 0.5F, 0.5F, 0.5F,
                0.0625F, 0.09375F, !hasLayerBelow, !hasLayerAbove, packedLight);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        renderCuboid(poseStack, consumer, texture, -0.12F, hasLayerBelow ? -0.5F : -0.42F, -0.12F,
                0.12F, hasLayerAbove ? 0.5F : 0.42F, 0.12F, COLUMN_UV, packedLight);
        poseStack.popPose();
        poseStack.popPose();
    }

    private void renderLargeStorage(TextureAtlasSprite texture, VertexConsumer consumer, PoseStack poseStack, int packedLight,
                                    float angle, boolean hasLayerBelow, boolean hasLayerAbove) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        renderFrame(poseStack, consumer, texture, -1.5F, -0.5F, -1.5F, 1.5F, 0.5F, 1.5F,
                0.0625F, 0.125F, !hasLayerBelow, !hasLayerAbove, packedLight);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        renderCuboid(poseStack, consumer, texture, -0.24F, hasLayerBelow ? -0.5F : -0.42F, -0.24F,
                0.24F, hasLayerAbove ? 0.5F : 0.42F, 0.24F, COLUMN_UV, packedLight);
        renderCuboid(poseStack, consumer, texture, -1.12F, -0.08F, -0.08F, 1.12F, 0.08F, 0.08F, COLUMN_DARK_UV, packedLight);
        renderCuboid(poseStack, consumer, texture, -0.08F, -0.08F, -1.12F, 0.08F, 0.08F, 1.12F, COLUMN_DARK_UV, packedLight);
        poseStack.popPose();
        poseStack.popPose();
    }

    private void renderFrame(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite texture,
                             float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                             float slab, float post, boolean renderBottom, boolean renderTop, int packedLight) {
        float postMinY = renderBottom ? minY + slab : minY;
        float postMaxY = renderTop ? maxY - slab : maxY;
        if (renderBottom) {
            renderCuboid(poseStack, consumer, texture, minX, minY, minZ, maxX, minY + slab, maxZ, FRAME_DARK_UV, packedLight);
        }
        if (renderTop) {
            renderCuboid(poseStack, consumer, texture, minX, maxY - slab, minZ, maxX, maxY, maxZ, FRAME_DARK_UV, packedLight);
        }

        renderCuboid(poseStack, consumer, texture, minX, postMinY, minZ, minX + post, postMaxY, minZ + post, FRAME_UV, packedLight);
        renderCuboid(poseStack, consumer, texture, maxX - post, postMinY, minZ, maxX, postMaxY, minZ + post, FRAME_UV, packedLight);
        renderCuboid(poseStack, consumer, texture, minX, postMinY, maxZ - post, minX + post, postMaxY, maxZ, FRAME_UV, packedLight);
        renderCuboid(poseStack, consumer, texture, maxX - post, postMinY, maxZ - post, maxX, postMaxY, maxZ, FRAME_UV, packedLight);

        if (renderBottom) {
            renderCuboid(poseStack, consumer, texture, minX + post, minY + slab, minZ, maxX - post, minY + post + slab, minZ + slab, FRAME_DARK_UV, packedLight);
            renderCuboid(poseStack, consumer, texture, minX + post, minY + slab, maxZ - slab, maxX - post, minY + post + slab, maxZ, FRAME_DARK_UV, packedLight);
            renderCuboid(poseStack, consumer, texture, minX, minY + slab, minZ + post, minX + slab, minY + post + slab, maxZ - post, FRAME_DARK_UV, packedLight);
            renderCuboid(poseStack, consumer, texture, maxX - slab, minY + slab, minZ + post, maxX, minY + post + slab, maxZ - post, FRAME_DARK_UV, packedLight);
        }
        if (renderTop) {
            renderCuboid(poseStack, consumer, texture, minX + post, maxY - post - slab, minZ, maxX - post, maxY - slab, minZ + slab, FRAME_DARK_UV, packedLight);
            renderCuboid(poseStack, consumer, texture, minX + post, maxY - post - slab, maxZ - slab, maxX - post, maxY - slab, maxZ, FRAME_DARK_UV, packedLight);
            renderCuboid(poseStack, consumer, texture, minX, maxY - post - slab, minZ + post, minX + slab, maxY - slab, maxZ - post, FRAME_DARK_UV, packedLight);
            renderCuboid(poseStack, consumer, texture, maxX - slab, maxY - post - slab, minZ + post, maxX, maxY - slab, maxZ - post, FRAME_DARK_UV, packedLight);
        }
    }

    private StorageVisual getStorageVisual(FlywheelStorageBlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (level == null || !isStorage(level, blockEntity.getBlockPos(), blockEntity.getTier())) {
            return new StorageVisual(LargeLayer.NONE, false, false);
        }
        BlockPos pos = blockEntity.getBlockPos();
        for (int centerX = pos.getX() - 1; centerX <= pos.getX() + 1; centerX++) {
            for (int centerZ = pos.getZ() - 1; centerZ <= pos.getZ() + 1; centerZ++) {
                BlockPos center = new BlockPos(centerX, pos.getY(), centerZ);
                if (isFullLargeLayer(level, center, blockEntity.getTier())) {
                    boolean hasLayerBelow = isFullLargeLayer(level, center.below(), blockEntity.getTier());
                    boolean hasLayerAbove = isFullLargeLayer(level, center.above(), blockEntity.getTier());
                    return new StorageVisual(center.equals(pos) ? LargeLayer.CENTER : LargeLayer.PART, hasLayerBelow, hasLayerAbove);
                }
            }
        }
        return new StorageVisual(LargeLayer.NONE,
                isStorage(level, pos.below(), blockEntity.getTier()),
                isStorage(level, pos.above(), blockEntity.getTier()));
    }

    private boolean isFullLargeLayer(Level level, BlockPos center, TorqueTier tier) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (!isStorage(level, center.offset(x, 0, z), tier)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isStorage(Level level, BlockPos pos, TorqueTier tier) {
        return level.getBlockState(pos).getBlock() instanceof FlywheelStorageBlock block && block.getTier() == tier;
    }

    private TextureAtlasSprite sprite(String name) {
        ResourceLocation texture = new ResourceLocation(AncientWarfareCore.MOD_ID, "block/automation/" + name);
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);
    }

    private String tierName(TorqueTier tier) {
        return switch (tier) {
            case LIGHT -> "light";
            case MEDIUM -> "medium";
            case HEAVY -> "heavy";
        };
    }

    private void renderCuboid(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite sprite,
                              float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int packedLight) {
        renderCuboid(poseStack, consumer, sprite, minX, minY, minZ, maxX, maxY, maxZ, FRAME_UV, packedLight);
    }

    private void renderCuboid(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite sprite,
                              float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                              UvRegion uv, int packedLight) {
        PoseStack.Pose pose = poseStack.last();
        int light = packedLight == 0 ? LightTexture.FULL_BRIGHT : packedLight;
        quad(pose, consumer, sprite, uv, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0, 0, 1, light);
        quad(pose, consumer, sprite, uv, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0, 0, -1, light);
        quad(pose, consumer, sprite, uv, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0, 1, 0, light);
        quad(pose, consumer, sprite, uv, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0, -1, 0, light);
        quad(pose, consumer, sprite, uv, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1, 0, 0, light);
        quad(pose, consumer, sprite, uv, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1, 0, 0, light);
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

    private enum LargeLayer {
        NONE,
        CENTER,
        PART
    }

    private record StorageVisual(LargeLayer largeLayer, boolean hasLayerBelow, boolean hasLayerAbove) {
    }

    private record UvRegion(float u0, float v0, float u1, float v1) {
    }
}
