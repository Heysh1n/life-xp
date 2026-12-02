package com.hs1n.lifeXp_challenge.fishing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Детерминированный генератор паттерна режима «osu! Circles» (только Hit Circles).
 * Работает идентично на сервере и клиенте по {@code seed} и {@link FishingPatternGenerator.PatternParams}.
 * Размещает круги в безопасной зоне экрана {@code [0.15, 0.85]} с контролем минимальной и
 * зависящей от BPM максимальной дистанции, и разбивает их на цветовые комбо-группы по 4–6 нот.
 */
public final class OsuPatternGenerator {

    private static final long OSU_SEED_SALT = 0x4F53555F_43495243L;

    public static final double MIN_COORD = 0.15;
    public static final double MAX_COORD = 0.85;
    public static final double MIN_DIST = 0.13;
    public static final double MAX_DIST_CAP = 0.38;
    public static final int MIN_SPACING_MS = 185;

    private static final int[] PENTATONIC_SCALE = {6, 8, 10, 13, 15, 18, 20, 22};

    /**
     * Один osu! Hit Circle.
     *
     * @param index       порядковый индекс круга (0..N-1)
     * @param hitTimeMs   точный момент клика (мс от старта паттерна)
     * @param normX       нормализованная координата X в [0.15, 0.85]
     * @param normY       нормализованная координата Y в [0.15, 0.85]
     * @param comboNumber номер внутри текущей комбо-группы (1, 2, 3, 4...)
     * @param comboGroup  индекс цветовой комбо-группы (0, 1, 2...)
     * @param pitchStep   полутон note block (0..24) для музыкального отклика
     */
    public record OsuCircle(
            int index,
            int hitTimeMs,
            double normX,
            double normY,
            int comboNumber,
            int comboGroup,
            int pitchStep
    ) {}

    public record GeneratedOsuPattern(
            long seed,
            FishingPatternGenerator.PatternParams params,
            List<OsuCircle> circles,
            List<FishingPatternGenerator.BeatMarker> beats,
            int lastHitTimeMs,
            int totalDurationMs,
            int tempoShiftTimeMs
    ) {}

    private record RawHit(int timeMs, double beatMs, int beatIndex) {}

    private OsuPatternGenerator() {}

