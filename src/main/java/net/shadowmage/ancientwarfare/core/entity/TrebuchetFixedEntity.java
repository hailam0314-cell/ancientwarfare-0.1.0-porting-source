package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.TrebuchetFixedItem;

public class TrebuchetFixedEntity extends TrebuchetMobileEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.trebuchet_fixed");

    public TrebuchetFixedEntity(EntityType<? extends TrebuchetFixedEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void setVehicleInput(float forward, float turn) {
        if (Math.abs(forward) > 1.0E-4F) {
            adjustLaunchVelocity(forward * 0.01F);
        }
        inputForward = 0.0F;
        inputTurn = 0.0F;
    }

    @Override
    protected void updateVehicleMotion() {
        setDeltaMovement(Vec3.ZERO);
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
        ItemStack stack = new ItemStack(TrebuchetFixedItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(TrebuchetFixedItem.CART_DATA_TAG, tag);
        return stack;
    }
}