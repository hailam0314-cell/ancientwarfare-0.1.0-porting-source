package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.item.BallistaAmmoType;

public class BallistaBoltEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Integer> AMMO_TYPE = SynchedEntityData.defineId(BallistaBoltEntity.class, EntityDataSerializers.INT);

    public BallistaBoltEntity(EntityType<? extends BallistaBoltEntity> type, Level level) {
        super(type, level);
    }

    public BallistaBoltEntity(Level level, LivingEntity shooter, BallistaAmmoType ammoType) {
        super(AWCoreEntityTypes.BALLISTA_BOLT.get(), shooter, level);
        setAmmoType(ammoType);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AMMO_TYPE, BallistaAmmoType.WOOD.ordinal());
    }

    public BallistaAmmoType getAmmoType() {
        int index = entityData.get(AMMO_TYPE);
        BallistaAmmoType[] values = BallistaAmmoType.values();
        return values[Math.max(0, Math.min(values.length - 1, index))];
    }

    public void setAmmoType(BallistaAmmoType ammoType) {
        entityData.set(AMMO_TYPE, ammoType.ordinal());
    }

    @Override
    protected Item getDefaultItem() {
        return switch (getAmmoType()) {
            case IRON -> AWCoreItems.AMMO_BALLISTA_BOLT_IRON.get();
            case FLAME -> AWCoreItems.AMMO_BALLISTA_BOLT_FLAME.get();
            case EXPLOSIVE -> AWCoreItems.AMMO_BALLISTA_BOLT_EXPLOSIVE.get();
            case WOOD -> AWCoreItems.AMMO_BALLISTA_BOLT.get();
        };
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = getOwner();
        BallistaAmmoType ammoType = getAmmoType();
        target.hurt(damageSources().thrown(this, owner), ammoType.damage());
        if (ammoType.flaming()) {
            target.setSecondsOnFire(ammoType.explosive() ? 3 : 4);
        }
        if (ammoType.explosive()) {
            level().explode(owner, getX(), getY(), getZ(), 1.2F, Level.ExplosionInteraction.TNT);
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) {
            return;
        }
        BallistaAmmoType ammoType = getAmmoType();
        if (ammoType.explosive()) {
            BlockPos pos = result.getBlockPos().relative(result.getDirection());
            level().explode(getOwner(), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 0.8F, Level.ExplosionInteraction.TNT);
        } else if (ammoType.flaming()) {
            BlockPos pos = result.getBlockPos().relative(result.getDirection());
            if (level().getBlockState(pos).isAir()) {
                level().setBlock(pos, Blocks.FIRE.defaultBlockState(), 11);
            }
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("AmmoType", getAmmoType().name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AmmoType")) {
            try {
                setAmmoType(BallistaAmmoType.valueOf(tag.getString("AmmoType")));
            } catch (IllegalArgumentException ignored) {
                setAmmoType(BallistaAmmoType.WOOD);
            }
        }
    }
}