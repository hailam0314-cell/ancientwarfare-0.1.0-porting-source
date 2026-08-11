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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.item.CatapultAmmoType;

public class CatapultShotEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Integer> AMMO_TYPE = SynchedEntityData.defineId(CatapultShotEntity.class, EntityDataSerializers.INT);

    public CatapultShotEntity(EntityType<? extends CatapultShotEntity> type, Level level) {
        super(type, level);
    }

    public CatapultShotEntity(Level level, LivingEntity shooter, CatapultAmmoType ammoType) {
        super(AWCoreEntityTypes.CATAPULT_SHOT.get(), shooter, level);
        setAmmoType(ammoType);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AMMO_TYPE, CatapultAmmoType.STONE_10.ordinal());
    }

    public CatapultAmmoType getAmmoType() {
        int index = entityData.get(AMMO_TYPE);
        CatapultAmmoType[] values = CatapultAmmoType.values();
        return values[Math.max(0, Math.min(values.length - 1, index))];
    }

    public void setAmmoType(CatapultAmmoType ammoType) {
        entityData.set(AMMO_TYPE, ammoType.ordinal());
    }

    @Override
    protected Item getDefaultItem() {
        return AWCoreItems.AMMO_STONE_SHOT_10.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        CatapultAmmoType ammoType = getAmmoType();
        if (ammoType.damage() > 0.0F) {
            target.hurt(damageSources().thrown(this, getOwner()), ammoType.damage());
        }
        if (ammoType.flaming()) {
            target.setSecondsOnFire(ammoType.spreadsNapalm() ? 8 : 4);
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
        CatapultAmmoType ammoType = getAmmoType();
        if (ammoType.explosive()) {
            level().explode(getOwner(), getX(), getY(), getZ(), ammoType.explosionPower(), Level.ExplosionInteraction.TNT);
            return;
        }
        if (ammoType.ignitesArea()) {
            placeFire(center, ammoType.areaTier());
        } else if (ammoType.spreadsNapalm()) {
            placeFire(center, ammoType.areaTier() + 1);
        } else if (ammoType.breaksBlocks()) {
            breakSoftBlocks(center, ammoType.areaTier());
        } else if (ammoType.spawnsSubmunitionsOnLaunch() || ammoType.spawnsSubmunitionsOnImpact()) {
            scatterImpact(center, ammoType.submunitionCount());
        }
    }

    private void placeFire(BlockPos center, int radius) {
        int clampedRadius = Math.max(1, Math.min(5, radius));
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-clampedRadius, -1, -clampedRadius), center.offset(clampedRadius, 1, clampedRadius))) {
            BlockPos firePos = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
            if (level().getBlockState(firePos).isAir() && level().getBlockState(firePos.below()).isSolidRender(level(), firePos.below())) {
                level().setBlock(firePos, Blocks.FIRE.defaultBlockState(), 11);
            }
        }
    }

    private void breakSoftBlocks(BlockPos center, int radius) {
        int clampedRadius = Math.max(1, Math.min(3, radius));
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-clampedRadius, -clampedRadius, -clampedRadius), center.offset(clampedRadius, clampedRadius, clampedRadius))) {
            BlockPos target = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
            BlockState state = level().getBlockState(target);
            if (!state.isAir() && state.getDestroySpeed(level(), target) >= 0.0F && state.getDestroySpeed(level(), target) <= 2.0F) {
                level().destroyBlock(target, true, this);
            }
        }
    }

    private void scatterImpact(BlockPos center, int count) {
        int radius = Math.max(1, Math.min(4, count / 8));
        for (int i = 0; i < Math.min(12, count); i++) {
            BlockPos pos = center.offset(random.nextInt(radius * 2 + 1) - radius, 0, random.nextInt(radius * 2 + 1) - radius);
            Entity owner = getOwner();
            for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(1.25D))) {
                if (living != owner) {
                    living.hurt(damageSources().thrown(this, owner), 3.0F);
                }
            }
        }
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
                setAmmoType(CatapultAmmoType.valueOf(tag.getString("AmmoType")));
            } catch (IllegalArgumentException ignored) {
                setAmmoType(CatapultAmmoType.STONE_10);
            }
        }
    }
}
