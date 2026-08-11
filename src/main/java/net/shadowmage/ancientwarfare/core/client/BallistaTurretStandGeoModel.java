package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.BallistaTurretStandEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class BallistaTurretStandGeoModel extends GeoModel<BallistaTurretStandEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/ballista_turret_stand.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/ballista_turret_stand.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/ballista_turret_stand/ballista_turret_stand.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_turret_stand/ballista_turret_stand_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_turret_stand/ballista_turret_stand_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_turret_stand/ballista_turret_stand_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/ballista_turret_stand/ballista_turret_stand_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(BallistaTurretStandEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(BallistaTurretStandEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(BallistaTurretStandEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(BallistaTurretStandEntity animatable, long instanceId, AnimationState<BallistaTurretStandEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone rotatingBeam = getAnimationProcessor().getBone("rotating_beam");
        if (rotatingBeam != null) {
            rotatingBeam.setRotX((float) Math.toRadians(animatable.getTurretPitch()));
            rotatingBeam.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
    }
}
