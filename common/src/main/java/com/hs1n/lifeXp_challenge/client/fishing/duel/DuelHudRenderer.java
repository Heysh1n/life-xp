package com.hs1n.lifeXp_challenge.client.fishing.duel;

import com.hs1n.lifeXp_challenge.client.fishing.FishingCommonWidgets;
import com.hs1n.lifeXp_challenge.client.fishing.FishingDrawCanvas;
import com.hs1n.lifeXp_challenge.client.fishing.FishingKeyMappings;
import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * Отрисовка HUD-элементов Дуэли:
 * бейджи направлений, геометрические значки режима дальтоников, пипсы серий повторов,
 * компактная верхняя полоска статистики, отсчёт, оценки, баннеры и итоговая карточка.
 */
public final class DuelHudRenderer {

    public record HudSnapshot(
            int totalElapsedMs,
            int patternElapsedMs,
            int visualTimeMs,
            int countdownMs,
            int totalDurationMs,
            boolean inCountdown,
            boolean awaitingResult,
            int attackCount,
            int previewCombo,
            int previewMaxCombo,
            int previewPerfects,
            int previewGoods,
            int totalMisses,
            int goBannerUntilTotalMs,
            int tempoBannerUntilTotalMs,
            String lastJudgeKey,
            int lastJudgeColor,
            int lastJudgeUntilTotalMs
    ) {
    }

    private DuelHudRenderer() {}

