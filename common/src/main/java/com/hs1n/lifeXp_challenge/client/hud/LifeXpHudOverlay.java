package com.hs1n.lifeXp_challenge.client.hud;

import com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.service.KillStreakService;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;

public class LifeXpHudOverlay {

//? if >= 26.2 {
    private static boolean isHudHidden(Minecraft mc) {
        return mc.player == null || mc.gui.hud.isHidden() || mc.getDebugOverlay().showDebugScreen();
    }
//?} else {
  /*private static boolean isHudHidden(Minecraft mc) {
        return mc.player == null || mc.getDebugOverlay().showDebugScreen();
    }*/
//?}

//? if >= 26.1 {
    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (isHudHidden(mc)) return;
//?} else {
  /*public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.gui.getDebugOverlay().showDebugScreen()) return;*/
//?}

        LocalPlayer player = mc.player;
        if (player.isSpectator() || player.isCreative()) return;
        if (!LifeXpConfig.INSTANCE.isShowHudBubbles()) return;

        int maxLevel = Math.max(1, ClientNetworkingHelper.getEffectiveMaxLevel());
        float progress = (float) player.experienceLevel / maxLevel;
        int filledCount = Math.clamp((int) (progress * 10.0f), 0, 10);

        int screenWidth = graphics.guiWidth();
        int y = graphics.guiHeight() - 49;

        if (player.getVehicle() instanceof LivingEntity vehicle) {
            int maxHearts = (int) Math.ceil(vehicle.getMaxHealth() / 2.0);
            int rows = (int) Math.ceil(maxHearts / 10.0);
            if (rows > 1) y -= (rows - 1) * 10;
        }
        if (player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() < player.getMaxAirSupply()) {
            y -= 10;
        }

        int startX = screenWidth / 2 + 10;
        for (int i = 0; i < 10; i++) {
            renderOrb(graphics, startX + i * 8, y, i < filledCount, progress);
        }

        int streak = KillStreakService.getClientStreak();
        if (streak > 0) {
            String streakText = "🔥 " + streak + " (+" + streak + "%)";
            int textX = (screenWidth / 2 + 90) - mc.font.width(streakText);
//? if >= 26.1 {
            graphics.text(mc.font, streakText, textX, y - 10, 0xFFFF6600, true);
//?} else {
          /*graphics.drawString(mc.font, streakText, textX, y - 10, 0xFFFF6600, true);*/
//?}
        }
    }

//? if >= 26.1 {
    private static void renderOrb(GuiGraphicsExtractor graphics, int x, int y, boolean filled, float progress) {
//?} else {
  /*private static void renderOrb(GuiGraphics graphics, int x, int y, boolean filled, float progress) {*/
//?}
        if (!filled) {
            drawOrbOutline(graphics, x, y, 0xFF141414);
            graphics.fill(x + 2, y + 1, x + 6, y + 2, 0x88242424);
            graphics.fill(x + 1, y + 2, x + 7, y + 6, 0x88242424);
            graphics.fill(x + 2, y + 6, x + 6, y + 7, 0x88242424);
            graphics.fill(x + 3, y + 3, x + 5, y + 5, 0x88383838);
            return;
        }

        int outline, main, highlight, shadow;
        if (progress >= 1.00f) {
            outline   = 0xFF382500;
            main      = 0xFFFFD700;
            highlight = 0xFFFFF59D;
            shadow    = 0xFFB8860B;
        } else if (progress >= 0.50f) {
            outline   = 0xFF0B2D30;
            main      = 0xFF55E2E9;
            highlight = 0xFFD5FFFF;
            shadow    = 0xFF15767A;
        } else {
            outline   = 0xFF0A2B0A;
            main      = 0xFF4ADE4A;
            highlight = 0xFFC8FFA0;
            shadow    = 0xFF158015;
        }

        drawOrbOutline(graphics, x, y, outline);
        graphics.fill(x + 2, y + 1, x + 6, y + 2, main);
        graphics.fill(x + 1, y + 2, x + 7, y + 5, main);
        graphics.fill(x + 1, y + 5, x + 7, y + 6, shadow);
        graphics.fill(x + 2, y + 6, x + 6, y + 7, shadow);
        graphics.fill(x + 2, y + 2, x + 4, y + 4, highlight);
    }

//? if >= 26.1 {
    private static void drawOrbOutline(GuiGraphicsExtractor graphics, int x, int y, int color) {
//?} else {
  /*private static void drawOrbOutline(GuiGraphics graphics, int x, int y, int color) {*/
//?}
        graphics.fill(x + 2, y,     x + 6, y + 1, color);
        graphics.fill(x + 2, y + 7, x + 6, y + 8, color);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, color);
        graphics.fill(x + 6, y + 1, x + 7, y + 2, color);
        graphics.fill(x + 1, y + 6, x + 2, y + 7, color);
        graphics.fill(x + 6, y + 6, x + 7, y + 7, color);
        graphics.fill(x,     y + 2, x + 1, y + 6, color);
        graphics.fill(x + 7, y + 2, x + 8, y + 6, color);
    }
}
