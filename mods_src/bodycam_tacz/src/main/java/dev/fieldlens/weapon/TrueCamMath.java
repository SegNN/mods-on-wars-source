package dev.fieldlens.weapon;

import org.joml.Quaterniond;
import org.joml.Vector3d;

public final class TrueCamMath {
    private final Quaterniond camera = new Quaterniond();
    private final Quaterniond aim = new Quaterniond();
    private final Vector3d ray = new Vector3d();
    public double localYaw;
    public double localPitch;

    public double radius(double cy, double cp, double ay, double ap, double maxYaw, double maxPitch) {
        double rad = Math.PI / 180.0;
        this.camera.rotationYXZ(Math.PI - cy * rad, -cp * rad, 0.0).conjugate();
        this.aim.rotationYXZ(Math.PI - ay * rad, -ap * rad, 0.0);
        this.camera.mul(this.aim);
        this.camera.transform(this.ray.set(0.0, 0.0, -1.0));
        this.localYaw = Math.toDegrees(Math.atan2(this.ray.x, -this.ray.z));
        this.localPitch = -Math.toDegrees(Math.atan2(this.ray.y, Math.hypot(this.ray.x, this.ray.z)));
        if (this.ray.z >= -1.0E-6) {
            return 1000000.0 + Math.hypot(this.localYaw / maxYaw, this.localPitch / maxPitch);
        } else {
            double forward = -this.ray.z;
            return Math.hypot(this.ray.x / forward / Math.tan(maxYaw * rad), -this.ray.y / forward / Math.tan(maxPitch * rad));
        }
    }

    public static double viewportYaw(double fov, double aspect, double reach, double tuning) {
        return Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov) * 0.5) * aspect * reach * tuning));
    }

    public static double viewportPitch(double fov, double reach, double tuning) {
        return Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov) * 0.5) * reach * tuning));
    }

    public static double releaseDuration(double yaw, double pitch) {
        return Math.min(0.5, 0.28 + Math.hypot(yaw, pitch) * 0.004);
    }

    public static double releaseWeight(double elapsed, double duration) {
        return 1.0 - smooth(elapsed / duration);
    }

    public static double pitchOffset(double aim, double independent, double body) {
        return clamp(aim + independent + body, -90.0, 90.0) - aim;
    }

    public static double wrap(double v) {
        v %= 360.0;
        return v >= 180.0 ? v - 360.0 : (v < -180.0 ? v + 360.0 : v);
    }

    public static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static double smooth(double v) {
        v = clamp(v, 0.0, 1.0);
        return v * v * v * (v * (v * 6.0 - 15.0) + 10.0);
    }
}
