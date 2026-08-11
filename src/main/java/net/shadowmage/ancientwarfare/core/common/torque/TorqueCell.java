package net.shadowmage.ancientwarfare.core.common.torque;

public class TorqueCell {
    private final double maxInput;
    private final double maxOutput;
    private final double maxTorque;
    private final double efficiency;
    private double torque;

    public TorqueCell(double maxInput, double maxOutput, double maxTorque, double efficiency) {
        this.maxInput = requireFiniteNonNegative(maxInput, "maxInput");
        this.maxOutput = requireFiniteNonNegative(maxOutput, "maxOutput");
        this.maxTorque = requireFiniteNonNegative(maxTorque, "maxTorque");
        this.efficiency = requireFiniteNonNegative(efficiency, "efficiency");
    }

    public double getMaxInput() {
        return maxInput;
    }

    public double getMaxOutput() {
        return maxOutput;
    }

    public double getMaxTorque() {
        return maxTorque;
    }

    public double getEfficiency() {
        return efficiency;
    }

    public double getTorque() {
        return torque;
    }

    public void setTorque(double torque) {
        this.torque = clampToCapacity(torque);
    }

    public double addTorque(double amount) {
        double accepted = Math.min(getMaxTickInput(), requireFiniteNonNegative(amount, "amount"));
        torque += accepted;
        return accepted;
    }

    public double drainTorque(double amount) {
        double drained = Math.min(getMaxTickOutput(), requireFiniteNonNegative(amount, "amount"));
        torque -= drained;
        return drained;
    }

    public double getMaxTickInput() {
        return Math.min(maxInput, Math.max(0.0D, maxTorque - torque));
    }

    public double getMaxTickOutput() {
        return Math.min(maxOutput, torque);
    }

    public double getPercentFull() {
        return maxTorque > 0.0D ? torque / maxTorque : 0.0D;
    }

    private double clampToCapacity(double value) {
        return Math.max(0.0D, Math.min(maxTorque, requireFiniteNonNegative(value, "torque")));
    }

    private static double requireFiniteNonNegative(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0D) {
            throw new IllegalArgumentException(name + " must be finite and non-negative");
        }
        return value;
    }
}
