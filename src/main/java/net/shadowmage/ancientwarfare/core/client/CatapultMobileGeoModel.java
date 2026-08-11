package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.CatapultMobileEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class CatapultMobileGeoModel extends GeoModel<CatapultMobileEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/catapult_mobile.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/catapult_mobile.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/catapult_mobile/catapult_mobile.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_mobile/catapult_mobile_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_mobile/catapult_mobile_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_mobile/catapult_mobile_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_mobile/catapult_mobile_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(CatapultMobileEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CatapultMobileEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(CatapultMobileEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(CatapultMobileEntity animatable, long instanceId, AnimationState<CatapultMobileEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone turret = getAnimationProcessor().getBone("turret");
        if (turret != null) {
            turret.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
    }
}
