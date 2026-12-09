package com.fengliang;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 本附属包自有的实体类型注册。
 *
 * <p>只有一项：表演者回放用的可见「模型假人」。
 *
 * <p>为什么不继续直接用上游 {@code ModEntities.PUPPETEER_BODY}：
 * 上游那是提线木偶角色的专用实体，它的渲染器把挥击动画写死成 0、模型也不是
 * {@code PlayerModel}，我们必须另建一个真正走 {@code LivingEntityRenderer} +
 * {@code PlayerModel} 的实体类型，才能让假人拥有原版的走路 / 挥手 / 持物 / 护甲管线。
 *
 * <p>实体类 {@link PerformerPuppetEntity} 仍然继承上游皮套实体，因此上游与本文档中
 * 所有 {@code instanceof PuppeteerBodyEntity} 的兼容判定（头顶伪装名、命中结算、
 * 尸体生成、[皮套] 标签）全部继续成立。
 */
public final class FengLiangEntities {

    /** 实体 id。命名空间沿用模组 id {@code noellesroles}。 */
    public static final ResourceLocation PERFORMER_PUPPET_ID =
            ResourceLocation.fromNamespaceAndPath("noellesroles", "performer_puppet");

    /**
     * 回放皮套实体。
     *
     * <p>尺寸取玩家尺寸（0.6 × 1.8），眼高 1.62，让命中盒 / 视线判定与真人一致。
     * {@code clientTrackingRange(10)} 对应原版实体的常规追踪距离，{@code updateInterval(1)}
     * 让服务端每 tick 都发一次位置包——回放轨迹是按 tick 精确回放的，间隔大于 1 会被
     * 客户端插值抹平，出现「滑行感」。
     */
    public static final EntityType<PerformerPuppetEntity> PERFORMER_PUPPET = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            PERFORMER_PUPPET_ID,
            EntityType.Builder.<PerformerPuppetEntity>of(PerformerPuppetEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSave()
                    .build("performer_puppet"));

    public static final ResourceLocation GROWING_MUSHROOM_ID =
            ResourceLocation.fromNamespaceAndPath("noellesroles", "growing_mushroom");

    /**
     * 养菇人种下的成长中的蘑菇。
     *
     * <p>用实体而不是方块：上游透视白名单只处理实体（{@code SREClient.getCachedInstinctHighlight}），
     * 方块根本进不了那条链路。实体自带 NBT，区块卸载 / 重登不会丢阶段。
     * {@code updateInterval(10)} 足够同步三阶段切换，不必每 tick 发包。
     */
    public static final EntityType<GrowingMushroomEntity> GROWING_MUSHROOM = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            GROWING_MUSHROOM_ID,
            EntityType.Builder.<GrowingMushroomEntity>of(GrowingMushroomEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .noSave()
                    .build("growing_mushroom"));

    public static final ResourceLocation SPORE_BOMB_ID =
            ResourceLocation.fromNamespaceAndPath("noellesroles", "spore_bomb");

    /** 孢子菇：可布置的一次性爆弹（不落盘存档，防止未加载区块跨局残留）。 */
    public static final EntityType<SporeBombEntity> SPORE_BOMB = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            SPORE_BOMB_ID,
            EntityType.Builder.<SporeBombEntity>of(SporeBombEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .noSave()
                    .build("spore_bomb"));

    private FengLiangEntities() {
    }

    /** 由 {@link FengLiangMod#onInitialize()} 调用，必须早于任何皮套生成。 */
    public static void register() {
        // LivingEntity 的属性是懒构造的，缺注册会在 getAttributes() 时直接抛异常，
        // 所以哪怕皮套永远不掉血也必须登记一份。
        FabricDefaultAttributeRegistry.register(PERFORMER_PUPPET,
                LivingEntity.createLivingAttributes()
                        .add(Attributes.MAX_HEALTH, 1024.0D)
                        .add(Attributes.MOVEMENT_SPEED, 0.1D)
                        .add(Attributes.FOLLOW_RANGE, 16.0D));
    }
}