    public static GeneratedOsuPattern generate(long seed, FishingPatternGenerator.PatternParams params) {
        Random rng = new Random(seed ^ OSU_SEED_SALT);

        double baseBpm = Math.max(40.0, Math.min(240.0, params.bpm()));
        int targetDurationMs = Math.max(8, Math.min(60, params.durationSec())) * 1000;
        double density = Math.max(0.2, Math.min(1.5, params.noteDensity()));
        double syncRatio = Math.max(0.0, Math.min(1.0, params.syncopationRatio()));
        double trapChance = Math.max(0.0, Math.min(0.6, params.trapPauseChance()));
        double tempoMult = Math.max(0.75, Math.min(1.5, params.tempoChangeMultiplier()));

        double endTime = Math.max(
                FishingPatternGenerator.LEAD_IN_MS + 3000.0,
                targetDurationMs - (double) FishingPatternGenerator.TAIL_MS
        );
        double activeSpanMs = endTime - FishingPatternGenerator.LEAD_IN_MS;

        int tempoShiftTimeMs = params.tempoChanges()
                ? FishingPatternGenerator.LEAD_IN_MS + (int) Math.round(activeSpanMs * 0.55)
                : -1;

        List<RawHit> rawHits = new ArrayList<>();
        List<FishingPatternGenerator.BeatMarker> beats = new ArrayList<>();

        double currentTime = FishingPatternGenerator.LEAD_IN_MS;
        int beatIndex = 0;
        int pauseBeatsRemaining = 0;
        int lastPlacedMs = -10000;

        double initialBeatMs = 60000.0 / baseBpm;
        int countdownBeat = (int) Math.round(FishingPatternGenerator.LEAD_IN_MS - initialBeatMs);
        if (countdownBeat >= 120) {
            beats.add(new FishingPatternGenerator.BeatMarker(countdownBeat, true));
        }

        while (currentTime < endTime) {
            boolean afterShift = tempoShiftTimeMs > 0 && currentTime >= tempoShiftTimeMs;
            double effectiveBpm = afterShift ? baseBpm * tempoMult : baseBpm;
            double beatMs = 60000.0 / effectiveBpm;

            boolean isDownbeat = (beatIndex % 4 == 0);
            int beatTimeInt = (int) Math.round(currentTime);
            beats.add(new FishingPatternGenerator.BeatMarker(beatTimeInt, isDownbeat));

            if (pauseBeatsRemaining > 0) {
                pauseBeatsRemaining--;
            } else {
                if (beatIndex >= 4 && isDownbeat && trapChance > 0.0 && rng.nextDouble() < trapChance) {
                    pauseBeatsRemaining = 1 + (rng.nextDouble() < 0.35 ? 1 : 0);
                } else {
                    // В osu! чуть мягче плотность, чтобы переходы курсором были комфортными
                    double osuDensity = density * 0.90;
                    double beatProb = isDownbeat ? Math.min(0.95, osuDensity + 0.18) : Math.min(0.92, osuDensity);
                    boolean placedOnBeat = false;
                    if (rng.nextDouble() < beatProb && (beatTimeInt - lastPlacedMs) >= MIN_SPACING_MS) {
                        rawHits.add(new RawHit(beatTimeInt, beatMs, beatIndex));
                        lastPlacedMs = beatTimeInt;
                        placedOnBeat = true;
                    }

                    double offBeatTime = currentTime + beatMs * 0.5;
                    int offBeatInt = (int) Math.round(offBeatTime);
                    if (offBeatTime < endTime - 160.0 && (offBeatInt - lastPlacedMs) >= MIN_SPACING_MS) {
                        double effectiveSyncProb = placedOnBeat
                                ? syncRatio * Math.min(0.85, osuDensity * 0.85)
                                : syncRatio * 1.05;
                        if (afterShift && params.tempoChanges()) {
                            effectiveSyncProb = Math.min(0.75, effectiveSyncProb * 1.10);
                        }
                        if (rng.nextDouble() < effectiveSyncProb) {
                            rawHits.add(new RawHit(offBeatInt, beatMs, beatIndex + 1));
                            lastPlacedMs = offBeatInt;
                        }
                    }
                }
            }

            currentTime += beatMs;
            beatIndex++;
        }

        // Гарантия минимума кругов
        if (rawHits.size() < 4) {
            rawHits.clear();
            int step = Math.max(420, (int) (activeSpanMs / 6.0));
            for (int i = 0; i < 6; i++) {
                int t = Math.min((int) endTime - 100, FishingPatternGenerator.LEAD_IN_MS + i * step);
                rawHits.add(new RawHit(t, initialBeatMs, i));
            }
        }

        // Размещаем круги в [MIN_COORD, MAX_COORD] и формируем комбо-группы (4–6 нот или после паузы)
        List<OsuCircle> circles = new ArrayList<>(rawHits.size());
        double curX = 0.32 + rng.nextDouble() * 0.36;
        double curY = 0.32 + rng.nextDouble() * 0.36;
        double prevX = -10.0;
        double prevY = -10.0;
        double flowAngle = rng.nextDouble() * Math.PI * 2.0;

        int comboGroup = 0;
        int comboNumber = 1;
        int targetGroupLen = 4 + rng.nextInt(3); // 4..6

        for (int i = 0; i < rawHits.size(); i++) {
            RawHit hit = rawHits.get(i);

            if (i > 0) {
                RawHit prevHit = rawHits.get(i - 1);
                int dtMs = Math.max(1, hit.timeMs() - prevHit.timeMs());
                boolean longPause = dtMs >= Math.max(950, (int) Math.round(prevHit.beatMs() * 1.75));

                if (comboNumber >= targetGroupLen || longPause) {
                    comboGroup++;
                    comboNumber = 1;
                    targetGroupLen = 4 + rng.nextInt(3);
                    flowAngle = rng.nextDouble() * Math.PI * 2.0;
                } else {
                    comboNumber++;
                }

                // Максимальная дистанция плавно уменьшается при коротком интервале dtMs (высокий BPM)
                double maxDist = clamp(0.17 + (dtMs / 1000.0) * 0.34, MIN_DIST + 0.04, MAX_DIST_CAP);
                double[] next = pickNextPosition(rng, curX, curY, prevX, prevY, flowAngle, maxDist, comboNumber == 1);
                prevX = curX;
                prevY = curY;
                curX = next[0];
                curY = next[1];
                flowAngle = Math.atan2(curY - prevY, curX - prevX);
            }

            int pitchIdx = Math.min(PENTATONIC_SCALE.length - 1, (comboNumber - 1 + (comboGroup % 3)) % PENTATONIC_SCALE.length);
            int pitchStep = PENTATONIC_SCALE[pitchIdx];
            circles.add(new OsuCircle(i, hit.timeMs(), curX, curY, comboNumber, comboGroup, pitchStep));
        }

        int lastHitTimeMs = circles.get(circles.size() - 1).hitTimeMs();
        int totalDurationMs = Math.max(targetDurationMs, lastHitTimeMs + FishingPatternGenerator.TAIL_MS);

        return new GeneratedOsuPattern(
                seed,
                params,
                Collections.unmodifiableList(circles),
                Collections.unmodifiableList(beats),
                lastHitTimeMs,
                totalDurationMs,
                tempoShiftTimeMs
        );
    }

    private static double[] pickNextPosition(
            Random rng,
            double curX,
            double curY,
            double prevX,
            double prevY,
            double flowAngle,
            double maxDist,
            boolean newComboGroup
    ) {
        double minD = MIN_DIST;
        double maxD = Math.max(minD + 0.03, maxDist);

        // Предпочитаем плавный поток внутри комбо-группы и свободный скачок в начале новой группы
        for (int attempt = 0; attempt < 28; attempt++) {
            double angle;
            if (attempt < 10 && !newComboGroup) {
                double spread = 0.65 + attempt * 0.14;
                angle = flowAngle + (rng.nextDouble() * 2.0 - 1.0) * spread;
            } else {
                angle = rng.nextDouble() * Math.PI * 2.0;
            }

            double dist = minD + rng.nextDouble() * (maxD - minD);
            double nx = curX + Math.cos(angle) * dist;
            double ny = curY + Math.sin(angle) * dist;

            if (nx < MIN_COORD || nx > MAX_COORD || ny < MIN_COORD || ny > MAX_COORD) {
                continue;
            }
            if (prevX >= 0.0 && distance(nx, ny, prevX, prevY) < minD * 0.85 && attempt < 18) {
                continue;
            }
            return new double[]{nx, ny};
        }

        // Гарантированный безопасный fallback в направлении центра рабочей зоны
        double toCenterAngle = Math.atan2(0.5 - curY, 0.5 - curX);
        double nx = clamp(curX + Math.cos(toCenterAngle) * minD, MIN_COORD, MAX_COORD);
        double ny = clamp(curY + Math.sin(toCenterAngle) * minD, MIN_COORD, MAX_COORD);
        return new double[]{nx, ny};
    }

    private static double distance(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
