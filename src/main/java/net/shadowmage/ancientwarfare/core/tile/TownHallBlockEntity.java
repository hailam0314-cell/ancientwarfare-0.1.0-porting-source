package net.shadowmage.ancientwarfare.core.tile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.entity.PlayerOwnedNpcEntity;
import net.shadowmage.ancientwarfare.core.item.NpcSpawnerItem;
import net.shadowmage.ancientwarfare.core.menu.TownHallMenu;
import org.jetbrains.annotations.Nullable;

public class TownHallBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements Container, MenuProvider {
    public static final int INVENTORY_SIZE = 27;
    private static final int BROADCAST_RANGE = 128;
    private static final int BROADCAST_HALF_HEIGHT = 64;
    private static final int BROADCAST_INTERVAL_TICKS = 200;
    private static final int MAX_DEATH_NOTICES = 64;
    private static final String OWNER_TAG = "Owner";
    private static final String DEATH_NOTICES_TAG = "DeathNotices";
    private static final String BROADCAST_DELAY_TAG = "BroadcastDelay";

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final List<NpcDeathEntry> deathNotices = new ArrayList<>();
    private UUID owner;
    private int broadcastDelay;

    public TownHallBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.TOWN_HALL), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TownHallBlockEntity townHall) {
        if (--townHall.broadcastDelay <= 0) {
            townHall.broadcastDelay = BROADCAST_INTERVAL_TICKS;
            townHall.broadcast(level, pos);
        }
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        syncChanged();
    }

    public Optional<UUID> getOwner() {
        return Optional.ofNullable(owner);
    }

    public List<NpcDeathEntry> getDeathNotices() {
        return List.copyOf(deathNotices);
    }

    public void clearDeathNotices() {
        deathNotices.clear();
        syncChanged();
    }

    public void recordNpcDeath(PlayerOwnedNpcEntity npc, DamageSource source) {
        ItemStack spawnerStack = NpcSpawnerItem.createFromNpc(npc);
        deathNotices.add(new NpcDeathEntry(
                spawnerStack,
                npc.getNpcType(),
                npc.getDisplayName().getString(),
                source == null ? "unknown" : source.getMsgId(),
                npc.blockPosition(),
                false,
                true,
                false));
        while (deathNotices.size() > MAX_DEATH_NOTICES) {
            deathNotices.remove(0);
        }
        syncChanged();
    }


    public Optional<NpcDeathEntry> claimResurrection() {
        for (int i = 0; i < deathNotices.size(); i++) {
            NpcDeathEntry entry = deathNotices.get(i);
            if (entry.canResurrect() && !entry.resurrected() && !entry.beingResurrected()) {
                NpcDeathEntry claimed = entry.withBeingResurrected(true);
                deathNotices.set(i, claimed);
                syncChanged();
                return Optional.of(claimed);
            }
        }
        return Optional.empty();
    }

    public void releaseResurrection(NpcDeathEntry claimedEntry) {
        replaceDeathEntry(claimedEntry, claimedEntry.withBeingResurrected(false));
    }

    public void completeResurrection(NpcDeathEntry claimedEntry, boolean resurrected) {
        replaceDeathEntry(claimedEntry, claimedEntry.withResurrected(resurrected).withBeingResurrected(false));
    }

    private void replaceDeathEntry(NpcDeathEntry oldEntry, NpcDeathEntry newEntry) {
        for (int i = 0; i < deathNotices.size(); i++) {
            if (deathNotices.get(i).sameRecord(oldEntry)) {
                deathNotices.set(i, newEntry);
                syncChanged();
                return;
            }
        }
    }
    public ItemStack extractFoodLike(int amount) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (!isFoodLike(stack)) {
                continue;
            }
            ItemStack removed = stack.split(Math.min(amount, stack.getCount()));
            if (stack.isEmpty()) {
                items.set(slot, ItemStack.EMPTY);
            }
            syncChanged();
            return removed;
        }
        return ItemStack.EMPTY;
    }

    private void broadcast(Level level, BlockPos pos) {
        AABB area = new AABB(
                pos.getX() - BROADCAST_RANGE, pos.getY() - BROADCAST_HALF_HEIGHT, pos.getZ() - BROADCAST_RANGE,
                pos.getX() + BROADCAST_RANGE + 1, pos.getY() + BROADCAST_HALF_HEIGHT + 1, pos.getZ() + BROADCAST_RANGE + 1);
        for (PlayerOwnedNpcEntity npc : level.getEntitiesOfClass(PlayerOwnedNpcEntity.class, area)) {
            if (owner == null || npc.getOwner().map(owner::equals).orElse(false)) {
                npc.handleTownHallBroadcast(pos);
            }
        }
    }

    private boolean isFoodLike(ItemStack stack) {
        return !stack.isEmpty() && (stack.isEdible() || AWCoreRegistryAccess.is(stack, AWCoreIds.FOOD_BUNDLE));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) {
            tag.putUUID(OWNER_TAG, owner);
        }
        tag.putInt(BROADCAST_DELAY_TAG, broadcastDelay);
        ContainerHelper.saveAllItems(tag, items);
        ListTag deathList = new ListTag();
        for (NpcDeathEntry entry : deathNotices) {
            deathList.add(entry.save());
        }
        tag.put(DEATH_NOTICES_TAG, deathList);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
        broadcastDelay = tag.getInt(BROADCAST_DELAY_TAG);
        ContainerHelper.loadAllItems(tag, items);
        deathNotices.clear();
        ListTag deathList = tag.getList(DEATH_NOTICES_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < deathList.size(); i++) {
            deathNotices.add(NpcDeathEntry.load(deathList.getCompound(i)));
        }
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = slot >= 0 && slot < items.size() ? ContainerHelper.removeItem(items, slot, amount) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            syncChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return slot >= 0 && slot < items.size() ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.size()) {
            return;
        }
        items.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        syncChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clear();
        syncChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.ancientwarfare.town_hall");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new TownHallMenu(containerId, playerInventory, worldPosition);
    }

    private void syncChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public record NpcDeathEntry(ItemStack spawnerStack, String npcType, String npcName, String deathCause, BlockPos pos, boolean resurrected, boolean canResurrect, boolean beingResurrected) {
        private static final String SPAWNER_STACK_TAG = "SpawnerStack";
        private static final String NPC_TYPE_TAG = "NpcType";
        private static final String NPC_NAME_TAG = "NpcName";
        private static final String DEATH_CAUSE_TAG = "DeathCause";
        private static final String POS_TAG = "Pos";
        private static final String RESURRECTED_TAG = "Resurrected";
        private static final String CAN_RESURRECT_TAG = "CanResurrect";
        private static final String BEING_RESURRECTED_TAG = "BeingResurrected";

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.put(SPAWNER_STACK_TAG, spawnerStack.save(new CompoundTag()));
            tag.putString(NPC_TYPE_TAG, npcType);
            tag.putString(NPC_NAME_TAG, npcName);
            tag.putString(DEATH_CAUSE_TAG, deathCause);
            tag.putLong(POS_TAG, pos.asLong());
            tag.putBoolean(RESURRECTED_TAG, resurrected);
            tag.putBoolean(CAN_RESURRECT_TAG, canResurrect);
            tag.putBoolean(BEING_RESURRECTED_TAG, beingResurrected);
            return tag;
        }

        public static NpcDeathEntry load(CompoundTag tag) {
            return new NpcDeathEntry(
                    ItemStack.of(tag.getCompound(SPAWNER_STACK_TAG)),
                    tag.getString(NPC_TYPE_TAG),
                    tag.getString(NPC_NAME_TAG),
                    tag.getString(DEATH_CAUSE_TAG),
                    tag.contains(POS_TAG) ? BlockPos.of(tag.getLong(POS_TAG)) : BlockPos.ZERO,
                    tag.getBoolean(RESURRECTED_TAG),
                    tag.getBoolean(CAN_RESURRECT_TAG),
                    tag.getBoolean(BEING_RESURRECTED_TAG));
        }
        public NpcDeathEntry withResurrected(boolean value) {
            return new NpcDeathEntry(spawnerStack.copy(), npcType, npcName, deathCause, pos, value, canResurrect, beingResurrected);
        }

        public NpcDeathEntry withBeingResurrected(boolean value) {
            return new NpcDeathEntry(spawnerStack.copy(), npcType, npcName, deathCause, pos, resurrected, canResurrect, value);
        }

        private boolean sameRecord(NpcDeathEntry other) {
            return other != null && npcName.equals(other.npcName) && deathCause.equals(other.deathCause) && pos.equals(other.pos);
        }
    }
}
