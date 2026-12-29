package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PortWeaponMount {
    private PortWeaponMount() {
    }

    public static double reach(WeaponHandlingProfile type) {
        return type.reach * (type == WeaponHandlingProfile.LAUNCHER ? 0.72 : 1.0);
    }

    public static Vector3f offset(WeaponHandlingProfile type, float handed) {
        ExperimentalConfig c = ExperimentalAim.config;
        Vector3f offset = ViewmodelPlacement.offset(c.weaponPositionX, c.weaponPositionY, c.weaponPositionZ, handed);
        if (type == WeaponHandlingProfile.PISTOL) {
            offset.x += 0.1F * handed;
        }

        return offset;
    }

    public static Vector3f offset(WeaponHandlingProfile type, float handed, double screenY) {
        return offset(type, handed);
    }

    public static float presentationDepth(Matrix4f root, Matrix4f muzzle, Vector3f grip) {
        return ShoulderMount.targetDepth(root, muzzle, grip, 64.0F);
    }

    public static Matrix4f viewmodel(Matrix4f physical, Matrix4f hand, Matrix4f world, float handed, WeaponHandlingProfile type) {
        return viewmodel(physical, hand, world, handed, type, 1.0F);
    }

    public static Matrix4f viewmodel(Matrix4f physical, Matrix4f hand, Matrix4f world, float handed, WeaponHandlingProfile type, float steeringWeight) {
        return ViewmodelPlacement.rotate(physical, hand, world, handed, steeringWeight);
    }

    public static Matrix4f solve(
        Matrix4f root,
        Matrix4f muzzleLocal,
        Vector3f gripLocal,
        Matrix4f projection,
        double x,
        double y,
        float handed,
        float frameWeight,
        float actionWeight,
        float depth,
        WeaponHandlingProfile type,
        Vector3f extra,
        float sprint
    ) {
        frameWeight = Math.max(0.0F, Math.min(1.0F, frameWeight));
        if (frameWeight == 0.0F) {
            return new Matrix4f(root);
        } else {
            Vector3f delta = offset(type, handed).add(extra.x * handed, extra.y, extra.z).mul(frameWeight);
            Matrix4f muzzle = new Matrix4f(root).mul(muzzleLocal);
            Vector3f origin = muzzle.getTranslation(new Vector3f());
            Vector3f axis = muzzle.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
            if (origin.isFinite() && axis.isFinite() && !(axis.lengthSquared() < 1.0E-8) && delta.isFinite()) {
                axis.normalize();
                Vector3f grip = gripLocal == null ? root.getTranslation(new Vector3f()) : root.transformPosition(new Vector3f(gripLocal));
                Vector3f pivot = new Vector3f(grip).add(delta);
                Vector3f target = WeaponSpace.unprojectRay(x, y, presentationDepth(root, muzzleLocal, gripLocal), projection);
                Quaternionf turn = WeaponSpace.align(new Vector3f(origin).add(delta), axis, target, pivot)
                    .getUnnormalizedRotation(new Quaternionf())
                    .normalize();
                sprint = Math.max(0.0F, Math.min(1.0F, sprint));
                float follow = type == WeaponHandlingProfile.LAUNCHER
                    ? 0.0F
                    : frameWeight * Math.max(0.0F, Math.min(1.0F, actionWeight)) * (1.0F - sprint * sprint * (3.0F - 2.0F * sprint));
                turn = new Quaternionf().slerp(turn, follow);
                return new Matrix4f().translation(pivot).rotate(turn).translate(-pivot.x, -pivot.y, -pivot.z).mul(new Matrix4f().translation(delta)).mul(root);
            } else {
                return new Matrix4f(root);
            }
        }
    }
}
