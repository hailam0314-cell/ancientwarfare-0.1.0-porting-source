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
import net.shadowmage.ancientwarfare.core.item.BallistaAmmoItem;
import net.shadowmage.ancientwarfare.core.item.BallistaAmmoType;
import net.shadowmage.ancientwarfare.core.item.BallistaMobileItem;
import net.shadowmage.ancientwarfare.core.common.siege.SiegeWeaponControl;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class BallistaMobileEntity extends ChestPushcartEntity implements SiegeWeaponControl {
    public static final int STORAGE_SLOT_COUNT = 27;
    private static final float MAX_TURRET_PITCH = 27.0F;
    private static final float MIN_TURRET_PITCH = -12.0F;
    private static final float MAX_TURRET_YAW = 45.0F;
    private static final EntityDataAccessor<Float> TURRET_PITCH = SynchedEntityData.defineId(BallistaMobileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURRET_YAW = SynchedEntityData.defineId(BallistaMobileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FIXED_TURRET = SynchedEntityData.defineId(BallistaMobileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final Component TURRET_MENU_TITLE = Component.translatable("container.ancientwarfare.ballista_mobile");
    private static final Component FIXED_MENU_TITLE = Component.translatable("container.ancientwarfare.ballista_mobile_fixed");
    private static final RawAnimation WHEEL_ROLL = RawAnimation.begin().thenLoop("animation.ancientwarfare.ballista_mobile.wheel_roll");
    private static final int FIRE_COOLDOWN_TICKS = 30;
    protected int fireCooldown;

    public BallistaMobileEntity(EntityType<? extends BallistaMobileEntity> type, Level level) {
        super(type, level);
    }

    
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TURRET_PITCH, 0.0F);
        entityData.define(TURRET_YAW, 0.0F);
        entityData.define(FIXED_TURRET, false);
    }

    @Override
    public int getContainerSize() {
        return STORAGE_SLOT_COUNT;
    }

    public float getTurretPitch() {
        return entityData.get(TURRET_PITCH);
    }

    public float getTurretYaw() {
        return entityData.get(TURRET_YAW);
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

    public void adjustTurret(float pitchDelta, float yawDelta) {
        setTurretPitch(clamp(getTurretPitch() + pitchDelta, MIN_TURRET_PITCH, MAX_TURRET_PITCH));
        setTurretYaw(hasFixedTurret() ? 0.0F : clamp(getTurretYaw() + yawDelta, -MAX_TURRET_YAW, MAX_TURRET_YAW));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    protected void setTurretPitch(float pitch) {
        entityData.set(TURRET_PITCH, pitch);
    }

    protected void setTurretYaw(float yaw) {
        entityData.set(TURRET_YAW, yaw);
    }

    @Override
    protected final float maxHealthForLevel(int level) {
        return ballistaMaxHealthForLevel(level);
    }

    @Override
    protected final float armorForLevel(int level) {
        return ballistaArmorForLevel(level);
    }

    public static float ballistaMaxHealthForLevel(int level) {
        return VehicleDurability.attackHealth(level);
    }

    public static float ballistaArmorForLevel(int level) {
        return VehicleDurability.attackArmor(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (fireCooldown > 0) {
            fireCooldown--;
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
        BallistaBoltEntity bolt = new BallistaBoltEntity(level(), shooter, ammoSlot.ammoType());
        double yaw = Math.toRadians(getYRot() + getTurretYaw());
        double pitch = Math.toRadians(getTurretPitch());
        double cosPitch = Math.cos(pitch);
        Vec3 direction = new Vec3(-Math.sin(yaw) * cosPitch, Math.sin(pitch), Math.cos(yaw) * cosPitch).normalize();
        Vec3 muzzle = position().add(direction.scale(1.85D)).add(0.0D, 1.65D, 0.0D);
        bolt.moveTo(muzzle.x, muzzle.y, muzzle.z, getYRot() + getTurretYaw(), getTurretPitch());
        bolt.shoot(direction.x, direction.y, direction.z, 3.4F, 0.35F);
        level().addFreshEntity(bolt);
        fireCooldown = FIRE_COOLDOWN_TICKS;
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
        if (!SiegeWeaponNpcControl.canAttack(this, target, 3.0D, 96.0D)) {
            return false;
        }
        float worldYaw = SiegeWeaponNpcControl.worldYawTo(target, this);
        if (this instanceof BallistaStandFixedEntity
                && Math.abs(net.minecraft.util.Mth.wrapDegrees(worldYaw - getYRot())) > 4.0F) {
            return false;
        }
        float pitch = SiegeWeaponNpcControl.ballisticPitchTo(target, this, muzzleHeight(), projectileSpeed(), projectileGravity());
        return pitch >= MIN_TURRET_PITCH && pitch <= MAX_TURRET_PITCH
                && SiegeWeaponNpcControl.hasClearBallisticPath(level(), this, target, muzzleHeight(), projectileSpeed(), projectileGravity(),
                        this instanceof BallistaStandFixedEntity ? getYRot() : worldYaw, pitch);
    }

    @Override public double minimumAttackRange() { return 3.0D; }
    @Override public double maximumAttackRange() { return 96.0D; }
    @Override public boolean isMobile() { return !(this instanceof BallistaTurretStandEntity); }

    @Override
    public void aimAt(NpcBaseEntity engineer, LivingEntity target) {
        float worldYaw = SiegeWeaponNpcControl.worldYawTo(target, this);
        if (this instanceof BallistaStandFixedEntity) {
            setTurretYaw(0.0F);
        } else if (this instanceof BallistaTurretStandEntity) {
            setTurretYaw(SiegeWeaponNpcControl.localYaw(worldYaw, this));
        } else {
            SiegeWeaponNpcControl.faceVehicle(this, worldYaw);
            setTurretYaw(0.0F);
        }
        setTurretPitch(clamp(SiegeWeaponNpcControl.ballisticPitchTo(
                target, this, muzzleHeight(), projectileSpeed(), projectileGravity()), MIN_TURRET_PITCH, MAX_TURRET_PITCH));
    }

    @Override
    public float projectileSpeed() {
        return 3.4F;
    }

    @Override
    public double muzzleHeight() {
        return 1.65D;
    }

    @Override
    public boolean fireAt(NpcBaseEntity engineer, LivingEntity target) {
        SiegeWeaponNpcControl.supplyFactionAmmo(engineer, this, new ItemStack(AWCoreItems.AMMO_BALLISTA_BOLT.get()));
        return canAttackTarget(target) && tryFire();
    }

    private AmmoSlot findLoadedAmmo() {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = getItem(i);
            BallistaAmmoType ammoType = BallistaAmmoItem.ammoType(stack);
            if (ammoType != null) {
                return new AmmoSlot(i, ammoType);
            }
        }
        return null;
    }

    private record AmmoSlot(int slot, BallistaAmmoType ammoType) {}
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wheel", 0, this::wheelAnimation));
    }

    private PlayState wheelAnimation(AnimationState<BallistaMobileEntity> state) {
        if (getDeltaMovement().horizontalDistanceSqr() > 0.0004D) {
            state.setAnimation(WHEEL_ROLL);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    @Override
    protected Component getMenuTitle() {
        return hasFixedTurret() ? FIXED_MENU_TITLE : TURRET_MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.85D, -1.20D);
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
        ItemStack stack = new ItemStack(BallistaMobileItem.itemForMaterialLevel(getMaterialLevel(), hasFixedTurret()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(BallistaMobileItem.CART_DATA_TAG, tag);
        return stack;
    }

    @Override
    public void loadCartData(CompoundTag tag) {
        super.loadCartData(tag);
        setFixedTurret(tag.getBoolean("FixedTurret"));
    }

    @Override
    public void saveCartData(CompoundTag tag) {
        super.saveCartData(tag);
        tag.putBoolean("FixedTurret", hasFixedTurret());
    }
}
