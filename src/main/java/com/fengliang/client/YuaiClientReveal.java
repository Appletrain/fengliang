package com.fengliang.client;

import com.fengliang.YuaiModifier;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.SREModifier;

/**
 * 「雨爱」词条的客户端可见性。
 *
 * <p>词条注册时带 {@code inner.hidden}，词条列表会过滤掉它。服务端在触发时只给持有者发
 * {@link com.fengliang.network.YuaiRevealS2CPayload}，这里在本地把同一个注册实例的隐藏标记去掉，
 * 于是「只有他能看到」。每局开始时由 {@code FengLiangClient} 调回 {@link #reset()}。
 *
 * <p>注意这是纯粹的客户端本地状态，不上报服务端；换局/重连后由开局事件重新隐藏。
 */
public final class YuaiClientReveal {

    private YuaiClientReveal() {
    }

    public static void reveal() {
        setHidden(false);
    }

    public static void reset() {
        setHidden(true);
    }

    private static void setHidden(boolean hidden) {
        SREModifier modifier = HMLModifiers.getModifier(YuaiModifier.ID);
        if (modifier != null) {
            modifier.setHidden(hidden);
        }
    }
}
