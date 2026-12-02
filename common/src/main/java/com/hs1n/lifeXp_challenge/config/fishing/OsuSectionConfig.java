package com.hs1n.lifeXp_challenge.config.fishing;

import com.google.gson.JsonObject;

/**
 * Секция настроек режима «osu! Circles» (JSON-ключ "osu" внутри секции "fishing").
 */
public class OsuSectionConfig {

    private volatile boolean enabled = true;
    private int approachMs = 1000;
    private int circleRadiusPx = 22;
    private String keyPrimary = "key.keyboard.z";
    private String keySecondary = "key.keyboard.x";
    private boolean allowPianoKeys = true;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getApproachMs() { return approachMs; }
    public void setApproachMs(int v) { this.approachMs = Math.max(400, Math.min(2500, v)); }

    public int getCircleRadiusPx() { return circleRadiusPx; }
    public void setCircleRadiusPx(int v) { this.circleRadiusPx = Math.max(12, Math.min(42, v)); }

    public String getKeyPrimary() { return normalizeKeyTranslationName(keyPrimary, "key.keyboard.z"); }
    public void setKeyPrimary(String keyName) {
        if (keyName != null && !keyName.isBlank()) {
            this.keyPrimary = normalizeKeyTranslationName(keyName, "key.keyboard.z");
        }
    }

    public String getKeySecondary() { return normalizeKeyTranslationName(keySecondary, "key.keyboard.x"); }
    public void setKeySecondary(String keyName) {
        if (keyName != null && !keyName.isBlank()) {
            this.keySecondary = normalizeKeyTranslationName(keyName, "key.keyboard.x");
        }
    }

    public boolean isAllowPianoKeys() { return allowPianoKeys; }
    public void setAllowPianoKeys(boolean allowPianoKeys) { this.allowPianoKeys = allowPianoKeys; }

    private static String normalizeKeyTranslationName(String raw, String fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String trimmed = raw.trim().toLowerCase();
        if (trimmed.startsWith("key.keyboard.") || trimmed.startsWith("key.mouse.")) {
            return trimmed;
        }
        return "key.keyboard." + trimmed;
    }

    public JsonObject toJson() {
        JsonObject osuObj = new JsonObject();
        osuObj.addProperty("enabled", enabled);
        osuObj.addProperty("approachMs", approachMs);
        osuObj.addProperty("circleRadiusPx", circleRadiusPx);
        osuObj.addProperty("keyPrimary", getKeyPrimary());
        osuObj.addProperty("keySecondary", getKeySecondary());
        osuObj.addProperty("allowPianoKeys", allowPianoKeys);
        return osuObj;
    }

    public void fromJson(JsonObject osuObj) {
        if (osuObj == null) return;
        if (osuObj.has("enabled")) setEnabled(osuObj.get("enabled").getAsBoolean());
        if (osuObj.has("approachMs")) setApproachMs(osuObj.get("approachMs").getAsInt());
        if (osuObj.has("circleRadiusPx")) setCircleRadiusPx(osuObj.get("circleRadiusPx").getAsInt());
        if (osuObj.has("keyPrimary")) setKeyPrimary(osuObj.get("keyPrimary").getAsString());
        if (osuObj.has("keySecondary")) setKeySecondary(osuObj.get("keySecondary").getAsString());
        if (osuObj.has("allowPianoKeys")) setAllowPianoKeys(osuObj.get("allowPianoKeys").getAsBoolean());
    }
}
