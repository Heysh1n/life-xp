package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;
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
import java.util.Arrays;
import java.util.List;

/**
 * Экран режима «Дуэль-танец» (DUEL) с периферийной подсветкой краёв экрана.
 * 4 полупрозрачные полосы вдоль краёв (LEFT / UP / DOWN / RIGHT) плавно разгораются
 * с ease-in к моменту удара, не перекрывая игровой мир в центре.
 * Вся анимация привязана к монотонному таймеру (System.nanoTime);
 * visualOffsetMs сдвигает только отрисовку, не затрагивая валидацию и ввод.
 */
public class DuelFishingScreen extends Screen implements ActiveFishingScreen {

    private enum Phase {
        PLAYING,
        AWAITING_RESULT,
        SHOWING_RESULT
    }

    private enum EdgeFeedback {
        NONE,
        PERFECT,
        GOOD,
        MISS,
        FEINT_BAITED
    }

    /**
     * Предвычисленное визуальное расписание событий на краях экрана.
     * Сделано package-private и статическим для детерминированной проверки тестами.
     */
    static record VisualSchedule(int[] approachStartMs, int[] streakRemaining, boolean[] partOfStreak) {
    }

    private interface DrawCanvas {
        void fill(int x1, int y1, int x2, int y2, int color);
        void outline(int x, int y, int w, int h, int color);
        void nextTextLayer();
        void centeredText(Component text, int cx, int y, int color);
        void centeredText(String text, int cx, int y, int color);
        void text(Component text, int x, int y, int color, boolean shadow);
        void wordWrap(Component text, int x, int y, int maxWidth, int color);
    }

    private static final int DIR_COUNT = DuelPatternGenerator.DIRECTION_COUNT;
    private static final int GRADIENT_STRIPS = 10;

    // Смещения 4 направлений: 0=LEFT, 1=UP, 2=DOWN, 3=RIGHT
    private static final int[] DIR_DX = {-1, 0, 0, 1};
    private static final int[] DIR_DY = {0, -1, 1, 0};

    // Стандартная палитра: зелёный / голубой / золотой / оранжевый
    private static final int[] STD_MAIN      = {0xFF3CE85A, 0xFF2EDBF0, 0xFFFFCA28, 0xFFFF782E};
    private static final int[] STD_HIGHLIGHT = {0xFFD8FFE0, 0xFFD2FAFF, 0xFFFFF4C2, 0xFFFFDEC7};

    // Палитра для дальтоников (Okabe-Ito): небесно-голубой / янтарный / сине-зелёный / яркий жёлтый
    private static final int[] CB_MAIN       = {0xFF56B4E9, 0xFFE69F00, 0xFF009E73, 0xFFF0E442};
    private static final int[] CB_HIGHLIGHT  = {0xFFDDF2FF, 0xFFFFECB8, 0xFFC2F7E7, 0xFFFFFCC4};

    private static final int COLOR_FEINT_MAIN     = 0xFFFF2A6D;
    private static final int COLOR_FEINT_ACCENT   = 0xFFB83DFF;
    private static final int COLOR_FEINT_CB_MAIN  = 0xFFCC79A7;
    private static final int COLOR_FEINT_CB_ALT   = 0xFFFFFFFF;
    private static final int COLOR_MISS_DARK_RED  = 0xFFAA1C28;
    private static final int COLOR_BAITED_FLASH   = 0xFFFF1E4C;

    private static final int PERFECT_FLASH_MS = 230;
    private static final int PERFECT_SPARK_MS = 340;
    private static final int GOOD_FLASH_MS    = 180;
    private static final int MISS_FLASH_MS    = 220;
    private static final int BAITED_FLASH_MS  = 280;
    private static final int FEINT_FADE_MS    = 120;

    // Legacy rings constants (только при duel.legacyRings = true)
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

    // Пиксельные матрицы 5x7 для крупных цифр отсчёта (0..9)
    private static final String[][] DIGIT_BITMAPS = {
            {"01110", "10001", "10011", "10101", "11001", "10001", "01110"},
            {"00100", "01100", "00100", "00100", "00100", "00100", "01110"},
            {"01110", "10001", "00001", "00110", "01000", "10000", "11111"},
            {"01110", "10001", "00001", "00110", "00001", "10001", "01110"},
            {"00010", "00110", "01010", "10010", "11111", "00010", "00010"},
            {"11111", "10000", "11110", "00001", "00001", "10001", "01110"},
            {"01110", "10000", "11110", "10001", "10001", "10001", "01110"},
            {"11111", "00001", "00010", "00100", "01000", "01000", "01000"},
            {"01110", "10001", "10001", "01110", "10001", "10001", "01110"},
            {"01110", "10001", "10001", "01111", "00001", "00001", "01110"}
    };

    private final FishingMinigamePayloads.StartFishingMinigamePayload startPayload;
    private final DuelPatternGenerator.GeneratedDuelPattern pattern;
    private final FishingCatchTier tier;
    private final int countdownMs;

    // Снимок визуальных настроек при создании экрана (защита от /lifexp reload посреди сессии)
    private final int approachMs;
    private final double edgeBandWidthPct;
    private final int minGapMs;
    private final boolean legacyRings;
    private final boolean colorblindMode;
    private final int visualOffsetMs;
    private final boolean showCenterFish;

    // Предвычисленное расписание нарастания и серий на каждой стороне
    private final VisualSchedule schedule;

    private final List<FishingMinigameValidator.NoteHitInput> recordedInputs = new ArrayList<>();
    private final boolean[] eventResolved;
    private final boolean[] eventBaited;
    private final boolean[] feintCuePlayed;
    private final boolean[] peakTickPlayed;
    private final boolean[] dirKeyDown = new boolean[DIR_COUNT];

    // Состояние откликов полос (привязано к монотонному visualTimeMs, без счётчиков кадров)
    private final EdgeFeedback[] edgeFeedback = new EdgeFeedback[DIR_COUNT];
    private final int[] feedbackStartMs = new int[DIR_COUNT];
    private final int[] feedbackDurationMs = new int[DIR_COUNT];
    private final int[] sparkStartMs = new int[DIR_COUNT];
    private final int[] sparkSeed = new int[DIR_COUNT];

    private final long startNanoTime;
    private Phase phase = Phase.PLAYING;
    private boolean abortSent = false;
    private boolean serverAborted = false;

    private int lastAnnouncedCountdownSec = -1;
    private boolean goCued = false;
    private int goBannerUntilTotalMs = -1;

    private int nextBeatIndex = 0;
    private boolean tempoShiftCued = false;
    private int previewCombo = 0;
    private int previewMaxCombo = 0;
    private int previewPerfects = 0;
    private int previewGoods = 0;
    private int previewMisses = 0;
    private int previewExtraMisses = 0;

    private int lastLungeDir = -1;
    private int lastLungeUntilTotalMs = -1;

    private String lastJudgeKey = "";
    private int lastJudgeColor = 0xFFFFFFFF;
    private int lastJudgeUntilTotalMs = -1;
    private int tempoBannerUntilTotalMs = -1;

    private long waitingResultSinceMs = 0L;
    private long resultShownAtMs = 0L;
    private FishingMinigamePayloads.FishingMinigameResultPayload serverResult = null;
    private Button closeResultButton = null;

    public DuelFishingScreen(FishingMinigamePayloads.StartFishingMinigamePayload payload) {
        super(Component.translatable("lifexp.fishing.mode.duel"));
        this.startPayload = payload;
        this.pattern = DuelPatternGenerator.generate(payload.seed(), payload.patternParams(), payload.modeExtraParam());
        this.tier = FishingCatchTier.fromOrdinal(payload.tierOrdinal());
        this.countdownMs = Math.max(0, payload.countdownMs());

        FishingMinigameConfig cfg = LifeXpConfig.INSTANCE.getFishing();
        this.approachMs = cfg.getDuelApproachMs();
        this.edgeBandWidthPct = cfg.getDuelEdgeBandWidthPct();
        this.minGapMs = cfg.getDuelMinGapMs();
        this.legacyRings = cfg.isDuelLegacyRings();
        this.colorblindMode = cfg.isDuelColorblindMode();
        this.visualOffsetMs = cfg.getDuelVisualOffsetMs();
        this.showCenterFish = cfg.isDuelShowCenterFish();

        int evCount = pattern.events().size();
        this.schedule = computeVisualSchedule(pattern.events(), this.approachMs, this.minGapMs);
        this.eventResolved = new boolean[evCount];
        this.eventBaited = new boolean[evCount];
        this.feintCuePlayed = new boolean[evCount];
        this.peakTickPlayed = new boolean[evCount];
        Arrays.fill(this.edgeFeedback, EdgeFeedback.NONE);
        Arrays.fill(this.feedbackStartMs, Integer.MIN_VALUE / 4);
        Arrays.fill(this.sparkStartMs, Integer.MIN_VALUE / 4);

        this.startNanoTime = System.nanoTime();
        if (this.countdownMs <= 0) {
            this.goCued = true;
        }
    }

