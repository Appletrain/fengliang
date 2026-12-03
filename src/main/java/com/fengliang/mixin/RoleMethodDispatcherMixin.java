package com.fengliang.mixin;

import com.fengliang.AlcoholismModifier;
import com.fengliang.NunPrayerManager;
import com.fengliang.NunProvider;
import io.wifi.starrailexpress.api.RoleMethodDispatcher;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.progression.ProgressionDataManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 任务完成入口的两个用途：
 *
 * <ol>
 *   <li>词条「酗酒」：读取 quest 参数识别 DRINK 任务。SRE 没有公开的「任务完成事件」，
 *       只能从 {@code callOnFinishQuest} 的入参拿。</li>
 *   <li>修女祷告：用户 2026-12-02 要求「修女完成下个任务时终止祷告，本次任务不得到金币，
 *       并给予被祷告者 50 金币」。这里在 HEAD 取消原方法，再手工补回上游除「发钱」以外的
 *       两件事：任务进度登记（{@code ProgressionDataManager.onRoundQuestFinished}）与
 *       角色钩子（{@code SRERole.onFinishQuest}）。</li>
 * </ol>
 *
 * <p><b>为什么不用 {@code @Redirect}（2026-12-02 崩溃教训）</b>：
 * {@code callOnFinishQuest} 里只有一处 {@code addToBalance(I)V}，xiaoyu 的
 * {@code TraitorTaskRewardMixin} 也 {@code @Redirect} 这同一个 invoke。Mixin 的
 * {@code RedirectInjector} 按 {@code redirector} 装饰带做 priority 比较，相等即跳过后来者；
 * 两边都是 1000 时我们抢到、对方被跳过，而对方是 critical 注入 →
 * {@code InjectionError (0/1 succeeded)} → 类转换失败 → 客户端崩溃。
 * 只要还占这个 invoke，谁输谁崩，所以改为 HEAD 注入，彻底不参与 redirect 冲突。
 */
@Mixin(RoleMethodDispatcher.class)
public abstract class RoleMethodDispatcherMixin {

    @Inject(
            method = "callOnFinishQuest(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;IZ)V",
            at = @At("HEAD"))
    private static void fengliang$alcoholismOnQuestStart(
            Player player, String quest, int taskStreak, boolean parallelTask, CallbackInfo ci) {
        if (!"drink".equals(quest)) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            AlcoholismModifier.onDrinkTaskStart(serverPlayer);
        }
    }

    @Inject(
            method = "callOnFinishQuest(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;IZ)V",
            at = @At("RETURN"))
    private static void fengliang$alcoholismOnQuestEnd(
            Player player, String quest, int taskStreak, boolean parallelTask, CallbackInfo ci) {
        if (!"drink".equals(quest)) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            AlcoholismModifier.onDrinkTaskEnd(serverPlayer);
        }
    }

    /**
     * 修女祷告终止点：只有「正在祷告的修女完成下一个任务」才会取消原方法。
     *
     * <p>取消后按上游顺序补回：进度登记 → 给被祷告者 50（{@link NunProvider#onNunTaskFinished}
     * 内含结束祷告与冷却）→ 角色 {@code onFinishQuest} 钩子。发钱逻辑天然被跳过，
     * 即「本次任务不得到金币」。
     *
     * <p>酗酒词条额外补一次 {@code onDrinkTaskEnd}：取消会让 RETURN 注入不生效，
     * 而该方法是 {@code remove} 语义、重复调用安全。
     */
    @Inject(
            method = "callOnFinishQuest(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;IZ)V",
            at = @At("HEAD"),
            cancellable = true)
    private static void fengliang$nunTaskGift(
            Player player, String quest, int taskStreak, boolean parallelTask, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!NunPrayerManager.isPrayingNun(serverPlayer.getUUID())) {
            return;
        }
        // 2026-12-03：isPrayingNun 与 onNunTaskFinished 的成立条件不完全一致 ——
        // 后者还要求 isNun。两者不一致时（角色已变更、祷告对象被清掉）如果照样 cancel，
        // 上游的发钱段会被跳过，修女这一单任务的金币就白吞了。所以这里先对齐条件，
        // 不成立就整个放行，走上游原逻辑拿正常任务金币。
        if (!NunProvider.isNun(serverPlayer)) {
            return;
        }

        // 顺序对齐上游：先登记任务进度，再发钱/转赠，最后跑角色钩子。
        ProgressionDataManager.onRoundQuestFinished(serverPlayer, quest);
        NunProvider.onNunTaskFinished(serverPlayer);

        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(serverPlayer.level());
        SRERole role = game == null ? null : game.getRole(serverPlayer);
        if (role != null) {
            role.onFinishQuest(serverPlayer, quest);
        }

        if ("drink".equals(quest)) {
            AlcoholismModifier.onDrinkTaskEnd(serverPlayer);
        }

        ci.cancel();
    }
}
