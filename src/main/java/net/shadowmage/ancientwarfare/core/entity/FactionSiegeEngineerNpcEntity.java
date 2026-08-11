package net.shadowmage.ancientwarfare.core.entity;

import java.util.EnumSet;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;
import net.shadowmage.ancientwarfare.core.common.siege.SiegeWeaponControl;

public class FactionSiegeEngineerNpcEntity extends FactionNpcEntity {
    private final SiegeEngineerBrain siegeBrain = new SiegeEngineerBrain(this);

    public FactionSiegeEngineerNpcEntity(EntityType<? extends FactionSiegeEngineerNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.SIEGE_ENGINEER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 120.0D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        addSharedGoals();
        this.goalSelector.addGoal(2, new OperateSiegeWeaponGoal(this));
        this.goalSelector.addGoal(3, new FindSiegeWeaponGoal(this));
        addFactionCombatTargets();
    }

    private boolean canAttackSiegeTarget(LivingEntity target) {
        return target != null && target.isAlive()
                && (isHostileTowards(target) || target instanceof net.minecraft.world.entity.monster.Monster);
    }

    private static class FindSiegeWeaponGoal extends Goal {
        private final FactionSiegeEngineerNpcEntity engineer;
        private Entity targetEntity;
        private SiegeWeaponControl targetWeapon;
        private int rescanDelay;

        private FindSiegeWeaponGoal(FactionSiegeEngineerNpcEntity engineer) {
            this.engineer = engineer;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.engineer.siegeBrain.getSiegeWeapon().isPresent()) {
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
                    && this.engineer.siegeBrain.getSiegeWeapon().isEmpty();
        }

        @Override
        public void tick() {
            this.engineer.getLookControl().setLookAt(this.targetEntity);
            if (!this.engineer.siegeBrain.isCloseEnoughToOperate(this.targetEntity)) {
                this.engineer.getNavigation().moveTo(this.targetEntity, this.engineer.playerWalkNavigationSpeed());
            } else if (this.targetWeapon.beginOperation(this.engineer)) {
                this.engineer.siegeBrain.setSiegeWeapon(this.targetWeapon);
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
        private final FactionSiegeEngineerNpcEntity engineer;
        private final SiegeEngineerBrain.FireDelay fireDelay = new SiegeEngineerBrain.FireDelay();

        private OperateSiegeWeaponGoal(FactionSiegeEngineerNpcEntity engineer) {
            this.engineer = engineer;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.engineer.siegeBrain.getSiegeWeapon().isPresent();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            this.engineer.siegeBrain.tickWeapon(this.engineer::canAttackSiegeTarget, this.fireDelay);
        }

        @Override
        public void stop() {
            this.fireDelay.value = 0;
        }
    }
}
