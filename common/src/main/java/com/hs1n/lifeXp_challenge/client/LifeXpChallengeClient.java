package com.hs1n.lifeXp_challenge.client;

import com.hs1n.lifeXp_challenge.client.hud.LifeXpHudOverlay;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import dev.architectury.event.CompoundEventResult;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;

public class LifeXpChallengeClient {

    public static void init() {
        LifeXpNetworking.registerClientReceiver();
        ClientGuiEvent.RENDER_HUD.register(LifeXpHudOverlay::render);
        LifeXpVisualsClient.register();

        ClientGuiEvent.SET_SCREEN.register(screen -> {
            if (screen instanceof PauseScreen && Minecraft.getInstance().player != null) {
                LifeXpNetworking.sendForceSyncAttributes();
            }
            return CompoundEventResult.pass();
        });

        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> ClientNetworkingHelper.resetServerConfigSync());
    }
}
