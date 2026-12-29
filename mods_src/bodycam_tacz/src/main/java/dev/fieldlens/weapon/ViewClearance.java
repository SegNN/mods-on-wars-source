package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ViewClearance {
    private ViewClearance() {
    }

    public static float retraction(float nearestZ) {
        if (!Float.isFinite(nearestZ)) {
            return 0.0F;
        } else {
            float intrusion = Math.max(0.0F, nearestZ + 0.3F);
            return 0.22F * (float)Math.tanh(intrusion * intrusion / (intrusion + 0.06F) / 0.22F);
        }
    }

    public static Matrix4f apply(Matrix4f root, Matrix4f muzzleLocal, float forwardDepth) {
        if (forwardDepth > 0.0F && Float.isFinite(forwardDepth)) {
            Vector3f direction = new Matrix4f(root).mul(muzzleLocal).transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
            if (direction.isFinite() && !(direction.z >= -0.1F)) {
                Vector3f move = direction.mul(forwardDepth / -direction.z);
                if (move.lengthSquared() > 0.0484F) {
                    move.normalize(0.22F);
                }

                return new Matrix4f().translation(move).mul(root);
            } else {
                return new Matrix4f(root);
            }
        } else {
            return new Matrix4f(root);
        }
    }
}
