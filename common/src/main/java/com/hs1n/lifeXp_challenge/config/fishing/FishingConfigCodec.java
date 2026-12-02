package com.hs1n.lifeXp_challenge.config.fishing;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Сериализация, десериализация JSON и безопасная миграция версий схемы FishingMinigameConfig (v1 -> v5).
 */
public final class FishingConfigCodec {

    private FishingConfigCodec() {}

    public static JsonObject toJson(FishingMinigameConfig cfg) {
        JsonObject root = new JsonObject();
        root.addProperty("configVersion", cfg.getConfigVersion());
        root.addProperty("enabled", cfg.isEnabled());
        root.addProperty("allowInCreative", cfg.isAllowInCreative());
        root.addProperty("startCountdownSec", cfg.getStartCountdownSec());
        root.addProperty("autoStartOnBite", cfg.isAutoStartOnBite());
        root.addProperty("waterLostGraceTicks", cfg.getWaterLostGraceTicks());
        root.addProperty("laneCount", cfg.getLaneCount());

        JsonArray keysArr = new JsonArray();
        for (int code : cfg.getLaneKeyCodes()) {
            keysArr.add(code);
        }
        root.add("laneKeyCodes", keysArr);

        // Веса режимов (piano / osu_circles / duel)
        root.add("modeWeights", cfg.getModeWeights().toJson());
        root.addProperty("useTierModeWeights", cfg.isUseTierModeWeights());
        JsonObject tierWeightsObj = new JsonObject();
        for (Map.Entry<String, FishingMinigameConfig.ModeWeightPair> entry : cfg.getTierModeWeights().entrySet()) {
            tierWeightsObj.add(entry.getKey(), entry.getValue().toJson());
        }
        root.add("tierModeWeights", tierWeightsObj);

        // Секция режима OSU_CIRCLES
        root.add("osu", cfg.getOsuSection().toJson());

        // Секция режима DUEL
        root.add("duel", cfg.getDuelSection().toJson());

        root.addProperty("perfectWindowStartMs", cfg.getPerfectWindowStartMs());
        root.addProperty("perfectWindowMidMs", cfg.getPerfectWindowMidMs());
        root.addProperty("perfectWindowEndMs", cfg.getPerfectWindowEndMs());
        root.addProperty("goodWindowStartMs", cfg.getGoodWindowStartMs());
        root.addProperty("goodWindowMidMs", cfg.getGoodWindowMidMs());
        root.addProperty("goodWindowEndMs", cfg.getGoodWindowEndMs());

        root.addProperty("comboMultiplierStep", cfg.getComboMultiplierStep());
        root.addProperty("maxRewardMultiplier", cfg.getMaxRewardMultiplier());

        root.addProperty("successAccuracyThreshold", cfg.getSuccessAccuracyThreshold());
        root.addProperty("perfectAccuracyThreshold", cfg.getPerfectAccuracyThreshold());
        root.addProperty("perfectComboRatioThreshold", cfg.getPerfectComboRatioThreshold());
        root.addProperty("perfectBonusDropChance", cfg.getPerfectBonusDropChance());

        root.addProperty("xpLossPerMiss", cfg.getXpLossPerMiss());
        root.addProperty("baseCatchXp", cfg.getBaseCatchXp());
        root.addProperty("perfectBonusXp", cfg.getPerfectBonusXp());

        root.addProperty("abortOnDamage", cfg.isAbortOnDamage());
        root.addProperty("sessionTimeoutMs", cfg.getSessionTimeoutMs());
        root.addProperty("maxLatencyToleranceMs", cfg.getMaxLatencyToleranceMs());
        root.addProperty("minPressIntervalMs", cfg.getMinPressIntervalMs());
        root.addProperty("noteScrollTimeMs", cfg.getNoteScrollTimeMs());
        root.addProperty("announceRareCatch", cfg.isAnnounceRareCatch());

        JsonObject timbresObj = new JsonObject();
        for (Map.Entry<String, String> entry : cfg.getEnvironmentTimbres().entrySet()) {
            timbresObj.addProperty(entry.getKey(), entry.getValue());
        }
        root.add("environmentTimbres", timbresObj);

        JsonObject tiersObj = new JsonObject();
        for (Map.Entry<String, FishingMinigameConfig.TierPatternConfig> entry : cfg.getTierPatterns().entrySet()) {
            tiersObj.add(entry.getKey(), entry.getValue().toJson());
        }
        root.add("tierPatterns", tiersObj);

        return root;
    }

