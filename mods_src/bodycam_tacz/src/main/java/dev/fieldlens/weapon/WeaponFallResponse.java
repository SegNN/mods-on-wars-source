package dev.fieldlens.weapon;

public final class WeaponFallResponse {
    private WeaponFallResponse() {
    }

    public static double residual(double compression, double motion) {
        if (!Double.isFinite(compression + motion)) {
            return 0.0;
        } else {
            double fall = Math.max(0.0, compression) * Math.max(0.0, Math.min(2.0, motion));
            return 0.012 * Math.tanh(fall / 0.035);
        }
    }

    public static double compensation(double compression, double motion) {
        return !Double.isFinite(compression + motion) ? 0.0 : Math.max(0.0, compression) * Math.max(0.0, Math.min(2.0, motion)) - residual(compression, motion);
    }
}
