package com.fengliang.mixin;

import com.fengliang.KingProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.game.modes.SREMurderGameMode;
import io.wifi.starrailexpress.game.utils.RoleInstance;
import org.agmas.harpymodloader.modded_murder.RoleAssignmentPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * 保证 King「不占用警长位置」。
 *
 * <p>上游 {@code SREMurderGameMode.getAllRoles} 本身支持零占位：它统计各池抽到的
 * {@code getOccupiedRoleCount() <= 0} 的角色数，再从<b>同一个池</b>补抽同等数量。
 * 但警长池的谓词（{@code lambda$getAllRoles$7}）是
 * {@code !VANNILA_ROLES.contains(role) && isVigilanteTeam() && ...}，
 * 原版警长被排除在池外，所以警长池里只有本附属包的 King 与静默猎手两张牌。
 * 一旦静默猎手本局没掷中或被基础配额抽走，补抽就无牌可抽 →
 * 警长总数退化成「杀手数」，King 看起来就占掉了一个警长位。
 *
 * <p>这里在 {@code getAllRoles} 返回处做确定性兜底：结果里出现 King 且
 * 「警长数 &lt; 杀手数 + 1」时，把等量的平民名额换成原版警长
 * （{@link TMMRoles#VIGILANTE}）。总数不变（上游是按剩余人数补平民的），
 * 因此不会影响玩家与角色的配对数量。
 */
@Mixin(SREMurderGameMode.class)
public abstract class SREMurderGameModeKingSlotMixin {

    @Inject(
            method = "getAllRoles(IIIIILorg/agmas/harpymodloader/modded_murder/RoleAssignmentPool;"
                    + "Lorg/agmas/harpymodloader/modded_murder/RoleAssignmentPool;"
                    + "Lorg/agmas/harpymodloader/modded_murder/RoleAssignmentPool;"
                    + "Lorg/agmas/harpymodloader/modded_murder/RoleAssignmentPool;ZI)Ljava/util/List;",
            at = @At("RETURN"))
    private static void fengliang$kingDoesNotOccupyVigilanteSlot(
            int killerCount,
            int vigilanteCount,
            int neutralCount,
            int playerCount,
            int forcedCount,
            RoleAssignmentPool killerPool,
            RoleAssignmentPool neutralPool,
            RoleAssignmentPool vigilantePool,
            RoleAssignmentPool civilianPool,
            boolean allowCompanion,
            int retryLimit,
            CallbackInfoReturnable<List<RoleInstance>> cir) {
        try {
            fengliang$topUpVigilante(cir.getReturnValue());
        } catch (Throwable ignored) {
            // 上游结构调整时保持原分配结果，绝不阻断开局。
        }
    }

    /**
     * 有 King 时把警长总数补到「杀手数 + 1」。
     *
     * <p>King 自己也算一个警长（{@code isVigilanteTeam()} 为 true），
     * 所以正常情况下只需要保证 vigilantes == killers + 1。
     */
    private static void fengliang$topUpVigilante(List<RoleInstance> roles) {
        if (roles == null || roles.isEmpty()) {
            return;
        }

        boolean hasKing = false;
        int killers = 0;
        int vigilantes = 0;
        for (RoleInstance instance : roles) {
            SRERole role = instance.role();
            if (role == null) {
                continue;
            }
            if (KingProvider.KING_ID.equals(role.identifier())) {
                hasKing = true;
                vigilantes++;
            } else if (role.isKiller()) {
                // 用户 2026-12-02 21:10 选定：按「杀手阵营」数，而不是 canUseKiller。
                // isKiller() = !isInnocent && !isNeutrals && !isNeutralForKiller && canUseKiller，
                // 正好等于杀手池的谓词（lambda$getAllRoles$6 另加原版/异模式过滤），
                // 因此「补警依据」与「实际抽进杀手池的人数」永远一致。
                // 若用 canUseKiller()，任何「中立但能拿刀」的角色都会被算成杀手而多补一个警长。
                killers++;
            } else if (role.isVigilanteTeam()) {
                vigilantes++;
            }
        }
        if (!hasKing) {
            return;
        }

        int need = killers + 1 - vigilantes;
        if (need <= 0) {
            return;
        }

        // 从尾部找平民换掉，尽量不影响前面的槽位顺序。
        for (int i = roles.size() - 1; i >= 0 && need > 0; i--) {
            RoleInstance instance = roles.get(i);
            SRERole role = instance.role();
            if (role == null || role.canUseKiller() || role.isVigilanteTeam() || !role.isInnocent()) {
                continue;
            }
            roles.set(i, new RoleInstance(instance.uuid(), TMMRoles.VIGILANTE));
            need--;
        }
    }
}
