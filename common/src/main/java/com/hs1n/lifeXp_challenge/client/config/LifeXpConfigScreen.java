package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.AttributeConfigNode;
import com.hs1n.lifeXp_challenge.config.DifficultyDirection;
import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpPresets;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import dev.isxander.yacl3.api.*;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Экран конфигурации YACL v3.
 * Категория «Пресеты» — 4 кнопки быстрых шаблонов.
 * Категория «Общие» — maxLevel, координаты смерти, налог опыта при смерти + настройки тумана.
 * Категория «Атрибуты» — группы по 3 поля ввода (start / mid / end).
 * Весь текст через Component.translatable() для мультиязычности.
 */
public class LifeXpConfigScreen {

    // ── Локализованные ключи атрибутов ─────────────────────────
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

    public static Screen create(Screen parent) {
        LifeXpConfig config   = LifeXpConfig.INSTANCE;
        LifeXpConfig defaults = new LifeXpConfig();

        boolean isSingleplayer = Minecraft.getInstance().hasSingleplayerServer();

        var builder = YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("lifexp.config.title"))
                .save(LifeXpConfig::save);

        // ════════════════════════════════════════════════════════
        //  Категория 0 — Пресеты
        // ════════════════════════════════════════════════════════
        builder.category(ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.presets"))
                .group(OptionGroup.createBuilder()
                        .name(Component.translatable("lifexp.config.presets.group"))
                        .description(OptionDescription.of(
                                Component.translatable("lifexp.config.presets.description")))

                        // ── Пресет 1: LIFE-XP CORE ──
                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.core"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.core.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyCore))
                                .available(isSingleplayer)
                                .build())

                        // ── Пресет 2: Vanilla+ ──
                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.vanilla_plus"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.vanilla_plus.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyVanillaPlus))
                                .available(isSingleplayer)
                                .build())

