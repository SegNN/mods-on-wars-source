package dev.fieldlens.weapon;

import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector2d;
import org.joml.Vector3d;

public final class CameraOrientation {
    private CameraOrientation() {
    }

    public static Quaterniond frame(double yaw, double pitch) {
        return new Quaterniond().rotationYXZ(Math.PI - Math.toRadians(yaw), -Math.toRadians(pitch), 0.0);
    }

    public static Quaterniond compose(double yaw, double pitch, double localYaw, double localPitch) {
        return frame(yaw, pitch).mul(new Quaterniond().rotationYXZ(-Math.toRadians(localYaw), -Math.toRadians(localPitch), 0.0));
    }

    public static WeaponCameraController.View view(double aimYaw, double aimPitch, Quaterniondc orientation) {
        Matrix3d m = new Quaterniond(orientation).normalize().get(new Matrix3d());
        double x = Math.asin(Math.max(-1.0, Math.min(1.0, -m.m21())));
        double y;
        double z;
        if (Math.abs(Math.cos(x)) > 1.0E-7) {
            y = Math.atan2(m.m20(), m.m22());
            z = Math.atan2(m.m01(), m.m11());
        } else {
            y = Math.atan2(-m.m02(), m.m00());
            z = 0.0;
        }

        double yaw = wrap(180.0 - Math.toDegrees(y) - aimYaw);
        double pitch = -Math.toDegrees(x) - aimPitch;
        double roll = Math.toDegrees(z);
        return new WeaponCameraController.View(clean(yaw), clean(pitch), clean(roll));
    }

    public static Quaterniond orientation(double aimYaw, double aimPitch, WeaponCameraController.View view) {
        return frame(aimYaw + view.yaw(), aimPitch + view.pitch()).rotateZ(Math.toRadians(view.roll()));
    }

    public static Vector2d local(double yaw, double pitch, Quaterniondc camera) {
        Vector3d ray = frame(yaw, pitch).conjugate().mul(camera).transform(new Vector3d(0.0, 0.0, -1.0));
        return new Vector2d(Math.toDegrees(Math.atan2(ray.x, -ray.z)), -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, ray.y)))));
    }

    private static double wrap(double value) {
        value %= 360.0;
        if (value >= 180.0) {
            value -= 360.0;
        }

        if (value < -180.0) {
            value += 360.0;
        }

        return value;
    }

    private static double clean(double value) {
        return Math.abs(value) < 1.0E-10 ? 0.0 : value;
    }
}
