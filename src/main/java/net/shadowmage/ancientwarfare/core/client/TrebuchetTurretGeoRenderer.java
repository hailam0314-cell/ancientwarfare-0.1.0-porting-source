package net.shadowmage.ancientwarfare.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.shadowmage.ancientwarfare.core.entity.TrebuchetTurretEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TrebuchetTurretGeoRenderer extends GeoEntityRenderer<TrebuchetTurretEntity> {
    public TrebuchetTurretGeoRenderer(EntityRendererProvider.Context context) {
        super(context, new TrebuchetTurretGeoModel());
        this.shadowRadius = 1.2F;
    }

    @Override
    public void preRender(PoseStack poseStack, TrebuchetTurretEntity animatable, BakedGeoModel model, MultiBufferSource bufferSource,
                          VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        poseStack.translate(0.0D, 0.05D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay,
                red, green, blue, alpha);
    }

    @Override
    protected void applyRotations(TrebuchetTurretEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.lerp(partialTick, animatable.yRotO, animatable.getYRot())));
    }

    @Override
    public Color getRenderColor(TrebuchetTurretEntity animatable, float partialTick, int packedLight) {
        return animatable.getHurtFlashTicks() > 0 ? Color.ofRGBA(255, 80, 80, 255) : Color.WHITE;
    }
}
