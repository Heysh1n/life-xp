package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Экран конфигурации YACL v3 (фасад).
 * Собирает категории из отдельных билдеров вкладок:
 * {@link ConfigPresetsGeneralTab}, {@link ConfigAttributesTab},
 * {@link ConfigFishingTab} и {@link ConfigFishingDuelTab}.
 */
public class LifeXpConfigScreen {

    public static Screen create(Screen parent) {
        LifeXpConfig config   = LifeXpConfig.INSTANCE;
        LifeXpConfig defaults = new LifeXpConfig();

        boolean isSingleplayer = Minecraft.getInstance().hasSingleplayerServer();
        FishingMinigameConfig fCfg = config.getFishing();
        FishingMinigameConfig fDef = defaults.getFishing();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("lifexp.config.title"))
                .save(LifeXpConfig::save)
                .category(ConfigPresetsGeneralTab.buildPresetsCategory(parent, isSingleplayer))
                .category(ConfigPresetsGeneralTab.buildGeneralCategory(config, defaults))
                .category(ConfigAttributesTab.buildAttributesCategory(config, defaults))
                .category(ConfigFishingTab.buildFishingCategory(fCfg, fDef))
                .category(ConfigFishingDuelTab.buildDuelCategory(fCfg, fDef))
                .build()
                .generateScreen(parent);
    }
}
