package com.fengliang.mixin.client;

import com.fengliang.PerformerProvider;
import com.fengliang.client.PerformerPlayerWidget;
import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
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
 * 表演者的背包选人界面（每帧刷新 {@link PerformerPlayerWidget} 在 {@code AppleInventoryPlayerStrip} 中的选中徽章）。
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
        List<UUID> others = new ArrayList<>();
        UUID selfId = this.player != null ? this.player.getUUID() : null;
        if (mc.getConnection() == null) {
            return others;
        }
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info != null && info.getProfile() != null && info.getProfile().getId() != null) {
                UUID id = info.getProfile().getId();
                if (!id.equals(selfId)) {
                    others.add(id);
                }
            }
        }
        if (others.isEmpty() && selfId != null) {
            others.add(selfId);
        }
        return others;
    }

    @Unique
    private Button fengliang$createWidget(int x, int y, UUID uuid, int index) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(uuid);
        Button widget = (info == null || info.getProfile() == null)
                ? fengliang$placeholder(x, y)
                : new PerformerPlayerWidget(x, y, 20, 20, info);
        if ((Object) this instanceof PlayerPaginationHelper.ScreenWithChildren screenWithChildren) {
            screenWithChildren.addDrawableChild(widget);
        }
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
        graphics.drawCenteredString(Minecraft.getInstance().font,
                Component.translatable("gui.fengliang.performer.tip"),
                point.x, point.y + 40, 0xFFFFFF);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void fengliang$onInit(CallbackInfo ci) {
        if (PerformerProvider.role() == null
                || !((Object) this instanceof PlayerPaginationHelper.ScreenWithChildren swc)) {
            return;
        }
        fengliang$getHelper().onInit(swc);
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"))
    private void fengliang$onRender(GuiGraphics graphics, int mouseX, int mouseY, float delta,
            CallbackInfo ci) {
        if (PerformerProvider.role() == null
                || !((Object) this instanceof PlayerPaginationHelper.ScreenWithChildren swc)) {
            return;
        }
        if ((Object) this instanceof Screen screen) {
            for (GuiEventListener child : screen.children()) {
                if (child instanceof PerformerPlayerWidget widget) {
                    widget.refreshSeatState();
                }
            }
        }
        fengliang$getHelper().onRender(graphics, swc);
    }
}
