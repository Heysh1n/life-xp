package com.hs1n.lifeXp_challenge.fishing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Авторитетный серверный обработчик режима «Дуэль-танец» (DUEL).
 * Пересчитывает паттерн (атаки + финты) из сида и валидирует пачку нажатий направлений:
 * - парирование ATTACK в окне perfect/good -> Perfect/Good (+комбо);
 * - нажатие на FEINT -> Miss + сброс комбо + штраф XP;
 * - пропуск FEINT (не нажимать) -> без награды и без штрафа;
 * - пропуск ATTACK или неверное направление / лишнее нажатие -> Miss + сброс комбо + штраф XP.
 */
public final class DuelModeHandler implements FishingModeHandler {

    public static final DuelModeHandler INSTANCE = new DuelModeHandler();

    private record TimelineEvent(int timeMs, FishingMinigameValidator.HitGrade grade) {}

    private DuelModeHandler() {}

    @Override
    public FishingMinigameMode getMode() {
        return FishingMinigameMode.DUEL;
    }

    @Override
    public PatternSummary summarizePattern(
            long seed,
            FishingPatternGenerator.PatternParams params,
            FishingCatchTier tier,
            double modeExtraParam
    ) {
        DuelPatternGenerator.GeneratedDuelPattern pattern =
                DuelPatternGenerator.generate(seed, params, modeExtraParam);
        return new PatternSummary(pattern.attackCount(), pattern.lastEventTimeMs(), pattern.totalDurationMs());
    }

