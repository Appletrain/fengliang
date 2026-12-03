package com.fengliang;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * 胆小鬼商店出售的镇静试剂。
 *
 * <p><b>不能直接右键饮用</b>：必须手持它对着食物拼盘（{@code food_platter}）
 * 或饮料托盘（{@code drink_tray}）右键，把试剂下到盘中的食物/饮料上；
 * 之后第一个拿走并进食/饮用的人会获得镇静效果。具体交互见
 * {@link SedativePlacer}，进食结算见 {@code SedativeFoodMixin}。
 *
 * <p>镇静效果本身已落地：{@code SedativePlayerComponent} 施加上游的
 * {@code ModEffects.MOOD_DRAIN_IMMUNITY} 药水效果（20 秒免疫心情掉落），
 * 并附带解除胆小鬼恐惧、左轮冷却减半。
 */
public final class SedativeItem extends Item {

    public SedativeItem(Properties properties) {
        super(properties);
    }

    /** 不是饮品：没有任何饮用动画，也不会进入 startUsingItem 流程。 */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 0;
    }

    /** 直接右键空挥一律不消耗、不生效。 */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    /** 对方块右键交给 {@link SedativePlacer} 的 UseBlockCallback 统一处理。 */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return InteractionResult.PASS;
    }
}
