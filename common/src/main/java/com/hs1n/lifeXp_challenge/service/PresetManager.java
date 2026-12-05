package com.hs1n.lifeXp_challenge.service;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.command.LifeXpCommand;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.config.LifeXpPresets;
import com.hs1n.lifeXp_challenge.data.LifeXpGlobalData;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import dev.architectury.networking.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class PresetManager {

    private PresetManager() {}

    public static void onServerStarted(MinecraftServer server) {
        if (server == null) return;
        AttributeService.clearAllCache();
        if (!enforceWorldPreset(server)) {
            LifeXpChallenge.LOGGER.info("World preset not set yet ({} server).",
                    server.isDedicatedServer() ? "dedicated" : "integrated");
        }
    }

    public static boolean enforceWorldPreset(MinecraftServer server) {
        if (server == null) return false;
        LifeXpGlobalData worldData = LifeXpGlobalData.get(server);
        if (!worldData.isPresetChosen()) return false;

        String presetName = worldData.getChosenPresetName();
        if (!LifeXpPresets.isValidPreset(presetName)) {
            LifeXpChallenge.LOGGER.warn("Unknown saved world preset '{}', resetting.", presetName);
            worldData.clearPresetChoice();
            return false;
        }

        String before = LifeXpConfig.snapshotJson();
        LifeXpPresets.apply(presetName);
        AttributeService.clearAllCache();
        LifeXpConfig.saveIfChanged(before);
        return true;
    }

//? if >= 26.1 {
    public static boolean hasOperatorPermissions(ServerPlayer player) {
        return player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }
//?} else {
  /*public static boolean hasOperatorPermissions(ServerPlayer player) {
        return player.hasPermissions(2);
    }*/
//?}

//? if >= 26.1 {
    public static boolean isSingleplayerOwner(MinecraftServer server, ServerPlayer player) {
        return server != null && !server.isDedicatedServer() && server.isSingleplayerOwner(player.nameAndId());
    }
//?} else {
  /*public static boolean isSingleplayerOwner(MinecraftServer server, ServerPlayer player) {
        return server != null && !server.isDedicatedServer() && server.isSingleplayerOwner(player.getGameProfile());
    }*/
//?}

    public static boolean canChoosePreset(ServerPlayer player) {
        if (player == null) return false;
        MinecraftServer server = player.level().getServer();
        if (server == null) return false;
        return !server.isDedicatedServer()
                ? isSingleplayerOwner(server, player)
                : hasOperatorPermissions(player);
    }

    public static boolean hasPresetTag(ServerPlayer player) {
//? if >= 26.1 {
        return player.entityTags().contains(LifeXpCommand.PRESET_TAG);
//?} else {
      /*return player.getTags().contains(LifeXpCommand.PRESET_TAG);*/
//?}
    }

    public static void checkAndPromptPreset(ServerPlayer player) {
        if (player == null) return;
        MinecraftServer server = player.level().getServer();
        if (server == null) return;

        LifeXpGlobalData worldData = LifeXpGlobalData.get(server);
        if (worldData.isPresetChosen()) return;

        if (canChoosePreset(player)) {
            if (!NetworkManager.canPlayerReceive(player, LifeXpNetworking.OpenPresetScreenPayload.TYPE)) {
                return;
            }
            LifeXpNetworking.sendOpenPresetScreen(player, !server.isDedicatedServer());
        } else if (!hasPresetTag(player)) {
            player.addTag(LifeXpCommand.PRESET_TAG);
        }
    }
}
