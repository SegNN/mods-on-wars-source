package dev.fieldlens;

public final class Respiration {
    private boolean ready;
    private boolean grounded;
    private double load;
    private double debt;
    private double phase;

    public void reset() {
        this.ready = false;
        this.grounded = false;
        this.load = this.debt = this.phase = 0.0;
    }

    public void update(MotionModel.Input in, MotionContext context, double dt) {
        if (Double.isFinite(dt) && !(dt <= 0.0)) {
            dt = Math.min(0.05, dt);
            if (!this.ready) {
                this.ready = true;
                this.grounded = in.grounded();
            }

            boolean physical = !in.freeFlight() || context.water();
            double movement = Math.min(1.0, Math.max(0.0, in.speed() / 5.6));
            double effort = physical ? movement * (in.sprinting() ? 1.0 : 0.3) : 0.0;
            if (context.water()) {
                effort = Math.min(1.0, movement * 0.75 + Math.abs(in.verticalSpeed()) * 0.07);
            }

            if (physical && !context.water() && this.grounded && !in.grounded() && in.verticalSpeed() > 0.5) {
                this.debt = Math.min(1.0, this.debt + (in.sprinting() ? 0.048 : 0.033));
                this.load = Math.min(1.0, this.load + 0.11);
            }

            this.grounded = in.grounded();
            this.load = this.load + (effort - this.load) * -Math.expm1(-dt / (effort > this.load ? 2.8 : 10.0));
            this.debt = Math.max(0.0, Math.min(1.0, this.debt + dt * (0.032 * effort * effort - 0.018 * (1.0 - effort))));
            this.phase = this.phase + dt * this.rate() * (1.0 + 0.045 * Math.sin(this.phase * 0.173 + this.debt * 2.0));
        }
    }

    public double rate() {
        return 1.35 + 1.25 * this.load + 0.95 * this.debt;
    }

    public double amplitude() {
        return 1.0 + 0.75 * this.load + 0.85 * this.debt;
    }

    public double phase() {
        return this.phase;
    }

    public double debt() {
        return this.debt;
    }
}
