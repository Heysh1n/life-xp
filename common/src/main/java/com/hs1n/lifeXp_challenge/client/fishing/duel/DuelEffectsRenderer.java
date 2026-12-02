package com.hs1n.lifeXp_challenge.client.fishing.duel;

import com.hs1n.lifeXp_challenge.client.fishing.FishingDrawCanvas;
import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;

import java.util.Arrays;
import java.util.List;

/**
 * Состояние и отрисовка эффектов откликов на полосах (вспышки PERFECT/GOOD/MISS/FEINT_BAITED,
 * искры при PERFECT), центрального силуэта рыбы и опциональных классических колец (legacyRings).
 */
public final class DuelEffectsRenderer {

    public enum EdgeFeedback {
        NONE,
        PERFECT,
        GOOD,
        MISS,
        FEINT_BAITED
    }

    private static final int LEGACY_RING_OFFSET = 54;
    private static final int LEGACY_TARGET_HALF = 10;

    // Компактный пиксельный силуэт рыбы (13x7)
    private static final String[] FISH_SILHOUETTE = {
            "0000111000000",
            "1001111110000",
            "1111111111100",
            "0111111111211",
            "1111111111100",
            "1001111110000",
            "0000110000000"
    };

    private final EdgeFeedback[] edgeFeedback = new EdgeFeedback[DuelPalette.DIR_COUNT];
    private final int[] feedbackStartMs = new int[DuelPalette.DIR_COUNT];
    private final int[] feedbackDurationMs = new int[DuelPalette.DIR_COUNT];
    private final int[] sparkStartMs = new int[DuelPalette.DIR_COUNT];
    private final int[] sparkSeed = new int[DuelPalette.DIR_COUNT];

    public DuelEffectsRenderer() {
        Arrays.fill(edgeFeedback, EdgeFeedback.NONE);
        Arrays.fill(feedbackStartMs, Integer.MIN_VALUE / 4);
        Arrays.fill(sparkStartMs, Integer.MIN_VALUE / 4);
    }

    /**
     * Запускает вспышку/импульс отклика на полосе, при необходимости слегка укорачивая длительность,
     * чтобы перед следующим ударом с той же стороны оставался чёткий тёмный зазор.
     */
    public void triggerEdgeFeedback(
            int dir,
            EdgeFeedback type,
            int baseDurationMs,
            int visualTimeMs,
            int afterEventIdx,
            List<DuelPatternGenerator.DuelEvent> events,
            boolean[] eventResolved,
            int[] approachStarts
    ) {
        int duration = baseDurationMs;
        int startSearch = Math.max(0, afterEventIdx + 1);
        for (int i = startSearch; i < events.size(); i++) {
            if (eventResolved[i]) continue;
            if (events.get(i).direction() == dir) {
                int gapToNextRamp = approachStarts[i] - visualTimeMs;
                if (gapToNextRamp > 0 && gapToNextRamp < duration + 25) {
                    duration = Math.max(70, gapToNextRamp - 25);
                }
                break;
            }
        }
        edgeFeedback[dir] = type;
        feedbackStartMs[dir] = visualTimeMs;
        feedbackDurationMs[dir] = duration;
    }

    public void triggerPerfectSparks(int dir, int visualTimeMs, int seed) {
        sparkStartMs[dir] = visualTimeMs;
        sparkSeed[dir] = seed;
    }

    public float computeEffectiveEdgeBrightness(int dir, float rampIntensity, int visualTimeMs) {
        float b = rampIntensity;
        int fbAge = visualTimeMs - feedbackStartMs[dir];
        if (edgeFeedback[dir] != EdgeFeedback.NONE && fbAge >= 0 && fbAge < feedbackDurationMs[dir]) {
            float decay = 1.0f - (float) fbAge / Math.max(1, feedbackDurationMs[dir]);
            b = Math.max(b, decay);
        }
        return DuelPalette.clamp01(b);
    }

