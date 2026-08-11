package net.shadowmage.ancientwarfare.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueStats;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTransportKind;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.tile.TorqueTransportBlockEntity;
import org.jetbrains.annotations.Nullable;

public class TorqueTransportBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = DirectionalBlock.FACING;
    public static final BooleanProperty CONNECTION_DOWN = BooleanProperty.create("connection_down");
    public static final BooleanProperty CONNECTION_UP = BooleanProperty.create("connection_up");
    public static final BooleanProperty CONNECTION_NORTH = BooleanProperty.create("connection_north");
    public static final BooleanProperty CONNECTION_SOUTH = BooleanProperty.create("connection_south");
    public static final BooleanProperty CONNECTION_WEST = BooleanProperty.create("connection_west");
    public static final BooleanProperty CONNECTION_EAST = BooleanProperty.create("connection_east");
    private static final VoxelShape SHAFT_NORTH_SOUTH_SHAPE = box(4, 4, 0, 12, 12, 16);
    private static final VoxelShape SHAFT_EAST_WEST_SHAPE = box(0, 4, 4, 16, 12, 12);
    private static final VoxelShape SHAFT_VERTICAL_SHAPE = box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape CENTER_SHAPE = box(5.5D, 5.5D, 5.5D, 10.5D, 10.5D, 10.5D);
    private static final VoxelShape[] BRANCH_SHAPES = new VoxelShape[] {
            box(4, 0, 4, 12, 6, 12),
            box(4, 10, 4, 12, 16, 12),
            box(4, 4, 0, 12, 12, 6),
            box(4, 4, 10, 12, 12, 16),
            box(0, 4, 4, 6, 12, 12),
            box(10, 4, 4, 16, 12, 12)
    };

    private final TorqueTransportKind kind;
    private final TorqueTier tier;

    public TorqueTransportBlock(Properties properties, TorqueTransportKind kind, TorqueTier tier) {
        super(properties);
        this.kind = kind;
        this.tier = tier;
        registerDefaultState(setDefaultConnections(stateDefinition.any().setValue(FACING, Direction.NORTH)));
    }

    public TorqueTransportKind getKind() {
        return kind;
    }

    public TorqueTier getTier() {
        return tier;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TorqueTransportBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (kind == TorqueTransportKind.SHAFT) {
            return defaultBlockState().setValue(FACING, getBestShaftFacing(context));
        }
        Direction facing = context.getHorizontalDirection();
        if (context.getClickedFace().getAxis() == Direction.Axis.Y) {
            facing = context.getClickedFace().getOpposite();
        }
        return updateConnections(context.getLevel(), context.getClickedPos(), defaultBlockState().setValue(FACING, facing));
    }

    private Direction getBestShaftFacing(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction fallback = context.getClickedFace().getAxis() == Direction.Axis.Y ? context.getClickedFace().getOpposite() : context.getClickedFace();
        Direction best = fallback;
        int bestScore = -1;
        for (Direction facing : Direction.values()) {
            int score = scoreShaftFacing(level, pos, facing);
            if (score > bestScore || score == bestScore && facing == fallback) {
                bestScore = score;
                best = facing;
            }
        }
        return bestScore > 0 ? best : fallback;
    }

    private int scoreShaftFacing(Level level, BlockPos pos, Direction facing) {
        boolean input = neighborCanOutput(level, pos.relative(facing.getOpposite()), facing);
        boolean output = neighborCanInput(level, pos.relative(facing), facing.getOpposite());
        if (input && output) {
            return 8;
        }
        if (input) {
            return 4;
        }
        if (output) {
            return 2;
        }
        return 0;
    }

    private boolean neighborCanOutput(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess torque && torque.canOutputTorque(side);
    }

    private boolean neighborCanInput(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess torque && torque.canInputTorque(side);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING, CONNECTION_DOWN, CONNECTION_UP, CONNECTION_NORTH, CONNECTION_SOUTH, CONNECTION_WEST, CONNECTION_EAST);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    private BlockState setDefaultConnections(BlockState state) {
        return state.setValue(CONNECTION_DOWN, false)
                .setValue(CONNECTION_UP, false)
                .setValue(CONNECTION_NORTH, false)
                .setValue(CONNECTION_SOUTH, false)
                .setValue(CONNECTION_WEST, false)
                .setValue(CONNECTION_EAST, false);
    }

    public BlockState updateConnections(Level level, BlockPos pos, BlockState state) {
        if (kind == TorqueTransportKind.SHAFT) {
            return state;
        }
        BlockState updated = state;
        for (Direction direction : Direction.values()) {
            updated = updated.setValue(connectionProperty(direction), hasConnection(level, pos, state, direction));
        }
        return updated;
    }

    public BlockState toggleConnection(BlockState state, Direction direction) {
        if (kind == TorqueTransportKind.SHAFT) {
            return state;
        }
        BooleanProperty property = connectionProperty(direction);
        return state.setValue(property, !state.getValue(property));
    }

    public boolean isConnected(BlockState state, Direction direction) {
        return kind == TorqueTransportKind.SHAFT || state.getValue(connectionProperty(direction));
    }

    private boolean hasConnection(Level level, BlockPos pos, BlockState state, Direction direction) {
        BlockEntity neighbor = level.getBlockEntity(pos.relative(direction));
        if (!(neighbor instanceof net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess torque)) {
            return false;
        }
        Direction neighborSide = direction.getOpposite();
        return canOutputFromState(state, direction) && torque.canInputTorque(neighborSide)
                || canInputFromState(state, direction) && torque.canOutputTorque(neighborSide);
    }

    private boolean canOutputFromState(BlockState state, Direction direction) {
        Direction facing = state.getValue(FACING);
        return kind == TorqueTransportKind.DISTRIBUTOR ? direction != facing.getOpposite() : direction == facing;
    }

    private boolean canInputFromState(BlockState state, Direction direction) {
        Direction facing = state.getValue(FACING);
        return kind == TorqueTransportKind.DISTRIBUTOR ? direction == facing.getOpposite() : direction != facing;
    }

    public static BooleanProperty connectionProperty(Direction direction) {
        return switch (direction) {
            case DOWN -> CONNECTION_DOWN;
            case UP -> CONNECTION_UP;
            case NORTH -> CONNECTION_NORTH;
            case SOUTH -> CONNECTION_SOUTH;
            case WEST -> CONNECTION_WEST;
            case EAST -> CONNECTION_EAST;
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TorqueTransportBlockEntity torque) {
            if (kind == TorqueTransportKind.JUNCTION || kind == TorqueTransportKind.DISTRIBUTOR) {
                Direction clickedFace = hit.getDirection();
                boolean output = kind == TorqueTransportKind.DISTRIBUTOR
                        ? clickedFace != state.getValue(FACING).getOpposite()
                        : clickedFace == state.getValue(FACING);
                boolean connected = isConnected(state, clickedFace);
                player.displayClientMessage(Component.translatable(
                        output ? "guistrings.automation.torque.face.output" : "guistrings.automation.torque.face.input",
                        clickedFace.getName(),
                        connected ? Component.translatable("guistrings.automation.torque.face.connected")
                                : Component.translatable("guistrings.automation.torque.face.disconnected")), true);
                return InteractionResult.sidedSuccess(false);
            }
            TorqueStats stats = torque.getStats();
            player.displayClientMessage(Component.translatable(
                    "guistrings.automation.torque.values",
                    String.format("%.2f", stats.stored()),
                    String.format("%.2f", stats.input()),
                    String.format("%.2f", stats.output()),
                    String.format("%.2f", stats.loss())), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != AWCoreBlockEntities.TORQUE_TRANSPORT.get()) {
            return null;
        }
        return (tickerLevel, pos, tickerState, blockEntity) -> TorqueTransportBlockEntity.serverTick(tickerLevel, pos, tickerState, (TorqueTransportBlockEntity) blockEntity);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return kind == TorqueTransportKind.SHAFT || kind == TorqueTransportKind.JUNCTION || kind == TorqueTransportKind.DISTRIBUTOR
                ? RenderShape.ENTITYBLOCK_ANIMATED
                : RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (kind == TorqueTransportKind.SHAFT) {
            return shaftShape(state.getValue(FACING));
        }
        return CENTER_SHAPE;
    }

    @Override
    public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        // Keep physical collision faithful to the model, but retain a full
        // interaction target so a hammer can reach an unconnected face.
        return kind == TorqueTransportKind.SHAFT ? getShape(state, level, pos, CollisionContext.empty()) : Shapes.block();
    }

    private static VoxelShape shaftShape(Direction facing) {
        return switch (facing.getAxis()) {
            case X -> SHAFT_EAST_WEST_SHAPE;
            case Y -> SHAFT_VERTICAL_SHAPE;
            case Z -> SHAFT_NORTH_SOUTH_SHAPE;
        };
    }
}
