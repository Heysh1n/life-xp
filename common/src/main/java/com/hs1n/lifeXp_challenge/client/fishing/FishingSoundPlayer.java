package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import com.hs1n.lifeXp_challenge.fishing.FishingSoundTimbre;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

/**
 * Клиентский проигрыватель ванильных звуков Note Block для режимов PIANO и DUEL.
 */
public final class FishingSoundPlayer {

    private FishingSoundPlayer() {}

    public static void playCountdownTick(boolean isGo) {
        Minecraft mc = Minecraft.getInstance();
        SoundEvent sound = isGo
                ? FishingSoundTimbre.resolveNoteSound("pling")
                : FishingSoundTimbre.metronomeBeat();
        float pitch = isGo ? FishingPatternGenerator.notePitch(18) : 1.15f;
        float volume = isGo ? 0.55f : 0.30f;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    public static void playMetronome(boolean downbeat) {
        Minecraft mc = Minecraft.getInstance();
        SoundEvent sound = downbeat ? FishingSoundTimbre.metronomeDownbeat() : FishingSoundTimbre.metronomeBeat();
        float pitch = downbeat ? 0.9f : 1.35f;
        float volume = downbeat ? 0.28f : 0.16f;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    public static void playNoteHit(String timbreName, int pitchStep, boolean perfect) {
        Minecraft mc = Minecraft.getInstance();
        SoundEvent sound = FishingSoundTimbre.resolveNoteSound(timbreName);
        float pitch = FishingPatternGenerator.notePitch(pitchStep);
        float volume = perfect ? 0.85f : 0.65f;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    /**
     * Тик/нота в точный момент удара ATTACK в режиме DUEL.
     * Высота зависит от направления (LEFT / UP / DOWN / RIGHT), чтобы совпадать с визуальным пиком полосы.
     */
    public static void playDuelAttackPeak(int direction) {
        Minecraft mc = Minecraft.getInstance();
        int[] dirPitches = {10, 17, 7, 14};
        int semitone = dirPitches[Math.max(0, Math.min(direction, dirPitches.length - 1))];
        mc.getSoundManager().play(SimpleSoundInstance.forUI(
                FishingSoundTimbre.resolveNoteSound("xylophone"),
                FishingPatternGenerator.notePitch(semitone),
                0.38f));
    }

    /** Звук парирования атаки в режиме DUEL (тембр окружения + звон парирования на Perfect). */
    public static void playDuelParry(String timbreName, int pitchStep, boolean perfect) {
        Minecraft mc = Minecraft.getInstance();
        SoundEvent timbre = FishingSoundTimbre.resolveNoteSound(timbreName);
        float pitch = FishingPatternGenerator.notePitch(pitchStep);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(timbre, pitch, perfect ? 0.85f : 0.68f));
        if (perfect) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    FishingSoundTimbre.resolveNoteSound("iron_xylophone"),
                    FishingPatternGenerator.notePitch(Math.min(24, pitchStep + 4)),
                    0.50f));
        }
    }

    /** Короткий характерный звук появления/прохода ложного финта (без наказания). */
    public static void playDuelFeintCue() {
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(
                FishingSoundTimbre.resolveNoteSound("cow_bell"), 0.85f, 0.22f));
    }

    /** Резкий звук ошибки, если игрок попался на финт. */
    public static void playDuelFeintBaited() {
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(
                FishingSoundTimbre.resolveNoteSound("snare"), 0.65f, 0.65f));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(
                FishingSoundTimbre.missSound(), FishingPatternGenerator.notePitch(1), 0.60f));
    }

    public static void playMiss() {
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(
                FishingSoundTimbre.missSound(), FishingPatternGenerator.notePitch(2), 0.55f));
    }

    public static void playTempoShiftCue() {
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(
                FishingSoundTimbre.resolveNoteSound("chime"), FishingPatternGenerator.notePitch(20), 0.55f));
    }

    public static void playOutcome(FishingMinigameValidator.FishingOutcome outcome, String timbreName) {
        Minecraft mc = Minecraft.getInstance();
        switch (outcome) {
            case PERFECT -> {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(
                        FishingSoundTimbre.resolveNoteSound(timbreName), FishingPatternGenerator.notePitch(15), 0.85f));
                mc.getSoundManager().play(SimpleSoundInstance.forUI(
                        FishingSoundTimbre.outcomeSound(outcome), FishingPatternGenerator.notePitch(22), 0.95f));
            }
            case SUCCESS -> mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    FishingSoundTimbre.outcomeSound(outcome), FishingPatternGenerator.notePitch(17), 0.8f));
            case FAIL -> mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    FishingSoundTimbre.outcomeSound(outcome), FishingPatternGenerator.notePitch(3), 0.8f));
        }
    }
}
