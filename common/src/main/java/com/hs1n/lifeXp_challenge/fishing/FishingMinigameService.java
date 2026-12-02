package com.hs1n.lifeXp_challenge.fishing;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.fishing.session.FishingEffectsHelper;
import com.hs1n.lifeXp_challenge.fishing.session.FishingLootHelper;
import com.hs1n.lifeXp_challenge.fishing.session.FishingRewardDistributor;
import com.hs1n.lifeXp_challenge.fishing.session.FishingSession;
import com.hs1n.lifeXp_challenge.fishing.session.FishingSessionTickValidator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import com.hs1n.lifeXp_challenge.service.AttributeService;
import com.hs1n.lifeXp_challenge.util.MessageUtils;
import dev.architectury.networking.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Авторитетный серверный менеджер (фасад) сессий ритм-рыбалки.
 * Делегирует хранение снапшота в {@link FishingSession}, лут/тир в {@link FishingLootHelper},
 * серверный тик в {@link FishingSessionTickValidator}, награды в {@link FishingRewardDistributor},
 * а частицы и звуки у поплавка — в {@link FishingEffectsHelper}.
 */
public final class FishingMinigameService {

    private static final AtomicLong SESSION_ID_GEN = new AtomicLong(1L);
    private static final SecureRandom SEED_RANDOM = new SecureRandom();

    private static final Map<UUID, FishingSession> ACTIVE_SESSIONS = new ConcurrentHashMap<>();
    private static final Map<Integer, UUID> HOOK_ENTITY_TO_PLAYER = new ConcurrentHashMap<>();

    private static final FishingSessionTickValidator.SessionActions TICK_ACTIONS =
            new FishingSessionTickValidator.SessionActions() {
                @Override
                public void abortSession(ServerPlayer player, String reasonKey, boolean notifyClient, boolean discardHook) {
                    FishingMinigameService.abortSession(player, reasonKey, notifyClient, discardHook);
                }

                @Override
                public void cleanupSessionWithoutNotify(FishingSession session, boolean discardHook) {
                    FishingMinigameService.cleanupSessionWithoutNotify(session, discardHook);
                }
            };

    private FishingMinigameService() {}

    // ── Проверка активности и якорной позиции для FishingHookMixin ─

    public static boolean isHookInActiveSession(FishingHook hook) {
        if (hook == null || hook.level().isClientSide()) return false;
        UUID owner = HOOK_ENTITY_TO_PLAYER.get(hook.getId());
        if (owner == null) return false;
        FishingSession session = ACTIVE_SESSIONS.get(owner);
        return session != null && !session.finished && session.hookEntityId == hook.getId();
    }

    public static Vec3 getHookAnchorPos(FishingHook hook) {
        if (hook == null || hook.level().isClientSide()) return null;
        UUID owner = HOOK_ENTITY_TO_PLAYER.get(hook.getId());
        if (owner == null) return null;
        FishingSession session = ACTIVE_SESSIONS.get(owner);
        if (session == null || session.finished || session.hookEntityId != hook.getId()) {
            return null;
        }
        return session.hookAnchorPos;
    }

    public static boolean hasActiveSession(UUID playerId) {
        FishingSession session = ACTIVE_SESSIONS.get(playerId);
        return session != null && !session.finished;
    }

    // ── Автозапуск при поклёвке (опциональный флаг autoStartOnBite) ─

    public static void tryAutoStartOnBite(FishingHook hook, int nibble, int luck, boolean hasHookedEntity) {
        if (hook == null || hook.level().isClientSide() || !hook.isAlive() || hook.isRemoved()) return;
        if (hasHookedEntity || nibble <= 0) return;

        FishingMinigameConfig fcfg = LifeXpConfig.INSTANCE.getFishing();
        if (!fcfg.isEnabled() || !fcfg.isAutoStartOnBite()) return;

        Player owner = hook.getPlayerOwner();
        if (!(owner instanceof ServerPlayer player)) return;
        if (hasActiveSession(player.getUUID())) return;

        ItemStack rodStack = player.getMainHandItem();
        if (!(rodStack.getItem() instanceof FishingRodItem)) {
            rodStack = player.getOffhandItem();
            if (!(rodStack.getItem() instanceof FishingRodItem)) {
                return;
            }
        }
        tryStartMinigame(hook, rodStack, nibble, luck, false);
    }

    // ── Точка входа из FishingHookMixin.retrieve ──────────────────

