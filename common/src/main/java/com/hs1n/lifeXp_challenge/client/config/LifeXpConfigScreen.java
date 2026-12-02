package com.hs1n.lifeXp_challenge.client.config;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Экран конфигурации YACL v3 (фасад).
 * Собирает категории из отдельных билдеров вкладок:
 * {@link ConfigPresetsGeneralTab}, {@link ConfigAttributesTab},
 * {@link ConfigFishingTab} и {@link ConfigFishingDuelTab}.
 */
public class LifeXpConfigScreen {

    static final int TAB_FISHING = 3;
    static final int TAB_FISHING_MODES = 4;

    public static Screen create(Screen parent) {
        return create(parent, 0);
    }

    public static Screen create(Screen parent, int initialCategoryIndex) {
        LifeXpConfig config   = LifeXpConfig.INSTANCE;
        LifeXpConfig defaults = new LifeXpConfig();

        boolean isSingleplayer = Minecraft.getInstance().hasSingleplayerServer();
        FishingMinigameConfig fCfg = config.getFishing();
        FishingMinigameConfig fDef = defaults.getFishing();

        AtomicBoolean initialTabApplied = new AtomicBoolean(false);
        AtomicBoolean rebuildScheduled = new AtomicBoolean(false);
        AtomicReference<YACLScreen> activeScreenRef = new AtomicReference<>();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("lifexp.config.title"))
                .save(LifeXpConfig::save)
                .screenInit(screen -> {
                    activeScreenRef.set(screen);
                    if (initialCategoryIndex > 0
                            && initialTabApplied.compareAndSet(false, true)
                            && screen.tabNavigationBar != null
                            && initialCategoryIndex < screen.tabNavigationBar.getTabs().size()) {
                        screen.tabNavigationBar.selectTab(initialCategoryIndex, false);
                    }
                })
                .category(ConfigPresetsGeneralTab.buildPresetsCategory(parent, isSingleplayer))
                .category(ConfigPresetsGeneralTab.buildGeneralCategory(config, defaults))
                .category(ConfigAttributesTab.buildAttributesCategory(config, defaults))
                .category(ConfigFishingTab.buildFishingCategory(fCfg, fDef))
                .category(ConfigFishingDuelTab.buildDuelCategory(fCfg, fDef, parent, activeScreenRef, rebuildScheduled))
                .build()
                .generateScreen(parent);
    }

    /**
     * Применяет все ожидающие изменения текущего экрана YACL, выполняет мутацию конфига,
     * сохраняет JSON на диск и перестраивает экран на указанной вкладке, чтобы динамические
     * опции (якоря распределения режимов) физически создавались или удалялись без перезахода в меню.
     */
    static void applyAndRebuild(
            Screen parent,
            int targetTabIndex,
            AtomicReference<YACLScreen> activeScreenRef,
            AtomicBoolean rebuildScheduled,
            Runnable mutation
    ) {
        if (!rebuildScheduled.compareAndSet(false, true)) {
            return;
        }
        YACLScreen yacl = activeScreenRef != null ? activeScreenRef.get() : null;
        if (yacl != null) {
            for (ConfigCategory cat : yacl.config.categories()) {
                for (OptionGroup group : cat.groups()) {
                    for (Option<?> opt : group.options()) {
                        opt.applyValue();
                    }
                }
            }
        }
        if (mutation != null) {
            mutation.run();
        }
        LifeXpConfig.save();
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> openScreen(mc, create(parent, targetTabIndex)));
    }

    private static void openScreen(Minecraft mc, Screen screen) {
//? if >= 26.1 {
        mc.setScreenAndShow(screen);
//?} else {
      /*mc.setScreen(screen);*/
//?}
    }
}
