package com.hs1n.lifeXp_challenge.fishing;

import com.hs1n.lifeXp_challenge.config.FishingConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.network.FishingPayloads;
import com.hs1n.lifeXp_challenge.service.AdvancementService;
import com.hs1n.lifeXp_challenge.service.AttributeService;
import com.hs1n.lifeXp_challenge.util.ExperienceSourceHelper;
import com.hs1n.lifeXp_challenge.util.ExperienceUtils;
import com.hs1n.lifeXp_challenge.util.MessageUtils;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class FishingManager {

    private static final AtomicLong SESSION_IDS = new AtomicLong(1L);
    private static final SecureRandom SEED_RNG = new SecureRandom();
    private static final Map<UUID, FishingSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<Integer, UUID> HOOK_OWNERS = new ConcurrentHashMap<>();

    private FishingManager() {}

    public static boolean isHookFrozen(FishingHook hook) {
        if (hook == null || hook.level().isClientSide()) return false;
        UUID owner = HOOK_OWNERS.get(hook.getId());
        if (owner == null) return false;
        FishingSession session = SESSIONS.get(owner);
        return session != null && !session.finished && session.hookEntityId == hook.getId();
    }

    public static Vec3 getHookAnchor(FishingHook hook) {
        if (hook == null || hook.level().isClientSide()) return null;
        UUID owner = HOOK_OWNERS.get(hook.getId());
        if (owner == null) return null;
        FishingSession session = SESSIONS.get(owner);
        if (session == null || session.finished || session.hookEntityId != hook.getId()) {
            return null;
        }
        return session.hookAnchor;
    }

    public static boolean hasSession(UUID playerId) {
        FishingSession session = SESSIONS.get(playerId);
        return session != null && !session.finished;
    }

    public static void tryAutoStartOnBite(FishingHook hook, int nibble, int luck, boolean hasHookedEntity) {
        if (hook == null || hook.level().isClientSide() || !hook.isAlive() || hook.isRemoved()) return;
        if (hasHookedEntity || nibble <= 0) return;

        FishingConfig cfg = LifeXpConfig.INSTANCE.getFishing();
        if (!cfg.isEnabled() || !cfg.isAutoStartOnBite()) return;

        if (!(hook.getPlayerOwner() instanceof ServerPlayer player)) return;
        if (hasSession(player.getUUID())) return;

        ItemStack rod = player.getMainHandItem();
        if (!(rod.getItem() instanceof FishingRodItem)) {
            rod = player.getOffhandItem();
            if (!(rod.getItem() instanceof FishingRodItem)) return;
        }
        tryStart(hook, rod, nibble, luck, false);
    }

    public static boolean tryStart(FishingHook hook, ItemStack rod, int nibble, int luck, boolean hasHookedEntity) {
        if (hook == null || hook.level().isClientSide() || !hook.isAlive() || hook.isRemoved()) return false;
        if (!(hook.level() instanceof ServerLevel level)) return false;
        if (!(hook.getPlayerOwner() instanceof ServerPlayer player)) return false;

        if (hasSession(player.getUUID())) {
            abort(player, "lifexp.fishing.abort.recast", true, true);
            return true;
        }
        if (hasHookedEntity || nibble <= 0) return false;

        FishingConfig cfg = LifeXpConfig.INSTANCE.getFishing();
        if (!cfg.isEnabled()) return false;
        if (!cfg.isAllowInCreative() && (player.isSpectator() || player.isCreative())) return false;
        if (!NetworkManager.canPlayerReceive(player, FishingPayloads.StartPayload.TYPE)) return false;

        InteractionHand hand;
        if (player.getMainHandItem() == rod || player.getMainHandItem().getItem() instanceof FishingRodItem) {
            hand = InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem() == rod || player.getOffhandItem().getItem() instanceof FishingRodItem) {
            hand = InteractionHand.OFF_HAND;
        } else {
            return false;
        }

        float effectiveLuck = luck + player.getLuck();
        List<ItemStack> preRolled = FishingLoot.rollLoot(level, hook, rod, effectiveLuck, BuiltInLootTables.FISHING);
        FishingCatchTier tier = FishingLoot.classifyTier(preRolled);

        if (tier == FishingCatchTier.JUNK && cfg.isSkipJunk()) {
            FishingLoot.deliverVanillaCatch(player, level, hook, rod, hand, preRolled);
            return true;
        }

        float catchZone = (float) AttributeService.interpolate(
                cfg.getCatchZoneStart(), cfg.getCatchZoneMid(), cfg.getCatchZoneEnd(),
                player.experienceLevel, LifeXpConfig.INSTANCE.getMaxLevel());
        float diff = (float) cfg.getDifficultyScale();
        float fishSpeed = tier.fishSpeed() * diff;
        float tensionRate = tier.tensionRate() * diff;
        int maxDurationMs = tier.durationSec() * 1000;

        long sessionId = SESSION_IDS.getAndIncrement();
        long seed = SEED_RNG.nextLong();
        long now = System.currentTimeMillis();

        FishingSession session = new FishingSession(
                sessionId, player.getUUID(), hook, level, hand, getSelectedSlot(player),
                effectiveLuck, tier, preRolled,
                cfg.getBaseCatchXp(), cfg.getPerfectBonusXp(), cfg.getXpLossOnFail(),
                cfg.getPerfectBonusDropChance(), cfg.isAllowInCreative(),
                cfg.isAbortOnDamage(), cfg.isAnnounceRareCatch(),
                cfg.getWaterLostGraceTicks(), maxDurationMs, now
        );

        SESSIONS.put(player.getUUID(), session);
        HOOK_OWNERS.put(hook.getId(), player.getUUID());

        hook.setDeltaMovement(Vec3.ZERO);
        level.sendParticles(ParticleTypes.SPLASH, hook.getX(), hook.getY() + 0.1, hook.getZ(), 10, 0.2, 0.1, 0.2, 0.05);

        NetworkManager.sendToPlayer(player, new FishingPayloads.StartPayload(
                sessionId, seed, tier.ordinal(), catchZone, fishSpeed, tensionRate, maxDurationMs
        ));
        return true;
    }

    public static void handleFinish(ServerPlayer player, FishingPayloads.FinishPayload payload) {
        if (player == null || payload == null) return;
        FishingSession session = SESSIONS.get(player.getUUID());
        if (session == null || session.finished || session.id != payload.sessionId()) return;

        session.finished = true;
        SESSIONS.remove(player.getUUID(), session);
        HOOK_OWNERS.remove(session.hookEntityId, player.getUUID());

        FishingHook hook = session.hookRef.get();
        ServerLevel level = session.levelRef.get();
        if (!player.isAlive()
                || (!session.allowInCreative && (player.isSpectator() || player.isCreative()))
                || level == null || player.level() != level
                || hook == null || !hook.isAlive() || hook.isRemoved()) {
            discardHook(hook);
            sendAbort(player, session.id, "lifexp.fishing.abort.hook_lost");
            return;
        }

        ItemStack rod = player.getItemInHand(session.rodHand);
        boolean wrongSlot = session.rodHand == InteractionHand.MAIN_HAND && getSelectedSlot(player) != session.startSlot;
        if (rod.isEmpty() || !(rod.getItem() instanceof FishingRodItem) || wrongSlot) {
            discardHook(hook);
            sendAbort(player, session.id, "lifexp.fishing.abort.rod_changed");
            return;
        }

        long elapsed = System.currentTimeMillis() - session.startedAtMs;
        boolean timingValid = elapsed >= 1500L && elapsed <= session.maxDurationMs + 5000L;

        FishingSession.Outcome outcome;
        if (!payload.caught() || !timingValid) {
            outcome = FishingSession.Outcome.FAIL;
        } else if (payload.perfect() && payload.strikesMissed() == 0) {
            outcome = FishingSession.Outcome.PERFECT;
        } else {
            outcome = FishingSession.Outcome.SUCCESS;
        }

        applyOutcome(player, level, hook, rod, session, outcome, Math.max(0, payload.strikesLanded()));
    }

    private static void applyOutcome(
            ServerPlayer player,
            ServerLevel level,
            FishingHook hook,
            ItemStack rod,
            FishingSession session,
            FishingSession.Outcome outcome,
            int strikesLanded
    ) {
        Vec3 bobberPos = hook.position();
        EquipmentSlot slot = session.rodHand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;

        int xpGained = 0;
        long xpLost = 0L;
        boolean bonusDrop = false;
        List<ItemStack> awarded = new ArrayList<>();

        if (outcome == FishingSession.Outcome.FAIL) {
            if (session.xpLossOnFail > 0) {
                xpLost = ExperienceUtils.deductPlayerXp(player, session.xpLossOnFail);
            }
        } else {
            for (ItemStack stack : session.preRolledLoot) {
                if (!stack.isEmpty()) awarded.add(stack.copy());
            }

            if (outcome == FishingSession.Outcome.PERFECT
                    && session.perfectBonusDropChance > 0.0
                    && level.getRandom().nextDouble() < session.perfectBonusDropChance) {
                List<ItemStack> extra = FishingLoot.rollLoot(
                        level, hook, rod, session.luck + 1.0f, BuiltInLootTables.FISHING_TREASURE);
                if (extra.isEmpty()) {
                    extra = FishingLoot.rollLoot(level, hook, rod, session.luck, BuiltInLootTables.FISHING);
                }
                for (ItemStack stack : extra) {
                    if (!stack.isEmpty()) {
                        awarded.add(stack.copy());
                        bonusDrop = true;
                    }
                }
            }

            if (outcome == FishingSession.Outcome.PERFECT) {
                for (ItemStack stack : awarded) {
                    if (FishingLoot.tryUpgradeFishingLootEnchantment(level, stack)) {
                        bonusDrop = true;
                        break;
                    }
                }
            }

            FishingLoot.triggerHookedCriteria(player, rod, hook, awarded);
            FishingLoot.spawnCatchItems(player, level, hook, awarded);

            int strikeBonus = Math.min(strikesLanded, 5) * 2;
            xpGained = session.baseCatchXp + strikeBonus + (outcome == FishingSession.Outcome.PERFECT ? session.perfectBonusXp : 0);
            if (xpGained > 0) {
                ExperienceSourceHelper.IS_FISHING_XP.set(true);
                try {
                    ExperienceUtils.addPlayerTotalXp(player, xpGained);
                    AdvancementService.addFishingXp(player, xpGained);
                } finally {
                    ExperienceSourceHelper.IS_FISHING_XP.set(false);
                }
            }
        }

        rod.hurtAndBreak(1, player, slot);
        discardHook(hook);
        spawnFinishEffects(level, bobberPos, session.tier, outcome);

        String summary = FishingLoot.formatSummary(awarded);
        if (session.announceRareCatch
                && outcome != FishingSession.Outcome.FAIL
                && !summary.isEmpty()
                && (session.tier == FishingCatchTier.RARE
                || (outcome == FishingSession.Outcome.PERFECT && session.tier == FishingCatchTier.TREASURE))) {
            Component msg = MessageUtils.prefixShort()
                    .append(Component.translatable("lifexp.fishing.announce_rare", player.getDisplayName(), summary)
                            .withStyle(ChatFormatting.GOLD));
            for (ServerPlayer other : level.players()) {
//? if >= 26.1 {
                other.sendSystemMessage(msg);
//?} else {
              /*other.displayClientMessage(msg, false);*/
//?}
            }
        }

        if (NetworkManager.canPlayerReceive(player, FishingPayloads.ResultPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new FishingPayloads.ResultPayload(
                    session.id,
                    outcome.ordinal(),
                    session.tier.ordinal(),
                    strikesLanded,
                    xpGained,
                    (int) Math.min(Integer.MAX_VALUE, xpLost),
                    summary,
                    bonusDrop
            ));
        }
    }

    public static void handleAbort(ServerPlayer player, FishingPayloads.ClientAbortPayload payload) {
        if (player == null || payload == null) return;
        FishingSession session = SESSIONS.get(player.getUUID());
        if (session == null || session.finished || session.id != payload.sessionId()) return;
        abort(player, "lifexp.fishing.abort.cancelled", false, true);
    }

    public static void onPlayerDamaged(ServerPlayer player) {
        if (player == null) return;
        FishingSession session = SESSIONS.get(player.getUUID());
        if (session != null && !session.finished && session.abortOnDamage) {
            abort(player, "lifexp.fishing.abort.damaged", true, true);
        }
    }

    public static void onPlayerQuit(ServerPlayer player) {
        if (player != null) abort(player, "lifexp.fishing.abort.disconnect", false, true);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        if (player != null) abort(player, "lifexp.fishing.abort.died", true, true);
    }

    public static void onPlayerChangeDimension(ServerPlayer player) {
        if (player != null) abort(player, "lifexp.fishing.abort.dimension", true, true);
    }

    public static void clearAll() {
        for (FishingSession session : SESSIONS.values()) {
            session.finished = true;
            discardHook(session.hookRef.get());
        }
        SESSIONS.clear();
        HOOK_OWNERS.clear();
    }

    public static void tickServer(MinecraftServer server) {
        if (SESSIONS.isEmpty()) return;
        long now = System.currentTimeMillis();

        for (Map.Entry<UUID, FishingSession> entry : new ArrayList<>(SESSIONS.entrySet())) {
            UUID playerId = entry.getKey();
            FishingSession session = entry.getValue();
            if (session.finished) {
                SESSIONS.remove(playerId, session);
                HOOK_OWNERS.remove(session.hookEntityId, playerId);
                continue;
            }

            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || player.hasDisconnected()) {
                cleanupSilent(session);
                continue;
            }
            if (!player.isAlive()) {
                abort(player, "lifexp.fishing.abort.died", true, true);
                continue;
            }
            if (!session.allowInCreative && (player.isSpectator() || player.isCreative())) {
                abort(player, "lifexp.fishing.abort.gamemode", true, true);
                continue;
            }
            if (now - session.startedAtMs > session.maxDurationMs + 8000L) {
                abort(player, "lifexp.fishing.abort.timeout", true, true);
                continue;
            }

            ServerLevel level = session.levelRef.get();
            FishingHook hook = session.hookRef.get();
            if (level == null || player.level() != level
                    || hook == null || !hook.isAlive() || hook.isRemoved()
                    || player.fishing != hook
                    || hook.distanceToSqr(player) > 1024.0) {
                abort(player, "lifexp.fishing.abort.hook_lost", true, true);
                continue;
            }

            if (hasWaterNearHook(level, hook, session.hookAnchor)) {
                session.outOfWaterTicks = 0;
            } else if (++session.outOfWaterTicks >= session.waterLostGraceTicks) {
                abort(player, "lifexp.fishing.abort.water_lost", true, true);
                continue;
            }

            ItemStack rod = player.getItemInHand(session.rodHand);
            boolean wrongSlot = session.rodHand == InteractionHand.MAIN_HAND && getSelectedSlot(player) != session.startSlot;
            if (rod.isEmpty() || !(rod.getItem() instanceof FishingRodItem) || wrongSlot) {
                abort(player, "lifexp.fishing.abort.rod_changed", true, true);
            }
        }
    }

    private static void abort(ServerPlayer player, String reasonKey, boolean notifyClient, boolean discardHook) {
        FishingSession session = SESSIONS.remove(player.getUUID());
        if (session == null || session.finished) return;
        session.finished = true;
        HOOK_OWNERS.remove(session.hookEntityId, player.getUUID());

        FishingHook hook = session.hookRef.get();
        ServerLevel level = session.levelRef.get();
        if (hook != null && level != null && hook.isAlive()) {
            spawnFinishEffects(level, hook.position(), session.tier, FishingSession.Outcome.FAIL);
        }
        if (discardHook) discardHook(hook);
        if (notifyClient) {
            sendAbort(player, session.id, reasonKey);
            if (reasonKey != null && !reasonKey.isEmpty()) {
                MessageUtils.sendActionBarError(player, reasonKey);
            }
        }
    }

    private static void cleanupSilent(FishingSession session) {
        session.finished = true;
        SESSIONS.remove(session.playerId, session);
        HOOK_OWNERS.remove(session.hookEntityId, session.playerId);
        discardHook(session.hookRef.get());
    }

    private static void sendAbort(ServerPlayer player, long sessionId, String reasonKey) {
        if (NetworkManager.canPlayerReceive(player, FishingPayloads.ServerAbortPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new FishingPayloads.ServerAbortPayload(sessionId, reasonKey));
        }
    }

    private static void discardHook(FishingHook hook) {
        if (hook != null && !hook.isRemoved()) {
            hook.discard();
        }
    }

    private static int getSelectedSlot(Player player) {
//? if >= 26.1 {
        return player.getInventory().getSelectedSlot();
//?} else {
      /*return player.getInventory().selected;*/
//?}
    }

    private static boolean hasWaterNearHook(ServerLevel level, FishingHook hook, Vec3 anchor) {
        if (hook.isInWater()) return true;
        BlockPos pos = hook.blockPosition();
        if (level.getFluidState(pos).is(FluidTags.WATER) || level.getFluidState(pos.below()).is(FluidTags.WATER)) {
            return true;
        }
        BlockPos below = BlockPos.containing(hook.getX(), hook.getY() - 0.35, hook.getZ());
        if (level.getFluidState(below).is(FluidTags.WATER)) return true;
        if (anchor != null) {
            BlockPos anchorPos = BlockPos.containing(anchor.x, anchor.y - 0.15, anchor.z);
            return level.getFluidState(anchorPos).is(FluidTags.WATER)
                    || level.getFluidState(anchorPos.below()).is(FluidTags.WATER);
        }
        return false;
    }

    private static void spawnFinishEffects(ServerLevel level, Vec3 pos, FishingCatchTier tier, FishingSession.Outcome outcome) {
        double x = pos.x;
        double y = pos.y + 0.15;
        double z = pos.z;

        switch (outcome) {
            case PERFECT -> {
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 22, 0.35, 0.25, 0.35, 0.15);
                level.sendParticles(ParticleTypes.END_ROD, x, y + 0.2, z, 14, 0.3, 0.35, 0.3, 0.06);
                if (tier == FishingCatchTier.RARE) {
                    level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 0.3, z, 18, 0.35, 0.35, 0.35, 0.16);
                }
                level.playSound(null, x, y, z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.65f, 1.35f);
            }
            case SUCCESS -> {
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 14, 0.3, 0.2, 0.3, 0.12);
                level.sendParticles(ParticleTypes.BUBBLE_POP, x, y + 0.1, z, 8, 0.25, 0.15, 0.25, 0.05);
                level.playSound(null, x, y, z, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.9f, 1.1f);
            }
            case FAIL -> {
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 8, 0.25, 0.1, 0.25, 0.05);
                level.playSound(null, x, y, z, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.7f, 0.75f);
            }
        }
    }
}
