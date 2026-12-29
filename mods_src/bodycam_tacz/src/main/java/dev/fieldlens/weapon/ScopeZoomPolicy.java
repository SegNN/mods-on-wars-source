package dev.fieldlens.weapon;

public final class ScopeZoomPolicy {
    private ScopeZoomPolicy() {
    }

    public static double magnification(double zoom, double ads) {
        return !Double.isFinite(zoom + ads) ? 1.0 : 1.0 + (Math.max(1.0, Math.min(32.0, zoom)) - 1.0) * Math.max(0.0, Math.min(1.0, ads));
    }

    public static double outerFov(double incoming, int configured, double bonus, double wide) {
        if (!Double.isFinite(incoming + bonus + wide)) {
            return configured;
        } else {
            double value = incoming;
            if (incoming >= configured * 0.72) {
                value = configured;
            }

            return value >= 35.0 ? Math.max(value, Math.min(115.0, value + bonus * wide * Math.min(1.0, value / 70.0))) : value;
        }
    }

    public static boolean lensReference(int reference) {
        return reference > 0 && reference < 255;
    }

    public static double sample(double position, double anchor, double zoom) {
        return sample(position, anchor, anchor, zoom);
    }

    public static double sample(double position, double display, double source, double zoom) {
        return source + (position - display) / Math.max(1.0, zoom);
    }
}
