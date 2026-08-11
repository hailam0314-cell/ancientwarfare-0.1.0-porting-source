package net.shadowmage.ancientwarfare.core.entity;

import java.util.EnumSet;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.common.siege.SiegeWeaponControl;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.menu.NpcInventoryMenu;

public class SiegeEngineerNpcEntity extends PlayerOwnedNpcEntity {
    private final SiegeEngineerBrain siegeBrain = new SiegeEngineerBrain(this);

    public SiegeEngineerNpcEntity(EntityType<? extends SiegeEngineerNpcEntity> entityType, Level level) {
        super(entityType, level);
        setNpcType(NpcDefinitionRegistry.SIEGE_ENGINEER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 120.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MoveToCommandGoal(this, 1.0D, 2.0D));
        this.goalSelector.addGoal(3, new OperateSiegeWeaponGoal(this));
        this.goalSelector.addGoal(4, new FindSiegeWeaponGoal(this));
        this.goalSelector.addGoal(5, new CombatGroupFollowGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, FactionNpcEntity.class, 10, true, false, this::isHostileFactionNpc));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(
                this, Monster.class, 10, true, false, this::canAttackTarget));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (tryAcceptFood(player, hand)) {
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (player.getItemInHand(hand).getItem() instanceof CommandBatonItem) {
            if (!this.level().isClientSide && hasCommandPermission(player)) {
                CommandBatonItem.toggleNpcSelection(player.getItemInHand(hand), player, this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (!this.level().isClientSide && hasCommandPermission(player)) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, openedPlayer) -> new NpcInventoryMenu(containerId, inventory, this),
                    getDisplayName()),
                    buffer -> buffer.writeInt(getId()));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public String getNpcType() {
        return NpcDefinitionRegistry.SIEGE_ENGINEER;
    }

    @Override
    public String getNpcSubtype() {
        return "";
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare.siege_engineer");
    }

    public Optional<SiegeWeaponControl> getSiegeWeapon() {
        return siegeBrain.getSiegeWeapon();
    }

    public void setSiegeWeapon(SiegeWeaponControl siegeWeapon) {
        siegeBrain.setSiegeWeapon(siegeWeapon);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isCombatGroupCommander()) {
            CombatGroupController.tick(this);
        }
    }

    public void clearSiegeWeapon() {
        siegeBrain.clearSiegeWeapon();
    }

    private boolean canAttackTarget(LivingEntity target) {
        return target != null && target.isAlive()
                && (!(target instanceof Player player) || !player.isCreative())
                && !(target instanceof PlayerOwnedNpcEntity)
                && (target instanceof Monster || isHostileFactionNpc(target));
    }

    private boolean isHostileFactionNpc(LivingEntity target) {
        return target instanceof FactionNpcEntity factionNpc && factionNpc.isHostileTowards(this);
    }

    private static class FindSiegeWeaponGoal extends Goal {
        private final SiegeEngineerNpcEntity engineer;
        private Entity targetEntity;
        private SiegeWeaponControl targetWeapon;
        private int rescanDelay;

        private FindSiegeWeaponGoal(SiegeEngineerNpcEntity engineer) {
            this.engineer = engineer;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.engineer.getSiegeWeapon().isPresent()) {
                return false;
            }
            if (rescanDelay > 0) {
                rescanDelay--;
                return false;
            }
            rescanDelay = 40;
            return this.engineer.siegeBrain.findNearestWeapon()
                    .filter(SiegeEngineerBrain::canOperateAsEntity)
                    .map(entity -> {
                        this.targetEntity = entity;
                        this.targetWeapon = (SiegeWeaponControl) entity;
                        return true;
                    }).orElse(false);
        }

        @Override
        public boolean canContinueToUse() {
            return this.targetEntity != null
                    && this.targetEntity.isAlive()
                    && this.targetWeapon != null
                    && this.targetWeapon.canBeOperatedBy(this.engineer)
                    && this.engineer.getSiegeWeapon().isEmpty();
        }

        @Override
        public void tick() {
            this.engineer.getLookControl().setLookAt(this.targetEntity);
            if (!this.engineer.siegeBrain.isCloseEnoughToOperate(this.targetEntity)) {
                this.engineer.getNavigation().moveTo(this.targetEntity, 1.0D);
            } else if (this.targetWeapon.beginOperation(this.engineer)) {
                this.engineer.setSiegeWeapon(this.targetWeapon);
            }
        }

        @Override
        public void stop() {
            this.targetEntity = null;
            this.targetWeapon = null;
            this.engineer.getNavigation().stop();
        }
    }

    private static class OperateSiegeWeaponGoal extends Goal {
        private final SiegeEngineerNpcEntity engineer;
        private final SiegeEngineerBrain.FireDelay fireDelay = new SiegeEngineerBrain.FireDelay();

        private OperateSiegeWeaponGoal(SiegeEngineerNpcEntity engineer) {
            this.engineer = engineer;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.engineer.getSiegeWeapon().isPresent();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            this.engineer.siegeBrain.tickWeapon(this.engineer::canAttackTarget, this.fireDelay);
        }

        @Override
        public void stop() {
            fireDelay.value = 0;
        }
    }

    private static class MoveToCommandGoal extends Goal {
        private final SiegeEngineerNpcEntity engineer;
        private final double speedModifier;
        private final double stopDistanceSq;
        private BlockPos target;

        private MoveToCommandGoal(SiegeEngineerNpcEntity engineer, double speedModifier, double stopDistance) {
            this.engineer = engineer;
            this.speedModifier = speedModifier;
            this.stopDistanceSq = stopDistance * stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.engineer.getCurrentCommand() != NpcCommandType.MOVE) {
                return false;
            }
            this.target = this.engineer.getCommandTarget();
            return !BlockPos.ZERO.equals(this.target) && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public boolean canContinueToUse() {
            return this.engineer.getCurrentCommand() == NpcCommandType.MOVE
                    && this.target != null
                    && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public void tick() {
            this.engineer.getLookControl().setLookAt(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
            this.engineer.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, this.speedModifier);
        }

        @Override
        public void stop() {
            if (this.engineer.getCurrentCommand() == NpcCommandType.MOVE && this.target != null && distanceToTargetSq() <= this.stopDistanceSq) {
                this.engineer.clearCommand();
            }
            this.target = null;
            this.engineer.getNavigation().stop();
        }

        private double distanceToTargetSq() {
            return this.engineer.distanceToSqr(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
        }
    }
}