    public static void fromJson(FishingMinigameConfig cfg, JsonObject root) {
        if (root == null) return;

        int loadedVersion = root.has("configVersion") ? root.get("configVersion").getAsInt() : 1;

        if (root.has("enabled")) cfg.setEnabled(root.get("enabled").getAsBoolean());
        if (root.has("allowInCreative")) cfg.setAllowInCreative(root.get("allowInCreative").getAsBoolean());
        if (root.has("startCountdownSec")) cfg.setStartCountdownSec(root.get("startCountdownSec").getAsInt());
        if (root.has("autoStartOnBite")) cfg.setAutoStartOnBite(root.get("autoStartOnBite").getAsBoolean());
        if (root.has("waterLostGraceTicks")) cfg.setWaterLostGraceTicks(root.get("waterLostGraceTicks").getAsInt());
        if (root.has("laneCount")) cfg.setLaneCount(root.get("laneCount").getAsInt());

        if (root.has("laneKeyCodes") && root.get("laneKeyCodes").isJsonArray()) {
            List<Integer> parsed = new ArrayList<>();
            for (JsonElement el : root.getAsJsonArray("laneKeyCodes")) {
                if (el.isJsonPrimitive()) {
                    parsed.add(el.getAsInt());
                }
            }
            if (!parsed.isEmpty()) {
                cfg.setLaneKeyCodes(parsed);
            }
        }

        if (root.has("modeWeights") && root.get("modeWeights").isJsonObject()) {
            cfg.getModeWeights().fromJson(root.getAsJsonObject("modeWeights"));
        }
        if (root.has("useTierModeWeights")) {
            cfg.setUseTierModeWeights(root.get("useTierModeWeights").getAsBoolean());
        }
        if (root.has("tierModeWeights") && root.get("tierModeWeights").isJsonObject()) {
            JsonObject twObj = root.getAsJsonObject("tierModeWeights");
            for (FishingCatchTier tier : FishingCatchTier.values()) {
                String key = tier.getConfigKey();
                if (twObj.has(key) && twObj.get(key).isJsonObject()) {
                    cfg.getTierModeWeight(tier).fromJson(twObj.getAsJsonObject(key));
                }
            }
        }

        if (root.has("osu") && root.get("osu").isJsonObject()) {
            cfg.getOsuSection().fromJson(root.getAsJsonObject("osu"));
        }

        if (root.has("duel") && root.get("duel").isJsonObject()) {
            cfg.getDuelSection().fromJson(root.getAsJsonObject("duel"));
        }

        if (root.has("perfectWindowStartMs")) cfg.setPerfectWindowStartMs(root.get("perfectWindowStartMs").getAsDouble());
        if (root.has("perfectWindowMidMs")) cfg.setPerfectWindowMidMs(root.get("perfectWindowMidMs").getAsDouble());
        if (root.has("perfectWindowEndMs")) cfg.setPerfectWindowEndMs(root.get("perfectWindowEndMs").getAsDouble());
        if (root.has("goodWindowStartMs")) cfg.setGoodWindowStartMs(root.get("goodWindowStartMs").getAsDouble());
        if (root.has("goodWindowMidMs")) cfg.setGoodWindowMidMs(root.get("goodWindowMidMs").getAsDouble());
        if (root.has("goodWindowEndMs")) cfg.setGoodWindowEndMs(root.get("goodWindowEndMs").getAsDouble());

        if (root.has("comboMultiplierStep")) cfg.setComboMultiplierStep(root.get("comboMultiplierStep").getAsDouble());
        if (root.has("maxRewardMultiplier")) cfg.setMaxRewardMultiplier(root.get("maxRewardMultiplier").getAsDouble());

        if (root.has("successAccuracyThreshold")) cfg.setSuccessAccuracyThreshold(root.get("successAccuracyThreshold").getAsDouble());
        if (root.has("perfectAccuracyThreshold")) cfg.setPerfectAccuracyThreshold(root.get("perfectAccuracyThreshold").getAsDouble());
        if (root.has("perfectComboRatioThreshold")) cfg.setPerfectComboRatioThreshold(root.get("perfectComboRatioThreshold").getAsDouble());
        if (root.has("perfectBonusDropChance")) cfg.setPerfectBonusDropChance(root.get("perfectBonusDropChance").getAsDouble());

        if (root.has("xpLossPerMiss")) cfg.setXpLossPerMiss(root.get("xpLossPerMiss").getAsInt());
        if (root.has("baseCatchXp")) cfg.setBaseCatchXp(root.get("baseCatchXp").getAsInt());
        if (root.has("perfectBonusXp")) cfg.setPerfectBonusXp(root.get("perfectBonusXp").getAsInt());

        if (root.has("abortOnDamage")) cfg.setAbortOnDamage(root.get("abortOnDamage").getAsBoolean());
        if (root.has("sessionTimeoutMs")) cfg.setSessionTimeoutMs(root.get("sessionTimeoutMs").getAsInt());
        if (root.has("maxLatencyToleranceMs")) cfg.setMaxLatencyToleranceMs(root.get("maxLatencyToleranceMs").getAsInt());
        if (root.has("minPressIntervalMs")) cfg.setMinPressIntervalMs(root.get("minPressIntervalMs").getAsInt());
        if (root.has("noteScrollTimeMs")) cfg.setNoteScrollTimeMs(root.get("noteScrollTimeMs").getAsInt());
        if (root.has("announceRareCatch")) cfg.setAnnounceRareCatch(root.get("announceRareCatch").getAsBoolean());

        if (root.has("environmentTimbres") && root.get("environmentTimbres").isJsonObject()) {
            JsonObject timbresObj = root.getAsJsonObject("environmentTimbres");
            for (Map.Entry<String, JsonElement> entry : timbresObj.entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    cfg.setTimbreForEnvironment(entry.getKey(), entry.getValue().getAsString());
                }
            }
        }

