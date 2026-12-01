package com.hs1n.lifeXp_challenge.client;

import com.hs1n.lifeXp_challenge.client.fishing.ActiveFishingScreen;
import com.hs1n.lifeXp_challenge.client.fishing.ClientFishingScreenFactory;
import com.hs1n.lifeXp_challenge.client.gui.PresetSelectionScreen;
import com.hs1n.lifeXp_challenge.client.gui.SingleplayerPresetScreen;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.ref.WeakReference;

public final class ClientNetworkingHelper {

    private static WeakReference<ActiveFishingScreen> activeFishingScreen = new WeakReference<>(null);
    private static volatile int syncedMaxLevel = -1;
    private static volatile Boolean syncedEnableKillStreak = null;

    private ClientNetworkingHelper() {}

    public static void applyServerConfigSync(int maxLevel, boolean enableKillStreak) {
        syncedMaxLevel = Math.max(1, maxLevel);
        syncedEnableKillStreak = enableKillStreak;
    }

    public static void resetServerConfigSync() {
        syncedMaxLevel = -1;
        syncedEnableKillStreak = null;
    }

    /**
     * Эффективный maxLevel для клиентского HUD, цвета уровня и виньетки/пепла.
     * В активной сессии использует синхронизированное значение сервера, иначе локальный конфиг.
     */
    public static int getEffectiveMaxLevel() {
        int synced = syncedMaxLevel;
        if (synced > 0) {
            return synced;
        }
        return Math.max(1, LifeXpConfig.INSTANCE.getMaxLevel());
    }

    public static boolean isEffectiveKillStreakEnabled() {
        Boolean synced = syncedEnableKillStreak;
        return synced != null ? synced : LifeXpConfig.INSTANCE.isEnableKillStreak();
    }

    public static void openPresetScreen(boolean singleplayer) {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = singleplayer ? new SingleplayerPresetScreen() : new PresetSelectionScreen();
//? if >= 26.1 {
        mc.setScreenAndShow(screen);
//?} else {
      /*mc.setScreen(screen);*/
//?}
    }

    public static void openFishingMinigame(FishingMinigamePayloads.StartFishingMinigamePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Screen screen = ClientFishingScreenFactory.create(payload);
        if (!(screen instanceof ActiveFishingScreen active)) {
            // Режим неизвестен этому клиенту — безопасно прерываем без падения
            LifeXpNetworking.sendFishingAbort(payload.sessionId());
            return;
        }
        activeFishingScreen = new WeakReference<>(active);
//? if >= 26.1 {
        mc.setScreenAndShow(screen);
//?} else {
      /*mc.setScreen(screen);*/
//?}
    }

    public static void clearActiveFishingScreen(ActiveFishingScreen screen) {
        ActiveFishingScreen current = activeFishingScreen.get();
        if (current == screen) {
            activeFishingScreen.clear();
        }
    }

    public static void onFishingMinigameResult(FishingMinigamePayloads.FishingMinigameResultPayload payload) {
        ActiveFishingScreen screen = activeFishingScreen.get();
        if (screen != null) {
            screen.applyServerResult(payload);
        }
    }

    public static void onFishingMinigameAborted(FishingMinigamePayloads.ServerAbortFishingPayload payload) {
        ActiveFishingScreen screen = activeFishingScreen.get();
        if (screen != null) {
            screen.handleServerAbort(payload.sessionId());
        }
    }
}
