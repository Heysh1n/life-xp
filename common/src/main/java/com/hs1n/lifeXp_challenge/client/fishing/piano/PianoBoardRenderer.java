package com.hs1n.lifeXp_challenge.client.fishing.piano;

import com.hs1n.lifeXp_challenge.client.fishing.FishingCommonWidgets;
import com.hs1n.lifeXp_challenge.client.fishing.FishingDrawCanvas;
import com.hs1n.lifeXp_challenge.client.fishing.FishingKeyMappings;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Отрисовка игровой доски режима «Пианино» (дорожки, падающие пузырьки-ноты,
 * линия попадания, отсчёт и боковая панель статистики) через версионно-независимый {@link FishingDrawCanvas}.
 */
public final class PianoBoardRenderer {

    // Цвета в стиле LIFE-XP Challenge (ARGB)
    private static final int COLOR_PANEL_BG = 0xCC0D0E13;
    private static final int COLOR_PANEL_BORDER = 0xFF3E4454;
    private static final int COLOR_LANE_ALT_BG = 0x331B1E28;
    private static final int COLOR_LANE_DIVIDER = 0x6640485C;
    private static final int COLOR_HIT_LINE = 0xFFE8F4FF;
    private static final int COLOR_HIT_ZONE_GLOW = 0x3355E2E9;

    // Цвета дорожек (основной / блик / тень / контур)
    private static final int[] LANE_MAIN      = {0xFF4ADE4A, 0xFF55E2E9, 0xFFFFD700, 0xFFFF6EC7, 0xFFFF9248, 0xFF9F7AEA};
    private static final int[] LANE_HIGHLIGHT = {0xFFC8FFA0, 0xFFD5FFFF, 0xFFFFF59D, 0xFFFFD1EE, 0xFFFFD6B8, 0xFFE2D4FF};
    private static final int[] LANE_SHADOW    = {0xFF158015, 0xFF15767A, 0xFFB8860B, 0xFFA62676, 0xFFA84C10, 0xFF553C9A};
    private static final int[] LANE_OUTLINE   = {0xFF0A2B0A, 0xFF0B2D30, 0xFF382500, 0xFF380D28, 0xFF3A1A05, 0xFF21133D};

    private static final int LANE_WIDTH = 36;
    private static final int BOARD_HEIGHT = 206;
    private static final int HIT_LINE_OFFSET_FROM_BOTTOM = 32;
    private static final int HEADER_HEIGHT = 24;

    public record RenderState(
            int totalElapsedMs,
            int patternElapsedMs,
            int countdownMs,
            boolean inCountdown,
            boolean awaitingResult,
            long nowWall,
            int laneCount,
            boolean[] noteResolved,
            long[] laneFlashUntilMs,
            long goBannerUntilMs,
            long tempoBannerUntilMs,
            String lastJudgeKey,
            int lastJudgeColor,
            long lastJudgeUntilMs,
            int previewCombo,
            int previewMaxCombo,
            int previewPerfects,
            int previewGoods,
            int totalMisses
    ) {
    }

    private PianoBoardRenderer() {}

