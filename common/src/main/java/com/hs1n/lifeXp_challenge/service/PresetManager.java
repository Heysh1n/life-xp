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

    /**
     * Вызывается в LifecycleEvent.SERVER_STARTED (ДО первого входа игроков).
     * Источник истины — данные мира (LifeXpGlobalData):
     * - если пресет мира уже выбран и валиден -> применяет его к конфигу (перезаписывая игровые значения,
     *   не затрагивая клиентские настройки) и сохраняет JSON только при реальном изменении;
     * - если сохранённое имя пресета устарело/удалено -> логирует предупреждение и сбрасывает флаг
     *   мира в «не выбран» без падения;
     * - если пресет ещё не выбран -> конфиг не трогается, действуют дефолтные значения.
     */
    public static void onServerStarted(MinecraftServer server) {
        if (server == null) return;
        AttributeService.clearAllCache();
        boolean applied = enforceWorldPreset(server);
        if (!applied) {
            LifeXpChallenge.LOGGER.info(
                    "[LIFE-XP] World preset is not chosen yet ({} server). Waiting for authorized player selection.",
                    server.isDedicatedServer() ? "dedicated" : "integrated"
            );
        }
    }

    /**
     * Принудительно применяет сохранённый пресет мира поверх текущих игровых параметров конфига.
     * Используется при старте сервера и после /lifexp reload, чтобы ручные правки JSON не обходили пресет мира.
     *
     * @return true, если у мира был валидный пресет и он применён; false, если пресет не выбран (или был сброшен).
     */
    public static boolean enforceWorldPreset(MinecraftServer server) {
        if (server == null) return false;
        LifeXpGlobalData worldData = LifeXpGlobalData.get(server);
        if (!worldData.isPresetChosen()) {
            return false;
        }

        String presetName = worldData.getChosenPresetName();
        if (!LifeXpPresets.isValidPreset(presetName)) {
            LifeXpChallenge.LOGGER.warn(
                    "[LIFE-XP] Saved world preset '{}' is unknown or was removed. Resetting world preset state to unselected.",
                    presetName
            );
            worldData.clearPresetChoice();
            return false;
        }

        String beforeSnapshot = LifeXpConfig.snapshotJson();
        LifeXpPresets.apply(presetName);
        AttributeService.clearAllCache();
        boolean written = LifeXpConfig.saveIfChanged(beforeSnapshot);
        LifeXpChallenge.LOGGER.info(
                "[LIFE-XP] Applied saved world preset '{}' (config written: {}).",
                presetName, written
        );
        return true;
    }

    /**
     * Проверка прав оператора (Уровень 2).
     */
//? if >= 26.1 {
    public static boolean hasOperatorPermissions(ServerPlayer player) {
        return player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }
//?} else {
  /*public static boolean hasOperatorPermissions(ServerPlayer player) {
        return player.hasPermissions(2);
    }*/
//?}

    /**
     * Проверка, является ли игрок владельцем (host) integrated-сервера (одиночный мир или мир, открытый по LAN).
     */
//? if >= 26.1 {
    public static boolean isSingleplayerOwner(MinecraftServer server, ServerPlayer player) {
        return server != null && !server.isDedicatedServer() && server.isSingleplayerOwner(player.nameAndId());
    }
//?} else {
  /*public static boolean isSingleplayerOwner(MinecraftServer server, ServerPlayer player) {
        return server != null && !server.isDedicatedServer() && server.isSingleplayerOwner(player.getGameProfile());
    }*/
//?}

    /**
     * Имеет ли игрок право выбрать пресет мира.
     * В одиночном мире (включая LAN) — только владелец мира (host), независимо от читов/операторки.
     * На выделенном сервере — только оператор (права уровня 2).
     */
    public static boolean canChoosePreset(ServerPlayer player) {
        if (player == null) return false;
        MinecraftServer server = player.level().getServer();
        if (server == null) return false;
        if (!server.isDedicatedServer()) {
            return isSingleplayerOwner(server, player);
        }
        return hasOperatorPermissions(player);
    }

    /**
     * Проверка наличия тега выбора пресета у игрока.
     */
    public static boolean hasPresetTag(ServerPlayer player) {
//? if >= 26.1 {
        return player.entityTags().contains(LifeXpCommand.PRESET_TAG);
//?} else {
      /*return player.getTags().contains(LifeXpCommand.PRESET_TAG);*/
//?}
    }

    /**
     * Открытие меню выбора пресета при входе в мир, если пресет для этого мира ещё не выбран.
     * Одиночный мир (integrated): открывает SingleplayerPresetScreen только владельцу мира.
     * Выделенный сервер (dedicated): открывает PresetSelectionScreen оператору; обычные игроки помечаются тегом.
     * Если на клиенте нет мода (canPlayerReceive == false), пакет не отправляется.
     */
    public static void checkAndPromptPreset(ServerPlayer player) {
        if (player == null) return;
        MinecraftServer server = player.level().getServer();
        if (server == null) return;

        LifeXpGlobalData worldData = LifeXpGlobalData.get(server);
        if (worldData.isPresetChosen()) {
            return;
        }

        if (canChoosePreset(player)) {
            if (!NetworkManager.canPlayerReceive(player, LifeXpNetworking.OpenPresetScreenPayload.TYPE)) {
                return;
            }
            boolean singleplayerMode = !server.isDedicatedServer();
            LifeXpNetworking.sendOpenPresetScreen(player, singleplayerMode);
        } else if (!hasPresetTag(player)) {
            player.addTag(LifeXpCommand.PRESET_TAG);
        }
    }
}
