package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcDefaultsRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionStandingData;

public abstract class FactionNpcEntity extends NpcBaseEntity {
    private static final EntityDataAccessor<String> FACTION_NAME = SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.STRING);
    private static final String TAG_FACTION_NAME = "FactionName";

    protected FactionNpcEntity(EntityType<? extends FactionNpcEntity> entityType, Level level, FactionNpcRole role) {
        super(entityType, level);
        setFactionName(FactionNpcRole.DEFAULT_FACTION);
        setNpcSubtype(role.id());
        applyFactionDefaults();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FACTION_NAME, FactionNpcRole.DEFAULT_FACTION);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(TAG_FACTION_NAME, getFactionName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_FACTION_NAME)) {
            setFactionName(tag.getString(TAG_FACTION_NAME));
        }
        applyFactionDefaults();
    }

    public String getFactionName() {
        return this.entityData.get(FACTION_NAME);
    }

    public void setFactionName(String factionName) {
        String normalized = factionName == null || factionName.isBlank() ? FactionNpcRole.DEFAULT_FACTION : factionName.trim();
        this.entityData.set(FACTION_NAME, normalized);
        setNpcType(normalized);
        applyFactionDefaults();
    }

    @Override
    public String getNpcType() {
        return getFactionName();
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare.faction." + getNpcSubtype());
    }

    protected void addSharedGoals() {
        addSharedGoals(true);
    }

    protected void addSharedGoals(boolean allowRandomStroll) {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        if (allowRandomStroll) {
            this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        }
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public boolean isHostileTowards(Entity entity) {
        if (entity == null || entity == this) {
            return false;
        }
        if (entity instanceof FactionNpcEntity factionNpc) {
            return FactionRegistry.isHostile(getFactionName(), factionNpc.getFactionName());
        }
        if (entity instanceof Player player) {
            if (player.isCreative()) {
                return false;
            }
            return level() instanceof ServerLevel serverLevel
                    && FactionStandingData.get(serverLevel).isHostile(player.getUUID(), getFactionName());
        }
        if (entity instanceof PlayerOwnedNpcEntity ownedNpc) {
            return ownedNpc.getOwner().map(owner -> level() instanceof ServerLevel serverLevel
                    && FactionStandingData.get(serverLevel).isHostile(owner, getFactionName())).orElse(false);
        }
        return false;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        if (entity instanceof FactionNpcEntity factionNpc
                && getFactionName().equalsIgnoreCase(factionNpc.getFactionName())) {
            return true;
        }
        return super.isAlliedTo(entity);
    }

    protected void addFactionCombatTargets() {
        this.targetSelector.addGoal(1, new FactionHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false, this::isHostileTowards));
        this.targetSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(
                this, net.minecraft.world.entity.monster.Monster.class, 10, true, false,
                target -> target != null && target.isAlive()));
    }

    private static final class FactionHurtByTargetGoal extends net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal {
        private final FactionNpcEntity npc;

        private FactionHurtByTargetGoal(FactionNpcEntity npc) {
            super(npc);
            this.npc = npc;
        }

        @Override
        public boolean canUse() {
            LivingEntity attacker = npc.getLastHurtByMob();
            return attacker != null
                    && (!(attacker instanceof FactionNpcEntity) || npc.isHostileTowards(attacker))
                    && super.canUse();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        updateMountedMovement();
    }

    @Override
    public double getMyRidingOffset() {
        if (isMountedFactionRole()) {
            return super.getMyRidingOffset() - 0.45D;
        }
        return super.getMyRidingOffset();
    }

    protected void updateMountedMovement() {
        if (usesCustomMountedMovement()) {
            return;
        }
        Entity vehicle = getVehicle();
        if (!(vehicle instanceof Mob mount) || !isMountedFactionRole()) {
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            mount.getNavigation().stop();
            mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.4D, 1.0D, 0.4D));
            return;
        }
        double distanceSqr = mount.distanceToSqr(target);
        double stopDistance = FactionNpcRole.MOUNTED_ARCHER.id().equals(getNpcSubtype()) ? 18.0D : 2.5D;
        if (distanceSqr > stopDistance * stopDistance) {
            driveMountToward(mount, target);
        } else {
            mount.getNavigation().stop();
            mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.55D, 1.0D, 0.55D));
            faceMountedTarget(mount, target);
        }
    }

    /** Mounted combat roles can replace the generic stop-at-target movement. */
    protected boolean usesCustomMountedMovement() {
        return false;
    }

    private void driveMountToward(Mob mount, LivingEntity target) {
        Vec3 delta = target.position().subtract(mount.position());
        Vec3 horizontal = new Vec3(delta.x, 0.0D, delta.z);
        if (horizontal.lengthSqr() < 0.0001D) {
            return;
        }
        double speed = 0.22D;
        var speedAttribute = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttribute != null) {
            speed = Math.max(speed, speedAttribute.getValue() * 0.65D);
        }
        Vec3 direction = horizontal.normalize();
        if (!NpcMovementSafety.canMoveSafely(mount, direction)) {
            mount.getNavigation().stop();
            mount.setDeltaMovement(mount.getDeltaMovement().multiply(0.4D, 1.0D, 0.4D));
            return;
        }
        Vec3 current = mount.getDeltaMovement();
        mount.setDeltaMovement(direction.x * speed, current.y, direction.z * speed);
        mount.getNavigation().stop();
        faceDirection(mount, direction);
    }

    private void faceMountedTarget(Mob mount, LivingEntity target) {
        Vec3 delta = target.position().subtract(mount.position());
        Vec3 horizontal = new Vec3(delta.x, 0.0D, delta.z);
        if (horizontal.lengthSqr() >= 0.0001D) {
            faceDirection(mount, horizontal.normalize());
        }
    }

    private void faceDirection(Mob mount, Vec3 direction) {
        float yaw = (float) (Math.atan2(direction.z, direction.x) * 57.2957763671875D) - 90.0F;
        mount.setYRot(yaw);
        mount.setYBodyRot(mount.getYRot());
        mount.setYHeadRot(mount.getYRot());
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private boolean isMountedFactionRole() {
        return FactionNpcRole.CAVALRY.id().equals(getNpcSubtype()) || FactionNpcRole.MOUNTED_ARCHER.id().equals(getNpcSubtype());
    }

    protected void swingWeapon() {
        swing(InteractionHand.MAIN_HAND);
    }

    protected void applyFactionDefaults() {
        FactionNpcDefaultsRegistry.apply(this);
    }
}
