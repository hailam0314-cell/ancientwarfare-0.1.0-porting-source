package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;

public class FactionArcherEliteNpcEntity extends FactionArcherNpcEntity {
    public FactionArcherEliteNpcEntity(EntityType<? extends FactionArcherNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.ARCHER_ELITE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 80.0D);
    }
}
