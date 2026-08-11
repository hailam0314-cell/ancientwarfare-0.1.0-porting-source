package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.CannonAmmoItem;
import net.shadowmage.ancientwarfare.core.item.CannonAmmoType;
import net.shadowmage.ancientwarfare.core.item.CannonTurretStandItem;
import net.shadowmage.ancientwarfare.core.common.siege.SiegeWeaponControl;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class CannonTurretStandEntity extends ChestPushcartEntity implements SiegeWeaponControl {
    public static final int STORAGE_SLOT_COUNT = 27;
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.cannon_turret_stand");
    private static final Component FIXED_MENU_TITLE = Component.translatable("container.ancientwarfare.cannon_stand_fixed");
    private static final float MIN_PITCH = -12.0F;
    private static final float MAX_PITCH = 27.0F;
    private static final float YAW_SPEED = 2.0F;
    private static final float PITCH_SPEED = 1.0F;
    private static final float AI_YAW_SPEED = 3.0F;
    private static final float AI_PITCH_SPEED = 1.5F;
    private static final int FIRE_COOLDOWN_TICKS = 50;
    private static final int FIRE_ANIMATION_LENGTH_TICKS = 12;
    private static final byte FIRE_ANIMATION_EVENT = 61;
    private static final RawAnimation FIRE = RawAnimation.begin().thenPlay("animation.ancientwarfare.cannon_turret_stand.fire_recoil");
    private static final EntityDataAccessor<Float> TURRET_PITCH = SynchedEntityData.defineId(CannonTurretStandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURRET_YAW = SynchedEntityData.defineId(CannonTurretStandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> FIRE_ANIMATION_TICKS = SynchedEntityData.defineId(CannonTurretStandEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FIXED_TURRET = SynchedEntityData.defineId(CannonTurretStandEntity.class, EntityDataSerializers.BOOLEAN);
    private int fireCooldown;
    private int previousFireAnimationTicks;

    public CannonTurretStandEntity(EntityType<? extends CannonTurretStandEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TURRET_PITCH, 0.0F);
        entityData.define(TURRET_YAW, 0.0F);
        entityData.define(FIRE_ANIMATION_TICKS, 0);
        entityData.define(FIXED_TURRET, false);
    }

    @Override
    public int getContainerSize() {
        return STORAGE_SLOT_COUNT;
    }

    @Override
    protected float maxHealthForLevel(int level) {
        return VehicleDurability.attackHealth(level);
    }

    @Override
    protected float armorForLevel(int level) {
        return VehicleDurability.attackArmor(level);
    }

    public float getTurretPitch() {
        return entityData.get(TURRET_PITCH);
    }

    public float getTurretYaw() {
        return entityData.get(TURRET_YAW);
    }

    public int getFireAnimationTicks() {
        return entityData.get(FIRE_ANIMATION_TICKS);
    }

    public boolean hasFixedTurret() {
        return entityData.get(FIXED_TURRET);
    }

    public void setFixedTurret(boolean fixedTurret) {
        entityData.set(FIXED_TURRET, fixedTurret);
        if (fixedTurret) {
            entityData.set(TURRET_YAW, 0.0F);
        }
    }

    public void applyStandInput(float pitchInput, float yawInput) {
        if (Math.abs(pitchInput) > 1.0E-4F) {
            entityData.set(TURRET_PITCH, clamp(getTurretPitch() + pitchInput * PITCH_SPEED, MIN_PITCH, MAX_PITCH));
        }
        if (!hasFixedTurret() && Math.abs(yawInput) > 1.0E-4F) {
            entityData.set(TURRET_YAW, wrapDegrees(getTurretYaw() + yawInput * YAW_SPEED));
        }
    }

    @Override
    public void tick() {
        if (!isMobileCannon()) {
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
        }
        double fixedX = getX();
        double fixedY = getY();
        double fixedZ = getZ();
        super.tick();
        if (fireCooldown > 0) {
            fireCooldown--;
        }
        if (getFireAnimationTicks() > 0) {
            entityData.set(FIRE_ANIMATION_TICKS, getFireAnimationTicks() - 1);
        }
        if (!isMobileCannon()) {
            setDeltaMovement(Vec3.ZERO);
            moveTo(fixedX, fixedY, fixedZ, getYRot(), getXRot());
        }
    }

    protected boolean isMobileCannon() {
        return false;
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
        fireAmmo(ammoSlot.ammoType());
        fireCooldown = FIRE_COOLDOWN_TICKS;
        entityData.set(FIRE_ANIMATION_TICKS, FIRE_ANIMATION_LENGTH_TICKS);
        level().broadcastEntityEvent(this, FIRE_ANIMATION_EVENT);
        return true;
    }

    @Override
    public void handleEntityEvent(byte eventId) {
        if (eventId == FIRE_ANIMATION_EVENT) {
            entityData.set(FIRE_ANIMATION_TICKS, FIRE_ANIMATION_LENGTH_TICKS);
            previousFireAnimationTicks = 0;
            return;
        }
        super.handleEntityEvent(eventId);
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
        if (!SiegeWeaponNpcControl.canAttack(this, target, 4.0D, 128.0D)) {
            return false;
        }
        float worldYaw = SiegeWeaponNpcControl.worldYawTo(target, this);
        if (hasFixedTurret() && !isMobileCannon()
                && Math.abs(Mth.wrapDegrees(worldYaw - getYRot())) > 4.0F) {
            return false;
        }
        float pitch = SiegeWeaponNpcControl.ballisticPitchTo(target, this, muzzleHeight(), projectileSpeed(), projectileGravity());
        return pitch >= MIN_PITCH && pitch <= MAX_PITCH
                && SiegeWeaponNpcControl.hasClearBallisticPath(level(), this, target, muzzleHeight(), projectileSpeed(), projectileGravity(),
                        hasFixedTurret() && !isMobileCannon() ? getYRot() : worldYaw, pitch);
    }

    @Override public double minimumAttackRange() { return 4.0D; }
    @Override public double maximumAttackRange() { return 128.0D; }
    @Override public boolean isMobile() { return isMobileCannon(); }

    @Override
    public void aimAt(NpcBaseEntity engineer, LivingEntity target) {
        float worldYaw = SiegeWeaponNpcControl.worldYawTo(target, this);
        if (isMobileCannon()) {
            float nextYaw = Mth.approachDegrees(getYRot(), worldYaw, AI_YAW_SPEED);
            SiegeWeaponNpcControl.faceVehicle(this, nextYaw);
            entityData.set(TURRET_YAW, 0.0F);
        } else if (hasFixedTurret()) {
            entityData.set(TURRET_YAW, 0.0F);
        } else {
            float targetYaw = SiegeWeaponNpcControl.localYaw(worldYaw, this);
            entityData.set(TURRET_YAW, wrapDegrees(Mth.approachDegrees(getTurretYaw(), targetYaw, AI_YAW_SPEED)));
        }
        float targetPitch = clamp(SiegeWeaponNpcControl.ballisticPitchTo(
                target, this, muzzleHeight(), projectileSpeed(), projectileGravity()), MIN_PITCH, MAX_PITCH);
        entityData.set(TURRET_PITCH, Mth.approach(getTurretPitch(), targetPitch, AI_PITCH_SPEED));
    }

    @Override
    public boolean fireAt(NpcBaseEntity engineer, LivingEntity target) {
        SiegeWeaponNpcControl.supplyFactionAmmo(engineer, this, new ItemStack(AWCoreItems.AMMO_IRON_SHOT_10.get()));
        return canAttackTarget(target) && isAimedAt(target) && tryFire();
    }

    private boolean isAimedAt(LivingEntity target) {
        float worldYaw = SiegeWeaponNpcControl.worldYawTo(target, this);
        float yawError = hasFixedTurret() || isMobileCannon()
                ? Math.abs(Mth.wrapDegrees(worldYaw - getYRot()))
                : Math.abs(Mth.wrapDegrees(SiegeWeaponNpcControl.localYaw(worldYaw, this) - getTurretYaw()));
        float targetPitch = SiegeWeaponNpcControl.ballisticPitchTo(
                target, this, muzzleHeight(), projectileSpeed(), projectileGravity());
        return yawError <= 4.0F && Math.abs(targetPitch - getTurretPitch()) <= 2.0F;
    }

    @Override
    public float projectileSpeed() {
        return 3.8F;
    }

    @Override
    public double muzzleHeight() {
        return 1.45D;
    }

    private void fireAmmo(CannonAmmoType ammoType) {
        LivingEntity shooter = getControllingPassenger();
        double yaw = Math.toRadians(getYRot() + getTurretYaw());
        double pitch = Math.toRadians(getTurretPitch());
        double cosPitch = Math.cos(pitch);
        Vec3 direction = new Vec3(-Math.sin(yaw) * cosPitch, Math.sin(pitch), Math.cos(yaw) * cosPitch).normalize();
        Vec3 muzzle = position().add(direction.scale(1.55D)).add(0.0D, 1.45D, 0.0D);
        if (ammoType.pelletsOnLaunch()) {
            spawnPellets(shooter, ammoType, muzzle, direction);
        } else {
            CannonShotEntity shot = new CannonShotEntity(level(), shooter, ammoType, false);
            shot.moveTo(muzzle.x, muzzle.y, muzzle.z, getYRot() + getTurretYaw(), getTurretPitch());
            shot.shoot(direction.x, direction.y, direction.z, 3.8F, 0.18F);
            level().addFreshEntity(shot);
        }
    }

    public void spawnPellets(LivingEntity shooter, CannonAmmoType ammoType, Vec3 muzzle, Vec3 direction) {
        int count = Math.min(32, Math.max(1, ammoType.pelletCount()));
        for (int i = 0; i < count; i++) {
            Vec3 spread = direction.add(
                    (random.nextDouble() - 0.5D) * 0.28D,
                    (random.nextDouble() - 0.5D) * 0.18D,
                    (random.nextDouble() - 0.5D) * 0.28D).normalize();
            CannonShotEntity pellet = new CannonShotEntity(level(), shooter, ammoType, true);
            pellet.moveTo(muzzle.x, muzzle.y, muzzle.z, getYRot() + getTurretYaw(), getTurretPitch());
            pellet.shoot(spread.x, spread.y, spread.z, 3.2F, 0.35F);
            level().addFreshEntity(pellet);
        }
    }

    private AmmoSlot findLoadedAmmo() {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = getItem(i);
            CannonAmmoType ammoType = CannonAmmoItem.ammoType(stack);
            if (ammoType != null) {
                return new AmmoSlot(i, ammoType);
            }
        }
        return null;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return CannonAmmoItem.ammoType(stack) != null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "fire", 0, this::fireAnimation));
    }

    private PlayState fireAnimation(AnimationState<CannonTurretStandEntity> state) {
        int ticks = getFireAnimationTicks();
        if (ticks > 0) {
            if (previousFireAnimationTicks <= 0) {
                state.getController().forceAnimationReset();
            }
            previousFireAnimationTicks = ticks;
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
        return new Vec3(0.0D, 0.78D, -1.10D);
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
        ItemStack stack = new ItemStack(CannonTurretStandItem.itemForMaterialLevel(getMaterialLevel(), hasFixedTurret()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(CannonTurretStandItem.CART_DATA_TAG, tag);
        return stack;
    }

    @Override
    public void loadCartData(CompoundTag tag) {
        super.loadCartData(tag);
        entityData.set(TURRET_PITCH, clamp(tag.getFloat("TurretPitch"), MIN_PITCH, MAX_PITCH));
        setFixedTurret(tag.getBoolean("FixedTurret"));
        entityData.set(TURRET_YAW, hasFixedTurret() ? 0.0F : wrapDegrees(tag.getFloat("TurretYaw")));
    }

    @Override
    public void saveCartData(CompoundTag tag) {
        super.saveCartData(tag);
        tag.putFloat("TurretPitch", getTurretPitch());
        tag.putFloat("TurretYaw", getTurretYaw());
        tag.putBoolean("FixedTurret", hasFixedTurret());
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float wrapDegrees(float yaw) {
        float wrapped = yaw % 360.0F;
        return wrapped < 0.0F ? wrapped + 360.0F : wrapped;
    }

    private record AmmoSlot(int slot, CannonAmmoType ammoType) {}
}
