package com.fengliang.client;

import com.fengliang.GrowingMushroomEntity;
import com.fengliang.MushroomConstants;
import io.wifi.starrailexpress.api.role.RoleClient;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import io.wifi.starrailexpress.event.client.CommonInstinctEvents;
import io.wifi.starrailexpress.util.TrueFalseAndCustomResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 养菇人的透视：活人纯灰、新尸体白、旧尸体淡灰；自己种下的蘑菇在存活且开直觉时描菌红边。
 */
public final class MushroomGrowerInstinctColor {

    public static final int LIVING_COLOR = 0xFF888888;
    private static final int FRESH_BODY_TICKS = 20 * 60;
    private static final int FRESH_BODY_COLOR = 0xFFFFFFFF;
    private static final int OLD_BODY_COLOR = 0xFFC0C0C0;
    public static final int MUSHROOM_OUTLINE_COLOR = 0xFFB24A4A;

    private MushroomGrowerInstinctColor() {
    }

    public static void register() {
        GrowingMushroomEntity.registerClientOutline(MushroomGrowerInstinctColor::shouldOutline, MUSHROOM_OUTLINE_COLOR);
        CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT.register(MushroomGrowerInstinctColor::resolve);
    }

    private static TrueFalseAndCustomResult<Integer> resolve(@NotNull LocalPlayer viewer,
            @Nullable Entity target, boolean instinctOn) {
        if (!instinctOn || viewer.isSpectator() || !MushroomConstants.isMushroomGrower(viewer)) {
            return TrueFalseAndCustomResult.pass();
        }
        if (target instanceof PlayerBodyEntity body) {
            int color = body.tickCount < FRESH_BODY_TICKS ? FRESH_BODY_COLOR : OLD_BODY_COLOR;
            return TrueFalseAndCustomResult.custom(color);
        }
        if (target instanceof Player player && player != viewer) {
            return TrueFalseAndCustomResult.custom(LIVING_COLOR);
        }
        return TrueFalseAndCustomResult.pass();
    }

    /** 仅当本地存活养菇人开启直觉时为其自己种下的阶段 > 0 蘑菇描边（排除旁观者）。 */
    public static boolean shouldOutline(GrowingMushroomEntity mushroom) {
        if (mushroom == null || mushroom.getStage() <= 0) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft == null ? null : minecraft.player;
        if (player == null || minecraft.level == null || player.isSpectator()) {
            return false;
        }
        UUID planter = mushroom.getPlantedBy();
        if (planter == null || !planter.equals(player.getUUID())) {
            return false;
        }
        if (!RoleClient.isInstinctEnabled()) {
            return false;
        }
        return MushroomConstants.isMushroomGrower(player);
    }
}