    /**
     * Вычисляет approachStartMs с гарантированным зазором между повторными событиями на одной стороне
     * и счётчик оставшихся ударов в сериях из 2+ подряд идущих ATTACK на одной стороне.
     */
    static VisualSchedule computeVisualSchedule(List<DuelPatternGenerator.DuelEvent> events, int approachMs, int minGapMs) {
        int n = events.size();
        int[] starts = new int[n];
        int[] streakRem = new int[n];
        boolean[] inStreak = new boolean[n];

        int clampedApproach = Math.max(200, approachMs);
        int clampedGap = Math.max(40, minGapMs);

        int[] prevTimeOnDir = new int[DIR_COUNT];
        Arrays.fill(prevTimeOnDir, Integer.MIN_VALUE);

        for (int i = 0; i < n; i++) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            int dir = Math.max(0, Math.min(DIR_COUNT - 1, ev.direction()));
            int tHit = ev.timeMs();
            int baseStart = tHit - clampedApproach;

            if (prevTimeOnDir[dir] != Integer.MIN_VALUE) {
                int prevTime = prevTimeOnDir[dir];
                int delta = tHit - prevTime;
                int effectiveGap;
                if (delta <= 0) {
                    effectiveGap = 30;
                } else if (delta < clampedGap + 140) {
                    effectiveGap = Math.max(30, Math.min(clampedGap, delta / 3));
                } else {
                    effectiveGap = clampedGap;
                }
                int minAllowedStart = prevTime + effectiveGap;
                starts[i] = Math.min(tHit - 40, Math.max(baseStart, minAllowedStart));
            } else {
                starts[i] = baseStart;
            }
            prevTimeOnDir[dir] = tHit;
        }

