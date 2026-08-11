package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.entity.HwachaEntity;
import software.bernie.geckolib.model.GeoModel;

public class HwachaGeoModel extends GeoModel<HwachaEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/entity/vehicle/hwacha.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/entity/vehicle/hwacha.animation.json");
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            AWCoreIds.id("textures/entity/vehicle/hwacha/hwacha.png"),
            AWCoreIds.id("textures/entity/vehicle/hwacha/hwacha_iron_band_1.png"),
            AWCoreIds.id("textures/entity/vehicle/hwacha/hwacha_iron_band_2.png"),
            AWCoreIds.id("textures/entity/vehicle/hwacha/hwacha_iron.png"),
            AWCoreIds.id("textures/entity/vehicle/hwacha/hwacha_steel.png")
    };

    @Override
    public ResourceLocation getModelResource(HwachaEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(HwachaEntity animatable) {
        return TEXTURES[animatable.getMaterialLevel()];
    }

    @Override
    public ResourceLocation getAnimationResource(HwachaEntity animatable) {
        return ANIMATION;
    }
}
