package com.hs1n.lifeXp_challenge.client.fishing.osu;

import com.hs1n.lifeXp_challenge.client.fishing.FishingSoundPlayer;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import com.hs1n.lifeXp_challenge.fishing.OsuPatternGenerator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Клиентский контроллер сессии «osu! Circles»:
 * монотонное воспроизведение паттерна, проверка просроченных кругов,
 * гибридная обработка кликов мыши/клавиатуры по активному кругу под курсором
 * и управление всплывающими индикаторами попадания.
 */
public final class OsuSessionController {

    public record HitPopup(int x, int y, String judgeKey, int color, int createdTotalMs) {}
    public record RingBurst(int x, int y, int color, int createdTotalMs) {}

    private final FishingMinigamePayloads.StartFishingMinigamePayload startPayload;
    private final OsuPatternGenerator.GeneratedOsuPattern pattern;
    private final int countdownMs;
    private final OsuVisualConfigSnapshot visualCfg;
    private final long startNanoTime;

    private final List<FishingMinigameValidator.NoteHitInput> recordedInputs = new ArrayList<>();
    private final boolean[] circleResolved;
    private final List<HitPopup> popups = new ArrayList<>();
    private final List<RingBurst> bursts = new ArrayList<>();

    private int lastAnnouncedCountdownSec = -1;
    private boolean goCued = false;
    private int goBannerUntilTotalMs = -1;

    private int nextBeatIndex = 0;
    private boolean tempoShiftCued = false;
    private int tempoBannerUntilTotalMs = -1;
    private int lastTriggerPatternMs = Integer.MIN_VALUE / 2;

    private int previewCombo = 0;
    private int previewMaxCombo = 0;
    private int previewPerfects = 0;
    private int previewGoods = 0;
    private int previewMisses = 0;
    private int previewStrayMisses = 0;
    private boolean finished = false;

