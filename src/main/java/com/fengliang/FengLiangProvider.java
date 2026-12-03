package com.fengliang;

import com.habitrain.core.api.role.v2.RoleExtensionEntrypoint;
import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;

/**
 * 唯一 provider 入口：把修女、King、冰淇莉、棉花管理员、静默猎手、更好的 Dream、
 * 棉花搬运工、表演者、胆小鬼、清洁工、旱冰运动员、养菇人十二个角色模块装订进同一本书。
 *
 * <p>每个角色模块只负责自己的 RoleDefinition/hooks/state；
 * 这里保持一个 provider 事务、一个 provider ID、一个客户端握手。
 */
public final class FengLiangProvider implements RoleExtensionEntrypoint {

    @Override
    public boolean requiresClient() {
        // 服务器要求硬校验：客户端必须安装本附属 mod。
        // 两个角色都没有自定义 HUD/界面，只用于握手与语言显示。
        return true;
    }

    @Override
    public void register(RoleExtensionRegistrar registrar) {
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
    }
}
