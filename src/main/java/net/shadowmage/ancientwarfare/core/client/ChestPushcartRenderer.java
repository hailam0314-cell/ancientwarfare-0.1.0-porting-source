package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.util.Mth;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;

public class ChestPushcartRenderer extends EntityRenderer<ChestPushcartEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(AWCoreIds.id(ChestPushcartModel.LAYER_NAME), "main");
    private static final ResourceLocation[] BODY_TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/aw5_oak_planks_light.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/variants/chest_pushcart_body_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/variants/chest_pushcart_body_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/variants/chest_pushcart_body_iron_body.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/variants/chest_pushcart_body_steel_body.png")
    };
    private static final ResourceLocation CRATE_TEXTURE = AWCoreIds.id("textures/entity/vehicle/chest_pushcart/aw4_chest_crate.png");
    private static final ResourceLocation WHEEL_TEXTURE = AWCoreIds.id("textures/entity/vehicle/chest_pushcart/aw4_dark_wheel_wood.png");
    private final ChestPushcartModel model;

    public ChestPushcartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.8F;
        this.model = new ChestPushcartModel(context.bakeLayer(LAYER));
    }

    @Override
    public void render(ChestPushcartEntity entity, float entityYaw, float partialTick, PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.translate(0.0D, 0.0D, 0.0D);
        poseStack.scale(1.0F, 1.0F, 1.0F);
        model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTick, 0.0F, 0.0F);
        model.renderBody(poseStack, bufferSource.getBuffer(model.renderType(getTextureLocation(entity))), packedLight, OverlayTexture.NO_OVERLAY);
        model.renderCrates(poseStack, bufferSource.getBuffer(model.renderType(CRATE_TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        model.renderWheels(poseStack, bufferSource.getBuffer(model.renderType(WHEEL_TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(ChestPushcartEntity entity) {
        return BODY_TEXTURES[entity.getMaterialLevel()];
    }
}

