package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;

import java.util.EnumSet;
import java.util.List;

public class FactionPriestNpcEntity extends FactionNpcEntity {
    public FactionPriestNpcEntity(EntityType<? extends FactionPriestNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.PRIEST);
        setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK));
        applyFactionDefaults();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.375D)
                .add(Attributes.FOLLOW_RANGE, 35.0D);
    }

    @Override
    protected void registerGoals() {
        addSharedGoals();
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.2D));
        this.goalSelector.addGoal(2, new HealFactionAllyGoal(this));
    }

    private static class HealFactionAllyGoal extends Goal {
        private final FactionPriestNpcEntity priest;
        private int cooldown;

        private HealFactionAllyGoal(FactionPriestNpcEntity priest) {
            this.priest = priest;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown-- > 0) {
                return false;
            }
            cooldown = 40;
            return findWoundedAlly() != null;
        }

        @Override
        public void tick() {
            LivingEntity ally = findWoundedAlly();
            if (ally == null) {
                return;
            }
            priest.getLookControl().setLookAt(ally);
            if (priest.distanceToSqr(ally) <= 36.0D) {
                ally.heal(1.0F);
                priest.swingWeapon();
            }
        }

        private LivingEntity findWoundedAlly() {
            List<FactionNpcEntity> allies = priest.level().getEntitiesOfClass(
                    FactionNpcEntity.class,
                    priest.getBoundingBox().inflate(8.0D),
                    ally -> ally != priest
                            && ally.isAlive()
                            && ally.getFactionName().equals(priest.getFactionName())
                            && ally.getHealth() < ally.getMaxHealth());
            return allies.isEmpty() ? null : allies.get(0);
        }
    }
}
