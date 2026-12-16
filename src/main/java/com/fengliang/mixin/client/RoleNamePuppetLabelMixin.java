package com.fengliang.mixin.client;

import com.fengliang.PerformerPuppetEntity;
import com.llamalad7.mixinextras.sugar.Local;
import io.wifi.starrailexpress.client.gui.RoleNameRenderer;
import org.agmas.noellesroles.content.entity.PuppeteerBodyEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

import java.util.List;

@Mixin(RoleNameRenderer.class)
public abstract class RoleNamePuppetLabelMixin {

    @ModifyArg(
            method = "renderHud(Lnet/minecraft/client/gui/Font;Lnet/minecraft/client/player/LocalPlayer;"
                    + "Lio/wifi/utils/client/betterrender/FakeGuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Lorg/agmas/noellesroles/content/entity/PuppeteerBodyEntity;"
                            + "getOwnerUuid()Ljava/util/Optional;"),
                    to = @At(value = "INVOKE", target = "Lio/wifi/starrailexpress/content/entity/NoteEntity;getLines()[Ljava/lang/String;")),
            at = @At(value = "INVOKE", target = "Lio/wifi/starrailexpress/client/gui/RoleNameRenderer;renderTagStackPlaque("
                    + "Lio/wifi/utils/client/betterrender/FakeGuiGraphics;Lnet/minecraft/client/gui/Font;IILjava/util/List;I)I"),
            index = 4, require = 1, allow = 1)
    private static List<?> fengliang$hidePuppetTypeLabel(List<?> lines, @Local PuppeteerBodyEntity puppet) {
        return puppet instanceof PerformerPuppetEntity && !lines.isEmpty() ? lines.subList(1, lines.size()) : lines;
    }
}
