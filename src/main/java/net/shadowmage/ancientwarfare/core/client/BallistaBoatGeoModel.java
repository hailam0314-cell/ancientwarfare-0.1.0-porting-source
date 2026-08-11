package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.BallistaBoatEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.model.GeoModel;

public class BallistaBoatGeoModel extends GeoModel<BallistaBoatEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/ballista_boat.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/ballista_mobile.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/ballista_boat/ballista_boat.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_boat/ballista_boat_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_boat/ballista_boat_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_boat/ballista_boat_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_boat/ballista_boat_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(BallistaBoatEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(BallistaBoatEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(BallistaBoatEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(BallistaBoatEntity animatable, long instanceId, AnimationState<BallistaBoatEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone turret = getAnimationProcessor().getBone("turret");
        if (turret != null) {
            turret.setRotX((float) Math.toRadians(animatable.getTurretPitch()));
            turret.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
    }
}
