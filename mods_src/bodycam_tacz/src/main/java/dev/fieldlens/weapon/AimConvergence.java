package dev.fieldlens.weapon;

public final class AimConvergence {
    private boolean ready;
    private double inverse;

    public void reset() {
        this.ready = false;
    }

    public double update(double distance, double dt) {
        return this.update(distance, dt, 0.065);
    }

    public double update(double distance, double dt, double response) {
        distance = Double.isFinite(distance) ? Math.max(2.0, Math.min(128.0, distance)) : 64.0;
        double target = 1.0 / distance;
        if (!this.ready) {
            this.ready = true;
            this.inverse = target;
        } else {
            this.inverse = this.inverse + (target - this.inverse) * -Math.expm1(-Math.max(0.0, Math.min(0.1, dt)) / Math.max(0.02, response));
        }

        return 1.0 / this.inverse;
    }
}
