package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * 养菇人（杀手中立）的全部数值与 ID 常量。
 *
 * <p>用户 2026-12-01 23:47 起的口径：
 * <ul>
 *   <li>杀手中立，阵营字段与清洁工一致（{@code neutralForKiller=true}、{@code neutrals=false}）；</li>
 *   <li>刷新 60%（{@code enableChance=6000}）、max 1、无人数门槛；</li>
 *   <li>心情 {@code FAKE} + 浅粉 {@code (255,192,203)}，与清洁工 / 嬉命人 / 爱慕者一致；</li>
 *   <li>开局自带 1 个蘑菇孢子；</li>
 *   <li>商店 5 项：孢子 100、见手青 25、孢子菇 50、未知蘑菇 50、毒蘑菇 100，不限购无冷却；</li>
 *   <li>透视走本能透视键（不常驻），开键后全程看得见自己种的蘑菇。</li>
 * </ul>
 */
public final class MushroomConstants {

    /** 角色 id 命名空间沿用模组 id。 */
    public static final String NS = NunProvider.MOD_ID;

    public static final ResourceLocation ROLE_ID = ResourceLocation.fromNamespaceAndPath(NS, "mushroom_grower");

    // ---- 物品 id（走 fengliang 命名空间，资源与模型只放 assets/fengliang） ----
    public static final ResourceLocation SPORE_ID = ResourceLocation.fromNamespaceAndPath("fengliang", "mushroom_spore");
    public static final ResourceLocation BLUE_BOLETE_ID = ResourceLocation.fromNamespaceAndPath("fengliang", "blue_bolete");
    public static final ResourceLocation SPORE_BOMB_ID = ResourceLocation.fromNamespaceAndPath("fengliang", "spore_bomb");
    public static final ResourceLocation UNKNOWN_MUSHROOM_ID =
            ResourceLocation.fromNamespaceAndPath("fengliang", "unknown_mushroom");
    public static final ResourceLocation POISON_MUSHROOM_ID =
            ResourceLocation.fromNamespaceAndPath("fengliang", "poison_mushroom");

    // ---- 商店价格（金币） ----
    public static final int PRICE_SPORE = 100;
    public static final int PRICE_BLUE_BOLETE = 25;
    public static final int PRICE_SPORE_BOMB = 50;
    public static final int PRICE_UNKNOWN = 50;
    /** 用户 2026-12-02 14:35：毒蘑菇"上调至 250"（原 100）。 */
    public static final int PRICE_POISON = 250;

    // ---- 蘑菇生长 ----
    /** 每个阶段 15 秒；两次生长（0→1→2）共 30 秒成熟。 */
    public static final int STAGE_TICKS = 20 * 15;
    /** 阶段总数：0 不显示 / 1 红蘑菇 / 2 绯红菌（可采摘）。 */
    public static final int MAX_STAGE = 2;
    /** 成熟后可采摘次数。 */
    public static final int MAX_PICKS = 3;
    /** 每个养菇人同时最多存在的「孢子种下的成长蘑菇」株数（用户 2026-12-02）。 */
    public static final int MAX_SPORE_PLANTS = 3;
    /** 每个养菇人同时最多埋下的「孢子菇地雷」朵数（用户 2026-12-02）。 */
    public static final int MAX_BOMB_PLANTS = 3;
    /** 孢子菇地雷埋下后 1 秒才进入待触发状态，避免刚埋下就被路过判定。 */
    public static final int BOMB_ARM_TICKS = 20;
    /** 尸体加速半径（格）。 */
    public static final double CORPSE_RADIUS = 3.0;
    /** 有未骷髅化尸体时的生长倍率。 */
    public static final int GROWTH_MULTIPLIER_NEAR_CORPSE = 2;
    /**
     * 尸体加速的检测间隔（tick）。
     *
     * <p>用户 2026-12-02 12:32：「不用每 tick 检查改为每 20 tick 检查一次即可」。
     * 中间 tick 复用上一次的检测结论，所以加速仍然是逐 tick ×2，只是判定粒度变成 1 秒。
     */
    public static final int CORPSE_CHECK_INTERVAL = 20;

    // ---- 效果时长（tick） ----
    /** 见手青：压低 san 的量（mood 是 0..1 的浮点，25 点 = 0.25）。 */
    public static final float BLUE_BOLETE_SAN_DRAIN = 0.25F;
    /** 见手青：幻觉 8 秒（用户 2026-12-02 明确指定）。 */
    public static final int HALLUCINATION_TICKS = 20 * 8;
    /** 孢子菇：幻觉 5 秒（用户 2026-12-02 选择与见手青分开，比见手青短）。 */
    public static final int SPORE_BOMB_HALLUCINATION_TICKS = 20 * 5;
    /** 孢子菇：缓慢 10 秒。 */
    public static final int SLOW_TICKS = 20 * 10;
    /** 孢子菇：失明 5 秒。 */
    public static final int BLIND_TICKS = 20 * 5;
    /** 未知蘑菇：随机药水效果 10 秒。 */
    public static final int UNKNOWN_EFFECT_TICKS = 20 * 10;
    /** 毒蘑菇：走上游「吃东西中毒」上限，40 秒后毒发身亡。 */
    public static final int POISON_TICKS = 800;
    /** 毒蘑菇下药后 2 分钟未被吃则失活。 */
    public static final int POISON_LACE_SHELF_LIFE = 20 * 120;
    /** 孢子菇自动引爆半径。 */
    public static final double BOMB_TRIGGER_RADIUS = 3.0;
    /** 孢子菇爆炸效果半径。 */
    public static final double BOMB_EFFECT_RADIUS = 3.0;

    // ---- 透视 ----
    // 用户 2026-12-02 改为「透视同秃鹫」：活人纯灰 0xFF888888、1 分钟内尸体白、
    // 之后淡灰，实现见 client/MushroomGrowerInstinctColor。原先的菌红
    // 0xFFB24A4A 专属蘑菇描边已随 SREClientHighlightMixin 一起移除。

    private MushroomConstants() {
    }

    /** 该玩家当前角色是否算「杀手阵营」（含 {@code neutralForKiller} 的清洁工 / 养菇人）。 */
    public static boolean isKillerTeam(Player player) {
        SRERole role = roleOf(player);
        return role != null && role.isKillerTeam();
    }

    /** 该玩家当前角色是否就是养菇人本人。 */
    public static boolean isMushroomGrower(Player player) {
        SRERole role = roleOf(player);
        return role != null && ROLE_ID.equals(role.identifier());
    }

    /** 取运行时角色；无对局 / 组件未就绪时返回 null。 */
    public static SRERole roleOf(Player player) {
        if (player == null) {
            return null;
        }
        try {
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
            return game == null ? null : game.getRole(player);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
