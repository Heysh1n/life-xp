package com.hs1n.lifeXp_challenge.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameMode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Секция конфигурации для ритм-мини-игры рыбалки (режимы PIANO и DUEL).
 * Хранится внутри life_xp_challenge.json под ключом "fishing".
 */
public class FishingMinigameConfig {

    /** Текущая версия схемы секции fishing для безопасной миграции умолчаний. */
    public static final int CURRENT_CONFIG_VERSION = 4;

    private static final long MODE_WEIGHT_SALT = 0x57454947_48545331L;

    // Коды клавиш по умолчанию (для резервного конфига)
    public static final int DEFAULT_KEY_D = 68;
    public static final int DEFAULT_KEY_F = 70;
    public static final int DEFAULT_KEY_J = 74;
    public static final int DEFAULT_KEY_K = 75;
    public static final int DEFAULT_KEY_S = 83;
    public static final int DEFAULT_KEY_L = 76;

    public static class ModeWeightPair {
        private int pianoWeight;
        private int duelWeight;

        public ModeWeightPair(int pianoWeight, int duelWeight) {
            this.pianoWeight = Math.max(0, pianoWeight);
            this.duelWeight = Math.max(0, duelWeight);
        }

        public int getPianoWeight() { return pianoWeight; }
        public void setPianoWeight(int w) { this.pianoWeight = Math.max(0, Math.min(1000, w)); }

        public int getDuelWeight() { return duelWeight; }
        public void setDuelWeight(int w) { this.duelWeight = Math.max(0, Math.min(1000, w)); }

        public JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("piano", pianoWeight);
            obj.addProperty("duel", duelWeight);
            return obj;
        }

