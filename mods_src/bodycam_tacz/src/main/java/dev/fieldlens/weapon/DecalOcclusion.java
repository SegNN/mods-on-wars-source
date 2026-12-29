package dev.fieldlens.weapon;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DecalOcclusion {
    private DecalOcclusion() {
    }

    public static boolean hidden(AABB wall, AABB bounds, Vec3 camera) {
        if (wall != null && !wall.contains(camera)) {
            for (int i = 0; i < 8; i++) {
                Vec3 corner = new Vec3(
                    (i & 1) == 0 ? bounds.minX : bounds.maxX,
                    (i & 2) == 0 ? bounds.minY : bounds.maxY,
                    (i & 4) == 0 ? bounds.minZ : bounds.maxZ
                );
                if (wall.clip(camera, corner).isEmpty()) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }
}
