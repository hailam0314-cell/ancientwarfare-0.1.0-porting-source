package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.HwachaAmmoItem;
import net.shadowmage.ancientwarfare.core.item.HwachaAmmoType;
import net.shadowmage.ancientwarfare.core.item.HwachaItem;
import net.shadowmage.ancientwarfare.core.common.siege.SiegeWeaponControl;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class HwachaEntity extends ChestPushcartEntity implements SiegeWeaponControl {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.hwacha");
    private static final RawAnimation WHEEL_ROLL = RawAnimation.begin().thenLoop("animation.hwacha.wheels_roll");
    private static final int FIRE_INTERVAL_TICKS = 5;
    private static final int RACK_COLUMNS = 9;
    private static final int RACK_ROCKETS = 36;
    private static final float LAUNCH_PITCH = 39.0F;
    private static final float ROCKET_SPEED = 1.9F;
    private int fireCooldown;
    private int nextRocketIndex;
    private int npcBurstRemaining;
    private int npcBurstRestTicks;

    public HwachaEntity(EntityType<? extends HwachaEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected final float maxHealthForLevel(int level) {
        return VehicleDurability.attackHealth(level);
    }

    @Override
    protected final float armorForLevel(int level) {
        return VehicleDurability.attackArmor(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (fireCooldown > 0) {
            fireCooldown--;
        }
        if (npcBurstRestTicks > 0) {
            npcBurstRestTicks--;
        }
    }

    public boolean tryFire() {
        if (level().isClientSide || fireCooldown > 0) {
            return false;
        }
        AmmoSlot ammoSlot = findLoadedAmmo();
        if (ammoSlot == null) {
            return false;
        }
        ItemStack stack = getItem(ammoSlot.slot());
        stack.shrink(1);
        setItem(ammoSlot.slot(), stack);
        setChanged();
        LivingEntity shooter = getControllingPassenger();
        HwachaRocketEntity rocket = new HwachaRocketEntity(level(), shooter, ammoSlot.ammoType());
        int rocketIndex = nextRocketIndex;
        nextRocketIndex = (nextRocketIndex + 1) % RACK_ROCKETS;
        int row = rocketIndex / RACK_COLUMNS;
        int column = rocketIndex % RACK_COLUMNS;
        float yawSpread = (random.nextFloat() - random.nextFloat()) * 4.5F;
        float pitchSpread = (random.nextFloat() - random.nextFloat()) * 2.0F;
        double yaw = Math.toRadians(getYRot() + yawSpread);
        double pitch = Math.toRadians(LAUNCH_PITCH + pitchSpread);
        double cosPitch = Math.cos(pitch);
        Vec3 direction = new Vec3(-Math.sin(yaw) * cosPitch, Math.sin(pitch), Math.cos(yaw) * cosPitch).normalize();
        Vec3 side = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw)).normalize();
        // Keep the projectile origin outside the 2.8-block-wide vehicle hitbox.
        // At the old distance the upward launch angle still left the rocket
        // inside the hwacha on its first tick, so it could immediately collide
        // and disappear for both player and NPC firing.
        Vec3 muzzle = position()
                .add(direction.scale(2.0D))
                .add(side.scale((column - 4) * 0.12D))
                .add(0.0D, 1.15D + row * 0.10D, 0.0D);
        rocket.moveTo(muzzle.x, muzzle.y, muzzle.z, getYRot() + yawSpread, -(LAUNCH_PITCH + pitchSpread));
        rocket.shoot(direction.x, direction.y, direction.z, ROCKET_SPEED, 0.45F);
        level().addFreshEntity(rocket);
        fireCooldown = FIRE_INTERVAL_TICKS;
        return true;
    }

    @Override
    public boolean canBeOperatedBy(NpcBaseEntity engineer) {
        return SiegeWeaponNpcControl.canOperate(this, engineer);
    }

    @Override
    public boolean beginOperation(NpcBaseEntity engineer) {
        return SiegeWeaponNpcControl.beginOperation(this, engineer);
    }

    @Override
    public void stopOperation(NpcBaseEntity engineer) {
        SiegeWeaponNpcControl.stopOperation(this, engineer);
    }

    @Override
    public boolean canAttackTarget(LivingEntity target) {
        return SiegeWeaponNpcControl.canAttack(this, target, 10.0D, 80.0D)
                && SiegeWeaponNpcControl.hasClearBallisticPath(level(), this, target, 1.15D, ROCKET_SPEED, 0.045D,
                        getYRot(), LAUNCH_PITCH);
    }

    @Override public double minimumAttackRange() { return 10.0D; }
    @Override public double maximumAttackRange() { return 80.0D; }
    @Override public boolean isMobile() { return true; }

    @Override
    public void aimAt(NpcBaseEntity engineer, LivingEntity target) {
        SiegeWeaponNpcControl.faceVehicle(this, SiegeWeaponNpcControl.worldYawTo(target, this));
    }

    @Override
    public float projectileSpeed() {
        return ROCKET_SPEED;
    }

    @Override
    public float projectileGravity() {
        return 0.045F;
    }

    @Override
    public boolean fireAt(NpcBaseEntity engineer, LivingEntity target) {
        if (npcBurstRestTicks > 0) {
            return false;
        }
        SiegeWeaponNpcControl.supplyFactionAmmo(engineer, this, new ItemStack(AWCoreItems.AMMO_HWACHA_ROCKET.get()));
        if (npcBurstRemaining <= 0) {
            npcBurstRemaining = 16;
        }
        if (!canAttackTarget(target) || !tryFire()) {
            return false;
        }
        npcBurstRemaining--;
        if (npcBurstRemaining <= 0) {
            npcBurstRestTicks = 40;
        }
        return true;
    }

    private AmmoSlot findLoadedAmmo() {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = getItem(i);
            HwachaAmmoType ammoType = HwachaAmmoItem.ammoType(stack);
            if (ammoType != null) {
                return new AmmoSlot(i, ammoType);
            }
        }
        return null;
    }

    private record AmmoSlot(int slot, HwachaAmmoType ammoType) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wheel", 0, this::wheelAnimation));
    }

    private PlayState wheelAnimation(AnimationState<HwachaEntity> state) {
        if (getDeltaMovement().horizontalDistanceSqr() > 0.0004D) {
            state.setAnimation(WHEEL_ROLL);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.72D, -1.45D);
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
        ItemStack stack = new ItemStack(HwachaItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(HwachaItem.CART_DATA_TAG, tag);
        return stack;
    }
}
