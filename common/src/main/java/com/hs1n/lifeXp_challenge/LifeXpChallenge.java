package com.hs1n.lifeXp_challenge;

import com.hs1n.lifeXp_challenge.command.LifeXpCommand;
import com.hs1n.lifeXp_challenge.config.LifeXpConfig;
import com.hs1n.lifeXp_challenge.registry.ModCreativeTabs;
import com.hs1n.lifeXp_challenge.registry.ModItems;
import com.hs1n.lifeXp_challenge.data.LifeXpGlobalData;
import com.hs1n.lifeXp_challenge.service.AttributeService;
import com.hs1n.lifeXp_challenge.service.CropHarvestService;
import com.hs1n.lifeXp_challenge.service.PresetManager;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.TickEvent;
import com.hs1n.lifeXp_challenge.fishing.FishingManager;
import com.hs1n.lifeXp_challenge.network.LifeXpNetworking;
import com.hs1n.lifeXp_challenge.registry.ModDataComponents;
import com.hs1n.lifeXp_challenge.registry.ModLootRegistries;
import com.hs1n.lifeXp_challenge.registry.ModMobEffects;
import com.hs1n.lifeXp_challenge.registry.ModPotions;
import com.hs1n.lifeXp_challenge.service.DeathTaxService;
import com.hs1n.lifeXp_challenge.service.FishingLootService;
import com.hs1n.lifeXp_challenge.service.KillStreakService;
import com.hs1n.lifeXp_challenge.service.XpHarvesterService;
import dev.architectury.event.EventResult;
import dev.architectury.registry.CreativeTabRegistry;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LifeXpChallenge {
    public static final String MOD_ID = "life_xp_challenge";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static void init() {
        LifeXpConfig.load();
        
        ModItems.ITEMS.register();
        ModDataComponents.init();
        ModMobEffects.init();
        ModPotions.init();
        ModLootRegistries.init();
        ModCreativeTabs.CREATIVE_MODE_TABS.register();

        XpHarvesterService.init();
        FishingLootService.init();
        LifeXpNetworking.registerServerReceiver();

        CommandRegistrationEvent.EVENT.register((dispatcher, registryAccess, selection) -> {
            LifeXpCommand.register(dispatcher);
        });

        // Right-click crop harvest & AoE hoe
//? if == 1.21.4 {
        /*InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) ->
                CropHarvestService.onRightClickBlock(player, hand, pos, face).asMinecraft()
        );*/
//?} else {
        InteractionEvent.RIGHT_CLICK_BLOCK.register(CropHarvestService::onRightClickBlock);
//?}

        LifecycleEvent.SERVER_STARTED.register(PresetManager::onServerStarted);

        LifecycleEvent.SERVER_STOPPING.register(server -> {
            FishingManager.clearAll();
            LifeXpGlobalData.get(server).saveAll(server);
        });

        TickEvent.SERVER_POST.register(FishingManager::tickServer);

        PlayerEvent.PLAYER_JOIN.register(player -> {
            if (player.level().getServer() != null) {
                LifeXpGlobalData.get(player.level().getServer()).onPlayerJoin(player);
            }
            AttributeService.recalculate(player, true);
            LifeXpNetworking.syncServerConfigToClient(player);
            KillStreakService.onPlayerJoin(player);
            PresetManager.checkAndPromptPreset(player);
        });

        PlayerEvent.PLAYER_QUIT.register(player -> {
            FishingManager.onPlayerQuit(player);
            if (player.level().getServer() != null) {
                LifeXpGlobalData.get(player.level().getServer()).onPlayerQuit(player);
            }
        });

        PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd, removalReason) -> {
            AttributeService.recalculate(player);
            if (!conqueredEnd) {
                KillStreakService.resetStreak(player);
            }
            if (player.level().getServer() != null) {
                LifeXpGlobalData.get(player.level().getServer()).savePlayerData(player);
            }
            PresetManager.checkAndPromptPreset(player);
        });

        PlayerEvent.CHANGE_DIMENSION.register((player, oldLevel, newLevel) -> {
            FishingManager.onPlayerChangeDimension(player);
            AttributeService.recalculate(player);
        });

        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                FishingManager.onPlayerDeath(player);
                DeathTaxService.onPlayerDeath(player, source);
                KillStreakService.resetStreak(player);
            }
            if (source.getEntity() instanceof ServerPlayer player && entity != player) {
                KillStreakService.onMobKilled(player);
            }
            return EventResult.pass();
        });

        CreativeTabRegistry.append(ModCreativeTabs.LIFE_XP_TAB, ModItems.DYNAMIC_XP_BOTTLE, ModItems.LIFE_BOTTLE, ModItems.SHIELD_CORE);
    }
}
