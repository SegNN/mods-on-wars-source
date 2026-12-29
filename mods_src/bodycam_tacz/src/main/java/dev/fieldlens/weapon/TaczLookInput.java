package dev.fieldlens.weapon;

public final class TaczLookInput {
    public static double yaw;
    public static double pitch;

    private TaczLookInput() {
    }

    public static void record(double beforeYaw, double beforePitch, double afterYaw, double afterPitch) {
        yaw = yaw + TrueCamMath.wrap(afterYaw - beforeYaw);
        pitch += afterPitch - beforePitch;
    }

    public static void clear() {
        pitch = 0.0;
        yaw = 0.0;
    }
}
