package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.CatapultTurretStandItem;

public class CatapultTurretStandEntity extends CatapultMobileEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.catapult_turret_stand");
    private static final Component FIXED_MENU_TITLE = Component.translatable("container.ancientwarfare.catapult_stand_fixed");
    private static final float YAW_SPEED = 2.0F;
    private static final float VELOCITY_STEP = 0.01F;

    public CatapultTurretStandEntity(EntityType<? extends CatapultTurretStandEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void applyStandInput(float velocityInput, float yawInput) {
        if (!hasFixedTurret() && Math.abs(yawInput) > 1.0E-4F) {
            adjustTurret(yawInput * YAW_SPEED);
        }
        if (Math.abs(velocityInput) > 1.0E-4F) {
            adjustLaunchVelocity(velocityInput * VELOCITY_STEP);
        }
    }

    @Override
    protected float clampTurretYaw(float yaw) {
        float wrapped = yaw % 360.0F;
        return wrapped < 0.0F ? wrapped + 360.0F : wrapped;
    }

    @Override
    public void tick() {
        setNoGravity(true);
        double fixedX = getX();
        double fixedY = getY();
        double fixedZ = getZ();
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        moveTo(fixedX, fixedY, fixedZ, getYRot(), getXRot());
    }

    @Override
    protected Component getMenuTitle() {
        return hasFixedTurret() ? FIXED_MENU_TITLE : MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.85D, -1.15D);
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
        ItemStack stack = new ItemStack(CatapultTurretStandItem.itemForMaterialLevel(getMaterialLevel(), hasFixedTurret()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(CatapultTurretStandItem.CART_DATA_TAG, tag);
        return stack;
    }
}
