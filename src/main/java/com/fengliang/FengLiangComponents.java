package com.fengliang;

import net.minecraft.resources.ResourceLocation;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;
import org.ladysnake.cca.api.v3.entity.RespawnCopyStrategy;

/**
 * C1：按参考源码走 CCA {@code AutoSyncedComponent} 自动同步，不自建状态网络包。
 *
 * <p>组件 ID 用 {@code noellesroles:performer}，因为上游 SRE 已占用
 * {@code noellesroles:magician}；{@code noellesroles:coward} / {@code :sedative}
 * 在上游 178 个已登记组件 ID 中也不存在。
 */
public final class FengLiangComponents implements EntityComponentInitializer {

    public static final ComponentKey<PerformerPlayerComponent> PERFORMER = ComponentRegistry.getOrCreate(
            ResourceLocation.fromNamespaceAndPath("noellesroles", "performer"), PerformerPlayerComponent.class);
    public static final ComponentKey<CowardPlayerComponent> COWARD = ComponentRegistry.getOrCreate(
            ResourceLocation.fromNamespaceAndPath("noellesroles", "coward"), CowardPlayerComponent.class);
    public static final ComponentKey<SedativePlayerComponent> SEDATIVE = ComponentRegistry.getOrCreate(
            ResourceLocation.fromNamespaceAndPath("noellesroles", "sedative"), SedativePlayerComponent.class);

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.registerForPlayers(PERFORMER, PerformerPlayerComponent::new, RespawnCopyStrategy.NEVER_COPY);
        registry.registerForPlayers(COWARD, CowardPlayerComponent::new, RespawnCopyStrategy.NEVER_COPY);
        registry.registerForPlayers(SEDATIVE, SedativePlayerComponent::new, RespawnCopyStrategy.NEVER_COPY);
    }
}
