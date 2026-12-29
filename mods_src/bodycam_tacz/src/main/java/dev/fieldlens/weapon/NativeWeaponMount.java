package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class NativeWeaponMount {
    private NativeWeaponMount() {
    }

    public static Vector3f offset(WeaponHandlingProfile type, float handed) {
        Vector3f v = switch (type) {
            case RIFLE -> new Vector3f(-0.1F, -0.025F, 0.015F);
            case PISTOL -> new Vector3f(-0.1F, -0.045F, -0.02F);
            case DMR -> new Vector3f(-0.09F, -0.02F, 0.01F);
            case SNIPER -> new Vector3f(-0.07F, -0.015F, 0.0F);
            case LAUNCHER -> new Vector3f(-0.08F, 0.005F, -0.025F);
            case COMPACT -> new Vector3f(-0.065F, -0.04F, 0.0F);
            case SHOTGUN, MACHINE_GUN -> new Vector3f(-0.065F, -0.02F, 0.0F);
        };
        v.x *= handed;
        return v;
    }

    public static Vector3f offset(WeaponHandlingProfile type, float handed, double screenY) {
        return offset(type, handed);
    }

    public static Matrix4f solve(
        Matrix4f root,
        Matrix4f muzzleLocal,
        Vector3f gripLocal,
        Matrix4f projection,
        double screenX,
        double screenY,
        float handed,
        float weight,
        float depth,
        WeaponHandlingProfile type,
        Vector3f extra
    ) {
        return solve(root, muzzleLocal, gripLocal, projection, screenX, screenY, handed, weight, depth, type, extra, 0.0F);
    }

    public static Matrix4f solve(
        Matrix4f root,
        Matrix4f muzzleLocal,
        Vector3f gripLocal,
        Matrix4f projection,
        double screenX,
        double screenY,
        float handed,
        float weight,
        float depth,
        WeaponHandlingProfile type,
        Vector3f extra,
        float sprint
    ) {
        if (weight <= 0.0F) {
            return new Matrix4f(root);
        } else {
            Vector3f delta = offset(type, handed, screenY).add(extra.x * handed, extra.y, extra.z);
            Matrix4f muzzleMatrix = new Matrix4f(root).mul(muzzleLocal);
            Vector3f origin = muzzleMatrix.getTranslation(new Vector3f());
            Vector3f axis = muzzleMatrix.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
            if (origin.isFinite() && axis.isFinite() && !(axis.lengthSquared() < 1.0E-8) && delta.isFinite()) {
                axis.normalize();
                Vector3f nativeGrip = gripLocal == null ? root.getTranslation(new Vector3f()) : root.transformPosition(new Vector3f(gripLocal));
                delta.mul(Math.max(0.0F, Math.min(1.0F, weight)));
                Vector3f pivot = new Vector3f(nativeGrip).add(delta);
                Vector3f target = WeaponSpace.unprojectRay(screenX, screenY, ShoulderMount.targetDepth(root, muzzleLocal, gripLocal, depth), projection);
                Quaternionf turn = WeaponSpace.align(new Vector3f(origin).add(delta), axis, target, pivot)
                    .getUnnormalizedRotation(new Quaternionf())
                    .normalize();
                sprint = Math.max(0.0F, Math.min(1.0F, sprint));
                float aimWeight = (type == WeaponHandlingProfile.LAUNCHER ? 0.0F : weight) * (1.0F - sprint * sprint * (3.0F - 2.0F * sprint));
                turn = new Quaternionf().slerp(turn, Math.max(0.0F, Math.min(1.0F, aimWeight)));
                return new Matrix4f().translation(pivot).rotate(turn).translate(-pivot.x, -pivot.y, -pivot.z).mul(new Matrix4f().translation(delta)).mul(root);
            } else {
                return new Matrix4f(root);
            }
        }
    }
}
