package com.fengliang;

import io.wifi.starrailexpress.contract.combat.WindChargeHooks;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class WindChargeEffects implements WindChargeHooks {
    @Override public void begin() { WindChargeExplosionFlag.push(); }
    @Override public void end() { WindChargeExplosionFlag.pop(); }

    @Override public void afterExplosion(Explosion self) {
        var source = self.getDirectSourceEntity();
        if (source == null) return;
        double radius = self.radius();
        if (radius <= 0.0D) {
            return;
        }
        Vec3 center = self.center();
        AABB area = new AABB(center, center).inflate(radius + 0.5D);

        for (ItemEntity item : source.level().getEntitiesOfClass(ItemEntity.class, area)) {
            if (item.isRemoved()
                    || item.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D) {
                continue;
            }

            double distance = Math.sqrt(item.distanceToSqr(center));
            if (distance > radius) {
                continue;
            }

            float seen = Explosion.getSeenPercent(center, item);
            if (seen <= 0.0F) {
                continue;
            }

            double strength = Math.max(0.0D, 1.0D - distance / radius) * seen;
            if (strength <= 0.0D) {
                continue;
            }

            double angle = item.getRandom().nextDouble() * Math.PI * 2.0D;
            item.push(Math.cos(angle) * strength, 0.1D, Math.sin(angle) * strength);
        }
    }
}
