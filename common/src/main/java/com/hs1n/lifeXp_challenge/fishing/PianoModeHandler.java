package com.hs1n.lifeXp_challenge.fishing;

import java.util.List;

/**
 * Обработчик классического режима «Пианино» (дорожки D F J K).
 * Делегирует напрямую FishingPatternGenerator и FishingMinigameValidator без изменения их поведения.
 */
public final class PianoModeHandler implements FishingModeHandler {

    public static final PianoModeHandler INSTANCE = new PianoModeHandler();

    private PianoModeHandler() {}

    @Override
    public FishingMinigameMode getMode() {
        return FishingMinigameMode.PIANO;
    }

    @Override
    public PatternSummary summarizePattern(
            long seed,
            FishingPatternGenerator.PatternParams params,
            FishingCatchTier tier,
            double modeExtraParam
    ) {
        FishingPatternGenerator.GeneratedPattern pattern = FishingPatternGenerator.generate(seed, params);
        return new PatternSummary(pattern.notes().size(), pattern.lastNoteTimeMs(), pattern.totalDurationMs());
    }

    @Override
    public FishingMinigameValidator.ValidationResult evaluate(
            long seed,
            FishingPatternGenerator.PatternParams params,
            FishingCatchTier tier,
            double modeExtraParam,
            List<FishingMinigameValidator.NoteHitInput> rawInputs,
            FishingMinigameValidator.ValidationConfig validationConfig
    ) {
        FishingPatternGenerator.GeneratedPattern pattern = FishingPatternGenerator.generate(seed, params);
        return FishingMinigameValidator.evaluate(pattern, rawInputs, validationConfig);
    }
}
