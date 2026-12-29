package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class NativePoseAim {
    public static final float TARGET_DEPTH = 64.0F;

    private NativePoseAim() {
    }

    public static Matrix4f solve(Matrix4f root, Matrix4f muzzle, Matrix4f projection, double x, double y, float frameWeight, float actionWeight, float sprint) {
        float weight = Math.max(0.0F, Math.min(1.0F, frameWeight)) * Math.max(0.0F, Math.min(1.0F, actionWeight));
        sprint = Math.max(0.0F, Math.min(1.0F, sprint));
        weight *= 1.0F - sprint * sprint * (3.0F - 2.0F * sprint);
        if (weight != 0.0F && Double.isFinite(x + y)) {
            Matrix4f bone = new Matrix4f(root).mul(muzzle);
            Vector3f origin = bone.getTranslation(new Vector3f());
            Vector3f axis = bone.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
            if (origin.isFinite() && axis.isFinite() && !(axis.lengthSquared() < 1.0E-10)) {
                Vector3f target = WeaponSpace.unprojectRay(x, y, Math.max(64.0F, -origin.z + 16.0F), projection);
                Vector3f desired = target.sub(origin);
                if (desired.isFinite() && !(desired.lengthSquared() < 1.0E-10)) {
                    Quaternionf turn = new Quaternionf().rotationTo(axis.normalize(), desired.normalize());
                    turn = new Quaternionf().slerp(turn, weight);
                    return new Matrix4f().translation(origin).rotate(turn).translate(-origin.x, -origin.y, -origin.z).mul(root);
                } else {
                    return new Matrix4f(root);
                }
            } else {
                return new Matrix4f(root);
            }
        } else {
            return new Matrix4f(root);
        }
    }
}
