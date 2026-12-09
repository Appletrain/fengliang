package com.fengliang;

import io.wifi.starrailexpress.game.GameConstants;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * 表演者（原参考源码中的「新魔术师」）全部可调数值。
 *
 * <p>播放冷却为 45 秒：{@code GameConstants.getInTicks(0, 45)} = 900 tick。
 */
public final class PerformerConstants {

    public static final int ROLE_COLOR = (107 << 16) | (23 << 8) | 176;

    /** 开局第一次可录制前等待 30 秒。 */
    public static final int INITIAL_COOLDOWN_TICKS = GameConstants.getInTicks(0, 30);
    /** 一次录制最长 30 秒。 */
    public static final int RECORD_DURATION_TICKS = GameConstants.getInTicks(0, 30);
    /** 一次播放结束后进入 45 秒冷却。 */
    public static final int PLAYBACK_COOLDOWN_TICKS = GameConstants.getInTicks(0, 45);

    /** 皮套被「非本人、且非杀手同伙」的玩家用武器击杀时，奖励给表演者的金币。 */
    public static final int PUPPET_KILL_REWARD_COINS = 50;
    /**
     * 尸体生成：沿死亡时视线前移的格数。
     * 让尸体落在死者「前方一格」而不是皮套原站位，避免沉地/偏心。
     */
    public static final double CORPSE_FORWARD_OFFSET_BLOCKS = 1.0D;
    /** G 键与选人包服务端去抖，避免同一次按键连发把刚开始的播放立刻关掉或刷包。 */
    public static final int ABILITY_KEY_DEBOUNCE_TICKS = 4;
    public static final int TARGET_SWITCH_DEBOUNCE_TICKS = 4;

    /** 录制动作数限流上限（防止恶意客户端切槽刷包引发 OOM 或主线程卡顿）。 */
    public static final int MAX_ACTIONS_PER_TICK = 8;
    public static final int MAX_TOTAL_ACTIONS = 1024;

    /** 服务端侧皮套标记（entity tag 只在服务端存在，客户端读不到）。 */
    public static final String PUPPET_TAG = "fengliang_performer_playback";

    /**
     * 双端安全的皮套实体判定：直接按实体类型判断，避免公共类依赖任何客户端类或全局单槽状态。
     */
    public static boolean isFengLiangPuppet(@Nullable Entity entity) {
        return entity instanceof PerformerPuppetEntity;
    }

    /** 回放代理开枪 / 刺杀的服务端判定距离。 */
    public static final float MELEE_TARGET_RANGE = 3.0F;
    public static final float GUN_TARGET_RANGE = 20.0F;
    public static final float DERRINGER_TARGET_RANGE = 7.0F;

    private PerformerConstants() {
    }
}
