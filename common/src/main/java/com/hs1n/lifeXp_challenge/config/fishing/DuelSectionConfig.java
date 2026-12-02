package com.hs1n.lifeXp_challenge.config.fishing;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Секция настроек режима «Дуэль-танец» (JSON-ключ "duel" внутри секции "fishing").
 * Включает долю финтов, резервные клавиши и клиентские визуальные параметры подсветки краёв.
 */
public class DuelSectionConfig {

    private volatile boolean enabled = false;
    private int approachMs = 900;
    private double edgeBandWidthPct = 12.0;
    private int minGapMs = 120;
    private boolean legacyRings = true;
    private boolean colorblindMode = false;
    private int visualOffsetMs = 0;
    private boolean showCenterFish = true;
    private final Map<String, Double> feintRatios = new LinkedHashMap<>();
    private final List<String> keyNames = new ArrayList<>(List.of(
            "key.keyboard.left", "key.keyboard.up", "key.keyboard.down", "key.keyboard.right"
    ));

    public DuelSectionConfig() {
        initDefaults();
    }

    public void initDefaults() {
        feintRatios.clear();
        feintRatios.put(FishingCatchTier.JUNK.getConfigKey(), 0.00);
        feintRatios.put(FishingCatchTier.COMMON_FISH.getConfigKey(), 0.05);
        feintRatios.put(FishingCatchTier.TREASURE.getConfigKey(), 0.18);
        feintRatios.put(FishingCatchTier.RARE.getConfigKey(), 0.28);
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getApproachMs() { return approachMs; }
    public void setApproachMs(int v) { this.approachMs = Math.max(300, Math.min(2500, v)); }

    public double getEdgeBandWidthPct() { return edgeBandWidthPct; }
    public void setEdgeBandWidthPct(double v) { this.edgeBandWidthPct = Math.max(5.0, Math.min(25.0, v)); }

    public int getMinGapMs() { return minGapMs; }
    public void setMinGapMs(int v) { this.minGapMs = Math.max(40, Math.min(400, v)); }

    public boolean isLegacyRings() { return legacyRings; }
    public void setLegacyRings(boolean v) { this.legacyRings = v; }

    public boolean isColorblindMode() { return colorblindMode; }
    public void setColorblindMode(boolean v) { this.colorblindMode = v; }

    public int getVisualOffsetMs() { return visualOffsetMs; }
    public void setVisualOffsetMs(int v) { this.visualOffsetMs = Math.max(-150, Math.min(150, v)); }

    public boolean isShowCenterFish() { return showCenterFish; }
    public void setShowCenterFish(boolean v) { this.showCenterFish = v; }

    public double getFeintRatio(FishingCatchTier tier) {
        if (tier == null) return 0.05;
        return feintRatios.getOrDefault(tier.getConfigKey(), 0.05);
    }

    public void setFeintRatio(FishingCatchTier tier, double ratio) {
        if (tier != null) {
            feintRatios.put(tier.getConfigKey(), Math.max(0.0, Math.min(0.65, ratio)));
        }
    }

    public String getKeyName(int direction) {
        String[] fallback = {"key.keyboard.left", "key.keyboard.up", "key.keyboard.down", "key.keyboard.right"};
        if (direction >= 0 && direction < keyNames.size()) {
            String val = keyNames.get(direction);
            if (val != null && !val.isBlank()) {
                return normalizeKeyTranslationName(val);
            }
        }
        return fallback[Math.max(0, Math.min(direction, fallback.length - 1))];
    }

    public void setKeyName(int direction, String keyName) {
        if (direction < 0 || direction >= 4 || keyName == null || keyName.isBlank()) return;
        while (keyNames.size() < 4) {
            keyNames.add("key.keyboard.unknown");
        }
        keyNames.set(direction, normalizeKeyTranslationName(keyName));
    }

    private static String normalizeKeyTranslationName(String raw) {
        String trimmed = raw.trim().toLowerCase();
        if (trimmed.startsWith("key.keyboard.") || trimmed.startsWith("key.mouse.")) {
            return trimmed;
        }
        return "key.keyboard." + trimmed;
    }

    public JsonObject toJson() {
        JsonObject duelObj = new JsonObject();
        duelObj.addProperty("enabled", enabled);
        duelObj.addProperty("approachMs", approachMs);
        duelObj.addProperty("edgeBandWidthPct", edgeBandWidthPct);
        duelObj.addProperty("minGapMs", minGapMs);
        duelObj.addProperty("legacyRings", legacyRings);
        duelObj.addProperty("colorblindMode", colorblindMode);
        duelObj.addProperty("visualOffsetMs", visualOffsetMs);
        duelObj.addProperty("showCenterFish", showCenterFish);

        JsonObject feintObj = new JsonObject();
        for (Map.Entry<String, Double> entry : feintRatios.entrySet()) {
            feintObj.addProperty(entry.getKey(), entry.getValue());
        }
        duelObj.add("feintRatio", feintObj);

        JsonArray duelKeysArr = new JsonArray();
        for (int i = 0; i < 4; i++) {
            duelKeysArr.add(getKeyName(i));
        }
        duelObj.add("keys", duelKeysArr);
        return duelObj;
    }

    public void fromJson(JsonObject duelObj) {
        if (duelObj == null) return;
        if (duelObj.has("enabled")) setEnabled(duelObj.get("enabled").getAsBoolean());
        if (duelObj.has("approachMs")) setApproachMs(duelObj.get("approachMs").getAsInt());
        if (duelObj.has("edgeBandWidthPct")) setEdgeBandWidthPct(duelObj.get("edgeBandWidthPct").getAsDouble());
        if (duelObj.has("minGapMs")) setMinGapMs(duelObj.get("minGapMs").getAsInt());
        if (duelObj.has("legacyRings")) setLegacyRings(duelObj.get("legacyRings").getAsBoolean());
        if (duelObj.has("colorblindMode")) setColorblindMode(duelObj.get("colorblindMode").getAsBoolean());
        if (duelObj.has("visualOffsetMs")) setVisualOffsetMs(duelObj.get("visualOffsetMs").getAsInt());
        if (duelObj.has("showCenterFish")) setShowCenterFish(duelObj.get("showCenterFish").getAsBoolean());

        if (duelObj.has("feintRatio") && duelObj.get("feintRatio").isJsonObject()) {
            JsonObject feintObj = duelObj.getAsJsonObject("feintRatio");
            for (FishingCatchTier tier : FishingCatchTier.values()) {
                String key = tier.getConfigKey();
                if (feintObj.has(key) && feintObj.get(key).isJsonPrimitive()) {
                    setFeintRatio(tier, feintObj.get(key).getAsDouble());
                }
            }
        }
        if (duelObj.has("keys") && duelObj.get("keys").isJsonArray()) {
            JsonArray arr = duelObj.getAsJsonArray("keys");
            for (int i = 0; i < Math.min(4, arr.size()); i++) {
                if (arr.get(i).isJsonPrimitive()) {
                    setKeyName(i, arr.get(i).getAsString());
                }
            }
        }
    }
}
