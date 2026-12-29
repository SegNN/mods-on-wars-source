package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class ScreenWeaponPose {
    private ScreenWeaponPose() {
    }

    private static float convergence(Matrix4f base, Matrix4f muzzle, Vector3f grip, float neutralDepth, float requested) {
        return Math.max(neutralDepth + 0.75F, ShoulderMount.targetDepth(base, muzzle, grip, requested));
    }

    public static float convergence(
        Matrix4f root,
        Matrix4f nativeRoot,
        Matrix4f muzzle,
        Vector3f grip,
        float requested,
        float handed,
        float frameWeight,
        WeaponHandlingProfile type,
        Vector3f extra
    ) {
        if (type == WeaponHandlingProfile.LAUNCHER) {
            return ShoulderMount.targetDepth(root, muzzle, grip, requested);
        } else {
            Vector3f delta = NativeWeaponMount.offset(type, handed).add(extra.x * handed, extra.y, extra.z).mul(Math.max(0.0F, Math.min(1.0F, frameWeight)));
            Matrix4f base = new Matrix4f().translation(delta).mul(root);
            float neutralDepth = -new Matrix4f().translation(delta).mul(nativeRoot).mul(muzzle).m32();
            return convergence(base, muzzle, grip, neutralDepth, requested);
        }
    }

    public static Matrix4f current(
        Matrix4f root,
        Matrix4f nativeRoot,
        Matrix4f muzzle,
        Vector3f grip,
        Matrix4f projection,
        double x,
        double y,
        float handed,
        float frameWeight,
        float actionWeight,
        float depth,
        WeaponHandlingProfile type,
        Vector3f extra,
        float sprint,
        boolean scoped
    ) {
        frameWeight = Math.max(0.0F, Math.min(1.0F, frameWeight));
        if (frameWeight == 0.0F) {
            return new Matrix4f(root);
        } else if (type == WeaponHandlingProfile.LAUNCHER) {
            return PortWeaponMount.solve(root, muzzle, grip, projection, x, y, handed, frameWeight, actionWeight, depth, type, extra, sprint);
        } else {
            Vector3f delta = NativeWeaponMount.offset(type, handed).add(extra.x * handed, extra.y, extra.z).mul(frameWeight);
            Matrix4f base = new Matrix4f().translation(delta).mul(root);
            Vector3f neutral = new Matrix4f().translation(delta).mul(nativeRoot).mul(muzzle).getTranslation(new Vector3f());
            Matrix4f source = new Matrix4f(base).mul(muzzle);
            Vector3f origin = source.getTranslation(new Vector3f());
            Vector3f direction = source.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
            if (neutral.isFinite() && origin.isFinite() && direction.isFinite() && !(neutral.z >= -0.08F)) {
                double gapY = scoped ? 0.27 : (type == WeaponHandlingProfile.PISTOL ? 0.12 : 0.15);
                Vector3f destination = WeaponSpace.unprojectRay(x + 0.055 * handed, y - gapY, -neutral.z, projection);
                float targetDepth = convergence(base, muzzle, grip, -neutral.z, depth);
                Vector3f target = WeaponSpace.unprojectRay(x, y, targetDepth, projection);
                Vector3f axis = target.sub(destination).normalize();
                Matrix4f correction = new Matrix4f()
                    .translation(destination)
                    .rotate(new Quaternionf().rotationTo(direction, axis))
                    .translate(-origin.x, -origin.y, -origin.z);
                sprint = Math.max(0.0F, Math.min(1.0F, sprint));
                float follow = frameWeight * Math.max(0.0F, Math.min(1.0F, actionWeight)) * (1.0F - sprint * sprint * (3.0F - 2.0F * sprint));
                return WeaponSpace.blendRigid(correction, follow).mul(base);
            } else {
                return base;
            }
        }
    }

    public static Matrix4f solve(
        Matrix4f root,
        Matrix4f nativeRoot,
        Matrix4f muzzle,
        Vector3f grip,
        Matrix4f projection,
        double x,
        double y,
        float handed,
        float weight,
        float depth,
        WeaponHandlingProfile type,
        Vector3f extra,
        float sprint
    ) {
        weight = Math.max(0.0F, Math.min(1.0F, weight));
        if (weight == 0.0F) {
            return new Matrix4f(root);
        } else {
            Vector3f delta = NativeWeaponMount.offset(type, handed).add(extra.x * handed, extra.y, extra.z).mul(weight);
            Matrix4f base = new Matrix4f().translation(delta).mul(root);
            Matrix4f reference = new Matrix4f().translation(delta).mul(nativeRoot).mul(muzzle);
            Vector3f neutral = reference.getTranslation(new Vector3f());
            Matrix4f source = new Matrix4f(base).mul(muzzle);
            Vector3f origin = source.getTranslation(new Vector3f());
            Vector3f direction = source.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
            if (neutral.isFinite() && origin.isFinite() && direction.isFinite() && !(neutral.z >= -0.08F)) {
                Vector4f clip = new Vector4f(neutral, 1.0F).mul(projection);
                if (clip.w <= 0.001F) {
                    return base;
                } else {
                    double gapX = Math.max(-0.12, Math.min(0.12, (double)(clip.x / clip.w)));
                    double gapY = Math.max(-0.12, Math.min(-0.045, (double)(clip.y / clip.w)));
                    Vector3f destination = WeaponSpace.unprojectRay(x + gapX, y + gapY, -neutral.z, projection);
                    float targetDepth = Math.max(-neutral.z + 0.75F, ShoulderMount.targetDepth(base, muzzle, grip, depth));
                    Vector3f target = WeaponSpace.unprojectRay(x, y, targetDepth, projection);
                    Vector3f aim = target.sub(destination).normalize();
                    if (!aim.isFinite()) {
                        return base;
                    } else {
                        Matrix4f correction = new Matrix4f()
                            .translation(destination)
                            .rotate(new Quaternionf().rotationTo(direction, aim))
                            .translate(-origin.x, -origin.y, -origin.z);
                        sprint = Math.max(0.0F, Math.min(1.0F, sprint));
                        float follow = weight * (1.0F - sprint * sprint * (3.0F - 2.0F * sprint));
                        return WeaponSpace.blendRigid(correction, follow).mul(base);
                    }
                }
            } else {
                return base;
            }
        }
    }
}
