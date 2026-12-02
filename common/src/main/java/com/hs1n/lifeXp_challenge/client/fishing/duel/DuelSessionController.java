package com.hs1n.lifeXp_challenge.client.fishing.duel;

import com.hs1n.lifeXp_challenge.client.fishing.FishingSoundPlayer;
import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;

import java.util.ArrayList;
import java.util.List;

/**
 * Контроллер клиентского состояния сессии DUEL:
 * монотонное воспроизведение паттерна, метроном, звуковые сигналы, обработка нажатий направлений,
 * локальные счётчики предпросмотра и передача откликов в {@link DuelEffectsRenderer}.
 */
public final class DuelSessionController {

    private final FishingMinigamePayloads.StartFishingMinigamePayload startPayload;
    private final DuelPatternGenerator.GeneratedDuelPattern pattern;
    private final int countdownMs;
    private final DuelVisualConfigSnapshot visualCfg;
    private final DuelVisualSchedule.Schedule schedule;
    private final DuelEffectsRenderer effects;
    private final long startNanoTime;

    private final List<FishingMinigameValidator.NoteHitInput> recordedInputs = new ArrayList<>();
    private final boolean[] eventResolved;
    private final boolean[] eventBaited;
    private final boolean[] feintCuePlayed;
    private final boolean[] peakTickPlayed;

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

    public DuelSessionController(
            FishingMinigamePayloads.StartFishingMinigamePayload startPayload,
            DuelPatternGenerator.GeneratedDuelPattern pattern,
            int countdownMs,
            DuelVisualConfigSnapshot visualCfg,
            DuelVisualSchedule.Schedule schedule,
            DuelEffectsRenderer effects
    ) {
        this.startPayload = startPayload;
        this.pattern = pattern;
        this.countdownMs = countdownMs;
        this.visualCfg = visualCfg;
        this.schedule = schedule;
        this.effects = effects;
        int evCount = pattern.events().size();
        this.eventResolved = new boolean[evCount];
        this.eventBaited = new boolean[evCount];
        this.feintCuePlayed = new boolean[evCount];
        this.peakTickPlayed = new boolean[evCount];
        this.startNanoTime = System.nanoTime();
        if (this.countdownMs <= 0) {
            this.goCued = true;
        }
    }

    public int getTotalElapsedMs() {
        return (int) ((System.nanoTime() - startNanoTime) / 1_000_000L);
    }

    public List<FishingMinigameValidator.NoteHitInput> getRecordedInputs() {
        return recordedInputs;
    }

    public boolean[] getEventResolved() { return eventResolved; }
    public boolean[] getEventBaited() { return eventBaited; }
    public int getLastLungeDir() { return lastLungeDir; }
    public int getLastLungeUntilTotalMs() { return lastLungeUntilTotalMs; }

