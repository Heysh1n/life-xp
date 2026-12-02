package com.hs1n.lifeXp_challenge.client.fishing.duel;

import com.hs1n.lifeXp_challenge.client.fishing.FishingDrawCanvas;
import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;

/**
 * Отрисовка 4 полупрозрачных краевых полос, скользящей линии подхода,
 * линии удара (hit line) и графических узоров финтов (диагональная штриховка, пунктир, крест X).
 */
public final class DuelEdgeBandRenderer {

    private DuelEdgeBandRenderer() {}

    public static void renderEdgeBandBase(
            FishingDrawCanvas g,
            int screenW,
            int screenH,
            int dir,
            int bandW,
            int bandH,
            boolean colorblindMode,
            int totalElapsedMs,
            boolean inCountdown,
            float intensity,
            boolean isFeint,
            float sweepU,
            boolean inHitWindow,
            boolean inPerfectWindow
    ) {
        int mainColor = isFeint
                ? (colorblindMode ? DuelPalette.COLOR_FEINT_CB_MAIN : DuelPalette.COLOR_FEINT_MAIN)
                : DuelPalette.dirMainColor(dir, colorblindMode);
        int highlightColor = isFeint
                ? (colorblindMode ? DuelPalette.COLOR_FEINT_CB_ALT : DuelPalette.COLOR_FEINT_ACCENT)
                : DuelPalette.dirHighlightColor(dir, colorblindMode);

        // 1) Лёгкий базовый контур-ориентир в покое + нарастание к пику
        float idleAlpha = 0.06f;
        float glowAlpha = idleAlpha + intensity * (isFeint ? 0.50f : 0.56f);
        drawMiteredEdgeGradient(g, screenW, screenH, dir, bandW, bandH, mainColor, glowAlpha);

        // 2) Графический паттерн финта: диагональная штриховка + мигающий крест X + прерывистая кромка
        if (isFeint && intensity > 0.05f) {
            int hatchColor = colorblindMode ? DuelPalette.COLOR_FEINT_CB_ALT : DuelPalette.COLOR_FEINT_ACCENT;
            int hatchAlpha = DuelPalette.clampInt((int) (intensity * (colorblindMode ? 225 : 190)), 24, 235);
            drawFeintHatching(g, screenW, screenH, dir, bandW, bandH, colorblindMode,
                    (hatchAlpha << 24) | (hatchColor & 0x00FFFFFF));

            boolean blinkOn = ((totalElapsedMs / 85) % 2 == 0);
            int crossRgb = blinkOn
                    ? (colorblindMode ? 0xFFFFFF : (DuelPalette.COLOR_FEINT_MAIN & 0x00FFFFFF))
                    : (colorblindMode ? (DuelPalette.COLOR_FEINT_CB_MAIN & 0x00FFFFFF) : (DuelPalette.COLOR_FEINT_ACCENT & 0x00FFFFFF));
            int crossAlpha = DuelPalette.clampInt((int) ((blinkOn ? 0.95f : 0.55f) * intensity * 255.0f), 30, 255);
            drawFeintCrossOnBand(g, screenW, screenH, dir, bandW, bandH, (crossAlpha << 24) | crossRgb);
            drawDashedEdgeTrim(g, screenW, screenH, dir, (crossAlpha << 24) | crossRgb);
        }

        // 3) Скользящая линия подхода + чёткая линия удара (hit line) на пике ATTACK
        if (!inCountdown && !isFeint && sweepU >= 0.0f) {
            if (sweepU < 0.99f) {
                int sweepAlpha = DuelPalette.clampInt((int) ((0.22f + 0.68f * sweepU) * 255.0f), 30, 230);
                int sweepRgb = (sweepU > 0.75f) ? (highlightColor & 0x00FFFFFF) : (mainColor & 0x00FFFFFF);
                drawEdgeSweepLine(g, screenW, screenH, dir, bandW, bandH, sweepU, (sweepAlpha << 24) | sweepRgb);
            }

            if (inHitWindow) {
                int trimThickness = inPerfectWindow ? 4 : 3;
                int trimColor = inPerfectWindow ? 0xFFFFFFFF : ((0xEE << 24) | (highlightColor & 0x00FFFFFF));
                drawSolidEdgeTrim(g, screenW, screenH, dir, trimThickness, trimColor);
                if (inPerfectWindow) {
                    drawSolidEdgeTrimOffset(g, screenW, screenH, dir, 4, 2, (0xCC << 24) | (mainColor & 0x00FFFFFF));
                }
            } else if (intensity > 0.25f) {
                int edgeAlpha = DuelPalette.clampInt((int) (intensity * 190.0f), 25, 200);
                drawSolidEdgeTrim(g, screenW, screenH, dir, 2, (edgeAlpha << 24) | (highlightColor & 0x00FFFFFF));
            }
        }
    }

