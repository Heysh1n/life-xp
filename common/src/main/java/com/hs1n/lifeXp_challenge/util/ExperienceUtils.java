package com.hs1n.lifeXp_challenge.util;

import com.hs1n.lifeXp_challenge.service.AttributeService;
import com.hs1n.lifeXp_challenge.service.StoryEventManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class ExperienceUtils {

    private ExperienceUtils() {}

    public static int getXpNeededToLevelUp(int level) {
        if (level >= 30) return 112 + (level - 30) * 9;
        if (level >= 15) return 37 + (level - 15) * 5;
        return 7 + Math.max(0, level) * 2;
    }

    public static long getTotalXpForLevel(int level) {
        if (level <= 0) return 0L;
        long l = level;
        if (l >= 32) return Math.round(4.5 * l * l - 162.5 * l + 2220.0);
        if (l >= 16) return Math.round(2.5 * l * l - 40.5 * l + 360.0);
        return l * l + 6L * l;
    }

    public static long getPlayerTotalXp(Player player) {
        if (player == null || player.experienceLevel < 0) return 0L;
        long base = getTotalXpForLevel(player.experienceLevel);
        float progress = Math.max(0.0f, Math.min(1.0f, player.experienceProgress));
        return Math.max(0L, base + Math.round((double) progress * player.getXpNeededForNextLevel()));
    }

    public static int calculateLevelFromXp(long totalXp) {
        if (totalXp <= 0L) return 0;
        int level;
        if (totalXp < 352L) {
            level = (int) Math.floor(Math.sqrt(totalXp + 9.0) - 3.0);
        } else if (totalXp < 1628L) {
            level = (int) Math.floor((81.0 + Math.sqrt(40.0 * totalXp - 7839.0)) / 10.0);
        } else {
            level = (int) Math.floor((325.0 + Math.sqrt(72.0 * totalXp - 54215.0)) / 18.0);
        }

        // Guard against sqrt rounding drift at level boundaries.
        if (getTotalXpForLevel(level + 1) <= totalXp) {
            level++;
        } else if (level > 0 && getTotalXpForLevel(level) > totalXp) {
            level--;
        }
        return Math.max(0, level);
    }

    public static void setPlayerTotalXp(Player player, long totalXp) {
        if (player == null) return;
        totalXp = Math.max(0L, totalXp);
        player.totalExperience = (int) Math.min(Integer.MAX_VALUE, totalXp);

        int level = calculateLevelFromXp(totalXp);
        player.experienceLevel = level;

        long remaining = Math.max(0L, totalXp - getTotalXpForLevel(level));
        int needed = getXpNeededToLevelUp(level);
        player.experienceProgress = needed > 0 ? Math.max(0.0f, Math.min(1.0f, (float) remaining / needed)) : 0.0f;

        AttributeService.recalculate(player);
        if (player instanceof ServerPlayer serverPlayer) {
            StoryEventManager.checkBossEventTrigger(serverPlayer, totalXp);
        }
    }

    public static void setPlayerTotalXp(Player player, int totalXp) {
        setPlayerTotalXp(player, (long) Math.max(0, totalXp));
    }

    public static void addPlayerTotalXp(Player player, long amount) {
        if (player == null || amount <= 0L) return;
        setPlayerTotalXp(player, getPlayerTotalXp(player) + amount);
    }

    public static long deductPlayerXp(Player player, long amount) {
        if (player == null || amount <= 0L) return 0L;
        long current = getPlayerTotalXp(player);
        if (current <= 0L) return 0L;

        long deducted = Math.min(current, amount);
        setPlayerTotalXp(player, current - deducted);
        return deducted;
    }

    public static int deductPlayerXp(Player player, int amount) {
        return (int) Math.min(Integer.MAX_VALUE, deductPlayerXp(player, (long) amount));
    }
}
