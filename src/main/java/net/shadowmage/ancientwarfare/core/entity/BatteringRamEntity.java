package net.shadowmage.ancientwarfare.core.entity;

import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.item.BatteringRamItem;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class BatteringRamEntity extends ChestPushcartEntity {
    private static final Component MENU_TITLE = Component.translatable("container.ancientwarfare.battering_ram");
    private static final RawAnimation WHEEL_ROLL = RawAnimation.begin().thenLoop("animation.battering_ram.wheels_roll");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.battering_ram.attack");
    private static final EntityDataAccessor<Integer> ATTACK_ANIMATION_TICKS = SynchedEntityData.defineId(BatteringRamEntity.class, EntityDataSerializers.INT);
    private static final int ATTACK_COOLDOWN_TICKS = 30;
    private static final int ATTACK_ANIMATION_LENGTH_TICKS = 16;
    private int attackCooldown;
    private int previousAttackAnimationTicks;

    public BatteringRamEntity(EntityType<? extends BatteringRamEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ATTACK_ANIMATION_TICKS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        if (getAttackAnimationTicks() > 0) {
            entityData.set(ATTACK_ANIMATION_TICKS, getAttackAnimationTicks() - 1);
        }
    }

    public int getAttackAnimationTicks() {
        return entityData.get(ATTACK_ANIMATION_TICKS);
    }

    public boolean tryAttack() {
        if (level().isClientSide || attackCooldown > 0) {
            return false;
        }
        LivingEntity rider = getControllingPassenger();
        double yaw = Math.toRadians(getYRot() + 180.0F);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw)).normalize();
        Vec3 center = position().add(forward.scale(1.75D)).add(0.0D, 0.9D, 0.0D);
        AABB attackBox = new AABB(center.x - 1.15D, center.y - 0.8D, center.z - 1.15D,
                center.x + 1.15D, center.y + 0.8D, center.z + 1.15D);
        DamageSource source = rider != null ? damageSources().mobAttack(rider) : damageSources().generic();
        float damage = attackDamageForLevel(getMaterialLevel());
        List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class, attackBox,
                target -> target != rider && !getPassengers().contains(target) && target.isAlive());
        boolean hit = false;
        for (LivingEntity target : targets) {
            hit |= target.hurt(source, damage);
        }
        attackCooldown = ATTACK_COOLDOWN_TICKS;
        entityData.set(ATTACK_ANIMATION_TICKS, ATTACK_ANIMATION_LENGTH_TICKS);
        return hit;
    }

    private static float attackDamageForLevel(int level) {
        return switch (Math.max(0, Math.min(VARIANT_COUNT - 1, level))) {
            case 1 -> 14.0F;
            case 2 -> 18.0F;
            case 3 -> 24.0F;
            case 4 -> 32.0F;
            default -> 10.0F;
        };
    }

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
        controllers.add(new AnimationController<>(this, "attack", 0, this::attackAnimation));
    }

    private PlayState wheelAnimation(AnimationState<BatteringRamEntity> state) {
        if (getDeltaMovement().horizontalDistanceSqr() > 0.0004D) {
            state.setAnimation(WHEEL_ROLL);
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    private PlayState attackAnimation(AnimationState<BatteringRamEntity> state) {
        int ticks = getAttackAnimationTicks();
        if (ticks > 0) {
            if (previousAttackAnimationTicks <= 0) {
                state.getController().forceAnimationReset();
            }
            previousAttackAnimationTicks = ticks;
            state.setAnimation(ATTACK);
            return PlayState.CONTINUE;
        }
        previousAttackAnimationTicks = 0;
        return PlayState.STOP;
    }

    @Override
    protected Component getMenuTitle() {
        return MENU_TITLE;
    }

    @Override
    protected Vec3 getPassengerOffset() {
        return new Vec3(0.0D, 0.65D, 1.8D);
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
        ItemStack stack = new ItemStack(BatteringRamItem.itemForMaterialLevel(getMaterialLevel()));
        CompoundTag tag = new CompoundTag();
        saveCartData(tag);
        stack.getOrCreateTag().put(BatteringRamItem.CART_DATA_TAG, tag);
        return stack;
    }
}
