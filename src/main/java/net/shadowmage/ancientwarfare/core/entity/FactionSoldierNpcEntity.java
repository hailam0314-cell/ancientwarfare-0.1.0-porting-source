package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;
import net.shadowmage.ancientwarfare.core.common.npc.NpcShielding;
import net.shadowmage.ancientwarfare.core.item.NpcWeaponItem;

import java.util.EnumSet;

public class FactionSoldierNpcEntity extends FactionNpcEntity {
    public FactionSoldierNpcEntity(EntityType<? extends FactionSoldierNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.SOLDIER);
        setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        applyFactionDefaults();
    }

    protected FactionSoldierNpcEntity(EntityType<? extends FactionSoldierNpcEntity> entityType, Level level, FactionNpcRole role, ItemStack weapon) {
        super(entityType, level, role);
        setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, weapon);
        applyFactionDefaults();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }


    @Override
    protected void registerGoals() {
        addSharedGoals();
        this.goalSelector.addGoal(1, new ShieldDefenseGoal(this));
        this.goalSelector.addGoal(2, new FactionMeleeAttackGoal(this, playerSprintNavigationSpeed(), true));
        addFactionCombatTargets();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        swing(InteractionHand.MAIN_HAND, true);
        return super.doHurtTarget(target);
    }

    private static class FactionMeleeAttackGoal extends MeleeAttackGoal {
        private final FactionSoldierNpcEntity npc;

        private FactionMeleeAttackGoal(FactionSoldierNpcEntity npc, double speedModifier, boolean followTargetEvenIfNotSeen) {
            super(npc, speedModifier, followTargetEvenIfNotSeen);
            this.npc = npc;
        }

        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            ItemStack weapon = this.npc.getMainHandItem();
            if (weapon.getItem() instanceof NpcWeaponItem npcWeapon) {
                double reach = npcWeapon.reach();
                return reach * reach;
            }
            return super.getAttackReachSqr(target);
        }
    }

    private static class ShieldDefenseGoal extends Goal {
        private final FactionSoldierNpcEntity npc;

        private ShieldDefenseGoal(FactionSoldierNpcEntity npc) {
            this.npc = npc;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !npc.isPassenger() && NpcShielding.shouldRaiseShield(npc, npc.getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            npc.setShielding(true);
        }

        @Override
        public void tick() {
            LivingEntity target = npc.getTarget();
            if (target != null) {
                npc.getLookControl().setLookAt(target);
            }
            npc.setShielding(true);
        }

        @Override
        public void stop() {
            npc.setShielding(false);
        }
    }
}
