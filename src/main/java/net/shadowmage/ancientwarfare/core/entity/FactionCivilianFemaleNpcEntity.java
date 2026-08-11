package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;

public class FactionCivilianFemaleNpcEntity extends FactionNpcEntity {
    public FactionCivilianFemaleNpcEntity(EntityType<? extends FactionCivilianFemaleNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.CIVILIAN_FEMALE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    protected void registerGoals() {
        addSharedGoals();
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.25D));
    }
}
