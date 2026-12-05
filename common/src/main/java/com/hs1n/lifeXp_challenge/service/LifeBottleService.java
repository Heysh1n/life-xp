package com.hs1n.lifeXp_challenge.service;

import com.hs1n.lifeXp_challenge.item.LifeBottleItem;
import com.hs1n.lifeXp_challenge.registry.ModDataComponents;
import com.hs1n.lifeXp_challenge.registry.ModItems;
import com.hs1n.lifeXp_challenge.util.MessageUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
//? if >= 26.1 {
import net.minecraft.world.level.gamerules.GameRules;
//?} else {
/*import net.minecraft.world.level.GameRules;*/
//?}

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LifeBottleService {

    private static final Map<UUID, ItemStack> VOID_SAVED_BOTTLES = new ConcurrentHashMap<>();

    private LifeBottleService() {}

    public static void storeVoidBottle(UUID playerUuid, ItemStack bottle) {
        VOID_SAVED_BOTTLES.put(playerUuid, bottle);
    }

    public static ItemStack retrieveVoidBottle(UUID playerUuid) {
        return VOID_SAVED_BOTTLES.remove(playerUuid);
    }

    public static boolean handleDeathInventory(ServerPlayer player) {
//? if >= 26.1 {
        if (player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
//?} else {
        /*if (player.level() instanceof ServerLevel serverLevel && serverLevel.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {*/
//?}
            return false;
        }

        Inventory inv = player.getInventory();
        int bottleSlot = findEmptyBottleSlot(inv);
        if (bottleSlot < 0) return false;

        ItemStack filledBottle = inv.getItem(bottleSlot).copy();
        filledBottle.setCount(1);
        filledBottle.setDamageValue(filledBottle.getDamageValue() + 1);

        List<ModDataComponents.SavedSlot> savedSlots = new ArrayList<>();
        for (int i = 0; i < 41; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;

            // Slot IDs match vanilla NBT layout: 0..35 main, 100..103 armor, 150 offhand.
            int encodedSlot = i < 36 ? i : (i < 40 ? 100 + (i - 36) : 150);
            if (i == bottleSlot) {
                if (stack.getCount() > 1) {
                    ItemStack remaining = stack.copy();
                    remaining.shrink(1);
                    savedSlots.add(new ModDataComponents.SavedSlot(encodedSlot, remaining));
                }
            } else {
                savedSlots.add(new ModDataComponents.SavedSlot(encodedSlot, stack.copy()));
            }
        }

        LifeBottleItem.setSavedInventory(filledBottle, new ModDataComponents.SavedInventory(savedSlots));
        inv.clearContent();

        DamageSource source = player.getLastDamageSource();
//? if >= 1.21.4 {
        boolean isVoid = (source != null && source.is(DamageTypes.FELL_OUT_OF_WORLD))
                || player.getY() < player.level().getMinY();
//?} else {
      /*boolean isVoid = (source != null && source.is(DamageTypes.FELL_OUT_OF_WORLD))
                || player.getY() < player.level().getMinBuildHeight();*/
//?}

        if (isVoid) {
            storeVoidBottle(player.getUUID(), filledBottle);
            MessageUtils.sendInfo(player, "lifexp.message.bottle_void_saved");
        } else {
//? if >= 1.21.4 {
            double spawnY = Math.max(player.getY(), player.level().getMinY() + 1.0);
//?} else {
          /*double spawnY = Math.max(player.getY(), player.level().getMinBuildHeight() + 1.0);*/
//?}
            ItemEntity entity = new ItemEntity(player.level(), player.getX(), spawnY, player.getZ(), filledBottle);
//? if >= 26.3 {
            /*entity.setPermanentlyInvulnerable(true);*/
//?} else {
            entity.setInvulnerable(true);
//?}
            entity.setUnlimitedLifetime();
            entity.setPickUpDelay(10);
            player.level().addFreshEntity(entity);
            MessageUtils.sendInfo(player, "lifexp.message.bottle_saved");
        }

        return true;
    }

    private static int findEmptyBottleSlot(Inventory inv) {
        for (int i = 0; i < 36; i++) {
            if (isEmptyBottle(inv.getItem(i))) return i;
        }
        if (isEmptyBottle(inv.getItem(40))) return 40;
        for (int i = 36; i < 40; i++) {
            if (isEmptyBottle(inv.getItem(i))) return i;
        }
        return -1;
    }

    private static boolean isEmptyBottle(ItemStack stack) {
        return stack.is(ModItems.LIFE_BOTTLE.get()) && !LifeBottleItem.hasSavedInventory(stack);
    }
}
