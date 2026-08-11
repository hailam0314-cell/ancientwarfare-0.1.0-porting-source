package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.NpcShielding;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;

public abstract class NpcBaseEntity extends PathfinderMob {
    public static final double PLAYER_WALK_SPEED = 0.10D;
    public static final double PLAYER_SPRINT_SPEED = 0.13D;
    private double movementSpeedBeforeShield = -1.0D;
    private static final EntityDataAccessor<String> NPC_TYPE = SynchedEntityData.defineId(NpcBaseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> NPC_SUBTYPE = SynchedEntityData.defineId(NpcBaseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SKIN_NAME = SynchedEntityData.defineId(NpcBaseEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> ALEX_MODEL = SynchedEntityData.defineId(NpcBaseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SHIELDING = SynchedEntityData.defineId(NpcBaseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STATUS_ICONS = SynchedEntityData.defineId(NpcBaseEntity.class, EntityDataSerializers.INT);
    public static final int STATUS_ATTACK = 1;
    public static final int STATUS_UPKEEP = 1 << 1;
    public static final int STATUS_UPKEEP_2 = 1 << 2;
    public static final int STATUS_HOME = 1 << 3;
    public static final int STATUS_WORK = 1 << 4;
    public static final int STATUS_PATROL = 1 << 5;
    public static final int STATUS_GUARD = 1 << 6;
    public static final int STATUS_FOLLOW = 1 << 7;
    public static final int STATUS_WANDER = 1 << 8;
    public static final int STATUS_MOVE = 1 << 9;
    public static final int STATUS_ALARM = 1 << 10;
    public static final int STATUS_FLEE = 1 << 11;
    public static final int STATUS_SLEEP = 1 << 12;
    public static final int STATUS_RAIN = 1 << 13;
    private static final String DEFAULT_NPC_TYPE = NpcDefinitionRegistry.WORKER;
    private static final String DEFAULT_NPC_SUBTYPE = NpcDefinitionRegistry.MINER;
    private static final String TAG_NPC_TYPE = "NpcType";
    private static final String TAG_NPC_SUBTYPE = "NpcSubtype";
    private static final String TAG_SKIN_NAME = "SkinName";
    private static final String TAG_ALEX_MODEL = "AlexModel";

    protected NpcBaseEntity(EntityType<? extends NpcBaseEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public int getMaxFallDistance() {
        return 1;
    }

    @Override
    public void move(MoverType moverType, Vec3 movement) {
        if (moverType == MoverType.SELF && !NpcMovementSafety.canMoveSafely(this, movement)) {
            getNavigation().stop();
            movement = new Vec3(0.0D, movement.y, 0.0D);
        }
        super.move(moverType, movement);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(NPC_TYPE, DEFAULT_NPC_TYPE);
        this.entityData.define(NPC_SUBTYPE, DEFAULT_NPC_SUBTYPE);
        this.entityData.define(SKIN_NAME, "");
        this.entityData.define(ALEX_MODEL, false);
        this.entityData.define(SHIELDING, false);
        this.entityData.define(STATUS_ICONS, 0);
    }

    @Override
    public void tick() {
        updateShieldMovementSpeed();
        super.tick();
        if (!level().isClientSide) {
            int flags = calculateStatusIconFlags();
            if (flags != getStatusIconFlags()) {
                this.entityData.set(STATUS_ICONS, flags);
            }
        }
    }

    private void updateShieldMovementSpeed() {
        if (level().isClientSide) {
            return;
        }
        var movement = getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement == null) {
            return;
        }
        if (isShielding() && movementSpeedBeforeShield < 0.0D) {
            movementSpeedBeforeShield = movement.getBaseValue();
            movement.setBaseValue(movementSpeedBeforeShield * 0.2D);
        } else if (!isShielding() && movementSpeedBeforeShield >= 0.0D) {
            movement.setBaseValue(movementSpeedBeforeShield);
            movementSpeedBeforeShield = -1.0D;
        }
    }

    public final double playerWalkNavigationSpeed() {
        // Minecraft navigation goals use a multiplier, not the player's raw
        // movement attribute. Keep this at normal mob walking pace so moving
        // to a work site is not slower than the idle stroll goal (0.8).
        return 1.0D;
    }

    public final double playerSprintNavigationSpeed() {
        return 1.3D;
    }

    public int getStatusIconFlags() {
        return this.entityData.get(STATUS_ICONS);
    }

    protected int calculateStatusIconFlags() {
        int flags = 0;
        if (getTarget() != null) {
            flags |= STATUS_ATTACK;
        }
        if (isSleeping()) {
            flags |= STATUS_SLEEP;
        }
        if (!(this instanceof PlayerOwnedNpcEntity owned)) {
            return flags;
        }

        NpcCommandType command = owned.getCurrentCommand();
        if (command == NpcCommandType.ATTACK) flags |= STATUS_ATTACK;
        if (command == NpcCommandType.GUARD) flags |= STATUS_GUARD;
        if (command == NpcCommandType.FOLLOW) flags |= STATUS_FOLLOW;
        if (command == NpcCommandType.MOVE) flags |= STATUS_MOVE;
        if (owned.isGettingFood()) flags |= STATUS_UPKEEP;
        if (owned.getFoodRemaining() <= 0 && !owned.getUpkeepStack().isEmpty()) flags |= STATUS_UPKEEP_2;

        if (owned instanceof WorkerNpcEntity worker) {
            String state = worker.getWorkState();
            if ("working".equals(state) || "moving_to_work".equals(state)) flags |= STATUS_WORK;
            if ("sleeping".equals(state) || "sleeping_no_bed".equals(state)) {
                flags |= STATUS_SLEEP;
                if (owned.hasHome() && !worker.isSleeping()) flags |= STATUS_HOME;
            }
        }
        if (owned instanceof CombatNpcEntity combat
                && command == NpcCommandType.NONE
                && combat.getTarget() == null
                && AWCoreRegistryAccess.is(combat.getOrdersStack(), AWCoreIds.COMBAT_ORDER)) {
            flags |= STATUS_PATROL;
        }
        return flags;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(TAG_NPC_TYPE, getNpcType());
        tag.putString(TAG_NPC_SUBTYPE, getNpcSubtype());
        if (!getSkinName().isBlank()) {
            tag.putString(TAG_SKIN_NAME, getSkinName());
        }
        if (isAlexModel()) {
            tag.putBoolean(TAG_ALEX_MODEL, true);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_NPC_TYPE)) {
            setNpcType(tag.getString(TAG_NPC_TYPE));
        }
        if (tag.contains(TAG_NPC_SUBTYPE)) {
            setNpcSubtype(tag.getString(TAG_NPC_SUBTYPE));
        }
        if (tag.contains(TAG_SKIN_NAME)) {
            setSkinName(tag.getString(TAG_SKIN_NAME));
        }
        setAlexModel(tag.getBoolean(TAG_ALEX_MODEL));
    }

    public String getNpcType() {
        return this.entityData.get(NPC_TYPE);
    }

    public void setNpcType(String npcType) {
        this.entityData.set(NPC_TYPE, npcType == null || npcType.isBlank() ? DEFAULT_NPC_TYPE : npcType);
    }

    public String getNpcSubtype() {
        return this.entityData.get(NPC_SUBTYPE);
    }

    public void setNpcSubtype(String npcSubtype) {
        this.entityData.set(NPC_SUBTYPE, npcSubtype == null || npcSubtype.isBlank() ? DEFAULT_NPC_SUBTYPE : npcSubtype);
    }

    public String getSkinName() {
        return this.entityData.get(SKIN_NAME);
    }

    public void setSkinName(String skinName) {
        this.entityData.set(SKIN_NAME, skinName == null ? "" : skinName.trim());
    }

    public boolean isAlexModel() {
        return this.entityData.get(ALEX_MODEL);
    }

    public void setAlexModel(boolean alexModel) {
        this.entityData.set(ALEX_MODEL, alexModel);
    }

    public boolean isShielding() {
        return this.entityData.get(SHIELDING);
    }

    public void setShielding(boolean shielding) {
        this.entityData.set(SHIELDING, shielding && NpcShielding.hasShield(this));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isShielding() && source.getDirectEntity() != null) {
            Entity directAttacker = source.getDirectEntity();
            Vec3 sourcePosition = directAttacker.position();
            if (NpcShielding.isBlockedFromFront(this, sourcePosition)) {
                Vec3 away = directAttacker.position().subtract(position());
                Vec3 horizontal = new Vec3(away.x, 0.0D, away.z);
                if (horizontal.lengthSqr() > 1.0E-4D) {
                    horizontal = horizontal.normalize();
                    Vec3 current = directAttacker.getDeltaMovement();
                    double rebound = directAttacker instanceof net.minecraft.world.entity.projectile.Projectile ? 0.55D : 0.35D;
                    directAttacker.setDeltaMovement(horizontal.x * rebound, Math.max(current.y, 0.18D), horizontal.z * rebound);
                    directAttacker.hurtMarked = true;
                }
                playSound(net.minecraft.sounds.SoundEvents.SHIELD_BLOCK, 1.0F, 0.9F + random.nextFloat() * 0.2F);
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare." + getNpcType() + "." + getNpcSubtype());
    }
}
