package com.hs1n.lifeXp_challenge.fishing;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import com.hs1n.lifeXp_challenge.registry.ModItems;
import com.hs1n.lifeXp_challenge.service.AdvancementService;
import com.hs1n.lifeXp_challenge.service.AttributeService;
import com.hs1n.lifeXp_challenge.util.ExperienceSourceHelper;
import com.hs1n.lifeXp_challenge.util.ExperienceUtils;
import com.hs1n.lifeXp_challenge.util.MessageUtils;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
//? if >= 26.2 {
import net.minecraft.advancements.triggers.CriteriaTriggers;
//?} else {
/*import net.minecraft.advancements.CriteriaTriggers;*/
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Авторитетный серверный менеджер сессий ритм-рыбалки.
 * Отвечает за запуск сессии при поклёвке, хранение снапшота параметров и лута,
 * заморозку и мягкую проверку воды у поплавка, обратный отсчёт, обработку прерываний,
 * проверку результатов и выдачу наград (включая мгновенную выдачу без переброса при отключении тира).
 */
public final class FishingMinigameService {

    private static final AtomicLong SESSION_ID_GEN = new AtomicLong(1L);
    private static final SecureRandom SEED_RANDOM = new SecureRandom();

    private static final Map<UUID, FishingSession> ACTIVE_SESSIONS = new ConcurrentHashMap<>();
    private static final Map<Integer, UUID> HOOK_ENTITY_TO_PLAYER = new ConcurrentHashMap<>();

    private static final Set<Item> KNOWN_JUNK_ITEMS = Set.of(
            Items.LILY_PAD,
            Items.BOWL,
            Items.FISHING_ROD,
            Items.LEATHER,
            Items.LEATHER_BOOTS,
            Items.ROTTEN_FLESH,
            Items.STICK,
            Items.STRING,
            Items.POTION,
            Items.BONE,
            Items.INK_SAC,
            Items.TRIPWIRE_HOOK,
            Items.BAMBOO
    );

    private FishingMinigameService() {}

    /**
     * Неизменяемый снапшот активной сессии: устойчив к перезагрузке конфига во время игры и отсчёта.
     */
    private static final class FishingSession {
        final long sessionId;
        final UUID playerId;
        final int hookEntityId;
        final Vec3 hookAnchorPos;
        final WeakReference<FishingHook> hookRef;
        final WeakReference<ServerLevel> levelRef;
        final InteractionHand rodHand;
        final int initialSelectedSlot;
        final float hookLuck;
        final long seed;
        final FishingMinigameMode mode;
        final double modeExtraParam;
        final FishingCatchTier tier;
        final String timbreName;
        final FishingPatternGenerator.PatternParams patternParams;
        final FishingMinigameValidator.ValidationConfig validationConfig;
        final List<ItemStack> preRolledLoot;
        final double perfectBonusDropChance;
        final boolean allowInCreative;
        final boolean abortOnDamage;
        final boolean announceRareCatch;
        final int countdownMs;
        final int waterLostGraceTicks;
        final int sessionTimeoutMs;
        final int maxLatencyToleranceMs;
        final long startedAtMs;
        final int totalPatternDurationMs;
        final int lastNoteTimeMs;
        int outOfWaterStreakTicks = 0;
        volatile boolean finished = false;

