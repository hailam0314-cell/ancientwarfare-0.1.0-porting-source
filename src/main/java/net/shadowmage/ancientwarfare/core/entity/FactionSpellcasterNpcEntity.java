package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;

public class FactionSpellcasterNpcEntity extends FactionNpcEntity implements RangedAttackMob {
    private static final double ATTACK_SPEED = 0.85D;
    private static final int ATTACK_INTERVAL_TICKS = 40;
    private static final float ATTACK_RADIUS = 16.0F;

    public FactionSpellcasterNpcEntity(EntityType<? extends FactionSpellcasterNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.SPELLCASTER);
        setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLAZE_ROD));
        applyFactionDefaults();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        addSharedGoals();
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, ATTACK_SPEED, ATTACK_INTERVAL_TICKS, ATTACK_RADIUS));
        addFactionCombatTargets();
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        double x = target.getX() - getX();
        double y = target.getY(0.5D) - getY(0.5D);
        double z = target.getZ() - getZ();
        double horizontal = Math.sqrt(x * x + z * z);
        SmallFireball fireball = new SmallFireball(level(), this, x, y + horizontal * 0.08D, z);
        fireball.setPos(getX(), getY(0.6D), getZ());
        playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
        swing(InteractionHand.MAIN_HAND);
        level().addFreshEntity(fireball);
    }
}
