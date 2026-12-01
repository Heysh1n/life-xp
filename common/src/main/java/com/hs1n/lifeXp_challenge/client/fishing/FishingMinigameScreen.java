package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Экран ритм-мини-игры рыбалки.
 * Поддерживает обратный отсчёт перед стартом нот (countdownMs из StartFishingMinigamePayload),
 * во время которого клавиши дорожек не засчитываются.
 * Не ставит игру на паузу (isPauseScreen = false), оставляет края экрана прозрачными для обзора мира.
 */
public class FishingMinigameScreen extends Screen implements ActiveFishingScreen {

    private enum Phase {
        PLAYING,
        AWAITING_RESULT,
        SHOWING_RESULT
    }

    /** Автозакрытие итоговой карточки (мс), можно закрыть раньше по Space/Enter/кнопке. */
    public static final long RESULT_AUTO_CLOSE_MS = 3500L;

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

    private static final int LANE_WIDTH = 36;
    private static final int BOARD_HEIGHT = 206;
    private static final int HIT_LINE_OFFSET_FROM_BOTTOM = 32;
    private static final int HEADER_HEIGHT = 24;

    private final FishingMinigamePayloads.StartFishingMinigamePayload startPayload;
    private final FishingPatternGenerator.GeneratedPattern pattern;
    private final FishingCatchTier tier;
    private final int laneCount;
    private final int countdownMs;

    private final List<FishingMinigameValidator.NoteHitInput> recordedInputs = new ArrayList<>();
    private final boolean[] noteResolved;
    private final long[] laneFlashUntilMs;
    private final boolean[] laneKeyDown;

    private final long startNanoTime;
    private Phase phase = Phase.PLAYING;
    private boolean abortSent = false;
    private boolean serverAborted = false;

    // Состояние обратного отсчёта
    private int lastAnnouncedCountdownSec = -1;
    private boolean goCued = false;
    private long goBannerUntilMs = 0L;

    // Локальный предпросмотр фидбека (авторитетный расчёт делает сервер)
    private int nextBeatIndex = 0;
    private boolean tempoShiftCued = false;
    private int previewCombo = 0;
    private int previewMaxCombo = 0;
    private int previewPerfects = 0;
    private int previewGoods = 0;
    private int previewMisses = 0;
    private int previewStrayMisses = 0;

    private String lastJudgeKey = "";
    private int lastJudgeColor = 0xFFFFFFFF;
    private long lastJudgeUntilMs = 0L;
    private long tempoBannerUntilMs = 0L;

    private long waitingResultSinceMs = 0L;
    private long resultShownAtMs = 0L;
    private FishingMinigamePayloads.FishingMinigameResultPayload serverResult = null;
    private Button closeResultButton = null;

