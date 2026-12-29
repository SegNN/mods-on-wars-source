package dev.fieldlens.weapon;

public final class TrueCamSettings {
    public static final double MIN_RADIUS = 0.1;
    public static final double MAX_RADIUS = 1.1;
    public int schema = 1;
    public double strength = 1.0;
    public double freeAimStrength = 1.0;
    public double verticalFollow = 1.0;
    public double hipYaw = 12.0;
    public double hipPitch = 8.0;
    public double adsYaw = 3.0;
    public double adsPitch = 2.0;
    public double green = 0.3;
    public double yellow = 0.55;
    public double orange = 0.8;
    public double redRate = 30.0;
    public double curveShape = 1.0;
    public double adsStrength = 1.0;
    public double adsFollow = 1.5;
    public double adsRange = 1.0;
    public double adsTransition = 0.08;

    public void sanitize() {
        this.strength = f(this.strength, 0.0, 1.0, 1.0);
        this.freeAimStrength = f(this.freeAimStrength, 0.1, 1.1, 1.0);
        this.verticalFollow = f(this.verticalFollow, 0.1, 3.0, 1.0);
        this.hipYaw = f(this.hipYaw, 2.0, 60.0, 12.0);
        this.hipPitch = f(this.hipPitch, 2.0, 45.0, 8.0);
        this.adsYaw = f(this.adsYaw, 0.1, 12.0, 3.0);
        this.adsPitch = f(this.adsPitch, 0.1, 8.0, 2.0);
        this.green = f(this.green, 0.05, 0.8, 0.3);
        this.yellow = f(this.yellow, this.green + 0.04, 0.9, Math.max(0.55, this.green + 0.04));
        this.orange = f(this.orange, this.yellow + 0.04, 0.97, Math.max(0.8, this.yellow + 0.04));
        this.redRate = f(this.redRate, 14.0, 60.0, 30.0);
        this.curveShape = f(this.curveShape, 0.5, 3.0, 1.0);
        this.adsStrength = f(this.adsStrength, 0.0, 1.0, 1.0);
        this.adsFollow = f(this.adsFollow, 0.1, 5.0, 1.5);
        this.adsRange = f(this.adsRange, 0.1, 2.0, 1.0);
        this.adsTransition = f(this.adsTransition, 0.01, 0.3, 0.08);
    }

    private static double f(double v, double lo, double hi, double fallback) {
        return Double.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : fallback;
    }
}
