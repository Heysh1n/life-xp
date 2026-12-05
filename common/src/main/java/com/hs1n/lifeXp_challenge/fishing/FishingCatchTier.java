package com.hs1n.lifeXp_challenge.fishing;

public enum FishingCatchTier {
    JUNK("junk", 0xFF9E9E9E, 0.55f, 0.70f, 18),
    COMMON_FISH("common_fish", 0xFF4ADE4A, 0.85f, 0.90f, 22),
    TREASURE("treasure", 0xFF55E2E9, 1.15f, 1.15f, 26),
    RARE("rare", 0xFFFFD700, 1.45f, 1.35f, 30);

    private final String id;
    private final int color;
    private final float fishSpeed;
    private final float tensionRate;
    private final int durationSec;

    FishingCatchTier(String id, int color, float fishSpeed, float tensionRate, int durationSec) {
        this.id = id;
        this.color = color;
        this.fishSpeed = fishSpeed;
        this.tensionRate = tensionRate;
        this.durationSec = durationSec;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public float fishSpeed() {
        return fishSpeed;
    }

    public float tensionRate() {
        return tensionRate;
    }

    public int durationSec() {
        return durationSec;
    }

    public String translationKey() {
        return "lifexp.fishing.tier." + id;
    }

    public static FishingCatchTier fromOrdinal(int ordinal) {
        FishingCatchTier[] vals = values();
        return (ordinal >= 0 && ordinal < vals.length) ? vals[ordinal] : COMMON_FISH;
    }
}
