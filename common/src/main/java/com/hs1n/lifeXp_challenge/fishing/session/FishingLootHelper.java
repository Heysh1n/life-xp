package com.hs1n.lifeXp_challenge.fishing.session;

import com.hs1n.lifeXp_challenge.LifeXpChallenge;
import com.hs1n.lifeXp_challenge.fishing.FishingCatchTier;
import com.hs1n.lifeXp_challenge.registry.ModItems;
import com.hs1n.lifeXp_challenge.util.ExperienceSourceHelper;
//? if >= 26.2 {
import net.minecraft.advancements.triggers.CriteriaTriggers;
//?} else {
/*import net.minecraft.advancements.CriteriaTriggers;*/
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Определение лута, классификация тира улова, определение окружения для тембра
 * и выдача заранее выпавшего лута (включая ванильную выдачу при отключении тира).
 */
public final class FishingLootHelper {

    private static final Set<Item> KNOWN_JUNK_ITEMS = Set.of(
            Items.LILY_PAD,
            Items.BOWL,
            Items.FISHING_ROD,
            Items.LEATHER,
            Items.LEATHER_BOOTS,
            Items.ROTTEN_FLESH,
            Items.STICK,
            Items.STRING,
            Items.POTION,
            Items.BONE,
            Items.INK_SAC,
            Items.TRIPWIRE_HOOK,
            Items.BAMBOO
    );

    private FishingLootHelper() {}

