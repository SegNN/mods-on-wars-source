package dev.fieldlens;

final class LandingResponse {
    private final LandingResponse.Axis vertical = new LandingResponse.Axis(18.0, 1.0);
    private final LandingResponse.Axis pitch = new LandingResponse.Axis(24.0, 0.72);
    private final LandingResponse.Axis roll = new LandingResponse.Axis(27.0, 0.62);
    private final LandingResponse.Axis yaw = new LandingResponse.Axis(22.0, 0.78);

    void reset() {
        this.vertical.reset();
        this.pitch.reset();
        this.roll.reset();
        this.yaw.reset();
    }

    void start(double energy, int event, double forward, double scale) {
        energy = Compat.clamp(energy, 0.0, 3.4);
        scale = Compat.clamp(scale, 0.0, 1.5);
        double variation = 0.96 + 0.04 * Math.sin(event * 2.39996);
        this.vertical.impulse(-(0.006 + 0.025 * energy) * variation * scale * 18.0 * Math.E);
        this.pitch.impulse((0.25 + 0.65 * energy) * variation * (forward < -0.5 ? -0.55 : 1.0) * scale * 30.0);
        this.roll.impulse((0.1 + 0.3 * energy) * Math.sin(event * 2.39996) * scale * 38.0);
        this.yaw.impulse(0.17 * energy * Math.cos(event * 1.7) * scale * 42.0);
    }

    void advance(double dt) {
        if (Double.isFinite(dt) && !(dt <= 0.0)) {
            this.vertical.step(dt);
            this.pitch.step(dt);
            this.roll.step(dt);
            this.yaw.step(dt);
        }
    }

    MotionModel.Pose pose() {
        return new MotionModel.Pose(this.pitch.x, this.yaw.x, this.roll.x, this.vertical.x, 0.0);
    }

    private static final class Axis {
        final double omega;
        final double damping;
        double x;
        double v;

        Axis(double omega, double damping) {
            this.omega = omega;
            this.damping = damping;
        }

        void reset() {
            this.x = this.v = 0.0;
        }

        void impulse(double dv) {
            this.v += dv;
        }

        void step(double dt) {
            double decay = Math.exp(-this.damping * this.omega * dt);
            double old = this.x;
            if (this.damping == 1.0) {
                double c = this.v + this.omega * this.x;
                this.x = decay * (this.x + c * dt);
                this.v = decay * (this.v - this.omega * c * dt);
            } else {
                double w = this.omega * Math.sqrt(1.0 - this.damping * this.damping);
                double c = Math.cos(w * dt);
                double s = Math.sin(w * dt);
                this.x = decay * (old * c + (this.v + this.damping * this.omega * old) * s / w);
                this.v = decay * (this.v * c - (this.damping * this.omega * this.v + this.omega * this.omega * old) * s / w);
            }
        }
    }
}
