package com.hs1n.lifeXp_challenge.service;

import com.hs1n.lifeXp_challenge.util.ExperienceOrbHelper;
import dev.architectury.event.EventResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class CropHarvestService {

    private CropHarvestService() {}

    public static EventResult onRightClickBlock(Player player, InteractionHand hand, BlockPos pos, Direction face) {
        if (player.level().isClientSide() || hand != InteractionHand.MAIN_HAND) return EventResult.pass();
        if (!(player.level() instanceof ServerLevel level) || !(player instanceof ServerPlayer serverPlayer)) {
            return EventResult.pass();
        }

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            return EventResult.pass();
        }

        harvestCrop(level, serverPlayer, pos, state, crop);

        ItemStack tool = serverPlayer.getMainHandItem();
        if (tool.is(ItemTags.HOES) && XpHarvesterService.getHarvesterLevel(tool) >= 2) {
            tool.hurtAndBreak(1, serverPlayer, EquipmentSlot.MAINHAND);
            int extra = 0;
            for (int dx = -1; dx <= 1 && extra < 3 && !tool.isEmpty(); dx++) {
                for (int dz = -1; dz <= 1 && extra < 3 && !tool.isEmpty(); dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos nearby = pos.offset(dx, 0, dz);
                    BlockState nearbyState = level.getBlockState(nearby);
                    if (nearbyState.getBlock() instanceof CropBlock nearbyCrop && nearbyCrop.isMaxAge(nearbyState)) {
                        harvestCrop(level, serverPlayer, nearby, nearbyState, nearbyCrop);
                        tool.hurtAndBreak(1, serverPlayer, EquipmentSlot.MAINHAND);
                        extra++;
                    }
                }
            }
        }

        return EventResult.interruptTrue();
    }

    private static void harvestCrop(ServerLevel level, ServerPlayer player, BlockPos pos,
                                    BlockState state, CropBlock crop) {
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null, player, player.getMainHandItem()));
        List<ItemStack> seedDrops = Block.getDrops(crop.getStateForAge(0), level, pos, null, player, ItemStack.EMPTY);
        ItemStack seed = seedDrops.isEmpty() ? ItemStack.EMPTY : seedDrops.getFirst();

        for (int i = 0; i < drops.size(); i++) {
            ItemStack drop = drops.get(i);
            if (ItemStack.isSameItem(drop, seed)) {
                if (drop.getCount() > 1) {
                    drop.shrink(1);
                } else {
                    drops.remove(i);
                }
                break;
            }
        }

        for (ItemStack drop : drops) {
            if (drop.isEmpty()) continue;
            ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }

        level.setBlock(pos, crop.getStateForAge(0), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);

        if (XpHarvesterService.getHarvesterLevel(player.getMainHandItem()) > 0) {
            ExperienceOrbHelper.spawnClumpedOrb(level, Vec3.atCenterOf(pos), 1 + level.getRandom().nextInt(2));
        }
    }
}
