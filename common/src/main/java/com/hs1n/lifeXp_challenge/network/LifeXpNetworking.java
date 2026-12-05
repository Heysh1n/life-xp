package com.hs1n.lifeXp_challenge.network;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.command.LifeXpCommand;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpPresets;
import com.hs1n.lifeXp_challenge.data.LifeXpGlobalData;
import com.hs1n.lifeXp_challenge.fishing.FishingManager;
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
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
//? if >= 26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;*/
//?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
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
        public static final Type<SyncStreakPayload> TYPE = new Type<>(netId("sync_streak"));
        public static final StreamCodec<ByteBuf, SyncStreakPayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, SyncStreakPayload::streak, SyncStreakPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenPresetScreenPayload(boolean singleplayer) implements CustomPacketPayload {
        public static final Type<OpenPresetScreenPayload> TYPE = new Type<>(netId("open_preset_screen"));
        public static final StreamCodec<ByteBuf, OpenPresetScreenPayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, OpenPresetScreenPayload::singleplayer, OpenPresetScreenPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ChoosePresetPayload(String presetName) implements CustomPacketPayload {
        public static final Type<ChoosePresetPayload> TYPE = new Type<>(netId("choose_preset"));
        public static final StreamCodec<ByteBuf, ChoosePresetPayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ChoosePresetPayload::presetName, ChoosePresetPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ForceSyncAttributesPayload() implements CustomPacketPayload {
        public static final Type<ForceSyncAttributesPayload> TYPE = new Type<>(netId("force_sync_attributes"));
        public static final StreamCodec<ByteBuf, ForceSyncAttributesPayload> STREAM_CODEC =
                StreamCodec.unit(new ForceSyncAttributesPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncServerConfigPayload(int maxLevel, boolean enableKillStreak) implements CustomPacketPayload {
        public static final Type<SyncServerConfigPayload> TYPE = new Type<>(netId("sync_server_config"));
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

    public static void registerClientReceiver() {
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, SyncStreakPayload.TYPE, SyncStreakPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() -> KillStreakService.setClientStreak(payload.streak())));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, OpenPresetScreenPayload.TYPE, OpenPresetScreenPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.openPresetScreen(payload.singleplayer())));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, SyncServerConfigPayload.TYPE, SyncServerConfigPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.applyServerConfigSync(
                                payload.maxLevel(), payload.enableKillStreak())));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, FishingPayloads.StartPayload.TYPE, FishingPayloads.StartPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.openFishingScreen(payload)));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, FishingPayloads.ResultPayload.TYPE, FishingPayloads.ResultPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.onFishingResult(payload)));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C, FishingPayloads.ServerAbortPayload.TYPE, FishingPayloads.ServerAbortPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() ->
                        com.hs1n.lifeXp_challenge.client.ClientNetworkingHelper.onFishingAborted(payload)));
    }

    public static void registerServerReceiver() {
        // Dedicated server never runs client init, so S2C payload types must be registered explicitly here.
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(SyncStreakPayload.TYPE, SyncStreakPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(OpenPresetScreenPayload.TYPE, OpenPresetScreenPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(SyncServerConfigPayload.TYPE, SyncServerConfigPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(FishingPayloads.StartPayload.TYPE, FishingPayloads.StartPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(FishingPayloads.ResultPayload.TYPE, FishingPayloads.ResultPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(FishingPayloads.ServerAbortPayload.TYPE, FishingPayloads.ServerAbortPayload.STREAM_CODEC);
        }

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S, ChoosePresetPayload.TYPE, ChoosePresetPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() -> {
                    if (!(ctx.getPlayer() instanceof ServerPlayer player)) return;
                    if (!PresetManager.canChoosePreset(player)) {
                        LifeXpChallenge.LOGGER.warn("Unauthorized preset change attempt by {}", player.getScoreboardName());
                        return;
                    }
                    MinecraftServer server = player.level().getServer();
                    if (server == null) return;
                    LifeXpGlobalData worldData = LifeXpGlobalData.get(server);
                    if (!worldData.isPresetChosen() || System.currentTimeMillis() > LifeXpConfig.INSTANCE.getPresetLockedUntil()) {
                        String before = LifeXpConfig.snapshotJson();
                        if (LifeXpPresets.apply(payload.presetName())) {
                            worldData.markPresetChosen(payload.presetName());
                            LifeXpConfig.INSTANCE.setPresetInitialized(true);
                            LifeXpConfig.INSTANCE.setPresetLockedUntil(System.currentTimeMillis() + (72L * 60 * 60 * 1000));
                            LifeXpConfig.saveIfChanged(before);
                            AttributeService.clearAllCache();
                            for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                                AttributeService.recalculate(online, true);
                                syncServerConfigToClient(online);
                            }
                        }
                    }
                    player.addTag(LifeXpCommand.PRESET_TAG);
                    worldData.savePlayerData(player);
                }));

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S, ForceSyncAttributesPayload.TYPE, ForceSyncAttributesPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() -> {
                    if (!(ctx.getPlayer() instanceof ServerPlayer player)) return;
                    AttributeService.recalculate(player, true);
                    List<AttributeInstance> toSync = new ArrayList<>();
                    AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
                    if (maxHealth != null) toSync.add(maxHealth);
                    if (!toSync.isEmpty()) {
                        player.connection.send(new ClientboundUpdateAttributesPacket(player.getId(), toSync));
                    }
                    syncServerConfigToClient(player);
                }));

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S, FishingPayloads.FinishPayload.TYPE, FishingPayloads.FinishPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() -> {
                    if (ctx.getPlayer() instanceof ServerPlayer player) {
                        FishingManager.handleFinish(player, payload);
                    }
                }));

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S, FishingPayloads.ClientAbortPayload.TYPE, FishingPayloads.ClientAbortPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() -> {
                    if (ctx.getPlayer() instanceof ServerPlayer player) {
                        FishingManager.handleAbort(player, payload);
                    }
                }));
    }

    public static void sendOpenPresetScreen(ServerPlayer player, boolean singleplayer) {
        if (NetworkManager.canPlayerReceive(player, OpenPresetScreenPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new OpenPresetScreenPayload(singleplayer));
        }
    }

    public static void sendChoosePreset(String presetName) {
        NetworkManager.sendToServer(new ChoosePresetPayload(presetName));
    }

    public static void sendForceSyncAttributes() {
        NetworkManager.sendToServer(new ForceSyncAttributesPayload());
    }

    public static void syncStreakToClient(ServerPlayer player) {
        int streak = KillStreakService.getStreak(player);
        if (NetworkManager.canPlayerReceive(player, SyncStreakPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new SyncStreakPayload(streak));
        }
    }

    public static void syncServerConfigToClient(ServerPlayer player) {
        if (player != null && NetworkManager.canPlayerReceive(player, SyncServerConfigPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new SyncServerConfigPayload(
                    LifeXpConfig.INSTANCE.getMaxLevel(),
                    LifeXpConfig.INSTANCE.isEnableKillStreak()
            ));
        }
    }

    public static void syncServerConfigToAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            syncServerConfigToClient(online);
        }
    }

    public static void sendFishingFinish(long sessionId, boolean caught, boolean perfect, int elapsedMs, int strikesLanded, int strikesMissed) {
        NetworkManager.sendToServer(new FishingPayloads.FinishPayload(sessionId, caught, perfect, elapsedMs, strikesLanded, strikesMissed));
    }

    public static void sendFishingAbort(long sessionId) {
        NetworkManager.sendToServer(new FishingPayloads.ClientAbortPayload(sessionId));
    }
}