        FishingSession(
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

    // ── Хелперы совместимости версий (Stonecutter) ────────────────

    private static int getSelectedHotbarSlot(Player player) {
//? if >= 26.1 {
        return player.getInventory().getSelectedSlot();
//?} else {
      /*return player.getInventory().selected;*/
//?}
    }

    private static void playWorldSound(ServerLevel level, double x, double y, double z,
                                       SoundEvent sound, SoundSource source, float volume, float pitch) {
        level.playSound((Player) null, x, y, z, sound, source, volume, pitch);
    }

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

    /**
     * Пытается перехватить вытаскивание поплавка при поклёвке и запустить ритм-мини-игру
     * (или сразу выдать заранее определённый лут без переброса, если мини-игра отключена для этого тира).
     *
     * @return true, если перехват выполнен (ванильный retrieve отменяется, возвращается 0);
     *         false, если должна сработать обычная ванильная рыбалка.
     */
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

        // Глобальный выключатель мини-игры — ванильная рыбалка
        FishingMinigameConfig fcfg = LifeXpConfig.INSTANCE.getFishing();
        if (!fcfg.isEnabled()) {
            return false;
        }

        // Режимы creative и spectator — пропускаем мини-игру (ваниль), если не включён allowInCreative
        if (!fcfg.isAllowInCreative() && (player.isSpectator() || player.isCreative())) {
            return false;
        }

        // Проверка, что клиент поддерживает пакет старта мини-игры (без мода — чистая ваниль)
        if (!NetworkManager.canPlayerReceive(player, FishingMinigamePayloads.StartFishingMinigamePayload.TYPE)) {
            return false;
        }

        // Определяем руку с удочкой
        InteractionHand rodHand;
        if (player.getMainHandItem() == rodStack || player.getMainHandItem().getItem() instanceof FishingRodItem) {
            rodHand = InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem() == rodStack || player.getOffhandItem().getItem() instanceof FishingRodItem) {
            rodHand = InteractionHand.OFF_HAND;
        } else {
            return false;
        }

        // Заранее определяем лут по стандартной таблице рыбалки (с Luck of the Sea, open water, Anomaly Angler)
        float effectiveLuck = luck + player.getLuck();
        List<ItemStack> preRolledLoot = rollFishingLoot(serverLevel, hook, rodStack, effectiveLuck, BuiltInLootTables.FISHING);

        // Определяем тир улова (даже если лут пустой или нестандартный — безопасный fallback)
        FishingCatchTier tier = classifyCatchTier(preRolledLoot);
        FishingMinigameConfig.TierPatternConfig tcfg = fcfg.getTierPattern(tier);

        // Если для данного тира (например, JUNK) мини-игра отключена:
        // выдаём УЖЕ ВЫПАВШИЙ лут без переброса (как ванильный Success без бонусов) и отменяем ванильный retrieve!
        if (!tcfg.isEnabled()) {
            deliverPreRolledVanillaCatch(player, serverLevel, hook, rodStack, rodHand, preRolledLoot);
            return true;
        }

        // Определяем окружение и тембр
        String environmentKey = detectEnvironment(serverLevel, hook.blockPosition());
        String timbreName = fcfg.getTimbreForEnvironment(environmentKey);

        // Вычисляем окна попаданий с масштабированием по уровню XP игрока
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
                getSelectedHotbarSlot(player),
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

        // Замораживаем скорость поплавка с первого же тика
        hook.setDeltaMovement(Vec3.ZERO);

        // Небольшой всплеск на поплавке при начале дуэли
        serverLevel.sendParticles(ParticleTypes.SPLASH, hook.getX(), hook.getY() + 0.1, hook.getZ(), 10, 0.2, 0.1, 0.2, 0.05);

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

    /**
     * Мгновенная выдача заранее определённого лута (когда мини-игра отключена для выпавшего тира).
     * Полностью воспроизводит ванильный retrieve без бонусов мини-игры и без переброса loot table.
     */
    private static void deliverPreRolledVanillaCatch(
            ServerPlayer player,
            ServerLevel level,
            FishingHook hook,
            ItemStack rodStack,
            InteractionHand rodHand,
            List<ItemStack> preRolledLoot
    ) {
        List<ItemStack> awarded = new ArrayList<>();
        for (ItemStack s : preRolledLoot) {
            if (!s.isEmpty()) {
                awarded.add(s.copy());
            }
        }

        CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, rodStack, hook, awarded);

        for (ItemStack stack : awarded) {
            ItemEntity itemEntity = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), stack);
            double dx = player.getX() - hook.getX();
            double dy = player.getY() - hook.getY();
            double dz = player.getZ() - hook.getZ();
            itemEntity.setDeltaMovement(
                    dx * 0.1,
                    dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08,
                    dz * 0.1
            );
            level.addFreshEntity(itemEntity);

            if (stack.is(ItemTags.FISHES)) {
                player.awardStat(Stats.FISH_CAUGHT, 1);
            }
        }

