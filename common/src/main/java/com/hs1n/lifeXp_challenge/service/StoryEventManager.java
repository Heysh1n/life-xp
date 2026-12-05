package com.hs1n.lifeXp_challenge.service;

import com.hs1n.lifeXp_challenge.data.LifeXpGlobalData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class StoryEventManager {

    public static final long BOSS_EVENT_XP_THRESHOLD = 100_000L;
    public static final String TAG_BOSS_EVENT_TRIGGERED = "boss_event_100k_triggered";

    private StoryEventManager() {}

    public static void checkBossEventTrigger(ServerPlayer player, long currentLifeXp) {
        if (currentLifeXp < BOSS_EVENT_XP_THRESHOLD || player == null || player.level().getServer() == null) {
            return;
        }

        LifeXpGlobalData globalData = LifeXpGlobalData.get(player.level().getServer());
        CompoundTag playerData = globalData.getPlayerData(player);

//? if >= 26.1 {
        if (playerData.getBooleanOr(TAG_BOSS_EVENT_TRIGGERED, false)) {
            return;
        }
//?} else {
      /*if (playerData.getBoolean(TAG_BOSS_EVENT_TRIGGERED)) {
            return;
        }*/
//?}

        playerData.putBoolean(TAG_BOSS_EVENT_TRIGGERED, true);
        globalData.setDirty();

        player.sendSystemMessage(Component.literal("Your mind overflows with experience. Something awakens...")
                .withStyle(ChatFormatting.RED, ChatFormatting.OBFUSCATED));

//? if >= 26.1 {
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 255));
//?} else {
      /*player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 255));*/
//?}
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
    }
}
