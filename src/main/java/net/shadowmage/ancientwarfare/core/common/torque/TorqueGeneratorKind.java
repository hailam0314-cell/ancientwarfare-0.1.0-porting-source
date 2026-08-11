package net.shadowmage.ancientwarfare.core.common.torque;

public enum TorqueGeneratorKind {
    STIRLING("stirling_generator"),
    WATERWHEEL("waterwheel_generator"),
    WINDMILL("windmill_generator");

    private final String serializedName;

    TorqueGeneratorKind(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }
}
