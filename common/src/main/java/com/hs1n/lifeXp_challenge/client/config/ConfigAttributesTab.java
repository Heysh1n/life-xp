package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.AttributeConfigNode;
import com.hs1n.lifeXp_challenge.config.DifficultyDirection;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Вкладка YACL v3: «Атрибуты» (кривые start / mid / end по уровню XP).
 */
final class ConfigAttributesTab {

    private static final Map<String, String> ATTR_TRANSLATION_KEYS = new LinkedHashMap<>();

    static {
        ATTR_TRANSLATION_KEYS.put("max_health",               "lifexp.attr.max_health");
        ATTR_TRANSLATION_KEYS.put("movement_speed",           "lifexp.attr.movement_speed");
        ATTR_TRANSLATION_KEYS.put("attack_damage",            "lifexp.attr.attack_damage");
        ATTR_TRANSLATION_KEYS.put("attack_speed",             "lifexp.attr.attack_speed");
        ATTR_TRANSLATION_KEYS.put("armor_toughness",          "lifexp.attr.armor_toughness");
        ATTR_TRANSLATION_KEYS.put("knockback_resistance",     "lifexp.attr.knockback_resistance");
        ATTR_TRANSLATION_KEYS.put("block_interaction_range",  "lifexp.attr.block_interaction_range");
        ATTR_TRANSLATION_KEYS.put("entity_interaction_range", "lifexp.attr.entity_interaction_range");
        ATTR_TRANSLATION_KEYS.put("block_break_speed",        "lifexp.attr.block_break_speed");
        ATTR_TRANSLATION_KEYS.put("sneaking_speed",           "lifexp.attr.sneaking_speed");
        ATTR_TRANSLATION_KEYS.put("submerged_mining_speed",   "lifexp.attr.submerged_mining_speed");
        ATTR_TRANSLATION_KEYS.put("sweeping_damage_ratio",    "lifexp.attr.sweeping_damage_ratio");
        ATTR_TRANSLATION_KEYS.put("safe_fall_distance",       "lifexp.attr.safe_fall_distance");
        ATTR_TRANSLATION_KEYS.put("oxygen_bonus",             "lifexp.attr.oxygen_bonus");
        ATTR_TRANSLATION_KEYS.put("burning_time",             "lifexp.attr.burning_time");
    }

    private ConfigAttributesTab() {}

    static ConfigCategory buildAttributesCategory(LifeXpConfig config, LifeXpConfig defaults) {
        var attrCategory = ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.attributes"));

        for (Map.Entry<String, AttributeConfigNode> entry : config.getNodes().entrySet()) {
            String key               = entry.getKey();
            AttributeConfigNode node = entry.getValue();
            AttributeConfigNode def  = defaults.getNode(key);
            String translationKey    = ATTR_TRANSLATION_KEYS.getOrDefault(key, "lifexp.attr." + key);

            boolean isInverse = node.getDirection() == DifficultyDirection.INVERSE;

            var group = OptionGroup.createBuilder()
                    .name(Component.translatable(translationKey))
                    .description(OptionDescription.of(
                            Component.translatable("lifexp.config.attr.desc",
                                    Component.translatable(translationKey),
                                    Component.translatable(isInverse
                                            ? "lifexp.config.direction.inverse"
                                            : "lifexp.config.direction.direct"))));

            group.option(Option.<Double>createBuilder()
                    .name(Component.translatable("lifexp.config.attr.start"))
                    .description(OptionDescription.of(
                            Component.translatable("lifexp.config.attr.start.desc")))
                    .binding(def.getStartValue(), node::getStartValue, node::setStartValue)
                    .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                    .build());

            group.option(Option.<Double>createBuilder()
                    .name(Component.translatable("lifexp.config.attr.mid"))
                    .description(OptionDescription.of(
                            Component.translatable("lifexp.config.attr.mid.desc")))
                    .binding(def.getMidValue(), node::getMidValue, node::setMidValue)
                    .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                    .build());

            group.option(Option.<Double>createBuilder()
                    .name(Component.translatable("lifexp.config.attr.end"))
                    .description(OptionDescription.of(
                            Component.translatable("lifexp.config.attr.end.desc")))
                    .binding(def.getEndValue(), node::getEndValue, node::setEndValue)
                    .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                    .build());

            attrCategory.group(group.build());
        }

        return attrCategory.build();
    }
}
