package com.hs1n.lifeXp_challenge.fishing.session;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Серверный тик активных сессий:
 * контроль таймаутов, наличия поплавка, мягкой проверки воды с grace-периодом,
 * удочки, слота хотбара и режима игры.
 */
public final class FishingSessionTickValidator {

    public interface SessionActions {
        void abortSession(ServerPlayer player, String reasonKey, boolean notifyClient, boolean discardHook);
        void cleanupSessionWithoutNotify(FishingSession session, boolean discardHook);
    }

    private FishingSessionTickValidator() {}

    public static int getSelectedHotbarSlot(Player player) {
//? if >= 26.1 {
        return player.getInventory().getSelectedSlot();
//?} else {
      /*return player.getInventory().selected;*/
//?}
    }

    /**
     * Мягкая проверка наличия воды у поплавка:
     * учитывает isInWater(), текущий блок, блок ниже и небольшой вертикальный допуск (0.35 блока),
     * чтобы качание на поверхности и течение не вызывали ложных обрывов.
     */
    public static boolean hasWaterNearHook(ServerLevel level, FishingHook hook, Vec3 anchorPos) {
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

    public static void tickServer(
            MinecraftServer server,
            Map<UUID, FishingSession> activeSessions,
            Map<Integer, UUID> hookToPlayer,
            SessionActions actions
    ) {
        if (activeSessions.isEmpty()) return;

        long now = System.currentTimeMillis();
        List<Map.Entry<UUID, FishingSession>> snapshot = new ArrayList<>(activeSessions.entrySet());

        for (Map.Entry<UUID, FishingSession> entry : snapshot) {
            UUID playerId = entry.getKey();
            FishingSession session = entry.getValue();
            if (session.finished) {
                activeSessions.remove(playerId, session);
                hookToPlayer.remove(session.hookEntityId, playerId);
                continue;
            }

            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || player.hasDisconnected()) {
                actions.cleanupSessionWithoutNotify(session, true);
                continue;
            }

            if (!player.isAlive()) {
                actions.abortSession(player, "lifexp.fishing.abort.died", true, true);
                continue;
            }

            if (!session.allowInCreative && (player.isSpectator() || player.isCreative())) {
                actions.abortSession(player, "lifexp.fishing.abort.gamemode", true, true);
                continue;
            }

            if (now - session.startedAtMs > session.sessionTimeoutMs) {
                actions.abortSession(player, "lifexp.fishing.abort.timeout", true, true);
                continue;
            }

            ServerLevel sessionLevel = session.levelRef.get();
            FishingHook hook = session.hookRef.get();
            if (sessionLevel == null || player.level() != sessionLevel
                    || hook == null || !hook.isAlive() || hook.isRemoved()
                    || player.fishing != hook
                    || hook.distanceToSqr(player) > 1024.0) {
                actions.abortSession(player, "lifexp.fishing.abort.hook_lost", true, true);
                continue;
            }

            // Мягкая проверка воды с grace-периодом (N тиков подряд вне воды)
            if (hasWaterNearHook(sessionLevel, hook, session.hookAnchorPos)) {
                session.outOfWaterStreakTicks = 0;
            } else {
                session.outOfWaterStreakTicks++;
                if (session.outOfWaterStreakTicks >= session.waterLostGraceTicks) {
                    actions.abortSession(player, "lifexp.fishing.abort.water_lost", true, true);
                    continue;
                }
            }

            // Проверка, что удочка всё ещё в той же руке / слоте и не сломалась
            ItemStack rodStack = player.getItemInHand(session.rodHand);
            boolean wrongSlot = session.rodHand == InteractionHand.MAIN_HAND
                    && getSelectedHotbarSlot(player) != session.initialSelectedSlot;
            if (rodStack.isEmpty() || !(rodStack.getItem() instanceof FishingRodItem) || wrongSlot) {
                actions.abortSession(player, "lifexp.fishing.abort.rod_changed", true, true);
            }
        }
    }
}
