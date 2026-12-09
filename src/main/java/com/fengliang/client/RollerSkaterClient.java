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
 * 旱冰运动员的客户端侧：技能键请求、体力副本回写、剩余 tick 倒计时与冰面摩擦判定。
 */
public final class RollerSkaterClient {

    /** 剩余冷却 tick（递减至 0，不依赖跨存档易失真的绝对 tick 差）。 */
    private static int remainingCooldownTicks;

    private RollerSkaterClient() {
    }

    /** 仅在对局运行中且本地玩家存活（非旁观、非创造）且角色为旱冰运动员时激活冰面与技能。 */
    public static boolean isLocalActive(LocalPlayer player) {
        if (player == null || SREClient.gameComponent == null || !SREClient.gameComponent.isRunning()) {
            return false;
        }
        if (player.isSpectator() || player.isCreative()) {
            return false;
        }
        SRERole role = SREClient.gameComponent.getRole(player);
        return role != null && RollerSkaterProvider.ID.equals(role.identifier());
    }

    public static void tickClient() {
        if (remainingCooldownTicks > 0) {
            remainingCooldownTicks--;
        }
    }

    public static void requestDash() {
        ClientPlayNetworking.send(new RollerSkaterDashPayload());
    }

    public static void acceptResult(RollerSkaterDashResultS2CPayload payload, Player player) {
        if (player instanceof PlayerStaminaGetter getter) {
            getter.starrailexpress$setStamina(payload.stamina());
        }
        remainingCooldownTicks = Math.max(0, payload.cooldownTicks());
    }

    public static int cooldownRemainingSeconds() {
        return remainingCooldownTicks <= 0 ? 0 : (remainingCooldownTicks + 19) / 20;
    }

    public static void resetCooldown() {
        remainingCooldownTicks = 0;
    }
}
