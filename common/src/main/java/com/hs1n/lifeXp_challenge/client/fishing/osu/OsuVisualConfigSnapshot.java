package com.hs1n.lifeXp_challenge.client.fishing.osu;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;

/**
 * Неизменяемый снимок клиентских настроек режима «osu! Circles» на время одной сессии.
 */
public record OsuVisualConfigSnapshot(
        int approachMs,
        int circleRadiusPx,
        String keyPrimary,
        String keySecondary,
        boolean allowPianoKeys
) {
    public static OsuVisualConfigSnapshot capture(FishingMinigameConfig cfg) {
        return new OsuVisualConfigSnapshot(
                cfg.getOsuApproachMs(),
                cfg.getOsuCircleRadiusPx(),
                cfg.getOsuKeyPrimary(),
                cfg.getOsuKeySecondary(),
                cfg.isAllowPianoKeysInOsu()
        );
    }
}
