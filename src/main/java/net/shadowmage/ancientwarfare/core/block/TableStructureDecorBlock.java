package net.shadowmage.ancientwarfare.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TableStructureDecorBlock extends Block {
    public static final BooleanProperty LEG_NORTHEAST = BooleanProperty.create("leg_northeast");
    public static final BooleanProperty LEG_SOUTHEAST = BooleanProperty.create("leg_southeast");
    public static final BooleanProperty LEG_SOUTHWEST = BooleanProperty.create("leg_southwest");
    public static final BooleanProperty LEG_NORTHWEST = BooleanProperty.create("leg_northwest");

    private static final VoxelShape SHAPE = StructureDecorBlock.shape(
            Block.box(0, 14, 0, 16, 16, 16),
            Block.box(0, 0, 0, 2, 14, 2),
            Block.box(14, 0, 0, 16, 14, 2),
            Block.box(14, 0, 14, 16, 14, 16),
            Block.box(0, 0, 14, 2, 14, 16));

    public TableStructureDecorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(LEG_NORTHEAST, true)
                .setValue(LEG_SOUTHEAST, true)
                .setValue(LEG_SOUTHWEST, true)
                .setValue(LEG_NORTHWEST, true));
    }

    @Override
    public BlockState updateShape(BlockState state, net.minecraft.core.Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return connectedState(state, level, pos);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return connectedState(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    private BlockState connectedState(BlockState state, BlockGetter level, BlockPos pos) {
        boolean north = level.getBlockState(pos.north()).is(this);
        boolean east = level.getBlockState(pos.east()).is(this);
        boolean south = level.getBlockState(pos.south()).is(this);
        boolean west = level.getBlockState(pos.west()).is(this);
        return state
                .setValue(LEG_NORTHEAST, !(north || east))
                .setValue(LEG_SOUTHEAST, !(south || east))
                .setValue(LEG_SOUTHWEST, !(south || west))
                .setValue(LEG_NORTHWEST, !(north || west));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEG_NORTHEAST, LEG_SOUTHEAST, LEG_SOUTHWEST, LEG_NORTHWEST);
    }
}
