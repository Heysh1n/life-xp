package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class LifeXpConfigScreen {

    public static Screen create(Screen parent) {
        LifeXpConfig config = LifeXpConfig.INSTANCE;
        LifeXpConfig defaults = new LifeXpConfig();
        boolean isSingleplayer = Minecraft.getInstance().hasSingleplayerServer();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("lifexp.config.title"))
                .save(LifeXpConfig::save)
                .category(ConfigPresetsGeneralTab.buildPresetsCategory(parent, isSingleplayer))
                .category(ConfigPresetsGeneralTab.buildGeneralCategory(config, defaults))
                .category(ConfigAttributesTab.buildAttributesCategory(config, defaults))
                .category(ConfigFishingTab.buildFishingCategory(config.getFishing(), defaults.getFishing()))
                .build()
                .generateScreen(parent);
    }
}
