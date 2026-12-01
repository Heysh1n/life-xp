package com.hs1n.lifeXp_challenge.fishing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Детерминированный генератор ритм-паттерна по сиду.
 * Одинаково работает на сервере и клиенте: гарантирует точное совпадение нот и таймингов.
 *
 * Вступление (LEAD_IN_MS) и хвост (TAIL_MS) вложены внутрь durationSec * 1000,
 * поэтому реальная длительность паттерна совпадает с настроенным durationSec (8–60 с).
 */
public final class FishingPatternGenerator {

    /** Время на долет первых нот до линии попадания после старта паттерна (мс). */
    public static final int LEAD_IN_MS = 1000;
    /** Хвост после последней ноты для окна Good и фидбека (мс). */
    public static final int TAIL_MS = 600;

    /**
     * Неизменяемые параметры генерации паттерна (передаются по сети клиенту).
     */
    public record PatternParams(
            double bpm,
            int durationSec,
            double noteDensity,
            double syncopationRatio,
            boolean tempoChanges,
            double tempoChangeMultiplier,
            double trapPauseChance,
            int laneCount,
            int activeLanes
    ) {}

    /**
     * Одна ритм-нота на дорожке.
     */
    public record RhythmNote(
            int index,
            int lane,
            int timeMs,
            boolean syncopated,
            int pitchStep
    ) {}

    /**
     * Удар метронома.
     */
    public record BeatMarker(
            int timeMs,
            boolean downbeat
    ) {}

    /**
     * Полностью сгенерированный трек.
     */
    public record GeneratedPattern(
            long seed,
            PatternParams params,
            List<RhythmNote> notes,
            List<BeatMarker> beats,
            int lastNoteTimeMs,
            int totalDurationMs,
            int tempoShiftTimeMs
    ) {}

    private FishingPatternGenerator() {}

