package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.TrebuchetFixedEntity;
import software.bernie.geckolib.model.GeoModel;

public class TrebuchetFixedGeoModel extends GeoModel<TrebuchetFixedEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/trebuchet_fixed.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/trebuchet_fixed.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/trebuchet_fixed/trebuchet_fixed.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_fixed/trebuchet_fixed_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_fixed/trebuchet_fixed_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_fixed/trebuchet_fixed_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_fixed/trebuchet_fixed_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(TrebuchetFixedEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(TrebuchetFixedEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(TrebuchetFixedEntity animatable) {
        return ANIMATION;
    }
}