package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.CannonMobileItem;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class CannonMobileEntity extends CannonTurretStandEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.cannon_mobile");
    private static final RawAnimation WHEEL_ROLL = RawAnimation.begin().thenLoop("animation.ancientwarfare.cannon_mobile.wheel_roll");

    public CannonMobileEntity(EntityType<? extends CannonMobileEntity> type, Level level) {
        super(type, level);
        setNoGravity(false);
    }

    @Override
    protected boolean isMobileCannon() {
        return true;
    }

    @Override
    public void tick() {
        setNoGravity(false);
        super.tick();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wheel", 0, this::wheelAnimation));
        super.registerControllers(controllers);
    }

    private PlayState wheelAnimation(AnimationState<CannonMobileEntity> state) {
        if (getDeltaMovement().horizontalDistanceSqr() > 0.0004D) {
            state.setAnimation(WHEEL_ROLL);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.55D, -1.75D);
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
        ItemStack stack = new ItemStack(CannonMobileItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(CannonMobileItem.CART_DATA_TAG, tag);
        return stack;
    }
}
