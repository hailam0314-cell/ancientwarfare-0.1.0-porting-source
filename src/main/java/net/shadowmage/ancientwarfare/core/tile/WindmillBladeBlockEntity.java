package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.block.WindmillBladeBlock;
import net.shadowmage.ancientwarfare.core.block.WindmillBladeRunningBlock;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlocks;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class WindmillBladeBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final int MIN_WINDMILL_SIZE = 3;
    private static final int MAX_WINDMILL_SIZE = 7;
    private static final String CONTROL_POS = "ControlPos";
    private static final String CONTROL = "Control";
    private static final String SIZE = "Size";
    private static final String DIRECTION = "Direction";
    private BlockPos controlPos;
    private boolean control;
    private int size;
    private Direction windmillDirection = Direction.NORTH;
    private float rotation;
    private float previousRotation;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public WindmillBladeBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.WINDMILL_BLADE.get(), pos, state);
    }

    public void onPlaced() {
        // Assembly is explicitly started from the windmill generator.
    }

    public ToggleResult toggleAssembly() {
        return toggleAssembly(null);
    }

    public ToggleResult toggleAssembly(@Nullable Direction preferredHorizontal) {
        if (level == null || level.isClientSide) return ToggleResult.INVALID;
        if (control && controlPos != null) {
            clearSquare();
            return ToggleResult.STOPPED;
        }
        Structure structure = preferredHorizontal == null ? findStructure() : findStructure(preferredHorizontal);
        if (structure == null) return ToggleResult.INVALID;
        formSquare(structure.center(), structure.horizontal(), structure.size());
        return ToggleResult.STARTED;
    }

    public enum ToggleResult {
        STARTED,
        STOPPED,
        INVALID
    }

    /** Entry point used by the generator because ordinary blade blocks have no block entity. */
    public static ToggleResult toggleAt(Level level, BlockPos bladePos) {
        return toggleAt(level, bladePos, null);
    }

    public static ToggleResult toggleAt(Level level, BlockPos bladePos, @Nullable Direction preferredHorizontal) {
        if (level.isClientSide) return ToggleResult.INVALID;
        if (level.getBlockState(bladePos).is(AWCoreBlocks.WINDMILL_BLADE_RUNNING.get())
                && level.getBlockEntity(bladePos) instanceof WindmillBladeBlockEntity running) {
            return running.toggleAssembly(preferredHorizontal);
        }
        if (!level.getBlockState(bladePos).is(AWCoreBlocks.WINDMILL_BLADE.get())) return ToggleResult.INVALID;
        Direction horizontal = preferredHorizontal != null ? preferredHorizontal : getBladePlane(level.getBlockState(bladePos).getValue(WindmillBladeBlock.FACING));
        Structure structure = findStructure(level, bladePos, horizontal);
        if (structure == null) return ToggleResult.INVALID;
        formSquare(level, structure.center(), horizontal, structure.size());
        return ToggleResult.STARTED;
    }

    public void onBroken() {
        if (level == null || level.isClientSide) return;
        if (control) {
            clearSquare();
        } else if (controlPos != null && level.getBlockEntity(controlPos) instanceof WindmillBladeBlockEntity controller) {
            controller.clearSquare();
        }
    }

    public void clientTick() {
        previousRotation = rotation;
        if (control && isFormed()) rotation = (rotation + 20.0F) % 360.0F;
    }

    public float getRotation(float partialTick) {
        return previousRotation + (rotation - previousRotation) * partialTick;
    }

    public boolean isFormed() { return controlPos != null; }
    public boolean isControl() { return control; }
    @Nullable public BlockPos getControlPos() { return controlPos; }
    public int getWindmillSize() { return size; }
    public Direction getWindmillDirection() { return windmillDirection; }

    @Nullable
    private Structure findStructure() {
        if (level == null) return null;
        Direction normal = getBlockState().getValue(WindmillBladeRunningBlock.FACING);
        return findStructure(getBladePlane(normal));
    }

    @Nullable
    private Structure findStructure(Direction horizontal) {
        if (level == null) return null;
        Structure direct = findStructureOnPlane(horizontal);
        if (direct != null) return direct;
        Direction alternate = horizontal.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        if (alternate != horizontal) return findStructureOnPlane(alternate);
        return null;
    }

    @Nullable
    private Structure findStructureOnPlane(Direction horizontal) {
        for (int candidateSize = MAX_WINDMILL_SIZE; candidateSize >= MIN_WINDMILL_SIZE; candidateSize -= 2) {
            int radius = (candidateSize - 1) / 2;
            for (int h = -radius; h <= radius; h++) {
                for (int v = -radius; v <= radius; v++) {
                    BlockPos candidate = worldPosition.relative(horizontal, h).above(v);
                    if (isCompleteSquare(candidate, horizontal, candidateSize)) {
                        return new Structure(candidate, horizontal, candidateSize);
                    }
                }
            }
        }
        return null;
    }

    private static Direction getBladePlane(Direction normal) {
        return normal.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
    }

    @Nullable
    private static Structure findStructure(Level level, BlockPos origin, Direction horizontal) {
        Structure direct = findStructureOnPlane(level, origin, horizontal);
        if (direct != null) return direct;
        Direction alternate = horizontal.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        if (alternate != horizontal) return findStructureOnPlane(level, origin, alternate);
        return null;
    }

    @Nullable
    private static Structure findStructureOnPlane(Level level, BlockPos origin, Direction horizontal) {
        for (int candidateSize = MAX_WINDMILL_SIZE; candidateSize >= MIN_WINDMILL_SIZE; candidateSize -= 2) {
            int radius = (candidateSize - 1) / 2;
            for (int h = -radius; h <= radius; h++) {
                for (int v = -radius; v <= radius; v++) {
                    BlockPos candidate = origin.relative(horizontal, h).above(v);
                    if (isCompleteSquare(level, candidate, horizontal, candidateSize)) {
                        return new Structure(candidate, horizontal, candidateSize);
                    }
                }
            }
        }
        return null;
    }

    private boolean isCompleteSquare(BlockPos center, Direction horizontal, int candidateSize) {
        return isCompleteSquare(level, center, horizontal, candidateSize);
    }

    private static boolean isCompleteSquare(Level level, BlockPos center, Direction horizontal, int candidateSize) {
        int radius = (candidateSize - 1) / 2;
        for (int h = -radius; h <= radius; h++) {
            for (int v = -radius; v <= radius; v++) {
                BlockPos pos = center.relative(horizontal, h).above(v);
                if (!level.getBlockState(pos).is(AWCoreBlocks.WINDMILL_BLADE.get())) return false;
            }
        }
        return true;
    }

    private void formSquare(BlockPos center, Direction horizontal, int candidateSize) {
        formSquare(level, center, horizontal, candidateSize);
    }

    private static void formSquare(Level level, BlockPos center, Direction horizontal, int candidateSize) {
        int radius = (candidateSize - 1) / 2;
        Direction renderDirection = horizontal.getAxis() == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        List<BlockPos> positions = new ArrayList<>();
        for (int h = -radius; h <= radius; h++) {
            for (int v = -radius; v <= radius; v++) positions.add(center.relative(horizontal, h).above(v));
        }
        for (BlockPos pos : positions) {
            BlockState oldState = level.getBlockState(pos);
            Direction facing = oldState.hasProperty(WindmillBladeBlock.FACING)
                    ? oldState.getValue(WindmillBladeBlock.FACING) : Direction.NORTH;
            level.setBlock(pos, AWCoreBlocks.WINDMILL_BLADE_RUNNING.get().defaultBlockState()
                    .setValue(WindmillBladeRunningBlock.FACING, facing), Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE);
            if (level.getBlockEntity(pos) instanceof WindmillBladeBlockEntity blade) {
                blade.controlPos = center;
                blade.control = pos.equals(center);
                blade.size = blade.control ? candidateSize : 0;
                blade.windmillDirection = renderDirection;
                blade.setChanged();
                level.sendBlockUpdated(pos, blade.getBlockState(), blade.getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private void clearSquare() {
        int radius = Math.max(0, (size - 1) / 2);
        if (controlPos == null || size <= 0) return;

        // Use both possible vertical blade planes. The rendered direction is not a
        // reliable source of the original placement plane after chunk reloads.
        Direction[] planes = {Direction.EAST, Direction.SOUTH};
        List<BlockPos> positions = new ArrayList<>();
        for (Direction horizontal : planes) {
            for (int h = -radius; h <= radius; h++) {
                for (int v = -radius; v <= radius; v++) {
                    BlockPos pos = controlPos.relative(horizontal, h).above(v);
                    if (!positions.contains(pos)) positions.add(pos);
                }
            }
        }
        for (BlockPos pos : positions) {
            if (level.getBlockState(pos).is(AWCoreBlocks.WINDMILL_BLADE_RUNNING.get())
                    && level.getBlockEntity(pos) instanceof WindmillBladeBlockEntity blade
                    && controlPos.equals(blade.controlPos)) {
                blade.clearState();
            }
        }
    }

    private record Structure(BlockPos center, Direction horizontal, int size) {
    }

    public record StructureInfo(BlockPos center, Direction horizontal, int size, List<BlockPos> positions) {
    }

    @Nullable
    public static StructureInfo findStructureForGenerator(Level level, BlockPos bladeOrigin, Direction preferredHorizontal) {
        Structure structure = findStructure(level, bladeOrigin, preferredHorizontal);
        if (structure == null) return null;
        int radius = (structure.size() - 1) / 2;
        List<BlockPos> positions = new ArrayList<>();
        for (int h = -radius; h <= radius; h++) {
            for (int v = -radius; v <= radius; v++) {
                positions.add(structure.center().relative(structure.horizontal(), h).above(v));
            }
        }
        return new StructureInfo(structure.center(), structure.horizontal(), structure.size(), positions);
    }

    private void clearConnected() {
        List<BlockPos> connected = new ArrayList<>();
        List<BlockPos> frontier = new ArrayList<>();
        connected.add(worldPosition);
        frontier.add(worldPosition);
        while (!frontier.isEmpty() && connected.size() < 289) {
            BlockPos current = frontier.remove(frontier.size() - 1);
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = current.relative(direction);
                if (connected.contains(neighbor) || neighbor.distSqr(worldPosition) > 400.0D) continue;
                if (level.getBlockState(neighbor).is(AWCoreBlocks.WINDMILL_BLADE_RUNNING.get())) {
                    connected.add(neighbor);
                    frontier.add(neighbor);
                }
            }
        }
        for (BlockPos pos : connected) if (level.getBlockEntity(pos) instanceof WindmillBladeBlockEntity blade) blade.clearState();
    }

    private void clearState() {
        if (level == null) return;
        BlockState oldState = getBlockState();
        Direction facing = oldState.hasProperty(WindmillBladeRunningBlock.FACING)
                ? oldState.getValue(WindmillBladeRunningBlock.FACING) : Direction.NORTH;
        controlPos = null; control = false; size = 0;
        setChanged();
        BlockState newState = AWCoreBlocks.WINDMILL_BLADE.get().defaultBlockState()
                .setValue(WindmillBladeBlock.FACING, facing);
        level.setBlock(worldPosition, newState, Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (controlPos != null) tag.putLong(CONTROL_POS, controlPos.asLong());
        tag.putBoolean(CONTROL, control); tag.putInt(SIZE, size); tag.putByte(DIRECTION, (byte) windmillDirection.get2DDataValue());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        controlPos = tag.contains(CONTROL_POS) ? BlockPos.of(tag.getLong(CONTROL_POS)) : null;
        control = tag.getBoolean(CONTROL); size = tag.getInt(SIZE);
        if (tag.contains(DIRECTION)) windmillDirection = Direction.from2DDataValue(tag.getByte(DIRECTION));
    }

    @Override public CompoundTag getUpdateTag() { CompoundTag tag = new CompoundTag(); saveAdditional(tag); return tag; }
    @Override public void handleUpdateTag(CompoundTag tag) { load(tag); }
    @Nullable @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public AABB getRenderBoundingBox() {
        int radius = Math.max(1, (size - 1) / 2);
        int renderRadius = Math.max(2, radius * 2 + 2);
        return new AABB(worldPosition.offset(-renderRadius, -renderRadius, -renderRadius),
                worldPosition.offset(renderRadius + 1, renderRadius + 1, renderRadius + 1));
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animationCache; }
}
