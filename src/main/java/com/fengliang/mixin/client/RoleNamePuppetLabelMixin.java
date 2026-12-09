package com.fengliang.mixin.client;

import com.fengliang.PerformerPuppetEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.wifi.starrailexpress.client.gui.RoleNameRenderer;
import io.wifi.utils.client.betterrender.FakeGuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.UUID;

/**
 * 仅对本模组的 {@link PerformerPuppetEntity} 隐藏准星名上方的「玩家傀儡」标签，
 * 完整保留上游木偶师/渡鸦的原生标签，并改用 MixinExtras {@link WrapOperation} 避免 {@code @Redirect} 冲突。
 */
@Mixin(RoleNameRenderer.class)
public abstract class RoleNamePuppetLabelMixin {

    @Unique
    private static boolean fengliang$currentIsPerformerPuppet;

    @Inject(method = "renderHud", at = @At("HEAD"), require = 0)
    private static void fengliang$beginRenderHud(CallbackInfo ci) {
        fengliang$currentIsPerformerPuppet = false;
    }

    @WrapOperation(
            method = "renderHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/agmas/noellesroles/content/entity/PuppeteerBodyEntity;getOwnerUuid()Ljava/util/Optional;"),
            require = 0)
    private static Optional<UUID> fengliang$trackPuppetType(PuppeteerBodyEntity entity,
            Operation<Optional<UUID>> original) {
        fengliang$currentIsPerformerPuppet = entity instanceof PerformerPuppetEntity;
        return original.call(entity);
    }

    @WrapOperation(
            method = "renderHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/utils/client/betterrender/FakeGuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"),
            require = 0)
    private static int fengliang$hidePuppetTypeLabel(FakeGuiGraphics graphics, Font font,
            Component text, int x, int y, int color, Operation<Integer> original) {
        if (fengliang$currentIsPerformerPuppet && fengliang$isPuppetTypeLabel(text)) {
            return 0;
        }
        return original.call(graphics, font, text, x, y, color);
    }

    @Inject(method = "renderHud", at = @At("RETURN"), require = 0)
    private static void fengliang$endRenderHud(CallbackInfo ci) {
        fengliang$currentIsPerformerPuppet = false;
    }

    @Unique
    private static boolean fengliang$isPuppetTypeLabel(Component text) {
        if (text == null) {
            return false;
        }
        return text.getContents() instanceof TranslatableContents translatable
                && "entity.noellesroles.puppeteer_body".equals(translatable.getKey());
    }
}
