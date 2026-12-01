package com.hs1n.lifeXp_challenge.network;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.command.LifeXpCommand;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpPresets;
import com.hs1n.lifeXp_challenge.data.LifeXpGlobalData;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameService;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.service.AttributeService;
import com.hs1n.lifeXp_challenge.service.KillStreakService;
import com.hs1n.lifeXp_challenge.service.PresetManager;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? if >= 26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;*/
//?}
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class LifeXpNetworking {

//? if >= 26.1 {
    private static Identifier netId(String name) {
        return Identifier.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, name);
    }
//?} else {
  /*private static ResourceLocation netId(String name) {
        return ResourceLocation.fromNamespaceAndPath(LifeXpChallenge.MOD_ID, name);
    }*/
//?}

    public record SyncStreakPayload(int streak) implements CustomPacketPayload {
        public static final Type<SyncStreakPayload> TYPE =
                new Type<>(netId("sync_streak"));
        public static final StreamCodec<ByteBuf, SyncStreakPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, SyncStreakPayload::streak,
                        SyncStreakPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenPresetScreenPayload(boolean singleplayer) implements CustomPacketPayload {
        public static final Type<OpenPresetScreenPayload> TYPE =
                new Type<>(netId("open_preset_screen"));
        public static final StreamCodec<ByteBuf, OpenPresetScreenPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, OpenPresetScreenPayload::singleplayer,
                        OpenPresetScreenPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ChoosePresetPayload(String presetName) implements CustomPacketPayload {
        public static final Type<ChoosePresetPayload> TYPE =
                new Type<>(netId("choose_preset"));
        public static final StreamCodec<ByteBuf, ChoosePresetPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, ChoosePresetPayload::presetName,
                        ChoosePresetPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ForceSyncAttributesPayload() implements CustomPacketPayload {
        public static final Type<ForceSyncAttributesPayload> TYPE =
                new Type<>(netId("force_sync_attributes"));
        public static final StreamCodec<ByteBuf, ForceSyncAttributesPayload> STREAM_CODEC =
                StreamCodec.unit(new ForceSyncAttributesPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncServerConfigPayload(int maxLevel, boolean enableKillStreak) implements CustomPacketPayload {
        public static final Type<SyncServerConfigPayload> TYPE =
                new Type<>(netId("sync_server_config"));
        public static final StreamCodec<ByteBuf, SyncServerConfigPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, SyncServerConfigPayload::maxLevel,
                        ByteBufCodecs.BOOL, SyncServerConfigPayload::enableKillStreak,
                        SyncServerConfigPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Вызывать на клиенте при инициализации */
    public static void registerClientReceiver() {
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, SyncStreakPayload.TYPE, SyncStreakPayload.STREAM_CODEC, (payload, context) -> {
                    context.queue(() -> KillStreakService.setClientStreak(payload.streak()));
                });

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, OpenPresetScreenPayload.TYPE, OpenPresetScreenPayload.STREAM_CODEC, (payload, context) -> {
                    context.queue(() -> com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.openPresetScreen(payload.singleplayer()));
                });

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, SyncServerConfigPayload.TYPE, SyncServerConfigPayload.STREAM_CODEC, (payload, context) -> {
                    context.queue(() -> com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.applyServerConfigSync(
                            payload.maxLevel(), payload.enableKillStreak()));
                });

        // Пакеты ритм-мини-игры рыбалки (S2C)
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                FishingMinigamePayloads.StartFishingMinigamePayload.TYPE,
                FishingMinigamePayloads.StartFishingMinigamePayload.STREAM_CODEC,
                (payload, context) -> context.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.openFishingMinigame(payload)));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                FishingMinigamePayloads.FishingMinigameResultPayload.TYPE,
                FishingMinigamePayloads.FishingMinigameResultPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.onFishingMinigameResult(payload)));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                FishingMinigamePayloads.ServerAbortFishingPayload.TYPE,
                FishingMinigamePayloads.ServerAbortFishingPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.onFishingMinigameAborted(payload)));
    }

    /** Вызывать на сервере/общем модуле при инициализации */
    public static void registerServerReceiver() {
        // На выделенном сервере клиентские S2C-ресиверы не регистрируются — регистрируем типы S2C-пакетов явно
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(SyncStreakPayload.TYPE, SyncStreakPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(OpenPresetScreenPayload.TYPE, OpenPresetScreenPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(SyncServerConfigPayload.TYPE, SyncServerConfigPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(
                    FishingMinigamePayloads.StartFishingMinigamePayload.TYPE,
                    FishingMinigamePayloads.StartFishingMinigamePayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(
                    FishingMinigamePayloads.FishingMinigameResultPayload.TYPE,
                    FishingMinigamePayloads.FishingMinigameResultPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(
                    FishingMinigamePayloads.ServerAbortFishingPayload.TYPE,
                    FishingMinigamePayloads.ServerAbortFishingPayload.STREAM_CODEC);
        }

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S, ChoosePresetPayload.TYPE, ChoosePresetPayload.STREAM_CODEC, (payload, context) -> {
                    context.queue(() -> {
                        if (context.getPlayer() instanceof ServerPlayer player) {
                            if (!PresetManager.canChoosePreset(player)) {
                                LifeXpChallenge.LOGGER.warn("[LIFE-XP] Unauthorized attempt to change preset by player {}", player.getScoreboardName());
                                return;
                            }
                            var server = player.level().getServer();
                            if (server == null) return;
                            LifeXpGlobalData worldData = LifeXpGlobalData.get(server);
                            if (!worldData.isPresetChosen() || System.currentTimeMillis() > LifeXpConfig.INSTANCE.getPresetLockedUntil()) {
                                String beforeSnapshot = LifeXpConfig.snapshotJson();
                                if (LifeXpPresets.apply(payload.presetName())) {
                                    worldData.markPresetChosen(payload.presetName());
                                    LifeXpConfig.INSTANCE.setPresetInitialized(true);
                                    LifeXpConfig.INSTANCE.setPresetLockedUntil(System.currentTimeMillis() + (72L * 60 * 60 * 1000));
                                    LifeXpConfig.saveIfChanged(beforeSnapshot);
                                    AttributeService.clearAllCache();
                                    for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                                        AttributeService.recalculate(online, true);
                                        syncServerConfigToClient(online);
                                    }
                                }
                            }
                            player.addTag(LifeXpCommand.PRESET_TAG);
                            worldData.savePlayerData(player);
                        }
                    });
                });

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S, ForceSyncAttributesPayload.TYPE, ForceSyncAttributesPayload.STREAM_CODEC, (payload, context) -> {
                    context.queue(() -> {
                        if (context.getPlayer() instanceof ServerPlayer player) {
                            AttributeService.recalculate(player, true);

                            java.util.List<net.minecraft.world.entity.ai.attributes.AttributeInstance> attributesToSync = new java.util.ArrayList<>();
                            var maxHealth = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                            if (maxHealth != null) attributesToSync.add(maxHealth);

                            if (!attributesToSync.isEmpty()) {
                                player.connection.send(new net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket(player.getId(), attributesToSync));
                            }
                            syncServerConfigToClient(player);
                        }
                    });
                });

        // Пакеты ритм-мини-игры рыбалки (C2S)
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                FishingMinigamePayloads.FinishFishingMinigamePayload.TYPE,
                FishingMinigamePayloads.FinishFishingMinigamePayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        FishingMinigameService.handleClientFinish(player, payload);
                    }
                }));

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                FishingMinigamePayloads.ClientAbortFishingPayload.TYPE,
                FishingMinigamePayloads.ClientAbortFishingPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> {
                    if (context.getPlayer() instanceof ServerPlayer player) {
                        FishingMinigameService.handleClientAbort(player, payload);
                    }
                }));
    }

    /** Открыть окно выбора пресета у игрока */
    public static void sendOpenPresetScreen(ServerPlayer player, boolean singleplayer) {
        if (NetworkManager.canPlayerReceive(player, OpenPresetScreenPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new OpenPresetScreenPayload(singleplayer));
        }
    }

    /** Отправить выбранный пресет на сервер (вызывается с клиента) */
    public static void sendChoosePreset(String presetName) {
        NetworkManager.sendToServer(new ChoosePresetPayload(presetName));
    }

    /** Принудительно запросить синхронизацию атрибутов с сервера (вызывается с клиента) */
    public static void sendForceSyncAttributes() {
        NetworkManager.sendToServer(new ForceSyncAttributesPayload());
    }

    /** Отправить текущий стрик клиенту */
    public static void syncStreakToClient(ServerPlayer player) {
        int streak = KillStreakService.getStreak(player);
        if (NetworkManager.canPlayerReceive(player, SyncStreakPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new SyncStreakPayload(streak));
        }
    }

    /** Синхронизировать maxLevel и enableKillStreak игроку для корректного HUD и визуальных эффектов */
    public static void syncServerConfigToClient(ServerPlayer player) {
        if (player != null && NetworkManager.canPlayerReceive(player, SyncServerConfigPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new SyncServerConfigPayload(
                    LifeXpConfig.INSTANCE.getMaxLevel(),
                    LifeXpConfig.INSTANCE.isEnableKillStreak()
            ));
        }
    }

    /** Синхронизировать серверные параметры конфига всем онлайн-игрокам */
    public static void syncServerConfigToAll(net.minecraft.server.MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            syncServerConfigToClient(online);
        }
    }

    /** Отправить пачку нажатий ритм-рыбалки на сервер (вызывается с клиента) */
    public static void sendFishingFinish(long sessionId, int clientElapsedMs, List<FishingMinigameValidator.NoteHitInput> inputs) {
        NetworkManager.sendToServer(new FishingMinigamePayloads.FinishFishingMinigamePayload(sessionId, clientElapsedMs, inputs));
    }

    /** Отправить добровольное прерывание ритм-рыбалки (Esc) на сервер (вызывается с клиента) */
    public static void sendFishingAbort(long sessionId) {
        NetworkManager.sendToServer(new FishingMinigamePayloads.ClientAbortFishingPayload(sessionId));
    }
}
