package com.hs1n.lifeXp_challenge.fishing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Авторитетный серверный валидатор и калькулятор результатов ритм-мини-игры.
 * Сопоставляет присланные клиентом нажатия с пересчитанным на сервере паттерном.
 */
public final class FishingMinigameValidator {

    public enum HitGrade {
        PERFECT,
        GOOD,
        MISS
    }

    public enum FishingOutcome {
        FAIL,
        SUCCESS,
        PERFECT;

        public static FishingOutcome fromOrdinal(int ordinal) {
            FishingOutcome[] vals = values();
            if (ordinal < 0 || ordinal >= vals.length) return FAIL;
            return vals[ordinal];
        }
    }

    /** Одно нажатие игрока (дорожка + время в мс от старта мини-игры). */
    public record NoteHitInput(int lane, int timeMs) {}

    /** Параметры оценки (снапшот конфига на момент старта сессии). */
    public record ValidationConfig(
            double perfectWindowMs,
            double goodWindowMs,
            double comboMultiplierStep,
            double maxRewardMultiplier,
            double successAccuracyThreshold,
            double perfectAccuracyThreshold,
            double perfectComboRatioThreshold,
            int xpLossPerMiss,
            int baseCatchXp,
            int perfectBonusXp,
            int minPressIntervalMs
    ) {}

    /** Итог авторитетной валидации на сервере. */
    public record ValidationResult(
            FishingOutcome outcome,
            int totalNotes,
            int perfectCount,
            int goodCount,
            int missCount,
            int strayMissCount,
            int maxCombo,
            double accuracy,
            double rewardMultiplier,
            int xpGained,
            int xpLost
    ) {}

    private record TimelineEvent(int timeMs, HitGrade grade) {}

    private FishingMinigameValidator() {}

