package net.shadowmage.ancientwarfare.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BenchStructureDecorBlock extends Block {
    public static final Property<Direction.Axis> AXIS = net.minecraft.world.level.block.RotatedPillarBlock.AXIS;
    public static final EnumProperty<Legs> LEGS = EnumProperty.create("legs", Legs.class);

    private static final VoxelShape X_SHAPE = Block.box(0, 0, 3, 16, 9, 13);
    private static final VoxelShape Z_SHAPE = Block.box(3, 0, 0, 13, 9, 16);

    public BenchStructureDecorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(LEGS, Legs.BOTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction.Axis axis = context.getHorizontalDirection().getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        return connectedState(defaultBlockState().setValue(AXIS, axis), context.getLevel(), context.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return connectedState(state, level, pos);
    }

    private BlockState connectedState(BlockState state, BlockGetter level, BlockPos pos) {
        Direction.Axis axis = state.getValue(AXIS);
        Legs legs = Legs.NONE;
        if (axis == Direction.Axis.X) {
            boolean west = isSameAxisBench(state, level, pos.west());
            boolean east = isSameAxisBench(state, level, pos.east());
            if (west && !east) {
                legs = Legs.LEFT;
            } else if (!west && east) {
                legs = Legs.RIGHT;
            } else if (!west) {
                legs = Legs.BOTH;
            }
        } else {
            boolean south = isSameAxisBench(state, level, pos.south());
            boolean north = isSameAxisBench(state, level, pos.north());
            if (north && !south) {
                legs = Legs.RIGHT;
            } else if (!north && south) {
                legs = Legs.LEFT;
            } else if (!north) {
                legs = Legs.BOTH;
            }
        }
        return state.setValue(LEGS, legs);
    }

    private boolean isSameAxisBench(BlockState thisState, BlockGetter level, BlockPos neighborPos) {
        BlockState neighborState = level.getBlockState(neighborPos);
        return neighborState.is(this) && thisState.getValue(AXIS) == neighborState.getValue(AXIS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
            Direction.Axis axis = state.getValue(AXIS);
            return state.setValue(AXIS, axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        }
        return state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, LEGS);
    }

    public enum Legs implements StringRepresentable {
        NONE("none"),
        LEFT("left"),
        RIGHT("right"),
        BOTH("both");

        private final String name;

        Legs(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
