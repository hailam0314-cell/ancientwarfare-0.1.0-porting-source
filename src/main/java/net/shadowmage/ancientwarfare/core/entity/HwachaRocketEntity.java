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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.shadowmage.ancientwarfare.core.init.AWCoreEntityTypes;
import net.shadowmage.ancientwarfare.core.init.AWCoreItems;
import net.shadowmage.ancientwarfare.core.item.HwachaAmmoType;

public class HwachaRocketEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Integer> AMMO_TYPE = SynchedEntityData.defineId(HwachaRocketEntity.class, EntityDataSerializers.INT);
    private static final int BURN_TICKS = 24;
    private int lifeTicks;

    public HwachaRocketEntity(EntityType<? extends HwachaRocketEntity> type, Level level) {
        super(type, level);
    }

    public HwachaRocketEntity(Level level, LivingEntity shooter, HwachaAmmoType ammoType) {
        super(AWCoreEntityTypes.HWACHA_ROCKET.get(), shooter, level);
        setAmmoType(ammoType);
    }

    /**
     * The rocket is created at the front of the hwacha while the shooter is
     * still riding it.  Vanilla projectile collision checks can otherwise see
     * the launch vehicle (or another passenger) on the first tick and destroy
     * the rocket before it leaves the rack.
     */
    @Override
    protected boolean canHitEntity(Entity entity) {
        Entity owner = getOwner();
        if (entity == owner) {
            return false;
        }
        if (owner != null && (entity == owner.getVehicle() || entity.isPassengerOfSameVehicle(owner))) {
            return false;
        }
        return super.canHitEntity(entity);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AMMO_TYPE, HwachaAmmoType.STANDARD.ordinal());
    }

    public HwachaAmmoType getAmmoType() {
        int index = entityData.get(AMMO_TYPE);
        HwachaAmmoType[] values = HwachaAmmoType.values();
        return values[Math.max(0, Math.min(values.length - 1, index))];
    }

    public void setAmmoType(HwachaAmmoType ammoType) {
        entityData.set(AMMO_TYPE, ammoType.ordinal());
    }

    @Override
    protected Item getDefaultItem() {
        return switch (getAmmoType()) {
            case FLAME -> AWCoreItems.AMMO_HWACHA_ROCKET_FLAME.get();
            case EXPLOSIVE -> AWCoreItems.AMMO_HWACHA_ROCKET_EXPLOSIVE.get();
            case AIRBURST -> AWCoreItems.AMMO_HWACHA_ROCKET_AIRBURST.get();
            case STANDARD -> AWCoreItems.AMMO_HWACHA_ROCKET.get();
        };
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        if (!level().isClientSide && lifeTicks > 160) {
            discard();
            return;
        }
        if (lifeTicks <= BURN_TICKS) {
            setDeltaMovement(getDeltaMovement().scale(1.002D));
        }
    }

    @Override
    protected float getGravity() {
        return 0.045F;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = getOwner();
        HwachaAmmoType ammoType = getAmmoType();
        if (ammoType.damage() > 0.0F) {
            target.hurt(damageSources().thrown(this, owner), ammoType.damage());
        }
        if (ammoType.flaming()) {
            target.setSecondsOnFire(ammoType.explosive() ? 3 : 4);
        }
        applyImpactEffect(ammoType, getX(), getY(), getZ(), target.blockPosition());
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) {
            return;
        }
        HwachaAmmoType ammoType = getAmmoType();
        BlockPos effectPos = result.getBlockPos().relative(result.getDirection());
        applyImpactEffect(ammoType, getX(), getY(), getZ(), effectPos);
        discard();
    }

    private void applyImpactEffect(HwachaAmmoType ammoType, double x, double y, double z, BlockPos effectPos) {
        if (ammoType == HwachaAmmoType.STANDARD) {
            level().levelEvent(2000, effectPos, 0);
            return;
        }
        if (ammoType == HwachaAmmoType.FLAME) {
            igniteArea(effectPos, 1);
            return;
        }
        if (ammoType == HwachaAmmoType.EXPLOSIVE) {
            igniteArea(effectPos, 0);
            level().explode(getOwner(), x, y, z, 1.35F, Level.ExplosionInteraction.TNT);
            return;
        }
        if (ammoType == HwachaAmmoType.AIRBURST) {
            damageAirburst(x, y, z);
            for (int i = 0; i < 10; i++) {
                double angle = (Math.PI * 2.0D / 8.0D) * i;
                double px = x + Math.cos(angle) * 1.6D;
                double pz = z + Math.sin(angle) * 1.6D;
                level().explode(getOwner(), px, y + 0.25D, pz, 0.25F, Level.ExplosionInteraction.NONE);
            }
        }
    }

    private void igniteArea(BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 1, radius))) {
            if (level().getBlockState(pos).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level(), pos)) {
                level().setBlock(pos, Blocks.FIRE.defaultBlockState(), 11);
            }
        }
    }

    private void damageAirburst(double x, double y, double z) {
        AABB area = new AABB(x - 3.5D, y - 3.0D, z - 3.5D, x + 3.5D, y + 3.0D, z + 3.5D);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, area, entity -> entity != getOwner())) {
            target.hurt(damageSources().thrown(this, getOwner()), 4.0F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTicks", lifeTicks);
        tag.putString("AmmoType", getAmmoType().name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lifeTicks = tag.getInt("LifeTicks");
        if (tag.contains("AmmoType")) {
            try {
                setAmmoType(HwachaAmmoType.valueOf(tag.getString("AmmoType")));
            } catch (IllegalArgumentException ignored) {
                setAmmoType(HwachaAmmoType.STANDARD);
            }
        }
    }
}