    public static boolean tryStartMinigame(FishingHook hook, ItemStack rodStack, int nibble, int luck, boolean hasHookedEntity) {
        if (hook == null || hook.level().isClientSide() || !hook.isAlive() || hook.isRemoved()) return false;
        if (!(hook.level() instanceof ServerLevel serverLevel)) return false;

        Player owner = hook.getPlayerOwner();
        if (!(owner instanceof ServerPlayer player)) return false;

        // Если уже есть активная сессия — повторный ПКМ прерывает её и не запускает дубль
        if (hasActiveSession(player.getUUID())) {
            abortSession(player, "lifexp.fishing.abort.recast", true, true);
            return true;
        }

        // Ванильные случаи без поклёвки или с зацепленной сущностью не трогаем
        if (hasHookedEntity || nibble <= 0) {
            return false;
        }

        FishingMinigameConfig fcfg = LifeXpConfig.INSTANCE.getFishing();
        if (!fcfg.isEnabled()) {
            return false;
        }

        if (!fcfg.isAllowInCreative() && (player.isSpectator() || player.isCreative())) {
            return false;
        }

        if (!NetworkManager.canPlayerReceive(player, FishingMinigamePayloads.StartFishingMinigamePayload.TYPE)) {
            return false;
        }

        InteractionHand rodHand;
        if (player.getMainHandItem() == rodStack || player.getMainHandItem().getItem() instanceof FishingRodItem) {
            rodHand = InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem() == rodStack || player.getOffhandItem().getItem() instanceof FishingRodItem) {
            rodHand = InteractionHand.OFF_HAND;
        } else {
            return false;
        }

        float effectiveLuck = luck + player.getLuck();
        List<ItemStack> preRolledLoot = FishingLootHelper.rollFishingLoot(
                serverLevel, hook, rodStack, effectiveLuck, BuiltInLootTables.FISHING);

        FishingCatchTier tier = FishingLootHelper.classifyCatchTier(preRolledLoot);
        FishingMinigameConfig.TierPatternConfig tcfg = fcfg.getTierPattern(tier);

        // Если для данного тира мини-игра отключена — выдаём заранее выпавший лут без переброса
        if (!tcfg.isEnabled()) {
            FishingLootHelper.deliverPreRolledVanillaCatch(player, serverLevel, hook, rodStack, rodHand, preRolledLoot);
            return true;
        }

        String environmentKey = FishingLootHelper.detectEnvironment(serverLevel, hook.blockPosition());
        String timbreName = fcfg.getTimbreForEnvironment(environmentKey);

        int maxLevel = LifeXpConfig.INSTANCE.getMaxLevel();
        int playerLevel = player.experienceLevel;
        double perfectWindowMs = AttributeService.interpolate(
                fcfg.getPerfectWindowStartMs(), fcfg.getPerfectWindowMidMs(), fcfg.getPerfectWindowEndMs(),
                playerLevel, maxLevel);
        double goodWindowMs = Math.max(
                perfectWindowMs + 20.0,
                AttributeService.interpolate(
                        fcfg.getGoodWindowStartMs(), fcfg.getGoodWindowMidMs(), fcfg.getGoodWindowEndMs(),
                        playerLevel, maxLevel));

        int laneCount = fcfg.getLaneCount();
        int activeLanes = Math.max(1, Math.min(laneCount, tcfg.getActiveLanes()));

        FishingPatternGenerator.PatternParams patternParams = new FishingPatternGenerator.PatternParams(
                tcfg.getBpm(),
                tcfg.getDurationSec(),
                tcfg.getNoteDensity(),
                tcfg.getSyncopationRatio(),
                tcfg.isTempoChanges(),
                tcfg.getTempoChangeMultiplier(),
                tcfg.getTrapPauseChance(),
                laneCount,
                activeLanes
        );

        long sessionId = SESSION_ID_GEN.getAndIncrement();
        long seed = SEED_RANDOM.nextLong();
        FishingMinigameMode mode = fcfg.selectModeForCatch(seed, tier);
        if (!FishingModeRegistry.isRegistered(mode)) {
            mode = FishingMinigameMode.PIANO;
        }
        double modeExtraParam = (mode == FishingMinigameMode.DUEL)
                ? fcfg.getDuelFeintRatio(tier)
                : 0.0;
        FishingModeHandler modeHandler = FishingModeRegistry.get(mode);
        FishingModeHandler.PatternSummary summary = modeHandler.summarizePattern(seed, patternParams, tier, modeExtraParam);

        FishingMinigameValidator.ValidationConfig valCfg = new FishingMinigameValidator.ValidationConfig(
                perfectWindowMs,
                goodWindowMs,
                fcfg.getComboMultiplierStep(),
                fcfg.getMaxRewardMultiplier(),
                fcfg.getSuccessAccuracyThreshold(),
                fcfg.getPerfectAccuracyThreshold(),
                fcfg.getPerfectComboRatioThreshold(),
                fcfg.getXpLossPerMiss(),
                fcfg.getBaseCatchXp(),
                fcfg.getPerfectBonusXp(),
                fcfg.getMinPressIntervalMs()
        );

        long now = System.currentTimeMillis();
        int countdownMs = fcfg.getStartCountdownSec() * 1000;
        int effectiveTimeout = Math.max(
                fcfg.getSessionTimeoutMs() + countdownMs,
                countdownMs + summary.totalDurationMs() + fcfg.getMaxLatencyToleranceMs() + 5000
        );

        FishingSession session = new FishingSession(
                sessionId,
                player.getUUID(),
                hook,
                serverLevel,
                rodHand,
                FishingSessionTickValidator.getSelectedHotbarSlot(player),
                effectiveLuck,
                seed,
                mode,
                modeExtraParam,
                tier,
                timbreName,
                patternParams,
                valCfg,
                preRolledLoot,
                fcfg.getPerfectBonusDropChance(),
                fcfg.isAllowInCreative(),
                fcfg.isAbortOnDamage(),
                fcfg.isAnnounceRareCatch(),
                countdownMs,
                fcfg.getWaterLostGraceTicks(),
                effectiveTimeout,
                fcfg.getMaxLatencyToleranceMs(),
                now,
                summary.totalDurationMs(),
                summary.lastEventTimeMs()
        );

        ACTIVE_SESSIONS.put(player.getUUID(), session);
        HOOK_ENTITY_TO_PLAYER.put(hook.getId(), player.getUUID());

        hook.setDeltaMovement(Vec3.ZERO);
        FishingEffectsHelper.spawnStartSplash(serverLevel, hook);

        NetworkManager.sendToPlayer(player, new FishingMinigamePayloads.StartFishingMinigamePayload(
                sessionId,
                seed,
                mode.getId(),
                modeExtraParam,
                tier.ordinal(),
                timbreName,
                patternParams,
                perfectWindowMs,
                goodWindowMs,
                fcfg.getComboMultiplierStep(),
                fcfg.getMaxRewardMultiplier(),
                fcfg.getXpLossPerMiss(),
                fcfg.getBaseCatchXp(),
                fcfg.getPerfectBonusXp(),
                fcfg.getNoteScrollTimeMs(),
                countdownMs,
                now
        ));

        return true;
    }

