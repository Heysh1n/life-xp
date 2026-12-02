package com.hs1n.lifeXp_challenge.client.fishing.osu;

/**
 * Цветовая палитра комбо-групп и индикаторов режима «osu! Circles».
 */
public final class OsuPalette {

    // 5 ярких контрастных цветов для комбо-групп (сменяются каждые 4–6 нот или после паузы)
    private static final int[] COMBO_GROUP_MAIN = {
            0xFF22D3EE, // бирюзовый
            0xFF34D399, // изумрудный
            0xFFFBBF24, // золотистый
            0xFFF472B6, // кораллово-розовый
            0xFFA78BFA  // сиреневый
    };

    private static final int[] COMBO_GROUP_INNER = {
            0xFF0E7490,
            0xFF065F46,
            0xFFB45309,
            0xFF9D174D,
            0xFF5B21B6
    };

    public static final int COLOR_PERFECT = 0xFFFFD700;
    public static final int COLOR_GOOD    = 0xFF55E2E9;
    public static final int COLOR_MISS    = 0xFFFF5555;

    public static final int POPUP_DURATION_MS = 560;
    public static final int BURST_DURATION_MS = 260;

    private OsuPalette() {}

    public static int comboMain(int comboGroup) {
        int idx = Math.floorMod(comboGroup, COMBO_GROUP_MAIN.length);
        return COMBO_GROUP_MAIN[idx];
    }

    public static int comboInner(int comboGroup) {
        int idx = Math.floorMod(comboGroup, COMBO_GROUP_INNER.length);
        return COMBO_GROUP_INNER[idx];
    }

    public static int withAlpha(int argb, float alpha01) {
        int a = Math.max(0, Math.min(255, Math.round(alpha01 * 255.0f)));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }
}
