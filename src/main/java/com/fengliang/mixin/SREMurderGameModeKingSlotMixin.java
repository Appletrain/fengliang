package com.fengliang.mixin;

import com.fengliang.KingProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.game.modes.SREMurderGameMode;
import io.wifi.starrailexpress.game.utils.RoleInstance;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.modded_murder.RoleAssignmentPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * 保证 King「不占用警长位置」：
 * <ul>
 *   <li>仅在 {@code allowCompanion == true} 的顶层分配执行，避免递归重试重复改写；</li>
 *   <li>计入 {@code FORCED_MODDED_ROLE_FLIP} 中的强制角色数量；</li>
 *   <li>两轮替换：优先替换原版普通平民 {@link TMMRoles#CIVILIAN}，不足时再回退至其他无特殊阵营的平民。</li>
 * </ul>
 */
@Mixin(SREMurderGameMode.class)
public abstract class SREMurderGameModeKingSlotMixin {

    @Unique
    private static final Logger FENGLIANG_LOGGER = LoggerFactory.getLogger("fengliang-kingslot");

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
        if (!allowCompanion) {
            return;
        }
        try {
            fengliang$topUpVigilante(cir.getReturnValue());
        } catch (RuntimeException e) {
            FENGLIANG_LOGGER.warn("Failed to adjust King vigilante slot", e);
        }
    }

    @Unique
    private static void fengliang$topUpVigilante(List<RoleInstance> roles) {
        if (roles == null || roles.isEmpty()) {
            return;
        }

        boolean hasKing = false;
        int killers = 0;
        int vigilantes = 0;

        for (SRERole forced : Harpymodloader.FORCED_MODDED_ROLE_FLIP.values()) {
            if (forced == null) {
                continue;
            }
            if (KingProvider.KING_ID.equals(forced.identifier())) {
                hasKing = true;
                vigilantes++;
            } else if (forced.isKiller()) {
                killers++;
            } else if (forced.isVigilanteTeam()) {
                vigilantes++;
            }
        }

        for (RoleInstance instance : roles) {
            SRERole role = instance.role();
            if (role == null) {
                continue;
            }
            if (KingProvider.KING_ID.equals(role.identifier())) {
                hasKing = true;
                vigilantes++;
            } else if (role.isKiller()) {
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

        // 第一轮：优先替换普通原版平民，保留已抽到的模组特殊平民角色。
        for (int i = roles.size() - 1; i >= 0 && need > 0; i--) {
            RoleInstance instance = roles.get(i);
            SRERole role = instance.role();
            if (role != null && TMMRoles.CIVILIAN.identifier().equals(role.identifier())) {
                roles.set(i, new RoleInstance(instance.uuid(), TMMRoles.VIGILANTE));
                need--;
            }
        }

        // 第二轮兜底：若普通平民不够，再从尾部替换其余纯平民角色。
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
