package com.fengliang;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.content.item.KnifeItem;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.game.KillerKnifeDurability;
import io.wifi.starrailexpress.game.roles.SpecialGameModeRoles;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.content.effects.TimeStopEffect;
import org.agmas.noellesroles.content.item.FakeKnifeItem;
import org.agmas.noellesroles.content.item.NinjaKnifeItem;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.noellesroles.init.ModItems;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents.GunKind;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.agmas.noellesroles.game.roles.innocence.fool.FoolPlayerComponent;
import java.util.UUID;

final class PerformerCombat {
    private PerformerCombat() {}

    static void register() {
        WeaponCombatEvents.AFTER_GUN_FIRED.register((context, verdict, eliminated) -> {
            ServerPlayer shooter = context.shooter();
            GunKind kind = context.kind();
            if (kind == GunKind.SHORT_SHOTGUN) return; // Recorded on charge release.
            if (kind == GunKind.SNIPER) PerformerServerHooks.recordSniperShoot(shooter);
            else PerformerServerHooks.recordGunShoot(shooter);
            if (!(verdict.resolvedTarget() instanceof PerformerPuppetEntity puppet)
                    || !PerformerPlaybackManager.isPuppet(puppet)
                    || puppet.distanceToSqr(shooter) >= (kind == GunKind.SNIPER ? 40000D : 900D)) return;
            if (kind == GunKind.EXECUTIONER) {
                execute(shooter, puppet);
                return;
            }
            var reason = switch (kind) {
                case SNIPER -> GameConstants.DeathReasons.SNIPER_RIFLE;
                case ZERO_ONE_FIVE -> GameConstants.DeathReasons.ZERO_ONE_FIVE;
                case REVOLVER -> context.weaponStack().is(TMMItems.DERRINGER) ? GameConstants.DeathReasons.DERRINGER
                        : context.weaponStack().is(ModItems.EXECUTIONER_GUN) ? GameConstants.DeathReasons.EXECUTE
                        : GameConstants.DeathReasons.REVOLVER;
                default -> GameConstants.DeathReasons.REVOLVER;
            };
            PerformerServerHooks.stopPlaybackByWeaponTarget(puppet, shooter, reason);
        });
    }

    private static void execute(ServerPlayer shooter, PerformerPuppetEntity puppet) {
        FoolPlayerComponent comp = FoolPlayerComponent.KEY.getNullable(shooter);
        UUID disguisedUuid = puppet.getOwnerUuid().orElse(null);
        if (comp != null && comp.hasActiveHeretic(shooter.level().getGameTime())
                && comp.hereticTarget != null && comp.hereticTarget.equals(disguisedUuid)) {
            PerformerServerHooks.stopPlaybackByWeaponTarget(
                    puppet, shooter, GameConstants.DeathReasons.EXECUTE);
        } else {
            shooter.level().playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                    SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 1.0F);
            shooter.displayClientMessage(
                    Component.translatable("message.noellesroles.fool.empty_shot")
                            .withStyle(ChatFormatting.GRAY),
                    true);
        }
    }

    static void stab(ServerPlayer player, PerformerPuppetEntity puppet) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.getNullable(player.level());
        boolean aliveOrCreative = player.isAlive() && !player.isSpectator()
                && (PlayerParticipation.isActive(player) || player.isCreative());
        if (!aliveOrCreative) {
            return;
        }
        if (!player.isCreative()) {
            if (game == null || !game.isRunning()
                    || player.hasEffect(ModEffects.SAFE_TIME)
                    || player.hasEffect(ModEffects.USED_BANED)
                    || (player.hasEffect(ModEffects.TIME_STOP)
                            && !TimeStopEffect.canMovePlayers.contains(player.getUUID()))) {
                    return;
            }
        }
        if (!PerformerPlaybackManager.isPuppet(puppet)) {
            return;
        }

        ItemStack mainHand = player.getMainHandItem();
        ItemStack knife = isValidKnife(mainHand) ? mainHand
                : (player.getOffhandItem().is(ModItems.THROWING_KNIFE) ? player.getOffhandItem() : ItemStack.EMPTY);
        if (knife.isEmpty()
                || player.getCooldowns().isOnCooldown(knife.getItem())
                || player.getCooldowns().isOnCooldown(TMMItems.KNIFE)) {
            return;
        }

        SRERole role = game == null ? null : game.getRole(player);
        if (!player.isCreative() && role != null && !role.onUseKnife(player)) {
            return;
        }

        boolean durabilityKnife = KillerKnifeDurability.isDurabilityModeEnabled(player.level())
                && KillerKnifeDurability.isMarkedKnife(knife);
        if (durabilityKnife && KillerKnifeDurability.isDepleted(knife)) {
            player.displayClientMessage(
                    Component.translatable("message.sre.knife.depleted").withStyle(ChatFormatting.DARK_RED), true);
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
                boolean exempt = role != null
                        && (TMMRoles.LOOSE_END.identifier().equals(role.identifier())
                                || SpecialGameModeRoles.SUPER_LOOSE_END.identifier().equals(role.identifier()));
                if (!exempt) {
                    int cd = SilentHunterProvider.isSilentHunter(player)
                            ? SilentHunterProvider.KNIFE_COOLDOWN_TICKS
                            : GameConstants.ITEM_COOLDOWNS.getOrDefault(TMMItems.KNIFE, 600);
                    player.getCooldowns().addCooldown(TMMItems.KNIFE, cd);
                    if (knife.getItem() != TMMItems.KNIFE) {
                        player.getCooldowns().addCooldown(knife.getItem(), cd);
                    }
                }
            }
        }
    }

    private static boolean isValidKnife(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof FakeKnifeItem || stack.getItem() instanceof NinjaKnifeItem) {
            return false;
        }
        return stack.is(TMMItems.KNIFE)
                || stack.is(ModItems.STALKER_KNIFE)
                || stack.is(ModItems.THROWING_KNIFE)
                || stack.getItem() instanceof KnifeItem;
    }
}
