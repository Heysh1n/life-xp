package com.hs1n.lifeXp_challenge.config;

/**
 * Общие пресеты конфигурации, доступные и из клиентского GUI, и из серверных команд.
 * Извлечено из LifeXpConfigScreen для устранения дублирования кода.
 *
 * Пресеты изменяют ТОЛЬКО игровые параметры сложности (maxLevel, deathXpTax, enableKillStreak,
 * 15 узлов атрибутов и балансные параметры ритм-рыбалки). Клиентские/локальные настройки
 * (showHudBubbles, showDeathCoordinates, lockPresetAfterSelection, fishing.enabled,
 * fishing.allowInCreative, клавиши, дорожки, тембры, скорость нот и т.д.) не затрагиваются.
 */
public final class LifeXpPresets {

    /** Имена пресетов для автодополнения команд. */
    public static final String[] PRESET_NAMES = {"core", "vanilla_plus", "baby_mode", "real_hardcore", "core_no_streaks", "purist"};

    private LifeXpPresets() {}

    /**
     * Проверяет, существует ли пресет с указанным именем.
     */
    public static boolean isValidPreset(String name) {
        if (name == null || name.isEmpty()) return false;
        return switch (name) {
            case "core", "vanilla_plus", "baby_mode", "real_hardcore", "core_no_streaks", "purist" -> true;
            default -> false;
        };
    }

    /**
     * Применить пресет по имени.
     * @return true если пресет найден и применён, false если имя неизвестно.
     */
    public static boolean apply(String name) {
        if (name == null) return false;
        return switch (name) {
            case "core"            -> { applyCore();           yield true; }
            case "vanilla_plus"    -> { applyVanillaPlus();    yield true; }
            case "baby_mode"       -> { applyBabyMode();       yield true; }
            case "real_hardcore"   -> { applyRealHardcore();   yield true; }
            case "core_no_streaks" -> { applyCoreNoStreaks();  yield true; }
            case "purist"          -> { applyPurist();         yield true; }
            default -> false;
        };
    }

    // ── Хелперы для установки игровых значений ──────────────────

    private static void set(LifeXpConfig cfg, String key, double start, double mid, double end) {
        AttributeConfigNode node = cfg.getNode(key);
        if (node == null) return;
        node.setStartValue(start);
        node.setMidValue(mid);
        node.setEndValue(end);
    }

    /**
     * Устанавливает только игровые параметры баланса ритм-рыбалки,
     * не затрагивая клиентские и административные флаги (enabled, allowInCreative, клавиши, тембры и т.п.).
     */
    private static void setFishingBalance(
            LifeXpConfig cfg,
            int xpLossPerMiss,
            int baseCatchXp,
            int perfectBonusXp,
            double perfectStartMs,
            double perfectMidMs,
            double perfectEndMs,
            double goodStartMs,
            double goodMidMs,
            double goodEndMs,
            double maxRewardMultiplier,
            boolean abortOnDamage
    ) {
        FishingMinigameConfig f = cfg.getFishing();
        f.setXpLossPerMiss(xpLossPerMiss);
        f.setBaseCatchXp(baseCatchXp);
        f.setPerfectBonusXp(perfectBonusXp);
        f.setPerfectWindowStartMs(perfectStartMs);
        f.setPerfectWindowMidMs(perfectMidMs);
        f.setPerfectWindowEndMs(perfectEndMs);
        f.setGoodWindowStartMs(goodStartMs);
        f.setGoodWindowMidMs(goodMidMs);
        f.setGoodWindowEndMs(goodEndMs);
        f.setMaxRewardMultiplier(maxRewardMultiplier);
        f.setAbortOnDamage(abortOnDamage);
    }

    // ════════════════════════════════════════════════════════════
    //  Пресет 1: LIFE-XP CORE — хардкорная прогрессия
    // ════════════════════════════════════════════════════════════

