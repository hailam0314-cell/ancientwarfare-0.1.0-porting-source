package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.menu.FactionTradeMenu;

public class FactionTraderNpcEntity extends FactionNpcEntity {
    public FactionTraderNpcEntity(EntityType<? extends FactionTraderNpcEntity> entityType, Level level) {
        super(entityType, level, FactionNpcRole.TRADER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    protected void registerGoals() {
        addSharedGoals(false);
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.25D));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide) {
            AWCorePlatform.openMenu(player, new SimpleMenuProvider(
                    (containerId, inventory, openedPlayer) -> new FactionTradeMenu(containerId, inventory, getId(), getFactionName()),
                    Component.translatable("entity.ancientwarfare.faction.trader")),
                    buffer -> {
                        buffer.writeInt(getId());
                        buffer.writeUtf(getFactionName());
                    });
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }
}
