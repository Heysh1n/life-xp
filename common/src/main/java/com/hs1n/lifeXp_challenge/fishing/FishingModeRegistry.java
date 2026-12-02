package com.hs1n.lifeXp_challenge.fishing;

import java.util.EnumMap;
import java.util.Map;

/**
 * Реестр серверных/общих обработчиков режимов ритм-рыбалки.
 */
public final class FishingModeRegistry {

    private static final Map<FishingMinigameMode, FishingModeHandler> HANDLERS = new EnumMap<>(FishingMinigameMode.class);

    static {
        register(PianoModeHandler.INSTANCE);
        register(OsuModeHandler.INSTANCE);
        register(DuelModeHandler.INSTANCE);
    }

    private FishingModeRegistry() {}

    public static void register(FishingModeHandler handler) {
        if (handler != null) {
            HANDLERS.put(handler.getMode(), handler);
        }
    }

    public static FishingModeHandler get(FishingMinigameMode mode) {
        if (mode == null) {
            return PianoModeHandler.INSTANCE;
        }
        return HANDLERS.getOrDefault(mode, PianoModeHandler.INSTANCE);
    }

    public static boolean isRegistered(FishingMinigameMode mode) {
        return mode != null && HANDLERS.containsKey(mode);
    }
}
