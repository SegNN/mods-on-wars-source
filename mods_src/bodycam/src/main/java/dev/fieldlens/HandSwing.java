package dev.fieldlens;

public final class HandSwing {
    private HandSwing() {
    }

    public static float curve(float phase) {
        if (Float.isFinite(phase) && !(phase <= 0.0F)) {
            double t = phase - Math.floor(phase);
            return (float)(t * t * t * (10.0 + t * (-15.0 + 6.0 * t)));
        } else {
            return 0.0F;
        }
    }
}
