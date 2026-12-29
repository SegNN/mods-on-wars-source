package dev.fieldlens;

public final class LooseMount {
    private boolean ready;
    private double previousYaw;
    private double angle;
    private double velocity;

    public void reset() {
        this.ready = false;
        this.previousYaw = this.angle = this.velocity = 0.0;
    }

    public double update(boolean enabled, double yaw, double dt, double amount) {
        return this.update(enabled, yaw, dt, amount, 1.0);
    }

    public double update(boolean enabled, double yaw, double dt, double amount, double returnSpeed) {
        if (!Double.isFinite(yaw + dt + amount)) {
            return this.angle;
        } else {
            if (!this.ready) {
                this.previousYaw = yaw;
                this.ready = true;
            }

            if (!enabled) {
                this.previousYaw = yaw;
                this.angle = this.velocity = 0.0;
                return 0.0;
            } else if (dt <= 0.0) {
                return this.angle;
            } else {
                dt = Math.min(0.05, dt);
                double delta = MotionModel.wrap(yaw - this.previousYaw);
                this.previousYaw = yaw;
                double rate = Math.abs(delta) > 90.0 ? 0.0 : Math.max(-540.0, Math.min(540.0, delta / dt));
                double strength = Math.max(0.0, Math.min(5.0, amount));
                double gain = strength * (1.0 + 0.15 * Math.max(0.0, strength - 1.0));
                double target = -Math.tanh(rate / 180.0) * 2.3 * gain;
                double response = Double.isFinite(returnSpeed) ? Math.max(0.1, Math.min(5.0, returnSpeed)) : 1.0;
                dt *= 1.0 + (response - 1.0) * (1.0 - Math.min(1.0, Math.abs(rate) / 45.0));
                double omega = 11.0;
                double damping = 0.58;
                double w = omega * Math.sqrt(1.0 - damping * damping);
                double error = this.angle - target;
                double decay = Math.exp(-damping * omega * dt);
                double c = Math.cos(w * dt);
                double v = Math.sin(w * dt);
                this.angle = target + decay * (error * c + (this.velocity + damping * omega * error) * v / w);
                this.velocity = decay * (this.velocity * c - (damping * omega * this.velocity + omega * omega * error) * v / w);
                return this.angle;
            }
        }
    }
}
