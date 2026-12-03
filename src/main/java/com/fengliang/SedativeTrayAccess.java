package com.fengliang;

import org.jetbrains.annotations.Nullable;

/**
 * 托盘「镇静下药」状态的鸭子接口（duck interface）。
 *
 * <p>Mixin 类里不允许出现非 private 的 static 方法（{@code @Unique} 对 static 也无效），
 * 因此不能用「静态桥接方法」把 {@code PlateTrayBlockEntity} 上的自定义字段暴露出去。
 * 改为 Mixin 官方支持的鸭子接口模式：本接口声明实例方法，由
 * {@code com.fengliang.mixin.PlateTraySedativeMixin} {@code implements} 并在
 * {@code PlateTrayBlockEntity} 上追加实现；外部通过
 * {@code ((SedativeTrayAccess) tray)} 强转访问。
 */
public interface SedativeTrayAccess {

    /** @return 下药者名字；未下药返回 {@code null}。 */
    @Nullable
    String fengliang$getSedativeBy();

    /** 设置/清除下药者；传 {@code null} 表示消耗掉整盘药效。 */
    void fengliang$setSedativeBy(@Nullable String applier);
}
