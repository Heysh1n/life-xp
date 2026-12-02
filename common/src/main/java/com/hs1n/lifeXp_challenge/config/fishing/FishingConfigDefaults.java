package com.hs1n.lifeXp_challenge.config.fishing;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameMode;

import java.util.Map;
import java.util.Random;

/**
 * Значения по умолчанию для секции рыбалки и детерминированный выбор режима по весам.
 */
public final class FishingConfigDefaults {

    private static final long MODE_WEIGHT_SALT = 0x57454947_48545331L;

    private FishingConfigDefaults() {}

    public static void initEnvironmentTimbres(Map<String, String> environmentTimbres) {
        environmentTimbres.clear();
        environmentTimbres.put("ocean", "bell");
        environmentTimbres.put("river", "harp");
        environmentTimbres.put("swamp", "bass");
        environmentTimbres.put("warm_water", "flute");
        environmentTimbres.put("cave", "chime");
        environmentTimbres.put("default", "harp");
    }

    public static void initTierPatterns(Map<String, FishingMinigameConfig.TierPatternConfig> tierPatterns) {
        tierPatterns.clear();
        for (FishingCatchTier tier : FishingCatchTier.values()) {
            tierPatterns.put(tier.getConfigKey(), defaultTierPattern(tier));
        }
    }

    public static void initTierModeWeights(Map<String, FishingMinigameConfig.ModeWeightPair> tierModeWeights) {
        tierModeWeights.clear();
        tierModeWeights.put(FishingCatchTier.JUNK.getConfigKey(), new FishingMinigameConfig.ModeWeightPair(75, 25, 0));
        tierModeWeights.put(FishingCatchTier.COMMON_FISH.getConfigKey(), new FishingMinigameConfig.ModeWeightPair(65, 35, 0));
        tierModeWeights.put(FishingCatchTier.TREASURE.getConfigKey(), new FishingMinigameConfig.ModeWeightPair(50, 50, 0));
        tierModeWeights.put(FishingCatchTier.RARE.getConfigKey(), new FishingMinigameConfig.ModeWeightPair(35, 65, 0));
    }

    public static FishingMinigameConfig.TierPatternConfig defaultTierPattern(FishingCatchTier tier) {
        return switch (tier) {
            case JUNK -> new FishingMinigameConfig.TierPatternConfig(false, 88.0, 10, 0.55, 0.05, false, 1.0, 0.05, 3);
            case COMMON_FISH -> new FishingMinigameConfig.TierPatternConfig(true, 104.0, 10, 0.72, 0.10, false, 1.0, 0.06, 4);
            case TREASURE -> new FishingMinigameConfig.TierPatternConfig(true, 120.0, 25, 0.85, 0.28, true, 1.14, 0.14, 4);
            case RARE -> new FishingMinigameConfig.TierPatternConfig(true, 136.0, 45, 0.96, 0.42, true, 1.18, 0.20, 4);
        };
    }

    /**
     * Детерминированный выбор режима по сиду сессии и эффективным процентам 0..100%
     * из {@link FishingMinigameConfig.ModeWeightPair#resolveEffective(boolean, boolean)}.
     * Если эффективный вес Пианино равен 0%, гарантированно выбирается активный дополнительный режим
     * без отката на PIANO.
     */
    public static FishingMinigameMode selectModeForCatch(FishingMinigameConfig cfg, long seed, FishingCatchTier tier) {
        if (cfg == null) {
            return FishingMinigameMode.PIANO;
        }
        boolean osuEnabled = cfg.isOsuEnabled();
        boolean duelEnabled = cfg.isDuelEnabled();
        if (!osuEnabled && !duelEnabled) {
            return FishingMinigameMode.PIANO;
        }

        FishingMinigameConfig.ModeWeightPair pair = (cfg.isUseTierModeWeights() && tier != null)
                ? cfg.getTierModeWeight(tier)
                : cfg.getModeWeights();

        FishingMinigameConfig.EffectiveWeights eff = pair.resolveEffective(osuEnabled, duelEnabled);
        int pianoPct = eff.piano();
        int osuPct = eff.osu();
        int duelPct = eff.duel();

        // Однозначные 100% исходы без отката на PIANO при pianoPct == 0
        if (pianoPct <= 0) {
            if (osuPct > 0 && duelPct <= 0) {
                return FishingMinigameMode.OSU_CIRCLES;
            }
            if (duelPct > 0 && osuPct <= 0) {
                return FishingMinigameMode.DUEL;
            }
        }
        if (osuPct <= 0 && duelPct <= 0) {
            return FishingMinigameMode.PIANO;
        }

        int total = pianoPct + osuPct + duelPct;
        if (total <= 0) {
            return osuEnabled ? FishingMinigameMode.OSU_CIRCLES : FishingMinigameMode.DUEL;
        }

        Random rng = new Random(seed ^ MODE_WEIGHT_SALT);
        int roll = rng.nextInt(total);
        if (roll < pianoPct) {
            return FishingMinigameMode.PIANO;
        }
        if (roll < pianoPct + osuPct) {
            return FishingMinigameMode.OSU_CIRCLES;
        }
        return FishingMinigameMode.DUEL;
    }
}