        // Подсчёт серий подряд идущих ATTACK на одной стороне
        int maxStreakGapMs = clampedApproach + 400;
        for (int i = n - 1; i >= 0; i--) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            if (ev.type() != DuelPatternGenerator.DuelEventType.ATTACK) {
                streakRem[i] = 0;
                continue;
            }
            int dir = ev.direction();
            int nextSameDirIdx = -1;
            boolean interruptedByOtherDir = false;
            for (int j = i + 1; j < n; j++) {
                DuelPatternGenerator.DuelEvent next = events.get(j);
                if (next.type() != DuelPatternGenerator.DuelEventType.ATTACK) {
                    continue;
                }
                if (next.direction() == dir) {
                    if (next.timeMs() - ev.timeMs() <= maxStreakGapMs) {
                        nextSameDirIdx = j;
                    }
                    break;
                } else if (next.timeMs() > ev.timeMs()) {
                    // Атака с другой стороны между событиями прерывает серию
                    interruptedByOtherDir = true;
                    break;
                }
            }
            if (!interruptedByOtherDir && nextSameDirIdx >= 0) {
                streakRem[i] = streakRem[nextSameDirIdx] + 1;
            } else {
                streakRem[i] = 1;
            }
        }

        // Помечаем все элементы серий длины >= 2 (чтобы и последний удар серии показал 1 пипс)
        int[] activeRunRem = new int[DIR_COUNT];
        for (int i = 0; i < n; i++) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            if (ev.type() != DuelPatternGenerator.DuelEventType.ATTACK) continue;
            int dir = Math.max(0, Math.min(DIR_COUNT - 1, ev.direction()));
            if (streakRem[i] >= 2) {
                inStreak[i] = true;
                activeRunRem[dir] = streakRem[i] - 1;
            } else if (activeRunRem[dir] > 0) {
                inStreak[i] = true;
                activeRunRem[dir] = 0;
            }
        }

        return new VisualSchedule(starts, streakRem, inStreak);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    private int getTotalElapsedMs() {
        return (int) ((System.nanoTime() - startNanoTime) / 1_000_000L);
    }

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

    @Override
    public void handleServerAbort(long sessionId) {
        if (sessionId != startPayload.sessionId()) return;
        serverAborted = true;
        abortSent = true;
        super.onClose();
    }

    @Override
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
            if (System.currentTimeMillis() - resultShownAtMs > FishingMinigameScreen.RESULT_AUTO_CLOSE_MS) {
                super.onClose();
            }
        }
    }

    private void updatePlayback() {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        int visualTimeMs = patternElapsedMs + visualOffsetMs;

        if (patternElapsedMs < 0) {
            int secLeft = (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0);
            if (secLeft > 0 && secLeft != lastAnnouncedCountdownSec) {
                lastAnnouncedCountdownSec = secLeft;
                FishingSoundPlayer.playCountdownTick(false);
            }
            return;
        }

        if (!goCued) {
            goCued = true;
            goBannerUntilTotalMs = totalElapsedMs + 550;
            FishingSoundPlayer.playCountdownTick(true);
        }

        // Метроном
        List<FishingPatternGenerator.BeatMarker> beats = pattern.beats();
        while (nextBeatIndex < beats.size() && beats.get(nextBeatIndex).timeMs() <= patternElapsedMs) {
            FishingPatternGenerator.BeatMarker beat = beats.get(nextBeatIndex);
            FishingSoundPlayer.playMetronome(beat.downbeat());
            nextBeatIndex++;
        }

        // Смена темпа
        if (!tempoShiftCued && pattern.tempoShiftTimeMs() > 0 && patternElapsedMs >= pattern.tempoShiftTimeMs()) {
            tempoShiftCued = true;
            tempoBannerUntilTotalMs = totalElapsedMs + 1800;
            FishingSoundPlayer.playTempoShiftCue();
        }

        List<DuelPatternGenerator.DuelEvent> events = pattern.events();
        double goodWin = startPayload.goodWindowMs();
        int[] starts = schedule.approachStartMs();

        for (int i = 0; i < events.size(); i++) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);

            // Тихий характерный звук при начале нарастания финта
            if (!feintCuePlayed[i]
                    && ev.type() == DuelPatternGenerator.DuelEventType.FEINT
                    && patternElapsedMs >= starts[i]
                    && patternElapsedMs < ev.timeMs()) {
                feintCuePlayed[i] = true;
                FishingSoundPlayer.playDuelFeintCue();
            }

            // Направленный короткий тик точно в пик атаки (ev.timeMs), если атака ещё не парирована
            if (!peakTickPlayed[i]
                    && ev.type() == DuelPatternGenerator.DuelEventType.ATTACK
                    && patternElapsedMs >= ev.timeMs()) {
                peakTickPlayed[i] = true;
                if (!eventResolved[i]) {
                    FishingSoundPlayer.playDuelAttackPeak(ev.direction());
                }
            }

            if (eventResolved[i]) continue;
            if (patternElapsedMs - ev.timeMs() > goodWin) {
                eventResolved[i] = true;
                if (ev.type() == DuelPatternGenerator.DuelEventType.ATTACK) {
                    // Пропущенная атака -> Miss + тёмно-красный импульс по этой стороне
                    previewMisses++;
                    previewCombo = 0;
                    triggerEdgeFeedback(ev.direction(), EdgeFeedback.MISS, MISS_FLASH_MS, visualTimeMs, i);
                    showJudge("lifexp.fishing.judge.miss", 0xFFFF5555, totalElapsedMs);
                    FishingSoundPlayer.playMiss();
                }
                // Ненажатый FEINT гаснет тихо без вспышки и без звука
            } else if (ev.timeMs() > patternElapsedMs + approachMs + 400) {
                break;
            }
        }

        if (patternElapsedMs >= pattern.totalDurationMs()) {
            phase = Phase.AWAITING_RESULT;
            waitingResultSinceMs = System.currentTimeMillis();
            LifeXpNetworking.sendFishingFinish(startPayload.sessionId(), patternElapsedMs, recordedInputs);
        }
    }

    private void handleDirectionPress(int dir) {
        if (phase != Phase.PLAYING || dir < 0 || dir >= DIR_COUNT) return;

        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        if (patternElapsedMs < 0) return;

        // Валидация и отправка на сервер ВСЕГДА используют чистый patternElapsedMs (без visualOffsetMs!)
        recordedInputs.add(new FishingMinigameValidator.NoteHitInput(dir, patternElapsedMs));
        int visualTimeMs = patternElapsedMs + visualOffsetMs;

        double perfectWin = startPayload.perfectWindowMs();
        double goodWin = startPayload.goodWindowMs();

        List<DuelPatternGenerator.DuelEvent> events = pattern.events();
        int bestIdx = -1;
        double bestDelta = Double.MAX_VALUE;

        for (int i = 0; i < events.size(); i++) {
            if (eventResolved[i]) continue;
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            if (ev.direction() != dir) continue;

            double delta = Math.abs(patternElapsedMs - ev.timeMs());
            if (delta <= goodWin && delta < bestDelta) {
                bestDelta = delta;
                bestIdx = i;
            }
            if (ev.timeMs() - patternElapsedMs > goodWin) {
                break;
            }
        }

        if (bestIdx >= 0) {
            eventResolved[bestIdx] = true;
            DuelPatternGenerator.DuelEvent matched = events.get(bestIdx);
            if (matched.type() == DuelPatternGenerator.DuelEventType.FEINT) {
                eventBaited[bestIdx] = true;
                previewExtraMisses++;
                previewCombo = 0;
                triggerEdgeFeedback(dir, EdgeFeedback.FEINT_BAITED, BAITED_FLASH_MS, visualTimeMs, bestIdx);
                showJudge("lifexp.fishing.judge.feint_baited", COLOR_FEINT_MAIN, totalElapsedMs);
                FishingSoundPlayer.playDuelFeintBaited();
            } else {
                boolean isPerfect = bestDelta <= perfectWin;
                if (isPerfect) {
                    previewPerfects++;
                    triggerEdgeFeedback(dir, EdgeFeedback.PERFECT, PERFECT_FLASH_MS, visualTimeMs, bestIdx);
                    sparkStartMs[dir] = visualTimeMs;
                    sparkSeed[dir] = (bestIdx + 1) * 7919 + dir * 131 + patternElapsedMs;
                    showJudge("lifexp.fishing.judge.perfect", 0xFFFFD700, totalElapsedMs);
                } else {
                    previewGoods++;
                    triggerEdgeFeedback(dir, EdgeFeedback.GOOD, GOOD_FLASH_MS, visualTimeMs, bestIdx);
                    showJudge("lifexp.fishing.judge.good", 0xFF55E2E9, totalElapsedMs);
                }
                previewCombo++;
                if (previewCombo > previewMaxCombo) {
                    previewMaxCombo = previewCombo;
                }
                lastLungeDir = dir;
                lastLungeUntilTotalMs = totalElapsedMs + 160;
                FishingSoundPlayer.playDuelParry(startPayload.timbreName(), matched.pitchStep(), isPerfect);
            }
        } else {
            previewExtraMisses++;
            previewCombo = 0;
            triggerEdgeFeedback(dir, EdgeFeedback.MISS, MISS_FLASH_MS, visualTimeMs, -1);
            showJudge("lifexp.fishing.judge.miss", 0xFFFF5555, totalElapsedMs);
            FishingSoundPlayer.playMiss();
        }
    }

    /**
     * Запускает вспышку/импульс отклика на полосе, при необходимости слегка укорачивая длительность,
     * чтобы перед следующим ударом с той же стороны оставался чёткий тёмный зазор.
     */
    private void triggerEdgeFeedback(int dir, EdgeFeedback type, int baseDurationMs, int visualTimeMs, int afterEventIdx) {
        int duration = baseDurationMs;
        List<DuelPatternGenerator.DuelEvent> events = pattern.events();
        int[] starts = schedule.approachStartMs();
        int startSearch = Math.max(0, afterEventIdx + 1);
        for (int i = startSearch; i < events.size(); i++) {
            if (eventResolved[i]) continue;
            if (events.get(i).direction() == dir) {
                int gapToNextRamp = starts[i] - visualTimeMs;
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

    private void showJudge(String translationKey, int color, int totalElapsedMs) {
        this.lastJudgeKey = translationKey;
        this.lastJudgeColor = color;
        this.lastJudgeUntilTotalMs = totalElapsedMs + 550;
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
            int dir = FishingKeyMappings.resolveDuelDirectionForKey(event);
            if (dir >= 0) {
                if (!dirKeyDown[dir]) {
                    dirKeyDown[dir] = true;
                    handleDirectionPress(dir);
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        int dir = FishingKeyMappings.resolveDuelDirectionForKey(event);
        if (dir >= 0 && dir < dirKeyDown.length) {
            dirKeyDown[dir] = false;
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
            int dir = FishingKeyMappings.resolveDuelDirectionForKey(keyCode, scanCode);
            if (dir >= 0) {
                if (!dirKeyDown[dir]) {
                    dirKeyDown[dir] = true;
                    handleDirectionPress(dir);
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        int dir = FishingKeyMappings.resolveDuelDirectionForKey(keyCode, scanCode);
        if (dir >= 0 && dir < dirKeyDown.length) {
            dirKeyDown[dir] = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }*/
//?}

    // ── Точки входа рендеринга (Stonecutter: 26.1+ vs <26.1) ──

//? if >= 26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (phase == Phase.PLAYING) {
            updatePlayback();
        }
        DrawCanvas canvas = new DrawCanvas() {
            @Override public void fill(int x1, int y1, int x2, int y2, int color) { g.fill(x1, y1, x2, y2, color); }
            @Override public void outline(int x, int y, int w, int h, int color) { g.outline(x, y, w, h, color); }
            @Override public void nextTextLayer() { g.nextStratum(); }
            @Override public void centeredText(Component text, int cx, int y, int color) { g.centeredText(DuelFishingScreen.this.font, text, cx, y, color); }
            @Override public void centeredText(String text, int cx, int y, int color) { g.centeredText(DuelFishingScreen.this.font, text, cx, y, color); }
            @Override public void text(Component text, int x, int y, int color, boolean shadow) { g.text(DuelFishingScreen.this.font, text, x, y, color, shadow); }
            @Override public void wordWrap(Component text, int x, int y, int maxWidth, int color) { g.textWithWordWrap(DuelFishingScreen.this.font, text, x, y, maxWidth, color); }
        };
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            renderResultCard(canvas);
            super.extractRenderState(g, mouseX, mouseY, partialTick);
            return;
        }
        renderEdgeArena(canvas);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }
//?} else {
  /*@Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (phase == Phase.PLAYING) {
            updatePlayback();
        }
        DrawCanvas canvas = new DrawCanvas() {
            @Override public void fill(int x1, int y1, int x2, int y2, int color) { g.fill(x1, y1, x2, y2, color); }
            @Override public void outline(int x, int y, int w, int h, int color) { g.renderOutline(x, y, w, h, color); }
            @Override public void nextTextLayer() { }
            @Override public void centeredText(Component text, int cx, int y, int color) { g.drawCenteredString(DuelFishingScreen.this.font, text, cx, y, color); }
            @Override public void centeredText(String text, int cx, int y, int color) { g.drawCenteredString(DuelFishingScreen.this.font, text, cx, y, color); }
            @Override public void text(Component text, int x, int y, int color, boolean shadow) { g.drawString(DuelFishingScreen.this.font, text, x, y, color, shadow); }
            @Override public void wordWrap(Component text, int x, int y, int maxWidth, int color) { g.drawWordWrap(DuelFishingScreen.this.font, text, x, y, maxWidth, color); }
        };
        if (phase == Phase.SHOWING_RESULT && serverResult != null) {
            renderResultCard(canvas);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        renderEdgeArena(canvas);
        super.render(g, mouseX, mouseY, partialTick);
    }*/
//?}

    // ════════════════════════════════════════════════════════════
    //  Основная отрисовка: 4 краевые полосы, центр, компактный HUD
    // ════════════════════════════════════════════════════════════

    private int dirMainColor(int dir) {
        return colorblindMode ? CB_MAIN[dir] : STD_MAIN[dir];
    }

    private int dirHighlightColor(int dir) {
        return colorblindMode ? CB_HIGHLIGHT[dir] : STD_HIGHLIGHT[dir];
    }

    private void renderEdgeArena(DrawCanvas g) {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        int visualTimeMs = patternElapsedMs + visualOffsetMs;
        boolean inCountdown = (phase == Phase.PLAYING && patternElapsedMs < 0);

        int bandW = clampInt((int) Math.round(this.width * edgeBandWidthPct / 100.0), 26, Math.max(26, this.width / 3));
        int bandH = clampInt((int) Math.round(this.height * edgeBandWidthPct / 100.0), 24, Math.max(24, this.height / 3));

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Вычисляем состояние всех 4 полос заранее, чтобы и геометрия, и текстовый слой использовали одни данные
        float[] bandIntensity = new float[DIR_COUNT];
        boolean[] bandIsFeint = new boolean[DIR_COUNT];
        int[] bandEventIdx = new int[DIR_COUNT];
        int[] bandStreakRem = new int[DIR_COUNT];
        boolean[] bandShowStreak = new boolean[DIR_COUNT];
        boolean[] bandInHitWindow = new boolean[DIR_COUNT];
        boolean[] bandInPerfectWindow = new boolean[DIR_COUNT];
        float[] bandSweepU = new float[DIR_COUNT];
        Arrays.fill(bandEventIdx, -1);
        Arrays.fill(bandSweepU, -1.0f);

        double goodWin = startPayload.goodWindowMs();
        double perfectWin = startPayload.perfectWindowMs();

        if (inCountdown) {
            // Во время отсчёта мягкая дыхательная подсветка по периметру знакомит игрока со сторонами
            float breath = 0.14f + 0.08f * (float) (0.5 + 0.5 * Math.sin(totalElapsedMs * 0.006));
            Arrays.fill(bandIntensity, breath);
        } else {
            findActiveEventsPerDirection(visualTimeMs, goodWin, perfectWin,
                    bandEventIdx, bandIntensity, bandIsFeint, bandSweepU,
                    bandInHitWindow, bandInPerfectWindow, bandStreakRem, bandShowStreak);
        }

        // 1. Геометрия 4 полупрозрачных полос вдоль краёв (с аккуратным скосом углов без наложения)
        for (int dir = 0; dir < DIR_COUNT; dir++) {
            renderSingleEdgeBandGeometry(g, dir, bandW, bandH, totalElapsedMs, visualTimeMs, inCountdown,
                    bandIntensity[dir], bandIsFeint[dir], bandSweepU[dir],
                    bandInHitWindow[dir], bandInPerfectWindow[dir],
                    bandShowStreak[dir] ? bandStreakRem[dir] : 0);
        }

        // 2. Искры при PERFECT-парировании (улетают от края к центру)
        if (!inCountdown) {
            for (int dir = 0; dir < DIR_COUNT; dir++) {
                int sparkAge = visualTimeMs - sparkStartMs[dir];
                if (sparkAge >= 0 && sparkAge < PERFECT_SPARK_MS) {
                    drawPerfectSparks(g, dir, bandW, bandH, (float) sparkAge / PERFECT_SPARK_MS, sparkSeed[dir]);
                }
            }
        }

        // 3. Ненавязчивый танцующий силуэт рыбы в центре (опционально)
        if (showCenterFish) {
            double bpm = startPayload.patternParams().bpm();
            double beatPhase = (Math.max(0, totalElapsedMs) / (60000.0 / Math.max(40.0, bpm))) * Math.PI * 2.0;
            int swayX = (int) Math.round(Math.sin(beatPhase * 0.5) * 3.0);
            int swayY = (int) Math.round(Math.sin(beatPhase) * 2.0);
            if (totalElapsedMs < lastLungeUntilTotalMs && lastLungeDir >= 0) {
                swayX += DIR_DX[lastLungeDir] * 5;
                swayY += DIR_DY[lastLungeDir] * 5;
            }
            boolean pulseBig = Math.sin(beatPhase) > 0.72;
            drawFishSilhouette(g, centerX + swayX, centerY + swayY, pulseBig, tier.getAccentColor());
        }

        // 4. Опциональные классические кольца в центре (только если duel.legacyRings = true)
        if (legacyRings) {
            renderLegacyRingsGeometry(g, centerX, centerY, totalElapsedMs, visualTimeMs, inCountdown, goodWin);
        }

        // 5. Компактная верхняя полоска HUD (внутри безопасной центральной зоны)
        int safeW = Math.max(120, this.width - bandW * 2 - 12);
        int hudW = Math.min(256, safeW);
        int hudH = 34;
        int hudX = centerX - hudW / 2;
        int hudY = bandH + 6;
        boolean showHud = (this.height - bandH * 2) >= 72;
        if (showHud) {
            g.fill(hudX, hudY, hudX + hudW, hudY + hudH, 0x990B0E16);
            g.outline(hudX, hudY, hudW, hudH, (tier.getAccentColor() & 0x00FFFFFF) | 0xBB000000);

            // Прогресс-бар трека
            float progress = inCountdown
                    ? 0.0f
                    : clamp01((float) patternElapsedMs / Math.max(1, pattern.totalDurationMs()));
            int barX1 = hudX + 4;
            int barX2 = hudX + hudW - 4;
            int barY = hudY + 14;
            int fillW = Math.round((barX2 - barX1) * progress);
            g.fill(barX1, barY, barX2, barY + 3, 0xAA1F2433);
            if (fillW > 0) {
                g.fill(barX1, barY, barX1 + fillW, barY + 3, tier.getAccentColor());
            }
        }

        // 6. Карточка обратного отсчёта в центре
        if (inCountdown) {
            int secLeft = Math.max(1, (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0));
            int boxW = 80;
            int boxH = 68;
            int boxX = centerX - boxW / 2;
            int boxY = centerY - boxH / 2;
            g.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xD80D1018);
            g.outline(boxX, boxY, boxW, boxH, tier.getAccentColor());
            drawBigNumber(g, secLeft, centerX, boxY + 10, tier.getAccentColor());
        }

        // 7. Плашки бейджей направления (геометрия под текстом)
        String[] badges = new String[DIR_COUNT];
        int[] badgeCx = new int[DIR_COUNT];
        int[] badgeCy = new int[DIR_COUNT];
        int[] badgeTextColor = new int[DIR_COUNT];
        for (int dir = 0; dir < DIR_COUNT; dir++) {
            badges[dir] = FishingKeyMappings.getDuelDirectionBadgeText(dir);
            computeBadgePosition(dir, bandW, bandH, badgeCx, badgeCy);

            float effBright = computeEffectiveEdgeBrightness(dir, bandIntensity[dir], visualTimeMs);
            int pillW = Math.max(22, this.font.width(badges[dir]) + (colorblindMode ? 18 : 10));
            int pillH = 14;
            int px = badgeCx[dir] - pillW / 2;
            int py = badgeCy[dir] - pillH / 2;

            int baseColor = bandIsFeint[dir]
                    ? (colorblindMode ? COLOR_FEINT_CB_MAIN : COLOR_FEINT_MAIN)
                    : dirMainColor(dir);
            int bgAlpha = clampInt((int) (0x60 + effBright * 0x55), 0x55, 0xCC);
            int borderAlpha = clampInt((int) (0x55 + effBright * 0xAA), 0x55, 0xFF);
            g.fill(px, py, px + pillW, py + pillH, (bgAlpha << 24) | 0x0B0E16);
            g.outline(px, py, pillW, pillH, (borderAlpha << 24) | (baseColor & 0x00FFFFFF));

            if (colorblindMode) {
                drawColorblindShapeIcon(g, dir, px + 6, badgeCy[dir], (borderAlpha << 24) | (baseColor & 0x00FFFFFF));
            }

            int txtAlpha = clampInt((int) (0x99 + effBright * 0x66), 0x99, 0xFF);
            int txtRgb = (effBright > 0.72f) ? 0xFFFFFF : (dirHighlightColor(dir) & 0x00FFFFFF);
            if (bandIsFeint[dir]) {
                txtRgb = ((totalElapsedMs / 85) % 2 == 0) ? 0xFFFFFF : 0xFFFF99B8;
            }
            badgeTextColor[dir] = (txtAlpha << 24) | txtRgb;
        }

        // ── Переход на текстовый слой (обязательно для 26.1+ GuiGraphicsExtractor!) ──
        g.nextTextLayer();

        // Текст бейджей на 4 краях + «+» для серий > 4
        for (int dir = 0; dir < DIR_COUNT; dir++) {
            int textOffsetX = colorblindMode ? 4 : 0;
            g.centeredText(badges[dir], badgeCx[dir] + textOffsetX, badgeCy[dir] - 4, badgeTextColor[dir]);

            if (!inCountdown && bandShowStreak[dir] && bandStreakRem[dir] > 4) {
                int[] plusPos = computeStreakOverflowLabelPos(dir, badgeCx[dir], badgeCy[dir]);
                g.centeredText("+" + (bandStreakRem[dir] - 4), plusPos[0], plusPos[1], 0xFFFFE57F);
            }
        }

        // Текст компактного верхнего HUD
        if (showHud) {
            Component header = Component.translatable("lifexp.fishing.mode.duel")
                    .append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable(tier.getTranslationKey()).withStyle(ChatFormatting.BOLD));
            g.centeredText(header, centerX, hudY + 3, tier.getAccentColor());

            double liveMult = Math.min(startPayload.maxRewardMultiplier(),
                    1.0 + previewMaxCombo * startPayload.comboMultiplierStep());
            int totalMiss = previewMisses + previewExtraMisses;
            int estLoss = totalMiss * startPayload.xpLossPerMiss();
            int estGain = (int) Math.round(startPayload.baseCatchXp() * liveMult);

            String statsLine = "x" + previewCombo
                    + "  " + String.format("%.2fx", liveMult)
                    + "  " + (previewPerfects + previewGoods) + "/" + pattern.attackCount()
                    + "  +" + estGain + "XP"
                    + (estLoss > 0 ? "  -" + estLoss : "");
            int statsColor = (estLoss > 0 && estLoss > estGain) ? 0xFFFF8080 : 0xFFE6ECF8;
            g.centeredText(statsLine, centerX, hudY + 21, statsColor);
        }

        // Нижняя компактная подсказка (над нижней полосой, если хватает места)
        if ((this.height - bandH * 2) >= 120) {
            Component hint = Component.translatable("lifexp.fishing.duel.feint_hint")
                    .withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("lifexp.fishing.hud.esc_hint").withStyle(ChatFormatting.GRAY));
            g.centeredText(hint, centerX, this.height - bandH - 13, 0xFFCFD6E6);
        }

        // Обратный отсчёт / GO!
        if (inCountdown) {
            g.centeredText(Component.translatable("lifexp.fishing.countdown.ready").withStyle(ChatFormatting.GRAY),
                    centerX, centerY + 22, 0xFFCFD6E6);
        } else if (totalElapsedMs < goBannerUntilTotalMs) {
            g.centeredText(Component.translatable("lifexp.fishing.countdown.go").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    centerX, centerY - 24, 0xFF4ADE4A);
        }

        // Текст оценки последнего нажатия
        if (!inCountdown && totalElapsedMs < lastJudgeUntilTotalMs && !lastJudgeKey.isEmpty()) {
            int judgeY = Math.min(this.height - bandH - 26, centerY + 20);
            g.centeredText(Component.translatable(lastJudgeKey).withStyle(ChatFormatting.BOLD),
                    centerX, judgeY, lastJudgeColor);
        }

        // Баннер смены темпа
        if (!inCountdown && totalElapsedMs < tempoBannerUntilTotalMs) {
            int tempoY = showHud ? (hudY + hudH + 5) : (bandH + 8);
            g.centeredText(Component.translatable("lifexp.fishing.tempo_shift").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    centerX, tempoY, 0xFFFFD700);
        }

        if (phase == Phase.AWAITING_RESULT) {
            g.centeredText(Component.translatable("lifexp.fishing.awaiting_result").withStyle(ChatFormatting.AQUA),
                    centerX, centerY - 4, 0xFF55E2E9);
        }
    }

    /**
     * Находит активное событие для каждой из 4 сторон независимо (одновременные события на 2+ сторонах
     * работают полностью параллельно без взаимных помех).
     */
    private void findActiveEventsPerDirection(
            int visualTimeMs,
            double goodWin,
            double perfectWin,
            int[] outEventIdx,
            float[] outIntensity,
            boolean[] outIsFeint,
            float[] outSweepU,
            boolean[] outInHitWindow,
            boolean[] outInPerfectWindow,
            int[] outStreakRem,
            boolean[] outShowStreak) {

        List<DuelPatternGenerator.DuelEvent> events = pattern.events();
        int[] starts = schedule.approachStartMs();
        int[] streakRem = schedule.streakRemaining();
        boolean[] partOfStreak = schedule.partOfStreak();

        for (int i = 0; i < events.size(); i++) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            int dir = ev.direction();
            if (dir < 0 || dir >= DIR_COUNT) continue;

            int start = starts[i];
            int tHit = ev.timeMs();

            // 1. Активное неразрешённое событие (нарастание или окно попадания)
            if (!eventResolved[i]) {
                int lateLimit = (ev.type() == DuelPatternGenerator.DuelEventType.FEINT)
                        ? FEINT_FADE_MS
                        : (int) Math.ceil(goodWin);
                if (visualTimeMs >= start && visualTimeMs <= tHit + lateLimit) {
                    // Берём самое раннее активное событие на этой стороне
                    if (outEventIdx[dir] < 0) {
                        outEventIdx[dir] = i;
                        boolean isFeint = (ev.type() == DuelPatternGenerator.DuelEventType.FEINT);
                        outIsFeint[dir] = isFeint;

                        if (visualTimeMs <= tHit) {
                            int span = Math.max(1, tHit - start);
                            float u = clamp01((float) (visualTimeMs - start) / (float) span);
                            // Нелинейный ease-in: тихий старт, уверенное ускорение к пику 1.0 ровно в tHit
                            outIntensity[dir] = 0.14f * u + 0.86f * u * u * u;
                            outSweepU[dir] = u;
                        } else if (isFeint) {
                            // Ненажатый финт тихо затухает после tHit
                            float fade = 1.0f - clamp01((float) (visualTimeMs - tHit) / (float) FEINT_FADE_MS);
                            outIntensity[dir] = 0.72f * fade;
                            outSweepU[dir] = -1.0f;
                        } else {
                            // Поздняя часть окна попадания атаки
                            float lateFrac = clamp01((float) (visualTimeMs - tHit) / Math.max(1.0f, (float) goodWin));
                            outIntensity[dir] = 1.0f - 0.45f * lateFrac;
                            outSweepU[dir] = 1.0f;
                        }

                        if (!isFeint) {
                            int absDt = Math.abs(visualTimeMs - tHit);
                            outInHitWindow[dir] = absDt <= goodWin;
                            outInPerfectWindow[dir] = absDt <= perfectWin;
                            outStreakRem[dir] = streakRem[i];
                            outShowStreak[dir] = partOfStreak[i] && streakRem[i] >= 1;
                        }
                    }
                }
            } else if (ev.type() == DuelPatternGenerator.DuelEventType.FEINT && !eventBaited[i]) {
                // 2. Пропущенный (ненажатый) финт плавно гаснет за FEINT_FADE_MS без вспышки и без звука
                if (visualTimeMs > tHit && visualTimeMs <= tHit + FEINT_FADE_MS && outEventIdx[dir] < 0) {
                    outEventIdx[dir] = i;
                    outIsFeint[dir] = true;
                    float fade = 1.0f - clamp01((float) (visualTimeMs - tHit) / (float) FEINT_FADE_MS);
                    outIntensity[dir] = 0.72f * fade;
                }
            }
        }
    }

    private float computeEffectiveEdgeBrightness(int dir, float rampIntensity, int visualTimeMs) {
        float b = rampIntensity;
        int fbAge = visualTimeMs - feedbackStartMs[dir];
        if (edgeFeedback[dir] != EdgeFeedback.NONE && fbAge >= 0 && fbAge < feedbackDurationMs[dir]) {
            float decay = 1.0f - (float) fbAge / Math.max(1, feedbackDurationMs[dir]);
            b = Math.max(b, decay);
        }
        return clamp01(b);
    }

    private void renderSingleEdgeBandGeometry(
            DrawCanvas g,
            int dir,
            int bandW,
            int bandH,
            int totalElapsedMs,
            int visualTimeMs,
            boolean inCountdown,
            float intensity,
            boolean isFeint,
            float sweepU,
            boolean inHitWindow,
            boolean inPerfectWindow,
            int streakPips) {

        int mainColor = isFeint
                ? (colorblindMode ? COLOR_FEINT_CB_MAIN : COLOR_FEINT_MAIN)
                : dirMainColor(dir);
        int highlightColor = isFeint
                ? (colorblindMode ? COLOR_FEINT_CB_ALT : COLOR_FEINT_ACCENT)
                : dirHighlightColor(dir);

        // 1) Лёгкий базовый контур-ориентир в покое (едва заметный, мир полностью виден)
        float idleAlpha = 0.06f;
        float glowAlpha = idleAlpha + intensity * (isFeint ? 0.50f : 0.56f);
        drawMiteredEdgeGradient(g, dir, bandW, bandH, mainColor, glowAlpha);

        // 2) Графический паттерн финта: диагональная штриховка + мигающий крест X
        if (isFeint && intensity > 0.05f) {
            int hatchColor = colorblindMode ? COLOR_FEINT_CB_ALT : COLOR_FEINT_ACCENT;
            int hatchAlpha = clampInt((int) (intensity * (colorblindMode ? 225 : 190)), 24, 235);
            drawFeintHatching(g, dir, bandW, bandH, (hatchAlpha << 24) | (hatchColor & 0x00FFFFFF));

            boolean blinkOn = ((totalElapsedMs / 85) % 2 == 0);
            int crossRgb = blinkOn
                    ? (colorblindMode ? 0xFFFFFF : (COLOR_FEINT_MAIN & 0x00FFFFFF))
                    : (colorblindMode ? (COLOR_FEINT_CB_MAIN & 0x00FFFFFF) : (COLOR_FEINT_ACCENT & 0x00FFFFFF));
            int crossAlpha = clampInt((int) ((blinkOn ? 0.95f : 0.55f) * intensity * 255.0f), 30, 255);
            drawFeintCrossOnBand(g, dir, bandW, bandH, (crossAlpha << 24) | crossRgb);

            // Прерывистая кромка у края экрана (отличается от сплошной линии удара)
            drawDashedEdgeTrim(g, dir, (crossAlpha << 24) | crossRgb);
        }

        // 3) Скользящая линия подхода + чёткая линия удара (hit line) на пике ATTACK
        if (!inCountdown && !isFeint && sweepU >= 0.0f) {
            if (sweepU < 0.99f) {
                int sweepAlpha = clampInt((int) ((0.22f + 0.68f * sweepU) * 255.0f), 30, 230);
                int sweepRgb = (sweepU > 0.75f) ? (highlightColor & 0x00FFFFFF) : (mainColor & 0x00FFFFFF);
                drawEdgeSweepLine(g, dir, bandW, bandH, sweepU, (sweepAlpha << 24) | sweepRgb);
            }

            if (inHitWindow) {
                int trimThickness = inPerfectWindow ? 4 : 3;
                int trimColor = inPerfectWindow ? 0xFFFFFFFF : ((0xEE << 24) | (highlightColor & 0x00FFFFFF));
                drawSolidEdgeTrim(g, dir, trimThickness, trimColor);
                if (inPerfectWindow) {
                    // Внутренний ореол под белой линией пика
                    drawSolidEdgeTrimOffset(g, dir, 4, 2, (0xCC << 24) | (mainColor & 0x00FFFFFF));
                }
            } else if (intensity > 0.25f) {
                int edgeAlpha = clampInt((int) (intensity * 190.0f), 25, 200);
                drawSolidEdgeTrim(g, dir, 2, (edgeAlpha << 24) | (highlightColor & 0x00FFFFFF));
            }
        }

        // 4) Отклик попадания / промаха / финта поверх полосы
        int fbAge = visualTimeMs - feedbackStartMs[dir];
        if (!inCountdown && edgeFeedback[dir] != EdgeFeedback.NONE && fbAge >= 0 && fbAge < feedbackDurationMs[dir]) {
            float progress = (float) fbAge / Math.max(1, feedbackDurationMs[dir]);
            float decay = (1.0f - progress) * (1.0f - progress);
            switch (edgeFeedback[dir]) {
                case PERFECT -> {
                    drawMiteredEdgeGradient(g, dir, bandW, bandH, 0xFFFFFFFF, 0.62f * decay);
                    drawMiteredEdgeGradient(g, dir, bandW, bandH, highlightColor, 0.45f * decay);
                    int trimA = clampInt((int) (decay * 255.0f), 0, 255);
                    drawSolidEdgeTrim(g, dir, 5, (trimA << 24) | 0xFFFFFF);
                }
                case GOOD -> {
                    drawMiteredEdgeGradient(g, dir, bandW, bandH, highlightColor, 0.44f * decay);
                    int trimA = clampInt((int) (decay * 220.0f), 0, 220);
                    drawSolidEdgeTrim(g, dir, 3, (trimA << 24) | (highlightColor & 0x00FFFFFF));
                }
                case MISS -> {
                    // Тёмно-красный короткий импульс без вспышки успеха
                    drawMiteredEdgeGradient(g, dir, bandW, bandH, COLOR_MISS_DARK_RED, 0.58f * decay);
                    int trimA = clampInt((int) (decay * 210.0f), 0, 210);
                    drawSolidEdgeTrim(g, dir, 3, (trimA << 24) | (COLOR_MISS_DARK_RED & 0x00FFFFFF));
                }
                case FEINT_BAITED -> {
                    drawMiteredEdgeGradient(g, dir, bandW, bandH, COLOR_BAITED_FLASH, 0.72f * decay);
                    int trimA = clampInt((int) (decay * 255.0f), 0, 255);
                    drawSolidEdgeTrim(g, dir, 4, (trimA << 24) | (COLOR_BAITED_FLASH & 0x00FFFFFF));
                    drawFeintCrossOnBand(g, dir, bandW, bandH, (trimA << 24) | 0xFFFFFF);
                }
                default -> {
                }
            }
        }

        // 5) Пипсы серии повторов (для серий из 2+ ударов с одной стороны)
        if (!inCountdown && !isFeint && streakPips > 0) {
            int[] bcx = new int[DIR_COUNT];
            int[] bcy = new int[DIR_COUNT];
            computeBadgePosition(dir, bandW, bandH, bcx, bcy);
            drawStreakPips(g, dir, bcx[dir], bcy[dir], streakPips, highlightColor);
        }
    }

    /**
     * Рисует многоступенчатый градиент полосы вдоль края экрана (от края к центру)
     * со скошенными углами 45° — 4 стороны никогда не перекрываются в углах.
     */
    private void drawMiteredEdgeGradient(DrawCanvas g, int dir, int bandW, int bandH, int rgbColor, float maxAlpha) {
        if (maxAlpha <= 0.005f) return;
        int rgb = rgbColor & 0x00FFFFFF;

        for (int s = 0; s < GRADIENT_STRIPS; s++) {
            float frac = (float) s / (float) GRADIENT_STRIPS; // 0 у края -> ~1 ближе к центру
            float falloff = (1.0f - frac) * (1.0f - frac);
            int alpha = clampInt((int) Math.round(maxAlpha * falloff * 255.0f), 0, 240);
            if (alpha <= 2) continue;
            int col = (alpha << 24) | rgb;

            int xA = (s * bandW) / GRADIENT_STRIPS;
            int xB = ((s + 1) * bandW) / GRADIENT_STRIPS;
            int yA = (s * bandH) / GRADIENT_STRIPS;
            int yB = ((s + 1) * bandH) / GRADIENT_STRIPS;

            switch (dir) {
                case DuelPatternGenerator.DIR_LEFT -> {
                    int y1 = yA;
                    int y2 = this.height - yA;
                    if (xB > xA && y2 > y1) g.fill(xA, y1, xB, y2, col);
                }
                case DuelPatternGenerator.DIR_RIGHT -> {
                    int x1 = this.width - xB;
                    int x2 = this.width - xA;
                    int y1 = yA;
                    int y2 = this.height - yA;
                    if (x2 > x1 && y2 > y1) g.fill(x1, y1, x2, y2, col);
                }
                case DuelPatternGenerator.DIR_UP -> {
                    int x1 = xB;
                    int x2 = this.width - xB;
                    if (x2 > x1 && yB > yA) g.fill(x1, yA, x2, yB, col);
                }
                case DuelPatternGenerator.DIR_DOWN -> {
                    int x1 = xB;
                    int x2 = this.width - xB;
                    int y1 = this.height - yB;
                    int y2 = this.height - yA;
                    if (x2 > x1 && y2 > y1) g.fill(x1, y1, x2, y2, col);
                }
                default -> {
                }
            }
        }
    }

    /**
     * Скользящая световая линия подхода: движется от внутреннего края полосы к внешнему краю экрана,
     * достигая края ровно в момент ev.timeMs() (sweepU == 1.0).
     */
    private void drawEdgeSweepLine(DrawCanvas g, int dir, int bandW, int bandH, float sweepU, int color) {
        float remain = 1.0f - clamp01(sweepU);
        int thickness = 2;
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                int x = Math.round(remain * (bandW - thickness));
                int insetY = Math.round(remain * bandH);
                g.fill(x, insetY, x + thickness, this.height - insetY, color);
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                int x = this.width - thickness - Math.round(remain * (bandW - thickness));
                int insetY = Math.round(remain * bandH);
                g.fill(x, insetY, x + thickness, this.height - insetY, color);
            }
            case DuelPatternGenerator.DIR_UP -> {
                int y = Math.round(remain * (bandH - thickness));
                int insetX = Math.round(remain * bandW);
                g.fill(insetX, y, this.width - insetX, y + thickness, color);
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                int y = this.height - thickness - Math.round(remain * (bandH - thickness));
                int insetX = Math.round(remain * bandW);
                g.fill(insetX, y, this.width - insetX, y + thickness, color);
            }
            default -> {
            }
        }
    }

    private void drawSolidEdgeTrim(DrawCanvas g, int dir, int thickness, int color) {
        drawSolidEdgeTrimOffset(g, dir, 0, thickness, color);
    }

    private void drawSolidEdgeTrimOffset(DrawCanvas g, int dir, int offset, int thickness, int color) {
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT ->
                    g.fill(offset, offset, offset + thickness, this.height - offset, color);
            case DuelPatternGenerator.DIR_RIGHT ->
                    g.fill(this.width - offset - thickness, offset, this.width - offset, this.height - offset, color);
            case DuelPatternGenerator.DIR_UP ->
                    g.fill(offset, offset, this.width - offset, offset + thickness, color);
            case DuelPatternGenerator.DIR_DOWN ->
                    g.fill(offset, this.height - offset - thickness, this.width - offset, this.height - offset, color);
            default -> {
            }
        }
    }

    private void drawDashedEdgeTrim(DrawCanvas g, int dir, int color) {
        int dash = 10;
        int step = 18;
        int thick = 3;
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                for (int y = 4; y < this.height - 4; y += step) {
                    g.fill(0, y, thick, Math.min(this.height - 4, y + dash), color);
                }
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                for (int y = 4; y < this.height - 4; y += step) {
                    g.fill(this.width - thick, y, this.width, Math.min(this.height - 4, y + dash), color);
                }
            }
            case DuelPatternGenerator.DIR_UP -> {
                for (int x = 4; x < this.width - 4; x += step) {
                    g.fill(x, 0, Math.min(this.width - 4, x + dash), thick, color);
                }
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                for (int x = 4; x < this.width - 4; x += step) {
                    g.fill(x, this.height - thick, Math.min(this.width - 4, x + dash), this.height, color);
                }
            }
            default -> {
            }
        }
    }

    /**
     * Диагональная штриховка по всей полосе финта — чётко отличает финт формой, а не только цветом.
     */
    private void drawFeintHatching(DrawCanvas g, int dir, int bandW, int bandH, int color) {
        int spacing = colorblindMode ? 12 : 16;
        int seg = colorblindMode ? 3 : 2;
        int depthW = Math.max(10, (bandW * 3) / 4);
        int depthH = Math.max(10, (bandH * 3) / 4);

        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                for (int baseY = bandH / 2; baseY < this.height - bandH / 2; baseY += spacing) {
                    for (int d = 0; d < depthW; d += 4) {
                        int px = d;
                        int py = baseY + (d / 2);
                        if (py >= 2 && py < this.height - 2) {
                            g.fill(px, py, px + seg, py + seg, color);
                        }
                    }
                }
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                for (int baseY = bandH / 2; baseY < this.height - bandH / 2; baseY += spacing) {
                    for (int d = 0; d < depthW; d += 4) {
                        int px = this.width - seg - d;
                        int py = baseY + (d / 2);
                        if (py >= 2 && py < this.height - 2) {
                            g.fill(px, py, px + seg, py + seg, color);
                        }
                    }
                }
            }
            case DuelPatternGenerator.DIR_UP -> {
                for (int baseX = bandW / 2; baseX < this.width - bandW / 2; baseX += spacing) {
                    for (int d = 0; d < depthH; d += 4) {
                        int px = baseX + (d / 2);
                        int py = d;
                        if (px >= 2 && px < this.width - 2) {
                            g.fill(px, py, px + seg, py + seg, color);
                        }
                    }
                }
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                for (int baseX = bandW / 2; baseX < this.width - bandW / 2; baseX += spacing) {
                    for (int d = 0; d < depthH; d += 4) {
                        int px = baseX + (d / 2);
                        int py = this.height - seg - d;
                        if (px >= 2 && px < this.width - 2) {
                            g.fill(px, py, px + seg, py + seg, color);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    /**
     * Мигающий пиксельный крест «X» рядом с бейджем полосы финта.
     */
    private void drawFeintCrossOnBand(DrawCanvas g, int dir, int bandW, int bandH, int color) {
        int[] bcx = new int[DIR_COUNT];
        int[] bcy = new int[DIR_COUNT];
        computeBadgePosition(dir, bandW, bandH, bcx, bcy);
        int cx = bcx[dir];
        int cy = bcy[dir];
        // Сдвигаем крест чуть в сторону от бейджа, чтобы оба были отлично читаемы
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

    /**
     * Искры, разлетающиеся от края экрана к центру при PERFECT-попадании.
     */
    private void drawPerfectSparks(DrawCanvas g, int dir, int bandW, int bandH, float progress, int seed) {
        float fade = (1.0f - progress) * (1.0f - progress);
        int alpha = clampInt((int) (fade * 255.0f), 0, 255);
        if (alpha <= 6) return;

        int sparkCount = 14;
        int mainRgb = dirMainColor(dir) & 0x00FFFFFF;
        int hiRgb = dirHighlightColor(dir) & 0x00FFFFFF;
        float easeOut = 1.0f - (1.0f - progress) * (1.0f - progress);

        for (int i = 0; i < sparkCount; i++) {
            int h = mixHash(seed + i * 374761393);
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
                    py = Math.round(bandH * 0.5f + along * Math.max(10, this.height - bandH) + lateralDrift);
                }
                case DuelPatternGenerator.DIR_RIGHT -> {
                    int dist = Math.round(easeOut * bandW * 1.45f * speedMul);
                    px = this.width - 2 - size - dist;
                    py = Math.round(bandH * 0.5f + along * Math.max(10, this.height - bandH) + lateralDrift);
                }
                case DuelPatternGenerator.DIR_UP -> {
                    int dist = Math.round(easeOut * bandH * 1.45f * speedMul);
                    px = Math.round(bandW * 0.5f + along * Math.max(10, this.width - bandW) + lateralDrift);
                    py = 2 + dist;
                }
                default -> {
                    int dist = Math.round(easeOut * bandH * 1.45f * speedMul);
                    px = Math.round(bandW * 0.5f + along * Math.max(10, this.width - bandW) + lateralDrift);
                    py = this.height - 2 - size - dist;
                }
            }
            g.fill(px, py, px + size, py + size, col);
        }
    }

    /**
     * Индикатор серии из 2+ повторов на одной стороне: до 4 ярких пипсов (+ текстовый «+N» при >4).
     */
    private void drawStreakPips(DrawCanvas g, int dir, int badgeCx, int badgeCy, int remaining, int highlightColor) {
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

    private int[] computeStreakOverflowLabelPos(int dir, int badgeCx, int badgeCy) {
        int step = 8;
        if (dir == DuelPatternGenerator.DIR_LEFT || dir == DuelPatternGenerator.DIR_RIGHT) {
            return new int[]{badgeCx, badgeCy + 14 + 4 * step + 1};
        } else {
            int y = (dir == DuelPatternGenerator.DIR_UP) ? (badgeCy + 10) : (badgeCy - 17);
            return new int[]{badgeCx + 24, y};
        }
    }

    private void computeBadgePosition(int dir, int bandW, int bandH, int[] outX, int[] outY) {
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                outX[dir] = Math.max(15, bandW / 2);
                outY[dir] = this.height / 2;
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                outX[dir] = this.width - Math.max(15, bandW / 2);
                outY[dir] = this.height / 2;
            }
            case DuelPatternGenerator.DIR_UP -> {
                outX[dir] = this.width / 2;
                outY[dir] = Math.max(11, bandH / 2);
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                outX[dir] = this.width / 2;
                outY[dir] = this.height - Math.max(11, bandH / 2);
            }
            default -> {
            }
        }
    }

    /**
     * Дополнительные геометрические значки сторон для режима дальтоников:
     * LEFT = ромб, UP = треугольник вверх, DOWN = двойная полоса, RIGHT = полый квадрат.
     */
    private void drawColorblindShapeIcon(DrawCanvas g, int dir, int cx, int cy, int color) {
        switch (dir) {
            case DuelPatternGenerator.DIR_LEFT -> {
                // Ромб 5x5
                g.fill(cx, cy - 2, cx + 1, cy + 3, color);
                g.fill(cx - 1, cy - 1, cx + 2, cy + 2, color);
                g.fill(cx - 2, cy, cx + 3, cy + 1, color);
            }
            case DuelPatternGenerator.DIR_UP -> {
                // Треугольник вверх
                g.fill(cx, cy - 2, cx + 1, cy - 1, color);
                g.fill(cx - 1, cy - 1, cx + 2, cy, color);
                g.fill(cx - 2, cy, cx + 3, cy + 2, color);
            }
            case DuelPatternGenerator.DIR_DOWN -> {
                // Двойная горизонтальная полоса
                g.fill(cx - 2, cy - 2, cx + 3, cy, color);
                g.fill(cx - 2, cy + 1, cx + 3, cy + 3, color);
            }
            case DuelPatternGenerator.DIR_RIGHT -> {
                // Полый квадрат
                g.outline(cx - 2, cy - 2, 5, 5, color);
            }
            default -> {
            }
        }
    }

    /**
     * Опциональные старые центральные кольца (только при duel.legacyRings = true).
     */
    private void renderLegacyRingsGeometry(
            DrawCanvas g,
            int centerX,
            int centerY,
            int totalElapsedMs,
            int visualTimeMs,
            boolean inCountdown,
            double goodWin) {
        for (int dir = 0; dir < DIR_COUNT; dir++) {
            int tx = centerX + DIR_DX[dir] * LEGACY_RING_OFFSET;
            int ty = centerY + DIR_DY[dir] * LEGACY_RING_OFFSET;
            int col = dirMainColor(dir);
            g.fill(tx - LEGACY_TARGET_HALF, ty - LEGACY_TARGET_HALF, tx + LEGACY_TARGET_HALF, ty + LEGACY_TARGET_HALF,
                    (col & 0x00FFFFFF) | 0x1E000000);
            g.outline(tx - LEGACY_TARGET_HALF, ty - LEGACY_TARGET_HALF, LEGACY_TARGET_HALF * 2, LEGACY_TARGET_HALF * 2,
                    (col & 0x00FFFFFF) | 0x88000000);
        }
        if (inCountdown) return;

        List<DuelPatternGenerator.DuelEvent> events = pattern.events();
        int[] starts = schedule.approachStartMs();
        for (int i = 0; i < events.size(); i++) {
            if (eventResolved[i]) continue;
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            if (visualTimeMs < starts[i]) continue;
            if (visualTimeMs > ev.timeMs() + goodWin) continue;

            int span = Math.max(1, ev.timeMs() - starts[i]);
            float u = clamp01((float) (visualTimeMs - starts[i]) / (float) span);
            int dir = ev.direction();
            int tx = centerX + DIR_DX[dir] * LEGACY_RING_OFFSET;
            int ty = centerY + DIR_DY[dir] * LEGACY_RING_OFFSET;
            int half = LEGACY_TARGET_HALF + Math.round((1.0f - u) * 18.0f);

            if (ev.type() == DuelPatternGenerator.DuelEventType.FEINT) {
                int feintCol = ((totalElapsedMs / 90) % 2 == 0) ? COLOR_FEINT_MAIN : COLOR_FEINT_ACCENT;
                g.outline(tx - half, ty - half, half * 2, half * 2, feintCol);
            } else {
                g.outline(tx - half, ty - half, half * 2, half * 2, dirMainColor(dir));
            }
        }
    }

    private void drawFishSilhouette(DrawCanvas g, int cx, int cy, boolean pulseBig, int accent) {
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

    private void drawBigNumber(DrawCanvas g, int number, int centerX, int topY, int color) {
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

    private void renderResultCard(DrawCanvas g) {
        FishingMinigameValidator.FishingOutcome outcome =
                FishingMinigameValidator.FishingOutcome.fromOrdinal(serverResult.outcomeOrdinal());
        int accent = outcomeAccent(outcome);

        // Мягкое свечение по краям экрана в цвет итога дуэли
        int bandW = clampInt((int) Math.round(this.width * Math.min(8.0, edgeBandWidthPct) / 100.0), 18, 44);
        int bandH = clampInt((int) Math.round(this.height * Math.min(8.0, edgeBandWidthPct) / 100.0), 16, 40);
        for (int dir = 0; dir < DIR_COUNT; dir++) {
            drawMiteredEdgeGradient(g, dir, bandW, bandH, accent, 0.24f);
        }

        int cardW = 240;
        int cardH = 156;
        int cardX = (this.width - cardW) / 2;
        int cardY = (this.height - cardH) / 2;

        g.fill(cardX, cardY, cardX + cardW, cardY + cardH, 0xE6101218);
        g.outline(cardX, cardY, cardW, cardH, accent);
        g.fill(cardX + 12, cardY + 28, cardX + cardW - 12, cardY + 29, 0xFF343846);

        g.nextTextLayer();

        g.centeredText(Component.translatable(outcomeTitleKey(outcome)).withStyle(ChatFormatting.BOLD),
                this.width / 2, cardY + 12, accent);

        int pct = (int) Math.round(serverResult.accuracy() * 100.0);
        g.centeredText(
                Component.translatable("lifexp.fishing.result.counts",
                        serverResult.perfectCount(), serverResult.goodCount(), serverResult.missCount()),
                this.width / 2, cardY + 36, 0xFFDDDDDD);

        g.centeredText(
                Component.translatable("lifexp.fishing.result.combo_acc",
                        serverResult.maxCombo(), String.format("%.2f", serverResult.rewardMultiplier()), pct),
                this.width / 2, cardY + 52, 0xFF55E2E9);

        String xpLine = "+" + serverResult.xpGained() + " XP"
                + (serverResult.xpLost() > 0 ? "  |  -" + serverResult.xpLost() + " XP" : "");
        g.centeredText(Component.literal(xpLine), this.width / 2, cardY + 70,
                serverResult.xpGained() >= serverResult.xpLost() ? 0xFF4ADE4A : 0xFFFF6666);

        if (serverResult.caughtSummary() != null && !serverResult.caughtSummary().isEmpty()) {
            Component catchText = serverResult.upgradedDrop()
                    ? Component.translatable("lifexp.fishing.result.caught_upgraded", serverResult.caughtSummary())
                    : Component.translatable("lifexp.fishing.result.caught", serverResult.caughtSummary());
            g.wordWrap(catchText, cardX + 14, cardY + 88, cardW - 28, 0xFFFFE57F);
        } else {
            g.centeredText(Component.translatable("lifexp.fishing.result.escaped"),
                    this.width / 2, cardY + 92, 0xFFFF7777);
        }
    }

    private static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static int mixHash(int x) {
        x ^= (x >>> 16);
        x *= 0x7FEB352D;
        x ^= (x >>> 15);
        x *= 0x846CA68B;
        x ^= (x >>> 16);
        return x;
    }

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
