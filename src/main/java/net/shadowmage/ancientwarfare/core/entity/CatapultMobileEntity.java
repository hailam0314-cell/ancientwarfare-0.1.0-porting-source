package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.CatapultAmmoItem;
import net.shadowmage.ancientwarfare.core.item.CatapultAmmoType;
import net.shadowmage.ancientwarfare.core.item.CatapultMobileItem;
import net.shadowmage.ancientwarfare.core.common.siege.SiegeWeaponControl;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class CatapultMobileEntity extends ChestPushcartEntity implements SiegeWeaponControl {
    private static final float MAX_TURRET_YAW = 45.0F;
    protected static final EntityDataAccessor<Float> TURRET_YAW = SynchedEntityData.defineId(CatapultMobileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> FIRE_ANIMATION_TICKS = SynchedEntityData.defineId(CatapultMobileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VELOCITY_BONUS = SynchedEntityData.defineId(CatapultMobileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FIXED_TURRET = SynchedEntityData.defineId(CatapultMobileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.catapult_mobile");
    private static final Component FIXED_MENU_TITLE = Component.translatable("container.ancientwarfare.catapult_mobile_fixed");
    private static final RawAnimation WHEEL_ROLL = RawAnimation.begin().thenLoop("animation.catapult_wheels_roll");
    private static final RawAnimation FIRE = RawAnimation.begin().thenPlay("animation.catapult_fire2");
    private static final int FIRE_COOLDOWN_TICKS = 60;
    private static final int FIRE_ANIMATION_LENGTH_TICKS = 27;
    private static final float MAX_VELOCITY_BONUS = 0.30F;
    private int fireCooldown;
    private int previousFireAnimationTicks;

    public CatapultMobileEntity(EntityType<? extends CatapultMobileEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TURRET_YAW, 0.0F);
        entityData.define(FIRE_ANIMATION_TICKS, 0);
        entityData.define(VELOCITY_BONUS, 0.0F);
        entityData.define(FIXED_TURRET, false);
    }

    public float getTurretYaw() {
        return entityData.get(TURRET_YAW);
    }

    public boolean hasFixedTurret() {
        return entityData.get(FIXED_TURRET);
    }

    public void setFixedTurret(boolean fixedTurret) {
        setFixedTurretRaw(fixedTurret);
    }

    protected void setFixedTurretRaw(boolean fixedTurret) {
        entityData.set(FIXED_TURRET, fixedTurret);
        if (fixedTurret) {
            entityData.set(TURRET_YAW, 0.0F);
        }
    }

    public void adjustTurret(float yawDelta) {
        entityData.set(TURRET_YAW, hasFixedTurret() ? 0.0F : clampTurretYaw(getTurretYaw() + yawDelta));
    }

    protected float clampTurretYaw(float yaw) {
        return clamp(yaw, -MAX_TURRET_YAW, MAX_TURRET_YAW);
    }

    public float getVelocityBonus() {
        return entityData.get(VELOCITY_BONUS);
    }

    public int getVelocityBonusPercent() {
        return Math.round(getVelocityBonus() * 100.0F);
    }

    public void adjustLaunchVelocity(float bonusDelta) {
        entityData.set(VELOCITY_BONUS, clamp(getVelocityBonus() + bonusDelta, 0.0F, MAX_VELOCITY_BONUS));
    }

    public int getFireAnimationTicks() {
        return entityData.get(FIRE_ANIMATION_TICKS);
    }

    protected float getLaunchYawDegrees() {
        // The catapult model renderer already accounts for the model's local
        // orientation. Projectile motion must use the vehicle's actual world
        // facing, otherwise fixed and rotating catapults fire backwards.
        return getYRot() + getTurretYaw();
    }
    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public void tick() {
        super.tick();
        if (fireCooldown > 0) {
            fireCooldown--;
        }
        if (getFireAnimationTicks() > 0) {
            entityData.set(FIRE_ANIMATION_TICKS, getFireAnimationTicks() - 1);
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
        CatapultShotEntity shot = new CatapultShotEntity(level(), shooter, ammoSlot.ammoType());
        double yaw = Math.toRadians(getLaunchYawDegrees());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw)).normalize();
        Vec3 muzzle = position().add(forward.scale(1.25D)).add(0.0D, 1.55D, 0.0D);
        float launchSpeed = 1.65F * (1.0F + getVelocityBonus());
        shot.moveTo(muzzle.x, muzzle.y, muzzle.z, getLaunchYawDegrees(), -24.0F);
        shot.shoot(forward.x, 0.55D, forward.z, launchSpeed, 0.75F);
        level().addFreshEntity(shot);
        fireCooldown = FIRE_COOLDOWN_TICKS;
        entityData.set(FIRE_ANIMATION_TICKS, FIRE_ANIMATION_LENGTH_TICKS);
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
        if (!SiegeWeaponNpcControl.canAttack(this, target, 8.0D, 112.0D)) {
            return false;
        }
        float worldYaw = SiegeWeaponNpcControl.worldYawTo(target, this);
        boolean fixedEmplacement = isFixedEmplacement();
        if (fixedEmplacement && Math.abs(net.minecraft.util.Mth.wrapDegrees(worldYaw - getYRot())) > 4.0F) {
            return false;
        }
        return SiegeWeaponNpcControl.hasClearBallisticPath(level(), this, target, muzzleHeight(), projectileSpeed(), projectileGravity(),
                        fixedEmplacement ? getYRot() : worldYaw, (float) Math.toDegrees(Math.atan(0.55D)));
    }

    @Override public double minimumAttackRange() { return 8.0D; }
    @Override public double maximumAttackRange() { return 112.0D; }
    @Override public boolean isMobile() { return !(this instanceof CatapultTurretStandEntity); }

    private boolean isFixedEmplacement() {
        return this instanceof TrebuchetFixedEntity && !(this instanceof TrebuchetTurretEntity)
                || this instanceof CatapultTurretStandEntity && hasFixedTurret();
    }

    @Override
    public void aimAt(NpcBaseEntity engineer, LivingEntity target) {
        float launchWorldYaw = SiegeWeaponNpcControl.worldYawTo(target, this);
        float bodyYaw = launchWorldYaw;
        if (isFixedEmplacement()) {
            entityData.set(TURRET_YAW, 0.0F);
        } else if (this instanceof CatapultTurretStandEntity || this instanceof TrebuchetTurretEntity) {
            entityData.set(TURRET_YAW, SiegeWeaponNpcControl.localYaw(bodyYaw, this));
        } else {
            SiegeWeaponNpcControl.faceVehicle(this, bodyYaw);
            entityData.set(TURRET_YAW, 0.0F);
        }
        double x = target.getX() - getX();
        double z = target.getZ() - getZ();
        double distance = Math.sqrt(x * x + z * z);
        double height = target.getY(0.5D) - (getY() + 1.55D);
        double pitch = Math.atan(0.55D);
        double denominator = 2.0D * Math.cos(pitch) * Math.cos(pitch)
                * (distance * Math.tan(pitch) - height);
        if (denominator > 0.001D) {
            double requiredSpeed = Math.sqrt(projectileGravity() * distance * distance / denominator);
            entityData.set(VELOCITY_BONUS, clamp((float) (requiredSpeed / 1.65D - 1.0D), 0.0F, MAX_VELOCITY_BONUS));
        } else {
            entityData.set(VELOCITY_BONUS, MAX_VELOCITY_BONUS);
        }
    }

    @Override
    public float projectileSpeed() {
        return 1.65F * (1.0F + getVelocityBonus());
    }

    @Override
    public double muzzleHeight() {
        return 1.55D;
    }

    @Override
    public boolean fireAt(NpcBaseEntity engineer, LivingEntity target) {
        SiegeWeaponNpcControl.supplyFactionAmmo(engineer, this, new ItemStack(AWCoreItems.AMMO_STONE_SHOT_10.get()));
        return canAttackTarget(target) && tryFire();
    }

    private AmmoSlot findLoadedAmmo() {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = getItem(i);
            CatapultAmmoType ammoType = CatapultAmmoItem.ammoType(stack);
            if (ammoType != null && canFireAmmo(ammoType)) {
                return new AmmoSlot(i, ammoType);
            }
        }
        return null;
    }

    protected boolean canFireAmmo(CatapultAmmoType ammoType) {
        return ammoType.weight() == 10 || ammoType.weight() == 15;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        CatapultAmmoType ammoType = CatapultAmmoItem.ammoType(stack);
        return ammoType == null || canFireAmmo(ammoType);
    }

    private record AmmoSlot(int slot, CatapultAmmoType ammoType) {}

    @Override
    protected float maxHealthForLevel(int level) {
        return VehicleDurability.attackHealth(level);
    }

    @Override
    protected float armorForLevel(int level) {
        return VehicleDurability.attackArmor(level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wheel", 0, this::wheelAnimation));
        controllers.add(new AnimationController<>(this, "fire", 0, this::fireAnimation));
    }

    private PlayState wheelAnimation(AnimationState<CatapultMobileEntity> state) {
        if (getDeltaMovement().horizontalDistanceSqr() > 0.0004D) {
            state.setAnimation(WHEEL_ROLL);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    private PlayState fireAnimation(AnimationState<CatapultMobileEntity> state) {
        int fireAnimationTicks = getFireAnimationTicks();
        if (fireAnimationTicks > 0) {
            if (previousFireAnimationTicks <= 0) {
                state.getController().forceAnimationReset();
            }
            previousFireAnimationTicks = fireAnimationTicks;
            state.setAnimation(FIRE);
            return PlayState.CONTINUE;
        }
        previousFireAnimationTicks = 0;
        return PlayState.STOP;
    }

    @Override
    protected Component getMenuTitle() {
        return hasFixedTurret() ? FIXED_MENU_TITLE : MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.55D, -1.70D);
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
        ItemStack stack = new ItemStack(CatapultMobileItem.itemForMaterialLevel(getMaterialLevel(), hasFixedTurret()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(CatapultMobileItem.CART_DATA_TAG, tag);
        return stack;
    }

    @Override
    public void loadCartData(CompoundTag tag) {
        super.loadCartData(tag);
        setFixedTurret(tag.getBoolean("FixedTurret"));
        entityData.set(TURRET_YAW, hasFixedTurret() ? 0.0F : tag.getFloat("TurretYaw"));
        entityData.set(VELOCITY_BONUS, clamp(tag.getFloat("VelocityBonus"), 0.0F, MAX_VELOCITY_BONUS));
    }

    @Override
    public void saveCartData(CompoundTag tag) {
        super.saveCartData(tag);
        tag.putFloat("TurretYaw", getTurretYaw());
        tag.putFloat("VelocityBonus", getVelocityBonus());
        tag.putBoolean("FixedTurret", hasFixedTurret());
    }
}
