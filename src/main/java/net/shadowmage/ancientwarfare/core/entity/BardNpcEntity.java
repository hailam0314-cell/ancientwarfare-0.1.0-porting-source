package net.shadowmage.ancientwarfare.core.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.level.Level;
import net.shadowmage.ancientwarfare.core.common.npc.BardTrack;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.common.npc.NpcDefinitionRegistry;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;
import net.shadowmage.ancientwarfare.core.menu.NpcInventoryMenu;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class BardNpcEntity extends PlayerOwnedNpcEntity {
    private static final EntityDataAccessor<String> BARD_TRACKS_DATA = SynchedEntityData.defineId(BardNpcEntity.class, EntityDataSerializers.STRING);
    private static final String TAG_BARD_TRACKS = "BardTracks";
    private static final int DEFAULT_PLAY_RANGE = 20;
    private final List<BardTrack> tracks = new ArrayList<>();

    public BardNpcEntity(EntityType<? extends BardNpcEntity> entityType, Level level) {
        super(entityType, level);
        setNpcType(NpcDefinitionRegistry.BARD);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(BARD_TRACKS_DATA, "");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MoveToCommandGoal(this, 1.0D, 2.0D));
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
        return NpcDefinitionRegistry.BARD;
    }

    @Override
    public String getNpcSubtype() {
        return "";
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.ancientwarfare.bard");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (BardTrack track : tracks) {
            list.add(track.save());
        }
        tag.put(TAG_BARD_TRACKS, list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        tracks.clear();
        if (tag.contains(TAG_BARD_TRACKS)) {
            ListTag list = tag.getList(TAG_BARD_TRACKS, CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                tracks.add(BardTrack.load(list.getCompound(i)));
            }
        }
        syncTracksToEntityData();
    }

    public List<BardTrack> getBardTracks() {
        if (level().isClientSide) {
            return parseSyncedTracks();
        }
        return List.copyOf(tracks);
    }

    public void setBardTracks(List<BardTrack> tracks) {
        this.tracks.clear();
        if (tracks != null) {
            this.tracks.addAll(tracks.stream().limit(32).toList());
        }
        syncTracksToEntityData();
    }

    public int getBardPlayRange() {
        return DEFAULT_PLAY_RANGE;
    }

    private void syncTracksToEntityData() {
        ListTag list = new ListTag();
        for (BardTrack track : tracks) {
            list.add(track.save());
        }
        CompoundTag tag = new CompoundTag();
        tag.put(TAG_BARD_TRACKS, list);
        this.entityData.set(BARD_TRACKS_DATA, tag.toString());
    }

    private List<BardTrack> parseSyncedTracks() {
        String data = this.entityData.get(BARD_TRACKS_DATA);
        if (data.isBlank()) {
            return List.of();
        }
        try {
            CompoundTag tag = TagParser.parseTag(data);
            ListTag list = tag.getList(TAG_BARD_TRACKS, CompoundTag.TAG_COMPOUND);
            List<BardTrack> parsed = new ArrayList<>(list.size());
            for (int i = 0; i < list.size(); i++) {
                parsed.add(BardTrack.load(list.getCompound(i)));
            }
            return parsed;
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private static class MoveToCommandGoal extends Goal {
        private final BardNpcEntity bard;
        private final double speedModifier;
        private final double stopDistanceSq;
        private BlockPos target;

        private MoveToCommandGoal(BardNpcEntity bard, double speedModifier, double stopDistance) {
            this.bard = bard;
            this.speedModifier = speedModifier;
            this.stopDistanceSq = stopDistance * stopDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.bard.getCurrentCommand() != NpcCommandType.MOVE) {
                return false;
            }
            this.target = this.bard.getCommandTarget();
            return !BlockPos.ZERO.equals(this.target) && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public boolean canContinueToUse() {
            return this.bard.getCurrentCommand() == NpcCommandType.MOVE
                    && this.target != null
                    && distanceToTargetSq() > this.stopDistanceSq;
        }

        @Override
        public void tick() {
            this.bard.getLookControl().setLookAt(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
            this.bard.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, this.bard.playerWalkNavigationSpeed());
        }

        @Override
        public void stop() {
            if (this.bard.getCurrentCommand() == NpcCommandType.MOVE && this.target != null && distanceToTargetSq() <= this.stopDistanceSq) {
                this.bard.clearCommand();
            }
            this.target = null;
            this.bard.getNavigation().stop();
        }

        private double distanceToTargetSq() {
            return this.bard.distanceToSqr(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D);
        }
    }
}
