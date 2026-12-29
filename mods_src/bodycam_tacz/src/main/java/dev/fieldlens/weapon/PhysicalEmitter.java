package dev.fieldlens.weapon;

import org.joml.Vector3f;

public final class PhysicalEmitter {
    public static PhysicalEmitter.Ray solve(Vector3f presented, Vector3f forward, float convergence) {
        Vector3f origin = new Vector3f(presented);
        if (origin.lengthSquared() > 0.36F) {
            origin.normalize(0.6F);
        }

        Vector3f target = new Vector3f(forward).normalize().mul(Math.max(2.0F, Math.min(96.0F, convergence))).add(presented);
        return new PhysicalEmitter.Ray(origin, target.sub(origin).normalize());
    }

    public record Ray(Vector3f origin, Vector3f forward) {
    }
}