    /**
     * Многоступенчатый градиент полосы вдоль края экрана (от края к центру)
     * со скошенными углами 45° — 4 стороны никогда не перекрываются в углах.
     */
    public static void drawMiteredEdgeGradient(
            FishingDrawCanvas g, int screenW, int screenH,
            int dir, int bandW, int bandH, int rgbColor, float maxAlpha
    ) {
        if (maxAlpha <= 0.005f) return;
        int rgb = rgbColor & 0x00FFFFFF;

        for (int s = 0; s < DuelPalette.GRADIENT_STRIPS; s++) {
            float frac = (float) s / (float) DuelPalette.GRADIENT_STRIPS;
            float falloff = (1.0f - frac) * (1.0f - frac);
            int alpha = DuelPalette.clampInt((int) Math.round(maxAlpha * falloff * 255.0f), 0, 240);
            if (alpha <= 2) continue;
            int col = (alpha << 24) | rgb;

            int xA = (s * bandW) / DuelPalette.GRADIENT_STRIPS;
            int xB = ((s + 1) * bandW) / DuelPalette.GRADIENT_STRIPS;
            int yA = (s * bandH) / DuelPalette.GRADIENT_STRIPS;
            int yB = ((s + 1) * bandH) / DuelPalette.GRADIENT_STRIPS;

            switch (dir) {
                case DuelPatternGenerator.DIR_LEFT -> {
                    int y2 = screenH - yA;
                    if (xB > xA && y2 > yA) g.fill(xA, yA, xB, y2, col);
                }
                case DuelPatternGenerator.DIR_RIGHT -> {
                    int x1 = screenW - xB;
                    int x2 = screenW - xA;
                    int y2 = screenH - yA;
                    if (x2 > x1 && y2 > yA) g.fill(x1, yA, x2, y2, col);
                }
                case DuelPatternGenerator.DIR_UP -> {
                    int x2 = screenW - xB;
                    if (x2 > xB && yB > yA) g.fill(xB, yA, x2, yB, col);
                }
                case DuelPatternGenerator.DIR_DOWN -> {
                    int x2 = screenW - xB;
                    int y1 = screenH - yB;
                    int y2 = screenH - yA;
                    if (x2 > xB && y2 > y1) g.fill(xB, y1, x2, y2, col);
                }
                default -> {
                }
            }
        }
    }

    public static void drawSolidEdgeTrim(FishingDrawCanvas g, int screenW, int screenH, int dir, int thickness, int color) {
        drawSolidEdgeTrimOffset(g, screenW, screenH, dir, 0, thickness, color);
    }

