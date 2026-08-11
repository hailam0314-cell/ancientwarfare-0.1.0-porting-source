package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.CatapultAmmoType;
import net.shadowmage.ancientwarfare.core.item.TrebuchetMobileItem;

public class TrebuchetMobileEntity extends CatapultMobileEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.trebuchet_mobile");

    public TrebuchetMobileEntity(EntityType<? extends TrebuchetMobileEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean canFireAmmo(CatapultAmmoType ammoType) {
        return ammoType.weight() <= 30;
    }

    @Override
    public void setFixedTurret(boolean fixedTurret) {
        super.setFixedTurret(true);
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.7D, -1.9D);
    }

    @Override
    protected ItemStack createPackedItem() {
        ItemStack stack = new ItemStack(TrebuchetMobileItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(TrebuchetMobileItem.CART_DATA_TAG, tag);
        return stack;
    }
}
