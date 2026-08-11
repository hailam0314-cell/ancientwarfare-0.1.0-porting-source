package net.shadowmage.ancientwarfare.core.common.torque;

public record TorqueStats(double stored, double input, double output, double loss) {
    public static final TorqueStats EMPTY = new TorqueStats(0.0D, 0.0D, 0.0D, 0.0D);

    public TorqueStats {
        stored = finiteNonNegative(stored);
        input = finiteNonNegative(input);
        output = finiteNonNegative(output);
        loss = finiteNonNegative(loss);
    }

    public TorqueStats withStored(double stored) {
        return new TorqueStats(stored, input, output, loss);
    }

    public TorqueStats addInput(double amount) {
        return new TorqueStats(stored, input + finiteNonNegative(amount), output, loss);
    }

    public TorqueStats addOutput(double amount) {
        return new TorqueStats(stored, input, output + finiteNonNegative(amount), loss);
    }

    public TorqueStats addLoss(double amount) {
        return new TorqueStats(stored, input, output, loss + finiteNonNegative(amount));
    }

    private static double finiteNonNegative(double value) {
        if (!Double.isFinite(value) || value < 0.0D) {
            return 0.0D;
        }
        return value;
    }
}
