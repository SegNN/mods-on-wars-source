package dev.fieldlens.weapon;

public final class MountReturnBlend {
    private double value = 1.0;
    private double velocity;

    public void reset() {
        this.value = 1.0;
        this.velocity = 0.0;
    }

    public float update(double target, double dt) {
        target = Double.isFinite(target) ? Math.max(0.0, Math.min(1.0, target)) : this.value;
        if (target <= this.value) {
            this.value = target;
            this.velocity = 0.0;
            return (float)this.value;
        } else {
            dt = Math.max(0.0, Math.min(0.05, dt));
            double omega = 36.0;
            double error = this.value - target;
            double c = this.velocity + omega * error;
            double decay = Math.exp(-omega * dt);
            double next = target + (error + c * dt) * decay;
            this.velocity = (this.velocity - omega * c * dt) * decay;
            this.value = Math.max(this.value, Math.min(target, next));
            if (target - this.value < 1.0E-5 && Math.abs(this.velocity) < 0.001) {
                this.value = target;
                this.velocity = 0.0;
            }

            return (float)this.value;
        }
    }
}
