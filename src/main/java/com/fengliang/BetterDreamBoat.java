package com.fengliang;

import com.fengliang.mixin.DreamPlayerBoatAccessor;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.game.roles.killer.dream.DreamPlayerComponent;
import org.agmas.noellesroles.init.ModItems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * 「更好的 Dream」专属的放船通道。
 *
 * <p>上游 {@code DreamBoatItem#useOn} 把放置交给 {@code DreamPlayerComponent#placeBoat}，
 * 而后者第一行就是 {@code if (!isActiveDream()) return false;}——只认 {@code noellesroles:dream}。
 * 更好的 Dream 走这条路会拿到 {@code InteractionResult.FAIL}，玩家侧表现为「右键毫无反应、没有船、也没提示」。
 *
 * <p>这里提供两条路径，先走上游、失败再兜底：
 * <ol>
 * <li>直接调用 {@code placeBoat}：一旦上游放行（含 {@code DreamBetterDreamMixin} 生效的情况），
 * 行为与上游完全一致，不多写一行逻辑；</li>
 * <li>兜底：自行按上游同样的参数放船（同标签 {@value #TAG}、同船型、同音效），
 * 再把 {@code boatUuid} / {@code boatEndTick} 交回 {@code DreamPlayerComponent}，
 * 让上游的 {@code tickBoat} 继续负责「10 秒后消失 + 半径内强制上船 + 乘客 MOVE_BANED」，
 * 不复制任何 tick 逻辑。</li>
 * </ol>
 */
public final class BetterDreamBoat {

    /** 与上游一致的标签：上游每次放船都会先清掉全场带这个标签的船。 */
    private static final String TAG = "sre.dream";
    private static final int DEFAULT_DURATION_SECONDS = 10;
    private static final int DEFAULT_COOLDOWN_SECONDS = 60;
    private static final Logger LOGGER = LoggerFactory.getLogger("fengliang-better-dream-boat");

    private BetterDreamBoat() {
    }

    /**
     * 处理更好的 Dream 右键 dream_boat。只处理服务端；客户端仍由上游逻辑返回 SUCCESS（保留挥手动画）。
     */
    public static InteractionResult useOn(ServerPlayer player, UseOnContext context) {
        ItemStack held = context.getItemInHand();
        if (!held.is(ModItems.DREAM_BOAT)
                || player.isSpectator()
                || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return InteractionResult.PASS;
        }

        BlockPos placePos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 pos = Vec3.atCenterOf(placePos);
        DreamPlayerComponent component = DreamPlayerComponent.KEY.get(player);

        // 路径 1：上游原逻辑（角色判定通过时与上游一字不差）。
        try {
            if (component.placeBoat(player, pos)) {
                applyCooldown(player);
                return InteractionResult.SUCCESS;
            }
        } catch (Throwable t) {
            LOGGER.warn("更好的 Dream 走上游 placeBoat 抛错，改用兜底放船", t);
        }

        // 路径 2：兜底放船，再把生命周期交回上游 tickBoat。
        Boat boat = spawnBoat(player, pos);
        if (boat == null) {
            LOGGER.info("更好的 Dream {} 放船失败：位置 {} 无法生成实体", player.getGameProfile().getName(), placePos);
            player.displayClientMessage(Component
                    .translatable("message.fengliang.better_dream.boat_blocked")
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        LOGGER.info("更好的 Dream {} 的上游 isActiveDream 判定未放行，走兜底通道放船：{}",
                player.getGameProfile().getName(), placePos);
        DreamPlayerBoatAccessor accessor = (DreamPlayerBoatAccessor) (Object) component;
        accessor.fengliang$setBoatUuid(boat.getUUID());
        accessor.fengliang$setBoatEndTick(player.serverLevel().getGameTime()
                + (long) configDurationSeconds() * 20L);
        accessor.fengliang$setBoatRideCount(0);
        applyCooldown(player);
        return InteractionResult.SUCCESS;
    }

    private static Boat spawnBoat(ServerPlayer player, Vec3 pos) {
        ServerLevel level = player.serverLevel();

        // 与上游一致：先清掉场上已有的 dream 船（快照后再删，避免并发修改）。
        List<Boat> stale = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Boat boat && boat.getTags().contains(TAG)) {
                stale.add(boat);
            }
        }
        for (Boat boat : stale) {
            if (!boat.isRemoved()) {
                boat.discard();
            }
        }

        Boat boat = new Boat(EntityType.BOAT, level);
        boat.setVariant(Boat.Type.OAK);
        boat.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
        boat.addTag(TAG);
        if (!level.addFreshEntity(boat)) {
            return null;
        }
        level.playSound(null, boat.blockPosition(),
                SoundEvents.BOAT_PADDLE_LAND, SoundSource.PLAYERS, 1.0F, 0.8F);
        return boat;
    }

    private static void applyCooldown(ServerPlayer player) {
        player.getCooldowns().addCooldown(ModItems.DREAM_BOAT,
                Math.max(20, configCooldownSeconds() * 20));
    }

    private static int configDurationSeconds() {
        return configInt("dreamBoatDurationSeconds", DEFAULT_DURATION_SECONDS);
    }

    private static int configCooldownSeconds() {
        return configInt("dreamBoatCooldownSeconds", DEFAULT_COOLDOWN_SECONDS);
    }

    /**
     * 反射读上游配置 {@code NoellesRolesConfig}。
     *
     * <p>不能直接引用：{@code NoellesRolesConfig.HANDLER} 的返回类型受
     * {@code me.shedaniel.autoconfig.ConfigData} 约束，而该库只由服务端在运行时提供，
     * 不在本工程编译期 classpath 上（直接引用会编译失败）。读不到就退回上游默认值。
     */
    private static int configInt(String field, int fallback) {
        try {
            Object handler = Class.forName("org.agmas.noellesroles.config.NoellesRolesConfig")
                    .getField("HANDLER")
                    .get(null);
            Object config = handler.getClass().getMethod("instance").invoke(handler);
            Object value = config.getClass().getField(field).get(config);
            return value instanceof Number number ? number.intValue() : fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }
}
