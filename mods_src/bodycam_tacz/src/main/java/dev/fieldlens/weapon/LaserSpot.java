package dev.fieldlens.weapon;

public final class LaserSpot {
    private LaserSpot() {
    }

    public static LaserSpot.Footprint footprint(double travel, double incidence, double worldPixel) {
        double physical = Math.hypot(0.0014, Math.max(0.0, travel) * 1.8E-4);
        double cosine = Math.max(0.22, Math.min(1.0, Math.abs(incidence)));
        double minor = Math.max(physical, Math.max(0.0, worldPixel) * 0.6);
        double coverage = Math.min(1.0, physical * physical / (minor * minor));
        return new LaserSpot.Footprint(minor, minor / cosine, coverage * cosine);
    }

    public static float glow(double radius) {
        double r = Math.max(0.0, radius);
        return (float)(Math.exp(-2.0 * r * r) * (1.0 - smoothstep(1.7, 2.8, r)));
    }

    public static float visibleAlpha(double radius, double energy) {
        return Double.isFinite(energy) && !(energy <= 0.0) ? (float)(-Math.expm1(-8.0 * energy * glow(radius))) : 0.0F;
    }

    public static double surfaceOffset(double distance) {
        return 0.001 + Math.min(0.029, Math.max(0.0, distance) * Math.max(0.0, distance) * 3.0E-6);
    }

    private static double smoothstep(double a, double b, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
        return t * t * (3.0 - 2.0 * t);
    }

    public record Footprint(double minor, double major, double energy) {
    }
}
