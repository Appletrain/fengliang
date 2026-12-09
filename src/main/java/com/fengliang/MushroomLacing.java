package com.fengliang;

import com.fengliang.network.MushroomHallucinationS2CPayload;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.cca.SREPlayerPoisonComponent;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * 蘑菇「混入食物 / 饮料」的通用链路（区分三种可下药蘑菇：见手青、未知蘑菇、毒蘑菇）。
 */
public final class MushroomLacing {

    public enum Kind {
        BLUE_BOLETE,
        UNKNOWN,
        POISON
    }

    private static final String NBT_KIND = "fengliang_mushroom_kind";
    private static final String NBT_APPLIER = "fengliang_mushroom_by";
    private static final String NBT_EXPIRE = "fengliang_mushroom_expire";

    private static final List<Holder<MobEffect>> UNKNOWN_POSITIVE = List.of(
            MobEffects.MOVEMENT_SPEED,
            MobEffects.JUMP,
            MobEffects.NIGHT_VISION,
            MobEffects.DIG_SPEED);

    private static final List<Holder<MobEffect>> UNKNOWN_NEGATIVE = List.of(
            MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.BLINDNESS,
            MobEffects.DARKNESS,
            MobEffects.GLOWING);

    private MushroomLacing() {
    }

    /** 托盘上是否还存在未过期的蘑菇下药；若已过期则顺手清理。 */
    public static boolean hasActiveMushroomLace(MushroomTrayAccess access, long gameTime) {
        String kind = access.fengliang$getMushroomKind();
        if (kind == null) {
            return false;
        }
        long expire = access.fengliang$getMushroomExpire();
        if (expire > 0L && gameTime > expire) {
            access.fengliang$setMushroomLace(null, null, 0L);
            return false;
        }
        return true;
    }

    /** 托盘是否允许混入蘑菇（完整互斥毒药、护盾、弱护盾、镇静试剂与未过期蘑菇）。 */
    public static boolean canLace(PlateTrayBlockEntity tray, long gameTime) {
        return TrayRoundState.isTrayCleanForLacing(tray, gameTime);
    }

    public static void laceTray(Level level, PlateTrayBlockEntity tray, Kind kind, ServerPlayer applier) {
        if (!(tray instanceof MushroomTrayAccess access)) {
            return;
        }
        long expire = kind == Kind.POISON ? level.getGameTime() + MushroomConstants.POISON_LACE_SHELF_LIFE : 0L;
        access.fengliang$setMushroomLace(kind.name(), applier.getUUID().toString(), expire);
        tray.setChanged();
        level.sendBlockUpdated(tray.getBlockPos(), tray.getBlockState(), tray.getBlockState(), 3);
    }

    /** 取食时把标记写到刚拿到手的那一份上（对 null applier 安全判空，防止 NPE）。 */
    public static void laceStack(ItemStack stack, String kind, @Nullable String applier, long expire) {
        if (kind == null || kind.isEmpty()) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(NBT_KIND, kind);
            if (applier != null && !applier.isEmpty()) {
                tag.putString(NBT_APPLIER, applier);
            }
            tag.putLong(NBT_EXPIRE, expire);
        });
    }

    public static @Nullable Kind kindOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(NBT_KIND)) {
            return null;
        }
        try {
            return Kind.valueOf(tag.getString(NBT_KIND));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static boolean isExpired(ItemStack stack, long gameTime) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return false;
        }
        long expire = data.copyTag().getLong(NBT_EXPIRE);
        return expire > 0L && gameTime > expire;
    }

    public static void clearLace(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(NBT_KIND);
            tag.remove(NBT_APPLIER);
            tag.remove(NBT_EXPIRE);
        });
    }

    public static @Nullable UUID applierOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(NBT_APPLIER)) {
            return null;
        }
        try {
            return UUID.fromString(tag.getString(NBT_APPLIER));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * 计算毒蘑菇中毒剩余 tick：若已中毒则缩短剩余时间而非重置回 40 秒「救命」。
     */
    public static int computePoisonTicks(int existingPoisonTicks, boolean existingFake) {
        return TrayRoundState.computePoisonTicks(
                existingPoisonTicks, existingFake, MushroomConstants.POISON_TICKS);
    }

    public static void apply(ServerPlayer player, Kind kind, @Nullable UUID applierId) {
        switch (kind) {
            case BLUE_BOLETE -> {
                // 见手青按设计口径仅对好人阵营生效：杀手与中立阵营不扣心情也不触发幻觉包。
                if (!MushroomConstants.isGoodTeam(player)) {
                    return;
                }
                SREPlayerMoodComponent mood = SREPlayerMoodComponent.KEY.getNullable(player);
                if (mood != null) {
                    mood.addMood(-MushroomConstants.BLUE_BOLETE_SAN_DRAIN);
                }
                ServerPlayNetworking.send(player,
                        new MushroomHallucinationS2CPayload(MushroomConstants.HALLUCINATION_TICKS));
            }
            case UNKNOWN -> {
                List<Holder<MobEffect>> pool = player.getRandom().nextFloat() < 0.30F
                        ? UNKNOWN_POSITIVE : UNKNOWN_NEGATIVE;
                Holder<MobEffect> effect = pool.get(player.getRandom().nextInt(pool.size()));
                player.addEffect(new MobEffectInstance(effect, MushroomConstants.UNKNOWN_EFFECT_TICKS, 0));
            }
            case POISON -> {
                SREPlayerPoisonComponent poison = SREPlayerPoisonComponent.KEY.get(player);
                int nextTicks = computePoisonTicks(poison.getPoisonTicks(), poison.fakePoison);
                // 上游 writeToSyncNbt 要求 poisoner != null 才会同步中毒 UI。
                UUID effectivePoisoner = applierId != null
                        ? applierId
                        : (poison.poisoner != null ? poison.poisoner : player.getUUID());
                poison.setPoisonTicks(nextTicks, effectivePoisoner);
            }
        }
    }
}
