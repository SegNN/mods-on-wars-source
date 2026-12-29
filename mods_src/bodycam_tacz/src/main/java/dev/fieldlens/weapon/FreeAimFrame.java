package dev.fieldlens.weapon;

import org.joml.Quaternionf;

public final class FreeAimFrame {
    private FreeAimFrame() {
    }

    public static Quaternionf rotation(float cameraYaw, float cameraPitch, float aimYaw, float aimPitch) {
        Quaternionf q = WeaponSpace.relative(cameraYaw, cameraPitch, aimYaw, aimPitch);
        float n = (float)Math.hypot(q.z, q.w);
        if (n < 1.0E-6F) {
            return q.normalize();
        } else {
            float x = (q.x * q.w - q.y * q.z) / n;
            float y = (q.y * q.w + q.x * q.z) / n;
            return q.set(x, y, 0.0F, n).normalize();
        }
    }
}
