package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.ChestPushcartEntity;
import software.bernie.geckolib.model.GeoModel;

public class ChestPushcartGeoModel extends GeoModel<ChestPushcartEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/chest_pushcart.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/chest_pushcart.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/chest_pushcart_gecko.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/chest_pushcart_gecko_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/chest_pushcart_gecko_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/chest_pushcart_gecko_iron_body.png"),
            AWCoreIds.id("textures/entity/vehicle/chest_pushcart/chest_pushcart_gecko_steel_body.png")
    };

    @Override
    public ResourceLocation getModelResource(ChestPushcartEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ChestPushcartEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(ChestPushcartEntity animatable) {
        return ANIMATION;
    }
}
