package com.fengliang.mixin;

import com.fengliang.BetterDreamBoat;
import com.fengliang.BetterDreamProvider;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import org.agmas.noellesroles.content.item.DreamBoatItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 把 dream_boat 的右键放置通道补上「更好的 Dream」。
 *
 * <p>上游 {@code DreamBoatItem#useOn} 的放置依赖 {@code DreamPlayerComponent#placeBoat}，
 * 那里有 {@code isActiveDream()} 硬门槛（只认 {@code noellesroles:dream}），
 * 不通过就直接返回 {@code FAIL}，玩家侧看不到任何反馈。
 * 这里在 HEAD 处对更好的 Dream 接管：先沿用上游路径，走不通再兜底放船，
 * 原版 Dream 与其它角色完全不受影响（直接 return，交还上游）。
 */
@Mixin(DreamBoatItem.class)
public abstract class DreamBoatUseMixin {

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void fengliang$betterDreamPlaceBoat(
            UseOnContext context,
            CallbackInfoReturnable<InteractionResult> cir) {
        Player player = context.getPlayer();
        // 只在服务端接管：客户端继续走上游分支返回 SUCCESS，保留挥手动画。
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return;
        }
        if (!BetterDreamProvider.isBetterDream(serverPlayer)) {
            return;
        }
        cir.setReturnValue(BetterDreamBoat.useOn(serverPlayer, context));
    }
}
