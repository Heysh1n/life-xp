package com.hs1n.lifeXp_challenge.client.fishing.duel;

import com.hs1n.lifeXp_challenge.config.FishingMinigameConfig;

/**
 * Неизменяемый снимок клиентских визуальных настроек DUEL на время одной сессии
 * (защищает экран от перезагрузки конфига /lifexp reload посреди игры).
 */
public record DuelVisualConfigSnapshot(
        int approachMs,
        double edgeBandWidthPct,
        int minGapMs,
        boolean legacyRings,
        boolean colorblindMode,
        int visualOffsetMs,
        boolean showCenterFish
) {
    public static DuelVisualConfigSnapshot capture(FishingMinigameConfig cfg) {
        return new DuelVisualConfigSnapshot(
                cfg.getDuelApproachMs(),
                cfg.getDuelEdgeBandWidthPct(),
                cfg.getDuelMinGapMs(),
                cfg.isDuelLegacyRings(),
                cfg.isDuelColorblindMode(),
                cfg.getDuelVisualOffsetMs(),
                cfg.isDuelShowCenterFish()
        );
    }
}
