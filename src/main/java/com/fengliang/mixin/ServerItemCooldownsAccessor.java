package com.fengliang.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ServerItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 访问 {@link ServerItemCooldowns} 内部的 {@code player} 字段，避免用 ThreadLocal 传递射手。 */
@Mixin(ServerItemCooldowns.class)
public interface ServerItemCooldownsAccessor {

    @Accessor("player")
    ServerPlayer fengliang$getPlayer();
}
