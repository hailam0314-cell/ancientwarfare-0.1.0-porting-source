package net.shadowmage.ancientwarfare.core.common.torque;

import net.minecraft.core.Direction;

import javax.annotation.Nullable;

public interface TorqueAccess {
    double getMaxTorque(@Nullable Direction side);

    double getTorqueStored(@Nullable Direction side);

    double addTorque(@Nullable Direction side, double amount);

    double drainTorque(@Nullable Direction side, double amount);

    double getMaxTorqueOutput(Direction side);

    double getMaxTorqueInput(@Nullable Direction side);

    boolean canOutputTorque(Direction side);

    boolean canInputTorque(@Nullable Direction side);

    default boolean useOutputRotation(@Nullable Direction side) {
        return false;
    }

    default float getClientOutputRotation(Direction side, float delta) {
        return 0.0F;
    }
}
