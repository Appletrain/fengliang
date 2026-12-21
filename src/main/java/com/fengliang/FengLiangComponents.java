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
 * <p>三个局内组件的键与本仓 fabric.mod.json 保持一致。
 */
public final class FengLiangComponents implements EntityComponentInitializer {

    public static final ComponentKey<PerformerPlayerComponent> PERFORMER = ComponentRegistry.getOrCreate(
            ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "performer"), PerformerPlayerComponent.class);
    public static final ComponentKey<CowardPlayerComponent> COWARD = ComponentRegistry.getOrCreate(
            ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "coward"), CowardPlayerComponent.class);
    public static final ComponentKey<SedativePlayerComponent> SEDATIVE = ComponentRegistry.getOrCreate(
            ResourceLocation.fromNamespaceAndPath(FengLiangMod.MOD_ID, "sedative"), SedativePlayerComponent.class);

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.registerForPlayers(PERFORMER, PerformerPlayerComponent::new, RespawnCopyStrategy.NEVER_COPY);
        registry.registerForPlayers(COWARD, CowardPlayerComponent::new, RespawnCopyStrategy.NEVER_COPY);
        registry.registerForPlayers(SEDATIVE, SedativePlayerComponent::new, RespawnCopyStrategy.NEVER_COPY);
    }
}
