package com.hs1n.lifeXp_challenge.client;

import com.hs1n.lifeXp_challenge.client.fishing.FishingScreen;
import com.hs1n.lifeXp_challenge.client.gui.PresetSelectionScreen;
import com.hs1n.lifeXp_challenge.client.gui.SingleplayerPresetScreen;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.network.FishingPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.ref.WeakReference;

public final class ClientNetworkingHelper {

    private static WeakReference<FishingScreen> activeFishingScreen = new WeakReference<>(null);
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

    public static int getEffectiveMaxLevel() {
        int synced = syncedMaxLevel;
        return synced > 0 ? synced : Math.max(1, LifeXpConfig.INSTANCE.getMaxLevel());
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

    public static void openFishingScreen(FishingPayloads.StartPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || payload == null) return;
        FishingScreen screen = new FishingScreen(payload);
        activeFishingScreen = new WeakReference<>(screen);
//? if >= 26.1 {
        mc.setScreenAndShow(screen);
//?} else {
      /*mc.setScreen(screen);*/
//?}
    }

    public static void clearActiveFishingScreen(FishingScreen screen) {
        if (activeFishingScreen.get() == screen) {
            activeFishingScreen.clear();
        }
    }

    public static void onFishingResult(FishingPayloads.ResultPayload payload) {
        FishingScreen screen = activeFishingScreen.get();
        if (screen != null) {
            screen.applyServerResult(payload);
        }
    }

    public static void onFishingAborted(FishingPayloads.ServerAbortPayload payload) {
        FishingScreen screen = activeFishingScreen.get();
        if (screen != null) {
            screen.handleServerAbort(payload.sessionId());
        }
    }
}
