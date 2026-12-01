package com.hs1n.lifeXp_challenge.fishing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Детерминированный генератор паттерна для режима «Дуэль-танец» (DUEL).
 * Всегда использует 4 направления (0=LEFT, 1=UP, 2=DOWN, 3=RIGHT), независимо от laneCount пианино.
 * Генерирует атаки (ATTACK) и ложные финты (FEINT) по сиду и параметрам тира.
 */
public final class DuelPatternGenerator {

    public static final int DIR_LEFT = 0;
    public static final int DIR_UP = 1;
    public static final int DIR_DOWN = 2;
    public static final int DIR_RIGHT = 3;
    public static final int DIRECTION_COUNT = 4;

    private static final long DUEL_SEED_SALT = 0x4455454C_53454544L;

    public enum DuelEventType {
        ATTACK,
        FEINT
    }

    public record DuelEvent(
            int index,
            int direction,
            int timeMs,
            DuelEventType type,
            boolean syncopated,
            int pitchStep
    ) {}

    public record GeneratedDuelPattern(
            long seed,
            FishingPatternGenerator.PatternParams params,
            double feintRatio,
            List<DuelEvent> events,
            List<FishingPatternGenerator.BeatMarker> beats,
            int attackCount,
            int feintCount,
            int lastEventTimeMs,
            int totalDurationMs,
            int tempoShiftTimeMs
    ) {}

    private static final int[] DUEL_SCALE = {8, 13, 10, 15, 18, 20};

    private DuelPatternGenerator() {}

    public static GeneratedDuelPattern generate(
            long seed,
            FishingPatternGenerator.PatternParams params,
            double rawFeintRatio
    ) {
        Random rng = new Random(seed ^ DUEL_SEED_SALT);

        double baseBpm = Math.max(40.0, Math.min(240.0, params.bpm()));
        int targetDurationMs = Math.max(8, Math.min(60, params.durationSec())) * 1000;
        double density = Math.max(0.2, Math.min(1.5, params.noteDensity()));
        double syncRatio = Math.max(0.0, Math.min(1.0, params.syncopationRatio()));
        double trapChance = Math.max(0.0, Math.min(0.6, params.trapPauseChance()));
        double tempoMult = Math.max(0.75, Math.min(1.5, params.tempoChangeMultiplier()));
        double feintRatio = Math.max(0.0, Math.min(0.65, rawFeintRatio));

        int leadIn = FishingPatternGenerator.LEAD_IN_MS;
        int tail = FishingPatternGenerator.TAIL_MS;
        double endTime = Math.max(leadIn + 3000.0, targetDurationMs - (double) tail);
        double activeSpanMs = endTime - leadIn;

        int tempoShiftTimeMs = params.tempoChanges()
                ? leadIn + (int) Math.round(activeSpanMs * 0.55)
                : -1;

        List<DuelEvent> events = new ArrayList<>();
        List<FishingPatternGenerator.BeatMarker> beats = new ArrayList<>();

        double currentTime = leadIn;
        int beatIndex = 0;
        int pauseBeatsRemaining = 0;
        int lastDir = rng.nextInt(DIRECTION_COUNT);
        int consecutiveFeints = 0;
        int eventIdx = 0;
        int attackCount = 0;
        int feintCount = 0;

        double initialBeatMs = 60000.0 / baseBpm;
        int countdownBeat = (int) Math.round(leadIn - initialBeatMs);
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
                    // В дуэли ритм чуть более акцентированный (комфортная плотность на 4 стороны)
                    double beatProb = isDownbeat
                            ? Math.min(0.95, density + 0.18)
                            : Math.min(0.90, density * 0.92);

                    boolean placedOnBeat = false;
                    if (rng.nextDouble() < beatProb) {
                        int dir = pickNextDirection(rng, lastDir);
                        lastDir = dir;

                        boolean makeFeint = (eventIdx >= 2)
                                && (consecutiveFeints < 2)
                                && (feintRatio > 0.0)
                                && (rng.nextDouble() < feintRatio);

                        DuelEventType type = makeFeint ? DuelEventType.FEINT : DuelEventType.ATTACK;
                        if (makeFeint) {
                            consecutiveFeints++;
                            feintCount++;
                        } else {
                            consecutiveFeints = 0;
                            attackCount++;
                        }
                        events.add(new DuelEvent(eventIdx++, dir, beatTimeInt, type, false, dirToPitch(dir, beatIndex)));
                        placedOnBeat = true;
                    }

                    // Синкопированная атака / финт между долями
                    double offBeatTime = currentTime + beatMs * 0.5;
                    if (offBeatTime < endTime - 160.0) {
                        double effectiveSync = placedOnBeat
                                ? syncRatio * Math.min(1.0, density) * 0.85
                                : syncRatio * 1.15;
                        if (afterShift && params.tempoChanges()) {
                            effectiveSync = Math.min(0.80, effectiveSync * 1.15);
                        }
                        if (rng.nextDouble() < effectiveSync) {
                            int dir = pickNextDirection(rng, lastDir);
                            lastDir = dir;

                            boolean makeFeint = (eventIdx >= 2)
                                    && (consecutiveFeints < 2)
                                    && (feintRatio > 0.0)
                                    && (rng.nextDouble() < feintRatio * 1.15);

                            DuelEventType type = makeFeint ? DuelEventType.FEINT : DuelEventType.ATTACK;
                            if (makeFeint) {
                                consecutiveFeints++;
                                feintCount++;
                            } else {
                                consecutiveFeints = 0;
                                attackCount++;
                            }
                            events.add(new DuelEvent(eventIdx++, dir, (int) Math.round(offBeatTime), type, true, dirToPitch(dir, beatIndex + 1)));
                        }
                    }
                }
            }

            currentTime += beatMs;
            beatIndex++;
        }

        // Гарантируем минимум 4 реальных атаки
        if (attackCount < 4) {
            events.clear();
            attackCount = 0;
            feintCount = 0;
            int step = Math.max(450, (int) (activeSpanMs / 6.0));
            for (int i = 0; i < 6; i++) {
                int dir = i % DIRECTION_COUNT;
                int t = Math.min((int) endTime - 100, leadIn + i * step);
                events.add(new DuelEvent(i, dir, t, DuelEventType.ATTACK, false, dirToPitch(dir, i)));
                attackCount++;
            }
        }

        int lastEventTimeMs = events.get(events.size() - 1).timeMs();
        int totalDurationMs = Math.max(targetDurationMs, lastEventTimeMs + tail);

        return new GeneratedDuelPattern(
                seed,
                params,
                feintRatio,
                Collections.unmodifiableList(events),
                Collections.unmodifiableList(beats),
                attackCount,
                feintCount,
                lastEventTimeMs,
                totalDurationMs,
                tempoShiftTimeMs
        );
    }

    private static int pickNextDirection(Random rng, int lastDir) {
        double roll = rng.nextDouble();
        if (roll < 0.78) {
            // Чаще меняем направление, чтобы дуэль ощущалась как динамичный танец
            int candidate = rng.nextInt(DIRECTION_COUNT);
            if (candidate == lastDir) {
                candidate = (lastDir + 1 + rng.nextInt(DIRECTION_COUNT - 1)) % DIRECTION_COUNT;
            }
            return candidate;
        }
        return lastDir;
    }

    private static int dirToPitch(int dir, int beatIndex) {
        int base = Math.max(0, Math.min(dir, 3));
        int shift = ((beatIndex / 4) % 2 == 1) ? 1 : 0;
        return DUEL_SCALE[Math.min(DUEL_SCALE.length - 1, base + shift)];
    }
}
