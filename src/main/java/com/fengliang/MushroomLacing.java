package com.fengliang;

import com.fengliang.network.MushroomHallucinationS2CPayload;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.cca.SREPlayerPoisonComponent;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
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

    /**
     * 未知蘑菇的滤镜池：全 13 个滤镜（2026-12-14 用户口径，重新包含
     * 「玩家隔离 / 时空恍惚 / 时停滤镜」）。
     */
    static final ResourceLocation[] UNKNOWN_FILTER_IDS = {
            noellesroles("fairyland_filter"),
            noellesroles("afterlife_filter"),
            noellesroles("dreamcore_filter"),
            noellesroles("backrooms_filter"),
            noellesroles("player_isolation"),
            noellesroles("eerie_domain"),
            noellesroles("vision_fog"),
            noellesroles("two_dimensional_camera"),
            noellesroles("two_dimensional_camera_distance"),
            noellesroles("hakoniwa_vision"),
            noellesroles("pointer"),
            noellesroles("time_rewind_daze"),
            noellesroles("time_stop_filter")
    };

    /** 未知蘑菇的语音池：16 个语音效果；「盘丝」是原版 {@code weaving}，单独作为第 17 个候选。 */
    static final ResourceLocation[] UNKNOWN_VOICE_IDS = {
            noellesroles("heavy_metal_voice"),
            noellesroles("voice_range_boost"),
            noellesroles("voice_echo"),
            noellesroles("voice_silence"),
            noellesroles("voice_beep"),
            noellesroles("voice_robot"),
            noellesroles("voice_helmet"),
            noellesroles("voice_underwater"),
            noellesroles("voice_reverb"),
            noellesroles("voice_synth"),
            noellesroles("voice_distortion"),
            noellesroles("voice_chorus"),
            noellesroles("voice_tremolo"),
            noellesroles("voice_stutter"),
            noellesroles("voice_reverse"),
            noellesroles("voice_helium")
    };

    /** 注册表解析结果懒缓存（效果注册在 mod 初始化时已完成，之后不再变化）。 */
    private static volatile List<Holder<MobEffect>> FILTER_CACHE;
    private static volatile List<Holder<MobEffect>> VOICE_CACHE;

    private MushroomLacing() {
    }

    private static ResourceLocation noellesroles(String path) {
        return ResourceLocation.fromNamespaceAndPath("noellesroles", path);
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

    /**
     * 未知蘑菇（2026-12-14 用户口径）：随机 1 个滤镜 + 随机 1 个语音（含原版盘丝），各 10 秒；
     * 心情类型为 REAL 的角色扣 10 点 san；动作栏提示「你好像中幻觉了，但是不致命……」。
     */
    private static void applyUnknown(ServerPlayer player) {
        Holder<MobEffect> filter = pickRandom(player, filters());
        if (filter != null) {
            player.addEffect(new MobEffectInstance(filter, MushroomConstants.UNKNOWN_EFFECT_TICKS, 0));
        }
        Holder<MobEffect> voice = pickVoice(player);
        if (voice != null) {
            player.addEffect(new MobEffectInstance(voice, MushroomConstants.UNKNOWN_EFFECT_TICKS, 0));
        }
        // 2C：只有心情类型为 REAL 的角色才扣 san。
        SRERole role = MushroomConstants.roleOf(player);
        if (role != null && role.getMoodType() == SRERole.MoodType.REAL) {
            SREPlayerMoodComponent mood = SREPlayerMoodComponent.KEY.getNullable(player);
            if (mood != null) {
                mood.addMood(-MushroomConstants.UNKNOWN_SAN_DRAIN);
            }
        }
        player.displayClientMessage(
                Component.translatable("message.fengliang.mushroom.unknown_poisoned"), true);
    }

    /** 语音池：16 个语音效果 + 原版「盘丝（weaving）」各占一个坑位。 */
    private static @Nullable Holder<MobEffect> pickVoice(ServerPlayer player) {
        List<Holder<MobEffect>> pool = voices();
        int index = player.getRandom().nextInt(pool.size() + 1);
        return index >= pool.size() ? MobEffects.WEAVING : pool.get(index);
    }

    private static @Nullable Holder<MobEffect> pickRandom(ServerPlayer player, List<Holder<MobEffect>> pool) {
        return pool.isEmpty() ? null : pool.get(player.getRandom().nextInt(pool.size()));
    }

    private static List<Holder<MobEffect>> filters() {
        List<Holder<MobEffect>> cached = FILTER_CACHE;
        if (cached != null) {
            return cached;
        }
        List<Holder<MobEffect>> resolved = resolveEffects(UNKNOWN_FILTER_IDS);
        FILTER_CACHE = resolved;
        return resolved;
    }

    private static List<Holder<MobEffect>> voices() {
        List<Holder<MobEffect>> cached = VOICE_CACHE;
        if (cached != null) {
            return cached;
        }
        List<Holder<MobEffect>> resolved = resolveEffects(UNKNOWN_VOICE_IDS);
        VOICE_CACHE = resolved;
        return resolved;
    }

    /** 按 id 从注册表解析；上游换基线时缺哪个就跳过哪个，不会 NPE。 */
    private static List<Holder<MobEffect>> resolveEffects(ResourceLocation[] ids) {
        List<Holder<MobEffect>> present = new ArrayList<>(ids.length);
        for (ResourceLocation id : ids) {
            BuiltInRegistries.MOB_EFFECT.getHolder(id).ifPresent(present::add);
        }
        return List.copyOf(present);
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
            case UNKNOWN -> applyUnknown(player);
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
