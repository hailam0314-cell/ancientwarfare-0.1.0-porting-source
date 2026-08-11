package net.shadowmage.ancientwarfare.core.item;

public enum CannonAmmoType {
    IRON_5("ammo_iron_shot_5", 5, Kind.IRON, 10.0F, 0, false),
    IRON_10("ammo_iron_shot_10", 10, Kind.IRON, 15.0F, 0, false),
    IRON_15("ammo_iron_shot_15", 15, Kind.IRON, 30.0F, 0, false),
    IRON_25("ammo_iron_shot_25", 25, Kind.IRON, 45.0F, 0, false),
    GRAPE_5("ammo_grape_shot_5", 5, Kind.GRAPE, 0.0F, 5, true),
    GRAPE_10("ammo_grape_shot_10", 10, Kind.GRAPE, 0.0F, 10, true),
    GRAPE_15("ammo_grape_shot_15", 15, Kind.GRAPE, 0.0F, 15, true),
    GRAPE_25("ammo_grape_shot_25", 25, Kind.GRAPE, 0.0F, 25, true),
    CANISTER_5("ammo_canister_shot_5", 5, Kind.CANISTER, 8.0F, 5, false),
    CANISTER_10("ammo_canister_shot_10", 10, Kind.CANISTER, 8.0F, 10, false),
    CANISTER_15("ammo_canister_shot_15", 15, Kind.CANISTER, 8.0F, 15, false),
    CANISTER_25("ammo_canister_shot_25", 25, Kind.CANISTER, 8.0F, 25, false);

    public enum Kind {
        IRON,
        GRAPE,
        CANISTER
    }

    private final String id;
    private final int weight;
    private final Kind kind;
    private final float damage;
    private final int pelletCount;
    private final boolean pelletsOnLaunch;

    CannonAmmoType(String id, int weight, Kind kind, float damage, int pelletCount, boolean pelletsOnLaunch) {
        this.id = id;
        this.weight = weight;
        this.kind = kind;
        this.damage = damage;
        this.pelletCount = pelletCount;
        this.pelletsOnLaunch = pelletsOnLaunch;
    }

    public String id() {
        return id;
    }

    public int weight() {
        return weight;
    }

    public Kind kind() {
        return kind;
    }

    public float damage() {
        return damage;
    }

    public int pelletCount() {
        return pelletCount;
    }

    public boolean pelletsOnLaunch() {
        return pelletsOnLaunch;
    }

    public boolean pelletsOnImpact() {
        return kind == Kind.CANISTER;
    }

    public boolean breaksBlocks() {
        return kind == Kind.IRON;
    }

    public String effectTranslationKey() {
        return "tooltip.ancientwarfare.cannon_ammo." + switch (kind) {
            case IRON -> "iron";
            case GRAPE -> "grape";
            case CANISTER -> "canister";
        };
    }
}
