package net.shadowmage.ancientwarfare.core.common.npc;

import java.util.Locale;

public enum CoinMetal {
    ANCIENT("ancient", 0x445948),
    GOLD("gold", 0xFFD700),
    SILVER("silver", 0xC0C0C0),
    COPPER("copper", 0xB87333);

    private final String id;
    private final int color;

    CoinMetal(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public static CoinMetal byId(String id) {
        if (id == null || id.isBlank()) {
            return COPPER;
        }
        String normalized = id.toLowerCase(Locale.ROOT);
        for (CoinMetal metal : values()) {
            if (metal.id.equals(normalized)) {
                return metal;
            }
        }
        return COPPER;
    }
}
