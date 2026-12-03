package com.fengliang.client;

/**
 * 修女客户端状态：当前祷告目标名（服务端权威下发）。
 *
 * <p>空字符串表示没有祷告，HUD 隐藏。
 */
public final class NunClientState {

    private static String targetName = "";

    private NunClientState() {
    }

    public static void accept(String name) {
        targetName = name == null ? "" : name;
    }

    public static String targetName() {
        return targetName;
    }

    public static boolean hasTarget() {
        return !targetName.isBlank();
    }

    public static void reset() {
        targetName = "";
    }
}
