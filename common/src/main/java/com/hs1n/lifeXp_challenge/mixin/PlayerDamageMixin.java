package com.hs1n.lifeXp_challenge.mixin;

import com.hs1n.lifeXp_challenge.service.XpShieldService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerDamageMixin {

//? if > 1.21.1 {
    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float lifeXp$absorbDamageWithXp(float amount, ServerLevel level, DamageSource source) {
        Player player = (Player) (Object) this;
        if (player instanceof ServerPlayer serverPlayer) {
            return XpShieldService.absorbDamage(serverPlayer, source, amount);
        }
        return amount;
    }

    @Inject(method = "actuallyHurt", at = @At("TAIL"))
    private void lifeXp$checkLifeOrDeath(ServerLevel level, DamageSource damageSource, float amount, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (player instanceof ServerPlayer serverPlayer) {
            com.hs1n.lifeXp_challenge.service.AdvancementService.checkLifeOrDeath(serverPlayer);
            if (amount > 0.0f) {
                com.hs1n.lifeXp_challenge.fishing.FishingMinigameService.onPlayerDamaged(serverPlayer);
            }
        }
    }
//?} else {
  /*@ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float lifeXp$absorbDamageWithXp(float amount, DamageSource source) {
        Player player = (Player) (Object) this;
        if (player instanceof ServerPlayer serverPlayer) {
            return XpShieldService.absorbDamage(serverPlayer, source, amount);
        }
        return amount;
    }

    @Inject(method = "actuallyHurt", at = @At("TAIL"))
    private void lifeXp$checkLifeOrDeath(DamageSource damageSource, float amount, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (player instanceof ServerPlayer serverPlayer) {
            com.hs1n.lifeXp_challenge.service.AdvancementService.checkLifeOrDeath(serverPlayer);
            if (amount > 0.0f) {
                com.hs1n.lifeXp_challenge.fishing.FishingMinigameService.onPlayerDamaged(serverPlayer);
            }
        }
    }*/
//?}
}
