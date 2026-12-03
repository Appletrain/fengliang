package com.fengliang;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/**
 * 本模组的自定义音效。
 *
 * <p>目前只有「雨爱」词条触发时的整首歌：{@code assets/fengliang/sounds/yuai.ogg}，
 * 由 {@code assets/fengliang/sounds.json} 里的 {@code yuai} 条目声明（{@code stream=true}，
 * 57 秒的长音频流式读取，不常驻内存）。
 *
 * <p>播放不走 {@code Level#playSound}：那个会按距离衰减、也会因维度不同而漏人。
 * 雨爱要求所有在线玩家（含旁观者、跨维度）都能满音量听到，因此服务端逐人下发
 * {@code ClientboundSoundPacket}，并把坐标写成「该听众自己的位置」。
 */
public final class FengLiangSounds {

    public static final ResourceLocation YUAI_ID =
            ResourceLocation.fromNamespaceAndPath("fengliang", "yuai");

    public static final SoundEvent YUAI = Registry.register(
            BuiltInRegistries.SOUND_EVENT,
            YUAI_ID,
            SoundEvent.createVariableRangeEvent(YUAI_ID));

    private FengLiangSounds() {
    }

    /** 触发类初始化；静态字段在类加载时已完成注册，这里只是让调用点显式表达意图。 */
    public static void register() {
    }
}
