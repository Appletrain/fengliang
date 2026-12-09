package com.fengliang.client;

import com.fengliang.network.PerformerStatusS2CPayload;

/**
 * 客户端缓存的表演者个人状态，由 {@link PerformerStatusS2CPayload} 定向更新，
 * 并在退出/断线与对局开始时重置。
 */
public final class PerformerClientState {

    public static volatile boolean performer;
    public static volatile String targetName = "";
    public static volatile int cooldownSeconds;
    public static volatile int recordSeconds;
    public static volatile int playbackSeconds;
    public static volatile boolean hasReadyRecording;

    private PerformerClientState() {
    }

    public static void accept(PerformerStatusS2CPayload payload) {
        if (payload == null) {
            return;
        }
        performer = payload.performer();
        targetName = payload.targetName();
        cooldownSeconds = Math.max(0, payload.cooldownSeconds());
        recordSeconds = Math.max(0, payload.recordSeconds());
        playbackSeconds = Math.max(0, payload.playbackSeconds());
        hasReadyRecording = payload.hasReadyRecording();
    }

    public static void clear() {
        performer = false;
        targetName = "";
        cooldownSeconds = 0;
        recordSeconds = 0;
        playbackSeconds = 0;
        hasReadyRecording = false;
    }
}