    public static void computeBadgePosition(int screenW, int screenH, int dir, int bandW, int bandH, int[] outX, int[] outY) {
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                outX[dir] = Math.max(15, bandW / 2);
                outY[dir] = screenH / 2;
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                outX[dir] = screenW - Math.max(15, bandW / 2);
                outY[dir] = screenH / 2;
            }
            case DuelPatternGenerator.DIR_UP -> {
                outX[dir] = screenW / 2;
                outY[dir] = Math.max(11, bandH / 2);
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                outX[dir] = screenW / 2;
                outY[dir] = screenH - Math.max(11, bandH / 2);
            }
            default -> {
            }
        }
    }

    public static void drawStreakPips(FishingDrawCanvas g, int dir, int badgeCx, int badgeCy, int remaining, int highlightColor) {
        int count = Math.min(4, Math.max(1, remaining));
        int pipSize = 5;
        int gap = 3;
        int step = pipSize + gap;
        int pipFill = (0xFF << 24) | (highlightColor & 0x00FFFFFF);

        boolean vertical = (dir == DuelPatternGenerator.DIR_LEFT || dir == DuelPatternGenerator.DIR_RIGHT);
        if (vertical) {
            int startY = badgeCy + 14;
            int x = badgeCx - pipSize / 2;
            for (int k = 0; k < count; k++) {
                int y = startY + k * step;
                g.fill(x - 1, y - 1, x + pipSize + 1, y + pipSize + 1, 0xCC0A0D14);
                g.fill(x, y, x + pipSize, y + pipSize, pipFill);
            }
        } else {
            int totalW = count * pipSize + (count - 1) * gap;
            int startX = badgeCx - totalW / 2;
            int y = (dir == DuelPatternGenerator.DIR_UP) ? (badgeCy + 11) : (badgeCy - 11 - pipSize);
            for (int k = 0; k < count; k++) {
                int x = startX + k * step;
                g.fill(x - 1, y - 1, x + pipSize + 1, y + pipSize + 1, 0xCC0A0D14);
                g.fill(x, y, x + pipSize, y + pipSize, pipFill);
            }
        }
    }

    public static void renderHudCountdownAndText(
            FishingDrawCanvas g,
            Font font,
            int screenW,
            int screenH,
            int bandW,
            int bandH,
            FishingCatchTier tier,
            FishingMinigamePayloads.StartFishingMinigamePayload startPayload,
            DuelVisualConfigSnapshot cfg,
            DuelVisualSchedule.ActiveBandsState bands,
            DuelEffectsRenderer effects,
            HudSnapshot hud
    ) {
        int centerX = screenW / 2;
        int centerY = screenH / 2;

        // 1. Компактная верхняя полоска HUD (геометрия)
        int safeW = Math.max(120, screenW - bandW * 2 - 12);
        int hudW = Math.min(256, safeW);
        int hudH = 34;
        int hudX = centerX - hudW / 2;
        int hudY = bandH + 6;
        boolean showHud = (screenH - bandH * 2) >= 72;
        if (showHud) {
            g.fill(hudX, hudY, hudX + hudW, hudY + hudH, 0x990B0E16);
            g.outline(hudX, hudY, hudW, hudH, (tier.getAccentColor() & 0x00FFFFFF) | 0xBB000000);

            float progress = hud.inCountdown()
                    ? 0.0f
                    : DuelPalette.clamp01((float) hud.patternElapsedMs() / Math.max(1, hud.totalDurationMs()));
            int barX1 = hudX + 4;
            int barX2 = hudX + hudW - 4;
            int barY = hudY + 14;
            int fillW = Math.round((barX2 - barX1) * progress);
            g.fill(barX1, barY, barX2, barY + 3, 0xAA1F2433);
            if (fillW > 0) {
                g.fill(barX1, barY, barX1 + fillW, barY + 3, tier.getAccentColor());
            }
        }

        // 2. Карточка обратного отсчёта в центре (геометрия)
        if (hud.inCountdown()) {
            int secLeft = Math.max(1, (int) Math.ceil((hud.countdownMs() - hud.totalElapsedMs()) / 1000.0));
            int boxW = 80;
            int boxH = 68;
            int boxX = centerX - boxW / 2;
            int boxY = centerY - boxH / 2;
            g.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xD80D1018);
            g.outline(boxX, boxY, boxW, boxH, tier.getAccentColor());
            FishingCommonWidgets.drawBigNumber(g, secLeft, centerX, boxY + 10, tier.getAccentColor());
        }

        // 3. Плашки бейджей направления (геометрия под текстом)
        String[] badges = new String[DuelPalette.DIR_COUNT];
        int[] badgeCx = new int[DuelPalette.DIR_COUNT];
        int[] badgeCy = new int[DuelPalette.DIR_COUNT];
        int[] badgeTextColor = new int[DuelPalette.DIR_COUNT];
        boolean colorblind = cfg.colorblindMode();

        for (int dir = 0; dir < DuelPalette.DIR_COUNT; dir++) {
            badges[dir] = FishingKeyMappings.getDuelDirectionBadgeText(dir);
            computeBadgePosition(screenW, screenH, dir, bandW, bandH, badgeCx, badgeCy);

            float effBright = effects.computeEffectiveEdgeBrightness(dir, bands.intensity[dir], hud.visualTimeMs());
            int pillW = Math.max(22, font.width(badges[dir]) + (colorblind ? 18 : 10));
            int pillH = 14;
            int px = badgeCx[dir] - pillW / 2;
            int py = badgeCy[dir] - pillH / 2;

            int baseColor = bands.isFeint[dir]
                    ? (colorblind ? DuelPalette.COLOR_FEINT_CB_MAIN : DuelPalette.COLOR_FEINT_MAIN)
                    : DuelPalette.dirMainColor(dir, colorblind);
            int bgAlpha = DuelPalette.clampInt((int) (0x60 + effBright * 0x55), 0x55, 0xCC);
            int borderAlpha = DuelPalette.clampInt((int) (0x55 + effBright * 0xAA), 0x55, 0xFF);
            g.fill(px, py, px + pillW, py + pillH, (bgAlpha << 24) | 0x0B0E16);
            g.outline(px, py, pillW, pillH, (borderAlpha << 24) | (baseColor & 0x00FFFFFF));

            if (colorblind) {
                drawColorblindShapeIcon(g, dir, px + 6, badgeCy[dir], (borderAlpha << 24) | (baseColor & 0x00FFFFFF));
            }

            int txtAlpha = DuelPalette.clampInt((int) (0x99 + effBright * 0x66), 0x99, 0xFF);
            int txtRgb = (effBright > 0.72f) ? 0xFFFFFF : (DuelPalette.dirHighlightColor(dir, colorblind) & 0x00FFFFFF);
            if (bands.isFeint[dir]) {
                txtRgb = ((hud.totalElapsedMs() / 85) % 2 == 0) ? 0xFFFFFF : 0xFFFF99B8;
            }
            badgeTextColor[dir] = (txtAlpha << 24) | txtRgb;
        }

        // ── Переход на текстовый слой (обязательно для 26.1+ GuiGraphicsExtractor!) ──
        g.nextTextLayer();

        for (int dir = 0; dir < DuelPalette.DIR_COUNT; dir++) {
            int textOffsetX = colorblind ? 4 : 0;
            g.centeredText(badges[dir], badgeCx[dir] + textOffsetX, badgeCy[dir] - 4, badgeTextColor[dir]);

            if (!hud.inCountdown() && bands.showStreak[dir] && bands.streakRem[dir] > 4) {
                int[] plusPos = computeStreakOverflowLabelPos(dir, badgeCx[dir], badgeCy[dir]);
                g.centeredText("+" + (bands.streakRem[dir] - 4), plusPos[0], plusPos[1], 0xFFFFE57F);
            }
        }

        if (showHud) {
            Component header = Component.translatable("lifexp.fishing.mode.duel")
                    .append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable(tier.getTranslationKey()).withStyle(ChatFormatting.BOLD));
            g.centeredText(header, centerX, hudY + 3, tier.getAccentColor());

            double liveMult = Math.min(startPayload.maxRewardMultiplier(),
                    1.0 + hud.previewMaxCombo() * startPayload.comboMultiplierStep());
            int estLoss = hud.totalMisses() * startPayload.xpLossPerMiss();
            int estGain = (int) Math.round(startPayload.baseCatchXp() * liveMult);

            String statsLine = "x" + hud.previewCombo()
                    + "  " + String.format("%.2fx", liveMult)
                    + "  " + (hud.previewPerfects() + hud.previewGoods()) + "/" + hud.attackCount()
                    + "  +" + estGain + "XP"
                    + (estLoss > 0 ? "  -" + estLoss : "");
            int statsColor = (estLoss > 0 && estLoss > estGain) ? 0xFFFF8080 : 0xFFE6ECF8;
            g.centeredText(statsLine, centerX, hudY + 21, statsColor);
        }

        if ((screenH - bandH * 2) >= 120) {
            Component hint = Component.translatable("lifexp.fishing.duel.feint_hint")
                    .withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("lifexp.fishing.hud.esc_hint").withStyle(ChatFormatting.GRAY));
            g.centeredText(hint, centerX, screenH - bandH - 13, 0xFFCFD6E6);
        }

        if (hud.inCountdown()) {
            g.centeredText(Component.translatable("lifexp.fishing.countdown.ready").withStyle(ChatFormatting.GRAY),
                    centerX, centerY + 22, 0xFFCFD6E6);
        } else if (hud.totalElapsedMs() < hud.goBannerUntilTotalMs()) {
            g.centeredText(Component.translatable("lifexp.fishing.countdown.go").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    centerX, centerY - 24, 0xFF4ADE4A);
        }

        if (!hud.inCountdown() && hud.totalElapsedMs() < hud.lastJudgeUntilTotalMs() && !hud.lastJudgeKey().isEmpty()) {
            int judgeY = Math.min(screenH - bandH - 26, centerY + 20);
            g.centeredText(Component.translatable(hud.lastJudgeKey()).withStyle(ChatFormatting.BOLD),
                    centerX, judgeY, hud.lastJudgeColor());
        }

        if (!hud.inCountdown() && hud.totalElapsedMs() < hud.tempoBannerUntilTotalMs()) {
            int tempoY = showHud ? (hudY + hudH + 5) : (bandH + 8);
            g.centeredText(Component.translatable("lifexp.fishing.tempo_shift").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    centerX, tempoY, 0xFFFFD700);
        }

        if (hud.awaitingResult()) {
            g.centeredText(Component.translatable("lifexp.fishing.awaiting_result").withStyle(ChatFormatting.AQUA),
                    centerX, centerY - 4, 0xFF55E2E9);
        }
    }

    public static void renderDuelResultCard(
            FishingDrawCanvas g,
            int screenW,
            int screenH,
            double edgeBandWidthPct,
            FishingMinigamePayloads.FishingMinigameResultPayload serverResult
    ) {
        FishingMinigameValidator.FishingOutcome outcome =
                FishingMinigameValidator.FishingOutcome.fromOrdinal(serverResult.outcomeOrdinal());
        int accent = FishingCommonWidgets.outcomeAccent(outcome);

        int bandW = DuelPalette.clampInt((int) Math.round(screenW * Math.min(8.0, edgeBandWidthPct) / 100.0), 18, 44);
        int bandH = DuelPalette.clampInt((int) Math.round(screenH * Math.min(8.0, edgeBandWidthPct) / 100.0), 16, 40);
        for (int dir = 0; dir < DuelPalette.DIR_COUNT; dir++) {
            DuelEdgeBandRenderer.drawMiteredEdgeGradient(g, screenW, screenH, dir, bandW, bandH, accent, 0.24f);
        }

        FishingCommonWidgets.renderResultCard(g, screenW, screenH, serverResult);
    }

    private static int[] computeStreakOverflowLabelPos(int dir, int badgeCx, int badgeCy) {
        int step = 8;
        if (dir == DuelPatternGenerator.DIR_LEFT || dir == DuelPatternGenerator.DIR_RIGHT) {
            return new int[]{badgeCx, badgeCy + 14 + 4 * step + 1};
        } else {
            int y = (dir == DuelPatternGenerator.DIR_UP) ? (badgeCy + 10) : (badgeCy - 17);
            return new int[]{badgeCx + 24, y};
        }
    }

    private static void drawColorblindShapeIcon(FishingDrawCanvas g, int dir, int cx, int cy, int color) {
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                g.fill(cx, cy - 2, cx + 1, cy + 3, color);
                g.fill(cx - 1, cy - 1, cx + 2, cy + 2, color);
                g.fill(cx - 2, cy, cx + 3, cy + 1, color);
            }
            case DuelPatternGenerator.DIR_UP -> {
                g.fill(cx, cy - 2, cx + 1, cy - 1, color);
                g.fill(cx - 1, cy - 1, cx + 2, cy, color);
                g.fill(cx - 2, cy, cx + 3, cy + 2, color);
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                g.fill(cx - 2, cy - 2, cx + 3, cy, color);
                g.fill(cx - 2, cy + 1, cx + 3, cy + 3, color);
            }
            case DuelPatternGenerator.DIR_RIGHT -> g.outline(cx - 2, cy - 2, 5, 5, color);
            default -> {
            }
        }
    }
}
