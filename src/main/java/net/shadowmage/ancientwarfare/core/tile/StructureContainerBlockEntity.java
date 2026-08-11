package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.menu.StructureContainerMenu;
import net.shadowmage.ancientwarfare.core.structure.LootRewardHelper;
import net.shadowmage.ancientwarfare.core.structure.StructureLootTierResolver;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class StructureContainerBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements Container, MenuProvider {
    public static final int LOOT_BASKET_SIZE = 27;
    public static final int URN_SIZE = 27;
    public static final int COFFIN_SIZE = 27;
    public static final int LOOT_CHEST_SIZE = 27;

    private static final String SIZE_TAG = "Size";
    private static final String LOOT_TABLE_TAG = "LootTable";
    private static final String LOOT_SEED_TAG = "LootTableSeed";
    private static final String LOOT_ROLLS_TAG = "LootRolls";
    private int size;
    private NonNullList<ItemStack> items;
    @Nullable
    private ResourceLocation lootTable;
    private long lootSeed;
    private int lootRolls = 1;

    public StructureContainerBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, containerSize(state));
    }

    public StructureContainerBlockEntity(BlockPos pos, BlockState state, int size) {
        super(AWCoreRegistryAccess.blockEntityType(AWCoreIds.STRUCTURE_CONTAINER), pos, state);
        this.size = size;
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    public static int containerSize(BlockState state) {
        if (state.is(AWCoreRegistryAccess.block(AWCoreIds.URN))) {
            return URN_SIZE;
        }
        return state.is(AWCoreRegistryAccess.block(AWCoreIds.WOODEN_COFFIN))
                || state.is(AWCoreRegistryAccess.block(AWCoreIds.STONE_COFFIN)) ? COFFIN_SIZE : LOOT_BASKET_SIZE;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ensureCorrectSize();
        tag.putInt(SIZE_TAG, size);
        if (lootTable != null) {
            tag.putString(LOOT_TABLE_TAG, lootTable.toString());
            tag.putLong(LOOT_SEED_TAG, lootSeed);
            tag.putInt(LOOT_ROLLS_TAG, lootRolls);
        }
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ensureCorrectSize();
        lootTable = ResourceLocation.tryParse(tag.getString(LOOT_TABLE_TAG));
        lootSeed = tag.getLong(LOOT_SEED_TAG);
        lootRolls = Math.max(1, tag.getInt(LOOT_ROLLS_TAG));
        ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    public int getContainerSize() {
        ensureCorrectSize();
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        ensureCorrectSize();
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        ensureCorrectSize();
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ensureCorrectSize();
        ItemStack removed = slot >= 0 && slot < items.size() ? ContainerHelper.removeItem(items, slot, amount) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            syncChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ensureCorrectSize();
        ItemStack removed = slot >= 0 && slot < items.size() ? ContainerHelper.takeItem(items, slot) : ItemStack.EMPTY;
        if (!removed.isEmpty()) {
            syncChanged();
        }
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ensureCorrectSize();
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
        ensureCorrectSize();
        items.clear();
        syncChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        unpackLoot(player);
        ensureCorrectSize();
        return new StructureContainerMenu(containerId, playerInventory, worldPosition);
    }

    public void configureStructureLoot(ResourceLocation table, int rolls, long seed) {
        lootTable = table;
        lootRolls = Math.max(1, rolls);
        lootSeed = seed;
        setChanged();
    }

    public void unpackLootForDestruction() {
        unpackLoot(null);
    }

    private void unpackLoot(@Nullable Player player) {
        if (lootTable == null || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ResourceLocation tableId = lootTable;
        lootTable = null;
        tableId = StructureLootTierResolver.resolveStoredTable(tableId);
        LootTable table = serverLevel.getServer().getLootData().getLootTable(tableId);
        LootParams.Builder paramsBuilder = new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition));
        if (player != null) {
            paramsBuilder.withLuck(player.getLuck());
        }
        LootParams params = paramsBuilder.create(LootContextParamSets.CHEST);
        List<ItemStack> generated = new ArrayList<>();
        Set<String> seenResearch = new HashSet<>();
        for (int roll = 0; roll < lootRolls; roll++) {
            long rollSeed = lootSeed == 0L ? serverLevel.random.nextLong() : lootSeed + roll;
            generated.addAll(LootRewardHelper.getLootWithoutDuplicateResearch(
                    table, params, rollSeed, seenResearch));
        }
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < items.size(); slot++) {
            if (items.get(slot).isEmpty()) {
                slots.add(slot);
            }
        }
        Collections.shuffle(slots, new Random(lootSeed == 0L ? serverLevel.random.nextLong() : lootSeed));
        for (ItemStack stack : generated) {
            int remaining = stack.getCount();
            int maxStackSize = stack.getMaxStackSize();
            while (remaining > 0 && !slots.isEmpty()) {
                ItemStack split = stack.copy();
                split.setCount(Math.min(remaining, maxStackSize));
                items.set(slots.remove(slots.size() - 1), split);
                remaining -= split.getCount();
            }
        }
        syncChanged();
    }

    private void ensureCorrectSize() {
        int expectedSize = containerSize(getBlockState());
        if (expectedSize == items.size()) {
            size = expectedSize;
            return;
        }
        NonNullList<ItemStack> resized = NonNullList.withSize(expectedSize, ItemStack.EMPTY);
        for (int slot = 0; slot < Math.min(items.size(), resized.size()); slot++) {
            resized.set(slot, items.get(slot));
        }
        items = resized;
        size = expectedSize;
    }

    private void syncChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
}
