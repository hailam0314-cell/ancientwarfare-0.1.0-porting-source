package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.TrebuchetTurretEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class TrebuchetTurretGeoModel extends GeoModel<TrebuchetTurretEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/trebuchet_turret.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/trebuchet_turret.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/trebuchet_turret/trebuchet_turret.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_turret/trebuchet_turret_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_turret/trebuchet_turret_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_turret/trebuchet_turret_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_turret/trebuchet_turret_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(TrebuchetTurretEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(TrebuchetTurretEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(TrebuchetTurretEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(TrebuchetTurretEntity animatable, long instanceId, AnimationState<TrebuchetTurretEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        CoreGeoBone turret = getAnimationProcessor().getBone("turret");
        if (turret != null) {
            turret.setRotY((float) Math.toRadians(-animatable.getTurretYaw()));
        }
    }
}
