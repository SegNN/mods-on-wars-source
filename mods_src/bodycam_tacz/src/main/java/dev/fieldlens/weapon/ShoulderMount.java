package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ShoulderMount {
    private ShoulderMount() {
    }

    public static float targetDepth(Matrix4f root, Matrix4f muzzleLocal, Vector3f stock, float requested) {
        Vector3f muzzle = new Matrix4f(root).mul(muzzleLocal).getTranslation(new Vector3f());
        Vector3f contact = stock == null ? new Vector3f(0.28F, -0.28F, -0.08F) : root.transformPosition(new Vector3f(stock));
        float minimum = Math.max(2.0F, Math.max(0.0F, -contact.z) + muzzle.distance(contact) + 0.75F);
        float delta = requested - minimum;
        return delta > 2.0F ? requested : minimum + 0.25F * (float)Math.log1p(Math.exp(delta / 0.25));
    }

    public static Matrix4f solve(Matrix4f root, Matrix4f muzzleLocal, Vector3f stock, Matrix4f projection, double x, double y, float handed, float hip) {
        return solve(root, muzzleLocal, stock, projection, x, y, handed, hip, 64.0F);
    }

    public static Matrix4f solve(
        Matrix4f root, Matrix4f muzzleLocal, Vector3f stock, Matrix4f projection, double x, double y, float handed, float hip, float depth
    ) {
        return solve(root, muzzleLocal, stock, projection, x, y, handed, hip, depth, WeaponHandlingProfile.RIFLE, 0.0F);
    }

    public static Vector3f hold(WeaponHandlingProfile profile, float handed, float running, double screenY, float length) {
        float low = (float)Math.max(0.0, Math.min(1.0, (-screenY - 0.07) / 0.43));
        low = low * low * (3.0F - 2.0F * low);
        float longExtra = profile != WeaponHandlingProfile.PISTOL ? Math.max(0.0F, Math.min(0.08F, (length - 2.0F) * 0.06F)) : 0.0F;
        return new Vector3f(
            (profile.x + 0.045F * low) * handed,
            profile.y - (profile.lowering + longExtra) * low - 0.045F * running,
            profile.z + (profile == WeaponHandlingProfile.PISTOL ? 0.06F : -0.025F) * running
        );
    }

    public static Matrix4f solve(
        Matrix4f root,
        Matrix4f muzzleLocal,
        Vector3f stock,
        Matrix4f projection,
        double x,
        double y,
        float handed,
        float hip,
        float depth,
        WeaponHandlingProfile profile,
        float running
    ) {
        Vector3f target = WeaponSpace.unprojectRay(x, y, targetDepth(root, muzzleLocal, stock, depth), projection);
        Matrix4f bone = new Matrix4f(root).mul(muzzleLocal);
        Vector3f muzzle = bone.getTranslation(new Vector3f());
        Vector3f axis = bone.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
        Vector3f contact = stock == null ? new Vector3f(profile.x * handed, profile.y, profile.z) : root.transformPosition(new Vector3f(stock));
        Vector3f shoulder = hold(profile, handed, running, y, muzzle.distance(contact));
        Matrix4f correction = new Matrix4f();
        if (stock != null) {
            correction.translation(new Vector3f(shoulder).sub(contact));
            correction.transformPosition(muzzle);
        }

        correction = WeaponSpace.align(muzzle, axis, target, shoulder).mul(correction);
        return WeaponSpace.blendRigid(correction, hip).mul(root);
    }
}
