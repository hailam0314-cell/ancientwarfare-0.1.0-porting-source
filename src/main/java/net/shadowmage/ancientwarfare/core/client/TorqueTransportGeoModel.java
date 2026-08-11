package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTransportKind;
import net.shadowmage.ancientwarfare.core.block.TorqueTransportBlock;
import net.shadowmage.ancientwarfare.core.tile.TorqueTransportBlockEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class TorqueTransportGeoModel extends GeoModel<TorqueTransportBlockEntity> {
    private static final ResourceLocation SHAFT_MODEL = AWCoreIds.id("geo/block/automation/torque_shaft.geo.json");
    private static final ResourceLocation JUNCTION_MODEL = AWCoreIds.id("geo/block/automation/torque_junction.geo.json");
    private static final ResourceLocation DISTRIBUTOR_MODEL = AWCoreIds.id("geo/block/automation/torque_distributor.geo.json");
    private static final ResourceLocation SHAFT_ANIMATION = AWCoreIds.id("animations/block/automation/torque_shaft.animation.json");
    private static final ResourceLocation JUNCTION_ANIMATION = AWCoreIds.id("animations/block/automation/torque_junction.animation.json");
    private static final ResourceLocation DISTRIBUTOR_ANIMATION = AWCoreIds.id("animations/block/automation/torque_distributor.animation.json");

    @Override
    public ResourceLocation getModelResource(TorqueTransportBlockEntity animatable) {
        return kind(animatable) == TorqueTransportKind.JUNCTION ? JUNCTION_MODEL
                : kind(animatable) == TorqueTransportKind.DISTRIBUTOR ? DISTRIBUTOR_MODEL : SHAFT_MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(TorqueTransportBlockEntity animatable) {
        TorqueTier tier = animatable.getBlockState().getBlock() instanceof TorqueTransportBlock block
                ? block.getTier() : TorqueTier.LIGHT;
        String prefix = kind(animatable) == TorqueTransportKind.JUNCTION ? "torque_junction_"
                : kind(animatable) == TorqueTransportKind.DISTRIBUTOR ? "torque_distributor_" : "torque_shaft_";
        return AWCoreIds.id("textures/block/automation/" + prefix + tierName(tier) + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(TorqueTransportBlockEntity animatable) {
        return kind(animatable) == TorqueTransportKind.JUNCTION ? JUNCTION_ANIMATION
                : kind(animatable) == TorqueTransportKind.DISTRIBUTOR ? DISTRIBUTOR_ANIMATION : SHAFT_ANIMATION;
    }

    @Override
    public void handleAnimations(TorqueTransportBlockEntity animatable, long instanceId,
                                 AnimationState<TorqueTransportBlockEntity> animationState) {
        TorqueTransportKind kind = kind(animatable);
        if (kind == TorqueTransportKind.JUNCTION || kind == TorqueTransportKind.DISTRIBUTOR) {
            String prefix = kind == TorqueTransportKind.JUNCTION ? "junction_" : "distributor_";
            Direction facing = animatable.getBlockState().getValue(TorqueTransportBlock.FACING);
            Direction specialFace = kind == TorqueTransportKind.JUNCTION ? facing : facing.getOpposite();
            for (Direction direction : Direction.values()) {
                setHidden(animatable, prefix + "center_" + direction.getName(), direction != specialFace);
            }
            setHidden(animatable, prefix + "east_rotating", !connected(animatable, Direction.EAST));
            setHidden(animatable, prefix + "west_rotating", !connected(animatable, Direction.WEST));
            setHidden(animatable, prefix + "up_rotating", !connected(animatable, Direction.UP));
            setHidden(animatable, prefix + "down_rotating", !connected(animatable, Direction.DOWN));
            setHidden(animatable, prefix + "north_rotating", !connected(animatable, Direction.NORTH));
            setHidden(animatable, prefix + "south_rotating", !connected(animatable, Direction.SOUTH));
        }
        super.handleAnimations(animatable, instanceId, animationState);
    }

    private boolean isJunction(TorqueTransportBlockEntity animatable) {
        return kind(animatable) == TorqueTransportKind.JUNCTION;
    }

    private TorqueTransportKind kind(TorqueTransportBlockEntity animatable) {
        return animatable.getBlockState().getBlock() instanceof TorqueTransportBlock block
                ? block.getKind() : TorqueTransportKind.SHAFT;
    }

    private boolean connected(TorqueTransportBlockEntity animatable, Direction direction) {
        return animatable.getBlockState().getBlock() instanceof TorqueTransportBlock block
                && block.isConnected(animatable.getBlockState(), direction);
    }

    private void setHidden(TorqueTransportBlockEntity animatable, String name, boolean hidden) {
        getBone(name).ifPresent(bone -> bone.setHidden(hidden));
    }

    private String tierName(TorqueTier tier) {
        return tier.getId();
    }
}
