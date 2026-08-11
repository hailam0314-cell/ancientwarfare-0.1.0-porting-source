package net.shadowmage.ancientwarfare.core.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.shadowmage.ancientwarfare.core.block.FlywheelStorageBlock;
import net.shadowmage.ancientwarfare.core.common.torque.TorqueTier;
import net.shadowmage.ancientwarfare.core.init.AWCoreBlockEntities;

public class FlywheelStorageBlockEntity extends BlockEntity {
    private static final String STORED_TORQUE_TAG = "StoredTorque";
    private double storedTorque;

    public FlywheelStorageBlockEntity(BlockPos pos, BlockState state) {
        super(AWCoreBlockEntities.FLYWHEEL_STORAGE.get(), pos, state);
    }

    public TorqueTier getTier() {
        if (getBlockState().getBlock() instanceof FlywheelStorageBlock block) {
            return block.getTier();
        }
        return TorqueTier.LIGHT;
    }

    public double getStoredTorque() {
        return storedTorque;
    }

    public void setStoredTorque(double storedTorque) {
        this.storedTorque = Math.max(0.0D, storedTorque);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble(STORED_TORQUE_TAG, storedTorque);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        storedTorque = Math.max(0.0D, tag.getDouble(STORED_TORQUE_TAG));
    }
}
