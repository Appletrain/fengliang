package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 养菇人（杀手中立）的全部数值与 ID 常量。
 *
 * <p>商店 5 项：孢子 100（买过一次后 75）、见手青 25、孢子菇 50、未知蘑菇 50、毒蘑菇 250，不限购无冷却。
 */
public final class MushroomConstants {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-mushroom");

    public static final String NS = NunProvider.MOD_ID;
    public static final ResourceLocation ROLE_ID = ResourceLocation.fromNamespaceAndPath(NS, "mushroom_grower");

    public static final ResourceLocation SPORE_ID = ResourceLocation.fromNamespaceAndPath("fengliang", "mushroom_spore");
    public static final ResourceLocation BLUE_BOLETE_ID = ResourceLocation.fromNamespaceAndPath("fengliang", "blue_bolete");
    public static final ResourceLocation SPORE_BOMB_ID = ResourceLocation.fromNamespaceAndPath("fengliang", "spore_bomb");
    public static final ResourceLocation UNKNOWN_MUSHROOM_ID =
            ResourceLocation.fromNamespaceAndPath("fengliang", "unknown_mushroom");
    public static final ResourceLocation POISON_MUSHROOM_ID =
            ResourceLocation.fromNamespaceAndPath("fengliang", "poison_mushroom");

    public static final int PRICE_SPORE = 100;
    /** 2026-12-13 用户口径：孢子买过一次后降为 75（用上游 DynamicShop 25% 折扣实现）。 */
    public static final int SPORE_DISCOUNT_PERCENT = 25;
    public static final int PRICE_BLUE_BOLETE = 25;
    public static final int PRICE_SPORE_BOMB = 50;
    public static final int PRICE_UNKNOWN = 50;
    public static final int PRICE_POISON = 250;

    /** 毒蘑菇首判基础概率：15%（2026-12-13 用户口径，原 5% 归入旧表）。 */
    public static final int POISON_CHANCE_BASE = 15;
    /** 3 格内有未腐尸体时首判追加 10 个百分点（→ 25%）；只作用于第一次判定。 */
    public static final int POISON_CHANCE_CORPSE_BONUS = 10;

    /** 旧表（第二次判定）区间：见手青 35、未知蘑菇 30、孢子菇 30，合计 95（毒蘑菇已抽走）。 */
    public static final int OLD_TABLE_BLUE_BOLETE_SPAN = 35;
    public static final int OLD_TABLE_UNKNOWN_SPAN = 30;
    public static final int OLD_TABLE_TOTAL = OLD_TABLE_BLUE_BOLETE_SPAN + OLD_TABLE_UNKNOWN_SPAN * 2;

    /** 每段生长 30 秒；阶段 0（不可见）→ 1（小号红蘑菇）→ 2（红蘑菇）→ 3 成熟（绯红菌），共 90 秒成熟。 */
    public static final int STAGE_TICKS = 20 * 30;
    public static final int MAX_STAGE = 3;
    public static final int MAX_PICKS = 3;
    public static final int MAX_SPORE_PLANTS = 3;
    public static final int MAX_BOMB_PLANTS = 3;
    public static final int BOMB_ARM_TICKS = 20;
    public static final double CORPSE_RADIUS = 3.0;
    public static final int GROWTH_MULTIPLIER_NEAR_CORPSE = 2;
    public static final int CORPSE_CHECK_INTERVAL = 20;

    public static final float BLUE_BOLETE_SAN_DRAIN = 0.25F;
    /** 未知蘑菇扣的 san 点数（2026-12-14 用户口径：10 点，与见手青同一单位）。 */
    public static final float UNKNOWN_SAN_DRAIN = 0.10F;
    public static final int HALLUCINATION_TICKS = 20 * 8;
    public static final int SPORE_BOMB_HALLUCINATION_TICKS = 20 * 5;
    public static final int SLOW_TICKS = 20 * 10;
    public static final int BLIND_TICKS = 20 * 5;
    public static final int UNKNOWN_EFFECT_TICKS = 20 * 10;
    public static final int POISON_TICKS = 800;
    public static final int POISON_LACE_SHELF_LIFE = 20 * 120;
    public static final double BOMB_TRIGGER_RADIUS = 3.0;
    public static final double BOMB_EFFECT_RADIUS = 3.0;

    private MushroomConstants() {
    }

    public enum MushroomRightClickAction {
        PASS,
        PICK,
        BREAK,
        WASTE_PICK
    }

