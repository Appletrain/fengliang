package com.fengliang.client;

import com.fengliang.RollerSkaterProvider;
import com.fengliang.network.RollerSkaterDashPayload;
import com.fengliang.network.RollerSkaterDashResultS2CPayload;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.util.PlayerStaminaGetter;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * 旱冰运动员的客户端侧：技能键请求、体力副本回写、冷却倒计时、冰面摩擦判定。
 *
 * <p>三件事都必须在客户端做：
 * <ul>
 *   <li>技能键沿用上游默认 G（{@code NoellesrolesClient.abilityBind}），不新增按键；</li>
 *   <li>体力是双端本地推进、无同步包，服务端扣完要把值回给本人写本地副本
 *       （见 {@link RollerSkaterDashResultS2CPayload}）；</li>
 *   <li>玩家移动由客户端权威计算，摩擦只在这里生效 → 见
 *       {@code RollerSkaterFrictionMixin}，这里只提供「我是不是旱冰运动员」的判定。</li>
 * </ul>
 *
 * <p>冷却倒计时用<b>客户端 tick</b>而不是墙钟：上游服务端按 tick 扣冷却，用毫秒换算会在
 * 服务端卡 tick（TPS 波动）时与真实剩余对不上。HUD 见 {@link RollerSkaterHud}。
 */
public final class RollerSkaterClient {

    /** 客户端 tick 计数，只服务于冷却倒计时显示。 */
    private static int clientTicks;
    /** 冷却结束的客户端 tick，0 / 已过期表示就绪。 */
    private static int cooldownUntilTick;

    private RollerSkaterClient() {
    }

    /** 本地玩家是否为旱冰运动员（只判角色，不判存活：尸体与旁观交给上游）。 */
    public static boolean isLocalActive(LocalPlayer player) {
        if (player == null || SREClient.gameComponent == null) {
            return false;
        }
        SRERole role = SREClient.gameComponent.getRole(player);
        return role != null && RollerSkaterProvider.ID.equals(role.identifier());
    }

    /** 每客户端 tick 推进一次（由 {@code FengLiangClient} 的 tick 回调驱动）。 */
    public static void tickClient() {
        if (clientTicks == Integer.MAX_VALUE) {
            clientTicks = 0;
        }
        clientTicks++;
    }

    /** 按下技能键：把请求交给服务端做冷却 / 体力 / 站地校验，客户端不预测位移。 */
    public static void requestDash() {
        ClientPlayNetworking.send(new RollerSkaterDashPayload());
    }

    /** 服务端权威结果：把体力写回本地副本，HUD 体力条才会立刻缩短；同时刷新冷却倒计时。 */
    public static void acceptResult(RollerSkaterDashResultS2CPayload payload, Player player) {
        if (player instanceof PlayerStaminaGetter getter) {
            getter.starrailexpress$setStamina(payload.stamina());
        }
        if (payload.cooldownTicks() > 0) {
            cooldownUntilTick = clientTicks + payload.cooldownTicks();
        }
    }

    /** 冷却剩余秒数（向上取整），0 = 就绪。 */
    public static int cooldownRemainingSeconds() {
        int remain = cooldownUntilTick - clientTicks;
        return remain <= 0 ? 0 : (remain + 19) / 20;
    }

    /** 开局 / 结束时清掉倒计时，避免跨局残留。 */
    public static void resetCooldown() {
        cooldownUntilTick = 0;
    }
}
