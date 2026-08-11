package net.shadowmage.ancientwarfare.core.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.shadowmage.ancientwarfare.core.entity.NpcBaseEntity;
import net.shadowmage.ancientwarfare.core.entity.WorkerNpcEntity;

/** Player-shaped NPC model with the old Ancient Warfare work-arm motion. */
public class NpcHumanoidModel<T extends NpcBaseEntity> extends HumanoidModel<T> {
    public NpcHumanoidModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        rightArmPose = ArmPose.EMPTY;
        leftArmPose = ArmPose.EMPTY;
        if (entity.isShielding()) {
            // Match the vanilla player shield pose. Shields are equipped in
            // the off hand, so apply BLOCK to the arm opposite the main arm.
            if (entity.getMainArm() == HumanoidArm.RIGHT) {
                leftArmPose = ArmPose.BLOCK;
            } else {
                rightArmPose = ArmPose.BLOCK;
            }
        } else if (entity.isUsingItem()) {
            ArmPose rangedPose = rangedArmPose(entity);
            if (entity.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                    ? entity.getMainArm() == HumanoidArm.RIGHT
                    : entity.getMainArm() == HumanoidArm.LEFT) {
                rightArmPose = rangedPose;
            } else {
                leftArmPose = rangedPose;
            }
        }
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (entity instanceof WorkerNpcEntity worker && worker.isWorkingAnimation()
                && entity.getAttackAnim(0.0F) <= 0.01F) {
            float phase = entity.tickCount * 0.35F;
            float swing = Mth.sin(phase) * 0.65F;
            rightArm.xRot = -1.05F + swing;
            rightArm.yRot = -0.12F;
            rightArm.zRot = 0.08F;
        }
    }

    private ArmPose rangedArmPose(T entity) {
        if (entity.getUseItem().getItem() instanceof BowItem) {
            return ArmPose.BOW_AND_ARROW;
        }
        if (entity.getUseItem().getItem() instanceof CrossbowItem) {
            return ArmPose.CROSSBOW_CHARGE;
        }
        return ArmPose.ITEM;
    }
}
