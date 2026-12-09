package com.fengliang.mixin;

import com.fengliang.PerformerPlaybackManager;
import com.fengliang.PerformerPuppetEntity;
import com.fengliang.PerformerServerHooks;
import com.fengliang.SilentHunterProvider;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.content.item.KnifeItem;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.game.KillerKnifeDurability;
import io.wifi.starrailexpress.game.roles.SpecialGameModeRoles;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import io.wifi.starrailexpress.network.original.KnifeStabPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.init.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 匕首/飞刀命中表演者皮套的服务端权威校验。
 *
 * <p>优先级 950（晚于 900 的 {@link SilentHunterKnifeCooldownMixin}，早于上游默认 1000 的
 * {@code PuppeteerBodyKnifePayloadMixin}），完整校验存活、持刀、冷却、耐久与 3 格距离，
 * 并在有效命中时补齐音效、耐久消耗、挥手与冷却。
 */
@Mixin(value = KnifeStabPayload.Receiver.class, priority = 950)
public abstract class KnifeStabPayloadMixin {

    private static final String FENGLIANG_RECEIVE =
            "receive(Lio/wifi/starrailexpress/network/original/KnifeStabPayload;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = FENGLIANG_RECEIVE, at = @At("HEAD"), cancellable = true)
    private void fengliang$breakPlaybackOnKnifeStab(KnifeStabPayload payload,
            ServerPlayNetworking.Context context, CallbackInfo ci) {
        ServerPlayer player = context.player();
        Entity target = player.serverLevel().getEntity(payload.target());
        if (!(target instanceof PerformerPuppetEntity puppet)) {
            return;
        }
        // 目标是本模组皮套：一律由此处权威收口，绝不落入上游无鉴权的 PuppeteerBodyKnifePayloadMixin。
        boolean aliveOrCreative = player.isAlive() && !player.isSpectator()
                && (GameUtils.isPlayerAliveAndSurvival(player) || player.isCreative());
        if (!aliveOrCreative || puppet.distanceTo(player) > 3.0D
                || !PerformerPlaybackManager.isPuppet(puppet)) {
            ci.cancel();
            return;
        }

        ItemStack mainHand = player.getMainHandItem();
        ItemStack knife = isValidKnife(mainHand) ? mainHand
                : (player.getOffhandItem().is(ModItems.THROWING_KNIFE) ? player.getOffhandItem() : ItemStack.EMPTY);
        if (knife.isEmpty() || player.getCooldowns().isOnCooldown(knife.getItem())) {
            ci.cancel();
            return;
        }

        boolean durabilityKnife = KillerKnifeDurability.isDurabilityModeEnabled(player.level())
                && KillerKnifeDurability.isMarkedKnife(knife);
        if (durabilityKnife && KillerKnifeDurability.isDepleted(knife)) {
            player.displayClientMessage(
                    Component.translatable("message.sre.knife.depleted").withStyle(ChatFormatting.DARK_RED), true);
            ci.cancel();
            return;
        }

        if (PerformerServerHooks.stopPlaybackByWeaponTarget(puppet, player, GameConstants.DeathReasons.KNIFE)) {
            puppet.playSound(TMMSounds.ITEM_KNIFE_STAB, 1.0F, 1.0F);
            if (durabilityKnife && KillerKnifeDurability.consumeOne(knife, player)) {
                player.displayClientMessage(
                        Component.translatable("message.sre.knife.broken").withStyle(ChatFormatting.DARK_RED), true);
            }
            player.swing(InteractionHand.MAIN_HAND);
            if (!player.isCreative()) {
                SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
                SRERole role = game == null ? null : game.getRole(player);
                boolean exempt = role != null
                        && (TMMRoles.LOOSE_END.identifier().equals(role.identifier())
                                || SpecialGameModeRoles.SUPER_LOOSE_END.identifier().equals(role.identifier()));
                if (!exempt) {
                    int cd = SilentHunterProvider.isSilentHunter(player)
                            ? SilentHunterProvider.KNIFE_COOLDOWN_TICKS
                            : GameConstants.ITEM_COOLDOWNS.getOrDefault(TMMItems.KNIFE, 600);
                    player.getCooldowns().addCooldown(knife.getItem(), cd);
                }
            }
        }
        ci.cancel();
    }

    private static boolean isValidKnife(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.is(TMMItems.KNIFE)
                || stack.is(ModItems.STALKER_KNIFE)
                || stack.is(ModItems.THROWING_KNIFE)
                || stack.getItem() instanceof KnifeItem;
    }
}
