package com.fengliang;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * 孢子菇：右键种下一朵「棕蘑菇地雷」。
 *
 * <p>用户 2026-12-02 更正，彻底取代了 2026-12-01 的「右键布置 / 潜行抛出」：
 * <ul>
 *   <li><b>取消投掷与原地布置</b>，孢子菇只剩「种」这一种用法；</li>
 *   <li>种下的是实体 {@link SporeBombEntity}，外观按<b>棕色蘑菇</b>渲染；</li>
 *   <li>每人同时最多 3 朵；</li>
 *   <li>爆炸<b>不造成任何伤害</b>，只给缓慢 + 失明 + 幻觉。</li>
 * </ul>
 * 手持图标仍是红色蘑菇（用户明确「手持与种下不一致也没关系」）。
 */
public class SporeBombItem extends Item {

    public SporeBombItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        return MushroomPlanting.plant(context.getLevel(), player, context.getItemInHand(),
                context.getClickedPos(), context.getClickedFace(), false);
    }
}
