package dev.fieldlens;

import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class CameraBasis {
    private CameraBasis() {
    }

    public static void update(Quaternionf q, Vector3f f, Vector3f u, Vector3f l) {
        set(q, f, u, l, -1);
    }

    public static void updateLegacy(Quaternionf q, Vector3f f, Vector3f u, Vector3f l) {
        set(q, f, u, l, 1);
    }

    private static void set(Quaternionf q, Vector3f f, Vector3f u, Vector3f l, int sign) {
        f.set(0.0F, 0.0F, sign).rotate(q);
        u.set(0.0F, 1.0F, 0.0F).rotate(q);
        l.set(sign, 0.0F, 0.0F).rotate(q);
    }
}