    public OsuSessionController(
            FishingMinigamePayloads.StartFishingMinigamePayload startPayload,
            OsuPatternGenerator.GeneratedOsuPattern pattern,
            int countdownMs,
            OsuVisualConfigSnapshot visualCfg
    ) {
        this.startPayload = startPayload;
        this.pattern = pattern;
        this.countdownMs = countdownMs;
        this.visualCfg = visualCfg;
        this.circleResolved = new boolean[pattern.circles().size()];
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

    public boolean[] getCircleResolved() { return circleResolved; }
    public List<HitPopup> getPopups() { return popups; }
    public List<RingBurst> getBursts() { return bursts; }

    public int getGoBannerUntilTotalMs() { return goBannerUntilTotalMs; }
    public int getTempoBannerUntilTotalMs() { return tempoBannerUntilTotalMs; }
    public int getPreviewCombo() { return previewCombo; }
    public int getPreviewMaxCombo() { return previewMaxCombo; }
    public int getPreviewPerfects() { return previewPerfects; }
    public int getPreviewGoods() { return previewGoods; }
    public int getTotalMisses() { return previewMisses + previewStrayMisses; }
    public boolean isFinished() { return finished; }

    public double getLiveAccuracyPct() {
        int resolvedCount = previewPerfects + previewGoods + previewMisses;
        if (resolvedCount <= 0) return 100.0;
        double weighted = previewPerfects + previewGoods * 0.80 - previewStrayMisses * 0.25;
        return Math.max(0.0, Math.min(100.0, (weighted / resolvedCount) * 100.0));
    }

    /** Переводит нормализованную координату X [0.15, 0.85] в экранный пиксель. */
    public static int toScreenX(double normX, int screenW, int radius) {
        int raw = (int) Math.round(normX * screenW);
        int margin = radius + 10;
        return Math.max(margin, Math.min(screenW - margin, raw));
    }

    /** Переводит нормализованную координату Y [0.15, 0.85] в экранный пиксель ниже верхнего HUD. */
    public static int toScreenY(double normY, int screenH, int radius) {
        int hudSafeTop = Math.min(44, Math.max(24, screenH / 6));
        int bottomMargin = 18;
        int minY = hudSafeTop + radius + 6;
        int maxY = Math.max(minY, screenH - bottomMargin - radius);
        double t = (normY - OsuPatternGenerator.MIN_COORD)
                / (OsuPatternGenerator.MAX_COORD - OsuPatternGenerator.MIN_COORD);
        t = Math.max(0.0, Math.min(1.0, t));
        return minY + (int) Math.round(t * (maxY - minY));
    }

    /**
     * Обновляет воспроизведение паттерна. Возвращает {@code true}, когда трек завершён.
     */
    public boolean updatePlayback(int screenW, int screenH) {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;

        pruneExpiredEffects(totalElapsedMs);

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

        List<OsuPatternGenerator.OsuCircle> circles = pattern.circles();
        double goodWin = startPayload.goodWindowMs();
        int radius = visualCfg.circleRadiusPx();

        for (int i = 0; i < circles.size(); i++) {
            if (circleResolved[i]) continue;
            OsuPatternGenerator.OsuCircle circle = circles.get(i);
            if (patternElapsedMs - circle.hitTimeMs() > goodWin) {
                circleResolved[i] = true;
                previewMisses++;
                previewCombo = 0;
                int cx = toScreenX(circle.normX(), screenW, radius);
                int cy = toScreenY(circle.normY(), screenH, radius);
                popups.add(new HitPopup(cx, cy, "lifexp.fishing.judge.miss", OsuPalette.COLOR_MISS, totalElapsedMs));
                FishingSoundPlayer.playMiss();
            } else if (circle.hitTimeMs() > patternElapsedMs + goodWin) {
                break;
            }
        }

        if (patternElapsedMs >= pattern.totalDurationMs()) {
            finished = true;
            return true;
        }
        return false;
    }

    /**
     * Обрабатывает клик ЛКМ/ПКМ или нажатие клавиши (Z/X/D/F) в координатах курсора.
     * Пустые клики мимо всех видимых кругов игнорируются, чтобы не забивать MAX_ENCODED_INPUTS.
     */
    public void handleTriggerAt(double mouseX, double mouseY, int screenW, int screenH) {
        int totalElapsedMs = getTotalElapsedMs();
        int patternElapsedMs = totalElapsedMs - countdownMs;
        if (patternElapsedMs < 0) return;

        // Анти-дребезг при одновременном нажатии мыши и клавиши
        if (patternElapsedMs - lastTriggerPatternMs < 25) {
            return;
        }

        int radius = visualCfg.circleRadiusPx();
        double radiusSq = (double) radius * radius;
        int approachMs = visualCfg.approachMs();
        double goodWin = startPayload.goodWindowMs();
        double perfectWin = startPayload.perfectWindowMs();

        List<OsuPatternGenerator.OsuCircle> circles = pattern.circles();
        OsuPatternGenerator.OsuCircle target = null;
        int targetCx = 0;
        int targetCy = 0;

        // Ищем самый ранний (ближайший по времени) видимый неразрешённый круг под курсором
        for (int i = 0; i < circles.size(); i++) {
            if (circleResolved[i]) continue;
            OsuPatternGenerator.OsuCircle c = circles.get(i);
            int timeUntil = c.hitTimeMs() - patternElapsedMs;
            if (timeUntil > approachMs) break;
            if (timeUntil < -(int) Math.ceil(goodWin)) continue;

            int cx = toScreenX(c.normX(), screenW, radius);
            int cy = toScreenY(c.normY(), screenH, radius);
            double dx = mouseX - cx;
            double dy = mouseY - cy;
            if (dx * dx + dy * dy <= radiusSq) {
                target = c;
                targetCx = cx;
                targetCy = cy;
                break;
            }
        }

        // Пустой клик в пустоту — не спамим в recordedInputs
        if (target == null) {
            return;
        }

        lastTriggerPatternMs = patternElapsedMs;
        recordedInputs.add(new FishingMinigameValidator.NoteHitInput(target.index(), patternElapsedMs));

        double delta = Math.abs(patternElapsedMs - target.hitTimeMs());
        if (delta <= goodWin) {
            circleResolved[target.index()] = true;
            boolean isPerfect = delta <= perfectWin;
            if (isPerfect) {
                previewPerfects++;
                popups.add(new HitPopup(targetCx, targetCy, "lifexp.fishing.judge.perfect", OsuPalette.COLOR_PERFECT, totalElapsedMs));
                bursts.add(new RingBurst(targetCx, targetCy, OsuPalette.COLOR_PERFECT, totalElapsedMs));
            } else {
                previewGoods++;
                popups.add(new HitPopup(targetCx, targetCy, "lifexp.fishing.judge.good", OsuPalette.COLOR_GOOD, totalElapsedMs));
                bursts.add(new RingBurst(targetCx, targetCy, OsuPalette.COLOR_GOOD, totalElapsedMs));
            }
            previewCombo++;
            if (previewCombo > previewMaxCombo) {
                previewMaxCombo = previewCombo;
            }
            FishingSoundPlayer.playNoteHit(startPayload.timbreName(), target.pitchStep(), isPerfect);
        } else {
            // Клик по кругу вне окна goodWindowMs -> промах (MISS)
            previewStrayMisses++;
            previewCombo = 0;
            popups.add(new HitPopup(targetCx, targetCy, "lifexp.fishing.judge.miss", OsuPalette.COLOR_MISS, totalElapsedMs));
            FishingSoundPlayer.playMiss();
        }
    }

    private void pruneExpiredEffects(int totalElapsedMs) {
        Iterator<HitPopup> itP = popups.iterator();
        while (itP.hasNext()) {
            if (totalElapsedMs - itP.next().createdTotalMs() > OsuPalette.POPUP_DURATION_MS) {
                itP.remove();
            }
        }
        Iterator<RingBurst> itB = bursts.iterator();
        while (itB.hasNext()) {
            if (totalElapsedMs - itB.next().createdTotalMs() > OsuPalette.BURST_DURATION_MS) {
                itB.remove();
            }
        }
    }
}
