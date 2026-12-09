package com.fengliang.voice;

import com.fengliang.DeathChannelManager;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EntitySoundPacketEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.LocationalSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.StaticSoundPacketEvent;

/**
 * 接收端过滤：退出死亡频道后，不再接收任何旁观模式玩家的语音。
 *
 * <p>只取消发给自己的语音包，不影响旁观者对其他玩家的声音，也不影响存活玩家。
 */
public final class FengLiangVoicePlugin implements VoicechatPlugin {

    @Override
    public String getPluginId() {
        return "fengliang_death_channel";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(StaticSoundPacketEvent.class, this::onStatic);
        registration.registerEvent(EntitySoundPacketEvent.class, this::onEntity);
        registration.registerEvent(LocationalSoundPacketEvent.class, this::onLocational);
    }

    private void onStatic(StaticSoundPacketEvent event) {
        if (shouldMute(event.getSenderConnection(), event.getReceiverConnection())) {
            event.cancel();
        }
    }

    private void onEntity(EntitySoundPacketEvent event) {
        if (shouldMute(event.getSenderConnection(), event.getReceiverConnection())) {
            event.cancel();
        }
    }

    private void onLocational(LocationalSoundPacketEvent event) {
        if (shouldMute(event.getSenderConnection(), event.getReceiverConnection())) {
            event.cancel();
        }
    }

    private static boolean shouldMute(VoicechatConnection sender, VoicechatConnection receiver) {
        if (sender == null || receiver == null
                || sender.getPlayer() == null || receiver.getPlayer() == null) {
            return false;
        }
        return DeathChannelManager.isOptedOut(receiver.getPlayer().getUuid())
                && DeathChannelManager.isSpectator(sender.getPlayer().getUuid());
    }
}
