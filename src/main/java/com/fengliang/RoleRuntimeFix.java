package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.SRERole.MoodType;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.event.OnGameInitialized;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.events.GameInitializeEvent;
import org.agmas.noellesroles.role.ModRoles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 运行时角色字段校正 + 刷新基线兜底（覆盖全部 12 个本模组角色）。
 *
 * <p>保留服主在 {@code SpawnInfoConfig} 中主动配置的有效出生参数，仅修复非法字段；
 * 杀手中立（清洁工与养菇人）的心情样式只检查 {@link #NEUTRAL_MOOD_ROLES} 中的 2 个单例角色，
 * 不再每 tick 遍历全服在线玩家。
 */
public final class RoleRuntimeFix {

    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-rolefix");
    private static final String NS = NunProvider.MOD_ID;

    private record Spec(ResourceLocation id, boolean innocent, boolean killer,
                        boolean neutralForKiller, boolean neutrals, boolean vigilanteTeam,
                        int occupiedRoleCount, int chance) {
    }

    private static final List<Spec> SPECS = List.of(
            new Spec(id("nun"), true, false, false, false, false, 1, 8000),
            new Spec(id("king"), true, false, false, false, true, 0, 8000),
            new Spec(id("ice_cream_li"), true, false, false, false, false, 1, 8000),
            new Spec(id("cotton_admin"), true, false, false, false, false, 1, 8000),
            new Spec(id("silent_hunter"), true, false, false, false, true, 1, 4000),
            new Spec(id("better_dream"), false, true, false, false, false, 1, ModRoles.DREAM.defaultEnableChance),
            new Spec(id("cotton_carrier"), true, false, false, false, false, 1, 8000),
            new Spec(id("performer"), false, true, false, false, false, 1, 8000),
            new Spec(id("coward"), true, false, false, false, false, 1, 8000),
            new Spec(id("corpse_cleaner"), false, false, true, false, false, 1, 4000),
            new Spec(id("roller_skater"), true, false, false, false, false, 1, 6000),
            new Spec(id("mushroom_grower"), false, false, true, false, false, 1, 6000));

    private static final List<SRERole> TRACKED = new CopyOnWriteArrayList<>();
    /** 需要持续守护杀手中立心情（FAKE + 浅粉）的单例角色集合（清洁工与养菇人）。 */
    private static final List<SRERole> NEUTRAL_MOOD_ROLES = new CopyOnWriteArrayList<>();

    /** 杀手中立（清洁工 / 养菇人）的心情色：浅粉 (255, 192, 203)。 */
    public static final int NEUTRAL_MOOD_PINK = 0xFFFFC0CB;

    private RoleRuntimeFix() {
    }

    public static <T extends SRERole> T track(T role) {
        if (role != null) {
            TRACKED.add(role);
            Spec spec = find(role.identifier());
            if (spec != null) {
                applyMood(role, spec);
                if (wantsNeutralMood(role.identifier())) {
                    NEUTRAL_MOOD_ROLES.add(role);
                }
            }
        }
        return role;
    }

    public static void registerEarly() {
        OnGameInitialized.EVENT.register(level -> {
            FengLiangMod.applySpawnFix();
            apply();
            resetRoleMaximumBaseline();
        });
        GameInitializeEvent.EVENT.register((level, game, players) -> apply());
        // 仅检查 2 个杀手中立单例角色的心情字段，O(1) 且不再遍历玩家与 CCA。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (SRERole role : NEUTRAL_MOOD_ROLES) {
                if (role.getMoodType() != MoodType.FAKE || role.getMoodColor() != NEUTRAL_MOOD_PINK) {
                    forceNeutralMood(role);
                }
            }
        });
    }

    /** 该角色是否走「杀手中立心情」口径（目前为清洁工与养菇人：FAKE + 浅粉）。 */
    public static boolean wantsNeutralMood(ResourceLocation roleId) {
        Spec spec = find(roleId);
        return spec != null && !spec.killer() && (spec.neutralForKiller() || spec.neutrals());
    }

    public static void forceNeutralMood(SRERole role) {
        role.setMoodType(MoodType.FAKE).setMoodColor(new Color(255, 192, 203));
    }

    public static void apply() {
        for (SRERole role : TRACKED) {
            Spec spec = find(role.identifier());
            if (spec == null) {
                continue;
            }
            TMMRoles.ROLES.putIfAbsent(role.identifier(), role);

            // 先 neutralForKiller，最后显式写 neutrals（上游 setNeutralForKiller 会副作用置 true）。
            role.setInnocent(spec.innocent())
                    .setCanUseKiller(spec.killer())
                    .setNeutralForKiller(spec.neutralForKiller())
                    .setNeutrals(spec.neutrals() || spec.neutralForKiller())
                    .setVigilanteTeam(spec.vigilanteTeam())
                    .setOccupiedRoleCount(spec.occupiedRoleCount());
            applyMood(role, spec);

            // 仅修复非法边界值（0 导致完全禁刷），保留服主合法配置（含显式 maxSpawn==0 禁刷）。
            var info = role.spawnInfo;
            if (info != null) {
                if (info.minEnabledPlayer == 0) {
                    info.minEnabledPlayer = -1;
                }
                if (info.maxEnabledPlayer == 0) {
                    info.maxEnabledPlayer = -1;
                }
            }
        }
    }

    private static void applyMood(SRERole role, Spec spec) {
        if (spec.killer()) {
            role.setMoodType(MoodType.FAKE);
            role.setMoodColor(Color.red);
        } else if (spec.neutralForKiller() || spec.neutrals()) {
            forceNeutralMood(role);
        } else {
            role.setMoodType(MoodType.REAL);
            role.setMoodColor(new Color(0x55FF55));
        }
    }

    private static void resetRoleMaximumBaseline() {
        try {
            for (Spec spec : SPECS) {
                // 仅在缺失条目时补默认上限 1；保留服主显式设置的 0（禁用该角色）。
                if (!Harpymodloader.ROLE_MAX.containsKey(spec.id())) {
                    Harpymodloader.ROLE_MAX.put(spec.id(), 1);
                }
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Failed to reset ROLE_MAX baseline", e);
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NS, path);
    }

    public static boolean isFengLiangRole(ResourceLocation roleId) {
        return roleId != null && find(roleId) != null;
    }

    private static Spec find(ResourceLocation id) {
        for (Spec spec : SPECS) {
            if (spec.id().equals(id)) {
                return spec;
            }
        }
        return null;
    }
}