                        // ── Пресет 3: BabyMode ──
                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.baby_mode"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.baby_mode.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyBabyMode))
                                .available(isSingleplayer)
                                .build())

                        // ── Пресет 4: Real Hardcore ──
                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.real_hardcore"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.real_hardcore.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyRealHardcore))
                                .available(isSingleplayer)
                                .build())

                        // ── Пресет 5: Core (No Streaks) ──
                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.core_no_streaks"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.core_no_streaks.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyCoreNoStreaks))
                                .available(isSingleplayer)
                                .build())

                        // ── Пресет 6: Purist ──
                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.purist"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.purist.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyPurist))
                                .available(isSingleplayer)
                                .build())

                        .build())
                .build());

        // ════════════════════════════════════════════════════════
        //  Категория 1 — Общие + Визуальные эффекты
        // ════════════════════════════════════════════════════════
        builder.category(ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.general"))

                // ── Прогрессия ──
                .group(OptionGroup.createBuilder()
                        .name(Component.translatable("lifexp.config.general.progression"))
                        .description(OptionDescription.of(
                                Component.translatable("lifexp.config.general.progression.desc")))
                        .option(Option.<Integer>createBuilder()
                                .name(Component.translatable("lifexp.config.general.max_level"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.general.max_level.desc")))
                                .binding(defaults.getMaxLevel(), config::getMaxLevel, config::setMaxLevel)
                                .controller(opt -> IntegerFieldControllerBuilder.create(opt))
                                .build())
                        .option(Option.<Double>createBuilder()
                                .name(Component.translatable("lifexp.config.general.death_xp_tax"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.general.death_xp_tax.desc")))
                                .binding(defaults.getDeathXpTax(), config::getDeathXpTax, config::setDeathXpTax)
                                .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 1.0).step(0.05))
                                .build())
                        .option(Option.<Boolean>createBuilder()
                                .name(Component.translatable("lifexp.config.general.death_coords"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.general.death_coords.desc")))
                                .binding(defaults.isShowDeathCoordinates(), config::isShowDeathCoordinates, config::setShowDeathCoordinates)
                                .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                                .build())
                        .option(Option.<Boolean>createBuilder()
                                .name(Component.translatable("lifexp.config.general.lock_preset"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.general.lock_preset.desc")))
                                .binding(defaults.isLockPresetAfterSelection(), config::isLockPresetAfterSelection, config::setLockPresetAfterSelection)
                                .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                                .build())
                        .option(Option.<Boolean>createBuilder()
                                .name(Component.translatable("lifexp.config.general.kill_streak"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.general.kill_streak.desc")))
                                .binding(defaults.isEnableKillStreak(), config::isEnableKillStreak, config::setEnableKillStreak)
                                .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                                .build())
                        .build())

                // ── Визуальные эффекты (Visuals) ──
                .group(OptionGroup.createBuilder()
                        .name(Component.translatable("lifexp.config.general.visuals"))
                        .description(OptionDescription.of(
                                Component.translatable("lifexp.config.general.visuals.desc")))
                        .option(Option.<Boolean>createBuilder()
                                .name(Component.translatable("lifexp.config.general.show_hud_bubbles"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.general.show_hud_bubbles.desc")))
                                .binding(defaults.isShowHudBubbles(), config::isShowHudBubbles, config::setShowHudBubbles)
                                .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                                .build())
                        .build())
                .build());

        // ════════════════════════════════════════════════════════
        //  Категория 2 — Атрибуты
        // ════════════════════════════════════════════════════════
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

            // ── startValue ──
            group.option(Option.<Double>createBuilder()
                    .name(Component.translatable("lifexp.config.attr.start"))
                    .description(OptionDescription.of(
                            Component.translatable("lifexp.config.attr.start.desc")))
                    .binding(def.getStartValue(), node::getStartValue, node::setStartValue)
                    .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                    .build());

            // ── midValue ──
            group.option(Option.<Double>createBuilder()
                    .name(Component.translatable("lifexp.config.attr.mid"))
                    .description(OptionDescription.of(
                            Component.translatable("lifexp.config.attr.mid.desc")))
                    .binding(def.getMidValue(), node::getMidValue, node::setMidValue)
                    .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                    .build());

            // ── endValue ──
            group.option(Option.<Double>createBuilder()
                    .name(Component.translatable("lifexp.config.attr.end"))
                    .description(OptionDescription.of(
                            Component.translatable("lifexp.config.attr.end.desc")))
                    .binding(def.getEndValue(), node::getEndValue, node::setEndValue)
                    .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                    .build());

            attrCategory.group(group.build());
        }

        builder.category(attrCategory.build());

        // ════════════════════════════════════════════════════════
        //  Категория 3 — Ритм-рыбалка (Fishing Minigame)
        // ════════════════════════════════════════════════════════
        FishingMinigameConfig fCfg = config.getFishing();
        FishingMinigameConfig fDef = defaults.getFishing();

        var fishingCategory = ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.fishing"));

        // ── Основные настройки рыбалки ──
        fishingCategory.group(OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.general"))
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.enabled"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.enabled.desc")))
                        .binding(fDef.isEnabled(), fCfg::isEnabled, fCfg::setEnabled)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.allow_in_creative"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.allow_in_creative.desc")))
                        .binding(fDef.isAllowInCreative(), fCfg::isAllowInCreative, fCfg::setAllowInCreative)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.start_countdown"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.start_countdown.desc")))
                        .binding(fDef.getStartCountdownSec(), fCfg::getStartCountdownSec, fCfg::setStartCountdownSec)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 10).step(1))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.auto_start_on_bite"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.auto_start_on_bite.desc")))
                        .binding(fDef.isAutoStartOnBite(), fCfg::isAutoStartOnBite, fCfg::setAutoStartOnBite)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.water_lost_grace"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.water_lost_grace.desc")))
                        .binding(fDef.getWaterLostGraceTicks(), fCfg::getWaterLostGraceTicks, fCfg::setWaterLostGraceTicks)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(1, 100).step(1))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.lane_count"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.lane_count.desc")))
                        .binding(fDef.getLaneCount(), fCfg::getLaneCount, fCfg::setLaneCount)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(2, 6).step(1))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.note_scroll_ms"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.note_scroll_ms.desc")))
                        .binding(fDef.getNoteScrollTimeMs(), fCfg::getNoteScrollTimeMs, fCfg::setNoteScrollTimeMs)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(700, 3000).step(50))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.abort_on_damage"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.abort_on_damage.desc")))
                        .binding(fDef.isAbortOnDamage(), fCfg::isAbortOnDamage, fCfg::setAbortOnDamage)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.announce_rare"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.announce_rare.desc")))
                        .binding(fDef.isAnnounceRareCatch(), fCfg::isAnnounceRareCatch, fCfg::setAnnounceRareCatch)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .build());

        // ── Окна попаданий (мс) и масштабирование по уровню XP ──
        fishingCategory.group(OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.windows"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.group.windows.desc")))
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_start"))
                        .binding(fDef.getPerfectWindowStartMs(), fCfg::getPerfectWindowStartMs, fCfg::setPerfectWindowStartMs)
                        .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_mid"))
                        .binding(fDef.getPerfectWindowMidMs(), fCfg::getPerfectWindowMidMs, fCfg::setPerfectWindowMidMs)
                        .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_end"))
                        .binding(fDef.getPerfectWindowEndMs(), fCfg::getPerfectWindowEndMs, fCfg::setPerfectWindowEndMs)
                        .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.good_start"))
                        .binding(fDef.getGoodWindowStartMs(), fCfg::getGoodWindowStartMs, fCfg::setGoodWindowStartMs)
                        .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.good_mid"))
                        .binding(fDef.getGoodWindowMidMs(), fCfg::getGoodWindowMidMs, fCfg::setGoodWindowMidMs)
                        .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.good_end"))
                        .binding(fDef.getGoodWindowEndMs(), fCfg::getGoodWindowEndMs, fCfg::setGoodWindowEndMs)
                        .controller(opt -> DoubleFieldControllerBuilder.create(opt))
                        .build())
                .build());

        // ── Награды, комбо и XP-ставки ──
        fishingCategory.group(OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.rewards"))
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.xp_loss_miss"))
                        .binding(fDef.getXpLossPerMiss(), fCfg::getXpLossPerMiss, fCfg::setXpLossPerMiss)
                        .controller(opt -> IntegerFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.base_catch_xp"))
                        .binding(fDef.getBaseCatchXp(), fCfg::getBaseCatchXp, fCfg::setBaseCatchXp)
                        .controller(opt -> IntegerFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_bonus_xp"))
                        .binding(fDef.getPerfectBonusXp(), fCfg::getPerfectBonusXp, fCfg::setPerfectBonusXp)
                        .controller(opt -> IntegerFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.combo_step"))
                        .binding(fDef.getComboMultiplierStep(), fCfg::getComboMultiplierStep, fCfg::setComboMultiplierStep)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 0.25).step(0.01))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.max_multiplier"))
                        .binding(fDef.getMaxRewardMultiplier(), fCfg::getMaxRewardMultiplier, fCfg::setMaxRewardMultiplier)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(1.0, 4.0).step(0.1))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.success_acc"))
                        .binding(fDef.getSuccessAccuracyThreshold(), fCfg::getSuccessAccuracyThreshold, fCfg::setSuccessAccuracyThreshold)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.2, 0.9).step(0.05))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_acc"))
                        .binding(fDef.getPerfectAccuracyThreshold(), fCfg::getPerfectAccuracyThreshold, fCfg::setPerfectAccuracyThreshold)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.6, 1.0).step(0.02))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_combo"))
                        .binding(fDef.getPerfectComboRatioThreshold(), fCfg::getPerfectComboRatioThreshold, fCfg::setPerfectComboRatioThreshold)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 1.0).step(0.05))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_bonus_drop"))
                        .binding(fDef.getPerfectBonusDropChance(), fCfg::getPerfectBonusDropChance, fCfg::setPerfectBonusDropChance)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 1.0).step(0.05))
                        .build())
                .build());

        // ── Сеть и античит ──
        fishingCategory.group(OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.network"))
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.session_timeout"))
                        .binding(fDef.getSessionTimeoutMs(), fCfg::getSessionTimeoutMs, fCfg::setSessionTimeoutMs)
                        .controller(opt -> IntegerFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.latency_tolerance"))
                        .binding(fDef.getMaxLatencyToleranceMs(), fCfg::getMaxLatencyToleranceMs, fCfg::setMaxLatencyToleranceMs)
                        .controller(opt -> IntegerFieldControllerBuilder.create(opt))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.min_press_interval"))
                        .binding(fDef.getMinPressIntervalMs(), fCfg::getMinPressIntervalMs, fCfg::setMinPressIntervalMs)
                        .controller(opt -> IntegerFieldControllerBuilder.create(opt))
                        .build())
                .build());

        // ── Тембры по окружению ──
        var timbreGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.timbres"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.group.timbres.desc")));
        for (String envKey : new String[]{"ocean", "river", "swamp", "warm_water", "cave", "default"}) {
            timbreGroup.option(Option.<String>createBuilder()
                    .name(Component.translatable("lifexp.config.fishing.env." + envKey))
                    .binding(fDef.getTimbreForEnvironment(envKey),
                            () -> fCfg.getTimbreForEnvironment(envKey),
                            val -> fCfg.setTimbreForEnvironment(envKey, val))
                    .controller(StringControllerBuilder::create)
                    .build());
        }
        fishingCategory.group(timbreGroup.build());

        // ── Параметры паттернов по тирам ──
        for (FishingCatchTier tier : FishingCatchTier.values()) {
            FishingMinigameConfig.TierPatternConfig tCfg = fCfg.getTierPattern(tier);
            FishingMinigameConfig.TierPatternConfig tDef = fDef.getTierPattern(tier);
            fishingCategory.group(OptionGroup.createBuilder()
                    .name(Component.translatable(tier.getTranslationKey()))
                    .collapsed(true)
                    .option(Option.<Boolean>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.enabled"))
                            .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.tier.enabled.desc")))
                            .binding(tDef.isEnabled(), tCfg::isEnabled, tCfg::setEnabled)
                            .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                            .build())
                    .option(Option.<Double>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.bpm"))
                            .binding(tDef.getBpm(), tCfg::getBpm, tCfg::setBpm)
                            .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(60.0, 200.0).step(2.0))
                            .build())
                    .option(Option.<Integer>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.duration"))
                            .binding(tDef.getDurationSec(), tCfg::getDurationSec, tCfg::setDurationSec)
                            .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(8, 60).step(1))
                            .build())
                    .option(Option.<Double>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.density"))
                            .binding(tDef.getNoteDensity(), tCfg::getNoteDensity, tCfg::setNoteDensity)
                            .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.3, 1.3).step(0.05))
                            .build())
                    .option(Option.<Double>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.syncopation"))
                            .binding(tDef.getSyncopationRatio(), tCfg::getSyncopationRatio, tCfg::setSyncopationRatio)
                            .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 0.8).step(0.05))
                            .build())
                    .option(Option.<Boolean>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.tempo_changes"))
                            .binding(tDef.isTempoChanges(), tCfg::isTempoChanges, tCfg::setTempoChanges)
                            .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                            .build())
                    .option(Option.<Double>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.trap_pause"))
                            .binding(tDef.getTrapPauseChance(), tCfg::getTrapPauseChance, tCfg::setTrapPauseChance)
                            .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 0.4).step(0.02))
                            .build())
                    .option(Option.<Integer>createBuilder()
                            .name(Component.translatable("lifexp.config.fishing.tier.active_lanes"))
                            .binding(tDef.getActiveLanes(), tCfg::getActiveLanes, tCfg::setActiveLanes)
                            .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(1, 6).step(1))
                            .build())
                    .build());
        }

        builder.category(fishingCategory.build());

        // ════════════════════════════════════════════════════════
        //  Категория 4 — Режимы рыбалки и «Дуэль-танец» (DUEL)
        // ════════════════════════════════════════════════════════
        var duelCategory = ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.fishing_duel"));

        // ── Веса режимов и включение DUEL ──
        var weightsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.weights"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.weights.desc")))
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.enabled"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.enabled.desc")))
                        .binding(fDef.isDuelEnabled(), fCfg::isDuelEnabled, fCfg::setDuelEnabled)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.weight_piano"))
                        .binding(fDef.getModeWeights().getPianoWeight(),
                                () -> fCfg.getModeWeights().getPianoWeight(),
                                v -> fCfg.getModeWeights().setPianoWeight(v))
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 100).step(5))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.weight_duel"))
                        .binding(fDef.getModeWeights().getDuelWeight(),
                                () -> fCfg.getModeWeights().getDuelWeight(),
                                v -> fCfg.getModeWeights().setDuelWeight(v))
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 100).step(5))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.use_tier_weights"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.use_tier_weights.desc")))
                        .binding(fDef.isUseTierModeWeights(), fCfg::isUseTierModeWeights, fCfg::setUseTierModeWeights)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build());
        duelCategory.group(weightsGroup.build());

        // ── Переопределение весов по тирам ──
        var tierWeightsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.tier_weights"))
                .collapsed(true);
        for (FishingCatchTier tier : FishingCatchTier.values()) {
            FishingMinigameConfig.ModeWeightPair twCfg = fCfg.getTierModeWeight(tier);
            FishingMinigameConfig.ModeWeightPair twDef = fDef.getTierModeWeight(tier);
            tierWeightsGroup.option(Option.<Integer>createBuilder()
                    .name(Component.translatable("lifexp.config.fishing.duel.tier_weight_piano",
                            Component.translatable(tier.getTranslationKey())))
                    .binding(twDef.getPianoWeight(), twCfg::getPianoWeight, twCfg::setPianoWeight)
                    .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 100).step(5))
                    .build());
            tierWeightsGroup.option(Option.<Integer>createBuilder()
                    .name(Component.translatable("lifexp.config.fishing.duel.tier_weight_duel",
                            Component.translatable(tier.getTranslationKey())))
                    .binding(twDef.getDuelWeight(), twCfg::getDuelWeight, twCfg::setDuelWeight)
                    .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 100).step(5))
                    .build());
        }
        duelCategory.group(tierWeightsGroup.build());

        // ── Доля финтов по тирам ──
        var feintsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.feints"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.feints.desc")));
        for (FishingCatchTier tier : FishingCatchTier.values()) {
            feintsGroup.option(Option.<Double>createBuilder()
                    .name(Component.translatable("lifexp.config.fishing.duel.feint_ratio",
                            Component.translatable(tier.getTranslationKey())))
                    .binding(fDef.getDuelFeintRatio(tier),
                            () -> fCfg.getDuelFeintRatio(tier),
                            v -> fCfg.setDuelFeintRatio(tier, v))
                    .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 0.65).step(0.02))
                    .build());
        }
        duelCategory.group(feintsGroup.build());

        // ── Визуал и калибровка Дуэли (подсветка краёв экрана) ──
        var duelVisualsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.visuals"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.visuals.desc")))
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.approach_ms"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.approach_ms.desc")))
                        .binding(fDef.getDuelApproachMs(), fCfg::getDuelApproachMs, fCfg::setDuelApproachMs)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(300, 2500).step(50))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.edge_band_width"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.edge_band_width.desc")))
                        .binding(fDef.getDuelEdgeBandWidthPct(), fCfg::getDuelEdgeBandWidthPct, fCfg::setDuelEdgeBandWidthPct)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(5.0, 25.0).step(1.0))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.min_gap_ms"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.min_gap_ms.desc")))
                        .binding(fDef.getDuelMinGapMs(), fCfg::getDuelMinGapMs, fCfg::setDuelMinGapMs)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(40, 400).step(10))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.visual_offset_ms"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.visual_offset_ms.desc")))
                        .binding(fDef.getDuelVisualOffsetMs(), fCfg::getDuelVisualOffsetMs, fCfg::setDuelVisualOffsetMs)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(-150, 150).step(5))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.colorblind_mode"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.colorblind_mode.desc")))
                        .binding(fDef.isDuelColorblindMode(), fCfg::isDuelColorblindMode, fCfg::setDuelColorblindMode)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.show_center_fish"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.show_center_fish.desc")))
                        .binding(fDef.isDuelShowCenterFish(), fCfg::isDuelShowCenterFish, fCfg::setDuelShowCenterFish)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.legacy_rings"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.legacy_rings.desc")))
                        .binding(fDef.isDuelLegacyRings(), fCfg::isDuelLegacyRings, fCfg::setDuelLegacyRings)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build());
        duelCategory.group(duelVisualsGroup.build());

        // ── Клавиши направлений DUEL (резерв к Controls) ──
        String[] duelDirKeys = {"left", "up", "down", "right"};
        var keysGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.keys"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.keys.desc")));
        for (int i = 0; i < 4; i++) {
            final int dirIdx = i;
            keysGroup.option(Option.<String>createBuilder()
                    .name(Component.translatable("lifexp.config.fishing.duel.key_" + duelDirKeys[i]))
                    .binding(fDef.getDuelKeyName(dirIdx),
                            () -> fCfg.getDuelKeyName(dirIdx),
                            v -> fCfg.setDuelKeyName(dirIdx, v))
                    .controller(StringControllerBuilder::create)
                    .build());
        }
        duelCategory.group(keysGroup.build());

        builder.category(duelCategory.build());

        return builder.build().generateScreen(parent);
    }

    // ════════════════════════════════════════════════════════════
    //  Утилита переоткрытия экрана
    // ════════════════════════════════════════════════════════════

    private static void applyPresetAndReopen(Screen currentScreen, Screen parent, Runnable presetApplier) {
        if (!Minecraft.getInstance().hasSingleplayerServer()) {
            return;
        }
        presetApplier.run();
        LifeXpConfig.save();
//? if >= 26.1 {
        Minecraft.getInstance().setScreenAndShow(create(parent));
//?} else {
      /*Minecraft.getInstance().setScreen(create(parent));*/
//?}
    }

}
