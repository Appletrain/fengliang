package com.fengliang.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 客户端缓存的表演者状态。只由 {@code PerformerStatusS2CPayload} 更新，
 * 背包头像界面与 HUD 三行都读这里，避免依赖 CCA 同步包到达的时机。
 */
public final class PerformerClientState {

    public static volatile boolean performer;
    public static volatile String targetName = "";
    public static volatile int cooldownSeconds;
    public static volatile int recordSeconds;
    public static volatile int playbackSeconds;
    public static volatile boolean hasReadyRecording;
    public static volatile List<String> playerNames = List.of();

    private PerformerClientState() {
    }

    public static void accept(String data) {
        if (data == null) {
            return;
        }
        String[] parts = data.split("\\|", -1);
        if (parts.length < 7) {
            return;
        }
        performer = "1".equals(parts[0]);
        targetName = parts[1];
        try {
            cooldownSeconds = Math.max(0, Integer.parseInt(parts[2]));
            recordSeconds = Math.max(0, Integer.parseInt(parts[3]));
            playbackSeconds = Math.max(0, Integer.parseInt(parts[4]));
        } catch (NumberFormatException ignored) {
            // 保留上一次的有效值
        }
        hasReadyRecording = "1".equals(parts[5]);
        List<String> names = new ArrayList<>();
        if (!parts[6].isEmpty()) {
            for (String name : Arrays.asList(parts[6].split(","))) {
                if (!name.isBlank()) {
                    names.add(name);
                }
            }
        }
        playerNames = names;
    }

    public static void clear() {
        performer = false;
        targetName = "";
        cooldownSeconds = 0;
        recordSeconds = 0;
        playbackSeconds = 0;
        hasReadyRecording = false;
        playerNames = List.of();
    }
}
