package com.hs1n.lifeXp_challenge.item;

import com.hs1n.lifeXp_challenge.registry.ModDataComponents;
import com.hs1n.lifeXp_challenge.registry.ModDataComponents.SavedInventory;
import com.hs1n.lifeXp_challenge.registry.ModDataComponents.SavedSlot;
import com.hs1n.lifeXp_challenge.util.MessageUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >= 26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
//? if < 1.21.4 {
/*import net.minecraft.world.InteractionResultHolder;*/
//?}
import java.util.List;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class LifeBottleItem extends Item {

    public LifeBottleItem(Item.Properties properties) {
        super(properties);
    }

    public static boolean hasSavedInventory(ItemStack stack) {
        SavedInventory inv = stack.get(ModDataComponents.SAVED_INVENTORY.get());
        return inv != null && !inv.isEmpty();
    }

    public static SavedInventory getSavedInventory(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SAVED_INVENTORY.get(), SavedInventory.EMPTY);
    }

    public static void setSavedInventory(ItemStack stack, SavedInventory inventory) {
        if (inventory == null || inventory.isEmpty()) {
            clearSavedInventory(stack);
        } else {
            stack.set(ModDataComponents.SAVED_INVENTORY.get(), inventory);
        }
    }

    public static void clearSavedInventory(ItemStack stack) {
        stack.remove(ModDataComponents.SAVED_INVENTORY.get());
    }

    public static int getEmptySlotCount(Inventory inventory) {
        int count = 0;
//? if >= 26.1 {
        for (ItemStack item : inventory.getNonEquipmentItems()) {
//?} else {
      /*for (ItemStack item : inventory.items) {*/
//?}
            if (item.isEmpty()) count++;
        }
        for (int i = 36; i < 41; i++) {
            if (inventory.getItem(i).isEmpty()) count++;
        }
        return count;
    }

//? if >= 1.21.4 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
//?} else {
  /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {*/
//?}
        ItemStack stack = player.getItemInHand(hand);

        if (hasSavedInventory(stack)) {
            if (player.isShiftKeyDown()) {
                SavedInventory savedInv = getSavedInventory(stack);
                int freeSlots = getEmptySlotCount(player.getInventory());
                if (freeSlots < savedInv.size()) {
                    if (level.isClientSide()) {
                        MessageUtils.sendActionBarError(player, "lifexp.message.not_enough_space");
                    }
//? if >= 1.21.4 {
                    return InteractionResult.FAIL;
//?} else {
                  /*return InteractionResultHolder.fail(stack);*/
//?}
                }

                if (!level.isClientSide()) {
                    unpackInventory(level, player, stack, savedInv);
                }

//? if >= 1.21.4 {
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }
//?} else {
              /*return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
        }
        return InteractionResultHolder.pass(stack);
    }*/
//?}

    private void unpackInventory(Level level, Player player, ItemStack stack, SavedInventory savedInv) {
        if (savedInv.isEmpty()) return;

        clearSavedInventory(stack);

        Inventory inventory = player.getInventory();
        int restoredCount = 0;

        for (SavedSlot savedSlot : savedInv.slots()) {
            int slot = savedSlot.slot();
            ItemStack item = savedSlot.stack().copy();
            if (item.isEmpty()) continue;

            restoredCount++;
            boolean placed = false;

            if (slot >= 0 && slot < 36 && inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, item);
                placed = true;
            } else if (slot >= 100 && slot < 104 && inventory.getItem(36 + slot - 100).isEmpty()) {
                inventory.setItem(36 + slot - 100, item);
                placed = true;
            } else if (slot == 150 && inventory.getItem(40).isEmpty()) {
                inventory.setItem(40, item);
                placed = true;
            }

            if (!placed && inventory.add(item)) {
                placed = true;
            }

            if (!placed) {
                for (int j = 36; j < 41; j++) {
                    if (inventory.getItem(j).isEmpty()) {
                        inventory.setItem(j, item);
                        placed = true;
                        break;
                    }
                }
            }

            if (!placed) {
//? if >= 26.3 {
                /*player.drop(item, false, net.minecraft.util.Prediction.SERVER_ONLY);*/
//?} else {
                player.drop(item, false);
//?}
            }
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.5f);

        MessageUtils.sendInfo(player, "lifexp.message.bottle_restored", restoredCount);

        if (stack.getDamageValue() >= stack.getMaxDamage()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
            stack.shrink(1);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return hasSavedInventory(stack) || super.isFoil(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }

//? if >= 26.1 {
    private static boolean isShiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }
//?} else {
    /*private static boolean isShiftDown() {
        return net.minecraft.client.gui.screens.Screen.hasShiftDown();
    }*/
//?}

//? if >= 26.1 {
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltip, TooltipFlag flag) {
        Consumer<Component> out = tooltip;
//?} else {
  /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Consumer<Component> out = tooltip::add;*/
//?}
        int usesLeft = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        
        ChatFormatting durabilityColor = ChatFormatting.GREEN;
        float ratio = (float) usesLeft / stack.getMaxDamage();
        if (ratio <= 0.25f) {
            durabilityColor = ChatFormatting.RED;
        } else if (ratio <= 0.5f) {
            durabilityColor = ChatFormatting.YELLOW;
        }

        if (hasSavedInventory(stack)) {
            int itemCount = getSavedInventory(stack).size();
            out.accept(Component.translatable("lifexp.life_bottle.contains_items", itemCount)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        if (isShiftDown()) {
            out.accept(Component.translatable("item.life_xp_challenge.life_bottle.desc")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            out.accept(Component.translatable("lifexp.tooltip.hold_shift")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        out.accept(Component.translatable("lifexp.life_bottle.durability", usesLeft, stack.getMaxDamage())
                .withStyle(durabilityColor));
    }
}