    public static GeneratedPattern generate(long seed, PatternParams params) {
        Random rng = new Random(seed);

        int laneCount = Math.max(2, Math.min(6, params.laneCount()));
        int activeLanes = Math.max(1, Math.min(laneCount, params.activeLanes()));
        double baseBpm = Math.max(40.0, Math.min(240.0, params.bpm()));
        int targetDurationMs = Math.max(8, Math.min(60, params.durationSec())) * 1000;
        double density = Math.max(0.2, Math.min(1.5, params.noteDensity()));
        double syncRatio = Math.max(0.0, Math.min(1.0, params.syncopationRatio()));
        double trapChance = Math.max(0.0, Math.min(0.6, params.trapPauseChance()));
        double tempoMult = Math.max(0.75, Math.min(1.5, params.tempoChangeMultiplier()));

        // Выбираем подмножество активных дорожек по центру (если activeLanes < laneCount)
        int laneOffset = (laneCount - activeLanes) / 2;

        // Ноты размещаются строго в [LEAD_IN_MS, endTime), чтобы полная длина трека совпадала с targetDurationMs
        double endTime = Math.max(LEAD_IN_MS + 3000.0, targetDurationMs - (double) TAIL_MS);
        double activeSpanMs = endTime - LEAD_IN_MS;

        // Время смены темпа (примерно 55% активной части трека), если включено
        int tempoShiftTimeMs = params.tempoChanges()
                ? LEAD_IN_MS + (int) Math.round(activeSpanMs * 0.55)
                : -1;

        List<RhythmNote> notes = new ArrayList<>();
        List<BeatMarker> beats = new ArrayList<>();

        double currentTime = LEAD_IN_MS;
        int beatIndex = 0;
        int pauseBeatsRemaining = 0;
        int lastLane = laneOffset + rng.nextInt(activeLanes);
        int direction = rng.nextBoolean() ? 1 : -1;
        int noteIdx = 0;

        // Предварительный удар метронома во время вступления
        double initialBeatMs = 60000.0 / baseBpm;
        int countdownBeat = (int) Math.round(LEAD_IN_MS - initialBeatMs);
        if (countdownBeat >= 120) {
            beats.add(new BeatMarker(countdownBeat, true));
        }

        while (currentTime < endTime) {
            boolean afterShift = tempoShiftTimeMs > 0 && currentTime >= tempoShiftTimeMs;
            double effectiveBpm = afterShift ? baseBpm * tempoMult : baseBpm;
            double beatMs = 60000.0 / effectiveBpm;

            boolean isDownbeat = (beatIndex % 4 == 0);
            int beatTimeInt = (int) Math.round(currentTime);
            beats.add(new BeatMarker(beatTimeInt, isDownbeat));

            if (pauseBeatsRemaining > 0) {
                pauseBeatsRemaining--;
            } else {
                // Пауза-ловушка на сильной доле (но не на самом первом такте)
                if (beatIndex >= 4 && isDownbeat && trapChance > 0.0 && rng.nextDouble() < trapChance) {
                    pauseBeatsRemaining = 1 + (rng.nextDouble() < 0.35 ? 1 : 0);
                } else {
                    // Основная нота на доле (сильные доли почти всегда заполнены для ощущения ритма)
                    double beatProb = isDownbeat ? Math.min(0.95, density + 0.20) : Math.min(0.95, density);
                    boolean placedOnBeat = false;
                    if (rng.nextDouble() < beatProb) {
                        int lane = pickNextLane(rng, lastLane, direction, laneOffset, activeLanes);
                        if (lane == lastLane) {
                            direction = -direction;
                        }
                        lastLane = lane;
                        int pitchStep = laneToPitchStep(lane, laneCount, beatIndex);
                        notes.add(new RhythmNote(noteIdx++, lane, beatTimeInt, false, pitchStep));
                        placedOnBeat = true;
                    }

                    // Синкопа / восьмая нота между долями
                    double offBeatTime = currentTime + beatMs * 0.5;
                    if (offBeatTime < endTime - 150.0) {
                        double effectiveSyncProb = placedOnBeat
                                ? syncRatio * Math.min(1.0, density)
                                : syncRatio * 1.25;
                        if (afterShift && params.tempoChanges()) {
                            effectiveSyncProb = Math.min(0.85, effectiveSyncProb * 1.15);
                        }
                        if (rng.nextDouble() < effectiveSyncProb) {
                            int lane = pickNextLane(rng, lastLane, direction, laneOffset, activeLanes);
                            lastLane = lane;
                            int pitchStep = laneToPitchStep(lane, laneCount, beatIndex + 1);
                            notes.add(new RhythmNote(noteIdx++, lane, (int) Math.round(offBeatTime), true, pitchStep));
                        }
                    }
                }
            }

            currentTime += beatMs;
            beatIndex++;
        }

        // Гарантия минимума нот (на случай экстремальных настроек конфига)
        if (notes.size() < 4) {
            notes.clear();
            int step = Math.max(400, (int) (activeSpanMs / 6.0));
            for (int i = 0; i < 6; i++) {
                int lane = laneOffset + (i % activeLanes);
                int t = Math.min((int) endTime - 100, LEAD_IN_MS + i * step);
                notes.add(new RhythmNote(i, lane, t, false, laneToPitchStep(lane, laneCount, i)));
            }
        }

        int lastNoteTimeMs = notes.get(notes.size() - 1).timeMs();
        int totalDurationMs = Math.max(targetDurationMs, lastNoteTimeMs + TAIL_MS);

        return new GeneratedPattern(
                seed,
                params,
                Collections.unmodifiableList(notes),
                Collections.unmodifiableList(beats),
                lastNoteTimeMs,
                totalDurationMs,
                tempoShiftTimeMs
        );
    }

    private static int pickNextLane(Random rng, int lastLane, int direction, int offset, int activeLanes) {
        if (activeLanes <= 1) return offset;
        double roll = rng.nextDouble();
        if (roll < 0.52) {
            int candidate = lastLane + direction;
            if (candidate < offset || candidate >= offset + activeLanes) {
                candidate = lastLane - direction;
            }
            return Math.max(offset, Math.min(offset + activeLanes - 1, candidate));
        } else if (roll < 0.85) {
            int candidate = offset + rng.nextInt(activeLanes);
            if (candidate == lastLane) {
                candidate = offset + ((lastLane - offset + 1 + rng.nextInt(activeLanes - 1)) % activeLanes);
            }
            return candidate;
        } else {
            return lastLane;
        }
    }

    /** Пентатоническая шкала (полутоны note block от 0 до 24), чтобы любая комбинация звучала приятно. */
    private static final int[] PENTATONIC_SCALE = {6, 8, 10, 13, 15, 18, 20, 22};

    private static int laneToPitchStep(int lane, int laneCount, int beatIndex) {
        int baseIdx = Math.max(0, Math.min(lane, PENTATONIC_SCALE.length - 1));
        int phraseShift = ((beatIndex / 4) % 2 == 1) && (baseIdx + 2 < PENTATONIC_SCALE.length) ? 1 : 0;
        return PENTATONIC_SCALE[Math.min(PENTATONIC_SCALE.length - 1, baseIdx + phraseShift)];
    }

    /** Перевод полутонов note block (0..24) в pitch для SoundInstance / Level.playSound. */
    public static float notePitch(int semitone) {
        int clamped = Math.max(0, Math.min(24, semitone));
        return (float) Math.pow(2.0, (clamped - 12.0) / 12.0);
    }
}