        if (root.has("tierPatterns") && root.get("tierPatterns").isJsonObject()) {
            JsonObject tiersObj = root.getAsJsonObject("tierPatterns");
            for (FishingCatchTier tier : FishingCatchTier.values()) {
                String key = tier.getConfigKey();
                if (tiersObj.has(key) && tiersObj.get(key).isJsonObject()) {
                    FishingMinigameConfig.TierPatternConfig tcfg = cfg.getTierPatterns().get(key);
                    if (tcfg != null) {
                        tcfg.fromJson(tiersObj.getAsJsonObject(key));
                    }
                }
            }
        }

        if (loadedVersion < 2) {
            migrateV1ToV2(cfg, root);
        }
        if (loadedVersion < 5) {
            migrateToV5(cfg, root);
        }
        cfg.setConfigVersion(FishingMinigameConfig.CURRENT_CONFIG_VERSION);
    }

    private static void migrateV1ToV2(FishingMinigameConfig cfg, JsonObject root) {
        if (root.has("sessionTimeoutMs") && root.get("sessionTimeoutMs").getAsInt() == 45000) {
            cfg.setSessionTimeoutMs(60000);
        }

        migrateTierIfMatchesV1(cfg, FishingCatchTier.JUNK, 88.0, 15, 0.55, 0.05);
        migrateTierIfMatchesV1(cfg, FishingCatchTier.COMMON_FISH, 100.0, 17, 0.70, 0.08);
        migrateTierIfMatchesV1(cfg, FishingCatchTier.TREASURE, 118.0, 22, 0.85, 0.28);
        migrateTierIfMatchesV1(cfg, FishingCatchTier.RARE, 132.0, 26, 0.95, 0.40);
    }

    /**
     * Миграция v1..v4 -> v5:
     * Переводит старые дефолтные веса (piano 65 / duel 35 без osu_circles) и дефолты DUEL
     * на новую схему по умолчанию (piano 65 / osu_circles 35 / duel 0, duel.enabled = false, duel.legacyRings = true),
     * не затирая пользовательские ручные настройки весов.
     */
    private static void migrateToV5(FishingMinigameConfig cfg, JsonObject root) {
        boolean hadOsuSection = root.has("osu") && root.get("osu").isJsonObject();
        JsonObject mwObj = (root.has("modeWeights") && root.get("modeWeights").isJsonObject())
                ? root.getAsJsonObject("modeWeights") : null;
        boolean hasExplicitOsuWeight = mwObj != null && mwObj.has("osu_circles");

        if (!hadOsuSection && !hasExplicitOsuWeight) {
            FishingMinigameConfig.ModeWeightPair mw = cfg.getModeWeights();
            if (mw.getPianoWeight() == 65 && mw.getDuelWeight() == 35) {
                mw.setOsuWeight(35);
                mw.setDuelWeight(0);
            }
            // Обновляем дефолтные веса по тирам, если они совпадали со старыми дефолтами v3/v4
            migrateTierWeightIfDefaultV4(cfg, root, FishingCatchTier.JUNK, 75, 25);
            migrateTierWeightIfDefaultV4(cfg, root, FishingCatchTier.COMMON_FISH, 65, 35);
            migrateTierWeightIfDefaultV4(cfg, root, FishingCatchTier.TREASURE, 50, 50);
            migrateTierWeightIfDefaultV4(cfg, root, FishingCatchTier.RARE, 35, 65);

            // Если секция duel имела старые дефолты v4 (enabled=true, legacyRings=false) — переводим на дефолты v5
            JsonObject duelObj = (root.has("duel") && root.get("duel").isJsonObject())
                    ? root.getAsJsonObject("duel") : null;
            if (duelObj != null) {
                boolean wasDefaultEnabled = !duelObj.has("enabled") || duelObj.get("enabled").getAsBoolean();
                boolean wasDefaultRings = !duelObj.has("legacyRings") || !duelObj.get("legacyRings").getAsBoolean();
                if (wasDefaultEnabled && mw.getDuelWeight() == 0) {
                    cfg.setDuelEnabled(false);
                }
                if (wasDefaultRings) {
                    cfg.setDuelLegacyRings(true);
                }
            }
        }
    }

    private static void migrateTierWeightIfDefaultV4(FishingMinigameConfig cfg, JsonObject root,
                                                     FishingCatchTier tier, int oldPiano, int oldDuel) {
        if (!root.has("tierModeWeights") || !root.get("tierModeWeights").isJsonObject()) return;
        JsonObject twRoot = root.getAsJsonObject("tierModeWeights");
        String key = tier.getConfigKey();
        if (!twRoot.has(key) || !twRoot.get(key).isJsonObject()) return;
        JsonObject entry = twRoot.getAsJsonObject(key);
        if (entry.has("osu_circles")) return;

        FishingMinigameConfig.ModeWeightPair pair = cfg.getTierModeWeight(tier);
        if (pair.getPianoWeight() == oldPiano && pair.getDuelWeight() == oldDuel) {
            pair.setOsuWeight(oldDuel);
            pair.setDuelWeight(0);
        }
    }

    private static void migrateTierIfMatchesV1(FishingMinigameConfig cfg, FishingCatchTier tier,
                                               double v1Bpm, int v1Duration,
                                               double v1Density, double v1Sync) {
        FishingMinigameConfig.TierPatternConfig cur = cfg.getTierPatterns().get(tier.getConfigKey());
        if (cur == null) return;
        if (cur.getDurationSec() == v1Duration
                && approxEquals(cur.getBpm(), v1Bpm)
                && approxEquals(cur.getNoteDensity(), v1Density)
                && approxEquals(cur.getSyncopationRatio(), v1Sync)) {
            cfg.getTierPatterns().put(tier.getConfigKey(), FishingConfigDefaults.defaultTierPattern(tier));
        }
    }

    private static boolean approxEquals(double a, double b) {
        return Math.abs(a - b) < 0.001;
    }
}
