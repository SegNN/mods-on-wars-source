package dev.fieldlens;

public final class AimDepth {
    private double inverse;

    public void reset() {
        this.inverse = 0.0;
    }

    public double update(double distance, double dt) {
        return this.update(distance, dt, 0.055);
    }

    public double update(double distance, double dt, double response) {
        double target = 1.0 / Compat.clamp(distance, 0.25, 64.0);
        if (this.inverse == 0.0) {
            this.inverse = target;
        } else if (Double.isFinite(dt) && dt > 0.0) {
            this.inverse = this.inverse + (target - this.inverse) * -Math.expm1(-dt / response);
        }

        return 1.0 / this.inverse;
    }
}
