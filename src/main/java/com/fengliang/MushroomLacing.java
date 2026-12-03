package com.fengliang;

import com.fengliang.network.MushroomHallucinationS2CPayload;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.cca.SREPlayerPoisonComponent;
import io.wifi.starrailexpress.content.block_entity.PlateTrayBlockEntity;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
 * 蘑菇「混入食物 / 饮料」的通用链路。
 *
 * <p>与镇静试剂（{@link SedativePlacer}）同范式：整盘打一个标记，第一个从托盘拿取的人
 * 拿到带标记的一份，托盘标记随即清空 —— 「整盘只生效一次」。
 *
 * <p>与镇静剂不同的是这里要区分四种效果，所以标记里存 {@link Kind} 名称；
 * 毒蘑菇额外存失效刻度（下药 2 分钟未被吃就作废）。
 */
public final class MushroomLacing {

    /** 能混进食物/饮料的三种蘑菇。孢子菇是投掷物，不参与下药。 */
    public enum Kind {
        /** 见手青：立刻 -25 san（仅 REAL 角色生效）+ 强制幻觉。 */
        BLUE_BOLETE,
        /** 未知蘑菇：随机药水效果。 */
        UNKNOWN,
        /** 毒蘑菇：40 秒后毒发身亡。 */
        POISON
    }

    private static final String NBT_KIND = "fengliang_mushroom_kind";
    private static final String NBT_APPLIER = "fengliang_mushroom_by";
    private static final String NBT_EXPIRE = "fengliang_mushroom_expire";

    /**
     * 未知蘑菇的随机药水池（用户 2026-12-02 选定）：
     * <b>正向 4 种、负面 4 种，正向概率 30%、负面 70%</b>，全部 1 级。
     */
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

    // ------------------------------------------------------------------ 托盘

    /**
     * 托盘是否还能被混入蘑菇（已混过、或上游已下毒/上护盾时不可叠加）。
     *
     * <p>毒蘑菇的 2 分钟失效在这里生效：下药超过 2 分钟后托盘恢复「可再次下药」。
     */
    public static boolean canLace(PlateTrayBlockEntity tray, long gameTime) {
        if (!(tray instanceof MushroomTrayAccess access)) {
            return false;
        }
        String kind = access.fengliang$getMushroomKind();
        if (kind != null) {
            long expire = access.fengliang$getMushroomExpire();
            if (expire <= 0L || gameTime <= expire) {
                return false;
            }
            // 已过期：清掉残留标记，允许重新下药。
            access.fengliang$setMushroomLace(null, null, 0L);
        }
        return tray.getPoisoner() == null && tray.getArmorer() == null;
    }

    /** 把蘑菇混进整盘；毒蘑菇同时写入 2 分钟失效刻度。 */
    public static void laceTray(Level level, PlateTrayBlockEntity tray, Kind kind, ServerPlayer applier) {
        if (!(tray instanceof MushroomTrayAccess access)) {
            return;
        }
        long expire = kind == Kind.POISON ? level.getGameTime() + MushroomConstants.POISON_LACE_SHELF_LIFE : 0L;
        access.fengliang$setMushroomLace(kind.name(), applier.getUUID().toString(), expire);
        tray.setChanged();
        level.sendBlockUpdated(tray.getBlockPos(), tray.getBlockState(), tray.getBlockState(), 3);
    }

    /** 取食时把标记写到刚拿到手的那一份上。 */
    public static void laceStack(ItemStack stack, String kind, String applier, long expire) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(NBT_KIND, kind);
            tag.putString(NBT_APPLIER, applier);
            tag.putLong(NBT_EXPIRE, expire);
        });
    }

    /** @return 这份食物被混入的蘑菇种类；没有返回 null。 */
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

    /** 毒蘑菇是否已失效（下药超过 2 分钟）。 */
    public static boolean isExpired(ItemStack stack, long gameTime) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return false;
        }
        long expire = data.copyTag().getLong(NBT_EXPIRE);
        return expire > 0 && gameTime > expire;
    }

    public static void clearLace(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(NBT_KIND);
            tag.remove(NBT_APPLIER);
            tag.remove(NBT_EXPIRE);
        });
    }

    /** 取这份食物的下药者 UUID（毒蘑菇死亡归因用）；没有或格式非法返回 null。 */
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

    // ------------------------------------------------------------------ 结算

    /**
     * 吃下 / 喝下被混入蘑菇的食物时结算。
     *
     * @param applierId 下药者 UUID；毒蘑菇需要一个「凶手」用于死亡归因，可能为 null。
     */
    public static void apply(ServerPlayer player, Kind kind, @Nullable UUID applierId) {
        switch (kind) {
            case BLUE_BOLETE -> {
                // mood 是 0..1 的浮点，25 点 = 0.25；上游 setMood/addMood 对非 REAL 角色
                // 会把 mood 强制回满（杀手/中立 san 不降），这是上游既定口径，不另做绕过。
                SREPlayerMoodComponent.KEY.get(player).addMood(-MushroomConstants.BLUE_BOLETE_SAN_DRAIN);
                // 用户 2026-12-02 更正：幻觉改成上游「低 san 时的皮肤闪烁与物品闪烁」，
                // 由客户端把 isLowerThanMid() 短路成 true 实现 —— 哪怕 san 是满的也会闪。
                ServerPlayNetworking.send(player,
                        new MushroomHallucinationS2CPayload(MushroomConstants.HALLUCINATION_TICKS));
            }
            case UNKNOWN -> {
                // 正向 30% / 负面 70%，组内等概率，全部 1 级（用户 2026-12-02 口径）。
                List<Holder<MobEffect>> pool = player.getRandom().nextFloat() < 0.30F
                        ? UNKNOWN_POSITIVE : UNKNOWN_NEGATIVE;
                Holder<MobEffect> effect = pool.get(player.getRandom().nextInt(pool.size()));
                player.addEffect(new MobEffectInstance(effect, MushroomConstants.UNKNOWN_EFFECT_TICKS, 0));
            }
            case POISON -> SREPlayerPoisonComponent.KEY.get(player)
                    .setPoisonTicks(MushroomConstants.POISON_TICKS, applierId);
        }
    }
}
