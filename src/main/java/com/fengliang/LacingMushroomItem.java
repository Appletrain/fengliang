package com.fengliang;

import io.wifi.starrailexpress.content.block.FoodPlatterBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * 可混入食物 / 饮料的蘑菇（见手青 / 未知蘑菇 / 毒蘑菇）。
 *
 * <p>不能直接吃。<b>真正的下药入口在托盘方块侧</b> —— 见
 * {@code mixin/PlatterBlockMushroomMixin} 的 {@code useWithoutItem} HEAD 注入：
 * 与上游护盾药剂（{@code defense_vial}）逐项一致，只要手拿这三种蘑菇之一右键托盘即可，
 * <b>空托盘也能下</b>，不要求托盘里先有食物。
 *
 * <p>本类的 {@code useOn} 只剩一个用途：点到的不是托盘时给一句提示。
 * 点到托盘时流程在方块层就被消费掉，根本走不到这里。
 */
public class LacingMushroomItem extends Item {

    private final MushroomLacing.Kind kind;

    public LacingMushroomItem(Properties properties, MushroomLacing.Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public MushroomLacing.Kind kind() {
        return this.kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        // 托盘由方块层处理；这里只负责「点错地方」的提示，且只由服务端发一次。
        if (context.getLevel().isClientSide) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof FoodPlatterBlock) {
            return InteractionResult.PASS;
        }
        player.displayClientMessage(
                Component.translatable("message.fengliang.mushroom.need_tray"), true);
        return InteractionResult.CONSUME;
    }
}
