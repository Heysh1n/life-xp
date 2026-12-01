package com.hs1n.lifeXp_challenge.fishing;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Общий маппинг названий тембров из конфига в ванильные звуки Note Block.
 * Используется и на клиенте (мини-игра), и на сервере (эффекты у поплавка для окружающих).
 */
public final class FishingSoundTimbre {

    private FishingSoundTimbre() {}

    public static SoundEvent resolveNoteSound(String timbreName) {
        if (timbreName == null) {
            return SoundEvents.NOTE_BLOCK_HARP.value();
        }
        return switch (timbreName.trim().toLowerCase()) {
            case "bell" -> SoundEvents.NOTE_BLOCK_BELL.value();
            case "bass" -> SoundEvents.NOTE_BLOCK_BASS.value();
            case "flute" -> SoundEvents.NOTE_BLOCK_FLUTE.value();
            case "chime" -> SoundEvents.NOTE_BLOCK_CHIME.value();
            case "guitar" -> SoundEvents.NOTE_BLOCK_GUITAR.value();
            case "pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
            case "xylophone" -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value();
            case "iron_xylophone" -> SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value();
            case "cow_bell" -> SoundEvents.NOTE_BLOCK_COW_BELL.value();
            case "didgeridoo" -> SoundEvents.NOTE_BLOCK_DIDGERIDOO.value();
            case "bit" -> SoundEvents.NOTE_BLOCK_BIT.value();
            case "banjo" -> SoundEvents.NOTE_BLOCK_BANJO.value();
            case "hat" -> SoundEvents.NOTE_BLOCK_HAT.value();
            case "basedrum" -> SoundEvents.NOTE_BLOCK_BASEDRUM.value();
            case "snare" -> SoundEvents.NOTE_BLOCK_SNARE.value();
            default -> SoundEvents.NOTE_BLOCK_HARP.value();
        };
    }

    public static SoundEvent metronomeDownbeat() {
        return SoundEvents.NOTE_BLOCK_BASEDRUM.value();
    }

    public static SoundEvent metronomeBeat() {
        return SoundEvents.NOTE_BLOCK_HAT.value();
    }

    public static SoundEvent missSound() {
        return SoundEvents.NOTE_BLOCK_BASS.value();
    }

    public static SoundEvent outcomeSound(FishingMinigameValidator.FishingOutcome outcome) {
        return switch (outcome) {
            case PERFECT -> SoundEvents.NOTE_BLOCK_BELL.value();
            case SUCCESS -> SoundEvents.NOTE_BLOCK_PLING.value();
            case FAIL -> SoundEvents.NOTE_BLOCK_BASS.value();
        };
    }
}
