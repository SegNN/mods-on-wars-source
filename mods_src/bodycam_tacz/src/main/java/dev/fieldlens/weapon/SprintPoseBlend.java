package dev.fieldlens.weapon;

public final class SprintPoseBlend {
    private double value;

    public void reset(double target) {
        this.value = Math.max(0.0, Math.min(1.0, target));
    }

    public float update(double target, double dt) {
        target = Math.max(0.0, Math.min(1.0, target));
        double tau = target > this.value ? 0.09 : 0.18;
        this.value = this.value + (target - this.value) * -Math.expm1(-Math.max(0.0, Math.min(0.05, dt)) / tau);
        return (float)this.value;
    }
}
