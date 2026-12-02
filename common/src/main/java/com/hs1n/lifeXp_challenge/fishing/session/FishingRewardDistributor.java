package com.hs1n.lifeXp_challenge.fishing.session;

import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.fishing.FishingMinigameValidator;
import com.hs1n.lifeXp_challenge.network.FishingMinigamePayloads;
import com.hs1n.lifeXp_challenge.service.AdvancementService;
import com.hs1n.lifeXp_challenge.util.ExperienceSourceHelper;
import com.hs1n.lifeXp_challenge.util.ExperienceUtils;
import com.hs1n.lifeXp_challenge.util.MessageUtils;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Выдача наград по итогам сессии ритм-рыбалки:
 * штраф/бонус XP, предметы улова, Perfect-апгрейд, достижения, объявление и отправка пакета результата.
 */
public final class FishingRewardDistributor {

    private FishingRewardDistributor() {}

    public static void applyOutcomeAndReward(
            ServerPlayer player,
            ServerLevel level,
            FishingHook hook,
            ItemStack rodStack,
            FishingSession session,
            FishingMinigameValidator.ValidationResult result
    ) {
        Vec3 bobberPos = hook.position();
        EquipmentSlot slot = session.rodHand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;

        // 1. Применяем штраф XP за промахи (никогда ниже 0)
        long actualXpLost = 0L;
        if (result.xpLost() > 0) {
            actualXpLost = ExperienceUtils.deductPlayerXp(player, result.xpLost());
        }

        // 2. Выдача улова и бонусного XP
        List<ItemStack> awarded = new ArrayList<>();
        boolean upgradedDrop = false;

        if (result.outcome() != FishingMinigameValidator.FishingOutcome.FAIL) {
            for (ItemStack s : session.preRolledLoot) {
                if (!s.isEmpty()) {
                    awarded.add(s.copy());
                }
            }

            // На Perfect — апгрейд улова на ступень (дополнительный дроп сокровища)
            if (result.outcome() == FishingMinigameValidator.FishingOutcome.PERFECT
                    && session.perfectBonusDropChance > 0.0
                    && level.getRandom().nextDouble() < session.perfectBonusDropChance) {
                List<ItemStack> bonus = FishingLootHelper.rollFishingLoot(
                        level, hook, rodStack, session.hookLuck + 1.0f, BuiltInLootTables.FISHING_TREASURE);
                if (bonus.isEmpty()) {
                    bonus = FishingLootHelper.rollFishingLoot(
                            level, hook, rodStack, session.hookLuck, BuiltInLootTables.FISHING);
                }
                for (ItemStack b : bonus) {
                    if (!b.isEmpty()) {
                        awarded.add(b.copy());
                        upgradedDrop = true;
                    }
                }
            }

            // Триггер ванильных достижений рыбалки и выброс предметов от поплавка к игроку
            FishingLootHelper.triggerFishingRodHooked(player, rodStack, hook, awarded);
            FishingLootHelper.spawnAwardedItems(player, level, hook, awarded);

            // Бонусный XP напрямую игроку с учётом прогресса достижения Master Angler
            if (result.xpGained() > 0) {
                ExperienceSourceHelper.IS_FISHING_XP.set(true);
                try {
                    ExperienceUtils.addPlayerTotalXp(player, result.xpGained());
                    AdvancementService.addFishingXp(player, result.xpGained());
                } finally {
                    ExperienceSourceHelper.IS_FISHING_XP.set(false);
                }
            }
        }

        // Расходуем 1 прочность удочки и убираем поплавок
        rodStack.hurtAndBreak(1, player, slot);
        if (!hook.isRemoved()) {
            hook.discard();
        }

        // Эффекты у поплавка для всех игроков рядом
        FishingEffectsHelper.spawnBobberEffects(level, bobberPos, session.mode, session.timbreName, session.tier, result.outcome());

        // Опциональное оповещение о редком улове (флаг в конфиге, по умолчанию выключено)
        String caughtSummary = FishingLootHelper.formatCaughtSummary(awarded);
        if (session.announceRareCatch
                && result.outcome() != FishingMinigameValidator.FishingOutcome.FAIL
                && (session.tier == FishingCatchTier.RARE
                    || (result.outcome() == FishingMinigameValidator.FishingOutcome.PERFECT && session.tier == FishingCatchTier.TREASURE))
                && !caughtSummary.isEmpty()) {
            Component announcement = MessageUtils.prefixShort()
                    .append(Component.translatable("lifexp.fishing.announce_rare",
                            player.getDisplayName(), caughtSummary).withStyle(ChatFormatting.GOLD));
            for (ServerPlayer other : level.players()) {
//? if >= 26.1 {
                other.sendSystemMessage(announcement);
//?} else {
              /*other.displayClientMessage(announcement, false);*/
//?}
            }
        }

        // Отправляем игроку авторитетный результат для экрана итогов
        if (NetworkManager.canPlayerReceive(player, FishingMinigamePayloads.FishingMinigameResultPayload.TYPE)) {
            NetworkManager.sendToPlayer(player, new FishingMinigamePayloads.FishingMinigameResultPayload(
                    session.sessionId,
                    result.outcome().ordinal(),
                    session.tier.ordinal(),
                    result.totalNotes(),
                    result.perfectCount(),
                    result.goodCount(),
                    result.missCount(),
                    result.maxCombo(),
                    result.accuracy(),
                    result.rewardMultiplier(),
                    result.xpGained(),
                    (int) Math.min(Integer.MAX_VALUE, actualXpLost),
                    caughtSummary,
                    upgradedDrop
            ));
        }
    }
}
