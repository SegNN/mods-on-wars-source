package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class WeaponSpace {
    private WeaponSpace() {
    }

    public static Quaternionf rotation(float yaw, float pitch) {
        float rad = (float) (Math.PI / 180.0);
        return new Quaternionf().rotationYXZ((float) Math.PI - yaw * rad, -pitch * rad, 0.0F);
    }

    public static Quaternionf relative(float cameraYaw, float cameraPitch, float aimYaw, float aimPitch) {
        return rotation(cameraYaw, cameraPitch).conjugate().mul(rotation(aimYaw, aimPitch));
    }

    public static Matrix4f rebase(Matrix4f current, Matrix4f previous, Matrix4f emitter) {
        return new Matrix4f(current).mul(new Matrix4f(previous).invert()).mul(emitter);
    }

    public static Matrix4f align(Vector3f muzzle, Vector3f direction, Vector3f target, Vector3f pivot) {
        Vector3f a = new Vector3f(muzzle).sub(pivot);
        Vector3f b = new Vector3f(target).sub(pivot);
        Vector3f d = new Vector3f(direction).normalize();
        float dot = a.dot(d);
        float discriminant = dot * dot + b.lengthSquared() - a.lengthSquared();
        if (!(discriminant <= 0.0F) && !(b.lengthSquared() < 1.0E-6)) {
            float distance = -dot + (float)Math.sqrt(discriminant);
            if (distance <= 0.0F) {
                return new Matrix4f();
            } else {
                Vector3f source = new Vector3f(d).mul(distance).add(a).normalize();
                Quaternionf q = new Quaternionf().rotationTo(source, b.normalize());
                return new Matrix4f().translation(pivot).rotate(q).translate(-pivot.x, -pivot.y, -pivot.z);
            }
        } else {
            return new Matrix4f();
        }
    }

    public static Vector3f unprojectRay(double x, double y, float depth, Matrix4f projection) {
        if (projection.m01() == 0.0F
            && projection.m10() == 0.0F
            && projection.m03() == 0.0F
            && projection.m13() == 0.0F
            && projection.m30() == 0.0F
            && projection.m31() == 0.0F
            && projection.m33() == 0.0F
            && projection.m23() == -1.0F
            && projection.m00() != 0.0F
            && projection.m11() != 0.0F) {
            float d = Math.max(0.1F, depth);
            return new Vector3f((float)((x + projection.m20()) * d / projection.m00()), (float)((y + projection.m21()) * d / projection.m11()), -d);
        } else {
            Vector4f v = new Vector4f((float)x, (float)y, 0.0F, 1.0F).mul(new Matrix4f(projection).invert());
            return new Vector3f(v.x, v.y, v.z).mul(-Math.max(0.1F, depth) / v.z);
        }
    }

    public static Matrix4f blendRigid(Matrix4f correction, float weight) {
        weight = Math.max(0.0F, Math.min(1.0F, weight));
        Quaternionf rotation = correction.getUnnormalizedRotation(new Quaternionf()).normalize();
        Vector3f position = correction.getTranslation(new Vector3f()).mul(weight);
        return new Matrix4f().translation(position).rotate(new Quaternionf().slerp(rotation, weight));
    }

    public static Matrix4f viewmodel(Matrix4f physical, Matrix4f handProjection, Matrix4f worldProjection) {
        return viewmodel(physical, handProjection, worldProjection, 1.0F);
    }

    public static Matrix4f viewmodel(Matrix4f physical, Matrix4f handProjection, Matrix4f worldProjection, float handedness) {
        Vector3f ray = viewmodelRay(physical, handProjection, worldProjection);
        Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), ray);
        float pivotZ = DownAimPivot.depth(ray.y, -0.55F);
        return new Matrix4f()
            .translation(physical.m30(), physical.m31(), physical.m32())
            .translate(0.45F * handedness, -0.45F, pivotZ)
            .rotate(turn)
            .translate(-0.45F * handedness, 0.45F, -pivotZ);
    }

    public static Vector3f viewmodelRay(Matrix4f physical, Matrix4f handProjection, Matrix4f worldProjection) {
        Vector3f direction = physical.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
        Vector4f screen = new Vector4f(direction, 0.0F).mul(worldProjection);
        return screen.isFinite() && !(Math.abs(screen.w) < 1.0E-6F) && !(Math.abs(handProjection.determinant()) < 1.0E-10F)
            ? unprojectRay(screen.x / screen.w, screen.y / screen.w, 1.0F, handProjection).normalize()
            : direction.normalize();
    }
}
