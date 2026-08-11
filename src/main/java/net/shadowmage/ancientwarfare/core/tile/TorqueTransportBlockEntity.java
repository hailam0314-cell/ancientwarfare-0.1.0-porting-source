package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.TorqueTransportBlock;
import net.shadowmage.ancientwarfare.core.common.torque.SidedTorqueCell;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueCell;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueStats;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTransportKind;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;

public class TorqueTransportBlockEntity extends BlockEntity implements TorqueAccess, GeoBlockEntity {
    private static final String SINGLE_TORQUE_TAG = "Torque";
    private static final String SIDED_TORQUE_TAG = "SidedTorque";
    private static final String SIDE_TAG = "Side";
    private static final String TORQUE_TAG = "Torque";
    private static final String VISUAL_SPEED_TAG = "VisualSpeed";
    private static final String ACTIVE_SIDES_TAG = "ActiveSides";
    private static final int SIDE_ACTIVE_TICKS = 8;

    private final TorqueCell singleCell;
    private final SidedTorqueCell[] sidedCells = new SidedTorqueCell[Direction.values().length];
    private final int[] sideActiveTicks = new int[Direction.values().length];
    private double previousTotal;
    private TorqueStats stats = TorqueStats.EMPTY;
    private float visualSpeed;
    private int visualActiveSides;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public TorqueTransportBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.TORQUE_TRANSPORT.get(), pos, state);
        TorqueTier tier = getTierFromState(state);
        singleCell = tier.createCell();
        for (Direction direction : Direction.values()) {
            sidedCells[direction.ordinal()] = new SidedTorqueCell(
                    tier.getTransferLimit(), tier.getTransferLimit(), tier.getTransferLimit(),
                    tier.getEfficiency(), direction, this);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TorqueTransportBlockEntity blockEntity) {
        blockEntity.tickServer();
    }

    public TorqueStats getStats() {
        return stats.withStored(getTotalTorque());
    }

    public float getVisualSpeed() {
        return visualSpeed;
    }

    public boolean isSideVisuallyActive(Direction direction) {
        return (visualActiveSides & (1 << direction.ordinal())) != 0;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new software.bernie.geckolib.core.animation.AnimationController<>(
                this, "shaft_rotation", 0, state -> {
                    if (getVisualSpeed() > 0.001F) {
                        String animation = getKind() == TorqueTransportKind.JUNCTION
                                ? "animation.torque_junction.spin"
                                : getKind() == TorqueTransportKind.DISTRIBUTOR
                                ? "animation.torque_distributor.spin"
                                : "animation.torque_shaft.spin";
                        return state.setAndContinue(software.bernie.geckolib.core.animation.RawAnimation.begin()
                                .thenLoop(animation));
                    }
                    return software.bernie.geckolib.core.object.PlayState.STOP;
                }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    private void tickServer() {
        tickSideActivity();
        TorqueTransportKind kind = getKind();
        double before = getTotalTorque();
        double input = Math.max(0.0D, before - previousTotal);
        double loss = 0.0D;
        double output;
        if (kind == TorqueTransportKind.SHAFT) {
            output = transferPowerTo(getFacing());
        } else if (kind == TorqueTransportKind.DISTRIBUTOR) {
            balanceDistributorStorage();
            output = transferPowerFromDistributor();
        } else {
            balanceJunctionStorage();
            output = transferPowerTo(getFacing());
        }
        stats = new TorqueStats(getTotalTorque(), input, output, loss);
        previousTotal = getTotalTorque();
        updateVisualSpeed(input, output);
        if (input > 0.0D || output > 0.0D || loss > 0.0D) {
            setChanged();
        }
    }

    private void tickSideActivity() {
        int activeSides = 0;
        for (Direction direction : Direction.values()) {
            int index = direction.ordinal();
            if (sideActiveTicks[index] > 0) {
                sideActiveTicks[index]--;
                activeSides |= 1 << index;
            }
        }
        updateVisualActiveSides(activeSides);
    }

    private void updateVisualSpeed(double input, double output) {
        double activity = Math.max(Math.max(input, output), getTotalTorque() * 0.05D);
        float nextSpeed = activity > 0.001D
                ? (float) Math.min(1.0D, 0.18D + activity / Math.max(1.0D, getTierFromState(getBlockState()).getTransferLimit()))
                : 0.0F;
        if (Math.abs(nextSpeed - visualSpeed) < 0.05F) {
            return;
        }
        visualSpeed = nextSpeed;
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private double transferPowerFromDistributor() {
        Direction inputSide = getFacing().getOpposite();
        double output = 0.0D;
        for (Direction direction : Direction.values()) {
            if (direction != inputSide && isConnected(direction)) {
                output += transferPowerTo(direction);
            }
        }
        return output;
    }

    private double transferPowerTo(Direction side) {
        if (level == null || !canOutputTorque(side)) {
            return 0.0D;
        }
        BlockEntity neighbor = level.getBlockEntity(worldPosition.relative(side));
        if (!(neighbor instanceof TorqueAccess target)) {
            return 0.0D;
        }
        Direction targetSide = side.getOpposite();
        if (!target.canInputTorque(targetSide)) {
            return 0.0D;
        }
        double available = Math.min(getTorqueStored(side), getMaxTorqueOutput(side));
        double accepted = available > 0.0D ? target.addTorque(targetSide, available) : 0.0D;
        return accepted > 0.0D ? drainTorque(side, accepted) : 0.0D;
    }

    private void balanceJunctionStorage() {
        Direction outputSide = getFacing();
        TorqueCell output = sidedCells[outputSide.ordinal()];
        double totalInput = 0.0D;
        for (Direction direction : Direction.values()) {
            if (direction != outputSide) {
                totalInput += sidedCells[direction.ordinal()].getTorque();
            }
        }
        if (totalInput <= 0.0D) {
            return;
        }
        double transfer = Math.min(totalInput, output.getMaxTorque() - output.getTorque());
        if (transfer <= 0.0D) {
            return;
        }
        double percent = transfer / totalInput;
        double moved = 0.0D;
        for (Direction direction : Direction.values()) {
            if (direction == outputSide) {
                continue;
            }
            TorqueCell input = sidedCells[direction.ordinal()];
            double fromSide = input.getTorque() * percent;
            input.setTorque(input.getTorque() - fromSide);
            markSideActive(direction);
            moved += fromSide;
        }
        output.setTorque(output.getTorque() + moved);
        markSideActive(outputSide);
    }

    private void balanceDistributorStorage() {
        Direction inputSide = getFacing().getOpposite();
        TorqueCell input = sidedCells[inputSide.ordinal()];
        if (input.getTorque() <= 0.0D) {
            return;
        }
        double totalRequested = 0.0D;
        for (Direction direction : Direction.values()) {
            if (direction != inputSide && isConnected(direction) && hasTorqueConnection(direction)) {
                TorqueCell output = sidedCells[direction.ordinal()];
                totalRequested += output.getMaxTorque() - output.getTorque();
            }
        }
        if (totalRequested <= 0.0D) {
            return;
        }
        double transfer = Math.min(totalRequested, input.getTorque());
        double percent = transfer / totalRequested;
        double moved = 0.0D;
        for (Direction direction : Direction.values()) {
            if (direction == inputSide || !isConnected(direction) || !hasTorqueConnection(direction)) {
                continue;
            }
            TorqueCell output = sidedCells[direction.ordinal()];
            double toSide = (output.getMaxTorque() - output.getTorque()) * percent;
            output.setTorque(output.getTorque() + toSide);
            markSideActive(direction);
            moved += toSide;
        }
        input.setTorque(input.getTorque() - moved);
        markSideActive(inputSide);
    }

    private boolean hasTorqueConnection(Direction side) {
        if (level == null) {
            return false;
        }
        BlockEntity neighbor = level.getBlockEntity(worldPosition.relative(side));
        if (!(neighbor instanceof TorqueAccess access)) {
            return false;
        }
        Direction neighborSide = side.getOpposite();
        return access.canInputTorque(neighborSide) || access.canOutputTorque(neighborSide);
    }

    @Override
    public double getMaxTorque(@Nullable Direction side) {
        if (getKind() == TorqueTransportKind.SHAFT) {
            return singleCell.getMaxTorque();
        }
        return side == null ? 0.0D : sidedCells[side.ordinal()].getMaxTorque();
    }

    @Override
    public double getTorqueStored(@Nullable Direction side) {
        if (getKind() == TorqueTransportKind.SHAFT) {
            return singleCell.getTorque();
        }
        return side == null ? 0.0D : sidedCells[side.ordinal()].getTorque();
    }

    @Override
    public double addTorque(@Nullable Direction side, double amount) {
        if (getKind() == TorqueTransportKind.SHAFT) {
            return canInputTorque(side) ? singleCell.addTorque(amount) : 0.0D;
        }
        if (side == null) {
            return 0.0D;
        }
        double accepted = sidedCells[side.ordinal()].addTorque(amount);
        if (accepted > 0.0D) {
            markSideActive(side);
        }
        return accepted;
    }

    @Override
    public double drainTorque(@Nullable Direction side, double amount) {
        if (getKind() == TorqueTransportKind.SHAFT) {
            return side != null && canOutputTorque(side) ? singleCell.drainTorque(amount) : 0.0D;
        }
        if (side == null) {
            return 0.0D;
        }
        double drained = sidedCells[side.ordinal()].drainTorque(amount);
        if (drained > 0.0D) {
            markSideActive(side);
        }
        return drained;
    }

    private void markSideActive(Direction direction) {
        sideActiveTicks[direction.ordinal()] = SIDE_ACTIVE_TICKS;
        updateVisualActiveSides(visualActiveSides | (1 << direction.ordinal()));
    }

    private void updateVisualActiveSides(int activeSides) {
        if (visualActiveSides == activeSides) {
            return;
        }
        visualActiveSides = activeSides;
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public double getMaxTorqueOutput(Direction side) {
        if (getKind() == TorqueTransportKind.SHAFT) {
            return canOutputTorque(side) ? singleCell.getMaxTickOutput() : 0.0D;
        }
        return sidedCells[side.ordinal()].getMaxTickOutput();
    }

    @Override
    public double getMaxTorqueInput(@Nullable Direction side) {
        if (getKind() == TorqueTransportKind.SHAFT) {
            return canInputTorque(side) ? singleCell.getMaxTickInput() : 0.0D;
        }
        return side == null ? 0.0D : sidedCells[side.ordinal()].getMaxTickInput();
    }

    @Override
    public boolean canOutputTorque(Direction side) {
        TorqueTransportKind kind = getKind();
        if (kind == TorqueTransportKind.DISTRIBUTOR) {
            return side != getFacing().getOpposite() && isConnected(side);
        }
        return side == getFacing() && isConnected(side);
    }

    @Override
    public boolean canInputTorque(@Nullable Direction side) {
        if (side == null) {
            return false;
        }
        TorqueTransportKind kind = getKind();
        if (kind == TorqueTransportKind.SHAFT || kind == TorqueTransportKind.DISTRIBUTOR) {
            return side == getFacing().getOpposite() && isConnected(side);
        }
        return side != getFacing() && isConnected(side);
    }

    private double getTotalTorque() {
        if (getKind() == TorqueTransportKind.SHAFT) {
            return singleCell.getTorque();
        }
        double total = 0.0D;
        for (Direction direction : Direction.values()) {
            if (canInputTorque(direction) || canOutputTorque(direction)) {
                total += sidedCells[direction.ordinal()].getTorque();
            }
        }
        return total;
    }

    private Direction getFacing() {
        return getBlockState().hasProperty(TorqueTransportBlock.FACING) ? getBlockState().getValue(TorqueTransportBlock.FACING) : Direction.NORTH;
    }

    private TorqueTransportKind getKind() {
        if (getBlockState().getBlock() instanceof TorqueTransportBlock block) {
            return block.getKind();
        }
        return TorqueTransportKind.SHAFT;
    }

    private boolean isConnected(Direction direction) {
        if (getBlockState().getBlock() instanceof TorqueTransportBlock block) {
            return block.isConnected(getBlockState(), direction);
        }
        return true;
    }

    private static TorqueTier getTierFromState(BlockState state) {
        if (state.getBlock() instanceof TorqueTransportBlock block) {
            return block.getTier();
        }
        return TorqueTier.LIGHT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble(SINGLE_TORQUE_TAG, singleCell.getTorque());
        tag.putFloat(VISUAL_SPEED_TAG, visualSpeed);
        tag.putInt(ACTIVE_SIDES_TAG, visualActiveSides);
        ListTag list = new ListTag();
        for (Direction direction : Direction.values()) {
            CompoundTag sideTag = new CompoundTag();
            sideTag.putString(SIDE_TAG, direction.getSerializedName());
            sideTag.putDouble(TORQUE_TAG, sidedCells[direction.ordinal()].getTorque());
            list.add(sideTag);
        }
        tag.put(SIDED_TORQUE_TAG, list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        singleCell.setTorque(tag.getDouble(SINGLE_TORQUE_TAG));
        visualSpeed = tag.getFloat(VISUAL_SPEED_TAG);
        visualActiveSides = tag.getInt(ACTIVE_SIDES_TAG);
        if (tag.contains(SIDED_TORQUE_TAG)) {
            ListTag list = tag.getList(SIDED_TORQUE_TAG, CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag sideTag = list.getCompound(i);
                Direction direction = Direction.byName(sideTag.getString(SIDE_TAG));
                if (direction != null) {
                    sidedCells[direction.ordinal()].setTorque(sideTag.getDouble(TORQUE_TAG));
                }
            }
        }
        previousTotal = getTotalTorque();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            load(tag);
        }
    }
}
