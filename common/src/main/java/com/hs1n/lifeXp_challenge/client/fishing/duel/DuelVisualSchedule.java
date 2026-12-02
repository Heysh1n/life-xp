package com.hs1n.lifeXp_challenge.client.fishing.duel;

import com.hs1n.lifeXp_challenge.fishing.DuelPatternGenerator;

import java.util.Arrays;
import java.util.List;

/**
 * Предвычисление расписания нарастания событий на 4 краях экрана (с гарантированным зазором
 * между повторами на одной стороне и подсчётом серий 2+) и выбор активного события на кадре.
 */
public final class DuelVisualSchedule {

    public record Schedule(int[] approachStartMs, int[] streakRemaining, boolean[] partOfStreak) {
    }

    public static final class ActiveBandsState {
        public final int[] eventIdx = new int[DuelPalette.DIR_COUNT];
        public final float[] intensity = new float[DuelPalette.DIR_COUNT];
        public final boolean[] isFeint = new boolean[DuelPalette.DIR_COUNT];
        public final float[] sweepU = new float[DuelPalette.DIR_COUNT];
        public final boolean[] inHitWindow = new boolean[DuelPalette.DIR_COUNT];
        public final boolean[] inPerfectWindow = new boolean[DuelPalette.DIR_COUNT];
        public final int[] streakRem = new int[DuelPalette.DIR_COUNT];
        public final boolean[] showStreak = new boolean[DuelPalette.DIR_COUNT];

        public ActiveBandsState() {
            Arrays.fill(eventIdx, -1);
            Arrays.fill(sweepU, -1.0f);
        }
    }

    private DuelVisualSchedule() {}

    /**
     * Вычисляет approachStartMs с гарантированным зазором между повторными событиями на одной стороне
     * и счётчик оставшихся ударов в сериях из 2+ подряд идущих ATTACK на одной стороне.
     */
    public static Schedule compute(List<DuelPatternGenerator.DuelEvent> events, int approachMs, int minGapMs) {
        int n = events.size();
        int[] starts = new int[n];
        int[] streakRem = new int[n];
        boolean[] inStreak = new boolean[n];

        int clampedApproach = Math.max(200, approachMs);
        int clampedGap = Math.max(40, minGapMs);

        int[] prevTimeOnDir = new int[DuelPalette.DIR_COUNT];
        Arrays.fill(prevTimeOnDir, Integer.MIN_VALUE);

        for (int i = 0; i < n; i++) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            int dir = Math.max(0, Math.min(DuelPalette.DIR_COUNT - 1, ev.direction()));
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
        int[] activeRunRem = new int[DuelPalette.DIR_COUNT];
        for (int i = 0; i < n; i++) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            if (ev.type() != DuelPatternGenerator.DuelEventType.ATTACK) continue;
            int dir = Math.max(0, Math.min(DuelPalette.DIR_COUNT - 1, ev.direction()));
            if (streakRem[i] >= 2) {
                inStreak[i] = true;
                activeRunRem[dir] = streakRem[i] - 1;
            } else if (activeRunRem[dir] > 0) {
                inStreak[i] = true;
                activeRunRem[dir] = 0;
            }
        }

        return new Schedule(starts, streakRem, inStreak);
    }

    /**
     * Находит активное событие для каждой из 4 сторон независимо (одновременные события на 2+ сторонах
     * работают полностью параллельно без взаимных помех).
     */
    public static ActiveBandsState computeActiveBands(
            List<DuelPatternGenerator.DuelEvent> events,
            Schedule schedule,
            boolean[] eventResolved,
            boolean[] eventBaited,
            int totalElapsedMs,
            int visualTimeMs,
            boolean inCountdown,
            double goodWin,
            double perfectWin
    ) {
        ActiveBandsState out = new ActiveBandsState();
        if (inCountdown) {
            float breath = 0.14f + 0.08f * (float) (0.5 + 0.5 * Math.sin(totalElapsedMs * 0.006));
            Arrays.fill(out.intensity, breath);
            return out;
        }

        int[] starts = schedule.approachStartMs();
        int[] streakRem = schedule.streakRemaining();
        boolean[] partOfStreak = schedule.partOfStreak();

        for (int i = 0; i < events.size(); i++) {
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            int dir = ev.direction();
            if (dir < 0 || dir >= DuelPalette.DIR_COUNT) continue;

            int start = starts[i];
            int tHit = ev.timeMs();

            if (!eventResolved[i]) {
                int lateLimit = (ev.type() == DuelPatternGenerator.DuelEventType.FEINT)
                        ? DuelPalette.FEINT_FADE_MS
                        : (int) Math.ceil(goodWin);
                if (visualTimeMs >= start && visualTimeMs <= tHit + lateLimit) {
                    if (out.eventIdx[dir] < 0) {
                        out.eventIdx[dir] = i;
                        boolean isFeint = (ev.type() == DuelPatternGenerator.DuelEventType.FEINT);
                        out.isFeint[dir] = isFeint;

                        if (visualTimeMs <= tHit) {
                            int span = Math.max(1, tHit - start);
                            float u = DuelPalette.clamp01((float) (visualTimeMs - start) / (float) span);
                            out.intensity[dir] = 0.14f * u + 0.86f * u * u * u;
                            out.sweepU[dir] = u;
                        } else if (isFeint) {
                            float fade = 1.0f - DuelPalette.clamp01((float) (visualTimeMs - tHit) / (float) DuelPalette.FEINT_FADE_MS);
                            out.intensity[dir] = 0.72f * fade;
                            out.sweepU[dir] = -1.0f;
                        } else {
                            float lateFrac = DuelPalette.clamp01((float) (visualTimeMs - tHit) / Math.max(1.0f, (float) goodWin));
                            out.intensity[dir] = 1.0f - 0.45f * lateFrac;
                            out.sweepU[dir] = 1.0f;
                        }

                        if (!isFeint) {
                            int absDt = Math.abs(visualTimeMs - tHit);
                            out.inHitWindow[dir] = absDt <= goodWin;
                            out.inPerfectWindow[dir] = absDt <= perfectWin;
                            out.streakRem[dir] = streakRem[i];
                            out.showStreak[dir] = partOfStreak[i] && streakRem[i] >= 1;
                        }
                    }
                }
            } else if (ev.type() == DuelPatternGenerator.DuelEventType.FEINT && !eventBaited[i]) {
                if (visualTimeMs > tHit && visualTimeMs <= tHit + DuelPalette.FEINT_FADE_MS && out.eventIdx[dir] < 0) {
                    out.eventIdx[dir] = i;
                    out.isFeint[dir] = true;
                    float fade = 1.0f - DuelPalette.clamp01((float) (visualTimeMs - tHit) / (float) DuelPalette.FEINT_FADE_MS);
                    out.intensity[dir] = 0.72f * fade;
                }
            }
        }
        return out;
    }
}
