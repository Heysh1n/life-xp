package com.hs1n.lifeXp_challenge.client.fishing.duel;

import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;

/**
 * Палитры (обычная и для дальтоников Okabe-Ito), константы длительностей откликов
 * и математические утилиты для отрисовки режима DUEL.
 */
public final class DuelPalette {

    public static final int DIR_COUNT = DuelPatternGenerator.DIRECTION_COUNT;
    public static final int GRADIENT_STRIPS = 10;

    // Смещения 4 направлений: 0=LEFT, 1=UP, 2=DOWN, 3=RIGHT
    public static final int[] DIR_DX = {-1, 0, 0, 1};
    public static final int[] DIR_DY = {0, -1, 1, 0};

    // Стандартная палитра: зелёный / голубой / золотой / оранжевый
    private static final int[] STD_MAIN      = {0xFF3CE85A, 0xFF2EDBF0, 0xFFFFCA28, 0xFFFF782E};
    private static final int[] STD_HIGHLIGHT = {0xFFD8FFE0, 0xFFD2FAFF, 0xFFFFF4C2, 0xFFFFDEC7};

    // Палитра для дальтоников (Okabe-Ito): небесно-голубой / янтарный / сине-зелёный / яркий жёлтый
    private static final int[] CB_MAIN       = {0xFF56B4E9, 0xFFE69F00, 0xFF009E73, 0xFFF0E442};
    private static final int[] CB_HIGHLIGHT  = {0xFFDDF2FF, 0xFFFFECB8, 0xFFC2F7E7, 0xFFFFFCC4};

    public static final int COLOR_FEINT_MAIN     = 0xFFFF2A6D;
    public static final int COLOR_FEINT_ACCENT   = 0xFFB83DFF;
    public static final int COLOR_FEINT_CB_MAIN  = 0xFFCC79A7;
    public static final int COLOR_FEINT_CB_ALT   = 0xFFFFFFFF;
    public static final int COLOR_MISS_DARK_RED  = 0xFFAA1C28;
    public static final int COLOR_BAITED_FLASH   = 0xFFFF1E4C;

    public static final int PERFECT_FLASH_MS = 230;
    public static final int PERFECT_SPARK_MS = 340;
    public static final int GOOD_FLASH_MS    = 180;
    public static final int MISS_FLASH_MS    = 220;
    public static final int BAITED_FLASH_MS  = 280;
    public static final int FEINT_FADE_MS    = 120;

    private DuelPalette() {}

    public static int dirMainColor(int dir, boolean colorblindMode) {
        return colorblindMode ? CB_MAIN[dir] : STD_MAIN[dir];
    }

    public static int dirHighlightColor(int dir, boolean colorblindMode) {
        return colorblindMode ? CB_HIGHLIGHT[dir] : STD_HIGHLIGHT[dir];
    }

    public static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    public static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public static int mixHash(int x) {
        x ^= (x >>> 16);
        x *= 0x7FEB352D;
        x ^= (x >>> 15);
        x *= 0x846CA68B;
        x ^= (x >>> 16);
        return x;
    }
}
