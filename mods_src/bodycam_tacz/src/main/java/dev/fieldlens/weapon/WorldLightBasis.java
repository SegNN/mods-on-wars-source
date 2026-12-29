package dev.fieldlens.weapon;

import org.joml.Matrix3f;
import org.joml.Quaternionfc;

public final class WorldLightBasis {
    private WorldLightBasis() {
    }

    public static Matrix3f viewToWorld(Quaternionfc camera) {
        return new Matrix3f().set(camera).rotateY((float) Math.PI);
    }
}
