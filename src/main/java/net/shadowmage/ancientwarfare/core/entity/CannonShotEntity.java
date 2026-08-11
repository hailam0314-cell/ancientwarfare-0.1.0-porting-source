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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.item.CannonAmmoType;

public class CannonShotEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Integer> AMMO_TYPE = SynchedEntityData.defineId(CannonShotEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PELLET = SynchedEntityData.defineId(CannonShotEntity.class, EntityDataSerializers.BOOLEAN);

    public CannonShotEntity(EntityType<? extends CannonShotEntity> type, Level level) {
        super(type, level);
    }

    public CannonShotEntity(Level level, LivingEntity shooter, CannonAmmoType ammoType, boolean pellet) {
        super(AWCoreEntityTypes.CANNON_SHOT.get(), shooter, level);
        setAmmoType(ammoType);
        setPellet(pellet);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AMMO_TYPE, CannonAmmoType.IRON_10.ordinal());
        entityData.define(PELLET, false);
    }

    public CannonAmmoType getAmmoType() {
        int index = entityData.get(AMMO_TYPE);
        CannonAmmoType[] values = CannonAmmoType.values();
        return values[Math.max(0, Math.min(values.length - 1, index))];
    }

    public void setAmmoType(CannonAmmoType ammoType) {
        entityData.set(AMMO_TYPE, ammoType.ordinal());
    }

    public boolean isPellet() {
        return entityData.get(PELLET);
    }

    public void setPellet(boolean pellet) {
        entityData.set(PELLET, pellet);
    }

    @Override
    protected Item getDefaultItem() {
        return AWCoreItems.AMMO_IRON_SHOT_10.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        CannonAmmoType ammoType = getAmmoType();
        float damage = isPellet() ? Math.max(3.0F, ammoType.damage() * 0.35F) : ammoType.damage();
        if (damage > 0.0F) {
            target.hurt(damageSources().thrown(this, getOwner()), damage);
        }
        applyImpactEffects(blockPosition(), result);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) {
            return;
        }
        applyImpactEffects(result.getBlockPos().relative(result.getDirection()), result);
        discard();
    }

    private void applyImpactEffects(BlockPos center, HitResult result) {
        CannonAmmoType ammoType = getAmmoType();
        if (!isPellet() && ammoType.pelletsOnImpact()) {
            spawnImpactPellets(ammoType);
        } else if (!isPellet() && ammoType.breaksBlocks()) {
            breakSoftBlocks(center, ammoType.weight() >= 15 ? 2 : 1);
        }
    }

    private void spawnImpactPellets(CannonAmmoType ammoType) {
        Entity owner = getOwner();
        LivingEntity shooter = owner instanceof LivingEntity living ? living : null;
        int count = Math.min(32, Math.max(1, ammoType.pelletCount()));
        for (int i = 0; i < count; i++) {
            CannonShotEntity pellet = new CannonShotEntity(level(), shooter, ammoType, true);
            pellet.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
            double x = (random.nextDouble() - 0.5D) * 0.9D;
            double y = random.nextDouble() * 0.55D;
            double z = (random.nextDouble() - 0.5D) * 0.9D;
            pellet.shoot(x, y, z, 2.0F, 0.45F);
            level().addFreshEntity(pellet);
        }
    }

    private void breakSoftBlocks(BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            BlockPos target = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
            BlockState state = level().getBlockState(target);
            float destroySpeed = state.getDestroySpeed(level(), target);
            if (!state.isAir() && destroySpeed >= 0.0F && destroySpeed <= 3.0F) {
                level().destroyBlock(target, true, this);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("AmmoType", getAmmoType().name());
        tag.putBoolean("Pellet", isPellet());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AmmoType")) {
            try {
                setAmmoType(CannonAmmoType.valueOf(tag.getString("AmmoType")));
            } catch (IllegalArgumentException ignored) {
                setAmmoType(CannonAmmoType.IRON_10);
            }
        }
        setPellet(tag.getBoolean("Pellet"));
    }
}
