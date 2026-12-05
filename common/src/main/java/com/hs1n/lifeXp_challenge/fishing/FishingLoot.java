package com.hs1n.lifeXp_challenge.fishing;

import com.hs1n.lifeXp_challenge.registry.ModItems;
import com.hs1n.lifeXp_challenge.util.ExperienceSourceHelper;
//? if >= 26.2 {
import net.minecraft.advancements.triggers.CriteriaTriggers;
//?} else {
/*import net.minecraft.advancements.CriteriaTriggers;*/
//?}
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class FishingLoot {

    private static final Set<Item> JUNK_ITEMS = Set.of(
            Items.LILY_PAD, Items.BOWL, Items.FISHING_ROD, Items.LEATHER,
            Items.LEATHER_BOOTS, Items.ROTTEN_FLESH, Items.STICK, Items.STRING,
            Items.POTION, Items.BONE, Items.INK_SAC, Items.TRIPWIRE_HOOK, Items.BAMBOO
    );

    private FishingLoot() {}

    public static List<ItemStack> rollLoot(
            ServerLevel level,
            FishingHook hook,
            ItemStack rodStack,
            float luck,
            ResourceKey<LootTable> tableKey
    ) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, hook.position())
                .withParameter(LootContextParams.TOOL, rodStack.copy())
                .withParameter(LootContextParams.THIS_ENTITY, hook)
                .withLuck(luck)
                .create(LootContextParamSets.FISHING);

        LootTable table = level.getServer().reloadableRegistries().getLootTable(tableKey);
        List<ItemStack> rolled = table.getRandomItems(params);
        if (rolled.isEmpty()) {
            return Collections.emptyList();
        }
        List<ItemStack> copy = new ArrayList<>(rolled.size());
        for (ItemStack stack : rolled) {
            if (!stack.isEmpty()) {
                copy.add(stack.copy());
            }
        }
        return copy;
    }

    public static FishingCatchTier classifyTier(List<ItemStack> loot) {
        if (loot == null || loot.isEmpty()) {
            return FishingCatchTier.COMMON_FISH;
        }
        FishingCatchTier best = FishingCatchTier.JUNK;
        boolean matched = false;
        for (ItemStack stack : loot) {
            if (stack.isEmpty()) continue;
            FishingCatchTier tier = classifyStack(stack);
            if (!matched || tier.ordinal() > best.ordinal()) {
                best = tier;
                matched = true;
            }
        }
        return matched ? best : FishingCatchTier.COMMON_FISH;
    }

    private static FishingCatchTier classifyStack(ItemStack stack) {
        Item item = stack.getItem();
        if (item == ModItems.LIFE_BOTTLE.get()
                || item == ModItems.DYNAMIC_XP_BOTTLE.get()
                || item == ModItems.SHIELD_CORE.get()
                || item == Items.ENCHANTED_BOOK
                || item == Items.NAUTILUS_SHELL) {
            return FishingCatchTier.RARE;
        }
        ItemEnchantments enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!enchants.isEmpty() || item == Items.NAME_TAG || item == Items.SADDLE || item == Items.BOW) {
            return FishingCatchTier.TREASURE;
        }
        if (stack.is(ItemTags.FISHES)) {
            return FishingCatchTier.COMMON_FISH;
        }
        if (JUNK_ITEMS.contains(item)) {
            return FishingCatchTier.JUNK;
        }
        return FishingCatchTier.COMMON_FISH;
    }

    public static void triggerHookedCriteria(ServerPlayer player, ItemStack rod, FishingHook hook, List<ItemStack> awarded) {
        CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, rod, hook, awarded);
    }

    public static void spawnCatchItems(ServerPlayer player, ServerLevel level, FishingHook hook, List<ItemStack> awarded) {
        for (ItemStack stack : awarded) {
            ItemEntity drop = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), stack);
            double dx = player.getX() - hook.getX();
            double dy = player.getY() - hook.getY();
            double dz = player.getZ() - hook.getZ();
            drop.setDeltaMovement(
                    dx * 0.1,
                    dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08,
                    dz * 0.1
            );
            level.addFreshEntity(drop);

            if (stack.is(ItemTags.FISHES)) {
                player.awardStat(Stats.FISH_CAUGHT, 1);
            }
        }
    }

    public static void deliverVanillaCatch(
            ServerPlayer player,
            ServerLevel level,
            FishingHook hook,
            ItemStack rod,
            InteractionHand hand,
            List<ItemStack> preRolled
    ) {
        List<ItemStack> awarded = new ArrayList<>();
        for (ItemStack stack : preRolled) {
            if (!stack.isEmpty()) {
                awarded.add(stack.copy());
            }
        }
        triggerHookedCriteria(player, rod, hook, awarded);
        spawnCatchItems(player, level, hook, awarded);

        ExperienceSourceHelper.IS_FISHING_XP.set(true);
        try {
            int xp = level.getRandom().nextInt(6) + 1;
            level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, xp));
        } finally {
            ExperienceSourceHelper.IS_FISHING_XP.set(false);
        }

        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        rod.hurtAndBreak(1, player, slot);
        if (!hook.isRemoved()) {
            hook.discard();
        }
    }

    public static boolean tryUpgradeFishingLootEnchantment(ServerLevel level, ItemStack stack) {
        if (level == null || stack == null || stack.isEmpty()) return false;

        ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (current.isEmpty()) return false;

        List<Holder<Enchantment>> nonCurses = new ArrayList<>();
        for (Holder<Enchantment> holder : current.keySet()) {
            if (!holder.is(EnchantmentTags.CURSE)) {
                nonCurses.add(holder);
            }
        }

        if (!nonCurses.isEmpty()) {
            int start = level.getRandom().nextInt(nonCurses.size());
            for (int i = 0; i < nonCurses.size(); i++) {
                Holder<Enchantment> picked = nonCurses.get((start + i) % nonCurses.size());
                if (tryApplyCompatibleEnchantment(level, stack, picked)) {
                    return true;
                }
            }
            return false;
        }

        Holder<Enchantment> fallback = pickRandomCompatibleEnchantment(level, stack, current);
        return fallback != null && tryApplyCompatibleEnchantment(level, stack, fallback);
    }

    public static boolean tryApplyCompatibleEnchantment(
            ServerLevel level,
            ItemStack stack,
            Holder<Enchantment> candidate
    ) {
        if (level == null || stack == null || stack.isEmpty() || candidate == null) return false;

        boolean isBook = stack.is(Items.ENCHANTED_BOOK);
        if (!isBook && !candidate.value().canEnchant(stack)) return false;

        ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        int currentLevel = current.getLevel(candidate);

        if (currentLevel > 0) {
            int maxLevel = candidate.value().getMaxLevel();
            if (currentLevel < maxLevel) {
                ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
                mutable.set(candidate, Math.min(maxLevel, currentLevel + 1));
                EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
                return true;
            }

            Holder<Enchantment> fallback = pickRandomCompatibleEnchantment(level, stack, current);
            if (fallback == null) return false;

            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
            mutable.set(fallback, 1);
            EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
            return true;
        }

        if (!EnchantmentHelper.isEnchantmentCompatible(current.keySet(), candidate)) {
            return false;
        }

        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.set(candidate, 1);
        EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
        return true;
    }

    private static Holder<Enchantment> pickRandomCompatibleEnchantment(
            ServerLevel level,
            ItemStack stack,
            ItemEnchantments current
    ) {
        boolean isBook = stack.is(Items.ENCHANTED_BOOK);
        List<Holder<Enchantment>> compatible = new ArrayList<>();

        level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .listElements()
                .forEach(holder -> {
                    if (holder.is(EnchantmentTags.CURSE)) return;
                    if (!holder.is(EnchantmentTags.IN_ENCHANTING_TABLE)) return;
                    if (!isBook && !holder.value().canEnchant(stack)) return;
                    if (current.getLevel(holder) > 0) return;
                    if (!EnchantmentHelper.isEnchantmentCompatible(current.keySet(), holder)) return;
                    compatible.add(holder);
                });

        if (compatible.isEmpty()) return null;
        return compatible.get(level.getRandom().nextInt(compatible.size()));
    }

    public static String formatSummary(List<ItemStack> awarded) {
        if (awarded == null || awarded.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (ItemStack stack : awarded) {
            if (stack.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(", ");
            if (stack.getCount() > 1) {
                sb.append(stack.getCount()).append("x ");
            }
            sb.append(stack.getHoverName().getString());
        }
        String text = sb.toString();
        return text.length() > 240 ? text.substring(0, 237) + "..." : text;
    }
}
