package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;

public class AdvancedLootChestBlockEntity extends ChestBlockEntity {
    public AdvancedLootChestBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.ADVANCED_LOOT_CHEST.get(), pos, state);
    }
}
