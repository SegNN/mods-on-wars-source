package dev.fieldlens.weapon;

import dev.fieldlens.RecordedProjection;
import dev.fieldlens.LensGeometry.Point;
import dev.fieldlens.MotionModel.Pose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class RecordedEmitter {
    private RecordedEmitter() {
    }

    public static Vector3f point(
        Vector3f hand, Matrix4f handProjection, Matrix4f worldProjection, double k, double aspect, Pose pose, double optics, boolean lens
    ) {
        Vector4f clip = new Vector4f(hand, 1.0F).mul(handProjection);
        if (clip.w < 0.001F) {
            return new Vector3f(hand);
        } else {
            double x = clip.x / clip.w;
            double y = clip.y / clip.w;
            if (lens) {
                Point source = RecordedProjection.source(x, y, k, aspect, pose, optics);
                x = source.x();
                y = source.y();
            }

            return WeaponSpace.unprojectRay(x, y, Math.max(0.08F, -hand.z), worldProjection);
        }
    }

    public static Matrix4f ray(
        Matrix4f emitter, Matrix4f handProjection, Matrix4f worldProjection, double k, double aspect, Pose pose, double optics, boolean lens, float convergence
    ) {
        Vector3f origin = emitter.getTranslation(new Vector3f());
        Vector3f forward = emitter.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
        if (forward.z > -0.03F) {
            return new Matrix4f(emitter);
        } else {
            float distance = Math.max(0.25F, (-Math.max(2.0F, convergence) - origin.z) / forward.z);
            Vector3f endpoint = new Vector3f(forward).mul(distance).add(origin);
            Vector3f p = point(origin, handProjection, worldProjection, k, aspect, pose, optics, lens);
            Vector3f q = point(endpoint, handProjection, worldProjection, k, aspect, pose, optics, lens);
            Vector3f direction = q.sub(p).normalize();
            return p.isFinite() && direction.isFinite()
                ? new Matrix4f().translation(p).rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), direction))
                : new Matrix4f(emitter);
        }
    }
}
