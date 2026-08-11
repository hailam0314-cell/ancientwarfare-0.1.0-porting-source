package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.CatapultTurretStandEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class CatapultTurretStandGeoModel extends GeoModel<CatapultTurretStandEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/catapult_turret_stand.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/catapult_turret_stand.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/catapult_turret_stand/catapult_turret_stand.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_turret_stand/catapult_turret_stand_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_turret_stand/catapult_turret_stand_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_turret_stand/catapult_turret_stand_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/catapult_turret_stand/catapult_turret_stand_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(CatapultTurretStandEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CatapultTurretStandEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(CatapultTurretStandEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(CatapultTurretStandEntity animatable, long instanceId, AnimationState<CatapultTurretStandEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone turret = getAnimationProcessor().getBone("turret");
        if (turret != null) {
            turret.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
    }
}
