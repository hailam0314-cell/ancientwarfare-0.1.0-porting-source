package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.CannonTurretStandEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class CannonTurretStandGeoModel extends GeoModel<CannonTurretStandEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/cannon_turret_stand.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/cannon_turret_stand.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/cannon_turret_stand/cannon_turret_stand.png"),
            AWCoreIds.id("textures/entity/vehicle/cannon_turret_stand/cannon_turret_stand_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/cannon_turret_stand/cannon_turret_stand_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/cannon_turret_stand/cannon_turret_stand_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/cannon_turret_stand/cannon_turret_stand_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(CannonTurretStandEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CannonTurretStandEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(CannonTurretStandEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(CannonTurretStandEntity animatable, long instanceId, AnimationState<CannonTurretStandEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone rotatingBeam = getAnimationProcessor().getBone("rotating_beam");
        if (rotatingBeam != null) {
            rotatingBeam.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
        CoreGeoBone barrel = getAnimationProcessor().getBone("barrel");
        if (barrel != null) {
            barrel.setRotX((float) Math.toRadians(animatable.getTurretPitch()));
        }
    }
}
