package dev.fieldlens.weapon;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WorldEmitter {
    public static final boolean POSE_INCLUDES_VIEW = true;

    private WorldEmitter() {
    }

    public static TaczLaserIntegration.Emitter resolve(Matrix4f modelView, Matrix4f worldView, Vec3 camera) {
        return resolve(modelView, worldView, camera, true);
    }

    public static TaczLaserIntegration.Emitter resolve(Matrix4f modelView, Matrix4f worldView, Vec3 camera, boolean includesView) {
        Matrix4f relative = includesView ? new Matrix4f(worldView).invert().mul(modelView) : new Matrix4f(modelView);
        Vector3f position = relative.getTranslation(new Vector3f());
        Vector3f forward = relative.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
        if (position.isFinite() && forward.isFinite() && !(forward.lengthSquared() < 1.0E-12)) {
            forward.normalize();
            return new TaczLaserIntegration.Emitter(camera.add(position.x, position.y, position.z), new Vec3(forward.x, forward.y, forward.z));
        } else {
            return null;
        }
    }
}
