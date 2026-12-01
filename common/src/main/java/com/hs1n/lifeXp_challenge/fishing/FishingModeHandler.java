package com.hs1n.lifeXp_challenge.fishing;

import java.util.List;

/**
 * Общий серверный/общий контракт режима ритм-мини-игры рыбалки.
 * Отвечает за генерацию сводки паттерна по сиду и авторитетную серверную валидацию нажатий.
 * Сессия, лут, XP, комбо-награда, отсчёт, прерывания и сеть остаются общими в FishingMinigameService.
 */
public interface FishingModeHandler {

    /** Краткая сводка сгенерированного паттерна для серверных таймаутов и валидации времени. */
    record PatternSummary(int totalNotes, int lastEventTimeMs, int totalDurationMs) {}

    FishingMinigameMode getMode();

    PatternSummary summarizePattern(
            long seed,
            FishingPatternGenerator.PatternParams params,
            FishingCatchTier tier,
            double modeExtraParam
    );

    FishingMinigameValidator.ValidationResult evaluate(
            long seed,
            FishingPatternGenerator.PatternParams params,
            FishingCatchTier tier,
            double modeExtraParam,
            List<FishingMinigameValidator.NoteHitInput> rawInputs,
            FishingMinigameValidator.ValidationConfig validationConfig
    );
}
