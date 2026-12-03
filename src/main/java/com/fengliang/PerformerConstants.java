package com.fengliang;

import io.wifi.starrailexpress.game.GameConstants;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * 表演者（原参考源码中的「新魔术师」）全部可调数值。
 *
 * <p>播放冷却按用户本次确认的 45 秒：{@code GameConstants.getInTicks(0, 45)} = 900 tick。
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
     * §9.3 尸体生成：沿死亡时视线前移的格数（参考源码 {@code PLAYBACK_CORPSE_FORWARD_OFFSET_BLOCKS = 1.0}）。
     * 让尸体落在死者「前方一格」而不是皮套原站位，修复沉地/偏心。
     */
    public static final double CORPSE_FORWARD_OFFSET_BLOCKS = 1.0D;
    /** G 键服务端去抖，避免同一次按键连发把刚开始的播放立刻关掉。 */
    public static final int ABILITY_KEY_DEBOUNCE_TICKS = 4;

    /** 服务端侧皮套标记（entity tag 只在服务端存在，客户端读不到）。 */
    public static final String PUPPET_TAG = "fengliang_performer_playback";

    /**
     * 通过 {@code customName} 同步到客户端的皮套标记。
     *
     * <p>Entity tag 不参与实体数据同步，客户端 {@code getTags()} 永远是空的；
     * 之前客户端渲染 mixin 与头顶名字拦截都用 tag 判断，等于一直没命中。
     * customName 走 SynchedEntityData，客户端可读；同时设 customNameVisible=false
     * 且上游渲染器的 renderNameTag 直接 return，所以不会显示出来。
     */
    public static final String PUPPET_CUSTOM_NAME = "fengliang_performer_puppet";

    /**
     * 双端通用判定：服务端看 tag（权威），客户端看 S2C 视觉包里的实体 id。
     *
     * <p><b>为什么客户端不能再靠 customName</b>：反编译上游 {@code PuppeteerBodyEntity}
     * 可见它把 {@code setCustomName(Component)}（{@code method_5665}）覆写成了空方法体，
     * 所以本模组那句 {@code puppet.setCustomName(...)} 从来都是空操作，
     * {@code getCustomName()} 在客户端永远为 null —— 这正是「[皮套] 标签从不显示、
     * 头顶伪装名判定从不命中」的根因，与 {@code setOwner} 的调用顺序无关。
     *
     * <p>客户端改用 {@link com.fengliang.client.PerformerClientPuppetState#isFor(int)}：
     * 该状态每 tick 由 {@code PerformerPuppetS2CPayload} 刷新，是客户端唯一可靠的
     * 「这个 id 就是当前回放皮套」的权威来源。服务端仍然只认 tag。
     */
    public static boolean isFengLiangPuppet(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.getTags().contains(PUPPET_TAG)) {
            return true;
        }
        if (entity.level().isClientSide()) {
            return com.fengliang.client.PerformerClientPuppetState.isFor(entity.getId());
        }
        return false;
    }

    /** 回放代理开枪 / 刺杀的服务端判定距离。 */
    public static final float MELEE_TARGET_RANGE = 3.0F;
    public static final float GUN_TARGET_RANGE = 20.0F;
    public static final float DERRINGER_TARGET_RANGE = 7.0F;

    private PerformerConstants() {
    }
}