    public static ValidationResult evaluate(
            FishingPatternGenerator.GeneratedPattern pattern,
            List<NoteHitInput> rawInputs,
            ValidationConfig cfg
    ) {
        List<FishingPatternGenerator.RhythmNote> notes = pattern.notes();
        int totalNotes = notes.size();
        int laneCount = pattern.params().laneCount();
        int maxValidTime = pattern.totalDurationMs() + (int) Math.ceil(cfg.goodWindowMs()) + 250;

        // 1. Очистка, ограничение размера и сортировка входных нажатий
        int maxInputs = Math.max(totalNotes * 3, 256);
        List<NoteHitInput> sanitized = new ArrayList<>();
        if (rawInputs != null) {
            int limit = Math.min(rawInputs.size(), maxInputs);
            for (int i = 0; i < limit; i++) {
                NoteHitInput in = rawInputs.get(i);
                if (in == null) continue;
                if (in.lane() < 0 || in.lane() >= laneCount) continue;
                if (in.timeMs() < 0 || in.timeMs() > maxValidTime) continue;
                sanitized.add(in);
            }
        }
        sanitized.sort(Comparator.comparingInt(NoteHitInput::timeMs));

        // 2. Проверка реалистичности частоты нажатий по каждой дорожке
        int[] lastPressTimeByLane = new int[laneCount];
        for (int i = 0; i < laneCount; i++) {
            lastPressTimeByLane[i] = Integer.MIN_VALUE / 2;
        }

        boolean[] noteConsumed = new boolean[totalNotes];
        List<TimelineEvent> events = new ArrayList<>(totalNotes + sanitized.size());

        int perfectCount = 0;
        int goodCount = 0;
        int strayMissCount = 0;

        for (NoteHitInput input : sanitized) {
            int lane = input.lane();
            int timeMs = input.timeMs();

            // Анти-спам / макро-фильтр: игнорируем физически нереалистичные повторы на одной дорожке
            if (timeMs - lastPressTimeByLane[lane] < cfg.minPressIntervalMs()) {
                continue;
            }
            lastPressTimeByLane[lane] = timeMs;

            // Ищем самую раннюю незасчитанную ноту на этой же дорожке в окне goodWindowMs
            int bestIdx = -1;
            double bestAbsDelta = Double.MAX_VALUE;
            for (int i = 0; i < totalNotes; i++) {
                if (noteConsumed[i]) continue;
                FishingPatternGenerator.RhythmNote note = notes.get(i);
                if (note.lane() != lane) continue;

                double delta = Math.abs(timeMs - note.timeMs());
                if (delta <= cfg.goodWindowMs() && delta < bestAbsDelta) {
                    bestAbsDelta = delta;
                    bestIdx = i;
                }
                // Ноты отсортированы по возрастанию времени: дальше проверять смысла нет
                if (note.timeMs() - timeMs > cfg.goodWindowMs()) {
                    break;
                }
            }

            if (bestIdx >= 0) {
                noteConsumed[bestIdx] = true;
                HitGrade grade = bestAbsDelta <= cfg.perfectWindowMs() ? HitGrade.PERFECT : HitGrade.GOOD;
                if (grade == HitGrade.PERFECT) {
                    perfectCount++;
                } else {
                    goodCount++;
                }
                events.add(new TimelineEvent(notes.get(bestIdx).timeMs(), grade));
            } else {
                // Лишнее нажатие мимо всех нот — засчитываем как промах
                strayMissCount++;
                events.add(new TimelineEvent(timeMs, HitGrade.MISS));
            }
        }

        // 3. Ненажатые ноты -> Miss
        int unhitMissCount = 0;
        for (int i = 0; i < totalNotes; i++) {
            if (!noteConsumed[i]) {
                unhitMissCount++;
                events.add(new TimelineEvent(notes.get(i).timeMs(), HitGrade.MISS));
            }
        }

        // 4. Хронологический расчёт комбо
        events.sort(Comparator.comparingInt(TimelineEvent::timeMs));
        int combo = 0;
        int maxCombo = 0;
        for (TimelineEvent ev : events) {
            if (ev.grade() == HitGrade.MISS) {
                combo = 0;
            } else {
                combo++;
                if (combo > maxCombo) {
                    maxCombo = combo;
                }
            }
        }

        int totalMisses = unhitMissCount + strayMissCount;
        double weightedHits = perfectCount + goodCount * 0.80;
        double accuracy = totalNotes > 0
                ? Math.max(0.0, Math.min(1.0, (weightedHits - strayMissCount * 0.25) / totalNotes))
                : 0.0;

        double comboRatio = totalNotes > 0 ? (double) maxCombo / totalNotes : 0.0;

        // 5. Итог: Fail / Success / Perfect
        FishingOutcome outcome;
        if (accuracy >= cfg.perfectAccuracyThreshold()
                && comboRatio >= cfg.perfectComboRatioThreshold()
                && totalMisses <= Math.max(1, totalNotes / 15)) {
            outcome = FishingOutcome.PERFECT;
        } else if (accuracy >= cfg.successAccuracyThreshold()) {
            outcome = FishingOutcome.SUCCESS;
        } else {
            outcome = FishingOutcome.FAIL;
        }

        // 6. Множитель награды от комбо (до maxRewardMultiplier)
        double rewardMultiplier = Math.min(
                cfg.maxRewardMultiplier(),
                1.0 + maxCombo * cfg.comboMultiplierStep()
        );

        // 7. Расчёт XP (штраф за Miss + бонус за улов/Perfect)
        int xpLost = totalMisses * cfg.xpLossPerMiss();
        int xpGained = switch (outcome) {
            case FAIL -> 0;
            case SUCCESS -> (int) Math.round(cfg.baseCatchXp() * rewardMultiplier);
            case PERFECT -> (int) Math.round((cfg.baseCatchXp() + cfg.perfectBonusXp()) * rewardMultiplier);
        };

        return new ValidationResult(
                outcome,
                totalNotes,
                perfectCount,
                goodCount,
                totalMisses,
                strayMissCount,
                maxCombo,
                accuracy,
                rewardMultiplier,
                xpGained,
                xpLost
        );
    }
}
