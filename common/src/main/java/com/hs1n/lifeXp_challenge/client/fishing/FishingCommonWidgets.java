package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Идентичные для режимов PIANO и DUEL элементы отрисовки:
 * крупные пиксельные цифры обратного отсчёта и стандартная карточка результата.
 */
public final class FishingCommonWidgets {

    // Пиксельные матрицы 5x7 для крупных цифр отсчёта (0..9)
    private static final String[][] DIGIT_BITMAPS = {
            {"01110", "10001", "10011", "10101", "11001", "10001", "01110"}, // 0
            {"00100", "01100", "00100", "00100", "00100", "00100", "01110"}, // 1
            {"01110", "10001", "00001", "00110", "01000", "10000", "11111"}, // 2
            {"01110", "10001", "00001", "00110", "00001", "10001", "01110"}, // 3
            {"00010", "00110", "01010", "10010", "11111", "00010", "00010"}, // 4
            {"11111", "10000", "11110", "00001", "00001", "10001", "01110"}, // 5
            {"01110", "10000", "11110", "10001", "10001", "10001", "01110"}, // 6
            {"11111", "00001", "00010", "00100", "01000", "01000", "01000"}, // 7
            {"01110", "10001", "10001", "01110", "10001", "10001", "01110"}, // 8
            {"01110", "10001", "10001", "01111", "00001", "00001", "01110"}  // 9
    };

    private FishingCommonWidgets() {}

    public static void drawBigNumber(FishingDrawCanvas g, int number, int centerX, int topY, int color) {
        String s = String.valueOf(Math.max(0, number));
        int scale = 5;
        int charW = 5 * scale;
        int gap = 4;
        int totalW = s.length() * charW + (s.length() - 1) * gap;
        int startX = centerX - totalW / 2;

        for (int idx = 0; idx < s.length(); idx++) {
            int digit = s.charAt(idx) - '0';
            if (digit < 0 || digit > 9) continue;
            String[] rows = DIGIT_BITMAPS[digit];
            int dx = startX + idx * (charW + gap);
            for (int r = 0; r < rows.length; r++) {
                String row = rows[r];
                for (int c = 0; c < row.length(); c++) {
                    if (row.charAt(c) == '1') {
                        int px = dx + c * scale;
                        int py = topY + r * scale;
                        g.fill(px + 1, py + 1, px + scale + 1, py + scale + 1, 0xAA000000);
                        g.fill(px, py, px + scale, py + scale, color);
                    }
                }
            }
        }
    }

    public static void renderResultCard(
            FishingDrawCanvas g,
            int screenWidth,
            int screenHeight,
            FishingMinigamePayloads.FishingMinigameResultPayload serverResult
    ) {
        int cardW = 240;
        int cardH = 156;
        int cardX = (screenWidth - cardW) / 2;
        int cardY = (screenHeight - cardH) / 2;

        FishingMinigameValidator.FishingOutcome outcome =
                FishingMinigameValidator.FishingOutcome.fromOrdinal(serverResult.outcomeOrdinal());
        int accent = outcomeAccent(outcome);

        g.fill(cardX, cardY, cardX + cardW, cardY + cardH, 0xE6101218);
        g.outline(cardX, cardY, cardW, cardH, accent);
        g.fill(cardX + 12, cardY + 28, cardX + cardW - 12, cardY + 29, 0xFF343846);

        g.nextTextLayer();

        g.centeredText(Component.translatable(outcomeTitleKey(outcome)).withStyle(ChatFormatting.BOLD),
                screenWidth / 2, cardY + 12, accent);

        int pct = (int) Math.round(serverResult.accuracy() * 100.0);
        g.centeredText(
                Component.translatable("lifexp.fishing.result.counts",
                        serverResult.perfectCount(), serverResult.goodCount(), serverResult.missCount()),
                screenWidth / 2, cardY + 36, 0xFFDDDDDD);

        g.centeredText(
                Component.translatable("lifexp.fishing.result.combo_acc",
                        serverResult.maxCombo(), String.format("%.2f", serverResult.rewardMultiplier()), pct),
                screenWidth / 2, cardY + 52, 0xFF55E2E9);

        String xpLine = "+" + serverResult.xpGained() + " XP"
                + (serverResult.xpLost() > 0 ? "  |  -" + serverResult.xpLost() + " XP" : "");
        g.centeredText(Component.literal(xpLine), screenWidth / 2, cardY + 70,
                serverResult.xpGained() >= serverResult.xpLost() ? 0xFF4ADE4A : 0xFFFF6666);

        if (serverResult.caughtSummary() != null && !serverResult.caughtSummary().isEmpty()) {
            Component catchText = serverResult.upgradedDrop()
                    ? Component.translatable("lifexp.fishing.result.caught_upgraded", serverResult.caughtSummary())
                    : Component.translatable("lifexp.fishing.result.caught", serverResult.caughtSummary());
            g.wordWrap(catchText, cardX + 14, cardY + 88, cardW - 28, 0xFFFFE57F);
        } else {
            g.centeredText(Component.translatable("lifexp.fishing.result.escaped"),
                    screenWidth / 2, cardY + 92, 0xFFFF7777);
        }
    }

    public static int outcomeAccent(FishingMinigameValidator.FishingOutcome outcome) {
        return switch (outcome) {
            case PERFECT -> 0xFFFFD700;
            case SUCCESS -> 0xFF4ADE4A;
            case FAIL -> 0xFFFF5555;
        };
    }

    public static String outcomeTitleKey(FishingMinigameValidator.FishingOutcome outcome) {
        return switch (outcome) {
            case PERFECT -> "lifexp.fishing.result.perfect";
            case SUCCESS -> "lifexp.fishing.result.success";
            case FAIL -> "lifexp.fishing.result.fail";
        };
    }
}
