package dev.fieldlens;

final class WaterContact {
    private WaterContact() {
    }

    static double stepSeconds(double elapsed) {
        return Double.isFinite(elapsed) ? Math.min(0.1, Math.max(0.0, elapsed)) : 0.0;
    }

    static double splashStrength(boolean entering, boolean submerged, double downward, double horizontal, double gap) {
        if (entering && !submerged && Double.isFinite(downward + horizontal + gap) && !(downward < 9.0) && !(gap < 0.0)) {
            double spray = downward * 0.6 + Math.min(7.0, Math.max(0.0, horizontal)) * 0.1;
            double reach = spray * spray / 19.62;
            double excess = reach - gap - 0.12;
            return excess <= 0.0 ? 0.0 : Math.min(1.0, excess / 2.5) * Math.min(1.0, (downward - 8.0) / 6.0);
        } else {
            return 0.0;
        }
    }
}
