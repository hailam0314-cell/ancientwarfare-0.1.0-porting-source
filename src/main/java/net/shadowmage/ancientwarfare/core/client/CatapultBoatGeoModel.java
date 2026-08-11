package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.CatapultBoatEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class CatapultBoatGeoModel extends GeoModel<CatapultBoatEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/catapult_boat.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/catapult_boat.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/catapult_boat/catapult_boat.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_boat/catapult_boat_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_boat/catapult_boat_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_boat/catapult_boat_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_boat/catapult_boat_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(CatapultBoatEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CatapultBoatEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(CatapultBoatEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(CatapultBoatEntity animatable, long instanceId, AnimationState<CatapultBoatEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone turret = getAnimationProcessor().getBone("turret");
        if (turret != null) {
            turret.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
    }
}
