package com.fengliang;

import org.jetbrains.annotations.Nullable;

/** 托盘「镇静下药」状态的鸭子接口（存储下药者 UUID 字符串）。 */
public interface SedativeTrayAccess {

    /** @return 当前回合内有效的下药者 UUID 字符串；未下药或已跨局返回 {@code null}。 */
    @Nullable
    String fengliang$getSedativeBy();

    /** 设置/清除下药者；传 {@code null} 表示消耗掉整盘药效。 */
    void fengliang$setSedativeBy(@Nullable String applierUuid);
}
