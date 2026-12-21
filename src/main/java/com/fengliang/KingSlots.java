package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.game.utils.RoleInstance;
import org.agmas.harpymodloader.Harpymodloader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

final class KingSlots {
    private KingSlots() {}
    private static final Logger FENGLIANG_LOGGER = LoggerFactory.getLogger("fengliang-kingslot");

    static void adjust(List<RoleInstance> roles) {
        try {
            topUpVigilante(roles);
        } catch (RuntimeException e) {
            FENGLIANG_LOGGER.warn("Failed to adjust King vigilante slot", e);
        }
    }

    private static void topUpVigilante(List<RoleInstance> roles) {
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
