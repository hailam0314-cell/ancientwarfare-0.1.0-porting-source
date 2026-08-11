package net.shadowmage.ancientwarfare.core.common.torque;

public enum TorqueTier {
    LIGHT("light", 1_000.0D, 100_000.0D, 1.0D),
    MEDIUM("medium", 2_000.0D, 200_000.0D, 1.0D),
    HEAVY("heavy", 5_000.0D, 500_000.0D, 1.0D);

    private final String id;
    private final double transferLimit;
    private final double storagePerBlock;
    private final double efficiency;

    TorqueTier(String id, double transferLimit, double storagePerBlock, double efficiency) {
        this.id = id;
        this.transferLimit = transferLimit;
        this.storagePerBlock = storagePerBlock;
        this.efficiency = efficiency;
    }

    public String getId() {
        return id;
    }

    public double getTransferLimit() {
        return transferLimit;
    }

    public double getStoragePerBlock() {
        return storagePerBlock;
    }

    public double getEfficiency() {
        return efficiency;
    }

    public TorqueCell createCell() {
        return new TorqueCell(transferLimit, transferLimit, storagePerBlock, efficiency);
    }
}
