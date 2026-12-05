package com.hs1n.lifeXp_challenge.mixin;

import com.hs1n.lifeXp_challenge.service.AttributeService;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class ExperienceMixin {

    @Unique
    private int lifeXp$preLevel;

    @Inject(method = "giveExperienceLevels", at = @At("TAIL"))
    private void lifeXp$onGiveExperienceLevels(int levels, CallbackInfo ci) {
        AttributeService.recalculate((Player) (Object) this);
    }

    @Inject(method = "giveExperiencePoints", at = @At("HEAD"))
    private void lifeXp$onGiveExperiencePointsHead(int amount, CallbackInfo ci) {
        this.lifeXp$preLevel = ((Player) (Object) this).experienceLevel;
    }

    @Inject(method = "giveExperiencePoints", at = @At("TAIL"))
    private void lifeXp$onGiveExperiencePointsTail(int amount, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        // Пересчёт статов срабатывает ТОЛЬКО при изменении experienceLevel!
        if (player.experienceLevel != this.lifeXp$preLevel) {
            AttributeService.recalculate(player);
        }
    }
}