    public static void renderPlayBoard(
            FishingDrawCanvas g,
            int screenWidth,
            int screenHeight,
            FishingCatchTier tier,
            FishingMinigamePayloads.StartFishingMinigamePayload startPayload,
            FishingPatternGenerator.GeneratedPattern pattern,
            RenderState st
    ) {
        int boardW = st.laneCount() * LANE_WIDTH + 12;
        int boardX = (screenWidth - boardW) / 2;
        int boardY = Math.max(16, (screenHeight - BOARD_HEIGHT) / 2);
        int lanesX = boardX + 6;
        int playTopY = boardY + HEADER_HEIGHT;
        int hitLineY = boardY + BOARD_HEIGHT - HIT_LINE_OFFSET_FROM_BOTTOM;

        // Фон игровой доски
        g.fill(boardX, boardY, boardX + boardW, boardY + BOARD_HEIGHT, COLOR_PANEL_BG);
        g.outline(boardX, boardY, boardW, BOARD_HEIGHT, tier.getAccentColor());

        // Прогресс-бар трека вверху панели
        float trackProgress = st.inCountdown()
                ? 0.0f
                : Math.max(0.0f, Math.min(1.0f, (float) st.patternElapsedMs() / Math.max(1, pattern.totalDurationMs())));
        int barW = (int) ((boardW - 4) * trackProgress);
        g.fill(boardX + 2, boardY + 2, boardX + boardW - 2, boardY + 5, 0xFF1F2330);
        g.fill(boardX + 2, boardY + 2, boardX + 2 + barW, boardY + 5, tier.getAccentColor());

        // Дорожки
        for (int lane = 0; lane < st.laneCount(); lane++) {
            int lx = lanesX + lane * LANE_WIDTH;
            if (lane % 2 == 1) {
                g.fill(lx, playTopY, lx + LANE_WIDTH, boardY + BOARD_HEIGHT - 4, COLOR_LANE_ALT_BG);
            }
            if (!st.inCountdown() && st.nowWall() < st.laneFlashUntilMs()[lane]) {
                int flashColor = (LANE_MAIN[lane % LANE_MAIN.length] & 0x00FFFFFF) | 0x44000000;
                g.fill(lx + 1, playTopY, lx + LANE_WIDTH - 1, hitLineY + 10, flashColor);
            }
            if (lane > 0) {
                g.fill(lx, playTopY, lx + 1, boardY + BOARD_HEIGHT - 4, COLOR_LANE_DIVIDER);
            }
        }

        // Зона и линия попадания
        g.fill(lanesX, hitLineY - 7, lanesX + st.laneCount() * LANE_WIDTH, hitLineY + 7, COLOR_HIT_ZONE_GLOW);
        g.fill(lanesX, hitLineY - 1, lanesX + st.laneCount() * LANE_WIDTH, hitLineY + 1, COLOR_HIT_LINE);

        // Кольца-мишени на линии попадания
        for (int lane = 0; lane < st.laneCount(); lane++) {
            int cx = lanesX + lane * LANE_WIDTH + LANE_WIDTH / 2;
            boolean pressed = !st.inCountdown() && st.nowWall() < st.laneFlashUntilMs()[lane];
            int ringColor = pressed ? LANE_HIGHLIGHT[lane % LANE_HIGHLIGHT.length] : 0xAA8892A8;
            g.outline(cx - 8, hitLineY - 8, 16, 16, ringColor);
        }

        // Падающие пузырьки-ноты (видны после завершения отсчёта)
        if (!st.inCountdown()) {
            int scrollMs = Math.max(500, startPayload.noteScrollTimeMs());
            int travelPixels = hitLineY - (playTopY + 8);
            List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
            for (int i = 0; i < notes.size(); i++) {
                if (st.noteResolved()[i]) continue;
                FishingPatternGenerator.RhythmNote note = notes.get(i);
                int timeUntilHit = note.timeMs() - st.patternElapsedMs();
                if (timeUntilHit > scrollMs) break;
                if (timeUntilHit < -(int) startPayload.goodWindowMs() - 80) continue;

                float ratio = 1.0f - (float) timeUntilHit / (float) scrollMs;
                int ny = (playTopY + 8) + Math.round(ratio * travelPixels);
                if (ny < playTopY || ny > boardY + BOARD_HEIGHT - 12) continue;

                int nx = lanesX + note.lane() * LANE_WIDTH + LANE_WIDTH / 2;
                drawNoteBubble(g, nx, ny, note.lane(), note.syncopated());
            }
        }

        // Крупная цифра обратного отсчёта в центре доски
        if (st.inCountdown()) {
            int countdownSecLeft = Math.max(1, (int) Math.ceil((st.countdownMs() - st.totalElapsedMs()) / 1000.0));
            int boxW = 78;
            int boxH = 68;
            int boxX = boardX + (boardW - boxW) / 2;
            int boxY = playTopY + (hitLineY - playTopY - boxH) / 2 - 4;
            g.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xDD10131C);
            g.outline(boxX, boxY, boxW, boxH, tier.getAccentColor());
            FishingCommonWidgets.drawBigNumber(g, countdownSecLeft, boardX + boardW / 2, boxY + 11, tier.getAccentColor());
        }

        // Боковая панель статистики справа
        int sideW = 92;
        int sideH = 104;
        int sideX = boardX + boardW + 8;
        int sideY = boardY + 18;
        boolean drawSide = sideX + sideW < screenWidth - 4;
        if (drawSide) {
            g.fill(sideX, sideY, sideX + sideW, sideY + sideH, COLOR_PANEL_BG);
            g.outline(sideX, sideY, sideW, sideH, COLOR_PANEL_BORDER);
        }

        g.nextTextLayer();

        // Заголовок тира
        Component tierComp = Component.translatable(tier.getTranslationKey()).withStyle(ChatFormatting.BOLD);
        g.centeredText(tierComp, boardX + boardW / 2, boardY + 10, tier.getAccentColor());

        // Подпись под цифрой обратного отсчёта / GO!
        if (st.inCountdown()) {
            int boxH = 68;
            int boxY = playTopY + (hitLineY - playTopY - boxH) / 2 - 4;
            g.centeredText(Component.translatable("lifexp.fishing.countdown.ready").withStyle(ChatFormatting.GRAY),
                    boardX + boardW / 2, boxY + boxH - 13, 0xFFCFD6E6);
        } else if (st.nowWall() < st.goBannerUntilMs()) {
            g.centeredText(Component.translatable("lifexp.fishing.countdown.go").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    boardX + boardW / 2, playTopY + (hitLineY - playTopY) / 2 - 4, 0xFF4ADE4A);
        }

