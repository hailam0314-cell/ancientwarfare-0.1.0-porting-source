package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.CatapultAmmoType;
import net.shadowmage.ancientwarfare.core.item.GiantTrebuchetItem;

public class GiantTrebuchetEntity extends TrebuchetFixedEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.giant_trebuchet");

    public GiantTrebuchetEntity(EntityType<? extends GiantTrebuchetEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean canFireAmmo(CatapultAmmoType ammoType) {
        return ammoType.weight() <= 45;
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 1.15D, -3.0D);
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
        ItemStack stack = new ItemStack(GiantTrebuchetItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(GiantTrebuchetItem.CART_DATA_TAG, tag);
        return stack;
    }
}
