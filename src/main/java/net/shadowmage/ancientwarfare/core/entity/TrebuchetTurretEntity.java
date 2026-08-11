package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.TrebuchetTurretItem;

public class TrebuchetTurretEntity extends TrebuchetFixedEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.trebuchet_turret");

    public TrebuchetTurretEntity(EntityType<? extends TrebuchetTurretEntity> type, Level level) {
        super(type, level);
        setFixedTurret(false);
    }

    @Override
    public void setFixedTurret(boolean fixedTurret) {
        setFixedTurretRaw(false);
    }

    @Override
    public void setVehicleInput(float forward, float turn) {
        if (Math.abs(forward) > 1.0E-4F) {
            adjustLaunchVelocity(forward * 0.01F);
        }
        if (Math.abs(turn) > 1.0E-4F) {
            adjustTurret(-turn * 2.0F);
        }
        inputForward = 0.0F;
        inputTurn = 0.0F;
    }

    @Override
    protected float clampTurretYaw(float yaw) {
        float wrapped = yaw % 360.0F;
        return wrapped < 0.0F ? wrapped + 360.0F : wrapped;
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.7D, -1.7D);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (hasPassenger(passenger)) {
            Vec3 offset = getPassengerOffset().yRot(-getYRot() * ((float) Math.PI / 180F));
            moveFunction.accept(passenger, getX() + offset.x, getY() + offset.y, getZ() + offset.z);
        }
    }

    @Override
    protected ItemStack createPackedItem() {
        ItemStack stack = new ItemStack(TrebuchetTurretItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(TrebuchetTurretItem.CART_DATA_TAG, tag);
        return stack;
    }
}
