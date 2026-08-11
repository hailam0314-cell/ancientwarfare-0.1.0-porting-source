package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.block.FlywheelControllerBlock;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.tile.FlywheelControllerBlockEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class FlywheelControllerGeoModel extends GeoModel<FlywheelControllerBlockEntity> {
    private static final ResourceLocation MODEL = AWCoreIds.id("geo/block/automation/flywheel_controller.geo.json");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/block/automation/flywheel_controller.animation.json");

    @Override
    public ResourceLocation getModelResource(FlywheelControllerBlockEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(FlywheelControllerBlockEntity animatable) {
        TorqueTier tier = animatable.getBlockState().getBlock() instanceof FlywheelControllerBlock block
                ? block.getTier() : TorqueTier.LIGHT;
        return AWCoreIds.id("textures/block/automation/flywheel_controller_" + tier.getId() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(FlywheelControllerBlockEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(FlywheelControllerBlockEntity animatable, long instanceId,
                                 AnimationState<FlywheelControllerBlockEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
    }
}
