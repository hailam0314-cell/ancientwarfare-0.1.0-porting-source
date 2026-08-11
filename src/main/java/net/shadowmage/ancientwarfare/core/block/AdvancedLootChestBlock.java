package net.shadowmage.ancientwarfare.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.shadowmage.ancientwarfare.core.structure.LootRewardHelper;
import net.shadowmage.ancientwarfare.core.structure.StructureLootTierResolver;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public class AdvancedLootChestBlock extends ChestBlock {
    private static final String TABLE_TAG = "AWStructureLootTable";
    private static final String ROLLS_TAG = "AWStructureLootRolls";
    private static final String SEED_TAG = "AWStructureLootSeed";

    public AdvancedLootChestBlock(Properties properties, Supplier<BlockEntityType<? extends ChestBlockEntity>> blockEntityType) {
        super(properties, blockEntityType);
    }

    public static void configureLoot(ChestBlockEntity chest, ResourceLocation table, int rolls, long seed) {
        CompoundTag data = chest.getPersistentData();
        data.putString(TABLE_TAG, table.toString());
        data.putInt(ROLLS_TAG, Math.max(1, rolls));
        data.putLong(SEED_TAG, seed);
        chest.setChanged();
        if (chest.getLevel() != null) {
            chest.getLevel().sendBlockUpdated(chest.getBlockPos(), chest.getBlockState(), chest.getBlockState(), Block.UPDATE_CLIENTS);
        }
        net.shadowmage.ancientwarfare.core.AncientWarfareCore.LOG.debug(
                "Configured structure chest loot at {}: {} x{}", chest.getBlockPos(), table, rolls);
    }

    public static boolean hasConfiguredLoot(ChestBlockEntity chest) {
        return chest.getPersistentData().contains(TABLE_TAG);
    }

    public static boolean generateConnectedLoot(Level level, BlockPos pos, Player player) {
        List<BlockPos> positions = connectedChestPositions(level, pos);
        boolean generated = false;
        for (BlockPos chestPos : positions) {
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest && hasConfiguredLoot(chest)) {
                generateLoot(chest, player);
                generated = true;
            }
        }
        return generated;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        convertConnectedChest(level, pos, player);
        BlockState converted = level.getBlockState(pos);
        return converted.is(Blocks.CHEST) ? converted.use(level, player, hand, hit) : InteractionResult.CONSUME;
    }

    private void convertConnectedChest(Level level, BlockPos pos, Player player) {
        List<BlockPos> positions = connectedChestPositions(level, pos);

        List<SavedChest> saved = new ArrayList<>();
        for (BlockPos chestPos : positions) {
            BlockState chestState = level.getBlockState(chestPos);
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                generateLoot(chest, player);
                saved.add(new SavedChest(chestPos, vanillaState(chestState), chest.saveWithoutMetadata()));
            }
        }
        for (SavedChest chest : saved) {
            level.setBlock(chest.pos(), chest.state(), Block.UPDATE_ALL);
        }
        for (SavedChest chest : saved) {
            BlockEntity blockEntity = level.getBlockEntity(chest.pos());
            if (blockEntity instanceof ChestBlockEntity vanillaChest) {
                vanillaChest.load(chest.data());
                vanillaChest.setChanged();
            }
        }
    }

    private static List<BlockPos> connectedChestPositions(Level level, BlockPos pos) {
        List<BlockPos> positions = new ArrayList<>();
        positions.add(pos);
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock) || !state.hasProperty(TYPE)
                || state.getValue(TYPE) == net.minecraft.world.level.block.state.properties.ChestType.SINGLE) {
            return positions;
        }
        BlockPos neighbor = pos.relative(ChestBlock.getConnectedDirection(state));
        BlockState neighborState = level.getBlockState(neighbor);
        if (neighborState.getBlock() instanceof ChestBlock
                && neighborState.hasProperty(TYPE)
                && neighborState.getValue(TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE
                && neighborState.getValue(FACING) == state.getValue(FACING)) {
            positions.add(neighbor);
        }
        return positions;
    }

    private static BlockState vanillaState(BlockState state) {
        return Blocks.CHEST.defaultBlockState()
                .setValue(FACING, state.getValue(FACING))
                .setValue(TYPE, state.getValue(TYPE))
                .setValue(WATERLOGGED, state.getValue(WATERLOGGED));
    }

    public static void generateLoot(ChestBlockEntity chest, Player player) {
        CompoundTag data = chest.getPersistentData();
        String tableName = data.getString(TABLE_TAG);
        ResourceLocation tableId = ResourceLocation.tryParse(tableName);
        if (tableId == null || !(chest.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        int rolls = Math.max(1, data.getInt(ROLLS_TAG));
        long seed = data.getLong(SEED_TAG);
        tableId = StructureLootTierResolver.resolveStoredTable(tableId);
        LootTable table = serverLevel.getServer().getLootData().getLootTable(tableId);
        LootParams params = new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(chest.getBlockPos()))
                .withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST);
        Set<String> seenResearch = new HashSet<>();
        for (int roll = 0; roll < rolls; roll++) {
            long rollSeed = seed == 0L ? serverLevel.random.nextLong() : seed + roll;
            List<ItemStack> loot = LootRewardHelper.getLootWithoutDuplicateResearch(
                    table, params, rollSeed, seenResearch);
            for (ItemStack stack : loot) {
                insertIntoEmptySlot(chest, stack);
            }
        }
        data.remove(TABLE_TAG);
        data.remove(ROLLS_TAG);
        data.remove(SEED_TAG);
        chest.setChanged();
        net.shadowmage.ancientwarfare.core.AncientWarfareCore.LOG.info(
                "Generated structure chest loot at {} from {}", chest.getBlockPos(), tableId);
    }

    private static void insertIntoEmptySlot(ChestBlockEntity chest, ItemStack stack) {
        int remaining = stack.getCount();
        int maxStackSize = stack.getMaxStackSize();
        for (int slot = 0; slot < chest.getContainerSize() && remaining > 0; slot++) {
            if (chest.getItem(slot).isEmpty()) {
                ItemStack split = stack.copy();
                split.setCount(Math.min(remaining, maxStackSize));
                chest.setItem(slot, split);
                remaining -= split.getCount();
            }
        }
    }

    private record SavedChest(BlockPos pos, BlockState state, CompoundTag data) {}
}
