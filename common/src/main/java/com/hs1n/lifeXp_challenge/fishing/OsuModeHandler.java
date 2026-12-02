package com.hs1n.lifeXp_challenge.fishing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Авторитетный серверный обработчик режима «osu! Circles» (OSU_CIRCLES).
 * В {@link FishingMinigameValidator.NoteHitInput} поле {@code lane} передаёт индекс круга
 * {@code circleIndex} (или {@code -1} при мисклике мимо круга).
 * Сервер пересчитывает круги по {@code seed}, проверяет совпадение индекса и попадание {@code timeMs}
 * в окна {@code perfectWindowMs} / {@code goodWindowMs} + защиту от спама {@code minPressIntervalMs}.
 */
public final class OsuModeHandler implements FishingModeHandler {

    public static final OsuModeHandler INSTANCE = new OsuModeHandler();

    private record TimelineEvent(int timeMs, FishingMinigameValidator.HitGrade grade) {}

    private OsuModeHandler() {}

    @Override
    public FishingMinigameMode getMode() {
        return FishingMinigameMode.OSU_CIRCLES;
    }

    @Override
    public PatternSummary summarizePattern(
            long seed,
            FishingPatternGenerator.PatternParams params,
            FishingCatchTier tier,
            double modeExtraParam
    ) {
        OsuPatternGenerator.GeneratedOsuPattern pattern = OsuPatternGenerator.generate(seed, params);
        return new PatternSummary(pattern.circles().size(), pattern.lastHitTimeMs(), pattern.totalDurationMs());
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
        OsuPatternGenerator.GeneratedOsuPattern pattern = OsuPatternGenerator.generate(seed, params);
        List<OsuPatternGenerator.OsuCircle> circles = pattern.circles();
        int totalCircles = circles.size();
        int maxValidTime = pattern.totalDurationMs() + (int) Math.ceil(cfg.goodWindowMs()) + 250;

        // 1. Очистка, лимит размера и сортировка входных нажатий
        int maxInputs = Math.max(totalCircles * 3, 256);
        List<FishingMinigameValidator.NoteHitInput> sanitized = new ArrayList<>();
        if (rawInputs != null) {
            int limit = Math.min(rawInputs.size(), maxInputs);
            for (int i = 0; i < limit; i++) {
                FishingMinigameValidator.NoteHitInput in = rawInputs.get(i);
                if (in == null) continue;
                int idx = in.lane();
                if (idx < -1 || idx >= totalCircles) continue;
                if (in.timeMs() < 0 || in.timeMs() > maxValidTime) continue;
                sanitized.add(in);
            }
        }
        sanitized.sort(Comparator.comparingInt(FishingMinigameValidator.NoteHitInput::timeMs));

        // 2. Валидация с антиспам-фильтром (minPressIntervalMs)
        int lastPressMs = Integer.MIN_VALUE / 2;
        boolean[] circleConsumed = new boolean[totalCircles];
        List<TimelineEvent> timeline = new ArrayList<>(totalCircles + sanitized.size());

        int perfectCount = 0;
        int goodCount = 0;
        int strayMissCount = 0;

        for (FishingMinigameValidator.NoteHitInput input : sanitized) {
            int circleIdx = input.lane();
            int timeMs = input.timeMs();

            if (timeMs - lastPressMs < cfg.minPressIntervalMs()) {
                continue;
            }
            lastPressMs = timeMs;

            if (circleIdx < 0 || circleIdx >= totalCircles || circleConsumed[circleIdx]) {
                strayMissCount++;
                timeline.add(new TimelineEvent(timeMs, FishingMinigameValidator.HitGrade.MISS));
                continue;
            }

            OsuPatternGenerator.OsuCircle target = circles.get(circleIdx);
            double delta = Math.abs(timeMs - target.hitTimeMs());
            if (delta <= cfg.goodWindowMs()) {
                circleConsumed[circleIdx] = true;
                FishingMinigameValidator.HitGrade grade = delta <= cfg.perfectWindowMs()
                        ? FishingMinigameValidator.HitGrade.PERFECT
                        : FishingMinigameValidator.HitGrade.GOOD;
                if (grade == FishingMinigameValidator.HitGrade.PERFECT) {
                    perfectCount++;
                } else {
                    goodCount++;
                }
                timeline.add(new TimelineEvent(target.hitTimeMs(), grade));
            } else {
                // Клик по кругу вне окна goodWindowMs -> промах
                strayMissCount++;
                timeline.add(new TimelineEvent(timeMs, FishingMinigameValidator.HitGrade.MISS));
            }
        }

        // 3. Ненажатые круги -> Miss
        int unhitMissCount = 0;
        for (int i = 0; i < totalCircles; i++) {
            if (!circleConsumed[i]) {
                unhitMissCount++;
                timeline.add(new TimelineEvent(circles.get(i).hitTimeMs(), FishingMinigameValidator.HitGrade.MISS));
            }
        }

        // 4. Хронологический расчёт комбо
        timeline.sort(Comparator.comparingInt(TimelineEvent::timeMs));
        int combo = 0;
        int maxCombo = 0;
        for (TimelineEvent ev : timeline) {
            if (ev.grade() == FishingMinigameValidator.HitGrade.MISS) {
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
        double accuracy = totalCircles > 0
                ? Math.max(0.0, Math.min(1.0, (weightedHits - strayMissCount * 0.25) / totalCircles))
                : 0.0;

        double comboRatio = totalCircles > 0 ? (double) maxCombo / totalCircles : 0.0;

        FishingMinigameValidator.FishingOutcome outcome;
        if (accuracy >= cfg.perfectAccuracyThreshold()
                && comboRatio >= cfg.perfectComboRatioThreshold()
                && totalMisses <= Math.max(1, totalCircles / 15)) {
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
                totalCircles,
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
