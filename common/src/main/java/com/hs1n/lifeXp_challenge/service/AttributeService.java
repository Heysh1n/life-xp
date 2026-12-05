package com.hs1n.lifeXp_challenge.service;

import com.hs1n.lifeXp_challenge.config.AttributeConfigNode;
import com.hs1n.lifeXp_challenge.config.FormulaMode;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import net.minecraft.core.Holder;
//? if >= 26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;*/
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AttributeService {

    private static final String MOD_ID = "life_xp_challenge";
    private static final Map<String, Holder<Attribute>> ATTRIBUTE_MAP = new LinkedHashMap<>();
    private static final Map<UUID, Integer> LAST_LEVEL_CACHE = new ConcurrentHashMap<>();

    static {
        ATTRIBUTE_MAP.put("max_health",               Attributes.MAX_HEALTH);
        ATTRIBUTE_MAP.put("movement_speed",           Attributes.MOVEMENT_SPEED);
        ATTRIBUTE_MAP.put("attack_damage",            Attributes.ATTACK_DAMAGE);
        ATTRIBUTE_MAP.put("attack_speed",             Attributes.ATTACK_SPEED);
        ATTRIBUTE_MAP.put("armor_toughness",          Attributes.ARMOR_TOUGHNESS);
        ATTRIBUTE_MAP.put("knockback_resistance",     Attributes.KNOCKBACK_RESISTANCE);
        ATTRIBUTE_MAP.put("block_interaction_range",  Attributes.BLOCK_INTERACTION_RANGE);
        ATTRIBUTE_MAP.put("entity_interaction_range", Attributes.ENTITY_INTERACTION_RANGE);
        ATTRIBUTE_MAP.put("block_break_speed",        Attributes.BLOCK_BREAK_SPEED);
        ATTRIBUTE_MAP.put("sneaking_speed",           Attributes.SNEAKING_SPEED);
        ATTRIBUTE_MAP.put("submerged_mining_speed",   Attributes.SUBMERGED_MINING_SPEED);
        ATTRIBUTE_MAP.put("sweeping_damage_ratio",    Attributes.SWEEPING_DAMAGE_RATIO);
        ATTRIBUTE_MAP.put("safe_fall_distance",       Attributes.SAFE_FALL_DISTANCE);
        ATTRIBUTE_MAP.put("oxygen_bonus",             Attributes.OXYGEN_BONUS);
        ATTRIBUTE_MAP.put("burning_time",             Attributes.BURNING_TIME);
    }

    private AttributeService() {}

    public static void clearCache(UUID uuid) {
        if (uuid != null) LAST_LEVEL_CACHE.remove(uuid);
    }

    public static void clearAllCache() {
        LAST_LEVEL_CACHE.clear();
    }

    public static double interpolate(AttributeConfigNode node, int level, int maxLevel) {
        if (node.getFormulaMode() == FormulaMode.FORMULA) {
            if (level <= 0) return node.getFormulaBase();
            return node.getFormulaBase() + Math.pow(level * node.getFormulaMultiplier(), node.getFormulaExponent());
        }
        return interpolate(node.getStartValue(), node.getMidValue(), node.getEndValue(), level, maxLevel);
    }

    public static double interpolate(double startVal, double midVal, double endVal, int level, int maxLevel) {
        if (maxLevel <= 0) maxLevel = 1;
        if (level <= 0) return startVal;
        if (level >= maxLevel) return endVal;

        int half = Math.max(1, maxLevel / 2);
        if (level <= half) {
            double t = (double) level / half;
            return startVal + (midVal - startVal) * t;
        }
        double t = (double) (level - half) / (maxLevel - half);
        return midVal + (endVal - midVal) * t;
    }

//? if >= 26.1 {
    private static Identifier modifierId(String attrKey) {
        return Identifier.fromNamespaceAndPath(MOD_ID, "xp_scaling_" + attrKey);
    }
//?} else {
  /*private static ResourceLocation modifierId(String attrKey) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, "xp_scaling_" + attrKey);
    }*/
//?}

    public static void recalculate(Player player) {
        recalculate(player, false);
    }

    public static void recalculate(Player player, boolean force) {
        if (player == null) return;
        int level = player.experienceLevel;
        UUID uuid = player.getUUID();

        if (!force) {
            Integer cached = LAST_LEVEL_CACHE.get(uuid);
            if (cached != null && cached == level) return;
        }
        LAST_LEVEL_CACHE.put(uuid, level);

        LifeXpConfig config = LifeXpConfig.INSTANCE;
        int maxLevel = config.getMaxLevel();

        for (Map.Entry<String, Holder<Attribute>> entry : ATTRIBUTE_MAP.entrySet()) {
            String key = entry.getKey();
            AttributeConfigNode node = config.getNode(key);
            if (node == null) continue;

            AttributeInstance instance = player.getAttribute(entry.getValue());
            if (instance == null) continue;

            double value = interpolate(node, level, maxLevel);
            var id = modifierId(key);
            instance.removeModifier(id);
            if (value != 0.0) {
                instance.addPermanentModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
            }
        }

        double maxHp = player.getAttributeValue(Attributes.MAX_HEALTH);
        if (player.getHealth() > maxHp) {
            player.setHealth((float) maxHp);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            MilestoneService.checkMilestones(serverPlayer);
        }
    }
}
