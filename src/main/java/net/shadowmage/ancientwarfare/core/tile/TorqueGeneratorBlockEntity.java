package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import net.shadowmage.ancientwarfare.core.block.TorqueGeneratorBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueAccess;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueCell;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueGeneratorKind;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueStats;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class TorqueGeneratorBlockEntity extends BlockEntity implements TorqueAccess, GeoBlockEntity {
    private static final String TORQUE_TAG = "Torque";
    private static final String BURN_TIME_TAG = "BurnTime";
    private static final String BURN_TIME_BASE_TAG = "BurnTimeBase";
    private static final String FUEL_TAG = "Fuel";
    private static final String VALID_SETUP_TAG = "ValidSetup";
    private static final String BLADE_COUNT_TAG = "BladeCount";
    private static final String WINDMILL_CENTER_TAG = "WindmillCenter";
    private static final String WINDMILL_PLANE_TAG = "WindmillPlane";
    private static final int LOGIC_INTERVAL_TICKS = 1;
    private static final double STIRLING_OUTPUT = 1_000.0D;
    private static final double WATERWHEEL_OUTPUT = 10.0D;
    private static final double WINDMILL_SMALL_OUTPUT = 20.0D;
    private static final double WINDMILL_MEDIUM_OUTPUT = 30.0D;
    private static final double WINDMILL_LARGE_OUTPUT = 40.0D;

    private final TorqueCell torqueCell;
    private ItemStack fuel = ItemStack.EMPTY;
    private int burnTime;
    private int burnTimeBase;
    private int validationCooldown;
    private boolean validSetup;
    private int bladeCount;
    @Nullable private BlockPos windmillCenter;
    private Direction windmillPlane = Direction.EAST;
    private int tickCount;
    private int logicCooldown;
    private TorqueStats stats = TorqueStats.EMPTY;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public TorqueGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.TORQUE_GENERATOR.get(), pos, state);
        boolean windmill = getKind() == TorqueGeneratorKind.WINDMILL;
        double outputLimit = windmill ? WINDMILL_LARGE_OUTPUT * 4.0D
                : getKind() == TorqueGeneratorKind.WATERWHEEL ? WATERWHEEL_OUTPUT : STIRLING_OUTPUT;
        torqueCell = new TorqueCell(0.0D, outputLimit,
                outputLimit,
                windmill ? 1.0D : TorqueTier.LIGHT.getEfficiency());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TorqueGeneratorBlockEntity blockEntity) {
        blockEntity.tickServer();
    }

    public boolean tryInsertFuel(Player player, InteractionHand hand, ItemStack held) {
        if (held.isEmpty() || getFuelBurnTime(held) <= 0 || !fuel.isEmpty()) {
            return false;
        }
        ItemStack inserted = held.copyWithCount(1);
        fuel = inserted;
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        tryStartBurning();
        setChanged();
        return true;
    }

    public TorqueStats getStats() {
        return stats.withStored(getTorqueStored(null));
    }

    public String getStatusTranslationKey() {
        return switch (getKind()) {
            case WATERWHEEL -> "guistrings.automation.torque.waterwheel_status";
            case WINDMILL -> "guistrings.automation.torque.windmill_status";
            case STIRLING -> "guistrings.automation.torque.stirling_status";
        };
    }

    public String getStatusDetail() {
        if (getKind() == TorqueGeneratorKind.WATERWHEEL) {
            return (validSetup ? "valid" : "invalid") + " seconds=" + tickCount;
        }
        if (getKind() == TorqueGeneratorKind.WINDMILL) {
            return "blades=" + bladeCount + " " + (validSetup ? "valid" : "invalid") + " seconds=" + tickCount;
        }
        if (burnTimeBase <= 0) {
            return (fuel.isEmpty() ? "no fuel" : "ready") + " seconds=" + tickCount;
        }
        return burnTime + "/" + burnTimeBase + " fuelTicks, seconds=" + tickCount;
    }

    @Override
    public AABB getRenderBoundingBox() {
        if (getKind() == TorqueGeneratorKind.WINDMILL) {
            int radius = Math.max(2, bladeCount + 2);
            return new AABB(worldPosition.offset(-radius, -radius, -radius),
                    worldPosition.offset(radius + 1, radius + 1, radius + 1));
        }
        if (getKind() == TorqueGeneratorKind.WATERWHEEL) {
            return new AABB(worldPosition.offset(-3, -3, -3), worldPosition.offset(4, 4, 4));
        }
        return super.getRenderBoundingBox();
    }

    private void tickServer() {
        if (getKind() == TorqueGeneratorKind.STIRLING) {
            tickStirlingPerTick();
            double output = transferPowerTo(getFacing()) + transferPowerTo(getFacing().getOpposite());
            stats = new TorqueStats(getTorqueStored(null), burnTime > 0 ? STIRLING_OUTPUT : 0.0D, output, 0.0D);
            return;
        }
        if (logicCooldown++ < LOGIC_INTERVAL_TICKS - 1) {
            return;
        }
        logicCooldown = 0;
        tickCount++;
        if (getKind() == TorqueGeneratorKind.WINDMILL) {
            double before = torqueCell.getTorque();
            tickWindmill();
            double generated = Math.max(0.0D, torqueCell.getTorque() - before);
            double output = transferPowerTo(getFacing()) + transferPowerTo(getFacing().getOpposite());
            // Windmills have no internal loss, but can still output into the
            // ordinary torque network when a compatible component is attached.
            stats = new TorqueStats(getTorqueStored(null), generated, output, 0.0D);
            setChanged();
            return;
        }
        double before = torqueCell.getTorque();
        switch (getKind()) {
            case WATERWHEEL -> tickWaterwheel();
            case STIRLING -> { }
        }
        double generated = Math.max(0.0D, torqueCell.getTorque() - before);
        double output = transferPowerTo(getFacing()) + transferPowerTo(getFacing().getOpposite());
        double loss = 0.0D;
        stats = new TorqueStats(getTorqueStored(null), generated, output, loss);
        if (generated > 0.0D || output > 0.0D || loss > 0.0D) {
            setChanged();
        }
    }

    private void tickStirlingPerTick() {
        if (burnTime <= 0) {
            tryStartBurning();
        }
        if (burnTime > 0) {
            if (torqueCell.getTorque() < torqueCell.getMaxTorque()) {
                generateTorque(STIRLING_OUTPUT);
            }
            burnTime--;
        }
    }

    private boolean tryStartBurning() {
        int ticks = getFuelBurnTime(fuel);
        if (ticks <= 0) {
            return false;
        }
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            fuel = ItemStack.EMPTY;
        }
        burnTime = ticks;
        burnTimeBase = ticks;
        return true;
    }

    private void tickWaterwheel() {
        validSetup = validateWaterwheel();
        if (validSetup && torqueCell.getTorque() < torqueCell.getMaxTorque()) {
            generateTorque(WATERWHEEL_OUTPUT);
        }
    }

    private void generateTorque(double amount) {
        torqueCell.setTorque(Math.min(torqueCell.getMaxTorque(), torqueCell.getTorque() + amount));
    }

    private void tickWindmill() {
        validSetup = windmillCenter != null && (bladeCount == 3 || bladeCount == 5 || bladeCount == 7);
        if (validSetup && torqueCell.getTorque() < torqueCell.getMaxTorque()) {
            generateTorque(getWindmillOutput());
        }
    }

    private double getWindmillOutput() {
        double base = switch (bladeCount) {
            case 3 -> WINDMILL_SMALL_OUTPUT;
            case 5 -> WINDMILL_MEDIUM_OUTPUT;
            case 7 -> WINDMILL_LARGE_OUTPUT;
            default -> 0.0D;
        };
        if (level == null || base <= 0.0D) return base;
        int y = worldPosition.getY();
        double heightMultiplier = y <= 100 ? 1.0D
                : y <= 150 ? 1.5D
                : y <= 200 ? 2.0D
                : y <= 250 ? 3.0D
                : 4.0D;
        return base * heightMultiplier;
    }

    public int countWindmillBladesForRender() {
        return validSetup ? bladeCount : 0;
    }

    public boolean hasValidWindmillStructureForRender() {
        return validSetup && windmillCenter != null;
    }

    public boolean isValidSetup() {
        return validSetup;
    }

    public WindmillBladeBlockEntity.ToggleResult toggleWindmillAssembly() {
        if (level == null || getKind() != TorqueGeneratorKind.WINDMILL) {
            return WindmillBladeBlockEntity.ToggleResult.INVALID;
        }
        if (validSetup && windmillCenter != null) {
            restoreWindmillBlades();
            validSetup = false;
            bladeCount = 0;
            windmillCenter = null;
            torqueCell.setTorque(0.0D);
            syncWindmillState();
            return WindmillBladeBlockEntity.ToggleResult.STOPPED;
        }

        Direction preferredPlane = getFacing().getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        Direction facing = getFacing();
        for (Direction side : new Direction[]{facing.getOpposite(), facing}) {
            WindmillBladeBlockEntity.StructureInfo structure = WindmillBladeBlockEntity.findStructureForGenerator(
                    level, worldPosition.relative(side), preferredPlane);
            if (structure == null) continue;
            for (BlockPos bladePos : structure.positions()) {
                level.setBlock(bladePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE);
            }
            windmillCenter = structure.center();
            windmillPlane = structure.horizontal();
            bladeCount = structure.size();
            validSetup = true;
            syncWindmillState();
            return WindmillBladeBlockEntity.ToggleResult.STARTED;
        }
        return WindmillBladeBlockEntity.ToggleResult.INVALID;
    }

    private void restoreWindmillBlades() {
        if (level == null || windmillCenter == null || bladeCount <= 0) return;
        int radius = (bladeCount - 1) / 2;
        Direction bladeFacing = getFacing().getOpposite();
        for (int h = -radius; h <= radius; h++) {
            for (int v = -radius; v <= radius; v++) {
                BlockPos pos = windmillCenter.relative(windmillPlane, h).above(v);
                level.setBlock(pos, net.shadowmage.ancientwarfare.core.init.AWCoreBlocks.WINDMILL_BLADE.get()
                        .defaultBlockState().setValue(net.shadowmage.ancientwarfare.core.block.WindmillBladeBlock.FACING, bladeFacing),
                        Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE);
            }
        }
    }

    private void syncWindmillState() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public boolean hasValidWaterwheelStructureForRender() {
        return getKind() == TorqueGeneratorKind.WATERWHEEL && validateWaterwheel();
    }

    private boolean validateWaterwheel() {
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-2, -2, -2), worldPosition.offset(2, 2, 2))) {
            if (isWater(pos)) {
                return true;
            }
        }
        Direction forward = getFacing().getOpposite();
        BlockPos inner = worldPosition.relative(forward);
        if (!isAir(inner) || !isAir(inner.above())) {
            return false;
        }
        Direction rightDirection = forward.getClockWise();
        Direction leftDirection = forward.getCounterClockWise();
        BlockPos left = inner.relative(leftDirection);
        BlockPos right = inner.relative(rightDirection);
        boolean leftDownFlow = isWater(left) && isWater(left.below());
        boolean rightDownFlow = isWater(right) && isWater(right.below());
        if (leftDownFlow && isAir(right) && isAir(right.above())) {
            return true;
        }
        if (rightDownFlow && isAir(left) && isAir(left.above())) {
            return true;
        }
        return isWater(left.below()) && isWater(right.below()) && isWater(inner.below());
    }

    private boolean isAir(BlockPos pos) {
        return level != null && level.getBlockState(pos).isAir();
    }

    private boolean isWater(BlockPos pos) {
        if (level == null) {
            return false;
        }
        FluidState fluid = level.getFluidState(pos);
        return fluid.is(Fluids.WATER) || level.getBlockState(pos).is(Blocks.WATER);
    }

    private int getFuelBurnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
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
        return torqueCell.getMaxTorque();
    }

    @Override
    public double getTorqueStored(@Nullable Direction side) {
        return torqueCell.getTorque();
    }

    @Override
    public double addTorque(@Nullable Direction side, double amount) {
        return 0.0D;
    }

    @Override
    public double drainTorque(@Nullable Direction side, double amount) {
        return side != null && canOutputTorque(side)
                ? torqueCell.drainTorque(amount) : 0.0D;
    }

    @Override
    public double getMaxTorqueOutput(Direction side) {
        return canOutputTorque(side)
                ? torqueCell.getMaxTickOutput() : 0.0D;
    }

    @Override
    public double getMaxTorqueInput(@Nullable Direction side) {
        return 0.0D;
    }

    @Override
    public boolean canOutputTorque(Direction side) {
        return side == getFacing() || side == getFacing().getOpposite();
    }

    @Override
    public boolean canInputTorque(@Nullable Direction side) {
        return false;
    }

    private Direction getFacing() {
        return getBlockState().hasProperty(TorqueGeneratorBlock.FACING) ? getBlockState().getValue(TorqueGeneratorBlock.FACING) : Direction.NORTH;
    }

    private TorqueGeneratorKind getKind() {
        if (getBlockState().getBlock() instanceof TorqueGeneratorBlock block) {
            return block.getKind();
        }
        return TorqueGeneratorKind.STIRLING;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble(TORQUE_TAG, torqueCell.getTorque());
        tag.putInt(BURN_TIME_TAG, burnTime);
        tag.putInt(BURN_TIME_BASE_TAG, burnTimeBase);
        tag.putBoolean(VALID_SETUP_TAG, validSetup);
        tag.putInt(BLADE_COUNT_TAG, bladeCount);
        if (windmillCenter != null) tag.putLong(WINDMILL_CENTER_TAG, windmillCenter.asLong());
        tag.putByte(WINDMILL_PLANE_TAG, (byte) windmillPlane.get2DDataValue());
        if (!fuel.isEmpty()) {
            tag.put(FUEL_TAG, fuel.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        torqueCell.setTorque(tag.getDouble(TORQUE_TAG));
        burnTime = tag.getInt(BURN_TIME_TAG);
        burnTimeBase = tag.getInt(BURN_TIME_BASE_TAG);
        validSetup = tag.getBoolean(VALID_SETUP_TAG);
        bladeCount = tag.getInt(BLADE_COUNT_TAG);
        windmillCenter = tag.contains(WINDMILL_CENTER_TAG) ? BlockPos.of(tag.getLong(WINDMILL_CENTER_TAG)) : null;
        if (tag.contains(WINDMILL_PLANE_TAG)) windmillPlane = Direction.from2DDataValue(tag.getByte(WINDMILL_PLANE_TAG));
        fuel = tag.contains(FUEL_TAG) ? ItemStack.of(tag.getCompound(FUEL_TAG)) : ItemStack.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
