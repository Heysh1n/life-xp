package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpPresets;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Вкладки YACL v3: «Пресеты» и «Общие + Визуальные эффекты».
 */
final class ConfigPresetsGeneralTab {

    private ConfigPresetsGeneralTab() {}

    static ConfigCategory buildPresetsCategory(Screen parent, boolean isSingleplayer) {
        return ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.presets"))
                .group(OptionGroup.createBuilder()
                        .name(Component.translatable("lifexp.config.presets.group"))
                        .description(OptionDescription.of(
                                Component.translatable("lifexp.config.presets.description")))

                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.core"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.core.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyCore))
                                .available(isSingleplayer)
                                .build())

                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.vanilla_plus"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.vanilla_plus.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyVanillaPlus))
                                .available(isSingleplayer)
                                .build())

                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.baby_mode"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.baby_mode.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyBabyMode))
                                .available(isSingleplayer)
                                .build())

                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.real_hardcore"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.real_hardcore.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyRealHardcore))
                                .available(isSingleplayer)
                                .build())

                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.core_no_streaks"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.core_no_streaks.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyCoreNoStreaks))
                                .available(isSingleplayer)
                                .build())

                        .option(ButtonOption.createBuilder()
                                .name(Component.translatable("lifexp.config.preset.purist"))
                                .description(OptionDescription.of(
                                        Component.translatable("lifexp.config.preset.purist.desc")))
                                .action((screen, opt) -> applyPresetAndReopen(screen, parent, LifeXpPresets::applyPurist))
                                .available(isSingleplayer)
                                .build())

                        .build())
                .build();
    }

    static ConfigCategory buildGeneralCategory(LifeXpConfig config, LifeXpConfig defaults) {
        return ConfigCategory.createBuilder()
                .name(Component.translatable("lifexp.config.category.general"))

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
                .build();
    }

    private static void applyPresetAndReopen(Screen currentScreen, Screen parent, Runnable presetApplier) {
        if (!Minecraft.getInstance().hasSingleplayerServer()) {
            return;
        }
        presetApplier.run();
        LifeXpConfig.save();
//? if >= 26.1 {
        Minecraft.getInstance().setScreenAndShow(LifeXpConfigScreen.create(parent));
//?} else {
      /*Minecraft.getInstance().setScreen(LifeXpConfigScreen.create(parent));*/
//?}
    }
}
