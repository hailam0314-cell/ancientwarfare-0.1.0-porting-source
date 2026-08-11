package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.SkullBlock;
import net.shadowmage.ancientwarfare.core.block.ProtectionFlagBlock;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.tile.ProtectionFlagBlockEntity;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ProtectionFlagRenderer implements BlockEntityRenderer<ProtectionFlagBlockEntity> {
    private static final ResourceLocation FALLBACK_TEXTURE = AWCoreIds.id("textures/entity/structure/banner/empire.png");
    private static final Map<String, ResourceLocation> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private final ModelPart flag;
    private final ModelPart pole;
    private final ModelPart bar;
    private final Map<SkullBlock.Type, SkullModelBase> skullModels;

    public ProtectionFlagRenderer(BlockEntityRendererProvider.Context context) {
        ModelPart root = context.bakeLayer(ModelLayers.BANNER);
        flag = root.getChild("flag");
        pole = root.getChild("pole");
        bar = root.getChild("bar");
        skullModels = SkullBlockRenderer.createSkullRenderers(context.getModelSet());
    }

    @Override
    public void render(ProtectionFlagBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        int storedRotation = blockEntity.getBlockState().getValue(ProtectionFlagBlock.ROTATION);
        int cardinalRotation = Math.floorMod((storedRotation + 2) / 4, 4);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-cardinalRotation * 90.0F));
        poseStack.pushPose();
        poseStack.scale(0.6666667F, -0.6666667F, -0.6666667F);

        flag.xRot = -0.0125F * Mth.PI;
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(flagTexture(blockEntity.flagName())));
        pole.render(poseStack, consumer, packedLight, packedOverlay);

        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 0.0F);
        bar.render(poseStack, consumer, packedLight, packedOverlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0F, -1.5F, 0.0F);
        flag.render(poseStack, consumer, packedLight, packedOverlay);
        poseStack.popPose();

        poseStack.popPose();

        if (blockEntity.isClaimed()) {
            blockEntity.ownerProfile().ifPresent(profile -> {
                SkullModelBase skull = skullModels.get(SkullBlock.Types.PLAYER);
                if (skull == null) {
                    return;
                }
                poseStack.pushPose();
                poseStack.translate(0.0F, 1.55F, -0.48F);
                poseStack.scale(0.55F, -0.55F, -0.55F);
                SkullBlockRenderer.renderSkull(null, 180.0F, 0.0F, poseStack, bufferSource, packedLight,
                        skull, SkullBlockRenderer.getRenderType(SkullBlock.Types.PLAYER, profile));
                poseStack.popPose();
            });
        }
        poseStack.popPose();
    }

    private static ResourceLocation flagTexture(String flagName) {
        if (flagName == null || flagName.isBlank()) {
            return FALLBACK_TEXTURE;
        }
        String safeName = flagName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "");
        if (safeName.isBlank() || "generic".equals(safeName)) {
            return FALLBACK_TEXTURE;
        }
        return TEXTURE_CACHE.computeIfAbsent(safeName, name -> {
            ResourceLocation requested = AWCoreIds.id("textures/entity/structure/banner/" + name + ".png");
            return Minecraft.getInstance().getResourceManager().getResource(requested).isPresent()
                    ? requested
                    : FALLBACK_TEXTURE;
        });
    }
}
