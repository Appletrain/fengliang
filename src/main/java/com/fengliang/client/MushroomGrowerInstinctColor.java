package com.fengliang.client;

import com.fengliang.GrowingMushroomEntity;
import com.fengliang.MushroomConstants;
import io.wifi.starrailexpress.client.SREClient;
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
 * 养菇人的透视（用户 2026-12-02 00:39 口径：<b>同秃鹫</b>）。
 *
 * <ul>
 *   <li>其它活人：一律纯灰 {@code 0xFF888888}，不分阵营、不分职业；</li>
 *   <li>尸体：死亡不足 1 分钟白色 {@code 0xFFFFFFFF}，之后淡灰 {@code 0xFFC0C0C0}，
 *       与清洁工同口径（秃鹫的玩法也是围着尸体转）；</li>
 *   <li>皮套、掉落物等其它实体：不给专属描边，交还上游。</li>
 * </ul>
 *
 * <p><b>自己种的蘑菇单独一条通路</b>（用户 2026-12-02 14:12 要求把这条落地）：
 * 事件通道只覆盖「上游本来就认的实体类型」，蘑菇是自定义实体进不了
 * {@code SREClient.getCachedInstinctHighlight} 的硬编码 instanceof 白名单，
 * 而且描边的真正闸门是 {@code Minecraft.shouldEntityAppearGlowing} 里的
 * {@code entity.isCurrentlyGlowing()}——只给颜色是不画线的。所以蘑菇改成由实体自身
 * {@code GrowingMushroomEntity.isCurrentlyGlowing() / getTeamColor()} 直接问
 * {@link #shouldOutline} 要结论，完全不碰上游白名单。
 *
 * <p><b>与上一版的差别</b>：此前是「只有养菇人能看见自己种的蘑菇、菌红
 * {@code 0xFFB24A4A}」，靠 {@code SREClientHighlightMixin} 拦
 * {@code SREClient.getCachedInstinctHighlight} 硬插白名单（只改颜色、不管发光，
 * 实际画不出来）。用户 2026-12-02 改为「透视同秃鹫」时整条移除；本轮（14:20）
 * 按「跟直觉透视键、只看得见自己种的、菌红」重新做成自包含实现。
 *
 * <p>开启条件仍是上游 {@code SREClient.isInstinctEnabled()}（直觉键切换），所以
 * {@code MushroomGrowerProvider} 必须继续带 {@code visibility.canUseInstinct()}；
 * 夜视由 {@code instinctNightVision()} 一并给。
 *
 * <p>死亡后（旁观者）立刻 {@code pass()}，交还上游旁观者分支给活人描职业色 ——
 * 与清洁工 2026-12-01 的口径一致，避免死后还挂着生前那套灰/白配色。
 */
public final class MushroomGrowerInstinctColor {

    /** 活人：纯灰。用户 2026-12-02 选定（不是 jester 的紫 186,85,211）。 */
    private static final int LIVING_COLOR = 0xFF888888;
    /** 死亡不足 1 分钟算「新尸体」：20 tick/秒 × 60。 */
    private static final int FRESH_BODY_TICKS = 20 * 60;
    /** 新尸体：白色。 */
    private static final int FRESH_BODY_COLOR = 0xFFFFFFFF;
    /** 旧尸体：淡灰。 */
    private static final int OLD_BODY_COLOR = 0xFFC0C0C0;
    /**
     * 自己种的蘑菇（阶段 &gt; 0）的透视描边色：菌红。
     *
     * <p>沿用 2026-12-01 的首版口径 {@code MushroomConstants.INSTINCT_COLOR}；
     * 常量后来随「透视同秃鹫」删除，这里复用到 {@code MushroomGrowerInstinctColor} 内。
     */
    public static final int MUSHROOM_OUTLINE_COLOR = 0xFFB24A4A;

    private MushroomGrowerInstinctColor() {
    }

    public static void register() {
        CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT.register(MushroomGrowerInstinctColor::resolve);
        CommonInstinctEvents.SPECTATOR_COMMON_EVENT.register(MushroomGrowerInstinctColor::resolve);
    }

    private static TrueFalseAndCustomResult<Integer> resolve(@NotNull LocalPlayer viewer,
            @Nullable Entity target, boolean instinctOn) {
        // 不常驻：没按直觉键时一律交还上游（上游自身在 instinctOn=false 时返回空）。
        if (!instinctOn) {
            return TrueFalseAndCustomResult.pass();
        }
        // 死后交还上游：切旁观者后按普通玩家看（给活人各自职业色）。
        if (viewer.isSpectator()) {
            return TrueFalseAndCustomResult.pass();
        }
        // 只有养菇人本人享用这套透视。
        if (!MushroomConstants.isMushroomGrower(viewer)) {
            return TrueFalseAndCustomResult.pass();
        }
        // 尸体：新尸体白色，超过 1 分钟淡灰。
        if (target instanceof PlayerBodyEntity body) {
            int color = body.tickCount < FRESH_BODY_TICKS ? FRESH_BODY_COLOR : OLD_BODY_COLOR;
            return TrueFalseAndCustomResult.custom(color);
        }
        // 其它活人：一律纯灰，不分阵营职业。
        if (target instanceof Player player && player != viewer) {
            return TrueFalseAndCustomResult.custom(LIVING_COLOR);
        }
        // 皮套、掉落物、自己：不给专属描边（蘑菇走 shouldOutline 那条自包含通路）。
        return TrueFalseAndCustomResult.pass();
    }

    /** 兜底取角色，仅用于排除「还没拿到角色」的极端时机。 */
    @SuppressWarnings("unused")
    private static boolean hasRole(Player player) {
        return SREClient.gameComponent != null && SREClient.gameComponent.getRole(player) != null;
    }

    /**
     * 这株蘑菇此刻是否该对本机玩家描菌红边。
     *
     * <p>由 {@code GrowingMushroomEntity.isCurrentlyGlowing()} / {@code getTeamColor()} 调用，
     * 是本模组自包含的透视通路，<b>不经过上游那个硬编码 instanceof 白名单</b>：
     * <ul>
     *   <li>阶段 0（还没长出来）不描边；</li>
     *   <li>必须开着直觉透视键（{@code SREClient.isInstinctEnabled()}，与清洁工 / 表演者同一道闸门）；</li>
     *   <li>只有种植者本人看得见——{@code plantedBy} 已改为同步字段，客户端才有值。</li>
     * </ul>
     */
    public static boolean shouldOutline(GrowingMushroomEntity mushroom) {
        if (mushroom == null || mushroom.getStage() <= 0) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft == null ? null : minecraft.player;
        if (player == null || minecraft.level == null) {
            return false;
        }
        // 先做最便宜的归属比对：不是自己种的直接否掉，省掉后面的角色组件查询
        //（本方法每帧会被 isCurrentlyGlowing / getTeamColor 各调一次）。
        UUID planter = mushroom.getPlantedBy();
        if (planter == null || !planter.equals(player.getUUID())) {
            return false;
        }
        if (!SREClient.isInstinctEnabled()) {
            return false;
        }
        return MushroomConstants.isMushroomGrower(player);
    }
}
