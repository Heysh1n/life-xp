package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.LabelOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionEventListener;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/**
 * Вкладка YACL v3: «Ритм-рыбалка» (общие настройки, динамическое распределение режимов 100%,
 * окна, награды, сеть, тембры и паттерны тиров).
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
                        .binding(fDef.isEnabled(),
                                () -> LifeXpConfig.INSTANCE.getFishing().isEnabled(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setEnabled(v))
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.allow_in_creative"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.allow_in_creative.desc")))
                        .binding(fDef.isAllowInCreative(),
                                () -> LifeXpConfig.INSTANCE.getFishing().isAllowInCreative(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setAllowInCreative(v))
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.start_countdown"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.start_countdown.desc")))
                        .binding(fDef.getStartCountdownSec(),
                                () -> LifeXpConfig.INSTANCE.getFishing().getStartCountdownSec(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setStartCountdownSec(v))
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 10).step(1))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.auto_start_on_bite"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.auto_start_on_bite.desc")))
                        .binding(fDef.isAutoStartOnBite(),
                                () -> LifeXpConfig.INSTANCE.getFishing().isAutoStartOnBite(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setAutoStartOnBite(v))
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.water_lost_grace"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.water_lost_grace.desc")))
                        .binding(fDef.getWaterLostGraceTicks(),
                                () -> LifeXpConfig.INSTANCE.getFishing().getWaterLostGraceTicks(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setWaterLostGraceTicks(v))
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(1, 100).step(1))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.lane_count"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.lane_count.desc")))
                        .binding(fDef.getLaneCount(),
                                () -> LifeXpConfig.INSTANCE.getFishing().getLaneCount(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setLaneCount(v))
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(2, 6).step(1))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.note_scroll_ms"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.note_scroll_ms.desc")))
                        .binding(fDef.getNoteScrollTimeMs(),
                                () -> LifeXpConfig.INSTANCE.getFishing().getNoteScrollTimeMs(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setNoteScrollTimeMs(v))
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(700, 3000).step(50))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.abort_on_damage"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.abort_on_damage.desc")))
                        .binding(fDef.isAbortOnDamage(),
                                () -> LifeXpConfig.INSTANCE.getFishing().isAbortOnDamage(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setAbortOnDamage(v))
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.announce_rare"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.announce_rare.desc")))
                        .binding(fDef.isAnnounceRareCatch(),
                                () -> LifeXpConfig.INSTANCE.getFishing().isAnnounceRareCatch(),
                                v -> LifeXpConfig.INSTANCE.getFishing().setAnnounceRareCatch(v))
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .build());

        // ── Распределение режимов (100%) с динамическими якорями ──
        buildModeDistributionGroups(fishingCategory, fCfg, fDef);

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

    /**
     * Строит группу «Распределение режимов (100%)» и свёрнутую подгруппу по тирам.
     * Количество слайдеров якорей физически зависит от активных режимов (0, 1 или 2 якоря).
     */
    private static void buildModeDistributionGroups(
            ConfigCategory.Builder fishingCategory,
            FishingMinigameConfig fCfg,
            FishingMinigameConfig fDef
    ) {
        boolean osuEnabled = fCfg.isOsuEnabled();
        boolean duelEnabled = fCfg.isDuelEnabled();

        var weightsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.mode_weights"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.group.mode_weights.desc")));

        if (!osuEnabled && !duelEnabled) {
            // Случай 1: активно только Пианино — 0 якорей, только информационная метка
            weightsGroup.option(LabelOption.create(
                    Component.translatable("lifexp.config.fishing.weights.piano_only")));
            fishingCategory.group(weightsGroup.build());
            return;
        }

        addAnchorSliders(
                weightsGroup,
                () -> LifeXpConfig.INSTANCE.getFishing().getModeWeights(),
                fDef.getModeWeights(),
                null,
                osuEnabled,
                duelEnabled
        );

        weightsGroup.option(Option.<Boolean>createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.use_tier_weights"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.use_tier_weights.desc")))
                .binding(fDef.isUseTierModeWeights(),
                        () -> LifeXpConfig.INSTANCE.getFishing().isUseTierModeWeights(),
                        v -> LifeXpConfig.INSTANCE.getFishing().setUseTierModeWeights(v))
                .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                .build());

        fishingCategory.group(weightsGroup.build());

        // Свёрнутая подгруппа переопределения по тирам с той же динамической логикой якорей
        var tierWeightsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.tier_mode_weights"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.group.tier_mode_weights.desc")))
                .collapsed(true);

        for (FishingCatchTier tier : FishingCatchTier.values()) {
            Component tierName = Component.translatable(tier.getTranslationKey());
            addAnchorSliders(
                    tierWeightsGroup,
                    () -> LifeXpConfig.INSTANCE.getFishing().getTierModeWeight(tier),
                    fDef.getTierModeWeight(tier),
                    tierName,
                    osuEnabled,
                    duelEnabled
            );
        }
        fishingCategory.group(tierWeightsGroup.build());
    }

    /**
     * Добавляет в группу строго 1 слайдер (если активен 1 доп. режим) или 2 связанных слайдера
     * (если активны оба доп. режима: 0 <= split1 <= split2 <= 100).
     */
    private static void addAnchorSliders(
            OptionGroup.Builder group,
            Supplier<FishingMinigameConfig.ModeWeightPair> pairSupplier,
            FishingMinigameConfig.ModeWeightPair defPair,
            Component tierPrefix,
            boolean osuEnabled,
            boolean duelEnabled
    ) {
        if (osuEnabled && !duelEnabled) {
            // Случай 2: Пианино + osu! — строго 1 якорь
            Component name = tierPrefix == null
                    ? Component.translatable("lifexp.config.fishing.weights.split1_piano_osu")
                    : Component.translatable("lifexp.config.fishing.weights.tier_split1_piano_osu", tierPrefix);
            group.option(Option.<Integer>createBuilder()
                    .name(name)
                    .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.weights.split1_piano_osu.desc")))
                    .binding(
                            defPair.getSplit1(true, false),
                            () -> pairSupplier.get().getSplit1(true, false),
                            v -> pairSupplier.get().applyAnchors(v, 100, true, false)
                    )
                    .controller(opt -> IntegerSliderControllerBuilder.create(opt)
                            .range(0, 100)
                            .step(5)
                            .formatValue(v -> Component.translatable(
                                    "lifexp.config.fishing.weights.fmt_piano_osu",
                                    v, v, 100 - v
                            )))
                    .build());
            return;
        }

        if (!osuEnabled && duelEnabled) {
            // Случай 3: Пианино + Дуэль — строго 1 якорь
            Component name = tierPrefix == null
                    ? Component.translatable("lifexp.config.fishing.weights.split1_piano_duel")
                    : Component.translatable("lifexp.config.fishing.weights.tier_split1_piano_duel", tierPrefix);
            group.option(Option.<Integer>createBuilder()
                    .name(name)
                    .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.weights.split1_piano_duel.desc")))
                    .binding(
                            defPair.getSplit1(false, true),
                            () -> pairSupplier.get().getSplit1(false, true),
                            v -> pairSupplier.get().applyAnchors(v, v, false, true)
                    )
                    .controller(opt -> IntegerSliderControllerBuilder.create(opt)
                            .range(0, 100)
                            .step(5)
                            .formatValue(v -> Component.translatable(
                                    "lifexp.config.fishing.weights.fmt_piano_duel",
                                    v, v, 100 - v
                            )))
                    .build());
            return;
        }

        // Случай 4: Пианино + osu! + Дуэль — 2 связанных якоря (0 <= split1 <= split2 <= 100)
        @SuppressWarnings("unchecked")
        final Option<Integer>[] split1Ref = new Option[1];
        @SuppressWarnings("unchecked")
        final Option<Integer>[] split2Ref = new Option[1];
        final boolean[] syncing = new boolean[]{false};

        Component split1Name = tierPrefix == null
                ? Component.translatable("lifexp.config.fishing.weights.split1_all")
                : Component.translatable("lifexp.config.fishing.weights.tier_split1_all", tierPrefix);
        Component split2Name = tierPrefix == null
                ? Component.translatable("lifexp.config.fishing.weights.split2_all")
                : Component.translatable("lifexp.config.fishing.weights.tier_split2_all", tierPrefix);

        Option<Integer> split1Opt = Option.<Integer>createBuilder()
                .name(split1Name)
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.weights.split1_all.desc")))
                .binding(
                        defPair.getSplit1(true, true),
                        () -> pairSupplier.get().getSplit1(true, true),
                        v -> {
                            int s2 = split2Ref[0] != null
                                    ? split2Ref[0].pendingValue()
                                    : pairSupplier.get().getSplit2(true, true);
                            pairSupplier.get().applyAnchors(v, Math.max(v, s2), true, true);
                        }
                )
                .controller(opt -> IntegerSliderControllerBuilder.create(opt)
                        .range(0, 100)
                        .step(5)
                        .formatValue(v -> {
                            int s1 = v;
                            int s2 = split2Ref[0] != null
                                    ? Math.max(s1, split2Ref[0].pendingValue())
                                    : Math.max(s1, pairSupplier.get().getSplit2(true, true));
                            return Component.translatable(
                                    "lifexp.config.fishing.weights.fmt_all",
                                    s1, s1, s2 - s1, 100 - s2
                            );
                        }))
                .addListener((opt, event) -> {
                    if (event != OptionEventListener.Event.STATE_CHANGE || syncing[0]) return;
                    Option<Integer> s2Opt = split2Ref[0];
                    if (s2Opt == null) return;
                    int s1 = opt.pendingValue();
                    int s2 = s2Opt.pendingValue();
                    if (s1 > s2) {
                        syncing[0] = true;
                        try {
                            s2Opt.requestSet(s1);
                        } finally {
                            syncing[0] = false;
                        }
                    }
                })
                .build();

        Option<Integer> split2Opt = Option.<Integer>createBuilder()
                .name(split2Name)
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.weights.split2_all.desc")))
                .binding(
                        defPair.getSplit2(true, true),
                        () -> pairSupplier.get().getSplit2(true, true),
                        v -> {
                            int s1 = split1Ref[0] != null
                                    ? split1Ref[0].pendingValue()
                                    : pairSupplier.get().getSplit1(true, true);
                            pairSupplier.get().applyAnchors(s1, Math.max(s1, v), true, true);
                        }
                )
                .controller(opt -> IntegerSliderControllerBuilder.create(opt)
                        .range(0, 100)
                        .step(5)
                        .formatValue(v -> {
                            int s1 = split1Ref[0] != null
                                    ? split1Ref[0].pendingValue()
                                    : pairSupplier.get().getSplit1(true, true);
                            int s2 = Math.max(s1, v);
                            return Component.translatable(
                                    "lifexp.config.fishing.weights.fmt_all",
                                    s2, s1, s2 - s1, 100 - s2
                            );
                        }))
                .addListener((opt, event) -> {
                    if (event != OptionEventListener.Event.STATE_CHANGE || syncing[0]) return;
                    Option<Integer> s1Opt = split1Ref[0];
                    if (s1Opt == null) return;
                    int s1 = s1Opt.pendingValue();
                    int s2 = opt.pendingValue();
                    if (s2 < s1) {
                        syncing[0] = true;
                        try {
                            opt.requestSet(s1);
                        } finally {
                            syncing[0] = false;
                        }
                    }
                })
                .build();

        split1Ref[0] = split1Opt;
        split2Ref[0] = split2Opt;

        group.option(split1Opt);
        group.option(split2Opt);
    }
}
