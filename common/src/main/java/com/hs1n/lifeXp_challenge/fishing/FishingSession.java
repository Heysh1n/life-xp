package com.hs1n.lifeXp_challenge.fishing;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.UUID;

public final class FishingSession {

    public enum Outcome {
        FAIL,
        SUCCESS,
        PERFECT;

        public static Outcome fromOrdinal(int ordinal) {
            Outcome[] vals = values();
            return (ordinal >= 0 && ordinal < vals.length) ? vals[ordinal] : FAIL;
        }
    }

    public final long id;
    public final UUID playerId;
    public final int hookEntityId;
    public final WeakReference<FishingHook> hookRef;
    public final WeakReference<ServerLevel> levelRef;
    public final Vec3 hookAnchor;
    public final InteractionHand rodHand;
    public final int startSlot;
    public final float luck;
    public final FishingCatchTier tier;
    public final List<ItemStack> preRolledLoot;

    public final int baseCatchXp;
    public final int perfectBonusXp;
    public final int xpLossOnFail;
    public final double perfectBonusDropChance;
    public final boolean allowInCreative;
    public final boolean abortOnDamage;
    public final boolean announceRareCatch;
    public final int waterLostGraceTicks;
    public final int maxDurationMs;
    public final long startedAtMs;

    public int outOfWaterTicks = 0;
    public volatile boolean finished = false;

    public FishingSession(
            long id,
            UUID playerId,
            FishingHook hook,
            ServerLevel level,
            InteractionHand rodHand,
            int startSlot,
            float luck,
            FishingCatchTier tier,
            List<ItemStack> preRolledLoot,
            int baseCatchXp,
            int perfectBonusXp,
            int xpLossOnFail,
            double perfectBonusDropChance,
            boolean allowInCreative,
            boolean abortOnDamage,
            boolean announceRareCatch,
            int waterLostGraceTicks,
            int maxDurationMs,
            long startedAtMs
    ) {
        this.id = id;
        this.playerId = playerId;
        this.hookEntityId = hook.getId();
        this.hookRef = new WeakReference<>(hook);
        this.levelRef = new WeakReference<>(level);
        this.hookAnchor = hook.position();
        this.rodHand = rodHand;
        this.startSlot = startSlot;
        this.luck = luck;
        this.tier = tier;
        this.preRolledLoot = preRolledLoot;
        this.baseCatchXp = baseCatchXp;
        this.perfectBonusXp = perfectBonusXp;
        this.xpLossOnFail = xpLossOnFail;
        this.perfectBonusDropChance = perfectBonusDropChance;
        this.allowInCreative = allowInCreative;
        this.abortOnDamage = abortOnDamage;
        this.announceRareCatch = announceRareCatch;
        this.waterLostGraceTicks = waterLostGraceTicks;
        this.maxDurationMs = maxDurationMs;
        this.startedAtMs = startedAtMs;
    }
}
