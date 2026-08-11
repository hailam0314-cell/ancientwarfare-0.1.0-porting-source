package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.item.NpcSpawnerItem;
import net.shadowmage.ancientwarfare.core.menu.NpcInventoryMenu;
import net.shadowmage.ancientwarfare.core.tile.TownHallBlockEntity;

import java.util.EnumSet;

public class PriestNpcEntity extends PlayerOwnedNpcEntity {
    public PriestNpcEntity(EntityType<? extends PriestNpcEntity> entityType, Level level) {
        super(entityType, level);
        setNpcType(NpcDefinitionRegistry.PRIEST);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MoveToCommandGoal(this, 1.0D, 2.0D));
        this.goalSelector.addGoal(4, new ResurrectionGoal(this, 1.0D, 4.0D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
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
        return NpcDefinitionRegistry.PRIEST;
    }

    @Override
    public String getNpcSubtype() {
        return "";
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare.priest");
    }

    private static class ResurrectionGoal extends Goal {
        private static final int CHECK_INTERVAL_TICKS = 200;
        private static final int RESURRECTION_TIME_TICKS = 100;
        private final PriestNpcEntity priest;
        private final double speedModifier;
        private final double actionDistanceSq;
        private TownHallBlockEntity.NpcDeathEntry entry;
        private int lastCheckTick = -CHECK_INTERVAL_TICKS;
        private int resurrectionTicks;

        private ResurrectionGoal(PriestNpcEntity priest, double speedModifier, double actionDistance) {
            this.priest = priest;
            this.speedModifier = speedModifier;
            this.actionDistanceSq = actionDistance * actionDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (priest.getCurrentCommand() != NpcCommandType.NONE || !priest.hasTownHall()) {
                return false;
            }
            if (entry != null) {
                return true;
            }
            if (priest.tickCount - lastCheckTick < CHECK_INTERVAL_TICKS) {
                return false;
            }
            lastCheckTick = priest.tickCount;
            return townHall() != null && townHall().claimResurrection().map(claimed -> {
                entry = claimed;
                return true;
            }).orElse(false);
        }

        @Override
        public boolean canContinueToUse() {
            return entry != null && priest.getCurrentCommand() == NpcCommandType.NONE && priest.hasTownHall();
        }

        @Override
        public void tick() {
            TownHallBlockEntity townHall = townHall();
            if (townHall == null || entry == null) {
                stop();
                return;
            }
            BlockPos pos = priest.getTownHallPos();
            double distanceSq = priest.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
            if (distanceSq > actionDistanceSq) {
                resurrectionTicks = 0;
                priest.getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                priest.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, priest.playerWalkNavigationSpeed());
                return;
            }
            priest.getNavigation().stop();
            priest.getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            if (resurrectionTicks % 20 == 0) {
                priest.swing(InteractionHand.MAIN_HAND);
                priest.level().playSound(null, priest.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 0.6F, 1.2F);
            }
            if (++resurrectionTicks >= RESURRECTION_TIME_TICKS) {
                resurrect(townHall);
            }
        }

        @Override
        public void stop() {
            TownHallBlockEntity townHall = townHall();
            if (townHall != null && entry != null) {
                townHall.releaseResurrection(entry);
            }
            entry = null;
            resurrectionTicks = 0;
            priest.getNavigation().stop();
        }

        private void resurrect(TownHallBlockEntity townHall) {
            net.minecraft.world.entity.Mob created = NpcSpawnerItem.createNpcFromStack(priest.level(), entry.spawnerStack());
            PlayerOwnedNpcEntity restored = created instanceof PlayerOwnedNpcEntity ownedNpc ? ownedNpc : null;
            boolean spawned = false;
            if (restored != null) {
                restored.setOwner(priest.getOwner().orElse(null));
                restored.setHealth(Math.max(1.0F, restored.getMaxHealth() / 2.0F));
                restored.moveTo(priest.getX(), priest.getY(), priest.getZ(), priest.getYRot(), priest.getXRot());
                restored.setDeltaMovement(0.0D, 0.0D, 0.0D);
                spawned = priest.level().addFreshEntity(restored);
            }
            townHall.completeResurrection(entry, spawned);
            entry = null;
            resurrectionTicks = 0;
        }

        private TownHallBlockEntity townHall() {
            return priest.hasTownHall() && priest.level().getBlockEntity(priest.getTownHallPos()) instanceof TownHallBlockEntity townHall ? townHall : null;
        }
    }

    private static class MoveToCommandGoal extends Goal {
        private final PriestNpcEntity priest;
        private final double speedModifier;
        private final double stopDistanceSq;
        private BlockPos target;

        private MoveToCommandGoal(PriestNpcEntity priest, double speedModifier, double stopDistance) {
            this.priest = priest;
            this.speedModifier = speedModifier;
            this.stopDistanceSq = stopDistance * stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.priest.getCurrentCommand() != NpcCommandType.MOVE) {
                return false;
            }
            this.target = this.priest.getCommandTarget();
            return !BlockPos.ZERO.equals(this.target) && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public boolean canContinueToUse() {
            return this.priest.getCurrentCommand() == NpcCommandType.MOVE
                    && this.target != null
                    && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public void tick() {
            this.priest.getLookControl().setLookAt(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
            this.priest.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, this.priest.playerWalkNavigationSpeed());
        }

        @Override
        public void stop() {
            if (this.priest.getCurrentCommand() == NpcCommandType.MOVE && this.target != null && distanceToTargetSq() <= this.stopDistanceSq) {
                this.priest.clearCommand();
            }
            this.target = null;
            this.priest.getNavigation().stop();
        }

        private double distanceToTargetSq() {
            return this.priest.distanceToSqr(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
        }
    }
}