        public void fromJson(JsonObject obj) {
            if (obj == null) return;
            if (obj.has("piano")) setPianoWeight(obj.get("piano").getAsInt());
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

    // Веса режимов по умолчанию (PIANO 65 / DUEL 35) и переопределения по тирам
    private final ModeWeightPair modeWeights = new ModeWeightPair(65, 35);
    private boolean useTierModeWeights = false;
    private final Map<String, ModeWeightPair> tierModeWeights = new LinkedHashMap<>();

    // Настройки режима DUEL («Дуэль-танец»)
    private boolean duelEnabled = true;
    private int duelApproachMs = 900;
    private double duelEdgeBandWidthPct = 12.0;
    private int duelMinGapMs = 120;
    private boolean duelLegacyRings = false;
    private boolean duelColorblindMode = false;
    private int duelVisualOffsetMs = 0;
    private boolean duelShowCenterFish = true;
    private final Map<String, Double> duelFeintRatios = new LinkedHashMap<>();
    private List<String> duelKeyNames = new ArrayList<>(List.of(
            "key.keyboard.left", "key.keyboard.up", "key.keyboard.down", "key.keyboard.right"
    ));

    // Окна попаданий (мс), масштабируемые по уровню XP игрока (start -> mid -> end)
    private double perfectWindowStartMs = 50.0;
    private double perfectWindowMidMs = 68.0;
    private double perfectWindowEndMs = 90.0;

    private double goodWindowStartMs = 110.0;
    private double goodWindowMidMs = 140.0;
    private double goodWindowEndMs = 175.0;

    // Комбо и множитель награды (максимум x2.0 по умолчанию)
    private double comboMultiplierStep = 0.05;
    private double maxRewardMultiplier = 2.0;

    // Пороги итоговой оценки
    private double successAccuracyThreshold = 0.55;
    private double perfectAccuracyThreshold = 0.90;
    private double perfectComboRatioThreshold = 0.80;
    private double perfectBonusDropChance = 1.0;

    // XP как ставка
    private int xpLossPerMiss = 8;
    private int baseCatchXp = 6;
    private int perfectBonusXp = 20;

    // Безопасность, прерывание и сеть
    private boolean abortOnDamage = true;
    private int sessionTimeoutMs = 60000;
    private int maxLatencyToleranceMs = 3500;
    private int minPressIntervalMs = 35;
    private int noteScrollTimeMs = 1450;

    // Оповещение в чат/actionbar о редком улове (по умолчанию выключено)
    private boolean announceRareCatch = false;

    // Маппинг окружения -> ванильный тембр note block
    private final Map<String, String> environmentTimbres = new LinkedHashMap<>();

    // Параметры паттернов по тирам
    private final Map<String, TierPatternConfig> tierPatterns = new LinkedHashMap<>();

    public FishingMinigameConfig() {
        initDefaults();
    }

    private void initDefaults() {
        environmentTimbres.clear();
        environmentTimbres.put("ocean", "bell");
        environmentTimbres.put("river", "harp");
        environmentTimbres.put("swamp", "bass");
        environmentTimbres.put("warm_water", "flute");
        environmentTimbres.put("cave", "chime");
        environmentTimbres.put("default", "harp");

        tierPatterns.clear();
        for (FishingCatchTier tier : FishingCatchTier.values()) {
            tierPatterns.put(tier.getConfigKey(), defaultTierPattern(tier));
        }

        tierModeWeights.clear();
        tierModeWeights.put(FishingCatchTier.JUNK.getConfigKey(), new ModeWeightPair(75, 25));
        tierModeWeights.put(FishingCatchTier.COMMON_FISH.getConfigKey(), new ModeWeightPair(65, 35));
        tierModeWeights.put(FishingCatchTier.TREASURE.getConfigKey(), new ModeWeightPair(50, 50));
        tierModeWeights.put(FishingCatchTier.RARE.getConfigKey(), new ModeWeightPair(35, 65));

        duelFeintRatios.clear();
        duelFeintRatios.put(FishingCatchTier.JUNK.getConfigKey(), 0.00);
        duelFeintRatios.put(FishingCatchTier.COMMON_FISH.getConfigKey(), 0.05);
        duelFeintRatios.put(FishingCatchTier.TREASURE.getConfigKey(), 0.18);
        duelFeintRatios.put(FishingCatchTier.RARE.getConfigKey(), 0.28);
    }

    public static TierPatternConfig defaultTierPattern(FishingCatchTier tier) {
        return switch (tier) {
            case JUNK -> new TierPatternConfig(false, 88.0, 10, 0.55, 0.05, false, 1.0, 0.05, 3);
            case COMMON_FISH -> new TierPatternConfig(true, 104.0, 10, 0.72, 0.10, false, 1.0, 0.06, 4);
            case TREASURE -> new TierPatternConfig(true, 120.0, 25, 0.85, 0.28, true, 1.14, 0.14, 4);
            case RARE -> new TierPatternConfig(true, 136.0, 45, 0.96, 0.42, true, 1.18, 0.20, 4);
        };
    }

    /**
     * Детерминированный выбор режима по сиду сессии и настроенным весам.
     * Если DUEL отключён или его вес 0 -> PIANO.
     * Если оба веса 0 -> PIANO (безопасный fallback).
     */
    public FishingMinigameMode selectModeForCatch(long seed, FishingCatchTier tier) {
        if (!duelEnabled) {
            return FishingMinigameMode.PIANO;
        }
        ModeWeightPair pair = (useTierModeWeights && tier != null)
                ? tierModeWeights.getOrDefault(tier.getConfigKey(), modeWeights)
                : modeWeights;

        int pianoW = Math.max(0, pair.getPianoWeight());
        int duelW = Math.max(0, pair.getDuelWeight());
        int total = pianoW + duelW;
        if (total <= 0 || duelW == 0) {
            return FishingMinigameMode.PIANO;
        }
        if (pianoW == 0) {
            return FishingMinigameMode.DUEL;
        }
        Random rng = new Random(seed ^ MODE_WEIGHT_SALT);
        int roll = rng.nextInt(total);
        return roll < pianoW ? FishingMinigameMode.PIANO : FishingMinigameMode.DUEL;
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
                k -> new ModeWeightPair(modeWeights.getPianoWeight(), modeWeights.getDuelWeight()));
    }

    public boolean isDuelEnabled() { return duelEnabled; }
    public void setDuelEnabled(boolean duelEnabled) { this.duelEnabled = duelEnabled; }

    public int getDuelApproachMs() { return duelApproachMs; }
    public void setDuelApproachMs(int v) { this.duelApproachMs = Math.max(300, Math.min(2500, v)); }

