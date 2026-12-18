package com.fengliang;

import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import io.wifi.starrailexpress.api.PlayerActionRules;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge;
import net.minecraft.world.damagesource.DamageTypes;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.index.TMMSounds;
import net.minecraft.sounds.SoundSource;

import io.wifi.starrailexpress.api.RoleMethodDispatcher;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import org.agmas.noellesroles.init.ModEffects;
import net.minecraft.util.Mth;
import java.util.UUID;

import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.agmas.noellesroles.game.roles.killer.dream.DreamHealthComponent;

import io.wifi.starrailexpress.cca.SREPlayerTaskComponent;
import io.wifi.starrailexpress.cca.SREPlayerTaskComponent.Task;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.scene.SceneTaskManager;
import io.wifi.starrailexpress.api.WorldInteractionRules;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.contract.role.RoleBehaviorEvents;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents;
import io.wifi.starrailexpress.contract.combat.WeaponUsePredicates;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents.StabVerdict;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents.MeleeActionKind;
import io.wifi.starrailexpress.content.item.KnifeItem;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import org.agmas.noellesroles.init.ModItems;

final class RoleRules {
    private RoleRules() {}

    static void register() {
        PlayerActionRules.observe(new PlayerActionRules.Observer() {
            @Override public boolean active(ServerPlayer player) {
                return PerformerServerHooks.getRecordingComponent(player) != null;
            }
            @Override public void release(ServerPlayer player) { PerformerServerHooks.recordGenericReleaseUse(player); }
            @Override public void releaseCharged(ServerPlayer player) {
                var using = player.getUseItem();
                int ticks = Math.max(0, using.getUseDuration(player) - player.getUseItemRemainingTicks());
                PerformerServerHooks.recordReleaseUse(player, using, player.getUsedItemHand(), ticks);
            }
            @Override public void swing(ServerPlayer player, InteractionHand hand) { PerformerServerHooks.recordSwing(player, hand); }
            @Override public void select(ServerPlayer player, int slot) { PerformerServerHooks.recordSelectSlot(player, slot); }
            @Override public void interact(ServerPlayer player, InteractionHand hand) { PerformerServerHooks.recordUse(player, hand); }
        });
        PlayerActionRules.registerAttack((player, target) -> {
            PerformerServerHooks.recordAttack(player);
            if (player.isAlive() && !player.isSpectator() && (PlayerParticipation.isActive(player) || player.isCreative())
                    && player.getMainHandItem().is(TMMItems.BAT) && !player.getCooldowns().isOnCooldown(TMMItems.BAT)
                    && player.getAttackStrengthScale(.5f) >= 1f
                    && PerformerServerHooks.stopPlaybackByWeaponTarget(target, player, GameConstants.DeathReasons.BAT)) {
                player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                        TMMSounds.ITEM_BAT_HIT, SoundSource.PLAYERS, 3f, 1f);
                return true;
            }
            return false;
        });
        PlayerActionRules.protectItems(source -> WindChargeExplosionFlag.isActive() || source.is(DamageTypes.WIND_CHARGE)
                || source.getDirectEntity() instanceof AbstractWindCharge || source.getEntity() instanceof AbstractWindCharge);
        PlayerActionRules.registerDamage((player, source, amount) -> {
            if (amount <= 0 || !(WindChargeExplosionFlag.isActive() || source.is(DamageTypes.WIND_CHARGE)
                    || source.getDirectEntity() instanceof AbstractWindCharge)) return amount;
            return WindChargeExplosionFlag.limitDamage(player.getHealth(), amount);
        });
        PerformerCombat.register();
        RoleMethodDispatcher.registerQuestScope(RoleRules::finishQuest);
        ModEffects.registerMoodDrain(RoleRules::moodDrain);
        io.wifi.starrailexpress.api.RoleSelectionRules.register(KingSlots::adjust);
        DreamPlayerComponent.registerVariant(BetterDreamProvider.ID, 5f);
        DreamHealthComponent.registerSurvivingDamage(CottonCarrierProvider::onVirtualDamage);
        SREPlayerTaskComponent.registerDreamDrink(BetterDreamProvider::isBetterDream);
        SREPlayerTaskComponent.registerRotation(new SREPlayerTaskComponent.TaskRotation() {
            @Override public void tick(SREPlayerTaskComponent component) {
                if (component.currentTaskAge < 90 * 20 || component.tasks.isEmpty()
                        || !(component.getPlayer() instanceof ServerPlayer player)
                        || player.level().getGameTime() % 20 != 0 || !AmnesiaModifier.hasModifier(player)) return;
                AmnesiaModifier.beginRotation(player, component.tasks.keySet().iterator().next());
                component.tasks.clear();
                component.parallelTaskTypes.clear();
                component.parallelTaskGenerated = false;
                component.currentTaskAge = 0;
                component.nextTaskTimer = 0;
                SceneTaskManager.clear(player);
                component.sync();
            }
            @Override public Task excluded(Player player) { return AmnesiaModifier.forbidden(player.getUUID()); }
            @Override public void complete(Player player) { AmnesiaModifier.endRotation(player.getUUID()); }
        });
        SREPlayerTaskComponent.registerPreferredTask((actor, active, disabled) -> {
            if (!(actor instanceof ServerPlayer player) || !IceCreamTracker.hasPendingToilet(player)
                    || active.contains(Task.TOILET) || disabled.contains(Task.TOILET.name()) || disabled.contains("toilet")) return null;
            var role = SREGameWorldComponent.KEY.get(player.level()).getRole(player);
            if (role != null && !role.canRefreshTask(player, Task.TOILET)) return null;
            return IceCreamTracker.consumeToilet(player) ? Task.TOILET : null;
        });
        io.wifi.starrailexpress.game.GameUtils.registerAttackObserver(PerformerServerHooks::recordBatKill);
        WorldInteractionRules.registerKnifeUse((player, stack) -> {
            if (SilentHunterProvider.isSilentHunter(player)
                    && stack.getItem() instanceof org.agmas.noellesroles.content.item.ThrowingKnife) {
                player.getCooldowns().addCooldown(ModItems.THROWING_KNIFE, SilentHunterProvider.KNIFE_COOLDOWN_TICKS);
            }
        });
        WorldInteractionRules.registerEating((player, food) -> {
            if (food.is(Items.COOKED_CHICKEN) || food.is(Items.MELON_SLICE)) CottonCarrierProvider.onEat(player);
        });
        WorldInteractionRules.registerDeathChannelOptOut(DeathChannelManager::isOptedOut);
        WorldInteractionRules.registerSpeed((player, current) -> {
            if (player.isCreative() || player.isSpectator()) return current;
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed == null || Math.abs(speed.getBaseValue() - .1D) < 1e-6D) return current;
            return current * (float) Math.clamp(speed.getBaseValue() / .1D, .05D, 8D);
        });
        RoleBehaviorEvents.MODIFY_MOOD.register((player, current, next) -> player != null
                && !player.level().isClientSide() && next < current && NunPrayerManager.isProtected(player.getUUID())
                ? current : next);
        SREPlayerMoodComponent.registerMoodDelta((player, delta) -> {
            if (player == null || player.level().isClientSide() || delta >= 0f) return delta;
            if (NunPrayerManager.isProtected(player.getUUID())) return 0f;
            return NunPrayerManager.isPrayingNun(player.getUUID()) ? delta * NunProvider.NUN_SAN_DRAIN_MULTIPLIER : delta;
        });
        WorldInteractionRules.registerBlastOwner(body -> body instanceof PerformerPuppetEntity puppet
                ? PerformerPlaybackManager.ownerOf(puppet) : null);
        WeaponUsePredicates.EXTRA_TARGET.register(PerformerPuppetEntity.class::isInstance);
        WeaponCombatEvents.BEFORE_MELEE_COMBAT.register((ctx, current) -> {
            boolean stab = ctx.actionKind() == MeleeActionKind.KNIFE_STAB;
            if ((!stab && ctx.actionKind() != MeleeActionKind.THROWING_KNIFE_LAUNCH)
                    || !SilentHunterProvider.isSilentHunter(ctx.attacker())) return current;
            var held = ctx.weaponStack();
            var cooldowns = ctx.attacker().getCooldowns();
            if (cooldowns.isOnCooldown(ModItems.THROWING_KNIFE) || cooldowns.isOnCooldown(held.getItem())
                    || (stab && !(held.getItem() instanceof KnifeItem))) return new StabVerdict.Cancel(false, 0, null);
            if (stab && !held.is(ModItems.THROWING_KNIFE)) return current;
            return new StabVerdict.Proceed(current.resolvedTarget(), SilentHunterProvider.KNIFE_COOLDOWN_TICKS,
                    current.consumeWeaponStack(), current.bypassMeleeImmunity());
        });
    }

    private static void finishQuest(ServerPlayer serverPlayer, String quest, Runnable dispatch) {
        boolean drinkQuest = "drink".equals(quest);
        boolean nunPraying = NunProvider.isActivePrayingNun(serverPlayer);
        SREPlayerShopComponent shop = nunPraying ? SREPlayerShopComponent.KEY.getNullable(serverPlayer) : null;
        int balanceBefore = shop != null ? shop.balance : 0;

        if (drinkQuest) {
            AlcoholismModifier.onDrinkTaskStart(serverPlayer);
        }
        try {
            dispatch.run();
            if (nunPraying && NunProvider.onNunTaskFinished(serverPlayer)) {
                if (shop != null && shop.balance > balanceBefore) {
                    shop.replaceBalance(balanceBefore, LedgerCategory.MODIFIER_EFFECT);
                }
            }
        } finally {
            if (drinkQuest) {
                AlcoholismModifier.onDrinkTaskEnd(serverPlayer);
            }
        }
    }

    private static float moodDrain(net.minecraft.world.entity.LivingEntity entity, float base) {
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return base;
        }

        UUID id = player.getUUID();
        if (NunPrayerManager.isProtected(id)) {
            return 0.0F;
        }
        if (NunPrayerManager.isPrayingNun(id)) {
            return base > 0.0F ? base * NunProvider.NUN_SAN_DRAIN_MULTIPLIER : base;
        }

        if (base <= 0.0F) {
            return base;
        }
        if (!CowardProvider.isActive(player)) {
            return base;
        }
        CowardPlayerComponent component = FengLiangComponents.COWARD.getNullable(player);
        if (component == null || !component.isSenseUnlocked()) {
            return base;
        }
        float factor = Mth.clamp(component.getCurrentSanMultiplier(),
                CowardConstants.MIN_SAN_MULTIPLIER, CowardConstants.MAX_SAN_MULTIPLIER);
        float maxCap = Math.max(base, CowardConstants.MAX_SAN_MULTIPLIER);
        return Math.min(base * factor, maxCap);
    }
}
