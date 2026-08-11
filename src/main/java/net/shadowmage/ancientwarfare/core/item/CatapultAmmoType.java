package net.shadowmage.ancientwarfare.core.item;

public enum CatapultAmmoType {
    STONE_10("ammo_stone_shot_10", 10, Kind.STONE, 10.0F, false, false, false, 0),
    STONE_15("ammo_stone_shot_15", 15, Kind.STONE, 15.0F, false, false, false, 0),
    STONE_30("ammo_stone_shot_30", 30, Kind.STONE, 30.0F, false, false, false, 0),
    STONE_45("ammo_stone_shot_45", 45, Kind.STONE, 45.0F, false, false, false, 0),
    FLAME_10("ammo_flame_shot_10", 10, Kind.FLAME, 8.0F, true, false, false, 0),
    FLAME_15("ammo_flame_shot_15", 15, Kind.FLAME, 8.0F, true, false, false, 0),
    FLAME_30("ammo_flame_shot_30", 30, Kind.FLAME, 8.0F, true, false, false, 0),
    FLAME_45("ammo_flame_shot_45", 45, Kind.FLAME, 8.0F, true, false, false, 0),
    PEBBLE_10("ammo_pebble_shot_10", 10, Kind.PEBBLE, 0.0F, false, false, false, 10),
    PEBBLE_15("ammo_pebble_shot_15", 15, Kind.PEBBLE, 0.0F, false, false, false, 15),
    PEBBLE_30("ammo_pebble_shot_30", 30, Kind.PEBBLE, 0.0F, false, false, false, 30),
    PEBBLE_45("ammo_pebble_shot_45", 45, Kind.PEBBLE, 0.0F, false, false, false, 45),
    CLUSTER_10("ammo_cluster_shot_10", 10, Kind.CLUSTER, 5.0F, false, false, false, 10),
    CLUSTER_15("ammo_cluster_shot_15", 15, Kind.CLUSTER, 5.0F, false, false, false, 15),
    CLUSTER_30("ammo_cluster_shot_30", 30, Kind.CLUSTER, 5.0F, false, false, false, 30),
    CLUSTER_45("ammo_cluster_shot_45", 45, Kind.CLUSTER, 5.0F, false, false, false, 45),
    EXPLOSIVE_10("ammo_explosive_shot_10", 10, Kind.EXPLOSIVE, 10.0F, false, true, false, 0),
    EXPLOSIVE_15("ammo_explosive_shot_15", 15, Kind.EXPLOSIVE, 15.0F, false, true, false, 0),
    EXPLOSIVE_30("ammo_explosive_shot_30", 30, Kind.EXPLOSIVE, 30.0F, false, true, false, 0),
    EXPLOSIVE_45("ammo_explosive_shot_45", 45, Kind.EXPLOSIVE, 45.0F, false, true, false, 0),
    HIGH_EXPLOSIVE_10("ammo_explosive_shot_10_big", 10, Kind.HIGH_EXPLOSIVE, 10.0F, false, true, true, 0),
    HIGH_EXPLOSIVE_15("ammo_explosive_shot_15_big", 15, Kind.HIGH_EXPLOSIVE, 15.0F, false, true, true, 0),
    HIGH_EXPLOSIVE_30("ammo_explosive_shot_30_big", 30, Kind.HIGH_EXPLOSIVE, 30.0F, false, true, true, 0),
    HIGH_EXPLOSIVE_45("ammo_explosive_shot_45_big", 45, Kind.HIGH_EXPLOSIVE, 45.0F, false, true, true, 0),
    NAPALM_10("ammo_napalm_shot_10", 10, Kind.NAPALM, 10.0F, true, false, false, 0),
    NAPALM_15("ammo_napalm_shot_15", 15, Kind.NAPALM, 15.0F, true, false, false, 0),
    NAPALM_30("ammo_napalm_shot_30", 30, Kind.NAPALM, 30.0F, true, false, false, 0),
    NAPALM_45("ammo_napalm_shot_45", 45, Kind.NAPALM, 45.0F, true, false, false, 0);

    public enum Kind {
        STONE,
        FLAME,
        PEBBLE,
        CLUSTER,
        EXPLOSIVE,
        HIGH_EXPLOSIVE,
        NAPALM
    }

    private final String id;
    private final int weight;
    private final Kind kind;
    private final float damage;
    private final boolean flaming;
    private final boolean explosive;
    private final boolean highExplosive;
    private final int submunitionCount;

    CatapultAmmoType(String id, int weight, Kind kind, float damage, boolean flaming, boolean explosive, boolean highExplosive, int submunitionCount) {
        this.id = id;
        this.weight = weight;
        this.kind = kind;
        this.damage = damage;
        this.flaming = flaming;
        this.explosive = explosive;
        this.highExplosive = highExplosive;
        this.submunitionCount = submunitionCount;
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

    public boolean flaming() {
        return flaming;
    }

    public boolean explosive() {
        return explosive;
    }

    public boolean highExplosive() {
        return highExplosive;
    }

    public int submunitionCount() {
        return submunitionCount;
    }

    public boolean breaksBlocks() {
        return kind == Kind.STONE;
    }

    public boolean ignitesArea() {
        return kind == Kind.FLAME;
    }

    public boolean spreadsNapalm() {
        return kind == Kind.NAPALM;
    }

    public boolean spawnsSubmunitionsOnLaunch() {
        return kind == Kind.PEBBLE;
    }

    public boolean spawnsSubmunitionsOnImpact() {
        return kind == Kind.CLUSTER;
    }

    public float explosionPower() {
        if (!explosive) {
            return 0.0F;
        }
        float maxPower = highExplosive ? 7.0F : 3.5F;
        return maxPower * weight / 45.0F;
    }

    public int areaTier() {
        return weight >= 45 ? 4 : weight >= 30 ? 3 : weight >= 15 ? 2 : 1;
    }

    public String effectTranslationKey() {
        return "tooltip.ancientwarfare.catapult_ammo." + switch (kind) {
            case STONE -> "stone";
            case FLAME -> "flame";
            case PEBBLE -> "pebble";
            case CLUSTER -> "cluster";
            case EXPLOSIVE -> "explosive";
            case HIGH_EXPLOSIVE -> "high_explosive";
            case NAPALM -> "napalm";
        };
    }
}
