package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.resources.ResourceLocation;
import net.shadowmage.ancientwarfare.core.block.TorqueGeneratorBlock;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueGeneratorKind;
import net.shadowmage.ancientwarfare.core.tile.TorqueGeneratorBlockEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class TorqueGeneratorGeoModel extends GeoModel<TorqueGeneratorBlockEntity> {
    private static final ResourceLocation WATERWHEEL_MODEL = AWCoreIds.id("geo/block/automation/waterwheel_generator.geo.json");
    private static final ResourceLocation WINDMILL_MODEL = AWCoreIds.id("geo/block/automation/windmill_generator.geo.json");
    private static final ResourceLocation WINDMILL_STATIC_MODEL = AWCoreIds.id("geo/block/automation/windmill_generator_static.geo.json");
    private static final ResourceLocation EMPTY_MODEL = AWCoreIds.id("geo/block/automation/empty_generator.geo.json");
    private static final ResourceLocation WATERWHEEL_TEXTURE = AWCoreIds.id("textures/block/automation/waterwheel_generator.png");
    private static final ResourceLocation WINDMILL_TEXTURE = AWCoreIds.id("textures/block/automation/windmill_generator.png");
    private static final ResourceLocation WINDMILL_RUNTIME_TEXTURE = AWCoreIds.id("textures/block/automation/windmill_generator_runtime.png");
    private static final ResourceLocation ANIMATION = AWCoreIds.id("animations/block/automation/generator.animation.json");

    @Override
    public ResourceLocation getModelResource(TorqueGeneratorBlockEntity animatable) {
        return switch (kind(animatable)) {
            case WINDMILL -> animatable.hasValidWindmillStructureForRender() ? WINDMILL_MODEL : WINDMILL_STATIC_MODEL;
            case WATERWHEEL -> WATERWHEEL_MODEL;
            case STIRLING -> EMPTY_MODEL;
        };
    }

    @Override
    public ResourceLocation getTextureResource(TorqueGeneratorBlockEntity animatable) {
        if (kind(animatable) == TorqueGeneratorKind.WINDMILL) {
            return animatable.hasValidWindmillStructureForRender() ? WINDMILL_RUNTIME_TEXTURE : WINDMILL_TEXTURE;
        }
        return WATERWHEEL_TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(TorqueGeneratorBlockEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void handleAnimations(TorqueGeneratorBlockEntity animatable, long instanceId,
                                 AnimationState<TorqueGeneratorBlockEntity> animationState) {
        super.handleAnimations(animatable, instanceId, animationState);
        if (animatable.getLevel() == null) {
            return;
        }
        TorqueGeneratorKind kind = kind(animatable);
        float ticks = animatable.getLevel().getGameTime() + animationState.getPartialTick();
        if (kind == TorqueGeneratorKind.WATERWHEEL) {
            float angle = animatable.hasValidWaterwheelStructureForRender() ? (float) Math.toRadians(ticks * 5.0F) : 0.0F;
            setRotZ("waterwheel", angle);
            setRotZ("output_gear", angle);
        } else if (kind == TorqueGeneratorKind.WINDMILL) {
            CoreGeoBone rotor = getAnimationProcessor().getBone("rotating_assembly");
            if (rotor != null) {
                boolean running = animatable.hasValidWindmillStructureForRender();
                rotor.setHidden(!running);
                rotor.setRotZ(running ? (float) Math.toRadians(ticks * 7.5F) : 0.0F);
                float scale = switch (animatable.countWindmillBladesForRender()) {
                    case 3 -> 0.5F;
                    case 7 -> 1.5F;
                    default -> 1.0F;
                };
                rotor.setScaleX(scale);
                rotor.setScaleY(scale);
            }
        }
    }

    private void setRotZ(String name, float angle) {
        CoreGeoBone bone = getAnimationProcessor().getBone(name);
        if (bone != null) {
            bone.setRotZ(angle);
        }
    }

    private TorqueGeneratorKind kind(TorqueGeneratorBlockEntity animatable) {
        return animatable.getBlockState().getBlock() instanceof TorqueGeneratorBlock block
                ? block.getKind()
                : TorqueGeneratorKind.WATERWHEEL;
    }
}
