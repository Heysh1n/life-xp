package com.hs1n.lifeXp_challenge.client.fishing;

import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;

/**
 * Общий клиентский интерфейс активного экрана ритм-рыбалки (поддерживает PIANO, DUEL и будущие режимы).
 */
public interface ActiveFishingScreen {
    void applyServerResult(FishingMinigamePayloads.FishingMinigameResultPayload result);
    void handleServerAbort(long sessionId);
}
