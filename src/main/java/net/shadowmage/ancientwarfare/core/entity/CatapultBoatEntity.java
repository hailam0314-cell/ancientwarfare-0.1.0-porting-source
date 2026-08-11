package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.CatapultBoatItem;

public class CatapultBoatEntity extends CatapultMobileEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.catapult_boat");

    public CatapultBoatEntity(EntityType<? extends CatapultBoatEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void updateVehicleMotion() {
        boolean inWater = isInWater() || level().getFluidState(blockPosition()).is(FluidTags.WATER);
        LivingEntity rider = getControllingPassenger();
        double yMotion = inWater ? 0.0D : -0.04D;
        if (isVehicle() && rider != null && inWater) {
            if (Math.abs(inputTurn) > 1.0E-4F) {
                setYRot(getYRot() - inputTurn * 3.0F);
                setYHeadRot(getYRot());
                setYBodyRot(getYRot());
            }
            yRotO = getYRot();
            if (Math.abs(inputForward) > 1.0E-4F) {
                double speed = inputForward > 0.0F ? 0.12D : 0.05D;
                double yaw = Math.toRadians(getYRot());
                double motion = inputForward * speed;
                setDeltaMovement(-Math.sin(yaw) * motion, yMotion, Math.cos(yaw) * motion);
                hasImpulse = true;
            } else {
                setDeltaMovement(getDeltaMovement().multiply(0.72D, 0.0D, 0.72D));
            }
        } else {
            setDeltaMovement(getDeltaMovement().multiply(0.80D, 1.0D, 0.80D).add(0.0D, yMotion, 0.0D));
        }
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(inWater ? 0.92D : 0.70D, inWater ? 0.0D : 0.80D, inWater ? 0.92D : 0.70D));
        double horizontal = Math.sqrt(getDeltaMovement().x * getDeltaMovement().x + getDeltaMovement().z * getDeltaMovement().z);
        wheelRotation += (float) (horizontal * 110.0D);
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.95D, 1.15D);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (hasPassenger(passenger)) {
            Vec3 offset = getPassengerOffset().yRot(-(getYRot() + getTurretYaw()) * ((float) Math.PI / 180F));
            moveFunction.accept(passenger, getX() + offset.x, getY() + offset.y, getZ() + offset.z);
        }
    }

    @Override
    protected ItemStack createPackedItem() {
        ItemStack stack = new ItemStack(CatapultBoatItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(CatapultBoatItem.CART_DATA_TAG, tag);
        return stack;
    }
}
