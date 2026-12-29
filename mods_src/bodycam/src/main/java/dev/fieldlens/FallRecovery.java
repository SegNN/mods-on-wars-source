package dev.fieldlens;

final class FallRecovery {
    private double value;
    private double velocity;
    private double peak;
    private double contactAge = 10.0;
    private boolean grounded = true;

    void reset() {
        this.value = this.velocity = this.peak = 0.0;
        this.contactAge = 10.0;
        this.grounded = true;
    }

    double update(MotionModel.Input in, MotionContext context, double distance, double dt) {
        boolean free = in.freeFlight() || context.water() || context.climbing();
        double target = 0.0;
        if (!free && !in.grounded()) {
            double t = Compat.clamp((distance - 3.0) / 12.0, 0.0, 1.0);
            this.peak = Math.max(this.peak, 0.28 * t * t * (3.0 - 2.0 * t));
            target = -this.peak;
        } else {
            if (in.grounded() && !this.grounded && !free) {
                this.contactAge = 0.0;
            }

            this.contactAge += dt;
            double t = Compat.clamp((this.contactAge - 0.1) / (0.47 + this.peak * 1.7), 0.0, 1.0);
            target = free ? 0.0 : -this.peak * (1.0 - t * t * t * (t * (t * 6.0 - 15.0) + 10.0));
            if (t == 1.0 || free) {
                this.peak = 0.0;
            }
        }

        this.grounded = in.grounded();
        double omega = 13.5;
        double decay = Math.exp(-omega * dt);
        double c = this.velocity + omega * this.value;
        this.value = decay * (this.value + c * dt);
        this.velocity = decay * (this.velocity - omega * c * dt);
        this.value += target * (1.0 - decay * (1.0 + omega * dt));
        this.velocity += target * omega * omega * dt * decay;
        return this.value;
    }
}
