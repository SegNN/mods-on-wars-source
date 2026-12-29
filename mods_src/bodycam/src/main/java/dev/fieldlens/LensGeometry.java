package dev.fieldlens;

public final class LensGeometry {
    private LensGeometry() {
    }

    public static double coefficient(double distortion) {
        double k = Math.max(0.0, distortion);
        return k <= 0.3 ? k : 0.3 + 0.34 * -Math.expm1(-(k - 0.3) / 0.38);
    }

    public static LensGeometry.Point frameShift(MotionModel.Pose pose, double optics, double aspect) {
        pose = OpticalMotion.pose(pose);
        double amount = Compat.clamp(optics, 0.0, 1.5);
        return new LensGeometry.Point(
            Compat.clamp(pose.yaw() * 2.2E-4 + pose.roll() * 0.0012, -0.008, 0.008) * amount / Math.max(0.1, aspect),
            Compat.clamp(pose.pitch() * 9.0E-4 + pose.vertical() * 0.12, -0.008, 0.008) * amount
        );
    }

    public static LensGeometry.Point displayRecorded(double x, double y, double k, double aspect, MotionModel.Pose pose, double optics) {
        pose = OpticalMotion.pose(pose);
        LensGeometry.Point shift = frameShift(pose, optics, aspect);
        double sx = Compat.clamp(pose.roll(), -4.0, 4.0) * 1.6E-4;
        double sy = Compat.clamp(pose.pitch(), -4.0, 4.0) * 1.2E-4;
        LensGeometry.Point point = display(x - shift.x, y - shift.y, k, aspect);

        for (int i = 0; i < 4; i++) {
            point = display(x - shift.x - sx * point.y, y - shift.y - sy * point.y, k, aspect);
        }

        return point;
    }

    public static LensGeometry.Point sample(double x, double y, double distortion) {
        return sample(x, y, distortion, 1.0);
    }

    public static LensGeometry.Point sample(double x, double y, double distortion, double aspect) {
        aspect = Math.max(0.1, aspect);
        double k = coefficient(distortion);
        double r2 = (x * x * aspect * aspect + y * y) / (aspect * aspect + 1.0);
        double scale = ScopePassBridge.installed() ? 1.0 / (1.0 + k * r2 + k * 0.18 * r2 * r2) : (1.0 - k * 1.18) / (1.0 - k * r2 - k * 0.18 * r2 * r2);
        return new LensGeometry.Point(x * scale, y * scale);
    }

    public static LensGeometry.Point display(double sourceX, double sourceY, double distortion) {
        return display(sourceX, sourceY, distortion, 1.0);
    }

    public static LensGeometry.Point display(double sourceX, double sourceY, double distortion, double aspect) {
        return display(sourceX, sourceY, distortion, aspect, ScopePassBridge.installed());
    }

    public static LensGeometry.Point displayComposited(double sourceX, double sourceY, double distortion, double aspect) {
        if (!(distortion <= 0.0) && !(sourceY <= -0.36)) {
            if (sourceY >= 0.0) {
                return display(sourceX, sourceY, distortion, aspect, true);
            } else {
                double low = 1.0;
                double high = 1.0 / Math.max(1.0E-10, Math.max(Math.abs(sourceX), Math.abs(sourceY)));
                if (high <= low) {
                    return new LensGeometry.Point(sourceX, sourceY);
                } else {
                    aspect = Math.max(0.1, aspect);
                    double k = coefficient(distortion);
                    double r2 = (sourceX * sourceX * aspect * aspect + sourceY * sourceY) / (aspect * aspect + 1.0);

                    for (int i = 0; i < 16; i++) {
                        double f = (low + high) * 0.5;
                        double fy = 0.5 + sourceY * f * 0.5;
                        double f2 = f * f;
                        double t = Compat.clamp((fy - 0.32) / 0.18, 0.0, 1.0);
                        double coverage = t * t * (3.0 - 2.0 * t);
                        double radius = r2 * f2;
                        if (f < 1.0 + k * coverage * radius * (1.0 + 0.18 * radius)) {
                            low = f;
                        } else {
                            high = f;
                        }
                    }

                    double factor = (low + high) * 0.5;
                    return new LensGeometry.Point(sourceX * factor, sourceY * factor);
                }
            }
        } else {
            return new LensGeometry.Point(sourceX, sourceY);
        }
    }

    private static LensGeometry.Point display(double sourceX, double sourceY, double distortion, double aspect, boolean centerPreserving) {
        double max = Math.max(Math.abs(sourceX), Math.abs(sourceY));
        if (max < 1.0E-10) {
            return new LensGeometry.Point(0.0, 0.0);
        } else {
            aspect = Math.max(0.1, aspect);
            double k = coefficient(distortion);
            double a = 1.0 - 1.18 * k;
            double r = (sourceX * sourceX * aspect * aspect + sourceY * sourceY) / (aspect * aspect + 1.0);
            double b = k * r;
            double c = k * 0.18 * r * r;
            double high = 1.0 / max;
            double factor = Math.min(high, 1.0 / a);
            if (centerPreserving) {
                double low = 1.0;
                factor = Math.min(high, 1.0 + b + c);

                for (int i = 0; i < 16; i++) {
                    double f2 = factor * factor;
                    double denominator = 1.0 + b * f2 + c * f2 * f2;
                    double error = factor / denominator - 1.0;
                    if (Math.abs(error) < 1.0E-14) {
                        break;
                    }

                    if (error < 0.0) {
                        low = factor;
                    } else {
                        high = factor;
                    }

                    double derivative = (1.0 - b * f2 - 3.0 * c * f2 * f2) / (denominator * denominator);
                    double next = factor - error / derivative;
                    factor = Double.isFinite(next) && next > low && next < high ? next : (low + high) * 0.5;
                }

                return new LensGeometry.Point(sourceX * factor, sourceY * factor);
            } else {
                for (int i = 0; i < 10; i++) {
                    double f2x = factor * factor;
                    factor = Compat.clamp(factor - (a * factor + b * f2x + c * f2x * f2x - 1.0) / (a + 2.0 * b * factor + 4.0 * c * f2x * factor), 0.0, high);
                }

                return new LensGeometry.Point(sourceX * factor, sourceY * factor);
            }
        }
    }

    public record Point(double x, double y) {
    }
}
