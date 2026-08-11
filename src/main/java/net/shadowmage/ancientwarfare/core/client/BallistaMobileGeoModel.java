package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.BallistaMobileEntity;
import software.bernie.geckolib.model.GeoModel;

public class BallistaMobileGeoModel extends GeoModel<BallistaMobileEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/ballista_mobile.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/ballista_mobile.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/ballista_mobile/ballista_mobile.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_mobile/ballista_mobile_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_mobile/ballista_mobile_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_mobile/ballista_mobile_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_mobile/ballista_mobile_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(BallistaMobileEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(BallistaMobileEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(BallistaMobileEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(BallistaMobileEntity animatable, long instanceId, AnimationState<BallistaMobileEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone turret = getAnimationProcessor().getBone("turret");
        if (turret != null) {
            turret.setRotX((float) Math.toRadians(animatable.getTurretPitch()));
            turret.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
    }
}