package dev.fieldlens.weapon;

public final class BeamAdaptation {
    private double value;

    public double update(double distance, double strength, double dt) {
        double near = Double.isFinite(distance) ? Math.max(0.0, Math.min(1.0, (3.0 - distance) / 2.5)) : 0.0;
        double target = Math.min(0.35, 0.12 * SightMotion.strength(strength) * near * near);
        if (Double.isFinite(dt) && dt > 0.0) {
            this.value = this.value + (target - this.value) * -Math.expm1(-Math.min(dt, 0.05) / (target > this.value ? 0.22 : 0.65));
        }

        return strength <= 0.0 ? 0.0 : this.value;
    }

    public void reset() {
        this.value = 0.0;
    }
}