    public double getDuelEdgeBandWidthPct() { return duelEdgeBandWidthPct; }
    public void setDuelEdgeBandWidthPct(double v) { this.duelEdgeBandWidthPct = Math.max(5.0, Math.min(25.0, v)); }

    public int getDuelMinGapMs() { return duelMinGapMs; }
    public void setDuelMinGapMs(int v) { this.duelMinGapMs = Math.max(40, Math.min(400, v)); }

    public boolean isDuelLegacyRings() { return duelLegacyRings; }
    public void setDuelLegacyRings(boolean v) { this.duelLegacyRings = v; }

    public boolean isDuelColorblindMode() { return duelColorblindMode; }
    public void setDuelColorblindMode(boolean v) { this.duelColorblindMode = v; }

    public int getDuelVisualOffsetMs() { return duelVisualOffsetMs; }
    public void setDuelVisualOffsetMs(int v) { this.duelVisualOffsetMs = Math.max(-150, Math.min(150, v)); }

    public boolean isDuelShowCenterFish() { return duelShowCenterFish; }
    public void setDuelShowCenterFish(boolean v) { this.duelShowCenterFish = v; }

    public double getDuelFeintRatio(FishingCatchTier tier) {
        if (tier == null) return 0.05;
        return duelFeintRatios.getOrDefault(tier.getConfigKey(), 0.05);
    }

    public void setDuelFeintRatio(FishingCatchTier tier, double ratio) {
        if (tier != null) {
            duelFeintRatios.put(tier.getConfigKey(), Math.max(0.0, Math.min(0.65, ratio)));
        }
    }

    public String getDuelKeyName(int direction) {
        String[] fallback = {"key.keyboard.left", "key.keyboard.up", "key.keyboard.down", "key.keyboard.right"};
        if (direction >= 0 && direction < duelKeyNames.size()) {
            String val = duelKeyNames.get(direction);
            if (val != null && !val.isBlank()) {
                return normalizeKeyTranslationName(val);
            }
        }
        return fallback[Math.max(0, Math.min(direction, fallback.length - 1))];
    }

    public void setDuelKeyName(int direction, String keyName) {
        if (direction < 0 || direction >= 4 || keyName == null || keyName.isBlank()) return;
        while (duelKeyNames.size() < 4) {
            duelKeyNames.add("key.keyboard.unknown");
        }
        duelKeyNames.set(direction, normalizeKeyTranslationName(keyName));
    }

    private static String normalizeKeyTranslationName(String raw) {
        String trimmed = raw.trim().toLowerCase();
        if (trimmed.startsWith("key.keyboard.") || trimmed.startsWith("key.mouse.")) {
            return trimmed;
        }
        return "key.keyboard." + trimmed;
    }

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
        JsonObject root = new JsonObject();
        root.addProperty("configVersion", configVersion);
        root.addProperty("enabled", enabled);
        root.addProperty("allowInCreative", allowInCreative);
        root.addProperty("startCountdownSec", startCountdownSec);
        root.addProperty("autoStartOnBite", autoStartOnBite);
        root.addProperty("waterLostGraceTicks", waterLostGraceTicks);
        root.addProperty("laneCount", laneCount);

        JsonArray keysArr = new JsonArray();
        for (int code : laneKeyCodes) {
            keysArr.add(code);
        }
        root.add("laneKeyCodes", keysArr);

        // Веса режимов
        root.add("modeWeights", modeWeights.toJson());
        root.addProperty("useTierModeWeights", useTierModeWeights);
        JsonObject tierWeightsObj = new JsonObject();
        for (Map.Entry<String, ModeWeightPair> entry : tierModeWeights.entrySet()) {
            tierWeightsObj.add(entry.getKey(), entry.getValue().toJson());
        }
        root.add("tierModeWeights", tierWeightsObj);