    /**
     * Обновляет воспроизведение паттерна. Возвращает {@code true}, если трек завершён
     * и пора отправлять результаты на сервер.
     */
    public boolean updatePlayback() {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        int visualTimeMs = patternElapsedMs + visualCfg.visualOffsetMs();

        if (patternElapsedMs < 0) {
            int secLeft = (int) Math.ceil((countdownMs - totalElapsedMs) / 1000.0);
            if (secLeft > 0 && secLeft != lastAnnouncedCountdownSec) {
                lastAnnouncedCountdownSec = secLeft;
                FishingSoundPlayer.playCountdownTick(false);
            }
            return false;
        }

        if (!goCued) {
            goCued = true;
            goBannerUntilTotalMs = totalElapsedMs + 550;
            FishingSoundPlayer.playCountdownTick(true);
        }

        List<FishingPatternGenerator.BeatMarker> beats = pattern.beats();
        while (nextBeatIndex < beats.size() && beats.get(nextBeatIndex).timeMs() <= patternElapsedMs) {
            FishingPatternGenerator.BeatMarker beat = beats.get(nextBeatIndex);
            FishingSoundPlayer.playMetronome(beat.downbeat());
            nextBeatIndex++;
        }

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

            if (!feintCuePlayed[i]
                    && ev.type() == DuelPatternGenerator.DuelEventType.FEINT
                    && patternElapsedMs >= starts[i]
                    && patternElapsedMs < ev.timeMs()) {
                feintCuePlayed[i] = true;
                FishingSoundPlayer.playDuelFeintCue();
            }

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
                    previewMisses++;
                    previewCombo = 0;
                    effects.triggerEdgeFeedback(ev.direction(), DuelEffectsRenderer.EdgeFeedback.MISS,
                            DuelPalette.MISS_FLASH_MS, visualTimeMs, i, events, eventResolved, starts);
                    showJudge("lifexp.fishing.judge.miss", 0xFFFF5555, totalElapsedMs);
                    FishingSoundPlayer.playMiss();
                }
            } else if (ev.timeMs() > patternElapsedMs + visualCfg.approachMs() + 400) {
                break;
            }
        }

        return patternElapsedMs >= pattern.totalDurationMs();
    }

    public void handleDirectionPress(int dir) {
        if (dir < 0 || dir >= DuelPalette.DIR_COUNT) return;

        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        if (patternElapsedMs < 0) return;

        // Валидация и отправка на сервер ВСЕГДА используют чистый patternElapsedMs (без visualOffsetMs!)
        recordedInputs.add(new FishingMinigameValidator.NoteHitInput(dir, patternElapsedMs));
        int visualTimeMs = patternElapsedMs + visualCfg.visualOffsetMs();

        double perfectWin = startPayload.perfectWindowMs();
        double goodWin = startPayload.goodWindowMs();
        List<DuelPatternGenerator.DuelEvent> events = pattern.events();
        int[] starts = schedule.approachStartMs();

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
                effects.triggerEdgeFeedback(dir, DuelEffectsRenderer.EdgeFeedback.FEINT_BAITED,
                        DuelPalette.BAITED_FLASH_MS, visualTimeMs, bestIdx, events, eventResolved, starts);
                showJudge("lifexp.fishing.judge.feint_baited", DuelPalette.COLOR_FEINT_MAIN, totalElapsedMs);
                FishingSoundPlayer.playDuelFeintBaited();
            } else {
                boolean isPerfect = bestDelta <= perfectWin;
                if (isPerfect) {
                    previewPerfects++;
                    effects.triggerEdgeFeedback(dir, DuelEffectsRenderer.EdgeFeedback.PERFECT,
                            DuelPalette.PERFECT_FLASH_MS, visualTimeMs, bestIdx, events, eventResolved, starts);
                    effects.triggerPerfectSparks(dir, visualTimeMs, (bestIdx + 1) * 7919 + dir * 131 + patternElapsedMs);
                    showJudge("lifexp.fishing.judge.perfect", 0xFFFFD700, totalElapsedMs);
                } else {
                    previewGoods++;
                    effects.triggerEdgeFeedback(dir, DuelEffectsRenderer.EdgeFeedback.GOOD,
                            DuelPalette.GOOD_FLASH_MS, visualTimeMs, bestIdx, events, eventResolved, starts);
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
            effects.triggerEdgeFeedback(dir, DuelEffectsRenderer.EdgeFeedback.MISS,
                    DuelPalette.MISS_FLASH_MS, visualTimeMs, -1, events, eventResolved, starts);
            showJudge("lifexp.fishing.judge.miss", 0xFFFF5555, totalElapsedMs);
            FishingSoundPlayer.playMiss();
        }
    }

    public DuelHudRenderer.HudSnapshot buildHudSnapshot(
            int totalElapsedMs, int patternElapsedMs, int visualTimeMs,
            boolean inCountdown, boolean awaitingResult
    ) {
        return new DuelHudRenderer.HudSnapshot(
                totalElapsedMs, patternElapsedMs, visualTimeMs, countdownMs, pattern.totalDurationMs(),
                inCountdown, awaitingResult, pattern.attackCount(),
                previewCombo, previewMaxCombo, previewPerfects, previewGoods, previewMisses + previewExtraMisses,
                goBannerUntilTotalMs, tempoBannerUntilTotalMs, lastJudgeKey, lastJudgeColor, lastJudgeUntilTotalMs);
    }

    private void showJudge(String translationKey, int color, int totalElapsedMs) {
        this.lastJudgeKey = translationKey;
        this.lastJudgeColor = color;
        this.lastJudgeUntilTotalMs = totalElapsedMs + 550;
    }
}