    /**
     * 第一次判定（「是不是毒蘑菇」）的概率：基础 15%，附近有未腐尸体 +10 → 25%。
     *
     * <p>纯逻辑，便于回归测试；不读世界状态，调用方负责判定尸体。
     */
    public static int poisonChancePercent(boolean nearCorpse) {
        return POISON_CHANCE_BASE + (nearCorpse ? POISON_CHANCE_CORPSE_BONUS : 0);
    }

    /** 旧表（第二次判定）的产出种类，纯逻辑免得测试依赖物品注册表。 */
    public enum HarvestKind {
        BLUE_BOLETE,
        UNKNOWN_MUSHROOM,
        SPORE_BOMB
    }

    /**
     * 旧表抽取：{@code roll} 取值 0..94，按 35:30:30 切分。
     *
     * <p>2026-12-13 用户口径：毒蘑菇已由第一次判定拿走，旧表剔除它后按原比例归一，
     * 且不随尸体加成变化。
     */
    public static HarvestKind secondTableRoll(int roll) {
        if (roll < 0 || roll >= OLD_TABLE_TOTAL) {
            throw new IllegalArgumentException("roll must be in [0, " + (OLD_TABLE_TOTAL - 1) + "]: " + roll);
        }
        if (roll < OLD_TABLE_BLUE_BOLETE_SPAN) {
            return HarvestKind.BLUE_BOLETE;
        }
        if (roll < OLD_TABLE_BLUE_BOLETE_SPAN + OLD_TABLE_UNKNOWN_SPAN) {
            return HarvestKind.UNKNOWN_MUSHROOM;
        }
        return HarvestKind.SPORE_BOMB;
    }

    /**
     * 纯逻辑辅助：判定玩家右键成长中蘑菇时的行为。
     *
     * <p>杀手阵营（含养菇人）右键未成熟蘑菇直接返回 {@link MushroomRightClickAction#PASS}，
     * 防止冒险模式下误触拆毁自家未成熟蘑菇；非杀手阵营仍按原规则在冒险模式直接零返还破坏。
     */
    public static MushroomRightClickAction decideMushroomRightClick(
            int stage, int picks, boolean killerTeam, boolean mayBuild) {
        if (stage <= 0) {
            return MushroomRightClickAction.PASS;
        }
        boolean ripe = stage >= MAX_STAGE;
        if (killerTeam) {
            return (ripe && picks > 0) ? MushroomRightClickAction.PICK : MushroomRightClickAction.PASS;
        }
        if (!mayBuild) {
            return MushroomRightClickAction.BREAK;
        }
        if (!ripe || picks <= 0) {
            return MushroomRightClickAction.PASS;
        }
        return MushroomRightClickAction.WASTE_PICK;
    }

    public static boolean isKillerTeam(Player player) {
        SRERole role = roleOf(player);
        return role != null && role.isKillerTeam();
    }

    /**
     * 纯逻辑辅助：按角色阵营标志判断是否属于好人阵营（平民或警长阵营，排除杀手与全部中立）。
     */
    public static boolean isGoodTeamFlags(boolean innocent, boolean vigilanteTeam,
            boolean killerTeam, boolean neutrals, boolean neutralForKiller) {
        if (killerTeam || neutrals || neutralForKiller) {
            return false;
        }
        return innocent || vigilanteTeam;
    }

    /** 判断角色是否属于好人阵营（用于见手青「只对好人阵营生效」校验，与 {@link YuaiModifier} 同口径）。 */
    public static boolean isGoodTeamRole(@Nullable SRERole role) {
        if (role == null) {
            return false;
        }
        return isGoodTeamFlags(role.isInnocent(), role.isVigilanteTeam(),
                role.isKillerTeam(), role.isNeutrals(), role.isNeutralForKiller());
    }

    public static boolean isGoodTeam(Player player) {
        return isGoodTeamRole(roleOf(player));
    }

    public static boolean isMushroomGrower(Player player) {
        SRERole role = roleOf(player);
        return role != null && ROLE_ID.equals(role.identifier());
    }

    public static SRERole roleOf(Player player) {
        if (player == null || player.level() == null) {
            return null;
        }
        try {
            SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
            return game == null ? null : game.getRole(player);
        } catch (RuntimeException e) {
            LOGGER.debug("Failed to read SREGameWorldComponent for mushroom role lookup", e);
            return null;
        }
    }
}
