package com.hs1n.lifeXp_challenge.fishing.session;

import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameMode;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import com.hs1n.lifeXp_challenge.fishing.FishingSoundTimbre;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

/**
 * Серверные частицы и звуки у поплавка для окружающих игроков.
 */
public final class FishingEffectsHelper {

    private FishingEffectsHelper() {}

    public static void spawnStartSplash(ServerLevel level, FishingHook hook) {
        level.sendParticles(ParticleTypes.SPLASH, hook.getX(), hook.getY() + 0.1, hook.getZ(), 10, 0.2, 0.1, 0.2, 0.05);
    }

    public static void spawnBobberEffects(
            ServerLevel level,
            Vec3 pos,
            FishingMinigameMode mode,
            String timbreName,
            FishingCatchTier tier,
            FishingMinigameValidator.FishingOutcome outcome
    ) {
        double x = pos.x;
        double y = pos.y + 0.15;
        double z = pos.z;

        SoundEvent timbre = FishingSoundTimbre.resolveNoteSound(timbreName);

        switch (outcome) {
            case PERFECT -> {
                boolean isHighTier = (tier == FishingCatchTier.RARE || tier == FishingCatchTier.TREASURE);
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, isHighTier ? 28 : 18, 0.35, 0.25, 0.35, 0.15);
                level.sendParticles(ParticleTypes.BUBBLE_POP, x, y + 0.1, z, 14, 0.3, 0.2, 0.3, 0.08);
                level.sendParticles(ParticleTypes.NOTE, x, y + 0.5, z, isHighTier ? 10 : 6, 0.45, 0.35, 0.45, 1.0);
                level.sendParticles(ParticleTypes.END_ROD, x, y + 0.2, z, isHighTier ? 18 : 10, 0.35, 0.4, 0.35, 0.07);
                if (mode == FishingMinigameMode.DUEL) {
                    // Отличающиеся яркие частицы парирования и триумфальный аккорд для Perfect в режиме DUEL
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y + 0.35, z, isHighTier ? 24 : 16, 0.45, 0.35, 0.45, 0.15);
                    level.sendParticles(ParticleTypes.FIREWORK, x, y + 0.4, z, isHighTier ? 16 : 10, 0.35, 0.35, 0.35, 0.12);
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(15));
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(19));
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(22));
                } else {
                    playWorldSound(level, x, y, z, timbre, SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(18));
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.RECORDS, 0.9f, FishingPatternGenerator.notePitch(22));
                }
                if (tier == FishingCatchTier.RARE) {
                    level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 0.3, z, 20, 0.4, 0.4, 0.4, 0.18);
                }
            }
            case SUCCESS -> {
                boolean isHighTier = (tier == FishingCatchTier.RARE || tier == FishingCatchTier.TREASURE);
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 16, 0.3, 0.2, 0.3, 0.12);
                level.sendParticles(ParticleTypes.BUBBLE_POP, x, y + 0.1, z, 10, 0.25, 0.15, 0.25, 0.05);
                level.sendParticles(ParticleTypes.NOTE, x, y + 0.45, z, isHighTier ? 6 : 3, 0.35, 0.25, 0.35, 1.0);
                if (isHighTier) {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, 10, 0.35, 0.3, 0.35, 0.05);
                }
                playWorldSound(level, x, y, z, timbre, SoundSource.RECORDS, 0.9f, FishingPatternGenerator.notePitch(15));
            }
            case FAIL -> {
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 8, 0.25, 0.1, 0.25, 0.05);
                playWorldSound(level, x, y, z, FishingSoundTimbre.missSound(), SoundSource.RECORDS, 0.7f, FishingPatternGenerator.notePitch(4));
            }
        }
    }

    private static void playWorldSound(ServerLevel level, double x, double y, double z,
                                       SoundEvent sound, SoundSource source, float volume, float pitch) {
        level.playSound((Player) null, x, y, z, sound, source, volume, pitch);
    }
}
