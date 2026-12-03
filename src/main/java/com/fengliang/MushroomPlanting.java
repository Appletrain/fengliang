package com.fengliang;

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
import net.minecraft.world.phys.Vec3;

/**
 * 「蘑菇孢子 / 孢子菇」右键种植的统一入口。
 *
 * <p>用户 2026-12-02 口径：
 * <ul>
 *   <li>两种物品都<b>右键种在任何实体物块上</b>（不限材质、不限原版方块）；</li>
 *   <li>每人分开限 3 株（见 {@link MushroomPlantTracker}）；</li>
 *   <li><b>冒险模式也要能种</b>。</li>
 * </ul>
 *
 * <p>为什么冒险模式要单独接一层：正常模式走物品自己的 {@code useOn}（原版
 * {@code ServerPlayerGameMode.useItemOn} 会在 {@code useWithoutItem} 之后调用它），
 * 但冒险模式下原版不允许玩家「使用物品改变方块」，这次右键到不了物品层。
 * 这里用 Fabric 的 {@link UseBlockCallback} 在 {@code interactBlock} 的 HEAD 先接住，
 * <b>只在 {@code abilities.mayBuild == false}（即冒险 / 受限模式）时接管</b>：
 * 正常模式下回调直接 PASS，仍走物品 {@code useOn}，两条路互斥、不会种两株。
 */
public final class MushroomPlanting {

    private MushroomPlanting() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || level.isClientSide) {
                return InteractionResult.PASS;
            }
            // 只有「不能建造」的模式（冒险）才需要在这里接管；创造 / 生存交给物品的 useOn。
            if (player.getAbilities().mayBuild || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(MushroomItems.SPORE)) {
                return plant(level, player, stack,
                        hitResult.getBlockPos(), hitResult.getDirection(), true);
            }
            if (stack.is(MushroomItems.SPORE_BOMB)) {
                return plant(level, player, stack,
                        hitResult.getBlockPos(), hitResult.getDirection(), false);
            }
            return InteractionResult.PASS;
        });
    }

    /**
     * 种下一株蘑菇 / 埋下一朵孢子菇。
     *
     * @param spore true = 孢子（成长蘑菇），false = 孢子菇（棕蘑菇地雷）
     */
    public static InteractionResult plant(Level level, Player player, ItemStack stack,
            BlockPos clicked, Direction face, boolean spore) {
        if (player == null || stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            // 客户端只做预测，真正的实体由服务端生成。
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

        if (spore) {
            GrowingMushroomEntity mushroom = GrowingMushroomEntity.create(
                    level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, player);
            level.addFreshEntity(mushroom);
            MushroomPlantTracker.register(player, mushroom.getUUID(), category);
        } else {
            SporeBombEntity mine = SporeBombEntity.plant(level, Vec3.atBottomCenterOf(target), player);
            level.addFreshEntity(mine);
            MushroomPlantTracker.register(player, mine.getUUID(), category);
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
     * 找落点：点击面相邻格 → 该方块上方 → 沿点击方向外推 2 格。
     *
     * <p>「可放置」的判据是<b>该格没有碰撞体积</b>（{@code getCollisionShape(...).isEmpty()}），
     * 不区分原版方块与模组方块、也不要求 {@code canBeReplaced()} —— 空气、水、岩浆、雪层、
     * 高草、蛛网、以及任何无碰撞的模组方块都能种；被点到的方块本身只要是个实体物块即可。
     * 唯一被排除的是「这一格已经被实心方块占住」，此时沿点击方向继续外推。
     */
    public static BlockPos resolvePlantPos(Level level, BlockPos clicked, Direction face) {
        BlockPos primary = clicked.relative(face);
        if (isEmptyAt(level, primary)) {
            return primary;
        }
        BlockPos above = clicked.above();
        if (isEmptyAt(level, above)) {
            return above;
        }
        BlockPos probe = primary;
        for (int i = 0; i < 2; i++) {
            probe = probe.relative(face);
            if (isEmptyAt(level, probe)) {
                return probe;
            }
        }
        return null;
    }

    private static boolean isEmptyAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