        // Секция режима DUEL
        JsonObject duelObj = new JsonObject();
        duelObj.addProperty("enabled", duelEnabled);
        duelObj.addProperty("approachMs", duelApproachMs);
        duelObj.addProperty("edgeBandWidthPct", duelEdgeBandWidthPct);
        duelObj.addProperty("minGapMs", duelMinGapMs);
        duelObj.addProperty("legacyRings", duelLegacyRings);
        duelObj.addProperty("colorblindMode", duelColorblindMode);
        duelObj.addProperty("visualOffsetMs", duelVisualOffsetMs);
        duelObj.addProperty("showCenterFish", duelShowCenterFish);
        JsonObject feintObj = new JsonObject();
        for (Map.Entry<String, Double> entry : duelFeintRatios.entrySet()) {
            feintObj.addProperty(entry.getKey(), entry.getValue());
        }
        duelObj.add("feintRatio", feintObj);
        JsonArray duelKeysArr = new JsonArray();
        for (int i = 0; i < 4; i++) {
            duelKeysArr.add(getDuelKeyName(i));
        }
        duelObj.add("keys", duelKeysArr);
        root.add("duel", duelObj);

        root.addProperty("perfectWindowStartMs", perfectWindowStartMs);
        root.addProperty("perfectWindowMidMs", perfectWindowMidMs);
        root.addProperty("perfectWindowEndMs", perfectWindowEndMs);
        root.addProperty("goodWindowStartMs", goodWindowStartMs);
        root.addProperty("goodWindowMidMs", goodWindowMidMs);
        root.addProperty("goodWindowEndMs", goodWindowEndMs);

        root.addProperty("comboMultiplierStep", comboMultiplierStep);
        root.addProperty("maxRewardMultiplier", maxRewardMultiplier);

        root.addProperty("successAccuracyThreshold", successAccuracyThreshold);
        root.addProperty("perfectAccuracyThreshold", perfectAccuracyThreshold);
        root.addProperty("perfectComboRatioThreshold", perfectComboRatioThreshold);
        root.addProperty("perfectBonusDropChance", perfectBonusDropChance);

        root.addProperty("xpLossPerMiss", xpLossPerMiss);
        root.addProperty("baseCatchXp", baseCatchXp);
        root.addProperty("perfectBonusXp", perfectBonusXp);

        root.addProperty("abortOnDamage", abortOnDamage);
        root.addProperty("sessionTimeoutMs", sessionTimeoutMs);
        root.addProperty("maxLatencyToleranceMs", maxLatencyToleranceMs);
        root.addProperty("minPressIntervalMs", minPressIntervalMs);
        root.addProperty("noteScrollTimeMs", noteScrollTimeMs);
        root.addProperty("announceRareCatch", announceRareCatch);

        JsonObject timbresObj = new JsonObject();
        for (Map.Entry<String, String> entry : environmentTimbres.entrySet()) {
            timbresObj.addProperty(entry.getKey(), entry.getValue());
        }
        root.add("environmentTimbres", timbresObj);

        JsonObject tiersObj = new JsonObject();
        for (Map.Entry<String, TierPatternConfig> entry : tierPatterns.entrySet()) {
            tiersObj.add(entry.getKey(), entry.getValue().toJson());
        }
        root.add("tierPatterns", tiersObj);

