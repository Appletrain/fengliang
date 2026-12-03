package com.fengliang;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * 蘑菇孢子：右键任意方块种下一株「成长中的蘑菇」。
 *
 * <p>用户 2026-12-01 口径：右键直接种、消耗 1 个；种下的实体见
 * {@link GrowingMushroomEntity}（三阶段 / 尸体加速 / 采摘三次）。
 *
 * <p>用户 2026-12-02 的三次更正，全部落在 {@link MushroomPlanting} 里：
 * <ul>
 *   <li>可以种在任何实体物块上（不限材质、不限原版方块）；</li>
 *   <li>每人同时最多 3 株，达到上限只提示、不消耗；</li>
 *   <li>冒险模式下也能种（原版链路走不到物品层，由 {@code UseBlockCallback} 接管）。</li>
 * </ul>
 * 本类只保留 {@code useOn} 作为正常模式（创造 / 生存）的入口。
 */
public class MushroomSporeItem extends Item {

    public MushroomSporeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        return MushroomPlanting.plant(context.getLevel(), player, context.getItemInHand(),
                context.getClickedPos(), context.getClickedFace(), true);
    }
}
