package dev.fieldlens.weapon;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import net.minecraft.resources.ResourceLocation;

public final class TaczImpactLoad {
    private TaczImpactLoad() {
    }

    static BulletData bullet(String gun) {
        if (gun != null && !gun.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(gun);
            if (id == null) {
                return null;
            } else {
                CommonGunIndex index = (CommonGunIndex)TimelessAPI.getCommonGunIndex(id).orElse(null);
                return index == null ? null : index.getGunData().getBulletData();
            }
        } else {
            return null;
        }
    }

    static int projectiles(BulletData bullet) {
        return bullet == null ? 1 : Math.max(1, Math.min(128, bullet.getBulletAmount()));
    }

    static double footprint(BulletData bullet, int projectiles, boolean pellet) {
        if (bullet == null) {
            return 1.0;
        } else {
            double damage = bullet.getDamageAmount();
            if (Double.isFinite(damage) && !(damage <= 0.0)) {
                if (pellet) {
                    damage /= projectiles;
                }

                double speed = bullet.getSpeed();
                return Math.min(
                    1.8,
                    ImpactAppearance.loadResponse(damage, pellet)
                        * (Double.isFinite(speed) && speed > 0.0 ? ImpactAppearance.speedResponse(speed, pellet) : 1.0)
                );
            } else {
                return 1.0;
            }
        }
    }
}
