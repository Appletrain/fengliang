package com.fengliang;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 修女祷告目标的运行时缓存。
 *
 * <p>用户 2026-12-02 重做口径：祷告不再有固定时长，而是持续到「修女完成下一个任务」，
 * 因此这里只负责「谁在祷告谁」的双向登记，权威数据仍在 Core 的 RoleState 里。
 * 双向表是为了让心情拦截 mixin 能 O(1) 判断「这个玩家是否被保护 / 是不是祷告中的修女」。
 *
 * <p>历史（已删除）：原先这里还承载「祷告期间双方金币平分」的 {@code split()} 与
 * 自然收入标记，用户 2026-12-02 明确「彻底取消平分」，相关实现已一并移除。
 */
public final class NunPrayerManager {

    private static final Map<UUID, UUID> NUN_TO_TARGET = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> TARGET_TO_NUN = new ConcurrentHashMap<>();

    private NunPrayerManager() {
    }

    public static void link(UUID nun, UUID target) {
        UUID current = NUN_TO_TARGET.get(nun);
        if (target.equals(current)) {
            return;
        }
        unlink(nun);
        UUID oldNun = TARGET_TO_NUN.put(target, nun);
        if (oldNun != null && !oldNun.equals(nun)) {
            NUN_TO_TARGET.remove(oldNun, target);
        }
        NUN_TO_TARGET.put(nun, target);
    }

    public static void unlink(UUID nun) {
        UUID target = NUN_TO_TARGET.remove(nun);
        if (target != null) {
            TARGET_TO_NUN.remove(target, nun);
        }
    }

    /** 这个 UUID 是不是正在祷告的修女。 */
    public static boolean isPrayingNun(UUID player) {
        return NUN_TO_TARGET.containsKey(player);
    }

    /** 这个 UUID 是不是正被祷告保护的目标。 */
    public static boolean isProtected(UUID player) {
        return TARGET_TO_NUN.containsKey(player);
    }

    public static UUID targetOf(UUID nun) {
        return NUN_TO_TARGET.get(nun);
    }

    public static UUID nunOf(UUID target) {
        return TARGET_TO_NUN.get(target);
    }

    /** 当前所有处于祷告中的修女 UUID 快照（供全局失角兜底清理遍历）。 */
    public static Set<UUID> prayingNuns() {
        return Set.copyOf(NUN_TO_TARGET.keySet());
    }

    public static void clear() {
        NUN_TO_TARGET.clear();
        TARGET_TO_NUN.clear();
    }
}