    public void renderFeedbackOverlay(
            FishingDrawCanvas g, int screenW, int screenH,
            int dir, int bandW, int bandH,
            boolean colorblindMode, boolean isFeint, int visualTimeMs
    ) {
        int fbAge = visualTimeMs - feedbackStartMs[dir];
        if (edgeFeedback[dir] == EdgeFeedback.NONE || fbAge < 0 || fbAge >= feedbackDurationMs[dir]) {
            return;
        }
        int highlightColor = isFeint
                ? (colorblindMode ? DuelPalette.COLOR_FEINT_CB_ALT : DuelPalette.COLOR_FEINT_ACCENT)
                : DuelPalette.dirHighlightColor(dir, colorblindMode);

        float progress = (float) fbAge / Math.max(1, feedbackDurationMs[dir]);
        float decay = (1.0f - progress) * (1.0f - progress);
        switch (edgeFeedback[dir]) {
            case PERFECT -> {
                DuelEdgeBandRenderer.drawMiteredEdgeGradient(g, screenW, screenH, dir, bandW, bandH, 0xFFFFFFFF, 0.62f * decay);
                DuelEdgeBandRenderer.drawMiteredEdgeGradient(g, screenW, screenH, dir, bandW, bandH, highlightColor, 0.45f * decay);
                int trimA = DuelPalette.clampInt((int) (decay * 255.0f), 0, 255);
                DuelEdgeBandRenderer.drawSolidEdgeTrim(g, screenW, screenH, dir, 5, (trimA << 24) | 0xFFFFFF);
            }
            case GOOD -> {
                DuelEdgeBandRenderer.drawMiteredEdgeGradient(g, screenW, screenH, dir, bandW, bandH, highlightColor, 0.44f * decay);
                int trimA = DuelPalette.clampInt((int) (decay * 220.0f), 0, 220);
                DuelEdgeBandRenderer.drawSolidEdgeTrim(g, screenW, screenH, dir, 3, (trimA << 24) | (highlightColor & 0x00FFFFFF));
            }
            case MISS -> {
                DuelEdgeBandRenderer.drawMiteredEdgeGradient(g, screenW, screenH, dir, bandW, bandH, DuelPalette.COLOR_MISS_DARK_RED, 0.58f * decay);
                int trimA = DuelPalette.clampInt((int) (decay * 210.0f), 0, 210);
                DuelEdgeBandRenderer.drawSolidEdgeTrim(g, screenW, screenH, dir, 3, (trimA << 24) | (DuelPalette.COLOR_MISS_DARK_RED & 0x00FFFFFF));
            }
            case FEINT_BAITED -> {
                DuelEdgeBandRenderer.drawMiteredEdgeGradient(g, screenW, screenH, dir, bandW, bandH, DuelPalette.COLOR_BAITED_FLASH, 0.72f * decay);
                int trimA = DuelPalette.clampInt((int) (decay * 255.0f), 0, 255);
                DuelEdgeBandRenderer.drawSolidEdgeTrim(g, screenW, screenH, dir, 4, (trimA << 24) | (DuelPalette.COLOR_BAITED_FLASH & 0x00FFFFFF));
                DuelEdgeBandRenderer.drawFeintCrossOnBand(g, screenW, screenH, dir, bandW, bandH, (trimA << 24) | 0xFFFFFF);
            }
            default -> {
            }
        }
    }

    public void renderAllPerfectSparks(FishingDrawCanvas g, int screenW, int screenH,
                                       int bandW, int bandH, boolean colorblindMode, int visualTimeMs) {
        for (int dir = 0; dir < DuelPalette.DIR_COUNT; dir++) {
            int sparkAge = visualTimeMs - sparkStartMs[dir];
            if (sparkAge >= 0 && sparkAge < DuelPalette.PERFECT_SPARK_MS) {
                drawPerfectSparks(g, screenW, screenH, dir, bandW, bandH, colorblindMode,
                        (float) sparkAge / DuelPalette.PERFECT_SPARK_MS, sparkSeed[dir]);
            }
        }
    }

    private static void drawPerfectSparks(FishingDrawCanvas g, int screenW, int screenH, int dir,
                                          int bandW, int bandH, boolean colorblindMode, float progress, int seed) {
        float fade = (1.0f - progress) * (1.0f - progress);
        int alpha = DuelPalette.clampInt((int) (fade * 255.0f), 0, 255);
        if (alpha <= 6) return;

        int sparkCount = 14;
        int mainRgb = DuelPalette.dirMainColor(dir, colorblindMode) & 0x00FFFFFF;
        int hiRgb = DuelPalette.dirHighlightColor(dir, colorblindMode) & 0x00FFFFFF;
        float easeOut = 1.0f - (1.0f - progress) * (1.0f - progress);

        for (int i = 0; i < sparkCount; i++) {
            int h = DuelPalette.mixHash(seed + i * 374761393);
            float along = ((h & 0xFF) / 255.0f);
            float speedMul = 0.65f + (((h >>> 8) & 0xFF) / 255.0f) * 0.85f;
            float lateralDrift = ((((h >>> 16) & 0xFF) / 255.0f) - 0.5f) * 18.0f * progress;
            int size = (progress < 0.45f) ? 3 : ((progress < 0.78f) ? 2 : 1);
            int rgb = (i % 3 == 0) ? 0xFFFFE57F : ((i % 2 == 0) ? hiRgb : mainRgb);
            int col = (alpha << 24) | rgb;

            int px;
            int py;
            switch (dir) {
                case DuelPatternGenerator.DIR_LEFT -> {
                    int dist = Math.round(easeOut * bandW * 1.45f * speedMul);
                    px = 2 + dist;
                    py = Math.round(bandH * 0.5f + along * Math.max(10, screenH - bandH) + lateralDrift);
                }
                case DuelPatternGenerator.DIR_RIGHT -> {
                    int dist = Math.round(easeOut * bandW * 1.45f * speedMul);
                    px = screenW - 2 - size - dist;
                    py = Math.round(bandH * 0.5f + along * Math.max(10, screenH - bandH) + lateralDrift);
                }
                case DuelPatternGenerator.DIR_UP -> {
                    int dist = Math.round(easeOut * bandH * 1.45f * speedMul);
                    px = Math.round(bandW * 0.5f + along * Math.max(10, screenW - bandW) + lateralDrift);
                    py = 2 + dist;
                }
                default -> {
                    int dist = Math.round(easeOut * bandH * 1.45f * speedMul);
                    px = Math.round(bandW * 0.5f + along * Math.max(10, screenW - bandW) + lateralDrift);
                    py = screenH - 2 - size - dist;
                }
            }
            g.fill(px, py, px + size, py + size, col);
        }
    }