    // ── Обработка C2S Finish и Abort ──────────────────────────────

    public static void handleClientFinish(ServerPlayer player, FishingMinigamePayloads.FinishFishingMinigamePayload payload) {
        if (player == null || payload == null) return;

        FishingSession session = ACTIVE_SESSIONS.get(player.getUUID());
        if (session == null || session.finished || session.sessionId != payload.sessionId()) {
            return;
        }

        session.finished = true;
        ACTIVE_SESSIONS.remove(player.getUUID(), session);
        HOOK_ENTITY_TO_PLAYER.remove(session.hookEntityId, player.getUUID());

        FishingHook hook = session.hookRef.get();
        ServerLevel sessionLevel = session.levelRef.get();

        if (!player.isAlive() || (!session.allowInCreative && (player.isSpectator() || player.isCreative()))
                || sessionLevel == null || player.level() != sessionLevel
                || hook == null || !hook.isAlive() || hook.isRemoved()) {
            discardHookSafely(hook);
            sendServerAbort(player, session.sessionId, "lifexp.fishing.abort.hook_lost");
            return;
        }

        ItemStack rodStack = player.getItemInHand(session.rodHand);
        if (rodStack.isEmpty() || !(rodStack.getItem() instanceof FishingRodItem)
                || (session.rodHand == InteractionHand.MAIN_HAND
                && FishingSessionTickValidator.getSelectedHotbarSlot(player) != session.initialSelectedSlot)) {
            discardHookSafely(hook);
            sendServerAbort(player, session.sessionId, "lifexp.fishing.abort.rod_changed");
            return;
        }

        long effectivePatternStartMs = session.startedAtMs + session.countdownMs;
        long serverPatternElapsedMs = System.currentTimeMillis() - effectivePatternStartMs;
        long minAllowedMs = Math.max(1000L, session.lastNoteTimeMs - session.maxLatencyToleranceMs);
        long maxAllowedMs = (long) session.totalPatternDurationMs + session.maxLatencyToleranceMs + 3000L;

        FishingModeHandler modeHandler = FishingModeRegistry.get(session.mode);
        FishingMinigameValidator.ValidationResult result;
        if (serverPatternElapsedMs < minAllowedMs || serverPatternElapsedMs > maxAllowedMs) {
            LifeXpChallenge.LOGGER.warn("[LIFE-XP] Suspicious fishing timing for {} (mode={}): patternElapsed={}ms (countdown={}ms, allowed {}..{}ms)",
                    player.getScoreboardName(), session.mode.getId(), serverPatternElapsedMs, session.countdownMs, minAllowedMs, maxAllowedMs);
            FishingModeHandler.PatternSummary summary = modeHandler.summarizePattern(
                    session.seed, session.patternParams, session.tier, session.modeExtraParam);
            int totalNotes = summary.totalNotes();
            result = new FishingMinigameValidator.ValidationResult(
                    FishingMinigameValidator.FishingOutcome.FAIL,
                    totalNotes, 0, 0, totalNotes, 0, 0, 0.0, 1.0, 0, 0
            );
        } else {
            result = modeHandler.evaluate(
                    session.seed, session.patternParams, session.tier, session.modeExtraParam,
                    payload.inputs(), session.validationConfig);
        }

        FishingRewardDistributor.applyOutcomeAndReward(player, sessionLevel, hook, rodStack, session, result);
    }

