package com.fengliang.mixin.client;

import com.fengliang.PerformerProvider;
import com.fengliang.client.PerformerPlayerWidget;
import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.agmas.noellesroles.client.PlayerPaginationHelper;
import org.agmas.noellesroles.client.RoleScreenHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 表演者的背包选人界面，完全照上游巫毒师 {@code VoodooScreenMixin} 的结构实现。
 *
 * <p>注入目标是 SRE 实际使用的 {@link LimitedInventoryScreen}（原版 InventoryScreen
 * 在这个整合包里根本不会打开）。分页与角色门槛全部交给上游
 * {@link RoleScreenHelper} / {@link PlayerPaginationHelper}，头像控件仿
 * {@code VoodooPlayerWidget}，只是点击改为发送本模组的
 * {@code PerformerPickTargetC2SPayload}。
 *
 * <p>注意：{@code RoleScreenHelper#onInit/onRender} 会把传入的
 * {@code ScreenWithChildren} 强转成 {@code Screen}，所以不能用一个独立适配器对象，
 * 必须把屏幕自身造型过去。上游的巫毒师 / 灵枭 mixin 已经让
 * {@code LimitedInventoryScreen} 实现了该接口，这里直接复用，不再重复声明那三个
 * 成员方法（避免与上游 mixin 的同名成员冲突）。
 */
@Mixin(LimitedInventoryScreen.class)
public abstract class PerformerScreenMixin {

    @Shadow
    @Final
    public LocalPlayer player;

    @Unique
    private static final PlayerPaginationHelper.PaginationTextProvider FENGLIANG_TEXT_PROVIDER =
            new PlayerPaginationHelper.PaginationTextProvider() {
                @Override
                public String getPageTranslationKey() {
                    return "gui.fengliang.performer.page";
                }

                @Override
                public String getPrevTranslationKey() {
                    return "gui.fengliang.performer.prev";
                }

                @Override
                public String getNextTranslationKey() {
                    return "gui.fengliang.performer.next";
                }
            };

    @Unique
    private RoleScreenHelper<UUID> fengliang$roleScreenHelper;

    @Unique
    private RoleScreenHelper<UUID> fengliang$getHelper() {
        if (this.fengliang$roleScreenHelper == null) {
            this.fengliang$roleScreenHelper = new RoleScreenHelper<>(
                    this.player,
                    PerformerProvider.role(),
                    this::fengliang$createWidget,
                    FENGLIANG_TEXT_PROVIDER,
                    this::fengliang$drawTip,
                    this::fengliang$eligiblePlayers);
        }
        return this.fengliang$roleScreenHelper;
    }

    @Unique
    private List<UUID> fengliang$eligiblePlayers() {
        Minecraft mc = Minecraft.getInstance();
        List<UUID> ids = new ArrayList<>();
        if (mc.getConnection() == null) {
            return ids;
        }
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info != null && info.getProfile() != null && info.getProfile().getId() != null) {
                ids.add(info.getProfile().getId());
            }
        }
        return ids;
    }

    @Unique
    private Button fengliang$createWidget(int x, int y, UUID uuid, int index) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(uuid);
        Button widget = (info == null || info.getProfile() == null)
                ? fengliang$placeholder(x, y)
                : new PerformerPlayerWidget(x, y, 20, 20, uuid, info);
        ((PlayerPaginationHelper.ScreenWithChildren) (Object) this).addDrawableChild(widget);
        return widget;
    }

    @Unique
    private static Button fengliang$placeholder(int x, int y) {
        Button button = Button.builder(Component.empty(), btn -> { })
                .pos(x, y).size(20, 20).build();
        button.visible = false;
        button.active = false;
        return button;
    }

    @Unique
    private void fengliang$drawTip(GuiGraphics graphics, Point point) {
        graphics.drawString(Minecraft.getInstance().font,
                Component.translatable("gui.fengliang.performer.tip"),
                point.x, point.y, 0xFFFFFF, false);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void fengliang$onInit(CallbackInfo ci) {
        if (PerformerProvider.role() == null) {
            return;
        }
        fengliang$getHelper().onInit((PlayerPaginationHelper.ScreenWithChildren) (Object) this);
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"))
    private void fengliang$onRender(GuiGraphics graphics, int mouseX, int mouseY, float delta,
            CallbackInfo ci) {
        if (PerformerProvider.role() == null) {
            return;
        }
        fengliang$getHelper().onRender(graphics,
                (PlayerPaginationHelper.ScreenWithChildren) (Object) this);
    }
}
