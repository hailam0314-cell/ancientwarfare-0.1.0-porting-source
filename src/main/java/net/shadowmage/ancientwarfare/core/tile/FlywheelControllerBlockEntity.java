package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.FlywheelControllerBlock;
import net.shadowmage.ancientwarfare.core.block.FlywheelStorageBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueCell;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueStats;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;

public class FlywheelControllerBlockEntity extends BlockEntity implements TorqueAccess, GeoBlockEntity {
    private static final String INPUT_TORQUE_TAG = "InputTorque";
    private static final String OUTPUT_TORQUE_TAG = "OutputTorque";
    private static final String VISUAL_ACTIVE_TAG = "VisualActive";
    private static final int MAX_HEIGHT = 21;

    private final TorqueCell inputCell;
    private final TorqueCell outputCell;
    private TorqueStats stats = TorqueStats.EMPTY;
    private double storageStored;
    private double storageCapacity;
    private boolean visualActive;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public FlywheelControllerBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.FLYWHEEL_CONTROLLER.get(), pos, state);
        TorqueTier tier = getTierFromState(state);
        double transferLimit = tier.getTransferLimit();
        inputCell = new TorqueCell(transferLimit, transferLimit, transferLimit, tier.getEfficiency());
        outputCell = new TorqueCell(transferLimit, transferLimit, transferLimit, tier.getEfficiency());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FlywheelControllerBlockEntity blockEntity) {
        blockEntity.tickServer();
    }

    public TorqueStats getStats() {
        return stats.withStored(getTorqueStored(null));
    }

    public double getStorageStored() {
        return storageStored;
    }

    public double getStorageCapacity() {
        return storageCapacity;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "flywheel_rotation", 0, state ->
                visualActive
                        ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.flywheel_controller.spin"))
                        : PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    private void tickServer() {
        FlywheelStorageView storage = findStorage();
        double beforeInput = inputCell.getTorque();
        double beforeOutput = outputCell.getTorque();
        double loss = 0.0D;
        balancePower(storage);
        double output = level != null && level.hasNeighborSignal(worldPosition) ? 0.0D : transferPowerTo(getFacing());
        double input = Math.max(0.0D, inputCell.getTorque() + outputCell.getTorque() - beforeInput - beforeOutput);
        storageStored = storage == null ? 0.0D : storage.getStored();
        storageCapacity = storage == null ? 0.0D : storage.capacity();
        stats = new TorqueStats(getTorqueStored(null), input, output, loss);
        boolean nextVisualActive = beforeInput > 0.0D || output > 0.0D;
        if (visualActive != nextVisualActive) {
            visualActive = nextVisualActive;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        if (input > 0.0D || output > 0.0D || loss > 0.0D) {
            setChanged();
        }
    }

    private void balancePower(@Nullable FlywheelStorageView storage) {
        double input = inputCell.getTorque();
        double output = outputCell.getTorque();
        double addOutput = Math.min(input, outputCell.getMaxTorque() - output);
        input -= addOutput;
        output += addOutput;
        if (storage != null) {
            double fromStorage = Math.min(storage.getStored(), outputCell.getMaxTorque() - output);
            if (fromStorage > 0.0D) {
                storage.setStored(storage.getStored() - fromStorage);
                output += fromStorage;
            }
            double toStorage = Math.min(input, storage.capacity() - storage.getStored());
            if (toStorage > 0.0D) {
                input -= toStorage;
                storage.setStored(storage.getStored() + toStorage);
            }
        }
        inputCell.setTorque(input);
        outputCell.setTorque(output);
    }

    @Nullable
    private FlywheelStorageView findStorage() {
        if (level == null) {
            return null;
        }
        BlockPos topCenter = worldPosition.below();
        TorqueTier tier = getTier();
        if (!isStorage(topCenter, tier)) {
            return null;
        }
        int size = isFullLayer(topCenter, tier, 3) ? 3 : 1;
        int height = 0;
        for (int i = 0; i < MAX_HEIGHT; i++) {
            BlockPos layerCenter = topCenter.below(i);
            if (!isFullLayer(layerCenter, tier, size)) {
                break;
            }
            height++;
        }
        if (height <= 0) {
            return null;
        }
        BlockPos controlPos = topCenter.below(height - 1);
        if (!(level.getBlockEntity(controlPos) instanceof FlywheelStorageBlockEntity storage)) {
            return null;
        }
        return new FlywheelStorageView(storage, tier, size, height);
    }

    private boolean isFullLayer(BlockPos center, TorqueTier tier, int size) {
        if (level == null) {
            return false;
        }
        int radius = size == 3 ? 1 : 0;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (!isStorage(center.offset(x, 0, z), tier)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isStorage(BlockPos pos, TorqueTier tier) {
        return level != null
                && level.getBlockState(pos).getBlock() instanceof FlywheelStorageBlock block
                && block.getTier() == tier;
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

    @Override
    public double getMaxTorque(@Nullable Direction side) {
        TorqueCell cell = getCell(side);
        return cell == null ? 0.0D : cell.getMaxTorque();
    }

    @Override
    public double getTorqueStored(@Nullable Direction side) {
        if (side == null) {
            return inputCell.getTorque() + outputCell.getTorque() + storageStored;
        }
        TorqueCell cell = getCell(side);
        return cell == null ? 0.0D : cell.getTorque();
    }

    @Override
    public double addTorque(@Nullable Direction side, double amount) {
        TorqueCell cell = getCell(side);
        return cell == inputCell ? cell.addTorque(amount) : 0.0D;
    }

    @Override
    public double drainTorque(@Nullable Direction side, double amount) {
        TorqueCell cell = getCell(side);
        return cell == outputCell ? cell.drainTorque(amount) : 0.0D;
    }

    @Override
    public double getMaxTorqueOutput(Direction side) {
        return canOutputTorque(side) ? outputCell.getMaxTickOutput() : 0.0D;
    }

    @Override
    public double getMaxTorqueInput(@Nullable Direction side) {
        return canInputTorque(side) ? inputCell.getMaxTickInput() : 0.0D;
    }

    @Override
    public boolean canOutputTorque(Direction side) {
        return side == getFacing();
    }

    @Override
    public boolean canInputTorque(@Nullable Direction side) {
        return side != null && side == getFacing().getOpposite();
    }

    @Nullable
    private TorqueCell getCell(@Nullable Direction side) {
        if (side == getFacing()) {
            return outputCell;
        }
        if (side == getFacing().getOpposite()) {
            return inputCell;
        }
        return null;
    }

    private Direction getFacing() {
        return getBlockState().hasProperty(FlywheelControllerBlock.FACING) ? getBlockState().getValue(FlywheelControllerBlock.FACING) : Direction.NORTH;
    }

    private TorqueTier getTier() {
        return getTierFromState(getBlockState());
    }

    private static TorqueTier getTierFromState(BlockState state) {
        if (state.getBlock() instanceof FlywheelControllerBlock block) {
            return block.getTier();
        }
        return TorqueTier.LIGHT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble(INPUT_TORQUE_TAG, inputCell.getTorque());
        tag.putDouble(OUTPUT_TORQUE_TAG, outputCell.getTorque());
        tag.putBoolean(VISUAL_ACTIVE_TAG, visualActive);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inputCell.setTorque(tag.getDouble(INPUT_TORQUE_TAG));
        outputCell.setTorque(tag.getDouble(OUTPUT_TORQUE_TAG));
        visualActive = tag.getBoolean(VISUAL_ACTIVE_TAG);
    }

    private record FlywheelStorageView(FlywheelStorageBlockEntity storage, TorqueTier tier, int size, int height) {
        double capacity() {
            return size * size * height * tier.getStoragePerBlock();
        }

        double getStored() {
            return Math.min(storage.getStoredTorque(), capacity());
        }

        void setStored(double value) {
            storage.setStoredTorque(Math.min(value, capacity()));
        }

    }
}