    public static void applyCore() {
        LifeXpConfig cfg = LifeXpConfig.INSTANCE;
        cfg.setMaxLevel(1000);
        cfg.setDeathXpTax(0.5);
        cfg.setEnableKillStreak(true);

        set(cfg, "max_health",              -19.0,  -8.0,   12.0);
        set(cfg, "movement_speed",          -0.02,   0.0,    0.02);
        set(cfg, "attack_damage",            0.0,    1.5,    4.0);
        set(cfg, "attack_speed",            -0.5,    0.0,    1.5);
        set(cfg, "armor_toughness",          0.0,    3.0,    6.0);
        set(cfg, "knockback_resistance",     0.0,    0.2,    0.5);
        set(cfg, "block_interaction_range",  0.0,    0.5,    1.5);
        set(cfg, "entity_interaction_range", 0.0,    0.5,    1.5);
        set(cfg, "block_break_speed",       -0.1,    0.1,    0.4);
        set(cfg, "sneaking_speed",           0.0,    0.05,   0.15);
        set(cfg, "submerged_mining_speed",   0.0,    0.5,    2.0);
        set(cfg, "sweeping_damage_ratio",    0.0,    0.15,   0.4);
        set(cfg, "safe_fall_distance",       0.0,    1.0,    3.0);
        set(cfg, "oxygen_bonus",             2.0,    0.0,   -1.0);
        set(cfg, "burning_time",            -0.5,    0.0,    1.5);
        setFishingBalance(cfg, 8, 6, 20, 50.0, 68.0, 90.0, 110.0, 140.0, 175.0, 2.0, true);
    }

    // ════════════════════════════════════════════════════════════
    //  Пресет 2: Vanilla+ (Half of LXP Core)
    // ════════════════════════════════════════════════════════════

    public static void applyVanillaPlus() {
        LifeXpConfig cfg = LifeXpConfig.INSTANCE;
        cfg.setMaxLevel(500);
        cfg.setDeathXpTax(0.5);
        cfg.setEnableKillStreak(true);

        set(cfg, "max_health",              -14.0,  -6.0,    4.0);
        set(cfg, "movement_speed",           0.0,    0.005,  0.015);
        set(cfg, "attack_damage",            0.0,    1.0,    2.5);
        set(cfg, "attack_speed",             0.0,    0.3,    0.8);
        set(cfg, "armor_toughness",          0.0,    2.0,    4.0);
        set(cfg, "knockback_resistance",     0.0,    0.1,    0.25);
        set(cfg, "block_interaction_range",  0.0,    0.3,    0.8);
        set(cfg, "entity_interaction_range", 0.0,    0.3,    0.8);
        set(cfg, "block_break_speed",        0.0,    0.1,    0.3);
        set(cfg, "sneaking_speed",           0.0,    0.03,   0.1);
        set(cfg, "submerged_mining_speed",   0.0,    0.5,    1.5);
        set(cfg, "sweeping_damage_ratio",    0.0,    0.1,    0.3);
        set(cfg, "safe_fall_distance",       0.0,    0.5,    1.5);
        set(cfg, "oxygen_bonus",             0.0,    0.0,    0.0);
        set(cfg, "burning_time",             0.0,    0.0,    0.0);
        setFishingBalance(cfg, 3, 6, 16, 60.0, 80.0, 105.0, 125.0, 155.0, 195.0, 2.0, true);
    }

    // ════════════════════════════════════════════════════════════
    //  Пресет 3: BabyMode — для новичков
    // ════════════════════════════════════════════════════════════

