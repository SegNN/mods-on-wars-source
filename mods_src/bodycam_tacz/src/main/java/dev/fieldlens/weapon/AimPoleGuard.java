package dev.fieldlens.weapon;

public final class AimPoleGuard {
    private AimPoleGuard() {
    }

    public static double offset(double playerPitch, double cameraOffset, double ads) {
        double camera = playerPitch + cameraOffset;
        if (!Double.isFinite(camera + ads)) {
            return cameraOffset;
        } else {
            double angle = Math.abs(camera);
            if (angle <= 87.0) {
                return cameraOffset;
            } else {
                double safe = Math.copySign(87.0 + 2.0 * -Math.expm1(-(angle - 87.0) / 2.0), camera);
                double hip = 1.0 - Math.max(0.0, Math.min(1.0, ads));
                return cameraOffset + (safe - camera) * hip;
            }
        }
    }
}
