package com.hs1n.lifeXp_challenge.config;

import com.google.gson.JsonObject;
import com.hs1n.lifeXp_challenge.config.fishing.DuelSectionConfig;
import com.hs1n.lifeXp_challenge.config.fishing.FishingConfigCodec;
import com.hs1n.lifeXp_challenge.config.fishing.FishingConfigDefaults;
import com.hs1n.lifeXp_challenge.config.fishing.OsuSectionConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameMode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Секция конфигурации для ритм-мини-игры рыбалки (режимы PIANO и DUEL).
 * Хранится внутри life_xp_challenge.json под ключом "fishing".
 * Фасад: сериализация и миграция вынесены в {@link FishingConfigCodec},
 * умолчания и выбор режима — в {@link FishingConfigDefaults},
 * секция DUEL — в {@link DuelSectionConfig}.
 */
public class FishingMinigameConfig {

    /** Текущая версия схемы секции fishing для безопасной миграции умолчаний. */
    public static final int CURRENT_CONFIG_VERSION = 5;

    // Коды клавиш по умолчанию (для резервного конфига)
    public static final int DEFAULT_KEY_D = 68;
    public static final int DEFAULT_KEY_F = 70;
    public static final int DEFAULT_KEY_J = 74;
    public static final int DEFAULT_KEY_K = 75;
    public static final int DEFAULT_KEY_S = 83;
    public static final int DEFAULT_KEY_L = 76;

    /**
     * Эффективное процентное распределение режимов на единой шкале 0..100% (всегда piano + osu + duel == 100).
     */
    public record EffectiveWeights(int piano, int osu, int duel) {}

    public static class ModeWeightPair {
        private volatile int pianoWeight;
        private volatile int osuWeight;
        private volatile int duelWeight;

        public ModeWeightPair(int pianoWeight, int duelWeight) {
            this(pianoWeight, 0, duelWeight);
        }

        public ModeWeightPair(int pianoWeight, int osuWeight, int duelWeight) {
            this.pianoWeight = Math.max(0, pianoWeight);
            this.osuWeight = Math.max(0, osuWeight);
            this.duelWeight = Math.max(0, duelWeight);
        }

        public int getPianoWeight() { return pianoWeight; }
        public void setPianoWeight(int w) { this.pianoWeight = Math.max(0, Math.min(1000, w)); }

        public int getOsuWeight() { return osuWeight; }
        public void setOsuWeight(int w) { this.osuWeight = Math.max(0, Math.min(1000, w)); }

        public int getDuelWeight() { return duelWeight; }
        public void setDuelWeight(int w) { this.duelWeight = Math.max(0, Math.min(1000, w)); }

        /**
         * Вычисляет эффективные проценты на единой шкале 0..100% с учётом активных режимов:
         * 1) !osu && !duel -> Piano 100, osu 0, Duel 0
         * 2) osu && !duel  -> Piano = split1, osu = 100 - split1, Duel = 0
         * 3) !osu && duel  -> Piano = split1, osu = 0, Duel = 100 - split1
         * 4) osu && duel   -> Piano = split1, osu = split2 - split1, Duel = 100 - split2 (0 <= split1 <= split2 <= 100)
         */
        public EffectiveWeights resolveEffective(boolean osuEnabled, boolean duelEnabled) {
            if (!osuEnabled && !duelEnabled) {
                return new EffectiveWeights(100, 0, 0);
            }

            int p = Math.max(0, pianoWeight);
            int o = Math.max(0, osuWeight);
            int d = Math.max(0, duelWeight);

            if (osuEnabled && !duelEnabled) {
                int split1;
                if (o == 0 && d > 0 && p + d <= 100) {
                    // Переключение с пары Piano+Duel (или старый v4-конфиг без osu) — сохраняем долю Piano
                    split1 = clamp0To100(p);
                } else if (p + o == 100) {
                    split1 = p;
                } else if (p + o > 0) {
                    split1 = clamp0To100((int) Math.round(p * 100.0 / (p + o)));
                } else {
                    split1 = (d > 0) ? 0 : 65;
                }
                return new EffectiveWeights(split1, 100 - split1, 0);
            }

            if (!osuEnabled) {
                // duelEnabled == true
                int split1;
                if (d == 0 && o > 0 && p + o <= 100) {
                    // Переключение с пары Piano+osu на Piano+Duel — сохраняем долю Piano
                    split1 = clamp0To100(p);
                } else if (p + d == 100) {
                    split1 = p;
                } else if (p + d > 0) {
                    split1 = clamp0To100((int) Math.round(p * 100.0 / (p + d)));
                } else {
                    split1 = (o > 0) ? 0 : 65;
                }
                return new EffectiveWeights(split1, 0, 100 - split1);
            }

            // Все 3 режима активны (osuEnabled && duelEnabled)
            int sum = p + o + d;
            int split1;
            int split2;
            if (sum == 100) {
                split1 = p;
                split2 = p + o;
            } else if (sum > 0) {
                split1 = clamp0To100((int) Math.round(p * 100.0 / sum));
                split2 = Math.max(split1, clamp0To100((int) Math.round((p + o) * 100.0 / sum)));
            } else {
                split1 = 50;
                split2 = 85;
            }
            return new EffectiveWeights(split1, split2 - split1, 100 - split2);
        }