    @Override
    public FishingMinigameValidator.ValidationResult evaluate(
            long seed,
            FishingPatternGenerator.PatternParams params,
            FishingCatchTier tier,
            double modeExtraParam,
            List<FishingMinigameValidator.NoteHitInput> rawInputs,
            FishingMinigameValidator.ValidationConfig cfg
    ) {
        DuelPatternGenerator.GeneratedDuelPattern pattern =
                DuelPatternGenerator.generate(seed, params, modeExtraParam);

        List<DuelPatternGenerator.DuelEvent> events = pattern.events();
        int totalEvents = events.size();
        int totalAttacks = pattern.attackCount();
        int maxValidTime = pattern.totalDurationMs() + (int) Math.ceil(cfg.goodWindowMs()) + 250;

        // 1. Очистка, лимит размера и сортировка входных нажатий (всегда ровно 4 направления: 0..3)
        int maxInputs = Math.max(totalEvents * 3, 256);
        List<FishingMinigameValidator.NoteHitInput> sanitized = new ArrayList<>();
        if (rawInputs != null) {
            int limit = Math.min(rawInputs.size(), maxInputs);
            for (int i = 0; i < limit; i++) {
                FishingMinigameValidator.NoteHitInput in = rawInputs.get(i);
                if (in == null) continue;
                if (in.lane() < 0 || in.lane() >= DuelPatternGenerator.DIRECTION_COUNT) continue;
                if (in.timeMs() < 0 || in.timeMs() > maxValidTime) continue;
                sanitized.add(in);
            }
        }
        sanitized.sort(Comparator.comparingInt(FishingMinigameValidator.NoteHitInput::timeMs));

        // 2. Антиспам по каждому из 4 направлений
        int[] lastPressByDir = new int[DuelPatternGenerator.DIRECTION_COUNT];
        for (int i = 0; i < DuelPatternGenerator.DIRECTION_COUNT; i++) {
            lastPressByDir[i] = Integer.MIN_VALUE / 2;
        }

        boolean[] eventConsumed = new boolean[totalEvents];
        List<TimelineEvent> timeline = new ArrayList<>(totalAttacks + sanitized.size());

        int perfectCount = 0;
        int goodCount = 0;
        int feintBaitedMisses = 0;
        int strayMisses = 0;

        for (FishingMinigameValidator.NoteHitInput input : sanitized) {
            int dir = input.lane();
            int timeMs = input.timeMs();

            if (timeMs - lastPressByDir[dir] < cfg.minPressIntervalMs()) {
                continue;
            }
            lastPressByDir[dir] = timeMs;

            // Ищем ближайшее незасчитанное событие на этом направлении в пределах goodWindowMs
            int bestIdx = -1;
            double bestAbsDelta = Double.MAX_VALUE;
            for (int i = 0; i < totalEvents; i++) {
                if (eventConsumed[i]) continue;
                DuelPatternGenerator.DuelEvent ev = events.get(i);
                if (ev.direction() != dir) continue;

                double delta = Math.abs(timeMs - ev.timeMs());
                if (delta <= cfg.goodWindowMs() && delta < bestAbsDelta) {
                    bestAbsDelta = delta;
                    bestIdx = i;
                }
                if (ev.timeMs() - timeMs > cfg.goodWindowMs()) {
                    break;
                }
            }

            if (bestIdx >= 0) {
                eventConsumed[bestIdx] = true;
                DuelPatternGenerator.DuelEvent matched = events.get(bestIdx);
                if (matched.type() == DuelPatternGenerator.DuelEventType.FEINT) {
                    // Попался на финт -> Miss + сброс комбо + штраф XP
                    feintBaitedMisses++;
                    timeline.add(new TimelineEvent(matched.timeMs(), FishingMinigameValidator.HitGrade.MISS));
                } else {
                    // Успешное парирование ATTACK
                    FishingMinigameValidator.HitGrade grade = bestAbsDelta <= cfg.perfectWindowMs()
                            ? FishingMinigameValidator.HitGrade.PERFECT
                            : FishingMinigameValidator.HitGrade.GOOD;
                    if (grade == FishingMinigameValidator.HitGrade.PERFECT) {
                        perfectCount++;
                    } else {
                        goodCount++;
                    }
                    timeline.add(new TimelineEvent(matched.timeMs(), grade));
                }
            } else {
                // Неверное направление или нажатие мимо окна -> промах
                strayMisses++;
                timeline.add(new TimelineEvent(timeMs, FishingMinigameValidator.HitGrade.MISS));
            }
        }

        // 3. Непарированные ATTACK -> Miss; пропущенные FEINT -> корректное игнорирование (без награды и штрафа)
        int unhitAttacks = 0;
        for (int i = 0; i < totalEvents; i++) {
            if (eventConsumed[i]) continue;
            DuelPatternGenerator.DuelEvent ev = events.get(i);
            if (ev.type() == DuelPatternGenerator.DuelEventType.ATTACK) {
                unhitAttacks++;
                timeline.add(new TimelineEvent(ev.timeMs(), FishingMinigameValidator.HitGrade.MISS));
            }
        }

        // 4. Хронологический расчёт комбо
        timeline.sort(Comparator.comparingInt(TimelineEvent::timeMs));
        int combo = 0;
        int maxCombo = 0;
        for (TimelineEvent te : timeline) {
            if (te.grade() == FishingMinigameValidator.HitGrade.MISS) {
                combo = 0;
            } else {
                combo++;
                if (combo > maxCombo) {
                    maxCombo = combo;
                }
            }
        }

        int extraMisses = feintBaitedMisses + strayMisses;
        int totalMisses = unhitAttacks + extraMisses;
        double weightedHits = perfectCount + goodCount * 0.80;
        double accuracy = totalAttacks > 0
                ? Math.max(0.0, Math.min(1.0, (weightedHits - extraMisses * 0.25) / totalAttacks))
                : 0.0;

        double comboRatio = totalAttacks > 0 ? (double) maxCombo / totalAttacks : 0.0;

        FishingMinigameValidator.FishingOutcome outcome;
        if (accuracy >= cfg.perfectAccuracyThreshold()
                && comboRatio >= cfg.perfectComboRatioThreshold()
                && totalMisses <= Math.max(1, totalAttacks / 15)) {
            outcome = FishingMinigameValidator.FishingOutcome.PERFECT;
        } else if (accuracy >= cfg.successAccuracyThreshold()) {
            outcome = FishingMinigameValidator.FishingOutcome.SUCCESS;
        } else {
            outcome = FishingMinigameValidator.FishingOutcome.FAIL;
        }

        double rewardMultiplier = Math.min(
                cfg.maxRewardMultiplier(),
                1.0 + maxCombo * cfg.comboMultiplierStep()
        );

        int xpLost = totalMisses * cfg.xpLossPerMiss();
        int xpGained = switch (outcome) {
            case FAIL -> 0;
            case SUCCESS -> (int) Math.round(cfg.baseCatchXp() * rewardMultiplier);
            case PERFECT -> (int) Math.round((cfg.baseCatchXp() + cfg.perfectBonusXp()) * rewardMultiplier);
        };

        return new FishingMinigameValidator.ValidationResult(
                outcome,
                totalAttacks,
                perfectCount,
                goodCount,
                totalMisses,
                extraMisses,
                maxCombo,
                accuracy,
                rewardMultiplier,
                xpGained,
                xpLost
        );
    }
}
