package com.hs1n.lifeXp_challenge.config;

import com.google.gson.JsonObject;

public class FishingConfig {

    private boolean enabled = true;
    private boolean allowInCreative = false;
    private boolean autoStartOnBite = false;
    private boolean skipJunk = false;
    private boolean abortOnDamage = true;
    private boolean announceRareCatch = false;

    private double catchZoneStart = 0.24;
    private double catchZoneMid = 0.30;
    private double catchZoneEnd = 0.38;

    private double difficultyScale = 1.0;
    private double perfectBonusDropChance = 0.85;

    private int baseCatchXp = 6;
    private int perfectBonusXp = 20;
    private int xpLossOnFail = 10;

    private int waterLostGraceTicks = 20;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isAllowInCreative() { return allowInCreative; }
    public void setAllowInCreative(boolean allowInCreative) { this.allowInCreative = allowInCreative; }

    public boolean isAutoStartOnBite() { return autoStartOnBite; }
    public void setAutoStartOnBite(boolean autoStartOnBite) { this.autoStartOnBite = autoStartOnBite; }

    public boolean isSkipJunk() { return skipJunk; }
    public void setSkipJunk(boolean skipJunk) { this.skipJunk = skipJunk; }

    public boolean isAbortOnDamage() { return abortOnDamage; }
    public void setAbortOnDamage(boolean abortOnDamage) { this.abortOnDamage = abortOnDamage; }

    public boolean isAnnounceRareCatch() { return announceRareCatch; }
    public void setAnnounceRareCatch(boolean announceRareCatch) { this.announceRareCatch = announceRareCatch; }

    public double getCatchZoneStart() { return catchZoneStart; }
    public void setCatchZoneStart(double v) { this.catchZoneStart = clamp(v, 0.14, 0.50); }

    public double getCatchZoneMid() { return catchZoneMid; }
    public void setCatchZoneMid(double v) { this.catchZoneMid = clamp(v, 0.16, 0.55); }

    public double getCatchZoneEnd() { return catchZoneEnd; }
    public void setCatchZoneEnd(double v) { this.catchZoneEnd = clamp(v, 0.18, 0.60); }

    public double getDifficultyScale() { return difficultyScale; }
    public void setDifficultyScale(double v) { this.difficultyScale = clamp(v, 0.5, 2.0); }

    public double getPerfectBonusDropChance() { return perfectBonusDropChance; }
    public void setPerfectBonusDropChance(double v) { this.perfectBonusDropChance = clamp(v, 0.0, 1.0); }

    public int getBaseCatchXp() { return baseCatchXp; }
    public void setBaseCatchXp(int v) { this.baseCatchXp = clamp(v, 0, 1000); }

    public int getPerfectBonusXp() { return perfectBonusXp; }
    public void setPerfectBonusXp(int v) { this.perfectBonusXp = clamp(v, 0, 2000); }

    public int getXpLossOnFail() { return xpLossOnFail; }
    public void setXpLossOnFail(int v) { this.xpLossOnFail = clamp(v, 0, 1000); }

    public int getWaterLostGraceTicks() { return waterLostGraceTicks; }
    public void setWaterLostGraceTicks(int v) { this.waterLostGraceTicks = clamp(v, 1, 200); }

    public JsonObject toJson() {
        JsonObject obj = new JsonObject();
        obj.addProperty("enabled", enabled);
        obj.addProperty("allowInCreative", allowInCreative);
        obj.addProperty("autoStartOnBite", autoStartOnBite);
        obj.addProperty("skipJunk", skipJunk);
        obj.addProperty("abortOnDamage", abortOnDamage);
        obj.addProperty("announceRareCatch", announceRareCatch);
        obj.addProperty("catchZoneStart", catchZoneStart);
        obj.addProperty("catchZoneMid", catchZoneMid);
        obj.addProperty("catchZoneEnd", catchZoneEnd);
        obj.addProperty("difficultyScale", difficultyScale);
        obj.addProperty("perfectBonusDropChance", perfectBonusDropChance);
        obj.addProperty("baseCatchXp", baseCatchXp);
        obj.addProperty("perfectBonusXp", perfectBonusXp);
        obj.addProperty("xpLossOnFail", xpLossOnFail);
        obj.addProperty("waterLostGraceTicks", waterLostGraceTicks);
        return obj;
    }

    public void fromJson(JsonObject obj) {
        if (obj == null) return;
        if (obj.has("enabled")) setEnabled(obj.get("enabled").getAsBoolean());
        if (obj.has("allowInCreative")) setAllowInCreative(obj.get("allowInCreative").getAsBoolean());
        if (obj.has("autoStartOnBite")) setAutoStartOnBite(obj.get("autoStartOnBite").getAsBoolean());
        if (obj.has("skipJunk")) setSkipJunk(obj.get("skipJunk").getAsBoolean());
        if (obj.has("abortOnDamage")) setAbortOnDamage(obj.get("abortOnDamage").getAsBoolean());
        if (obj.has("announceRareCatch")) setAnnounceRareCatch(obj.get("announceRareCatch").getAsBoolean());
        if (obj.has("catchZoneStart")) setCatchZoneStart(obj.get("catchZoneStart").getAsDouble());
        if (obj.has("catchZoneMid")) setCatchZoneMid(obj.get("catchZoneMid").getAsDouble());
        if (obj.has("catchZoneEnd")) setCatchZoneEnd(obj.get("catchZoneEnd").getAsDouble());
        if (obj.has("difficultyScale")) setDifficultyScale(obj.get("difficultyScale").getAsDouble());
        if (obj.has("perfectBonusDropChance")) setPerfectBonusDropChance(obj.get("perfectBonusDropChance").getAsDouble());
        if (obj.has("baseCatchXp")) setBaseCatchXp(obj.get("baseCatchXp").getAsInt());
        if (obj.has("perfectBonusXp")) setPerfectBonusXp(obj.get("perfectBonusXp").getAsInt());
        if (obj.has("xpLossOnFail")) setXpLossOnFail(obj.get("xpLossOnFail").getAsInt());
        if (obj.has("waterLostGraceTicks")) setWaterLostGraceTicks(obj.get("waterLostGraceTicks").getAsInt());
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