        /** Позиция первого якоря (граница Пианино, 0..100). */
        public int getSplit1(boolean osuEnabled, boolean duelEnabled) {
            return resolveEffective(osuEnabled, duelEnabled).piano();
        }

        /** Позиция второго якоря (граница Пианино + osu!, split1..100). */
        public int getSplit2(boolean osuEnabled, boolean duelEnabled) {
            EffectiveWeights eff = resolveEffective(osuEnabled, duelEnabled);
            return eff.piano() + eff.osu();
        }

        /** Применяет якоря 0..100 к сохранённым весам с гарантией суммы 100 и 0 <= split1 <= split2 <= 100. */
        public void applyAnchors(int split1, int split2, boolean osuEnabled, boolean duelEnabled) {
            int s1 = clamp0To100(split1);
            if (!osuEnabled && !duelEnabled) {
                this.pianoWeight = 100;
                this.osuWeight = 0;
                this.duelWeight = 0;
            } else if (osuEnabled && !duelEnabled) {
                this.pianoWeight = s1;
                this.osuWeight = 100 - s1;
                this.duelWeight = 0;
            } else if (!osuEnabled) {
                this.pianoWeight = s1;
                this.osuWeight = 0;
                this.duelWeight = 100 - s1;
            } else {
                int s2 = Math.max(s1, clamp0To100(split2));
                this.pianoWeight = s1;
                this.osuWeight = s2 - s1;
                this.duelWeight = 100 - s2;
            }
        }

        private static int clamp0To100(int v) {
            return Math.max(0, Math.min(100, v));
        }

        public JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("piano", pianoWeight);
            obj.addProperty("osu_circles", osuWeight);
            obj.addProperty("duel", duelWeight);
            return obj;
        }

