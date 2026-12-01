package com.hs1n.lifeXp_challenge.mixin;

import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameService;
import com.hs1n.lifeXp_challenge.util.ExperienceSourceHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {

    @Shadow private int nibble;
    @Shadow private int outOfWaterTime;
    @Shadow private int life;
    @Shadow private Entity hookedIn;
    @Shadow @Final private int luck;

    @Shadow
    private boolean shouldStopFishing(Player player) {
        return false;
    }

    @Unique
    private int lifeXp$nibbleBefore;

    /**
     * Замораживает поплавок во время активной ритм-сессии: обнуляет скорость и удерживает
     * на стартовой позиции, чтобы течение, качание и водные мобы не сдвигали его и не сбрасывали сессию.
     * Ванильная проверка shouldStopFishing (дистанция > 32, убрана удочка, смерть) сохраняется.
     */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void lifeXp$freezeHookDuringMinigame(CallbackInfo ci) {
        FishingHook self = (FishingHook) (Object) this;
        if (self.level().isClientSide()) return;
        if (!FishingMinigameService.isHookInActiveSession(self)) return;

        Player owner = self.getPlayerOwner();
        if (owner == null) {
            self.discard();
            ci.cancel();
            return;
        }
        if (this.shouldStopFishing(owner)) {
            ci.cancel();
            return;
        }

        this.outOfWaterTime = 0;
        this.life = 0;
        if (this.nibble < 20) {
            this.nibble = 20;
        }

        self.setDeltaMovement(Vec3.ZERO);
        Vec3 anchor = FishingMinigameService.getHookAnchorPos(self);
        if (anchor != null) {
            self.setPos(anchor.x, anchor.y, anchor.z);
        }
        ci.cancel();
    }

    @Inject(method = "retrieve", at = @At("HEAD"), cancellable = true)
    private void lifeXp$beforeRetrieve(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        FishingHook self = (FishingHook) (Object) this;
        if (!self.level().isClientSide()) {
            boolean startedOrHandled = FishingMinigameService.tryStartMinigame(
                    self, stack, this.nibble, this.luck, this.hookedIn != null);
            if (startedOrHandled) {
                cir.setReturnValue(0);
                return;
            }
        }
        ExperienceSourceHelper.IS_FISHING_XP.set(true);
    }

    @Inject(method = "retrieve", at = @At("RETURN"))
    private void lifeXp$afterRetrieve(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        ExperienceSourceHelper.IS_FISHING_XP.set(false);
    }

    @Inject(method = "catchingFish", at = @At("HEAD"), cancellable = true)
    private void lifeXp$beforeCatchingFish(BlockPos pos, CallbackInfo ci) {
        FishingHook self = (FishingHook) (Object) this;
        if (FishingMinigameService.isHookInActiveSession(self)) {
            if (this.nibble < 20) {
                this.nibble = 20;
            }
            ci.cancel();
            return;
        }
        this.lifeXp$nibbleBefore = this.nibble;
    }

    @Inject(method = "catchingFish", at = @At("TAIL"))
    private void lifeXp$afterCatchingFish(BlockPos pos, CallbackInfo ci) {
        FishingHook self = (FishingHook) (Object) this;
        if (self.level().isClientSide()) return;
        if (this.lifeXp$nibbleBefore <= 0 && this.nibble > 0 && LifeXpConfig.INSTANCE.getFishing().isAutoStartOnBite()) {
            FishingMinigameService.tryAutoStartOnBite(self, this.nibble, this.luck, this.hookedIn != null);
        }
    }
}