        // Подписи клавиш под линией попадания
        for (int lane = 0; lane < st.laneCount(); lane++) {
            int cx = lanesX + lane * LANE_WIDTH + LANE_WIDTH / 2;
            String label = FishingKeyMappings.getLaneKeyLabel(lane);
            boolean pressed = !st.inCountdown() && st.nowWall() < st.laneFlashUntilMs()[lane];
            int labelColor = pressed ? LANE_HIGHLIGHT[lane % LANE_HIGHLIGHT.length] : 0xFFCFD6E6;
            g.centeredText(label, cx, hitLineY + 14, labelColor);
        }

        // Оценка последнего попадания (PERFECT / GOOD / MISS)
        if (!st.inCountdown() && st.nowWall() < st.lastJudgeUntilMs() && !st.lastJudgeKey().isEmpty()) {
            g.centeredText(Component.translatable(st.lastJudgeKey()).withStyle(ChatFormatting.BOLD),
                    boardX + boardW / 2, hitLineY - 26, st.lastJudgeColor());
        }

        // Баннер смены темпа
        if (!st.inCountdown() && st.nowWall() < st.tempoBannerUntilMs()) {
            g.centeredText(Component.translatable("lifexp.fishing.tempo_shift").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    boardX + boardW / 2, playTopY + 14, 0xFFFFD700);
        }

        // Ожидание ответа сервера
        if (st.awaitingResult()) {
            g.centeredText(Component.translatable("lifexp.fishing.awaiting_result").withStyle(ChatFormatting.AQUA),
                    boardX + boardW / 2, boardY + BOARD_HEIGHT / 2 - 4, 0xFF55E2E9);
        }

        // Текст боковой панели
        if (drawSide) {
            double liveMult = Math.min(startPayload.maxRewardMultiplier(),
                    1.0 + st.previewMaxCombo() * startPayload.comboMultiplierStep());
            int estLoss = st.totalMisses() * startPayload.xpLossPerMiss();
            int estGain = (int) Math.round(startPayload.baseCatchXp() * liveMult);

            g.text(Component.translatable("lifexp.fishing.hud.combo", st.previewCombo()), sideX + 7, sideY + 8, 0xFFFFD700, true);
            g.text(Component.translatable("lifexp.fishing.hud.mult", String.format("%.2f", liveMult)), sideX + 7, sideY + 22, 0xFF55E2E9, true);
            g.text(Component.translatable("lifexp.fishing.hud.hits", st.previewPerfects() + st.previewGoods(), pattern.notes().size()), sideX + 7, sideY + 38, 0xFF4ADE4A, true);
            g.text(Component.translatable("lifexp.fishing.hud.xp_gain", estGain), sideX + 7, sideY + 56, 0xFF80FF80, true);
            g.text(Component.translatable("lifexp.fishing.hud.xp_loss", estLoss), sideX + 7, sideY + 70, estLoss > 0 ? 0xFFFF6666 : 0xFF999999, true);
            g.text(Component.translatable("lifexp.fishing.hud.esc_hint"), sideX + 7, sideY + 88, 0xFF888C99, false);
        }
    }

    private static void drawNoteBubble(FishingDrawCanvas g, int cx, int cy, int lane, boolean syncopated) {
        int idx = lane % LANE_MAIN.length;
        int outline = syncopated ? 0xFFFFD700 : LANE_OUTLINE[idx];
        int main = LANE_MAIN[idx];
        int hi = LANE_HIGHLIGHT[idx];
        int sh = LANE_SHADOW[idx];
        int x = cx - 6;
        int y = cy - 6;

        g.fill(x + 3, y,      x + 9,  y + 1,  outline);
        g.fill(x + 3, y + 11, x + 9,  y + 12, outline);
        g.fill(x + 1, y + 1,  x + 3,  y + 3,  outline);
        g.fill(x + 9, y + 1,  x + 11, y + 3,  outline);
        g.fill(x + 1, y + 9,  x + 3,  y + 11, outline);
        g.fill(x + 9, y + 9,  x + 11, y + 11, outline);
        g.fill(x,     y + 3,  x + 1,  y + 9,  outline);
        g.fill(x + 11,y + 3,  x + 12, y + 9,  outline);

        g.fill(x + 3, y + 1, x + 9,  y + 2,  main);
        g.fill(x + 2, y + 2, x + 10, y + 8,  main);
        g.fill(x + 1, y + 3, x + 11, y + 8,  main);
        g.fill(x + 1, y + 8, x + 11, y + 9,  sh);
        g.fill(x + 2, y + 9, x + 10, y + 10, sh);
        g.fill(x + 3, y + 10,x + 9,  y + 11, sh);

        g.fill(x + 3, y + 3, x + 6, y + 5, hi);
    }
}
