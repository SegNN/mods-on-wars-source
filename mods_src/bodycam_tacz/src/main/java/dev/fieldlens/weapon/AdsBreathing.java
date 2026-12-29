package dev.fieldlens.weapon;

import dev.fieldlens.MotionModel.Pose;

public final class AdsBreathing {
    private AdsBreathing() {
    }

    public static double weight(double ads) {
        if (!Double.isFinite(ads)) {
            ads = 0.0;
        }

        return 1.0 - 0.94 * Math.max(0.0, Math.min(1.0, ads));
    }

    public static Pose apply(Pose pose, double ads) {
        double w = weight(ads);
        return w != 1.0 && !pose.equals(Pose.ZERO)
            ? new Pose(pose.pitch() * w, pose.yaw() * w, pose.roll() * w, pose.vertical() * w, pose.lateral() * w)
            : pose;
    }
}