        return root;
    }

    public void fromJson(JsonObject root) {
        if (root == null) return;

        int loadedVersion = root.has("configVersion") ? root.get("configVersion").getAsInt() : 1;

        if (root.has("enabled")) setEnabled(root.get("enabled").getAsBoolean());
        if (root.has("allowInCreative")) setAllowInCreative(root.get("allowInCreative").getAsBoolean());
        if (root.has("startCountdownSec")) setStartCountdownSec(root.get("startCountdownSec").getAsInt());
        if (root.has("autoStartOnBite")) setAutoStartOnBite(root.get("autoStartOnBite").getAsBoolean());
        if (root.has("waterLostGraceTicks")) setWaterLostGraceTicks(root.get("waterLostGraceTicks").getAsInt());
        if (root.has("laneCount")) setLaneCount(root.get("laneCount").getAsInt());

        if (root.has("laneKeyCodes") && root.get("laneKeyCodes").isJsonArray()) {
            List<Integer> parsed = new ArrayList<>();
            for (JsonElement el : root.getAsJsonArray("laneKeyCodes")) {
                if (el.isJsonPrimitive()) {
                    parsed.add(el.getAsInt());
                }
            }
            if (!parsed.isEmpty()) {
                laneKeyCodes = parsed;
            }
        }

        if (root.has("modeWeights") && root.get("modeWeights").isJsonObject()) {
            modeWeights.fromJson(root.getAsJsonObject("modeWeights"));
        }
        if (root.has("useTierModeWeights")) {
            setUseTierModeWeights(root.get("useTierModeWeights").getAsBoolean());
        }
        if (root.has("tierModeWeights") && root.get("tierModeWeights").isJsonObject()) {
            JsonObject twObj = root.getAsJsonObject("tierModeWeights");
            for (FishingCatchTier tier : FishingCatchTier.values()) {
                String key = tier.getConfigKey();
                if (twObj.has(key) && twObj.get(key).isJsonObject()) {
                    getTierModeWeight(tier).fromJson(twObj.getAsJsonObject(key));
                }
            }
        }

        if (root.has("duel") && root.get("duel").isJsonObject()) {
            JsonObject duelObj = root.getAsJsonObject("duel");
            if (duelObj.has("enabled")) {
                setDuelEnabled(duelObj.get("enabled").getAsBoolean());
            }
            if (duelObj.has("approachMs")) {
                setDuelApproachMs(duelObj.get("approachMs").getAsInt());
            }
            if (duelObj.has("edgeBandWidthPct")) {
                setDuelEdgeBandWidthPct(duelObj.get("edgeBandWidthPct").getAsDouble());
            }
            if (duelObj.has("minGapMs")) {
                setDuelMinGapMs(duelObj.get("minGapMs").getAsInt());
            }
            if (duelObj.has("legacyRings")) {
                setDuelLegacyRings(duelObj.get("legacyRings").getAsBoolean());
            }
            if (duelObj.has("colorblindMode")) {
                setDuelColorblindMode(duelObj.get("colorblindMode").getAsBoolean());
            }
            if (duelObj.has("visualOffsetMs")) {
                setDuelVisualOffsetMs(duelObj.get("visualOffsetMs").getAsInt());
            }
            if (duelObj.has("showCenterFish")) {
                setDuelShowCenterFish(duelObj.get("showCenterFish").getAsBoolean());
            }
            if (duelObj.has("feintRatio") && duelObj.get("feintRatio").isJsonObject()) {
                JsonObject feintObj = duelObj.getAsJsonObject("feintRatio");
                for (FishingCatchTier tier : FishingCatchTier.values()) {
                    String key = tier.getConfigKey();
                    if (feintObj.has(key) && feintObj.get(key).isJsonPrimitive()) {
                        setDuelFeintRatio(tier, feintObj.get(key).getAsDouble());
                    }
                }
            }
            if (duelObj.has("keys") && duelObj.get("keys").isJsonArray()) {
                JsonArray arr = duelObj.getAsJsonArray("keys");
                for (int i = 0; i < Math.min(4, arr.size()); i++) {
                    if (arr.get(i).isJsonPrimitive()) {
                        setDuelKeyName(i, arr.get(i).getAsString());
                    }
                }
            }
        }

        if (root.has("perfectWindowStartMs")) setPerfectWindowStartMs(root.get("perfectWindowStartMs").getAsDouble());
        if (root.has("perfectWindowMidMs")) setPerfectWindowMidMs(root.get("perfectWindowMidMs").getAsDouble());
        if (root.has("perfectWindowEndMs")) setPerfectWindowEndMs(root.get("perfectWindowEndMs").getAsDouble());
        if (root.has("goodWindowStartMs")) setGoodWindowStartMs(root.get("goodWindowStartMs").getAsDouble());
        if (root.has("goodWindowMidMs")) setGoodWindowMidMs(root.get("goodWindowMidMs").getAsDouble());
        if (root.has("goodWindowEndMs")) setGoodWindowEndMs(root.get("goodWindowEndMs").getAsDouble());

        if (root.has("comboMultiplierStep")) setComboMultiplierStep(root.get("comboMultiplierStep").getAsDouble());
        if (root.has("maxRewardMultiplier")) setMaxRewardMultiplier(root.get("maxRewardMultiplier").getAsDouble());

        if (root.has("successAccuracyThreshold")) setSuccessAccuracyThreshold(root.get("successAccuracyThreshold").getAsDouble());
        if (root.has("perfectAccuracyThreshold")) setPerfectAccuracyThreshold(root.get("perfectAccuracyThreshold").getAsDouble());
        if (root.has("perfectComboRatioThreshold")) setPerfectComboRatioThreshold(root.get("perfectComboRatioThreshold").getAsDouble());
        if (root.has("perfectBonusDropChance")) setPerfectBonusDropChance(root.get("perfectBonusDropChance").getAsDouble());

        if (root.has("xpLossPerMiss")) setXpLossPerMiss(root.get("xpLossPerMiss").getAsInt());
        if (root.has("baseCatchXp")) setBaseCatchXp(root.get("baseCatchXp").getAsInt());
        if (root.has("perfectBonusXp")) setPerfectBonusXp(root.get("perfectBonusXp").getAsInt());

        if (root.has("abortOnDamage")) setAbortOnDamage(root.get("abortOnDamage").getAsBoolean());
        if (root.has("sessionTimeoutMs")) setSessionTimeoutMs(root.get("sessionTimeoutMs").getAsInt());
        if (root.has("maxLatencyToleranceMs")) setMaxLatencyToleranceMs(root.get("maxLatencyToleranceMs").getAsInt());
        if (root.has("minPressIntervalMs")) setMinPressIntervalMs(root.get("minPressIntervalMs").getAsInt());
        if (root.has("noteScrollTimeMs")) setNoteScrollTimeMs(root.get("noteScrollTimeMs").getAsInt());
        if (root.has("announceRareCatch")) setAnnounceRareCatch(root.get("announceRareCatch").getAsBoolean());

        if (root.has("environmentTimbres") && root.get("environmentTimbres").isJsonObject()) {
            JsonObject timbresObj = root.getAsJsonObject("environmentTimbres");
            for (Map.Entry<String, JsonElement> entry : timbresObj.entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    setTimbreForEnvironment(entry.getKey(), entry.getValue().getAsString());
                }
            }
        }

        if (root.has("tierPatterns") && root.get("tierPatterns").isJsonObject()) {
            JsonObject tiersObj = root.getAsJsonObject("tierPatterns");
            for (FishingCatchTier tier : FishingCatchTier.values()) {
                String key = tier.getConfigKey();
                if (tiersObj.has(key) && tiersObj.get(key).isJsonObject()) {
                    TierPatternConfig tcfg = tierPatterns.get(key);
                    if (tcfg != null) {
                        tcfg.fromJson(tiersObj.getAsJsonObject(key));
                    }
                }
            }
        }

        // Миграция v1 -> v2 (тиры со старыми дефолтами) и v2 -> v3 (добавление DUEL и modeWeights без затирания ручных правок)
        if (loadedVersion < 2) {
            migrateV1ToV2(root);
        }
        this.configVersion = CURRENT_CONFIG_VERSION;
    }

    private void migrateV1ToV2(JsonObject root) {
        if (root.has("sessionTimeoutMs") && root.get("sessionTimeoutMs").getAsInt() == 45000) {
            setSessionTimeoutMs(60000);
        }

        migrateTierIfMatchesV1(FishingCatchTier.JUNK, 88.0, 15, 0.55, 0.05);
        migrateTierIfMatchesV1(FishingCatchTier.COMMON_FISH, 100.0, 17, 0.70, 0.08);
        migrateTierIfMatchesV1(FishingCatchTier.TREASURE, 118.0, 22, 0.85, 0.28);
        migrateTierIfMatchesV1(FishingCatchTier.RARE, 132.0, 26, 0.95, 0.40);
    }

    private void migrateTierIfMatchesV1(FishingCatchTier tier, double v1Bpm, int v1Duration,
                                        double v1Density, double v1Sync) {
        TierPatternConfig cur = tierPatterns.get(tier.getConfigKey());
        if (cur == null) return;
        if (cur.getDurationSec() == v1Duration
                && approxEquals(cur.getBpm(), v1Bpm)
                && approxEquals(cur.getNoteDensity(), v1Density)
                && approxEquals(cur.getSyncopationRatio(), v1Sync)) {
            tierPatterns.put(tier.getConfigKey(), defaultTierPattern(tier));
        }
    }

    private static boolean approxEquals(double a, double b) {
        return Math.abs(a - b) < 0.001;
    }
}
