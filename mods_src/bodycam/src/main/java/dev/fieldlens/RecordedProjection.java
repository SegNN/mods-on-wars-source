package dev.fieldlens;

public final class RecordedProjection {
    public static LensGeometry.Point source(double x, double y, double k, double aspect, MotionModel.Pose pose, double optics) {
        pose = OpticalMotion.pose(pose);
        LensGeometry.Point radial = LensGeometry.sample(x, y, k, aspect);
        LensGeometry.Point shift = LensGeometry.frameShift(pose, optics, aspect);
        return new LensGeometry.Point(
            radial.x() + shift.x() + Compat.clamp(pose.roll(), -4.0, 4.0) * 1.6E-4 * y,
            radial.y() + shift.y() + Compat.clamp(pose.pitch(), -4.0, 4.0) * 1.2E-4 * y
        );
    }
}
