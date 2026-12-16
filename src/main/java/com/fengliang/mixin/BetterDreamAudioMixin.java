package com.fengliang.mixin;

import com.fengliang.BetterDreamProvider;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(SREGameWorldComponent.class)
public abstract class BetterDreamAudioMixin {

    @WrapOperation(
            method = "serverTick()V",
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lorg/agmas/noellesroles/role/ModRoles;DREAM_ID:Lnet/minecraft/resources/ResourceLocation;")),
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/resources/ResourceLocation;equals(Ljava/lang/Object;)Z"),
            require = 1, allow = 1)
    private boolean fengliang$betterDreamBerserk(ResourceLocation dreamId, Object roleId, Operation<Boolean> original) {
        return original.call(dreamId, roleId) || BetterDreamProvider.ID.equals(roleId);
    }
}
