package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameMode;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import net.minecraft.client.gui.screens.Screen;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Клиентская фабрика экранов по режиму мини-игры.
 * Если клиент получает неизвестный режим, возвращает null (безопасный пропуск без падения).
 */
public final class ClientFishingScreenFactory {

    private static final Map<FishingMinigameMode, Function<FishingMinigamePayloads.StartFishingMinigamePayload, Screen>> FACTORIES =
            new EnumMap<>(FishingMinigameMode.class);

    static {
        register(FishingMinigameMode.PIANO, FishingMinigameScreen::new);
        register(FishingMinigameMode.OSU_CIRCLES, OsuFishingScreen::new);
        register(FishingMinigameMode.DUEL, DuelFishingScreen::new);
    }

    private ClientFishingScreenFactory() {}

    public static void register(FishingMinigameMode mode, Function<FishingMinigamePayloads.StartFishingMinigamePayload, Screen> factory) {
        if (mode != null && factory != null) {
            FACTORIES.put(mode, factory);
        }
    }

    public static Screen create(FishingMinigamePayloads.StartFishingMinigamePayload payload) {
        if (payload == null) return null;
        FishingMinigameMode mode = FishingMinigameMode.fromId(payload.modeId());
        if (mode == null) {
            LifeXpChallenge.LOGGER.warn("[LIFE-XP] Unknown fishing minigame mode '{}' received from server. Skipping safely.", payload.modeId());
            return null;
        }
        Function<FishingMinigamePayloads.StartFishingMinigamePayload, Screen> factory = FACTORIES.get(mode);
        if (factory == null) {
            LifeXpChallenge.LOGGER.warn("[LIFE-XP] No client screen registered for fishing mode '{}'. Skipping safely.", mode.getId());
            return null;
        }
        return factory.apply(payload);
    }
}
