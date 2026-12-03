package com.fengliang.client;

import com.fengliang.CleanerProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.content.entity.PlayerBodyEntity;
import io.wifi.starrailexpress.event.client.CommonInstinctEvents;
import io.wifi.starrailexpress.util.TrueFalseAndCustomResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 清洁工的透视（用户 2026-12-01 22:14 口径）：<b>按直觉键开启，看不见任何活人，只透视尸体</b>，
 * 与秃鹫的尸体透视同源。
 *
 * <ul>
 *   <li>死亡不足 1 分钟（{@link #FRESH_BODY_TICKS}）：白色 {@code 0xFFFFFFFF}，只有清洁工看得到；</li>
 *   <li>超过 1 分钟：淡灰 {@code 0xFFC0C0C0}。</li>
 * </ul>
 *
 * <p><b>为什么这样能发光</b>：上游 {@code SREClient.getCachedInstinctHighlight} 的实体白名单里
 * <b>包含 {@code PlayerBodyEntity}</b>，而 {@code LivingEntity.shouldEntityAppearGlowing} 只看这个
 * 返回值是否为空 —— 只要我们在 {@code ALIVE_COMMON_BEFORE_EVENT} 里给它一个颜色，尸体就会描边，
 * 颜色就是轮廓色。
 *
 * <p><b>为什么只看尸体</b>：对活人显式返回 {@code no()}，既不给颜色也压掉上游可能给出的平民色，
 * 保证「开透视也看不见活人」（用户明确要求，清洁工不做杀手互认）。
 *
 * <p><b>新鲜度怎么算</b>：{@code PlayerBodyEntity} 没有死亡时间字段
 * （{@code PlayerBodyEntityComponent} 只有 ownerName / killer / deathReason / vultured / isFakeBody），
 * 所以用实体自身的 {@code tickCount} 近似 —— 从客户端加载到该实体起算。列车场景下清洁工基本
 * 不会让尸体脱离加载范围，误差可忽略；若尸体被卸载再加载，计时会从头开始。
 *
 * <p><b>死亡后不再接管</b>（2026-12-01 用户口径）：清洁工一旦进入旁观者状态就立刻 {@code pass()}，
 * 交给上游旁观者分支给活人描职业色 —— 即「死后按普通玩家的正常透视」，而不是继续用生前的尸体透视。
 *
 * <p>开启条件仍走上游 {@code SREClient.isInstinctEnabled()}（直觉键切换常开），所以
 * {@code CleanerProvider} 必须带 {@code visibility.canUseInstinct()}；夜视由
 * {@code instinctNightVision()} 一起给，与爱慕者一致。
 */
public final class CleanerInstinctColor {

    /** 死亡不足 1 分钟算「新尸体」：20 tick/秒 × 60。 */
    private static final int FRESH_BODY_TICKS = 20 * 60;
    /** 新尸体：白色，只有清洁工可见。 */
    private static final int FRESH_BODY_COLOR = 0xFFFFFFFF;
    /** 旧尸体：淡灰。 */
    private static final int OLD_BODY_COLOR = 0xFFC0C0C0;

    private CleanerInstinctColor() {
    }

    public static void register() {
        CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT.register(CleanerInstinctColor::resolve);
        CommonInstinctEvents.SPECTATOR_COMMON_EVENT.register(CleanerInstinctColor::resolve);
    }

    private static TrueFalseAndCustomResult<Integer> resolve(@NotNull LocalPlayer viewer,
            @Nullable Entity target, boolean instinctOn) {
        // 不常驻：没按直觉键时一律交还上游（上游自身在 instinctOn=false 时返回空）。
        if (!instinctOn) {
            return TrueFalseAndCustomResult.pass();
        }
        // 死后交还上游（用户 2026-12-01 口径：完全按普通玩家来）。
        // SRE 死亡后玩家被切成旁观者，上游会走 SPECTATOR_COMMON_EVENT 之后的旁观者分支，
        // 给活人各自的职业色（无角色给 DISCOVERY_CIVILIAN 色）。这里若继续按清洁工口径
        // 把活人全部 no()，表现就是「死后仍然保持生前那套尸体透视」。
        if (viewer.isSpectator()) {
            return TrueFalseAndCustomResult.pass();
        }
        // 只有清洁工本人享用这套透视；其它角色完全不受影响。
        SRERole viewerRole = role(viewer);
        if (viewerRole == null || !CleanerProvider.isAssigned(viewerRole)) {
            return TrueFalseAndCustomResult.pass();
        }
        // 尸体：新尸体白色，超过 1 分钟淡灰。
        if (target instanceof PlayerBodyEntity body) {
            int color = body.tickCount < FRESH_BODY_TICKS ? FRESH_BODY_COLOR : OLD_BODY_COLOR;
            return TrueFalseAndCustomResult.custom(color);
        }
        // 活人：明确不可见（不看队友，也不看平民）。
        if (target instanceof Player player && player != viewer) {
            return TrueFalseAndCustomResult.no();
        }
        // 皮套、物品、自己等交给上游。
        return TrueFalseAndCustomResult.pass();
    }

    private static SRERole role(Player player) {
        if (SREClient.gameComponent == null) {
            return null;
        }
        return SREClient.gameComponent.getRole(player);
    }
}