        // Ванильная сфера опыта (1–6 XP) с тегом fishing для достижения Master Angler
        ExperienceSourceHelper.IS_FISHING_XP.set(true);
        try {
            int vanillaXp = level.getRandom().nextInt(6) + 1;
            level.addFreshEntity(new ExperienceOrb(
                    level, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, vanillaXp));
        } finally {
            ExperienceSourceHelper.IS_FISHING_XP.set(false);
        }

        EquipmentSlot slot = rodHand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        rodStack.hurtAndBreak(1, player, slot);
        discardHookSafely(hook);
    }

    // ── Обработка C2S Finish ──────────────────────────────────────

    public static void handleClientFinish(ServerPlayer player, FishingMinigamePayloads.FinishFishingMinigamePayload payload) {
        if (player == null || payload == null) return;

        FishingSession session = ACTIVE_SESSIONS.get(player.getUUID());
        if (session == null || session.finished || session.sessionId != payload.sessionId()) {
            // Finish без Start, устаревшая сессия или повторный пакет — молча игнорируем
            return;
        }

        // Атомарно снимаем сессию, чтобы исключить повторный Finish
        session.finished = true;
        ACTIVE_SESSIONS.remove(player.getUUID(), session);
        HOOK_ENTITY_TO_PLAYER.remove(session.hookEntityId, player.getUUID());

        FishingHook hook = session.hookRef.get();
        ServerLevel sessionLevel = session.levelRef.get();

        // Финальная проверка состояния игрока и поплавка
        if (!player.isAlive() || (!session.allowInCreative && (player.isSpectator() || player.isCreative()))
                || sessionLevel == null || player.level() != sessionLevel
                || hook == null || !hook.isAlive() || hook.isRemoved()) {
            discardHookSafely(hook);
            sendServerAbort(player, session.sessionId, "lifexp.fishing.abort.hook_lost");
            return;
        }

        ItemStack rodStack = player.getItemInHand(session.rodHand);
        if (rodStack.isEmpty() || !(rodStack.getItem() instanceof FishingRodItem)
                || (session.rodHand == InteractionHand.MAIN_HAND && getSelectedHotbarSlot(player) != session.initialSelectedSlot)) {
            discardHookSafely(hook);
            sendServerAbort(player, session.sessionId, "lifexp.fishing.abort.rod_changed");
            return;
        }

        // Проверка серверного времени с учётом обратного отсчёта (таймлайн паттерна стартует в startedAtMs + countdownMs)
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

        applyOutcomeAndReward(player, sessionLevel, hook, rodStack, session, result);
    }

    // ── Обработка C2S Abort (Esc / сдался) ────────────────────────

    public static void handleClientAbort(ServerPlayer player, FishingMinigamePayloads.ClientAbortFishingPayload payload) {
        if (player == null || payload == null) return;
        FishingSession session = ACTIVE_SESSIONS.get(player.getUUID());
        if (session == null || session.finished || session.sessionId != payload.sessionId()) {
            return;
        }
        abortSession(player, "lifexp.fishing.abort.cancelled", false, true);
    }

    // ── Прерывания и граничные случаи ─────────────────────────────

    public static void onPlayerDamaged(ServerPlayer player) {
        if (player == null) return;
        FishingSession session = ACTIVE_SESSIONS.get(player.getUUID());
        if (session == null || session.finished) return;
        if (session.abortOnDamage) {
            // При прерывании от урона рыба срывается, но XP-штраф за обрыв не берётся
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

    /**
     * Мягкая проверка наличия воды у поплавка:
     * учитывает isInWater(), текущий блок, блок ниже и небольшой вертикальный допуск (0.35 блока),
     * чтобы качание на поверхности и течение не вызывали ложных обрывов.
     */
    private static boolean hasWaterNearHook(ServerLevel level, FishingHook hook, Vec3 anchorPos) {
        if (hook.isInWater()) {
            return true;
        }
        BlockPos pos = hook.blockPosition();
        if (level.getFluidState(pos).is(FluidTags.WATER)
                || level.getFluidState(pos.below()).is(FluidTags.WATER)) {
            return true;
        }
        BlockPos slightBelow = BlockPos.containing(hook.getX(), hook.getY() - 0.35, hook.getZ());
        if (level.getFluidState(slightBelow).is(FluidTags.WATER)) {
            return true;
        }
        if (anchorPos != null) {
            BlockPos anchorBlock = BlockPos.containing(anchorPos.x, anchorPos.y - 0.15, anchorPos.z);
            if (level.getFluidState(anchorBlock).is(FluidTags.WATER)
                    || level.getFluidState(anchorBlock.below()).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Серверный тик: контролирует таймауты, наличие поплавка, мягкую проверку воды с grace-периодом,
     * удочки и режима игры.
     */
    public static void tickServer(MinecraftServer server) {
        if (ACTIVE_SESSIONS.isEmpty()) return;

        long now = System.currentTimeMillis();
        List<Map.Entry<UUID, FishingSession>> snapshot = new ArrayList<>(ACTIVE_SESSIONS.entrySet());

        for (Map.Entry<UUID, FishingSession> entry : snapshot) {
            UUID playerId = entry.getKey();
            FishingSession session = entry.getValue();
            if (session.finished) {
                ACTIVE_SESSIONS.remove(playerId, session);
                HOOK_ENTITY_TO_PLAYER.remove(session.hookEntityId, playerId);
                continue;
            }

            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || player.hasDisconnected()) {
                cleanupSessionWithoutNotify(session, true);
                continue;
            }

            if (!player.isAlive()) {
                abortSession(player, "lifexp.fishing.abort.died", true, true);
                continue;
            }

            if (!session.allowInCreative && (player.isSpectator() || player.isCreative())) {
                abortSession(player, "lifexp.fishing.abort.gamemode", true, true);
                continue;
            }

            if (now - session.startedAtMs > session.sessionTimeoutMs) {
                abortSession(player, "lifexp.fishing.abort.timeout", true, true);
                continue;
            }

            ServerLevel sessionLevel = session.levelRef.get();
            FishingHook hook = session.hookRef.get();
            if (sessionLevel == null || player.level() != sessionLevel
                    || hook == null || !hook.isAlive() || hook.isRemoved()
                    || player.fishing != hook
                    || hook.distanceToSqr(player) > 1024.0) {
                abortSession(player, "lifexp.fishing.abort.hook_lost", true, true);
                continue;
            }

            // Мягкая проверка воды с grace-периодом (N тиков подряд вне воды)
            if (hasWaterNearHook(sessionLevel, hook, session.hookAnchorPos)) {
                session.outOfWaterStreakTicks = 0;
            } else {
                session.outOfWaterStreakTicks++;
                if (session.outOfWaterStreakTicks >= session.waterLostGraceTicks) {
                    abortSession(player, "lifexp.fishing.abort.water_lost", true, true);
                    continue;
                }
            }

            // Проверка, что удочка всё ещё в той же руке / слоте и не сломалась
            ItemStack rodStack = player.getItemInHand(session.rodHand);
            boolean wrongSlot = session.rodHand == InteractionHand.MAIN_HAND
                    && getSelectedHotbarSlot(player) != session.initialSelectedSlot;
            if (rodStack.isEmpty() || !(rodStack.getItem() instanceof FishingRodItem) || wrongSlot) {
                abortSession(player, "lifexp.fishing.abort.rod_changed", true, true);
            }
        }
    }

    private static void abortSession(ServerPlayer player, String reasonKey, boolean notifyClient, boolean discardHook) {
        FishingSession session = ACTIVE_SESSIONS.remove(player.getUUID());
        if (session == null || session.finished) return;
        session.finished = true;
        HOOK_ENTITY_TO_PLAYER.remove(session.hookEntityId, player.getUUID());

        FishingHook hook = session.hookRef.get();
        ServerLevel level = session.levelRef.get();
        if (hook != null && level != null && hook.isAlive()) {
            spawnBobberEffects(level, hook.position(), session.mode, session.timbreName, session.tier,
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

    // ── Выдача наград, XP и эффектов ──────────────────────────────

    private static void applyOutcomeAndReward(
            ServerPlayer player,
            ServerLevel level,
            FishingHook hook,
            ItemStack rodStack,
            FishingSession session,
            FishingMinigameValidator.ValidationResult result
    ) {
        Vec3 bobberPos = hook.position();
        EquipmentSlot slot = session.rodHand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;

        // 1. Применяем штраф XP за промахи (никогда ниже 0)
        long actualXpLost = 0L;
        if (result.xpLost() > 0) {
            actualXpLost = ExperienceUtils.deductPlayerXp(player, result.xpLost());
        }

        // 2. Выдача улова и бонусного XP
        List<ItemStack> awarded = new ArrayList<>();
        boolean upgradedDrop = false;

        if (result.outcome() != FishingMinigameValidator.FishingOutcome.FAIL) {
            for (ItemStack s : session.preRolledLoot) {
                if (!s.isEmpty()) {
                    awarded.add(s.copy());
                }
            }

            // На Perfect — апгрейд улова на ступень (дополнительный дроп сокровища)
            if (result.outcome() == FishingMinigameValidator.FishingOutcome.PERFECT
                    && session.perfectBonusDropChance > 0.0
                    && level.getRandom().nextDouble() < session.perfectBonusDropChance) {
                List<ItemStack> bonus = rollFishingLoot(level, hook, rodStack, session.hookLuck + 1.0f, BuiltInLootTables.FISHING_TREASURE);
                if (bonus.isEmpty()) {
                    bonus = rollFishingLoot(level, hook, rodStack, session.hookLuck, BuiltInLootTables.FISHING);
                }
                for (ItemStack b : bonus) {
                    if (!b.isEmpty()) {
                        awarded.add(b.copy());
                        upgradedDrop = true;
                    }
                }
            }

            // Триггер ванильных достижений рыбалки
            CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, rodStack, hook, awarded);

            // Выбрасываем предметы от поплавка к игроку (как в ванильном FishingHook.retrieve)
            for (ItemStack stack : awarded) {
                ItemEntity itemEntity = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), stack);
                double dx = player.getX() - hook.getX();
                double dy = player.getY() - hook.getY();
                double dz = player.getZ() - hook.getZ();
                itemEntity.setDeltaMovement(
                        dx * 0.1,
                        dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08,
                        dz * 0.1
                );
                level.addFreshEntity(itemEntity);

                if (stack.is(ItemTags.FISHES)) {
                    player.awardStat(Stats.FISH_CAUGHT, 1);
                }
            }

            // Бонусный XP напрямую игроку с учётом прогресса достижения Master Angler
            if (result.xpGained() > 0) {
                ExperienceSourceHelper.IS_FISHING_XP.set(true);
                try {
                    ExperienceUtils.addPlayerTotalXp(player, result.xpGained());
                    AdvancementService.addFishingXp(player, result.xpGained());
                } finally {
                    ExperienceSourceHelper.IS_FISHING_XP.set(false);
                }
            }
        }

        // Расходуем 1 прочность удочки и убираем поплавок
        rodStack.hurtAndBreak(1, player, slot);
        discardHookSafely(hook);

        // Эффекты у поплавка для всех игроков рядом
        spawnBobberEffects(level, bobberPos, session.mode, session.timbreName, session.tier, result.outcome());

        // Опциональное оповещение о редком улове (флаг в конфиге, по умолчанию выключено)
        String caughtSummary = formatCaughtSummary(awarded);
        if (session.announceRareCatch
                && result.outcome() != FishingMinigameValidator.FishingOutcome.FAIL
                && (session.tier == FishingCatchTier.RARE
                    || (result.outcome() == FishingMinigameValidator.FishingOutcome.PERFECT && session.tier == FishingCatchTier.TREASURE))
                && !caughtSummary.isEmpty()) {
            Component announcement = MessageUtils.prefixShort()
                    .append(Component.translatable("lifexp.fishing.announce_rare",
                            player.getDisplayName(), caughtSummary).withStyle(ChatFormatting.GOLD));
            for (ServerPlayer other : level.players()) {
//? if >= 26.1 {
                other.sendSystemMessage(announcement);
//?} else {
              /*other.displayClientMessage(announcement, false);*/
//?}
            }
        }

        // Отправляем игроку авторитетный результат для экрана итогов
        if (NetworkManager.canPlayerReceive(player, FishingMinigamePayloads.FishingMinigameResultPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new FishingMinigamePayloads.FishingMinigameResultPayload(
                    session.sessionId,
                    result.outcome().ordinal(),
                    session.tier.ordinal(),
                    result.totalNotes(),
                    result.perfectCount(),
                    result.goodCount(),
                    result.missCount(),
                    result.maxCombo(),
                    result.accuracy(),
                    result.rewardMultiplier(),
                    result.xpGained(),
                    (int) Math.min(Integer.MAX_VALUE, actualXpLost),
                    caughtSummary,
                    upgradedDrop
            ));
        }
    }

    // ── Эффекты для окружающих игроков у поплавка ─────────────────

    private static void spawnBobberEffects(
            ServerLevel level,
            Vec3 pos,
            FishingMinigameMode mode,
            String timbreName,
            FishingCatchTier tier,
            FishingMinigameValidator.FishingOutcome outcome
    ) {
        double x = pos.x;
        double y = pos.y + 0.15;
        double z = pos.z;

        SoundEvent timbre = FishingSoundTimbre.resolveNoteSound(timbreName);

        switch (outcome) {
            case PERFECT -> {
                boolean isHighTier = (tier == FishingCatchTier.RARE || tier == FishingCatchTier.TREASURE);
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, isHighTier ? 28 : 18, 0.35, 0.25, 0.35, 0.15);
                level.sendParticles(ParticleTypes.BUBBLE_POP, x, y + 0.1, z, 14, 0.3, 0.2, 0.3, 0.08);
                level.sendParticles(ParticleTypes.NOTE, x, y + 0.5, z, isHighTier ? 10 : 6, 0.45, 0.35, 0.45, 1.0);
                level.sendParticles(ParticleTypes.END_ROD, x, y + 0.2, z, isHighTier ? 18 : 10, 0.35, 0.4, 0.35, 0.07);
                if (mode == FishingMinigameMode.DUEL) {
                    // Отличающиеся яркие частицы парирования и триумфальный аккорд для Perfect в режиме DUEL
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y + 0.35, z, isHighTier ? 24 : 16, 0.45, 0.35, 0.45, 0.15);
                    level.sendParticles(ParticleTypes.FIREWORK, x, y + 0.4, z, isHighTier ? 16 : 10, 0.35, 0.35, 0.35, 0.12);
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(15));
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(19));
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(22));
                } else {
                    playWorldSound(level, x, y, z, timbre, SoundSource.RECORDS, 1.0f, FishingPatternGenerator.notePitch(18));
                    playWorldSound(level, x, y, z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.RECORDS, 0.9f, FishingPatternGenerator.notePitch(22));
                }
                if (tier == FishingCatchTier.RARE) {
                    level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 0.3, z, 20, 0.4, 0.4, 0.4, 0.18);
                }
            }
            case SUCCESS -> {
                boolean isHighTier = (tier == FishingCatchTier.RARE || tier == FishingCatchTier.TREASURE);
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 16, 0.3, 0.2, 0.3, 0.12);
                level.sendParticles(ParticleTypes.BUBBLE_POP, x, y + 0.1, z, 10, 0.25, 0.15, 0.25, 0.05);
                level.sendParticles(ParticleTypes.NOTE, x, y + 0.45, z, isHighTier ? 6 : 3, 0.35, 0.25, 0.35, 1.0);
                if (isHighTier) {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, 10, 0.35, 0.3, 0.35, 0.05);
                }
                playWorldSound(level, x, y, z, timbre, SoundSource.RECORDS, 0.9f, FishingPatternGenerator.notePitch(15));
            }
            case FAIL -> {
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 8, 0.25, 0.1, 0.25, 0.05);
                playWorldSound(level, x, y, z, FishingSoundTimbre.missSound(), SoundSource.RECORDS, 0.7f, FishingPatternGenerator.notePitch(4));
            }
        }
    }

    // ── Определение лута, тира и окружения ────────────────────────

    private static List<ItemStack> rollFishingLoot(
            ServerLevel level,
            FishingHook hook,
            ItemStack rodStack,
            float effectiveLuck,
            net.minecraft.resources.ResourceKey<LootTable> tableKey
    ) {
        try {
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, hook.position())
                    .withParameter(LootContextParams.TOOL, rodStack.copy())
                    .withParameter(LootContextParams.THIS_ENTITY, hook)
                    .withLuck(effectiveLuck)
                    .create(LootContextParamSets.FISHING);

            LootTable table = level.getServer().reloadableRegistries().getLootTable(tableKey);
            List<ItemStack> rolled = table.getRandomItems(params);
            if (rolled == null || rolled.isEmpty()) {
                return Collections.emptyList();
            }
            List<ItemStack> copy = new ArrayList<>(rolled.size());
            for (ItemStack s : rolled) {
                if (!s.isEmpty()) {
                    copy.add(s.copy());
                }
            }
            return copy;
        } catch (Exception e) {
            LifeXpChallenge.LOGGER.warn("[LIFE-XP] Failed to pre-roll fishing loot table {}", tableKey, e);
            return Collections.emptyList();
        }
    }

    private static FishingCatchTier classifyCatchTier(List<ItemStack> loot) {
        if (loot == null || loot.isEmpty()) {
            return FishingCatchTier.COMMON_FISH;
        }
        FishingCatchTier best = FishingCatchTier.JUNK;
        boolean matchedAny = false;

        for (ItemStack stack : loot) {
            if (stack.isEmpty()) continue;
            FishingCatchTier t = classifySingleStack(stack);
            if (!matchedAny || t.ordinal() > best.ordinal()) {
                best = t;
                matchedAny = true;
            }
        }
        return matchedAny ? best : FishingCatchTier.COMMON_FISH;
    }

    private static FishingCatchTier classifySingleStack(ItemStack stack) {
        Item item = stack.getItem();

        // Аномальные предметы мода LIFE-XP и топовые сокровища -> RARE
        if (item == ModItems.LIFE_BOTTLE.get()
                || item == ModItems.DYNAMIC_XP_BOTTLE.get()
                || item == ModItems.SHIELD_CORE.get()
                || item == Items.ENCHANTED_BOOK
                || item == Items.NAUTILUS_SHELL) {
            return FishingCatchTier.RARE;
        }

        // Зачарованные предметы или классические сокровища -> TREASURE
        ItemEnchantments enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!enchants.isEmpty() || item == Items.NAME_TAG || item == Items.SADDLE || item == Items.BOW) {
            return FishingCatchTier.TREASURE;
        }

        // Обычная рыба -> COMMON_FISH
        if (stack.is(ItemTags.FISHES)) {
            return FishingCatchTier.COMMON_FISH;
        }

        // Известный мусор -> JUNK
        if (KNOWN_JUNK_ITEMS.contains(item)) {
            return FishingCatchTier.JUNK;
        }

        // Неизвестный/модовый лут -> безопасный тир COMMON_FISH
        return FishingCatchTier.COMMON_FISH;
    }

    private static String detectEnvironment(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);

        if ((!level.canSeeSky(pos.above()) && pos.getY() < 55)
                || biome.is(Biomes.DRIPSTONE_CAVES)
                || biome.is(Biomes.LUSH_CAVES)) {
            return "cave";
        }

        if (biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP)) {
            return "swamp";
        }

        if (biome.is(Biomes.WARM_OCEAN)
                || biome.is(Biomes.LUKEWARM_OCEAN)
                || biome.is(Biomes.DEEP_LUKEWARM_OCEAN)
                || biome.is(BiomeTags.IS_JUNGLE)) {
            return "warm_water";
        }

        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN)) {
            return "ocean";
        }

        if (biome.is(BiomeTags.IS_RIVER)) {
            return "river";
        }

        return "default";
    }

    private static String formatCaughtSummary(List<ItemStack> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(s.getHoverName().getString());
            if (s.getCount() > 1) {
                sb.append(" x").append(s.getCount());
            }
        }
        String str = sb.toString();
        return str.length() > 240 ? str.substring(0, 237) + "..." : str;
    }
}