        public void fromJson(JsonObject obj) {
            if (obj == null) return;
            if (obj.has("piano")) setPianoWeight(obj.get("piano").getAsInt());
            if (obj.has("osu_circles")) setOsuWeight(obj.get("osu_circles").getAsInt());
            if (obj.has("duel")) setDuelWeight(obj.get("duel").getAsInt());
        }
    }

    public static class TierPatternConfig {
        private boolean enabled;
        private double bpm;
        private int durationSec;
        private double noteDensity;
        private double syncopationRatio;
        private boolean tempoChanges;
        private double tempoChangeMultiplier;
        private double trapPauseChance;
        private int activeLanes;

        public TierPatternConfig(boolean enabled, double bpm, int durationSec, double noteDensity,
                                 double syncopationRatio, boolean tempoChanges,
                                 double tempoChangeMultiplier, double trapPauseChance, int activeLanes) {
            this.enabled = enabled;
            this.bpm = bpm;
            this.durationSec = durationSec;
            this.noteDensity = noteDensity;
            this.syncopationRatio = syncopationRatio;
            this.tempoChanges = tempoChanges;
            this.tempoChangeMultiplier = tempoChangeMultiplier;
            this.trapPauseChance = trapPauseChance;
            this.activeLanes = activeLanes;
        }

        public TierPatternConfig copy() {
            return new TierPatternConfig(enabled, bpm, durationSec, noteDensity, syncopationRatio,
                    tempoChanges, tempoChangeMultiplier, trapPauseChance, activeLanes);
        }

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public double getBpm() { return bpm; }
        public void setBpm(double bpm) { this.bpm = Math.max(40.0, Math.min(240.0, bpm)); }

        public int getDurationSec() { return durationSec; }
        public void setDurationSec(int durationSec) { this.durationSec = Math.max(8, Math.min(60, durationSec)); }

        public double getNoteDensity() { return noteDensity; }
        public void setNoteDensity(double noteDensity) { this.noteDensity = Math.max(0.2, Math.min(1.5, noteDensity)); }

        public double getSyncopationRatio() { return syncopationRatio; }
        public void setSyncopationRatio(double syncopationRatio) { this.syncopationRatio = Math.max(0.0, Math.min(1.0, syncopationRatio)); }

        public boolean isTempoChanges() { return tempoChanges; }
        public void setTempoChanges(boolean tempoChanges) { this.tempoChanges = tempoChanges; }

        public double getTempoChangeMultiplier() { return tempoChangeMultiplier; }
        public void setTempoChangeMultiplier(double tempoChangeMultiplier) {
            this.tempoChangeMultiplier = Math.max(0.75, Math.min(1.5, tempoChangeMultiplier));
        }

        public double getTrapPauseChance() { return trapPauseChance; }
        public void setTrapPauseChance(double trapPauseChance) { this.trapPauseChance = Math.max(0.0, Math.min(0.6, trapPauseChance)); }

        public int getActiveLanes() { return activeLanes; }
        public void setActiveLanes(int activeLanes) { this.activeLanes = Math.max(1, Math.min(6, activeLanes)); }

        public JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("enabled", enabled);
            obj.addProperty("bpm", bpm);
            obj.addProperty("durationSec", durationSec);
            obj.addProperty("noteDensity", noteDensity);
            obj.addProperty("syncopationRatio", syncopationRatio);
            obj.addProperty("tempoChanges", tempoChanges);
            obj.addProperty("tempoChangeMultiplier", tempoChangeMultiplier);
            obj.addProperty("trapPauseChance", trapPauseChance);
            obj.addProperty("activeLanes", activeLanes);
            return obj;
        }

        public void fromJson(JsonObject obj) {
            if (obj == null) return;
            if (obj.has("enabled")) setEnabled(obj.get("enabled").getAsBoolean());
            if (obj.has("bpm")) setBpm(obj.get("bpm").getAsDouble());
            if (obj.has("durationSec")) setDurationSec(obj.get("durationSec").getAsInt());
            if (obj.has("noteDensity")) setNoteDensity(obj.get("noteDensity").getAsDouble());
            if (obj.has("syncopationRatio")) setSyncopationRatio(obj.get("syncopationRatio").getAsDouble());
            if (obj.has("tempoChanges")) setTempoChanges(obj.get("tempoChanges").getAsBoolean());
            if (obj.has("tempoChangeMultiplier")) setTempoChangeMultiplier(obj.get("tempoChangeMultiplier").getAsDouble());
            if (obj.has("trapPauseChance")) setTrapPauseChance(obj.get("trapPauseChance").getAsDouble());
            if (obj.has("activeLanes")) setActiveLanes(obj.get("activeLanes").getAsInt());
        }
    }

    private int configVersion = CURRENT_CONFIG_VERSION;
    private boolean enabled = true;
    private boolean allowInCreative = false;
    private int startCountdownSec = 3;
    private boolean autoStartOnBite = false;
    private int waterLostGraceTicks = 20;
    private int laneCount = 4;
    private List<Integer> laneKeyCodes = new ArrayList<>(List.of(
            DEFAULT_KEY_D, DEFAULT_KEY_F, DEFAULT_KEY_J, DEFAULT_KEY_K
    ));

    private final ModeWeightPair modeWeights = new ModeWeightPair(65, 35, 0);
    private volatile boolean useTierModeWeights = false;
    private final Map<String, ModeWeightPair> tierModeWeights = new LinkedHashMap<>();

    private final OsuSectionConfig osuSection = new OsuSectionConfig();
    private final DuelSectionConfig duelSection = new DuelSectionConfig();

    private double perfectWindowStartMs = 50.0;
    private double perfectWindowMidMs = 68.0;
    private double perfectWindowEndMs = 90.0;

    private double goodWindowStartMs = 110.0;
    private double goodWindowMidMs = 140.0;
    private double goodWindowEndMs = 175.0;

    private double comboMultiplierStep = 0.05;
    private double maxRewardMultiplier = 2.0;

    private double successAccuracyThreshold = 0.55;
    private double perfectAccuracyThreshold = 0.90;
    private double perfectComboRatioThreshold = 0.80;
    private double perfectBonusDropChance = 1.0;

    private int xpLossPerMiss = 8;
    private int baseCatchXp = 6;
    private int perfectBonusXp = 20;

    private boolean abortOnDamage = true;
    private int sessionTimeoutMs = 60000;
    private int maxLatencyToleranceMs = 3500;
    private int minPressIntervalMs = 35;
    private int noteScrollTimeMs = 1450;
    private boolean announceRareCatch = false;

    private final Map<String, String> environmentTimbres = new LinkedHashMap<>();
    private final Map<String, TierPatternConfig> tierPatterns = new LinkedHashMap<>();

    public FishingMinigameConfig() {
        initDefaults();
    }

    private void initDefaults() {
        FishingConfigDefaults.initEnvironmentTimbres(environmentTimbres);
        FishingConfigDefaults.initTierPatterns(tierPatterns);
        FishingConfigDefaults.initTierModeWeights(tierModeWeights);
        duelSection.initDefaults();
    }

    public static TierPatternConfig defaultTierPattern(FishingCatchTier tier) {
        return FishingConfigDefaults.defaultTierPattern(tier);
    }

    public FishingMinigameMode selectModeForCatch(long seed, FishingCatchTier tier) {
        return FishingConfigDefaults.selectModeForCatch(this, seed, tier);
    }

    // ── Геттеры и сеттеры ─────────────────────────────────────────

    public int getConfigVersion() { return configVersion; }
    public void setConfigVersion(int v) { this.configVersion = Math.max(1, v); }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isAllowInCreative() { return allowInCreative; }
    public void setAllowInCreative(boolean allowInCreative) { this.allowInCreative = allowInCreative; }

    public int getStartCountdownSec() { return startCountdownSec; }
    public void setStartCountdownSec(int sec) { this.startCountdownSec = Math.max(0, Math.min(10, sec)); }

    public boolean isAutoStartOnBite() { return autoStartOnBite; }
    public void setAutoStartOnBite(boolean autoStartOnBite) { this.autoStartOnBite = autoStartOnBite; }

    public int getWaterLostGraceTicks() { return waterLostGraceTicks; }
    public void setWaterLostGraceTicks(int ticks) { this.waterLostGraceTicks = Math.max(1, Math.min(200, ticks)); }

    public int getLaneCount() { return laneCount; }
    public void setLaneCount(int laneCount) { this.laneCount = Math.max(2, Math.min(6, laneCount)); }

    public List<Integer> getLaneKeyCodes() { return laneKeyCodes; }
    public void setLaneKeyCodes(List<Integer> codes) {
        if (codes != null && !codes.isEmpty()) {
            this.laneKeyCodes = new ArrayList<>(codes);
        }
    }

    public int getLaneKeyCode(int lane) {
        if (lane >= 0 && lane < laneKeyCodes.size()) {
            return laneKeyCodes.get(lane);
        }
        int[] fallback = {DEFAULT_KEY_D, DEFAULT_KEY_F, DEFAULT_KEY_J, DEFAULT_KEY_K, DEFAULT_KEY_S, DEFAULT_KEY_L};
        return fallback[Math.max(0, Math.min(lane, fallback.length - 1))];
    }

    public ModeWeightPair getModeWeights() { return modeWeights; }

    public boolean isUseTierModeWeights() { return useTierModeWeights; }
    public void setUseTierModeWeights(boolean v) { this.useTierModeWeights = v; }

    public Map<String, ModeWeightPair> getTierModeWeights() { return tierModeWeights; }

    public ModeWeightPair getTierModeWeight(FishingCatchTier tier) {
        return tierModeWeights.computeIfAbsent(tier.getConfigKey(),
                k -> new ModeWeightPair(modeWeights.getPianoWeight(), modeWeights.getOsuWeight(), modeWeights.getDuelWeight()));
    }

    public OsuSectionConfig getOsuSection() { return osuSection; }

    public boolean isOsuEnabled() { return osuSection.isEnabled(); }
    public void setOsuEnabled(boolean osuEnabled) { osuSection.setEnabled(osuEnabled); }

    public int getOsuApproachMs() { return osuSection.getApproachMs(); }
    public void setOsuApproachMs(int v) { osuSection.setApproachMs(v); }

    public int getOsuCircleRadiusPx() { return osuSection.getCircleRadiusPx(); }
    public void setOsuCircleRadiusPx(int v) { osuSection.setCircleRadiusPx(v); }

    public String getOsuKeyPrimary() { return osuSection.getKeyPrimary(); }
    public void setOsuKeyPrimary(String keyName) { osuSection.setKeyPrimary(keyName); }

    public String getOsuKeySecondary() { return osuSection.getKeySecondary(); }
    public void setOsuKeySecondary(String keyName) { osuSection.setKeySecondary(keyName); }

    public boolean isAllowPianoKeysInOsu() { return osuSection.isAllowPianoKeys(); }
    public void setAllowPianoKeysInOsu(boolean v) { osuSection.setAllowPianoKeys(v); }

    public DuelSectionConfig getDuelSection() { return duelSection; }

    public boolean isDuelEnabled() { return duelSection.isEnabled(); }
    public void setDuelEnabled(boolean duelEnabled) { duelSection.setEnabled(duelEnabled); }

    public int getDuelApproachMs() { return duelSection.getApproachMs(); }
    public void setDuelApproachMs(int v) { duelSection.setApproachMs(v); }

    public double getDuelEdgeBandWidthPct() { return duelSection.getEdgeBandWidthPct(); }
    public void setDuelEdgeBandWidthPct(double v) { duelSection.setEdgeBandWidthPct(v); }

    public int getDuelMinGapMs() { return duelSection.getMinGapMs(); }
    public void setDuelMinGapMs(int v) { duelSection.setMinGapMs(v); }

    public boolean isDuelLegacyRings() { return duelSection.isLegacyRings(); }
    public void setDuelLegacyRings(boolean v) { duelSection.setLegacyRings(v); }

    public boolean isDuelColorblindMode() { return duelSection.isColorblindMode(); }
    public void setDuelColorblindMode(boolean v) { duelSection.setColorblindMode(v); }

    public int getDuelVisualOffsetMs() { return duelSection.getVisualOffsetMs(); }
    public void setDuelVisualOffsetMs(int v) { duelSection.setVisualOffsetMs(v); }

    public boolean isDuelShowCenterFish() { return duelSection.isShowCenterFish(); }
    public void setDuelShowCenterFish(boolean v) { duelSection.setShowCenterFish(v); }

    public double getDuelFeintRatio(FishingCatchTier tier) { return duelSection.getFeintRatio(tier); }
    public void setDuelFeintRatio(FishingCatchTier tier, double ratio) { duelSection.setFeintRatio(tier, ratio); }

    public String getDuelKeyName(int direction) { return duelSection.getKeyName(direction); }
    public void setDuelKeyName(int direction, String keyName) { duelSection.setKeyName(direction, keyName); }

    public double getPerfectWindowStartMs() { return perfectWindowStartMs; }
    public void setPerfectWindowStartMs(double v) { this.perfectWindowStartMs = Math.max(15.0, Math.min(200.0, v)); }

    public double getPerfectWindowMidMs() { return perfectWindowMidMs; }
    public void setPerfectWindowMidMs(double v) { this.perfectWindowMidMs = Math.max(15.0, Math.min(250.0, v)); }

    public double getPerfectWindowEndMs() { return perfectWindowEndMs; }
    public void setPerfectWindowEndMs(double v) { this.perfectWindowEndMs = Math.max(15.0, Math.min(300.0, v)); }

    public double getGoodWindowStartMs() { return goodWindowStartMs; }
    public void setGoodWindowStartMs(double v) { this.goodWindowStartMs = Math.max(30.0, Math.min(350.0, v)); }

    public double getGoodWindowMidMs() { return goodWindowMidMs; }
    public void setGoodWindowMidMs(double v) { this.goodWindowMidMs = Math.max(30.0, Math.min(400.0, v)); }

    public double getGoodWindowEndMs() { return goodWindowEndMs; }
    public void setGoodWindowEndMs(double v) { this.goodWindowEndMs = Math.max(30.0, Math.min(450.0, v)); }

    public double getComboMultiplierStep() { return comboMultiplierStep; }
    public void setComboMultiplierStep(double v) { this.comboMultiplierStep = Math.max(0.0, Math.min(0.5, v)); }

    public double getMaxRewardMultiplier() { return maxRewardMultiplier; }
    public void setMaxRewardMultiplier(double v) { this.maxRewardMultiplier = Math.max(1.0, Math.min(5.0, v)); }

    public double getSuccessAccuracyThreshold() { return successAccuracyThreshold; }
    public void setSuccessAccuracyThreshold(double v) { this.successAccuracyThreshold = Math.max(0.1, Math.min(0.95, v)); }

    public double getPerfectAccuracyThreshold() { return perfectAccuracyThreshold; }
    public void setPerfectAccuracyThreshold(double v) { this.perfectAccuracyThreshold = Math.max(0.5, Math.min(1.0, v)); }

    public double getPerfectComboRatioThreshold() { return perfectComboRatioThreshold; }
    public void setPerfectComboRatioThreshold(double v) { this.perfectComboRatioThreshold = Math.max(0.0, Math.min(1.0, v)); }

    public double getPerfectBonusDropChance() { return perfectBonusDropChance; }
    public void setPerfectBonusDropChance(double v) { this.perfectBonusDropChance = Math.max(0.0, Math.min(1.0, v)); }

    public int getXpLossPerMiss() { return xpLossPerMiss; }
    public void setXpLossPerMiss(int v) { this.xpLossPerMiss = Math.max(0, Math.min(1000, v)); }

    public int getBaseCatchXp() { return baseCatchXp; }
    public void setBaseCatchXp(int v) { this.baseCatchXp = Math.max(0, Math.min(1000, v)); }

    public int getPerfectBonusXp() { return perfectBonusXp; }
    public void setPerfectBonusXp(int v) { this.perfectBonusXp = Math.max(0, Math.min(2000, v)); }

    public boolean isAbortOnDamage() { return abortOnDamage; }
    public void setAbortOnDamage(boolean v) { this.abortOnDamage = v; }

    public int getSessionTimeoutMs() { return sessionTimeoutMs; }
    public void setSessionTimeoutMs(int v) { this.sessionTimeoutMs = Math.max(20000, Math.min(180000, v)); }

    public int getMaxLatencyToleranceMs() { return maxLatencyToleranceMs; }
    public void setMaxLatencyToleranceMs(int v) { this.maxLatencyToleranceMs = Math.max(500, Math.min(15000, v)); }

    public int getMinPressIntervalMs() { return minPressIntervalMs; }
    public void setMinPressIntervalMs(int v) { this.minPressIntervalMs = Math.max(10, Math.min(150, v)); }

    public int getNoteScrollTimeMs() { return noteScrollTimeMs; }
    public void setNoteScrollTimeMs(int v) { this.noteScrollTimeMs = Math.max(700, Math.min(3000, v)); }

    public boolean isAnnounceRareCatch() { return announceRareCatch; }
    public void setAnnounceRareCatch(boolean v) { this.announceRareCatch = v; }

    public Map<String, String> getEnvironmentTimbres() { return environmentTimbres; }

    public String getTimbreForEnvironment(String environmentKey) {
        return environmentTimbres.getOrDefault(environmentKey, environmentTimbres.getOrDefault("default", "harp"));
    }

    public void setTimbreForEnvironment(String environmentKey, String timbre) {
        if (environmentKey != null && timbre != null && !timbre.isBlank()) {
            environmentTimbres.put(environmentKey, timbre.trim().toLowerCase());
        }
    }

    public Map<String, TierPatternConfig> getTierPatterns() { return tierPatterns; }

    public TierPatternConfig getTierPattern(FishingCatchTier tier) {
        TierPatternConfig cfg = tierPatterns.get(tier.getConfigKey());
        if (cfg != null) return cfg;
        return tierPatterns.get(FishingCatchTier.COMMON_FISH.getConfigKey());
    }

    // ── Сериализация JSON и миграция ──────────────────────────────

    public JsonObject toJson() {
        return FishingConfigCodec.toJson(this);
    }

    public void fromJson(JsonObject root) {
        FishingConfigCodec.fromJson(this, root);
    }
}
