package com.fengliang.mixin;

import com.fengliang.AlcoholismModifier;
import com.fengliang.NunProvider;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.wifi.starrailexpress.api.RoleMethodDispatcher;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 任务完成入口统一包裹：词条「酗酒」+ 修女祷告任务转赠。
 *
 * <p>采用 {@link WrapMethod} 完整保留上游 {@code callOnFinishQuest} 控制流：
 * <ul>
 *   <li>完全不触碰方法内部的 {@code addToBalance} 指令，与 {@code xiaoyu} 的 {@code TraitorTaskRewardMixin} 零冲突；</li>
 *   <li>完整保留 {@code TaskmasterGiveCoinsMixin}（TAIL）及所有第三方模组钩子，不再 HEAD 取消；</li>
 *   <li>{@code AlcoholismModifier} 的余额记录受 {@code try / finally} 保护，异常不泄漏；</li>
 *   <li>仅当 {@link NunProvider#onNunTaskFinished} 返回 {@code true} 时回退修女自身该次任务入账。</li>
 * </ul>
 */
@Mixin(RoleMethodDispatcher.class)
public abstract class RoleMethodDispatcherMixin {

    @WrapMethod(method = "callOnFinishQuest(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;IZ)V")
    private static void fengliang$wrapFinishQuest(Player player, String quest, int taskStreak,
            boolean parallelTask, Operation<Void> original) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            original.call(player, quest, taskStreak, parallelTask);
            return;
        }
        boolean drinkQuest = "drink".equals(quest);
        boolean nunPraying = NunProvider.isActivePrayingNun(serverPlayer);
        SREPlayerShopComponent shop = nunPraying ? SREPlayerShopComponent.KEY.getNullable(serverPlayer) : null;
        int balanceBefore = shop != null ? shop.balance : 0;

        if (drinkQuest) {
            AlcoholismModifier.onDrinkTaskStart(serverPlayer);
        }
        try {
            original.call(player, quest, taskStreak, parallelTask);
            if (nunPraying && NunProvider.onNunTaskFinished(serverPlayer)) {
                if (shop != null && shop.balance > balanceBefore) {
                    shop.setBalance(balanceBefore);
                }
            }
        } finally {
            if (drinkQuest) {
                AlcoholismModifier.onDrinkTaskEnd(serverPlayer);
            }
        }
    }
}
