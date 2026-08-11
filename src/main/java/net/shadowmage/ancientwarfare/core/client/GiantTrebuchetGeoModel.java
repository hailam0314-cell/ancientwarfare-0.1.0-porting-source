package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.GiantTrebuchetEntity;
import software.bernie.geckolib.model.GeoModel;

public class GiantTrebuchetGeoModel extends GeoModel<GiantTrebuchetEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/giant_trebuchet.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/giant_trebuchet.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/giant_trebuchet/giant_trebuchet.png"),
            AWCoreIds.id("textures/entity/vehicle/giant_trebuchet/giant_trebuchet_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/giant_trebuchet/giant_trebuchet_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/giant_trebuchet/giant_trebuchet_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/giant_trebuchet/giant_trebuchet_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(GiantTrebuchetEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(GiantTrebuchetEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(GiantTrebuchetEntity animatable) {
        return ANIMATION;
    }
}