    public static void handleClientAbort(ServerPlayer player, FishingMinigamePayloads.ClientAbortFishingPayload payload) {
        if (player == null || payload == null) return;
        FishingSession session = ACTIVE_SESSIONS.get(player.getUUID());
        if (session == null || session.finished || session.sessionId != payload.sessionId()) {
            return;
        }
        abortSession(player, "lifexp.fishing.abort.cancelled", false, true);
    }

    // ── Прерывания, очистка и серверный тик ───────────────────────

    public static void onPlayerDamaged(ServerPlayer player) {
        if (player == null) return;
        FishingSession session = ACTIVE_SESSIONS.get(player.getUUID());
        if (session == null || session.finished) return;
        if (session.abortOnDamage) {
            abortSession(player, "lifexp.fishing.abort.damaged", true, true);
        }
    }

    public static void onPlayerQuit(ServerPlayer player) {
        if (player == null) return;
        abortSession(player, "lifexp.fishing.abort.disconnect", false, true);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        if (player == null) return;
        abortSession(player, "lifexp.fishing.abort.died", true, true);
    }

    public static void onPlayerChangeDimension(ServerPlayer player) {
        if (player == null) return;
        abortSession(player, "lifexp.fishing.abort.dimension", true, true);
    }

    public static void clearAllSessions() {
        for (FishingSession session : ACTIVE_SESSIONS.values()) {
            session.finished = true;
            discardHookSafely(session.hookRef.get());
        }
        ACTIVE_SESSIONS.clear();
        HOOK_ENTITY_TO_PLAYER.clear();
    }

    public static void tickServer(MinecraftServer server) {
        FishingSessionTickValidator.tickServer(server, ACTIVE_SESSIONS, HOOK_ENTITY_TO_PLAYER, TICK_ACTIONS);
    }

    private static void abortSession(ServerPlayer player, String reasonKey, boolean notifyClient, boolean discardHook) {
        FishingSession session = ACTIVE_SESSIONS.remove(player.getUUID());
        if (session == null || session.finished) return;
        session.finished = true;
        HOOK_ENTITY_TO_PLAYER.remove(session.hookEntityId, player.getUUID());

        FishingHook hook = session.hookRef.get();
        ServerLevel level = session.levelRef.get();
        if (hook != null && level != null && hook.isAlive()) {
            FishingEffectsHelper.spawnBobberEffects(level, hook.position(), session.mode, session.timbreName, session.tier,
                    FishingMinigameValidator.FishingOutcome.FAIL);
        }
        if (discardHook) {
            discardHookSafely(hook);
        }
        if (notifyClient) {
            sendServerAbort(player, session.sessionId, reasonKey);
            if (reasonKey != null && !reasonKey.isEmpty()) {
                MessageUtils.sendActionBarError(player, reasonKey);
            }
        }
    }

    private static void cleanupSessionWithoutNotify(FishingSession session, boolean discardHook) {
        session.finished = true;
        ACTIVE_SESSIONS.remove(session.playerId, session);
        HOOK_ENTITY_TO_PLAYER.remove(session.hookEntityId, session.playerId);
        if (discardHook) {
            discardHookSafely(session.hookRef.get());
        }
    }

    private static void sendServerAbort(ServerPlayer player, long sessionId, String reasonKey) {
        if (NetworkManager.canPlayerReceive(player, FishingMinigamePayloads.ServerAbortFishingPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new FishingMinigamePayloads.ServerAbortFishingPayload(sessionId, reasonKey));
        }
    }

    private static void discardHookSafely(FishingHook hook) {
        if (hook != null && !hook.isRemoved()) {
            hook.discard();
        }
    }
}
