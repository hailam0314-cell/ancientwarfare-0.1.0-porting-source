package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.BatteringRamEntity;
import software.bernie.geckolib.model.GeoModel;

public class BatteringRamGeoModel extends GeoModel<BatteringRamEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/battering_ram.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/battering_ram.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/battering_ram/battering_ram.png"),
            AWCoreIds.id("textures/entity/vehicle/battering_ram/battering_ram_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/battering_ram/battering_ram_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/battering_ram/battering_ram_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/battering_ram/battering_ram_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(BatteringRamEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(BatteringRamEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(BatteringRamEntity animatable) {
        return ANIMATION;
    }
}
