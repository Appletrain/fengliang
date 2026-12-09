package com.fengliang.client;

import com.fengliang.CleanerProvider;
import com.fengliang.MushroomConstants;
import com.fengliang.PerformerConstants;
import com.fengliang.PerformerProvider;
import com.fengliang.PerformerPuppetEntity;
import io.wifi.starrailexpress.api.InstinctType;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.event.client.CommonInstinctEvents;
import io.wifi.starrailexpress.util.TrueFalseAndCustomResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 皮套的透视配色：存活视角按观察者自己的规则视作平民，旁观视角直接返回表演者职业色。
 */
public final class PerformerInstinctColor {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-performer-instinct");
    private static final int CIVILIAN_FALLBACK_COLOR = 0xFF55FF55;

    private PerformerInstinctColor() {
    }

    public static void register() {
        CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT.register(PerformerInstinctColor::resolveAlive);
        CommonInstinctEvents.SPECTATOR_COMMON_EVENT.register(PerformerInstinctColor::resolveSpectator);
    }

    private static TrueFalseAndCustomResult<Integer> resolveSpectator(@NotNull LocalPlayer viewer,
            @Nullable Entity target, boolean instinctOn) {
        if (!(target instanceof PerformerPuppetEntity)) {
            return TrueFalseAndCustomResult.pass();
        }
        if (!instinctOn) {
            return TrueFalseAndCustomResult.pass();
        }
        // 死亡平民旁观者不受生前 NONE 透视权限限制，可直接以表演者职业色识别皮套。
        return TrueFalseAndCustomResult.custom(0xFF000000 | PerformerConstants.ROLE_COLOR);
    }

    private static TrueFalseAndCustomResult<Integer> resolveAlive(@NotNull LocalPlayer viewer,
            @Nullable Entity target, boolean instinctOn) {
        if (!(target instanceof PerformerPuppetEntity)) {
            return TrueFalseAndCustomResult.pass();
        }
        if (!instinctOn) {
            return TrueFalseAndCustomResult.pass();
        }

        SRERole viewerRole = viewerRole(viewer);
        if (viewerRole == null) {
            return TrueFalseAndCustomResult.custom(civilianColor());
        }
        // 表演者本人开直觉以职业紫识别自己的皮套。
        if (PerformerProvider.ID.equals(viewerRole.identifier())) {
            return TrueFalseAndCustomResult.custom(0xFF000000 | PerformerConstants.ROLE_COLOR);
        }
        // 清洁工直觉仅透视尸体，不透视任何活人（皮套同样隐藏，避免暴露）。
        if (CleanerProvider.isLocalCleaner(viewer)) {
            return TrueFalseAndCustomResult.no();
        }
        // 养菇人直觉对活人显示纯灰，皮套应与真实活人保持一致。
        if (MushroomConstants.isMushroomGrower(viewer)) {
            return TrueFalseAndCustomResult.custom(MushroomGrowerInstinctColor.LIVING_COLOR);
        }

        InstinctType type = viewerRole.getToggledOnInstinctType();
        if (type == null) {
            type = InstinctType.DEFAULT;
        }
        if (type.isCustomWithFunction()) {
            try {
                InstinctType resolved = type.getTrueInstinct(viewer, null, viewerRole, TMMRoles.CIVILIAN);
                if (resolved != null) {
                    type = resolved;
                }
            } catch (RuntimeException e) {
                LOGGER.debug("Fallback to default instinct for performer puppet", e);
            }
        }

        if (type.isNone()) {
            return TrueFalseAndCustomResult.no();
        }
        if (type.isObserverRoleColor()) {
            return TrueFalseAndCustomResult.custom(roleColor(viewerRole));
        }
        if (type.isCustom()) {
            int color = type.getColor();
            return TrueFalseAndCustomResult.custom(color == 0 ? civilianColor() : color);
        }
        return TrueFalseAndCustomResult.custom(civilianColor());
    }

    private static SRERole viewerRole(LocalPlayer viewer) {
        if (SREClient.gameComponent == null) {
            return null;
        }
        return SREClient.gameComponent.getRole(viewer);
    }

    private static int civilianColor() {
        return roleColor(TMMRoles.CIVILIAN);
    }

    private static int roleColor(SRERole role) {
        if (role == null) {
            return CIVILIAN_FALLBACK_COLOR;
        }
        int color = role.color();
        return color == 0 ? CIVILIAN_FALLBACK_COLOR : color;
    }
}
