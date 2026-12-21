package com.fengliang.client;

import com.habitrain.core.api.role.v3.RoleClientBehaviorBootstrap;
import com.habitrain.core.api.role.v3.client.RoleClientBindings;

/** Installs the role HUDs, key handlers and replay policy only on physical clients. */
public final class NunClientProvider implements RoleClientBehaviorBootstrap {

    @Override
    public void register(RoleClientBindings registrar) {
        io.wifi.starrailexpress.api.role.RoleVoiceService.enableSpatialReplay();
        FengLiangClient.registerRoleHooks();
    }
}
