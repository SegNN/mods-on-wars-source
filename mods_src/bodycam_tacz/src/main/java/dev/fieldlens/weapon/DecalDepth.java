package dev.fieldlens.weapon;

public final class DecalDepth {
    private DecalDepth() {
    }

    public static double scale(double distance, double projectionZ) {
        double epsilon = Math.max(3.0E-6, Math.max(0.0, distance) * 2.3841858E-7F / Math.max(0.025, Math.abs(projectionZ)));
        return 1.0 - Math.min(0.002, epsilon);
    }
}
