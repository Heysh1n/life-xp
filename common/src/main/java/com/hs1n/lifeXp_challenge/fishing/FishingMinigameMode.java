package com.hs1n.lifeXp_challenge.fishing;

/**
 * Режимы ритм-мини-игры рыбалки.
 */
public enum FishingMinigameMode {
    PIANO("piano"),
    OSU_CIRCLES("osu_circles"),
    DUEL("duel");

    private final String id;

    FishingMinigameMode(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return "lifexp.fishing.mode." + id;
    }

    /**
     * Безопасный парсинг по строковому идентификатору.
     * Возвращает null, если режим неизвестен (защита для старых/новых клиентов).
     */
    public static FishingMinigameMode fromId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (FishingMinigameMode mode : values()) {
            if (mode.id.equalsIgnoreCase(id)) {
                return mode;
            }
        }
        return null;
    }
}
