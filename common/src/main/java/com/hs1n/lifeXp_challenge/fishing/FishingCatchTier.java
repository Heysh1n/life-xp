package com.hs1n.lifeXp_challenge.fishing;

/**
 * Тир улова для ритм-мини-игры рыбалки.
 * Определяет профиль генерации паттерна, сложность и визуальный акцент.
 */
public enum FishingCatchTier {
    JUNK("junk", 0xFF9E9E9E),
    COMMON_FISH("common_fish", 0xFF4ADE4A),
    TREASURE("treasure", 0xFF55E2E9),
    RARE("rare", 0xFFFFD700);

    private final String configKey;
    private final int accentColor;

    FishingCatchTier(String configKey, int accentColor) {
        this.configKey = configKey;
        this.accentColor = accentColor;
    }

    public String getConfigKey() {
        return configKey;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public String getTranslationKey() {
        return "lifexp.fishing.tier." + configKey;
    }

    public static FishingCatchTier fromOrdinal(int ordinal) {
        FishingCatchTier[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return COMMON_FISH;
        }
        return values[ordinal];
    }
}
