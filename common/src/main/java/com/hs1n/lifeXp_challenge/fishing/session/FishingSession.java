package com.hs1n.lifeXp_challenge.fishing.session;

import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameMode;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.fishing.FishingPatternGenerator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.UUID;

/**
 * Неизменяемый снапшот активной сессии ритм-рыбалки:
 * устойчив к перезагрузке конфига во время игры и обратного отсчёта.
 */
public final class FishingSession {
    public final long sessionId;
    public final UUID playerId;
    public final int hookEntityId;
    public final Vec3 hookAnchorPos;
    public final WeakReference<FishingHook> hookRef;
    public final WeakReference<ServerLevel> levelRef;
    public final InteractionHand rodHand;
    public final int initialSelectedSlot;
    public final float hookLuck;
    public final long seed;
    public final FishingMinigameMode mode;
    public final double modeExtraParam;
    public final FishingCatchTier tier;
    public final String timbreName;
    public final FishingPatternGenerator.PatternParams patternParams;
    public final FishingMinigameValidator.ValidationConfig validationConfig;
    public final List<ItemStack> preRolledLoot;
    public final double perfectBonusDropChance;
    public final boolean allowInCreative;
    public final boolean abortOnDamage;
    public final boolean announceRareCatch;
    public final int countdownMs;
    public final int waterLostGraceTicks;
    public final int sessionTimeoutMs;
    public final int maxLatencyToleranceMs;
    public final long startedAtMs;
    public final int totalPatternDurationMs;
    public final int lastNoteTimeMs;
    public int outOfWaterStreakTicks = 0;
    public volatile boolean finished = false;

    public FishingSession(
            long sessionId,
            UUID playerId,
            FishingHook hook,
            ServerLevel level,
            InteractionHand rodHand,
            int initialSelectedSlot,
            float hookLuck,
            long seed,
            FishingMinigameMode mode,
            double modeExtraParam,
            FishingCatchTier tier,
            String timbreName,
            FishingPatternGenerator.PatternParams patternParams,
            FishingMinigameValidator.ValidationConfig validationConfig,
            List<ItemStack> preRolledLoot,
            double perfectBonusDropChance,
            boolean allowInCreative,
            boolean abortOnDamage,
            boolean announceRareCatch,
            int countdownMs,
            int waterLostGraceTicks,
            int sessionTimeoutMs,
            int maxLatencyToleranceMs,
            long startedAtMs,
            int totalPatternDurationMs,
            int lastNoteTimeMs
    ) {
        this.sessionId = sessionId;
        this.playerId = playerId;
        this.hookEntityId = hook.getId();
        this.hookAnchorPos = hook.position();
        this.hookRef = new WeakReference<>(hook);
        this.levelRef = new WeakReference<>(level);
        this.rodHand = rodHand;
        this.initialSelectedSlot = initialSelectedSlot;
        this.hookLuck = hookLuck;
        this.seed = seed;
        this.mode = mode;
        this.modeExtraParam = modeExtraParam;
        this.tier = tier;
        this.timbreName = timbreName;
        this.patternParams = patternParams;
        this.validationConfig = validationConfig;
        this.preRolledLoot = preRolledLoot;
        this.perfectBonusDropChance = perfectBonusDropChance;
        this.allowInCreative = allowInCreative;
        this.abortOnDamage = abortOnDamage;
        this.announceRareCatch = announceRareCatch;
        this.countdownMs = countdownMs;
        this.waterLostGraceTicks = waterLostGraceTicks;
        this.sessionTimeoutMs = sessionTimeoutMs;
        this.maxLatencyToleranceMs = maxLatencyToleranceMs;
        this.startedAtMs = startedAtMs;
        this.totalPatternDurationMs = totalPatternDurationMs;
        this.lastNoteTimeMs = lastNoteTimeMs;
    }
}
