package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import net.minecraft.network.chat.Component;

/**
 * 5-я вкладка YACL v3: «Режимы: osu! и Дуэль».
 * Включает веса выбора режимов (Пианино / osu! Circles / Дуэль),
 * секцию настроек «osu! Circles» и опциональную секцию «Дуэль-танец».
 */
final class ConfigFishingDuelTab {

    private ConfigFishingDuelTab() {}

    static ConfigCategory buildDuelCategory(FishingMinigameConfig fCfg, FishingMinigameConfig fDef) {
        var modesCategory = ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.fishing_duel"));

        // ── Веса выбора режимов (Пианино / osu! Circles / Дуэль) ──
        var weightsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.weights"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.weights.desc")))
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.weight_piano"))
                        .binding(fDef.getModeWeights().getPianoWeight(),
                                () -> fCfg.getModeWeights().getPianoWeight(),
                                v -> fCfg.getModeWeights().setPianoWeight(v))
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 100).step(5))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.weight_osu"))
                        .binding(fDef.getModeWeights().getOsuWeight(),
                                () -> fCfg.getModeWeights().getOsuWeight(),
                                v -> fCfg.getModeWeights().setOsuWeight(v))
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
        modesCategory.group(weightsGroup.build());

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
                    .name(Component.translatable("lifexp.config.fishing.duel.tier_weight_osu",
                            Component.translatable(tier.getTranslationKey())))
                    .binding(twDef.getOsuWeight(), twCfg::getOsuWeight, twCfg::setOsuWeight)
                    .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 100).step(5))
                    .build());
            tierWeightsGroup.option(Option.<Integer>createBuilder()
                    .name(Component.translatable("lifexp.config.fishing.duel.tier_weight_duel",
                            Component.translatable(tier.getTranslationKey())))
                    .binding(twDef.getDuelWeight(), twCfg::getDuelWeight, twCfg::setDuelWeight)
                    .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 100).step(5))
                    .build());
        }
        modesCategory.group(tierWeightsGroup.build());

        // ── Секция «osu! Circles» ──
        var osuGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.osu.group.main"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.osu.group.main.desc")))
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.osu.enabled"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.osu.enabled.desc")))
                        .binding(fDef.isOsuEnabled(), fCfg::isOsuEnabled, fCfg::setOsuEnabled)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.osu.approach_ms"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.osu.approach_ms.desc")))
                        .binding(fDef.getOsuApproachMs(), fCfg::getOsuApproachMs, fCfg::setOsuApproachMs)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(400, 2500).step(50))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.osu.circle_radius"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.osu.circle_radius.desc")))
                        .binding(fDef.getOsuCircleRadiusPx(), fCfg::getOsuCircleRadiusPx, fCfg::setOsuCircleRadiusPx)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(12, 42).step(1))
                        .build())
                .option(Option.<String>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.osu.key_primary"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.osu.key_primary.desc")))
                        .binding(fDef.getOsuKeyPrimary(), fCfg::getOsuKeyPrimary, fCfg::setOsuKeyPrimary)
                        .controller(StringControllerBuilder::create)
                        .build())
                .option(Option.<String>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.osu.key_secondary"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.osu.key_secondary.desc")))
                        .binding(fDef.getOsuKeySecondary(), fCfg::getOsuKeySecondary, fCfg::setOsuKeySecondary)
                        .controller(StringControllerBuilder::create)
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.osu.allow_piano_keys"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.osu.allow_piano_keys.desc")))
                        .binding(fDef.isAllowPianoKeysInOsu(), fCfg::isAllowPianoKeysInOsu, fCfg::setAllowPianoKeysInOsu)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build());
        modesCategory.group(osuGroup.build());

        // ── Опциональная секция «Дуэль-танец» (выключена по умолчанию) ──
        var duelModeGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.mode"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.mode.desc")))
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.duel.enabled"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.enabled.desc")))
                        .binding(fDef.isDuelEnabled(), fCfg::isDuelEnabled, fCfg::setDuelEnabled)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build());
        modesCategory.group(duelModeGroup.build());

        // ── Доля финтов по тирам ──
        var feintsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.feints"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.feints.desc")))
                .collapsed(true);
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
        modesCategory.group(feintsGroup.build());

        // ── Визуал и калибровка Дуэли ──
        var duelVisualsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.visuals"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.visuals.desc")))
                .collapsed(true)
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
        modesCategory.group(duelVisualsGroup.build());

        // ── Клавиши направлений DUEL (резерв к Controls) ──
        String[] duelDirKeys = {"left", "up", "down", "right"};
        var keysGroup = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.duel.group.keys"))
                .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.duel.group.keys.desc")))
                .collapsed(true);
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
        modesCategory.group(keysGroup.build());

        return modesCategory.build();
    }
}
