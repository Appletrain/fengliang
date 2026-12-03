package com.fengliang.client;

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

/**
 * 皮套的「透视」配色：<b>按观察者自己的透视规则给皮套上「平民色」</b>。
 *
 * <p><b>为什么需要这个类</b>：上游 {@code InstinctManager.getInstinctHighlight} 的着色主分支是
 * {@code target instanceof Player}，皮套不是 Player，于是永远落到兜底，
 * 拿不到任何与真人同源的配色。
 *
 * <p><b>不能无脑 return custom</b>：上游的判定顺序是「先跑 BEFORE 事件 → 返回 custom 就<b>立刻返回颜色</b>
 * → 否则才走到 {@code if (!isInstinctEnabled()) return empty}」。早先这里无条件返回平民绿，
 * 等于把「透视是否开启」这道闸门整个绕过，表现就是皮套<b>常驻发绿光</b>。
 * 现在未开透视一律 {@code pass()}，交还上游让那道闸门生效。
 *
 * <p><b>颜色怎么来</b>：把皮套当作「职业 = 平民」的真人，跑观察者自己的那条规则 ——
 * 与上游第 523~666 行完全同构：
 * <ul>
 *   <li>{@code NONE} → 看不见（返回 {@code no()}）；</li>
 *   <li>{@code TARGET_ROLE_COLOR} → 目标职业色，即 {@code TMMRoles.CIVILIAN.color()}；</li>
 *   <li>{@code OBSERVER_ROLE_COLOR} → 观察者自己的职业色（例：小丑 = 186,85,211 紫）；</li>
 *   <li>{@code CUSTOM} → {@code InstinctType.getColor()}；</li>
 *   <li>{@code KILLER_INSTINCT} / {@code DEFAULT} / 其余 → 平民色（皮套固定按平民，杀手看到的就是平民色）。</li>
 * </ul>
 *
 * <p>{@code customWithFunction} 需要真实的 target 参与计算，皮套不是 Player，
 * 这里用 {@code null} 试算并整段 try/catch，失败即回落平民色。
 *
 * <p><b>为什么走事件而不是 mixin</b>：上游已留扩展点 {@code ALIVE_COMMON_BEFORE_EVENT} /
 * {@code SPECTATOR_COMMON_EVENT}，拿到 {@code isCustom()} 就立即返回，零侵入。
 */
public final class PerformerInstinctColor {

    /** 平民职业拿不到有效颜色时的兜底：与上游平民绿的观感一致。 */
    private static final int CIVILIAN_FALLBACK_COLOR = 0xFF55FF55;

    private PerformerInstinctColor() {
    }

    public static void register() {
        CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT.register(PerformerInstinctColor::resolve);
        CommonInstinctEvents.SPECTATOR_COMMON_EVENT.register(PerformerInstinctColor::resolve);
    }

    private static TrueFalseAndCustomResult<Integer> resolve(@NotNull LocalPlayer viewer,
            @Nullable Entity target, boolean instinctOn) {
        if (!(target instanceof PerformerPuppetEntity)) {
            return TrueFalseAndCustomResult.pass();
        }
        // 透视没开：不参与，交还上游 —— getInstinctHighlight 自己的 isInstinctEnabled 闸门会给出「无高亮」。
        if (!instinctOn) {
            return TrueFalseAndCustomResult.pass();
        }

        SRERole viewerRole = viewerRole(viewer);
        if (viewerRole == null) {
            // 无职业信息（大厅/未分配）：按「能看平民」处理，避免皮套完全不显示。
            return TrueFalseAndCustomResult.custom(civilianColor());
        }

        // 走到这里 instinctOn 一定为 true，取「开透视时观察者看目标」的那条规则。
        InstinctType type = viewerRole.getToggledOnInstinctType();
        if (type == null) {
            type = InstinctType.DEFAULT;
        }
        // customWithFunction 需要 target 参与计算；皮套不是 Player，用 null 试算，失败回落。
        if (type.isCustomWithFunction()) {
            try {
                InstinctType resolved = type.getTrueInstinct(viewer, null, viewerRole, TMMRoles.CIVILIAN);
                if (resolved != null) {
                    type = resolved;
                }
            } catch (Throwable ignored) {
                // 计算失败就按默认方式处理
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
        // TARGET_ROLE_COLOR / KILLER_INSTINCT / DEFAULT：皮套一律按平民上色。
        return TrueFalseAndCustomResult.custom(civilianColor());
    }

    private static SRERole viewerRole(LocalPlayer viewer) {
        if (SREClient.gameComponent == null) {
            return null;
        }
        return SREClient.gameComponent.getRole(viewer);
    }

    /**
     * 上游平民阵营的职业色。
     *
     * <p>{@code TMMRoles} 是静态表，正常情况下取到的是上游定义的平民色；
     * 万一为空或未配色，退回常量绿，绝不让渲染路径抛异常。
     */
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