    public static void drawSolidEdgeTrimOffset(FishingDrawCanvas g, int screenW, int screenH, int dir, int offset, int thickness, int color) {
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT ->
                    g.fill(offset, offset, offset + thickness, screenH - offset, color);
            case DuelPatternGenerator.DIR_RIGHT ->
                    g.fill(screenW - offset - thickness, offset, screenW - offset, screenH - offset, color);
            case DuelPatternGenerator.DIR_UP ->
                    g.fill(offset, offset, screenW - offset, offset + thickness, color);
            case DuelPatternGenerator.DIR_DOWN ->
                    g.fill(offset, screenH - offset - thickness, screenW - offset, screenH - offset, color);
            default -> {
            }
        }
    }

    public static void drawFeintCrossOnBand(FishingDrawCanvas g, int screenW, int screenH, int dir, int bandW, int bandH, int color) {
        int[] bcx = new int[DuelPalette.DIR_COUNT];
        int[] bcy = new int[DuelPalette.DIR_COUNT];
        DuelHudRenderer.computeBadgePosition(screenW, screenH, dir, bandW, bandH, bcx, bcy);
        int cx = bcx[dir];
        int cy = bcy[dir];
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT, DuelPatternGenerator.DIR_RIGHT -> cy -= 20;
            case DuelPatternGenerator.DIR_UP, DuelPatternGenerator.DIR_DOWN -> cx += 34;
            default -> {
            }
        }
        int r = 6;
        for (int d = -r; d <= r; d++) {
            g.fill(cx + d - 1, cy + d - 1, cx + d + 1, cy + d + 1, color);
            g.fill(cx + d - 1, cy - d - 1, cx + d + 1, cy - d + 1, color);
        }
    }

    private static void drawEdgeSweepLine(FishingDrawCanvas g, int screenW, int screenH, int dir, int bandW, int bandH, float sweepU, int color) {
        float remain = 1.0f - DuelPalette.clamp01(sweepU);
        int thickness = 2;
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                int x = Math.round(remain * (bandW - thickness));
                int insetY = Math.round(remain * bandH);
                g.fill(x, insetY, x + thickness, screenH - insetY, color);
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                int x = screenW - thickness - Math.round(remain * (bandW - thickness));
                int insetY = Math.round(remain * bandH);
                g.fill(x, insetY, x + thickness, screenH - insetY, color);
            }
            case DuelPatternGenerator.DIR_UP -> {
                int y = Math.round(remain * (bandH - thickness));
                int insetX = Math.round(remain * bandW);
                g.fill(insetX, y, screenW - insetX, y + thickness, color);
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                int y = screenH - thickness - Math.round(remain * (bandH - thickness));
                int insetX = Math.round(remain * bandW);
                g.fill(insetX, y, screenW - insetX, y + thickness, color);
            }
            default -> {
            }
        }
    }

    private static void drawDashedEdgeTrim(FishingDrawCanvas g, int screenW, int screenH, int dir, int color) {
        int dash = 10;
        int step = 18;
        int thick = 3;
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                for (int y = 4; y < screenH - 4; y += step) {
                    g.fill(0, y, thick, Math.min(screenH - 4, y + dash), color);
                }
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                for (int y = 4; y < screenH - 4; y += step) {
                    g.fill(screenW - thick, y, screenW, Math.min(screenH - 4, y + dash), color);
                }
            }
            case DuelPatternGenerator.DIR_UP -> {
                for (int x = 4; x < screenW - 4; x += step) {
                    g.fill(x, 0, Math.min(screenW - 4, x + dash), thick, color);
                }
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                for (int x = 4; x < screenW - 4; x += step) {
                    g.fill(x, screenH - thick, Math.min(screenW - 4, x + dash), screenH, color);
                }
            }
            default -> {
            }
        }
    }

    private static void drawFeintHatching(FishingDrawCanvas g, int screenW, int screenH, int dir,
                                          int bandW, int bandH, boolean colorblindMode, int color) {
        int spacing = colorblindMode ? 12 : 16;
        int seg = colorblindMode ? 3 : 2;
        int depthW = Math.max(10, (bandW * 3) / 4);
        int depthH = Math.max(10, (bandH * 3) / 4);

        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                for (int baseY = bandH / 2; baseY < screenH - bandH / 2; baseY += spacing) {
                    for (int d = 0; d < depthW; d += 4) {
                        int py = baseY + (d / 2);
                        if (py >= 2 && py < screenH - 2) {
                            g.fill(d, py, d + seg, py + seg, color);
                        }
                    }
                }
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                for (int baseY = bandH / 2; baseY < screenH - bandH / 2; baseY += spacing) {
                    for (int d = 0; d < depthW; d += 4) {
                        int px = screenW - seg - d;
                        int py = baseY + (d / 2);
                        if (py >= 2 && py < screenH - 2) {
                            g.fill(px, py, px + seg, py + seg, color);
                        }
                    }
                }
            }
            case DuelPatternGenerator.DIR_UP -> {
                for (int baseX = bandW / 2; baseX < screenW - bandW / 2; baseX += spacing) {
                    for (int d = 0; d < depthH; d += 4) {
                        int px = baseX + (d / 2);
                        if (px >= 2 && px < screenW - 2) {
                            g.fill(px, d, px + seg, d + seg, color);
                        }
                    }
                }
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                for (int baseX = bandW / 2; baseX < screenW - bandW / 2; baseX += spacing) {
                    for (int d = 0; d < depthH; d += 4) {
                        int px = baseX + (d / 2);
                        int py = screenH - seg - d;
                        if (px >= 2 && px < screenW - 2) {
                            g.fill(px, py, px + seg, py + seg, color);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }
}
