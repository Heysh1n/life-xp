package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.FishingConfig;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import net.minecraft.network.chat.Component;

final class ConfigFishingTab {

    private ConfigFishingTab() {}

    static ConfigCategory buildFishingCategory(FishingConfig cfg, FishingConfig def) {
        var general = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.general"))
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.enabled"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.enabled.desc")))
                        .binding(def.isEnabled(), cfg::isEnabled, cfg::setEnabled)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.auto_start_on_bite"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.auto_start_on_bite.desc")))
                        .binding(def.isAutoStartOnBite(), cfg::isAutoStartOnBite, cfg::setAutoStartOnBite)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.skip_junk"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.skip_junk.desc")))
                        .binding(def.isSkipJunk(), cfg::isSkipJunk, cfg::setSkipJunk)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.allow_in_creative"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.allow_in_creative.desc")))
                        .binding(def.isAllowInCreative(), cfg::isAllowInCreative, cfg::setAllowInCreative)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.abort_on_damage"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.abort_on_damage.desc")))
                        .binding(def.isAbortOnDamage(), cfg::isAbortOnDamage, cfg::setAbortOnDamage)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.announce_rare"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.announce_rare.desc")))
                        .binding(def.isAnnounceRareCatch(), cfg::isAnnounceRareCatch, cfg::setAnnounceRareCatch)
                        .controller(opt -> BooleanControllerBuilder.create(opt).coloured(true))
                        .build())
                .build();

        var balance = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.balance"))
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.difficulty_scale"))
                        .description(OptionDescription.of(Component.translatable("lifexp.config.fishing.difficulty_scale.desc")))
                        .binding(def.getDifficultyScale(), cfg::getDifficultyScale, cfg::setDifficultyScale)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.5, 2.0).step(0.05))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.catch_zone_start"))
                        .binding(def.getCatchZoneStart(), cfg::getCatchZoneStart, cfg::setCatchZoneStart)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.14, 0.50).step(0.02))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.catch_zone_mid"))
                        .binding(def.getCatchZoneMid(), cfg::getCatchZoneMid, cfg::setCatchZoneMid)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.16, 0.55).step(0.02))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.catch_zone_end"))
                        .binding(def.getCatchZoneEnd(), cfg::getCatchZoneEnd, cfg::setCatchZoneEnd)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.18, 0.60).step(0.02))
                        .build())
                .build();

        var rewards = OptionGroup.createBuilder()
                .name(Component.translatable("lifexp.config.fishing.group.rewards"))
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.base_catch_xp"))
                        .binding(def.getBaseCatchXp(), cfg::getBaseCatchXp, cfg::setBaseCatchXp)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 200).step(1))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_bonus_xp"))
                        .binding(def.getPerfectBonusXp(), cfg::getPerfectBonusXp, cfg::setPerfectBonusXp)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 500).step(5))
                        .build())
                .option(Option.<Integer>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.xp_loss_fail"))
                        .binding(def.getXpLossOnFail(), cfg::getXpLossOnFail, cfg::setXpLossOnFail)
                        .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 200).step(1))
                        .build())
                .option(Option.<Double>createBuilder()
                        .name(Component.translatable("lifexp.config.fishing.perfect_drop_chance"))
                        .binding(def.getPerfectBonusDropChance(), cfg::getPerfectBonusDropChance, cfg::setPerfectBonusDropChance)
                        .controller(opt -> DoubleSliderControllerBuilder.create(opt).range(0.0, 1.0).step(0.05))
                        .build())
                .build();

        return ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.fishing"))
                .group(general)
                .group(balance)
                .group(rewards)
                .build();
    }
}
