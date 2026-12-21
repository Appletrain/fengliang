package com.fengliang;

import com.habitrain.core.api.role.v3.RoleBehaviorBootstrap;
import com.habitrain.core.api.role.v3.RoleBindings;
import com.habitrain.core.api.role.v3.RoleKey;
import com.habitrain.core.api.role.v3.definition.RoleAlias;
import io.wifi.starrailexpress.api.role.RoleRuntime;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 唯一 provider 入口：把修女、King、冰淇莉、棉花管理员、静默猎手、更好的 Dream、
 * 棉花搬运工、表演者、胆小鬼、清洁工、旱冰运动员、养菇人十二个角色统一注册。
 *
 * <p>每个角色模块只负责自己的 RoleDefinition/hooks/state；
 * 这里保持一个 provider 事务、一个 provider ID、一个客户端握手。
 */
public final class FengLiangProvider implements RoleBehaviorBootstrap {

    @Override
    public boolean requiresClient() {
        // 服务器要求硬校验：客户端必须安装本附属 mod。
        // 两个角色都没有自定义 HUD/界面，只用于握手与语言显示。
        return true;
    }

    @Override
    public void register(io.wifi.starrailexpress.api.registry.RoleBootstrap.Context context) {
        RoleBehaviorBootstrap.super.register(context);
        context.registerAcceptedUse(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                FengLiangMod.MOD_ID, "performer_record"), player -> PerformerServerHooks.getRecordingComponent(player) != null,
                (player, hand, snapshot, hit) -> {
                    if (hit == null) PerformerServerHooks.recordUse(player, hand, snapshot);
                    else PerformerServerHooks.recordUseBlock(player, hand, snapshot, hit);
                });
    }

    @Override
    public void register(RoleBindings registrar) {
        NunProvider.register(registrar);
        KingProvider.register(registrar);
        IceCreamLiProvider.register(registrar);
        CottonAdminProvider.register(registrar);
        SilentHunterProvider.register(registrar);
        BetterDreamProvider.register(registrar);
        CottonCarrierProvider.register(registrar);
        PerformerProvider.register(registrar);
        CowardProvider.register(registrar);
        CleanerProvider.register(registrar);
        RollerSkaterProvider.register(registrar);
        MushroomGrowerProvider.register(registrar);

        // 与上游刷新配置共用同一份旧 ID 清单，保留历史战绩和命令查找。
        var metadata = FabricLoader.getInstance().getModContainer(FengLiangMod.MOD_ID).orElseThrow().getMetadata();
        var aliases = metadata.getCustomValue("starrailexpress:legacy_spawn_ids").getAsObject();
        for (var legacyId : aliases.get("roles").getAsArray()) {
            RoleKey from = RoleKey.parse(legacyId.getAsString());
            registrar.alias(RoleAlias.of(from, RoleKey.of(FengLiangMod.MOD_ID, from.path())));
        }
    }

    @Override public void onCommitted() {
        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                RoleRuntime.repairSpawnBounds(FengLiangMod.MOD_ID, true));
        RoleRules.register();
        BetterDreamGearTracker.register();
        PerformerPlaybackManager.register();
        FengLiangRoleTicker.register();
        io.wifi.starrailexpress.rules.DropRules.canDrop.add(FengLiangMod::canNunDropWreath);
        io.wifi.starrailexpress.contract.combat.WindChargeHooks.EVENT.register(new WindChargeEffects());
        io.wifi.starrailexpress.api.registry.RoleActionContext.addTemporaryCooldownModifier(
                CowardGunCooldown.ALL_GUNS, CowardConstants.SEDATIVE_GUN_COOLDOWN_FACTOR,
                CowardGunCooldown::sedativeActive);
    }
}