    public static void triggerFishingRodHooked(ServerPlayer player, ItemStack rodStack,
                                               FishingHook hook, List<ItemStack> awarded) {
        CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, rodStack, hook, awarded);
    }

    public static void spawnAwardedItems(ServerPlayer player, ServerLevel level,
                                         FishingHook hook, List<ItemStack> awarded) {
        for (ItemStack stack : awarded) {
            ItemEntity itemEntity = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), stack);
            double dx = player.getX() - hook.getX();
            double dy = player.getY() - hook.getY();
            double dz = player.getZ() - hook.getZ();
            itemEntity.setDeltaMovement(
                    dx * 0.1,
                    dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08,
                    dz * 0.1
            );
            level.addFreshEntity(itemEntity);

            if (stack.is(ItemTags.FISHES)) {
                player.awardStat(Stats.FISH_CAUGHT, 1);
            }
        }
    }

    /**
     * Мгновенная выдача заранее определённого лута (когда мини-игра отключена для выпавшего тира).
     * Полностью воспроизводит ванильный retrieve без бонусов мини-игры и без переброса loot table.
     */
    public static void deliverPreRolledVanillaCatch(
            ServerPlayer player,
            ServerLevel level,
            FishingHook hook,
            ItemStack rodStack,
            InteractionHand rodHand,
            List<ItemStack> preRolledLoot
    ) {
        List<ItemStack> awarded = new ArrayList<>();
        for (ItemStack s : preRolledLoot) {
            if (!s.isEmpty()) {
                awarded.add(s.copy());
            }
        }

        triggerFishingRodHooked(player, rodStack, hook, awarded);
        spawnAwardedItems(player, level, hook, awarded);

        // Ванильная сфера опыта (1–6 XP) с тегом fishing для достижения Master Angler
        ExperienceSourceHelper.IS_FISHING_XP.set(true);
        try {
            int vanillaXp = level.getRandom().nextInt(6) + 1;
            level.addFreshEntity(new ExperienceOrb(
                    level, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, vanillaXp));
        } finally {
            ExperienceSourceHelper.IS_FISHING_XP.set(false);
        }

        EquipmentSlot slot = rodHand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        rodStack.hurtAndBreak(1, player, slot);
        if (hook != null && !hook.isRemoved()) {
            hook.discard();
        }
    }

    public static List<ItemStack> rollFishingLoot(
            ServerLevel level,
            FishingHook hook,
            ItemStack rodStack,
            float effectiveLuck,
            ResourceKey<LootTable> tableKey
    ) {
        try {
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, hook.position())
                    .withParameter(LootContextParams.TOOL, rodStack.copy())
                    .withParameter(LootContextParams.THIS_ENTITY, hook)
                    .withLuck(effectiveLuck)
                    .create(LootContextParamSets.FISHING);

            LootTable table = level.getServer().reloadableRegistries().getLootTable(tableKey);
            List<ItemStack> rolled = table.getRandomItems(params);
            if (rolled == null || rolled.isEmpty()) {
                return Collections.emptyList();
            }
            List<ItemStack> copy = new ArrayList<>(rolled.size());
            for (ItemStack s : rolled) {
                if (!s.isEmpty()) {
                    copy.add(s.copy());
                }
            }
            return copy;
        } catch (Exception e) {
            LifeXpChallenge.LOGGER.warn("[LIFE-XP] Failed to pre-roll fishing loot table {}", tableKey, e);
            return Collections.emptyList();
        }
    }

    public static FishingCatchTier classifyCatchTier(List<ItemStack> loot) {
        if (loot == null || loot.isEmpty()) {
            return FishingCatchTier.COMMON_FISH;
        }
        FishingCatchTier best = FishingCatchTier.JUNK;
        boolean matchedAny = false;

        for (ItemStack stack : loot) {
            if (stack.isEmpty()) continue;
            FishingCatchTier t = classifySingleStack(stack);
            if (!matchedAny || t.ordinal() > best.ordinal()) {
                best = t;
                matchedAny = true;
            }
        }
        return matchedAny ? best : FishingCatchTier.COMMON_FISH;
    }

    private static FishingCatchTier classifySingleStack(ItemStack stack) {
        Item item = stack.getItem();

        // Аномальные предметы мода LIFE-XP и топовые сокровища -> RARE
        if (item == ModItems.LIFE_BOTTLE.get()
                || item == ModItems.DYNAMIC_XP_BOTTLE.get()
                || item == ModItems.SHIELD_CORE.get()
                || item == Items.ENCHANTED_BOOK
                || item == Items.NAUTILUS_SHELL) {
            return FishingCatchTier.RARE;
        }

        // Зачарованные предметы или классические сокровища -> TREASURE
        ItemEnchantments enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!enchants.isEmpty() || item == Items.NAME_TAG || item == Items.SADDLE || item == Items.BOW) {
            return FishingCatchTier.TREASURE;
        }

        // Обычная рыба -> COMMON_FISH
        if (stack.is(ItemTags.FISHES)) {
            return FishingCatchTier.COMMON_FISH;
        }

        // Известный мусор -> JUNK
        if (KNOWN_JUNK_ITEMS.contains(item)) {
            return FishingCatchTier.JUNK;
        }

        // Неизвестный/модовый лут -> безопасный тир COMMON_FISH
        return FishingCatchTier.COMMON_FISH;
    }

    public static String detectEnvironment(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);

        if ((!level.canSeeSky(pos.above()) && pos.getY() < 55)
                || biome.is(Biomes.DRIPSTONE_CAVES)
                || biome.is(Biomes.LUSH_CAVES)) {
            return "cave";
        }

        if (biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP)) {
            return "swamp";
        }

        if (biome.is(Biomes.WARM_OCEAN)
                || biome.is(Biomes.LUKEWARM_OCEAN)
                || biome.is(Biomes.DEEP_LUKEWARM_OCEAN)
                || biome.is(BiomeTags.IS_JUNGLE)) {
            return "warm_water";
        }

        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN)) {
            return "ocean";
        }

        if (biome.is(BiomeTags.IS_RIVER)) {
            return "river";
        }

        return "default";
    }

    public static String formatCaughtSummary(List<ItemStack> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(s.getHoverName().getString());
            if (s.getCount() > 1) {
                sb.append(" x").append(s.getCount());
            }
        }
        String str = sb.toString();
        return str.length() > 240 ? str.substring(0, 237) + "..." : str;
    }
}
