package net.shadowmage.ancientwarfare.core.block;

import java.util.function.BiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Containers;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.shadowmage.ancientwarfare.core.common.platform.AWCorePlatform;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreIds;
import net.shadowmage.ancientwarfare.core.common.registry.AWCoreRegistryAccess;
import net.shadowmage.ancientwarfare.core.tile.WarehouseControlBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseInterfaceBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseCraftingStationBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.AutoCraftingBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockLinkerBlockEntity;
import net.shadowmage.ancientwarfare.core.tile.WarehouseStockViewerBlockEntity;
import org.jetbrains.annotations.Nullable;

public class WarehouseBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 16, 16);

    private final BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory;

    public WarehouseBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory) {
        super(properties);
        this.blockEntityFactory = blockEntityFactory;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return blockEntityFactory.apply(pos, state);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MenuProvider provider) {
            AWCorePlatform.openBlockMenu(player, provider, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof Container container) {
            Containers.dropContents(level, pos, container);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        BlockEntityTicker<T> controlTicker = createTickerHelper(type, AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_CONTROL), WarehouseControlBlockEntity::serverTick);
        if (controlTicker != null) {
            return controlTicker;
        }
        BlockEntityTicker<T> interfaceTicker = createTickerHelper(type, AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_INTERFACE), WarehouseInterfaceBlockEntity::serverTick);
        if (interfaceTicker != null) {
            return interfaceTicker;
        }
        BlockEntityTicker<T> viewerTicker = createTickerHelper(type, AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_STOCK_VIEWER), WarehouseStockViewerBlockEntity::serverTick);
        if (viewerTicker != null) {
            return viewerTicker;
        }
        BlockEntityTicker<T> craftingTicker = createTickerHelper(type, AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_CRAFTING), WarehouseCraftingStationBlockEntity::serverTick);
        if (craftingTicker != null) {
            return craftingTicker;
        }
        BlockEntityTicker<T> autoCraftingTicker = createTickerHelper(type, AWCoreRegistryAccess.blockEntityType(AWCoreIds.AUTO_CRAFTING), AutoCraftingBlockEntity::serverTick);
        if (autoCraftingTicker != null) {
            return autoCraftingTicker;
        }
        return createTickerHelper(type, AWCoreRegistryAccess.blockEntityType(AWCoreIds.WAREHOUSE_STOCK_LINKER),
                (tickLevel, tickPos, tickState, linker) -> {
                    if (linker instanceof WarehouseStockLinkerBlockEntity stockLinker) {
                        WarehouseStockViewerBlockEntity.serverTick(tickLevel, tickPos, tickState, stockLinker);
                    }
                });
    }
}
