package com.fengliang;

import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import io.wifi.starrailexpress.contract.world.PlatterSubstanceRegistry;
import io.wifi.starrailexpress.contract.world.PlatterSubstanceRegistry.SubstanceSpec;
import io.wifi.starrailexpress.index.TMMItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Round-scoped tray attachments follow a portion even when another player eats it. */
public final class PlatterEffects {
    private PlatterEffects() {}
    private static final ResourceLocation SEDATIVE = ResourceLocation.fromNamespaceAndPath("fengliang", "sedative");
    public static final ResourceLocation MUSHROOM = ResourceLocation.fromNamespaceAndPath("fengliang", "hallucinogen_mushroom");
    private static final String ROUND = "round";
    private static final String APPLIER = "by";
    private static final String KIND = "kind";
    private static final String EXPIRES = "expires";

    static void register() {
        PlatterSubstanceRegistry.register(new SubstanceSpec(SEDATIVE,
                (actor, stack, tray) -> stack.is(ModItems.SEDATIVE) || (!actor.isCreative() && vial(stack)
                        && active(tray, actor.level().getGameTime())),
                (actor, stack, access) -> {
                    var tray = (PlateTrayBlockEntity) access;
                    if (!stack.is(ModItems.SEDATIVE)) return reject(actor, "coward.sedative_already_laced");
                    if (tray.getStoredItems().isEmpty()) return reject(actor, "coward.sedative_tray_empty");
                    if (!TrayRoundState.isTrayCleanForLacing(tray, actor.level().getGameTime())) {
                        return reject(actor, "coward.sedative_already_laced");
                    }
                    return apply(actor, stack, "coward.sedative_laced");
                }, (eater, food, data) -> {
                    if (valid(data, eater.level().getGameTime()) && data.hasUUID(APPLIER)) {
                        FengLiangComponents.SEDATIVE.get(eater).start(eater, data.getUUID(APPLIER));
                    }
                }, null));
        PlatterSubstanceRegistry.register(new SubstanceSpec(MUSHROOM,
                (actor, stack, tray) -> stack.getItem() instanceof LacingMushroomItem,
                (actor, stack, access) -> {
                    if (actor.isSecondaryUseActive()) return reject(actor, "mushroom.cannot_store");
                    long now = actor.level().getGameTime();
                    if (!TrayRoundState.isTrayCleanForLacing((PlateTrayBlockEntity) access, now)) {
                        return reject(actor, "mushroom.already_laced");
                    }
                    var kind = ((LacingMushroomItem) stack.getItem()).kind();
                    CompoundTag data = apply(actor, stack, "mushroom.laced");
                    data.putString(KIND, kind.name());
                    if (kind == MushroomLacing.Kind.POISON) data.putLong(EXPIRES, now + MushroomConstants.POISON_LACE_SHELF_LIFE);
                    return data;
                }, (eater, food, data) -> {
                    if (!valid(data, eater.level().getGameTime()) || !data.hasUUID(APPLIER)) return;
                    for (var kind : MushroomLacing.Kind.values()) {
                        if (kind.name().equals(data.getString(KIND))) {
                            MushroomLacing.apply(eater, kind, data.getUUID(APPLIER));
                            break;
                        }
                    }
                }, null));
    }

    private static boolean vial(ItemStack held) {
        return held.is(TMMItems.POISON_VIAL) || held.is(TMMItems.DEFENSE_VIAL)
                || held.is(TMMItems.WEAK_DEFENSE_VIAL) || held.is(org.agmas.noellesroles.init.ModItems.DELUSION_VIAL);
    }

    private static CompoundTag reject(ServerPlayer actor, String message) {
        actor.displayClientMessage(Component.translatable("message.fengliang." + message), true);
        return null;
    }

    private static CompoundTag apply(ServerPlayer actor, ItemStack stack, String message) {
        CompoundTag data = new CompoundTag();
        data.putString(ROUND, TrayRoundState.currentToken());
        data.putUUID(APPLIER, actor.getUUID());
        if (!actor.isCreative()) stack.shrink(1);
        actor.playNotifySound(SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6F, 1.0F);
        actor.displayClientMessage(Component.translatable("message.fengliang." + message), true);
        return data;
    }

    public static boolean expired(CompoundTag data, long now) {
        long end = data.getLong(EXPIRES);
        return end > 0 && now > end;
    }

    private static boolean valid(CompoundTag data, long now) {
        return TrayRoundState.isCurrentRound(data.getString(ROUND)) && !expired(data, now);
    }

    static boolean active(PlatterSubstanceRegistry.PlatterSubstanceAccess tray, long now) {
        for (var id : java.util.List.of(SEDATIVE, MUSHROOM)) {
            var data = tray.getSubstanceData(id);
            if (data == null) continue;
            if (valid(data, now)) return true;
            tray.removeSubstance(id);
        }
        return false;
    }
}