    public static void applyBabyMode() {
        LifeXpConfig cfg = LifeXpConfig.INSTANCE;
        cfg.setMaxLevel(200);
        cfg.setDeathXpTax(0.8);
        cfg.setEnableKillStreak(true);

        set(cfg, "max_health",               0.0,   20.0,   40.0);
        set(cfg, "movement_speed",           0.0,    0.05,   0.1);
        set(cfg, "attack_damage",            2.0,    5.0,   10.0);
        set(cfg, "attack_speed",             0.5,    1.5,    3.0);
        set(cfg, "armor_toughness",          2.0,    6.0,   12.0);
        set(cfg, "knockback_resistance",     0.2,    0.5,    0.8);
        set(cfg, "block_interaction_range",  0.5,    1.5,    3.0);
        set(cfg, "entity_interaction_range", 0.5,    1.5,    3.0);
        set(cfg, "block_break_speed",        0.2,    0.5,    1.0);
        set(cfg, "sneaking_speed",           0.05,   0.15,   0.3);
        set(cfg, "submerged_mining_speed",   0.5,    2.0,    4.0);
        set(cfg, "sweeping_damage_ratio",    0.1,    0.3,    0.6);
        set(cfg, "safe_fall_distance",       1.0,    3.0,    6.0);
        set(cfg, "oxygen_bonus",             1.0,    2.0,    3.0);
        set(cfg, "burning_time",            -0.3,   -0.5,   -0.7);
        setFishingBalance(cfg, 1, 8, 24, 75.0, 95.0, 120.0, 145.0, 180.0, 220.0, 2.5, false);
    }

    // ════════════════════════════════════════════════════════════
    //  Пресет 4: Real Hardcore (Пукан в огне)
    // ════════════════════════════════════════════════════════════

    public static void applyRealHardcore() {
        LifeXpConfig cfg = LifeXpConfig.INSTANCE;
        cfg.setMaxLevel(10000);
        cfg.setDeathXpTax(0.2);
        cfg.setEnableKillStreak(true);

        set(cfg, "max_health",              -19.0,  -10.0,   0.0);
        set(cfg, "movement_speed",          -0.03,  -0.01,   0.0);
        set(cfg, "attack_damage",           -0.5,    0.0,    1.0);
        set(cfg, "attack_speed",            -1.0,   -0.3,    0.0);
        set(cfg, "armor_toughness",          0.0,    1.0,    3.0);
        set(cfg, "knockback_resistance",     0.0,    0.05,   0.15);
        set(cfg, "block_interaction_range", -0.5,    0.0,    0.5);
        set(cfg, "entity_interaction_range",-0.5,    0.0,    0.5);
        set(cfg, "block_break_speed",       -0.2,   -0.05,   0.1);
        set(cfg, "sneaking_speed",          -0.05,   0.0,    0.05);
        set(cfg, "submerged_mining_speed",  -0.5,    0.0,    0.5);
        set(cfg, "sweeping_damage_ratio",    0.0,    0.05,   0.15);
        set(cfg, "safe_fall_distance",      -1.0,    0.0,    1.0);
        set(cfg, "oxygen_bonus",            -1.0,   -0.5,    0.0);
        set(cfg, "burning_time",             2.0,    1.0,    0.0);
        setFishingBalance(cfg, 15, 6, 25, 42.0, 58.0, 76.0, 95.0, 122.0, 150.0, 2.0, true);
    }

    // ════════════════════════════════════════════════════════════
    //  Пресет 5: Core (No Streaks) — без множителя серии убийств
    // ════════════════════════════════════════════════════════════

    public static void applyCoreNoStreaks() {
        applyCore();
        LifeXpConfig.INSTANCE.setEnableKillStreak(false);
        LifeXpConfig.INSTANCE.getFishing().setMaxRewardMultiplier(1.0);
    }

    // ════════════════════════════════════════════════════════════
    //  Пресет 6: Purist (Classic) — чистый ванильный хардкор
    // ════════════════════════════════════════════════════════════

    public static void applyPurist() {
        applyCore();
        LifeXpConfig cfg = LifeXpConfig.INSTANCE;
        cfg.setEnableKillStreak(false);
        cfg.setDeathXpTax(1.0);
        cfg.getFishing().setXpLossPerMiss(10);
        cfg.getFishing().setMaxRewardMultiplier(1.0);
    }
}