    public FishingMinigameScreen(FishingMinigamePayloads.StartFishingMinigamePayload payload) {
        super(Component.translatable("lifexp.fishing.screen.title"));
        this.startPayload = payload;
        this.pattern = FishingPatternGenerator.generate(payload.seed(), payload.patternParams());
        this.tier = FishingCatchTier.fromOrdinal(payload.tierOrdinal());
        this.laneCount = Math.max(2, Math.min(6, payload.patternParams().laneCount()));
        this.countdownMs = Math.max(0, payload.countdownMs());
        this.noteResolved = new boolean[pattern.notes().size()];
        this.laneFlashUntilMs = new long[laneCount];
        this.laneKeyDown = new boolean[laneCount];
        this.startNanoTime = System.nanoTime();
        if (this.countdownMs <= 0) {
            this.goCued = true;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    /** Полное время с момента открытия экрана (мс). */
    private int getTotalElapsedMs() {
        return (int) ((System.nanoTime() - startNanoTime) / 1_000_000L);
    }

    /** Время относительно старта паттерна (< 0 означает активный обратный отсчёт). */
    private int getPatternElapsedMs() {
        return getTotalElapsedMs() - countdownMs;
    }

    @Override
    public void onClose() {
        sendAbortIfNeeded();
        super.onClose();
    }

    @Override
    public void removed() {
        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.clearActiveFishingScreen(this);
        sendAbortIfNeeded();
        super.removed();
    }

    private void sendAbortIfNeeded() {
        if (phase == Phase.PLAYING && !abortSent && !serverAborted) {
            abortSent = true;
            LifeXpNetworking.sendFishingAbort(startPayload.sessionId());
        }
    }

    public void handleServerAbort(long sessionId) {
        if (sessionId != startPayload.sessionId()) return;
        serverAborted = true;
        abortSent = true;
        super.onClose();
    }

    public void applyServerResult(FishingMinigamePayloads.FishingMinigameResultPayload result) {
        if (result == null || result.sessionId() != startPayload.sessionId()) return;
        this.serverResult = result;
        this.phase = Phase.SHOWING_RESULT;
        this.resultShownAtMs = System.currentTimeMillis();

        FishingMinigameValidator.FishingOutcome outcome =
                FishingMinigameValidator.FishingOutcome.fromOrdinal(result.outcomeOrdinal());
        FishingSoundPlayer.playOutcome(outcome, startPayload.timbreName());

        addCloseButtonForResult();
    }

    private void addCloseButtonForResult() {
        if (closeResultButton != null) return;
        int cardW = 240;
        int cardH = 156;
        int cardX = (this.width - cardW) / 2;
        int cardY = (this.height - cardH) / 2;
        closeResultButton = this.addRenderableWidget(
                Button.builder(Component.translatable("lifexp.fishing.result.close"), btn -> super.onClose())
                        .bounds(cardX + (cardW - 110) / 2, cardY + cardH - 28, 110, 20)
                        .build()
        );
    }

    @Override
    protected void init() {
        super.init();
        if (phase == Phase.SHOWING_RESULT) {
            closeResultButton = null;
            addCloseButtonForResult();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (phase == Phase.PLAYING) {
            updatePlayback();
        } else if (phase == Phase.AWAITING_RESULT) {
            if (System.currentTimeMillis() - waitingResultSinceMs > 6000L) {
                super.onClose();
            }
        } else if (phase == Phase.SHOWING_RESULT) {
            if (System.currentTimeMillis() - resultShownAtMs > RESULT_AUTO_CLOSE_MS) {
                super.onClose();
            }
        }
    }

    private void updatePlayback() {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;

        // Фаза обратного отсчёта перед стартом нот
        if (patternElapsedMs < 0) {
            int secLeft = (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0);
            if (secLeft > 0 && secLeft != lastAnnouncedCountdownSec) {
                lastAnnouncedCountdownSec = secLeft;
                FishingSoundPlayer.playCountdownTick(false);
            }
            return;
        }

        // Момент завершения отсчёта -> звуковой и текстовый сигнал "GO!"
        if (!goCued) {
            goCued = true;
            goBannerUntilMs = System.currentTimeMillis() + 550L;
            FishingSoundPlayer.playCountdownTick(true);
        }

        // 1. Метроном на сильных и слабых долях
        List<FishingPatternGenerator.BeatMarker> beats = pattern.beats();
        while (nextBeatIndex < beats.size() && beats.get(nextBeatIndex).timeMs() <= patternElapsedMs) {
            FishingPatternGenerator.BeatMarker beat = beats.get(nextBeatIndex);
            FishingSoundPlayer.playMetronome(beat.downbeat());
            nextBeatIndex++;
        }

        // 2. Уведомление о смене темпа
        if (!tempoShiftCued && pattern.tempoShiftTimeMs() > 0 && patternElapsedMs >= pattern.tempoShiftTimeMs()) {
            tempoShiftCued = true;
            tempoBannerUntilMs = System.currentTimeMillis() + 1800L;
            FishingSoundPlayer.playTempoShiftCue();
        }

        // 3. Помечаем пропущенные ноты (вышедшие за пределы goodWindowMs)
        List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
        double goodWin = startPayload.goodWindowMs();
        for (int i = 0; i < notes.size(); i++) {
            if (noteResolved[i]) continue;
            FishingPatternGenerator.RhythmNote note = notes.get(i);
            if (patternElapsedMs - note.timeMs() > goodWin) {
                noteResolved[i] = true;
                previewMisses++;
                previewCombo = 0;
                showJudge("lifexp.fishing.judge.miss", 0xFFFF5555);
                FishingSoundPlayer.playMiss();
            } else if (note.timeMs() > patternElapsedMs + goodWin) {
                break;
            }
        }

        // 4. Окончание трека -> отправляем пачку нажатий на сервер
        if (patternElapsedMs >= pattern.totalDurationMs()) {
            phase = Phase.AWAITING_RESULT;
            waitingResultSinceMs = System.currentTimeMillis();
            LifeXpNetworking.sendFishingFinish(startPayload.sessionId(), patternElapsedMs, recordedInputs);
        }
    }

    private void handleLanePress(int lane) {
        if (phase != Phase.PLAYING || lane < 0 || lane >= laneCount) return;

        int patternElapsedMs = getPatternElapsedMs();
        // Во время обратного отсчёта клавиши дорожек не засчитываются
        if (patternElapsedMs < 0) return;

        recordedInputs.add(new FishingMinigameValidator.NoteHitInput(lane, patternElapsedMs));
        laneFlashUntilMs[lane] = System.currentTimeMillis() + 130L;

        double perfectWin = startPayload.perfectWindowMs();
        double goodWin = startPayload.goodWindowMs();

        List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
        int bestIdx = -1;
        double bestDelta = Double.MAX_VALUE;

        for (int i = 0; i < notes.size(); i++) {
            if (noteResolved[i]) continue;
            FishingPatternGenerator.RhythmNote note = notes.get(i);
            if (note.lane() != lane) continue;

            double delta = Math.abs(patternElapsedMs - note.timeMs());
            if (delta <= goodWin && delta < bestDelta) {
                bestDelta = delta;
                bestIdx = i;
            }
            if (note.timeMs() - patternElapsedMs > goodWin) {
                break;
            }
        }

        if (bestIdx >= 0) {
            noteResolved[bestIdx] = true;
            FishingPatternGenerator.RhythmNote hitNote = notes.get(bestIdx);
            boolean isPerfect = bestDelta <= perfectWin;
            if (isPerfect) {
                previewPerfects++;
                showJudge("lifexp.fishing.judge.perfect", 0xFFFFD700);
            } else {
                previewGoods++;
                showJudge("lifexp.fishing.judge.good", 0xFF55E2E9);
            }
            previewCombo++;
            if (previewCombo > previewMaxCombo) {
                previewMaxCombo = previewCombo;
            }
            FishingSoundPlayer.playNoteHit(startPayload.timbreName(), hitNote.pitchStep(), isPerfect);
        } else {
            previewStrayMisses++;
            previewCombo = 0;
            showJudge("lifexp.fishing.judge.miss", 0xFFFF5555);
            FishingSoundPlayer.playMiss();
        }
    }

    private void showJudge(String translationKey, int color) {
        this.lastJudgeKey = translationKey;
        this.lastJudgeColor = color;
        this.lastJudgeUntilMs = System.currentTimeMillis() + 550L;
    }

    // ── Ввод с клавиатуры (Stonecutter: 26.1+ KeyEvent vs <26.1 int) ──

//? if >= 26.1 {
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (phase == Phase.SHOWING_RESULT && (event.key() == InputConstants.KEY_SPACE || event.key() == InputConstants.KEY_RETURN)) {
            super.onClose();
            return true;
        }
        if (phase == Phase.PLAYING) {
            int lane = FishingKeyMappings.resolveLaneForKey(event, laneCount);
            if (lane >= 0) {
                if (!laneKeyDown[lane]) {
                    laneKeyDown[lane] = true;
                    handleLanePress(lane);
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        int lane = FishingKeyMappings.resolveLaneForKey(event, laneCount);
        if (lane >= 0 && lane < laneKeyDown.length) {
            laneKeyDown[lane] = false;
            return true;
        }
        return super.keyReleased(event);
    }
//?} else {
  /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (phase == Phase.SHOWING_RESULT && (keyCode == InputConstants.KEY_SPACE || keyCode == InputConstants.KEY_RETURN)) {
            super.onClose();
            return true;
        }
        if (phase == Phase.PLAYING) {
            int lane = FishingKeyMappings.resolveLaneForKey(keyCode, scanCode, laneCount);
            if (lane >= 0) {
                if (!laneKeyDown[lane]) {
                    laneKeyDown[lane] = true;
                    handleLanePress(lane);
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        int lane = FishingKeyMappings.resolveLaneForKey(keyCode, scanCode, laneCount);
        if (lane >= 0 && lane < laneKeyDown.length) {
            laneKeyDown[lane] = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }*/
//?}

    // ── Рендеринг (Stonecutter: 26.1+ GuiGraphicsExtractor vs <26.1 GuiGraphics) ──

//? if >= 26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (phase == Phase.PLAYING) {
            updatePlayback();
        }
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            renderResultCard26(g);
            super.extractRenderState(g, mouseX, mouseY, partialTick);
            return;
        }
        renderPlayBoard26(g);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    private void renderPlayBoard26(GuiGraphicsExtractor g) {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        boolean inCountdown = (phase == Phase.PLAYING && patternElapsedMs < 0);
        long nowWall = System.currentTimeMillis();

        int boardW = laneCount * LANE_WIDTH + 12;
        int boardX = (this.width - boardW) / 2;
        int boardY = Math.max(16, (this.height - BOARD_HEIGHT) / 2);
        int lanesX = boardX + 6;
        int playTopY = boardY + HEADER_HEIGHT;
        int hitLineY = boardY + BOARD_HEIGHT - HIT_LINE_OFFSET_FROM_BOTTOM;

        // Фон игровой доски
        g.fill(boardX, boardY, boardX + boardW, boardY + BOARD_HEIGHT, COLOR_PANEL_BG);
        g.outline(boardX, boardY, boardW, BOARD_HEIGHT, tier.getAccentColor());

        // Прогресс-бар трека вверху панели
        float trackProgress = inCountdown
                ? 0.0f
                : Math.max(0.0f, Math.min(1.0f, (float) patternElapsedMs / Math.max(1, pattern.totalDurationMs())));
        int barW = (int) ((boardW - 4) * trackProgress);
        g.fill(boardX + 2, boardY + 2, boardX + boardW - 2, boardY + 5, 0xFF1F2330);
        g.fill(boardX + 2, boardY + 2, boardX + 2 + barW, boardY + 5, tier.getAccentColor());

        // Дорожки
        for (int lane = 0; lane < laneCount; lane++) {
            int lx = lanesX + lane * LANE_WIDTH;
            if (lane % 2 == 1) {
                g.fill(lx, playTopY, lx + LANE_WIDTH, boardY + BOARD_HEIGHT - 4, COLOR_LANE_ALT_BG);
            }
            if (!inCountdown && nowWall < laneFlashUntilMs[lane]) {
                int flashColor = (LANE_MAIN[lane % LANE_MAIN.length] & 0x00FFFFFF) | 0x44000000;
                g.fill(lx + 1, playTopY, lx + LANE_WIDTH - 1, hitLineY + 10, flashColor);
            }
            if (lane > 0) {
                g.fill(lx, playTopY, lx + 1, boardY + BOARD_HEIGHT - 4, COLOR_LANE_DIVIDER);
            }
        }

        // Зона и линия попадания
        g.fill(lanesX, hitLineY - 7, lanesX + laneCount * LANE_WIDTH, hitLineY + 7, COLOR_HIT_ZONE_GLOW);
        g.fill(lanesX, hitLineY - 1, lanesX + laneCount * LANE_WIDTH, hitLineY + 1, COLOR_HIT_LINE);

        // Кольца-мишени на линии попадания
        for (int lane = 0; lane < laneCount; lane++) {
            int cx = lanesX + lane * LANE_WIDTH + LANE_WIDTH / 2;
            boolean pressed = !inCountdown && nowWall < laneFlashUntilMs[lane];
            int ringColor = pressed ? LANE_HIGHLIGHT[lane % LANE_HIGHLIGHT.length] : 0xAA8892A8;
            g.outline(cx - 8, hitLineY - 8, 16, 16, ringColor);
        }

        // Падающие пузырьки-ноты (видны после завершения отсчёта)
        if (!inCountdown) {
            int scrollMs = Math.max(500, startPayload.noteScrollTimeMs());
            int travelPixels = hitLineY - (playTopY + 8);
            List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
            for (int i = 0; i < notes.size(); i++) {
                if (noteResolved[i]) continue;
                FishingPatternGenerator.RhythmNote note = notes.get(i);
                int timeUntilHit = note.timeMs() - patternElapsedMs;
                if (timeUntilHit > scrollMs) break;
                if (timeUntilHit < -(int) startPayload.goodWindowMs() - 80) continue;

                float ratio = 1.0f - (float) timeUntilHit / (float) scrollMs;
                int ny = (playTopY + 8) + Math.round(ratio * travelPixels);
                if (ny < playTopY || ny > boardY + BOARD_HEIGHT - 12) continue;

                int nx = lanesX + note.lane() * LANE_WIDTH + LANE_WIDTH / 2;
                drawNoteBubble26(g, nx, ny, note.lane(), note.syncopated());
            }
        }

        // Крупная цифра обратного отсчёта в центре доски
        int countdownSecLeft = 0;
        if (inCountdown) {
            countdownSecLeft = Math.max(1, (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0));
            int boxW = 78;
            int boxH = 68;
            int boxX = boardX + (boardW - boxW) / 2;
            int boxY = playTopY + (hitLineY - playTopY - boxH) / 2 - 4;
            g.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xDD10131C);
            g.outline(boxX, boxY, boxW, boxH, tier.getAccentColor());
            drawBigNumber26(g, countdownSecLeft, boardX + boardW / 2, boxY + 11, tier.getAccentColor());
        }

        // Боковая панель статистики справа
        int sideW = 92;
        int sideH = 104;
        int sideX = boardX + boardW + 8;
        int sideY = boardY + 18;
        boolean drawSide = sideX + sideW < this.width - 4;
        if (drawSide) {
            g.fill(sideX, sideY, sideX + sideW, sideY + sideH, COLOR_PANEL_BG);
            g.outline(sideX, sideY, sideW, sideH, COLOR_PANEL_BORDER);
        }

        g.nextStratum();

        // Заголовок тира
        Component tierComp = Component.translatable(tier.getTranslationKey()).withStyle(ChatFormatting.BOLD);
        g.centeredText(this.font, tierComp, boardX + boardW / 2, boardY + 10, tier.getAccentColor());

        // Подпись под цифрой обратного отсчёта
        if (inCountdown) {
            int boxH = 68;
            int boxY = playTopY + (hitLineY - playTopY - boxH) / 2 - 4;
            g.centeredText(this.font, Component.translatable("lifexp.fishing.countdown.ready").withStyle(ChatFormatting.GRAY),
                    boardX + boardW / 2, boxY + boxH - 13, 0xFFCFD6E6);
        } else if (nowWall < goBannerUntilMs) {
            g.centeredText(this.font, Component.translatable("lifexp.fishing.countdown.go").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    boardX + boardW / 2, playTopY + (hitLineY - playTopY) / 2 - 4, 0xFF4ADE4A);
        }

        // Подписи клавиш под линией попадания
        for (int lane = 0; lane < laneCount; lane++) {
            int cx = lanesX + lane * LANE_WIDTH + LANE_WIDTH / 2;
            String label = FishingKeyMappings.getLaneKeyLabel(lane);
            boolean pressed = !inCountdown && nowWall < laneFlashUntilMs[lane];
            int labelColor = pressed ? LANE_HIGHLIGHT[lane % LANE_HIGHLIGHT.length] : 0xFFCFD6E6;
            g.centeredText(this.font, label, cx, hitLineY + 14, labelColor);
        }

        // Оценка последнего попадания (PERFECT / GOOD / MISS)
        if (!inCountdown && nowWall < lastJudgeUntilMs && !lastJudgeKey.isEmpty()) {
            g.centeredText(this.font, Component.translatable(lastJudgeKey).withStyle(ChatFormatting.BOLD),
                    boardX + boardW / 2, hitLineY - 26, lastJudgeColor);
        }

        // Баннер смены темпа
        if (!inCountdown && nowWall < tempoBannerUntilMs) {
            g.centeredText(this.font, Component.translatable("lifexp.fishing.tempo_shift").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    boardX + boardW / 2, playTopY + 14, 0xFFFFD700);
        }

        // Ожидание ответа сервера
        if (phase == Phase.AWAITING_RESULT) {
            g.centeredText(this.font, Component.translatable("lifexp.fishing.awaiting_result").withStyle(ChatFormatting.AQUA),
                    boardX + boardW / 2, boardY + BOARD_HEIGHT / 2 - 4, 0xFF55E2E9);
        }

        // Текст боковой панели
        if (drawSide) {
            double liveMult = Math.min(startPayload.maxRewardMultiplier(),
                    1.0 + previewMaxCombo * startPayload.comboMultiplierStep());
            int totalMiss = previewMisses + previewStrayMisses;
            int estLoss = totalMiss * startPayload.xpLossPerMiss();
            int estGain = (int) Math.round(startPayload.baseCatchXp() * liveMult);

            g.text(this.font, Component.translatable("lifexp.fishing.hud.combo", previewCombo), sideX + 7, sideY + 8, 0xFFFFD700, true);
            g.text(this.font, Component.translatable("lifexp.fishing.hud.mult", String.format("%.2f", liveMult)), sideX + 7, sideY + 22, 0xFF55E2E9, true);
            g.text(this.font, Component.translatable("lifexp.fishing.hud.hits", previewPerfects + previewGoods, pattern.notes().size()), sideX + 7, sideY + 38, 0xFF4ADE4A, true);
            g.text(this.font, Component.translatable("lifexp.fishing.hud.xp_gain", estGain), sideX + 7, sideY + 56, 0xFF80FF80, true);
            g.text(this.font, Component.translatable("lifexp.fishing.hud.xp_loss", estLoss), sideX + 7, sideY + 70, estLoss > 0 ? 0xFFFF6666 : 0xFF999999, true);
            g.text(this.font, Component.translatable("lifexp.fishing.hud.esc_hint"), sideX + 7, sideY + 88, 0xFF888C99, false);
        }
    }

    private void drawBigNumber26(GuiGraphicsExtractor g, int number, int centerX, int topY, int color) {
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

    private void drawNoteBubble26(GuiGraphicsExtractor g, int cx, int cy, int lane, boolean syncopated) {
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

    private void renderResultCard26(GuiGraphicsExtractor g) {
        int cardW = 240;
        int cardH = 156;
        int cardX = (this.width - cardW) / 2;
        int cardY = (this.height - cardH) / 2;

        FishingMinigameValidator.FishingOutcome outcome =
                FishingMinigameValidator.FishingOutcome.fromOrdinal(serverResult.outcomeOrdinal());
        int accent = outcomeAccent(outcome);

        g.fill(cardX, cardY, cardX + cardW, cardY + cardH, 0xE6101218);
        g.outline(cardX, cardY, cardW, cardH, accent);
        g.fill(cardX + 12, cardY + 28, cardX + cardW - 12, cardY + 29, 0xFF343846);

        g.nextStratum();

        g.centeredText(this.font, Component.translatable(outcomeTitleKey(outcome)).withStyle(ChatFormatting.BOLD),
                this.width / 2, cardY + 12, accent);

        int pct = (int) Math.round(serverResult.accuracy() * 100.0);
        g.centeredText(this.font,
                Component.translatable("lifexp.fishing.result.counts",
                        serverResult.perfectCount(), serverResult.goodCount(), serverResult.missCount()),
                this.width / 2, cardY + 36, 0xFFDDDDDD);

        g.centeredText(this.font,
                Component.translatable("lifexp.fishing.result.combo_acc",
                        serverResult.maxCombo(), String.format("%.2f", serverResult.rewardMultiplier()), pct),
                this.width / 2, cardY + 52, 0xFF55E2E9);

        String xpLine = "+" + serverResult.xpGained() + " XP"
                + (serverResult.xpLost() > 0 ? "  |  -" + serverResult.xpLost() + " XP" : "");
        g.centeredText(this.font, Component.literal(xpLine), this.width / 2, cardY + 70,
                serverResult.xpGained() >= serverResult.xpLost() ? 0xFF4ADE4A : 0xFFFF6666);

        if (serverResult.caughtSummary() != null && !serverResult.caughtSummary().isEmpty()) {
            Component catchText = serverResult.upgradedDrop()
                    ? Component.translatable("lifexp.fishing.result.caught_upgraded", serverResult.caughtSummary())
                    : Component.translatable("lifexp.fishing.result.caught", serverResult.caughtSummary());
            g.textWithWordWrap(this.font, catchText, cardX + 14, cardY + 88, cardW - 28, 0xFFFFE57F);
        } else {
            g.centeredText(this.font, Component.translatable("lifexp.fishing.result.escaped"),
                    this.width / 2, cardY + 92, 0xFFFF7777);
        }
    }
//?} else {
  /*@Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Не затемняем весь мир, чтобы игрок видел окружение и мобов
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (phase == Phase.PLAYING) {
            updatePlayback();
        }
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            renderResultCard21(g);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        renderPlayBoard21(g);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderPlayBoard21(GuiGraphics g) {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        boolean inCountdown = (phase == Phase.PLAYING && patternElapsedMs < 0);
        long nowWall = System.currentTimeMillis();

        int boardW = laneCount * LANE_WIDTH + 12;
        int boardX = (this.width - boardW) / 2;
        int boardY = Math.max(16, (this.height - BOARD_HEIGHT) / 2);
        int lanesX = boardX + 6;
        int playTopY = boardY + HEADER_HEIGHT;
        int hitLineY = boardY + BOARD_HEIGHT - HIT_LINE_OFFSET_FROM_BOTTOM;

        g.fill(boardX, boardY, boardX + boardW, boardY + BOARD_HEIGHT, COLOR_PANEL_BG);
        g.renderOutline(boardX, boardY, boardW, BOARD_HEIGHT, tier.getAccentColor());

        float trackProgress = inCountdown
                ? 0.0f
                : Math.max(0.0f, Math.min(1.0f, (float) patternElapsedMs / Math.max(1, pattern.totalDurationMs())));
        int barW = (int) ((boardW - 4) * trackProgress);
        g.fill(boardX + 2, boardY + 2, boardX + boardW - 2, boardY + 5, 0xFF1F2330);
        g.fill(boardX + 2, boardY + 2, boardX + 2 + barW, boardY + 5, tier.getAccentColor());

        for (int lane = 0; lane < laneCount; lane++) {
            int lx = lanesX + lane * LANE_WIDTH;
            if (lane % 2 == 1) {
                g.fill(lx, playTopY, lx + LANE_WIDTH, boardY + BOARD_HEIGHT - 4, COLOR_LANE_ALT_BG);
            }
            if (!inCountdown && nowWall < laneFlashUntilMs[lane]) {
                int flashColor = (LANE_MAIN[lane % LANE_MAIN.length] & 0x00FFFFFF) | 0x44000000;
                g.fill(lx + 1, playTopY, lx + LANE_WIDTH - 1, hitLineY + 10, flashColor);
            }
            if (lane > 0) {
                g.fill(lx, playTopY, lx + 1, boardY + BOARD_HEIGHT - 4, COLOR_LANE_DIVIDER);
            }
        }

        g.fill(lanesX, hitLineY - 7, lanesX + laneCount * LANE_WIDTH, hitLineY + 7, COLOR_HIT_ZONE_GLOW);
        g.fill(lanesX, hitLineY - 1, lanesX + laneCount * LANE_WIDTH, hitLineY + 1, COLOR_HIT_LINE);

        for (int lane = 0; lane < laneCount; lane++) {
            int cx = lanesX + lane * LANE_WIDTH + LANE_WIDTH / 2;
            boolean pressed = !inCountdown && nowWall < laneFlashUntilMs[lane];
            int ringColor = pressed ? LANE_HIGHLIGHT[lane % LANE_HIGHLIGHT.length] : 0xAA8892A8;
            g.renderOutline(cx - 8, hitLineY - 8, 16, 16, ringColor);
        }

        if (!inCountdown) {
            int scrollMs = Math.max(500, startPayload.noteScrollTimeMs());
            int travelPixels = hitLineY - (playTopY + 8);
            List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
            for (int i = 0; i < notes.size(); i++) {
                if (noteResolved[i]) continue;
                FishingPatternGenerator.RhythmNote note = notes.get(i);
                int timeUntilHit = note.timeMs() - patternElapsedMs;
                if (timeUntilHit > scrollMs) break;
                if (timeUntilHit < -(int) startPayload.goodWindowMs() - 80) continue;

                float ratio = 1.0f - (float) timeUntilHit / (float) scrollMs;
                int ny = (playTopY + 8) + Math.round(ratio * travelPixels);
                if (ny < playTopY || ny > boardY + BOARD_HEIGHT - 12) continue;

                int nx = lanesX + note.lane() * LANE_WIDTH + LANE_WIDTH / 2;
                drawNoteBubble21(g, nx, ny, note.lane(), note.syncopated());
            }
        } else {
            int countdownSecLeft = Math.max(1, (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0));
            int boxW = 78;
            int boxH = 68;
            int boxX = boardX + (boardW - boxW) / 2;
            int boxY = playTopY + (hitLineY - playTopY - boxH) / 2 - 4;
            g.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xDD10131C);
            g.renderOutline(boxX, boxY, boxW, boxH, tier.getAccentColor());
            drawBigNumber21(g, countdownSecLeft, boardX + boardW / 2, boxY + 11, tier.getAccentColor());
            g.drawCenteredString(this.font, Component.translatable("lifexp.fishing.countdown.ready").withStyle(ChatFormatting.GRAY),
                    boardX + boardW / 2, boxY + boxH - 13, 0xFFCFD6E6);
        }

        Component tierComp = Component.translatable(tier.getTranslationKey()).withStyle(ChatFormatting.BOLD);
        g.drawCenteredString(this.font, tierComp, boardX + boardW / 2, boardY + 10, tier.getAccentColor());

        if (!inCountdown && nowWall < goBannerUntilMs) {
            g.drawCenteredString(this.font, Component.translatable("lifexp.fishing.countdown.go").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    boardX + boardW / 2, playTopY + (hitLineY - playTopY) / 2 - 4, 0xFF4ADE4A);
        }

        for (int lane = 0; lane < laneCount; lane++) {
            int cx = lanesX + lane * LANE_WIDTH + LANE_WIDTH / 2;
            String label = FishingKeyMappings.getLaneKeyLabel(lane);
            boolean pressed = !inCountdown && nowWall < laneFlashUntilMs[lane];
            int labelColor = pressed ? LANE_HIGHLIGHT[lane % LANE_HIGHLIGHT.length] : 0xFFCFD6E6;
            g.drawCenteredString(this.font, label, cx, hitLineY + 14, labelColor);
        }

        if (!inCountdown && nowWall < lastJudgeUntilMs && !lastJudgeKey.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable(lastJudgeKey).withStyle(ChatFormatting.BOLD),
                    boardX + boardW / 2, hitLineY - 26, lastJudgeColor);
        }

        if (!inCountdown && nowWall < tempoBannerUntilMs) {
            g.drawCenteredString(this.font, Component.translatable("lifexp.fishing.tempo_shift").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    boardX + boardW / 2, playTopY + 14, 0xFFFFD700);
        }

        if (phase == Phase.AWAITING_RESULT) {
            g.drawCenteredString(this.font, Component.translatable("lifexp.fishing.awaiting_result").withStyle(ChatFormatting.AQUA),
                    boardX + boardW / 2, boardY + BOARD_HEIGHT / 2 - 4, 0xFF55E2E9);
        }

        int sideW = 92;
        int sideH = 104;
        int sideX = boardX + boardW + 8;
        int sideY = boardY + 18;
        if (sideX + sideW < this.width - 4) {
            g.fill(sideX, sideY, sideX + sideW, sideY + sideH, COLOR_PANEL_BG);
            g.renderOutline(sideX, sideY, sideW, sideH, COLOR_PANEL_BORDER);

            double liveMult = Math.min(startPayload.maxRewardMultiplier(),
                    1.0 + previewMaxCombo * startPayload.comboMultiplierStep());
            int totalMiss = previewMisses + previewStrayMisses;
            int estLoss = totalMiss * startPayload.xpLossPerMiss();
            int estGain = (int) Math.round(startPayload.baseCatchXp() * liveMult);

            g.drawString(this.font, Component.translatable("lifexp.fishing.hud.combo", previewCombo), sideX + 7, sideY + 8, 0xFFFFD700, true);
            g.drawString(this.font, Component.translatable("lifexp.fishing.hud.mult", String.format("%.2f", liveMult)), sideX + 7, sideY + 22, 0xFF55E2E9, true);
            g.drawString(this.font, Component.translatable("lifexp.fishing.hud.hits", previewPerfects + previewGoods, pattern.notes().size()), sideX + 7, sideY + 38, 0xFF4ADE4A, true);
            g.drawString(this.font, Component.translatable("lifexp.fishing.hud.xp_gain", estGain), sideX + 7, sideY + 56, 0xFF80FF80, true);
            g.drawString(this.font, Component.translatable("lifexp.fishing.hud.xp_loss", estLoss), sideX + 7, sideY + 70, estLoss > 0 ? 0xFFFF6666 : 0xFF999999, true);
            g.drawString(this.font, Component.translatable("lifexp.fishing.hud.esc_hint"), sideX + 7, sideY + 88, 0xFF888C99, false);
        }
    }

    private void drawBigNumber21(GuiGraphics g, int number, int centerX, int topY, int color) {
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

    private void drawNoteBubble21(GuiGraphics g, int cx, int cy, int lane, boolean syncopated) {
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

    private void renderResultCard21(GuiGraphics g) {
        int cardW = 240;
        int cardH = 156;
        int cardX = (this.width - cardW) / 2;
        int cardY = (this.height - cardH) / 2;

        FishingMinigameValidator.FishingOutcome outcome =
                FishingMinigameValidator.FishingOutcome.fromOrdinal(serverResult.outcomeOrdinal());
        int accent = outcomeAccent(outcome);

        g.fill(cardX, cardY, cardX + cardW, cardY + cardH, 0xE6101218);
        g.renderOutline(cardX, cardY, cardW, cardH, accent);
        g.fill(cardX + 12, cardY + 28, cardX + cardW - 12, cardY + 29, 0xFF343846);

        g.drawCenteredString(this.font, Component.translatable(outcomeTitleKey(outcome)).withStyle(ChatFormatting.BOLD),
                this.width / 2, cardY + 12, accent);

        int pct = (int) Math.round(serverResult.accuracy() * 100.0);
        g.drawCenteredString(this.font,
                Component.translatable("lifexp.fishing.result.counts",
                        serverResult.perfectCount(), serverResult.goodCount(), serverResult.missCount()),
                this.width / 2, cardY + 36, 0xFFDDDDDD);

        g.drawCenteredString(this.font,
                Component.translatable("lifexp.fishing.result.combo_acc",
                        serverResult.maxCombo(), String.format("%.2f", serverResult.rewardMultiplier()), pct),
                this.width / 2, cardY + 52, 0xFF55E2E9);

        String xpLine = "+" + serverResult.xpGained() + " XP"
                + (serverResult.xpLost() > 0 ? "  |  -" + serverResult.xpLost() + " XP" : "");
        g.drawCenteredString(this.font, Component.literal(xpLine), this.width / 2, cardY + 70,
                serverResult.xpGained() >= serverResult.xpLost() ? 0xFF4ADE4A : 0xFFFF6666);

        if (serverResult.caughtSummary() != null && !serverResult.caughtSummary().isEmpty()) {
            Component catchText = serverResult.upgradedDrop()
                    ? Component.translatable("lifexp.fishing.result.caught_upgraded", serverResult.caughtSummary())
                    : Component.translatable("lifexp.fishing.result.caught", serverResult.caughtSummary());
            g.drawWordWrap(this.font, catchText, cardX + 14, cardY + 88, cardW - 28, 0xFFFFE57F);
        } else {
            g.drawCenteredString(this.font, Component.translatable("lifexp.fishing.result.escaped"),
                    this.width / 2, cardY + 92, 0xFFFF7777);
        }
    }*/
//?}

    private static int outcomeAccent(FishingMinigameValidator.FishingOutcome outcome) {
        return switch (outcome) {
            case PERFECT -> 0xFFFFD700;
            case SUCCESS -> 0xFF4ADE4A;
            case FAIL -> 0xFFFF5555;
        };
    }

    private static String outcomeTitleKey(FishingMinigameValidator.FishingOutcome outcome) {
        return switch (outcome) {
            case PERFECT -> "lifexp.fishing.result.perfect";
            case SUCCESS -> "lifexp.fishing.result.success";
            case FAIL -> "lifexp.fishing.result.fail";
        };
    }
}
