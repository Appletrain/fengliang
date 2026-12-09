package com.fengliang;

import io.wifi.starrailexpress.content.block.CargoBoxBlock;
import io.wifi.starrailexpress.content.block.DoorPartBlock;
import io.wifi.starrailexpress.content.block.EntityInteractionPanelBlock;
import io.wifi.starrailexpress.content.block.MinigameQuestPanelBlock;
import io.wifi.starrailexpress.content.block.MountableBlock;
import io.wifi.starrailexpress.content.block.PlatterBlock;
import io.wifi.starrailexpress.content.block.SecurityMonitorBlock;
import io.wifi.starrailexpress.content.block.TMMButtonBlock;
import io.wifi.starrailexpress.content.block.ToggleableFacingLightBlock;
import io.wifi.starrailexpress.content.block.ToiletBlock;
import io.wifi.starrailexpress.content.block.TrimmedBedBlock;
import io.wifi.starrailexpress.content.block.VentHatchBlock;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.content.block.scene.TrashCanBlock;

/**
 * 「蘑菇孢子 / 孢子菇」右键种植的统一入口。
 *
 * <p>校验下方实心支撑避免悬空/贴天花板种植、校验 {@code addFreshEntity} 返回值防止失败扣名额与物品，
 * 并在冒险模式回调里放行门/按钮/拉杆/托盘交互与同步客户端返回结果。
 */
public final class MushroomPlanting {

    private MushroomPlanting() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            if (player.getAbilities().mayBuild || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            boolean isSpore = stack.is(MushroomItems.SPORE);
            boolean isBomb = !isSpore && stack.is(MushroomItems.SPORE_BOMB);
            if (!isSpore && !isBomb) {
                return InteractionResult.PASS;
            }
            // 不拦截门、活板门、按钮、拉杆与托盘等可交互方块。
            Block clickedBlock = level.getBlockState(hitResult.getBlockPos()).getBlock();
            if (isInteractiveBlock(clickedBlock)) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            return plant(level, player, stack, hitResult.getBlockPos(), hitResult.getDirection(), isSpore);
        });
    }

    private static boolean isInteractiveBlock(Block block) {
        return block instanceof DoorBlock
                || block instanceof DoorPartBlock
                || block instanceof TrapDoorBlock
                || block instanceof FenceGateBlock
                || block instanceof ButtonBlock
                || block instanceof TMMButtonBlock
                || block instanceof LeverBlock
                || block instanceof PlatterBlock
                || block instanceof ToiletBlock
                || block instanceof TrimmedBedBlock
                || block instanceof MountableBlock
                || block instanceof VentHatchBlock
                || block instanceof SecurityMonitorBlock
                || block instanceof CargoBoxBlock
                || block instanceof ToggleableFacingLightBlock
                || block instanceof EntityInteractionPanelBlock
                || block instanceof MinigameQuestPanelBlock
                || block instanceof TrashCanBlock;
    }

    public static InteractionResult plant(Level level, Player player, ItemStack stack,
            BlockPos clicked, Direction face, boolean spore) {
        if (player == null || stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        MushroomPlantTracker.Category category = spore
                ? MushroomPlantTracker.Category.SPORE
                : MushroomPlantTracker.Category.BOMB;
        if (!MushroomPlantTracker.canPlant(player, category)) {
            player.displayClientMessage(Component.translatable(spore
                    ? "message.fengliang.mushroom.spore_limit"
                    : "message.fengliang.mushroom.bomb_limit"), true);
            return InteractionResult.CONSUME;
        }
        BlockPos target = resolvePlantPos(level, clicked, face);
        if (target == null) {
            player.displayClientMessage(
                    Component.translatable("message.fengliang.mushroom.need_ground"), true);
            return InteractionResult.CONSUME;
        }

        boolean added;
        if (spore) {
            GrowingMushroomEntity mushroom = GrowingMushroomEntity.create(
                    level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, player);
            added = level.addFreshEntity(mushroom);
            if (added) {
                MushroomPlantTracker.register(player, mushroom.getUUID(), category);
            }
        } else {
            SporeBombEntity mine = SporeBombEntity.plant(level, Vec3.atBottomCenterOf(target), player);
            added = level.addFreshEntity(mine);
            if (added) {
                MushroomPlantTracker.register(player, mine.getUUID(), category);
            }
        }
        if (!added) {
            return InteractionResult.FAIL;
        }
        level.playSound(null, target, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS,
                0.7F, spore ? 1.0F : 0.9F);
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            MushroomPlantTracker.sync(serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * 找合法落点：目标格必须无碰撞体积且正下方存在实心方块支撑（禁止贴天花板或悬空种植）。
     */
    public static BlockPos resolvePlantPos(Level level, BlockPos clicked, Direction face) {
        if (face == Direction.DOWN) {
            return null;
        }
        BlockPos primary = clicked.relative(face);
        if (isValidPlantSpot(level, primary)) {
            return primary;
        }
        BlockPos above = clicked.above();
        if (isValidPlantSpot(level, above)) {
            return above;
        }
        BlockPos probe = primary;
        for (int i = 0; i < 2; i++) {
            probe = probe.relative(face);
            if (isValidPlantSpot(level, probe)) {
                return probe;
            }
        }
        return null;
    }

    private static boolean isValidPlantSpot(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            return false;
        }
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }
}
