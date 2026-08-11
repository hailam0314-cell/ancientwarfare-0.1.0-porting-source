package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.TransportBoatEntity;
import software.bernie.geckolib.model.GeoModel;

public class TransportBoatGeoModel extends GeoModel<TransportBoatEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/transport_boat.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/chest_pushcart.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/transport_boat/transport_boat.png"),
            AWCoreIds.id("textures/entity/vehicle/transport_boat/transport_boat_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/transport_boat/transport_boat_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/transport_boat/transport_boat_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/transport_boat/transport_boat_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(TransportBoatEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(TransportBoatEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(TransportBoatEntity animatable) {
        return ANIMATION;
    }
}
