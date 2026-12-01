package com.hs1n.lifeXp_challenge.client;

import com.hs1n.lifeXp_challenge.client.fishing.FishingKeyMappings;
import com.hs1n.lifeXp_challenge.client.hud.LifeXpHudOverlay;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;

public class LifeXpChallengeClient {

    public static void registerKeyMappings() {
        FishingKeyMappings.register();
    }

    public static void init() {
        // Регистрируем клавиши (если ещё не зарегистрированы на раннем этапе конструктора загрузчика)
        FishingKeyMappings.register();

        // Регистрируем получатель пакетов Kill Streak и мини-игры рыбалки
        LifeXpNetworking.registerClientReceiver();

        // Регистрируем HUD-оверлей
        ClientGuiEvent.RENDER_HUD.register(LifeXpHudOverlay::render);
        LifeXpVisualsClient.register();

        ClientGuiEvent.SET_SCREEN.register(screen -> {
            if (screen instanceof net.minecraft.client.gui.screens.PauseScreen && net.minecraft.client.Minecraft.getInstance().player != null) {
                LifeXpNetworking.sendForceSyncAttributes();
            }
            return dev.architectury.event.CompoundEventResult.pass();
        });

        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> ClientNetworkingHelper.resetServerConfigSync());
    }
}
