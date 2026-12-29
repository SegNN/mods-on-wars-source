package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public final class ViewmodelPlacement {
    private ViewmodelPlacement() {
    }

    public static Vector3f offset(double horizontal, double vertical, double depth, float handed) {
        return new Vector3f(
            (float)(-0.13 + 0.25 * (safe(horizontal) - 1.0)) * handed,
            (float)(-0.18 + 0.2 * (safe(vertical) - 1.0)),
            (float)(-0.06 + 0.25 * (safe(depth) - 1.0))
        );
    }

    private static double safe(double value) {
        return Double.isFinite(value) ? Math.max(0.0, Math.min(2.0, value)) : 1.0;
    }

    public static Matrix4f rotate(Matrix4f physical, Matrix4f hand, Matrix4f world, float handed) {
        return rotate(physical, hand, world, handed, 1.0F);
    }

    public static Matrix4f rotate(Matrix4f physical, Matrix4f hand, Matrix4f world, float handed, float weight) {
        weight = Float.isFinite(weight) ? Math.max(0.0F, Math.min(1.0F, weight)) : 0.0F;
        if (weight <= 1.0E-5F) {
            return new Matrix4f();
        } else {
            Vector3f ray = WeaponSpace.viewmodelRay(physical, hand, world);
            if (ray.isFinite() && !(ray.lengthSquared() < 1.0E-8)) {
                Quaternionf target = new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), ray.normalize());
                Quaternionf turn = new Quaternionf().slerp(target, weight).normalize();
                Vector3f pivot = new Vector3f(0.28F * handed, -0.38F, -0.48F);
                return new Matrix4f()
                    .translation(physical.m30(), physical.m31(), physical.m32())
                    .translate(pivot)
                    .rotate(turn)
                    .translate(-pivot.x, -pivot.y, -pivot.z);
            } else {
                return new Matrix4f();
            }
        }
    }

    public static float clearance(float x0, float y0, float z0, float x1, float y1, float z1) {
        float dx = Math.max(0.0F, Math.max(x0, -x1));
        float dy = Math.max(0.0F, Math.max(y0, -y1));
        float influence = fade(dx) * fade(dy);
        float penetration = Math.max(0.0F, z1 + 0.065F);
        return Math.min(0.22F, penetration * penetration / (penetration + 0.012F)) * influence;
    }

    private static float fade(float distance) {
        float t = Math.max(0.0F, Math.min(1.0F, 1.0F - distance / 0.12F));
        return t * t * (3.0F - 2.0F * t);
    }

    public static Quaternionf swing(float cameraYaw, float cameraPitch, float aimYaw, float aimPitch) {
        return swing(WeaponSpace.rotation(cameraYaw, cameraPitch), aimYaw, aimPitch);
    }

    public static Quaternionf swing(Quaternionfc camera, float aimYaw, float aimPitch) {
        Quaternionf relative = new Quaternionf(camera).conjugate().mul(WeaponSpace.rotation(aimYaw, aimPitch));
        Vector3f ray = relative.transform(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
        return new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), ray);
    }
}
