package com.fengliang.mixin.client;

import io.wifi.starrailexpress.client.gui.RoleNameRenderer;
import io.wifi.utils.client.betterrender.FakeGuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 去掉皮套准星名上方的「玩家傀儡」那一行。
 *
 * <p>上游 {@code RoleNameRenderer.renderHud} 在准星指向 {@code PuppeteerBodyEntity} 时会画
 * <b>两行</b>：
 * <ol>
 *   <li>y=4：{@code Component.translatable("entity.noellesroles.puppeteer_body")}，
 *       还特意加了 {@code ChatFormatting.OBFUSCATED}（乱码特效），中文就是「玩家傀儡」；</li>
 *   <li>y=16：按 {@code getOwnerUuid()} 反查出来的玩家名，也就是我们的伪装名。</li>
 * </ol>
 *
 * <p>事件 {@code OnRenderRoleName.RENDER_PUPPETEER} 只能决定「画不画这两行」，
 * 返回 {@code TRUE} 两行都画、返回 {@code FALSE} 两行都不画，没法只去掉第一行。
 * 所以这里在真正落笔的 {@code drawString} 上拦一次：只吞掉那个翻译键，其余原样转发。
 *
 * <p>{@code require = 0}：上游哪天调换了绘制顺序或改了方法体，本注入最多失效（恢复原状），
 * 不会把客户端拉崩。
 */
@Mixin(RoleNameRenderer.class)
public abstract class RoleNamePuppetLabelMixin {

    @Redirect(
            method = "renderHud",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/wifi/utils/client/betterrender/FakeGuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"),
            require = 0)
    private static int fengliang$hidePuppetTypeLabel(FakeGuiGraphics graphics, Font font,
            Component text, int x, int y, int color) {
        if (fengliang$isPuppetTypeLabel(text)) {
            return 0;
        }
        return graphics.drawString(font, text, x, y, color);
    }

    private static boolean fengliang$isPuppetTypeLabel(Component text) {
        if (text == null) {
            return false;
        }
        return text.getContents() instanceof TranslatableContents translatable
                && "entity.noellesroles.puppeteer_body".equals(translatable.getKey());
    }
}
