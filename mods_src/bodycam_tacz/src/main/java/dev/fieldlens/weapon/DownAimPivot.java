package dev.fieldlens.weapon;

public final class DownAimPivot {
    private DownAimPivot() {
    }

    public static float depth(float rayY, float original) {
        double start = Math.sin(Math.toRadians(5.0));
        double end = Math.sin(Math.toRadians(40.0));
        double t = Math.max(0.0, Math.min(1.0, (-rayY - start) / (end - start)));
        t = t * t * (3.0 - 2.0 * t);
        return original + (float)(0.22 * t);
    }
}
