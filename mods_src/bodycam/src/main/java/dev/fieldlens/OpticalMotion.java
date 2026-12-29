package dev.fieldlens;

import java.util.Objects;

public final class OpticalMotion {
    private static MotionModel.Pose override;

    private OpticalMotion() {
    }

    public static void clear() {
        override = null;
    }

    public static void set(MotionModel.Pose motion) {
        override = Objects.requireNonNull(motion);
    }

    public static MotionModel.Pose pose(MotionModel.Pose fallback) {
        return override == null ? fallback : override;
    }
}
