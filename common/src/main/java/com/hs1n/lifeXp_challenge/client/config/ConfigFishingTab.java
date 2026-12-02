package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import net.minecraft.network.chat.Component;

/**
 * Вкладка YACL v3: «Ритм-рыбалка» (общие настройки, окна, награды, сеть, тембры и паттерны тиров).
 */
final class ConfigFishingTab {

    private ConfigFishingTab() {}

    static ConfigCategory buildFishingCategory(FishingMinigameConfig fCfg, FishingMinigameConfig fDef) {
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

        return fishingCategory.build();
    }
}
