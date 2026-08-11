package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.HandCrankedGeneratorBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueCell;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueStats;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;

import javax.annotation.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class HandCrankedGeneratorBlockEntity extends BlockEntity implements TorqueAccess, GeoBlockEntity {
    private static final String INPUT_TORQUE_TAG = "InputTorque";
    private static final String OUTPUT_TORQUE_TAG = "OutputTorque";
    private static final String CRANK_ACTIVE_TICKS_TAG = "CrankActiveTicks";
    private static final int LOGIC_INTERVAL_TICKS = 1;
    private static final double PLAYER_CRANK_TORQUE = 100.0D;
    private static final double BALANCE_PER_TICK = 5.0D;
    private static final int CRANK_ACTIVE_TICKS = 18;

    private final TorqueCell inputCell = new TorqueCell(100.0D, 0.0D, 100.0D, TorqueTier.LIGHT.getEfficiency());
    private final TorqueCell outputCell = new TorqueCell(0.0D, 100.0D, 100.0D, TorqueTier.LIGHT.getEfficiency());
    private double previousOutputTorque;
    private int crankActiveTicks;
    private int logicCooldown;
    private TorqueStats stats = TorqueStats.EMPTY;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public HandCrankedGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.HAND_CRANKED_GENERATOR.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HandCrankedGeneratorBlockEntity blockEntity) {
        blockEntity.tickServer();
    }

    public double crankByPlayer() {
        if (level == null || level.isClientSide) {
            return 0.0D;
        }
        double accepted = inputCell.addTorque(PLAYER_CRANK_TORQUE);
        if (accepted > 0.0D) {
            crankActiveTicks = CRANK_ACTIVE_TICKS;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return accepted;
    }

    public TorqueStats getStats() {
        return stats.withStored(getTorqueStored(null));
    }

    public int getCrankActiveTicks() {
        return crankActiveTicks;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    private void tickServer() {
        boolean wasCranking = crankActiveTicks > 0;
        if (crankActiveTicks > 0) {
            crankActiveTicks--;
        }
        if (logicCooldown++ < LOGIC_INTERVAL_TICKS - 1) {
            return;
        }
        logicCooldown = 0;
        double inputBefore = outputCell.getTorque();
        balancePower();
        double generated = Math.max(0.0D, outputCell.getTorque() - inputBefore);
        double output = transferPowerTo(getFacing());
        double loss = 0.0D;
        stats = new TorqueStats(getTorqueStored(null), generated, output, loss);
        previousOutputTorque = outputCell.getTorque();
        if (generated > 0.0D || output > 0.0D || loss > 0.0D || previousOutputTorque != outputCell.getTorque()) {
            setChanged();
        }
        if (wasCranking && crankActiveTicks <= 0 && level != null) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private void balancePower() {
        double transfer = Math.min(BALANCE_PER_TICK, outputCell.getMaxTorque() - outputCell.getTorque());
        transfer = Math.min(transfer, inputCell.getTorque());
        if (transfer <= 0.0D) {
            return;
        }
        inputCell.setTorque(inputCell.getTorque() - transfer);
        outputCell.setTorque(outputCell.getTorque() + transfer);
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
        return inputCell.getMaxTorque() + outputCell.getMaxTorque();
    }

    @Override
    public double getTorqueStored(@Nullable Direction side) {
        return inputCell.getTorque() + outputCell.getTorque();
    }

    @Override
    public double addTorque(@Nullable Direction side, double amount) {
        return 0.0D;
    }

    @Override
    public double drainTorque(@Nullable Direction side, double amount) {
        return side != null && canOutputTorque(side) ? outputCell.drainTorque(amount) : 0.0D;
    }

    @Override
    public double getMaxTorqueOutput(Direction side) {
        return canOutputTorque(side) ? outputCell.getMaxTickOutput() : 0.0D;
    }

    @Override
    public double getMaxTorqueInput(@Nullable Direction side) {
        return 0.0D;
    }

    @Override
    public boolean canOutputTorque(Direction side) {
        return side == getFacing();
    }

    @Override
    public boolean canInputTorque(@Nullable Direction side) {
        return false;
    }

    private Direction getFacing() {
        return getBlockState().hasProperty(HandCrankedGeneratorBlock.FACING) ? getBlockState().getValue(HandCrankedGeneratorBlock.FACING) : Direction.NORTH;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble(INPUT_TORQUE_TAG, inputCell.getTorque());
        tag.putDouble(OUTPUT_TORQUE_TAG, outputCell.getTorque());
        tag.putInt(CRANK_ACTIVE_TICKS_TAG, crankActiveTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inputCell.setTorque(tag.getDouble(INPUT_TORQUE_TAG));
        outputCell.setTorque(tag.getDouble(OUTPUT_TORQUE_TAG));
        crankActiveTicks = tag.getInt(CRANK_ACTIVE_TICKS_TAG);
        previousOutputTorque = outputCell.getTorque();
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