    public static void drawFishSilhouette(FishingDrawCanvas g, int cx, int cy, boolean pulseBig, int accent) {
        int px = 2;
        int w = FISH_SILHOUETTE[0].length() * px;
        int h = FISH_SILHOUETTE.length * px;
        int sx = cx - w / 2;
        int sy = cy - h / 2 - (pulseBig ? 1 : 0);
        int bodyColor = (accent & 0x00FFFFFF) | (pulseBig ? 0xD8000000 : 0xB8000000);
        for (int r = 0; r < FISH_SILHOUETTE.length; r++) {
            String row = FISH_SILHOUETTE[r];
            for (int c = 0; c < row.length(); c++) {
                char ch = row.charAt(c);
                if (ch == '0') continue;
                int x = sx + c * px;
                int y = sy + r * px;
                g.fill(x + 1, y + 1, x + px + 1, y + px + 1, 0x55000000);
                g.fill(x, y, x + px, y + px, ch == '2' ? 0xDD0A0C12 : bodyColor);
            }
        }
    }

    public static void renderLegacyRingsGeometry(
            FishingDrawCanvas g,
            int centerX,
            int centerY,
            boolean colorblindMode,
            int totalElapsedMs,
            int visualTimeMs,
            boolean inCountdown,
            double goodWin,
            List<DuelPatternGenerator.DuelEvent> events,
            boolean[] eventResolved,
            int[] approachStarts
    ) {
        for (int dir = 0; dir < DuelPalette.DIR_COUNT; dir++) {
            int tx = centerX + DuelPalette.DIR_DX[dir] * LEGACY_RING_OFFSET;
            int ty = centerY + DuelPalette.DIR_DY[dir] * LEGACY_RING_OFFSET;
            int col = DuelPalette.dirMainColor(dir, colorblindMode);
            g.fill(tx - LEGACY_TARGET_HALF, ty - LEGACY_TARGET_HALF, tx + LEGACY_TARGET_HALF, ty + LEGACY_TARGET_HALF,
                    (col & 0x00FFFFFF) | 0x1E000000);
            g.outline(tx - LEGACY_TARGET_HALF, ty - LEGACY_TARGET_HALF, LEGACY_TARGET_HALF * 2, LEGACY_TARGET_HALF * 2,
                    (col & 0x00FFFFFF) | 0x88000000);
        }
        if (inCountdown) return;

        for (int i = 0; i < events.size(); i++) {
            if (eventResolved[i]) continue;
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            if (visualTimeMs < approachStarts[i]) continue;
            if (visualTimeMs > ev.timeMs() + goodWin) continue;

            int span = Math.max(1, ev.timeMs() - approachStarts[i]);
            float u = DuelPalette.clamp01((float) (visualTimeMs - approachStarts[i]) / (float) span);
            int dir = ev.direction();
            int tx = centerX + DuelPalette.DIR_DX[dir] * LEGACY_RING_OFFSET;
            int ty = centerY + DuelPalette.DIR_DY[dir] * LEGACY_RING_OFFSET;
            int half = LEGACY_TARGET_HALF + Math.round((1.0f - u) * 18.0f);

            if (ev.type() == DuelPatternGenerator.DuelEventType.FEINT) {
                int feintCol = ((totalElapsedMs / 90) % 2 == 0) ? DuelPalette.COLOR_FEINT_MAIN : DuelPalette.COLOR_FEINT_ACCENT;
                g.outline(tx - half, ty - half, half * 2, half * 2, feintCol);
            } else {
                g.outline(tx - half, ty - half, half * 2, half * 2, DuelPalette.dirMainColor(dir, colorblindMode));
            }
        }
    }
}
