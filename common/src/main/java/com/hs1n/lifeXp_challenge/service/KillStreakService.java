package com.hs1n.lifeXp_challenge.service;

import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

public class KillStreakService {

    private static final String TAG_STREAK = "lifexp_streak_";
    private static final String TAG_LAST_KILL = "lifexp_last_kill_time_";

    private static final double BONUS_PER_KILL = 0.01;
    private static final int MAX_STREAK = 100;
    private static final long TIMEOUT_MS = 300_000L;

    private static int clientStreak = 0;

    public static void onMobKilled(ServerPlayer player) {
        if (!LifeXpConfig.INSTANCE.isEnableKillStreak()) return;

        long now = System.currentTimeMillis();
        long lastKill = getTagLong(player, TAG_LAST_KILL);
        int streak = (lastKill > 0 && now - lastKill > TIMEOUT_MS) ? 0 : getTagInt(player, TAG_STREAK);

        streak = Math.min(streak + 1, MAX_STREAK);
        setTag(player, TAG_STREAK, String.valueOf(streak));
        setTag(player, TAG_LAST_KILL, String.valueOf(now));
        LifeXpNetworking.syncStreakToClient(player);

        if (streak % 10 == 0) {
            int bonusPct = (int) (streak * BONUS_PER_KILL * 100);
//? if >= 26.1 {
            player.sendOverlayMessage(Component.translatable("lifexp.message.kill_streak", streak, bonusPct)
                    .withStyle(ChatFormatting.GOLD));
//?} else {
          /*player.displayClientMessage(Component.translatable("lifexp.message.kill_streak", streak, bonusPct)
                    .withStyle(ChatFormatting.GOLD), true);*/
//?}
        }
    }

    public static void resetStreak(ServerPlayer player) {
        setTag(player, TAG_STREAK, "0");
        removeTag(player, TAG_LAST_KILL);
        LifeXpNetworking.syncStreakToClient(player);
    }

    public static void onPlayerJoin(ServerPlayer player) {
        if (!LifeXpConfig.INSTANCE.isEnableKillStreak()) return;

        long lastKill = getTagLong(player, TAG_LAST_KILL);
        if (lastKill > 0 && System.currentTimeMillis() - lastKill > TIMEOUT_MS) {
            setTag(player, TAG_STREAK, "0");
            removeTag(player, TAG_LAST_KILL);
        }
        LifeXpNetworking.syncStreakToClient(player);
    }

    public static int modifyExperience(ServerPlayer player, int amount) {
        if (!LifeXpConfig.INSTANCE.isEnableKillStreak()) return amount;
        int streak = getStreak(player);
        return streak > 0 ? (int) Math.round(amount * (1.0 + streak * BONUS_PER_KILL)) : amount;
    }

    public static int getClientStreak() {
        return clientStreak;
    }

    public static void setClientStreak(int streak) {
        clientStreak = streak;
    }

    public static int getStreak(ServerPlayer player) {
        return getTagInt(player, TAG_STREAK);
    }

//? if >= 26.1 {
    private static Set<String> playerTags(ServerPlayer player) {
        return player.entityTags();
    }
//?} else {
  /*private static Set<String> playerTags(ServerPlayer player) {
        return player.getTags();
    }*/
//?}

    private static int getTagInt(ServerPlayer player, String prefix) {
        for (String tag : playerTags(player)) {
            if (tag.startsWith(prefix)) {
                try {
                    return Integer.parseInt(tag.substring(prefix.length()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 0;
    }

    private static long getTagLong(ServerPlayer player, String prefix) {
        for (String tag : playerTags(player)) {
            if (tag.startsWith(prefix)) {
                try {
                    return Long.parseLong(tag.substring(prefix.length()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 0L;
    }

    private static void setTag(ServerPlayer player, String prefix, String value) {
        playerTags(player).removeIf(tag -> tag.startsWith(prefix));
        player.addTag(prefix + value);
    }

    private static void removeTag(ServerPlayer player, String prefix) {
        playerTags(player).removeIf(tag -> tag.startsWith(prefix));
    }
}
