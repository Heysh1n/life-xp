package com.hs1n.lifeXp_challenge.service;

import com.hs1n.lifeXp_challenge.registry.ModMobEffects;
import com.hs1n.lifeXp_challenge.util.ExperienceUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;

public class XpShieldService {

    public static float absorbDamage(ServerPlayer player, DamageSource source, float amount) {
        if (amount <= 0.0f || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }

        MobEffectInstance effect = player.getEffect(ModMobEffects.XP_SHIELD);
        if (effect == null) return amount;

        long totalXp = ExperienceUtils.getPlayerTotalXp(player);
        if (totalXp <= 0L) return amount;

        int amplifier = effect.getAmplifier();
        float ratio = amplifier <= 0 ? 0.25f : (amplifier == 1 ? 0.50f : 0.75f);

        float absorbed = Math.min(amount * ratio, (float) totalXp);
        long xpCost = Math.min(totalXp, (long) Math.ceil(absorbed));
        if (absorbed <= 0.0f || xpCost <= 0L) return amount;

        ExperienceUtils.setPlayerTotalXp(player, totalXp - xpCost);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.7f, 1.2f);
        return Math.max(0.0f, amount - absorbed);
    }
}
