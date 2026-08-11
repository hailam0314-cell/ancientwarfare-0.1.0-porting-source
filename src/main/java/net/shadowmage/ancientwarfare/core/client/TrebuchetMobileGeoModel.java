package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.TrebuchetMobileEntity;
import software.bernie.geckolib.model.GeoModel;

public class TrebuchetMobileGeoModel extends GeoModel<TrebuchetMobileEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/trebuchet_mobile.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/trebuchet_mobile.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/trebuchet_mobile/trebuchet_mobile.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_mobile/trebuchet_mobile_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_mobile/trebuchet_mobile_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_mobile/trebuchet_mobile_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/trebuchet_mobile/trebuchet_mobile_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(TrebuchetMobileEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(TrebuchetMobileEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(TrebuchetMobileEntity animatable) {
        return ANIMATION;
    }
}
