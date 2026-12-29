package dev.fieldlens;

final class SituationalMotion {
    private double responseSpeed = 1.0;
    private final SituationalMotion.Axis pitch = new SituationalMotion.Axis();
    private final SituationalMotion.Axis roll = new SituationalMotion.Axis();
    private final SituationalMotion.Axis yaw = new SituationalMotion.Axis();
    private final SituationalMotion.Axis vertical = new SituationalMotion.Axis();
    private final SituationalMotion.Axis lateral = new SituationalMotion.Axis();
    private boolean initialized;
    private boolean grounded;
    private boolean crouched;
    private boolean water;
    private boolean submerged;
    private double height;
    private double downSpeed;
    private double forward;
    private double sideways;
    private int hurt;
    private int events;

    void setResponseSpeed(double value) {
        this.responseSpeed = value;
    }

    void reset() {
        this.initialized = false;
        this.forward = this.sideways = this.downSpeed = 0.0;
        this.events = this.hurt = 0;
        this.pitch.reset();
        this.roll.reset();
        this.yaw.reset();
        this.vertical.reset();
        this.lateral.reset();
    }

    MotionModel.Pose update(MotionModel.Input in, MotionContext c, double dt, double impacts) {
        return this.update(in, c, dt, impacts, 1.25);
    }

    MotionModel.Pose update(MotionModel.Input in, MotionContext c, double dt, double impacts, double directionStrength) {
        if (!this.initialized) {
            this.grounded = in.grounded();
            this.crouched = in.crouching();
            this.water = c.water();
            this.submerged = c.submerged();
            this.height = in.height();
            this.hurt = c.hurtTicks();
            this.initialized = true;
        }

        double direction = Math.sin((this.events + 1) * 2.39996);
        if (!c.water() && !c.climbing() && !in.freeFlight()) {
            double dh = in.height() - this.height;
            if (this.grounded && in.grounded() && Double.isFinite(dh) && Math.abs(dh) > 0.015 && Math.abs(dh) <= 0.65) {
                double step = Math.copySign(Math.sqrt(Math.abs(dh)), dh) * impacts;
                this.pitch.velocity += step * 5.0;
                this.vertical.velocity -= step * 0.16;
                this.roll.velocity = this.roll.velocity + Math.abs(step) * direction * 2.0;
                this.events++;
            }

            if (this.crouched != in.crouching()) {
                double sign = in.crouching() ? 1.0 : -1.0;
                this.pitch.velocity += sign * 4.0 * impacts;
                this.vertical.velocity -= sign * 0.1 * impacts;
                this.roll.velocity += direction * 0.7 * impacts;
                this.events++;
            }
        }

        if (c.water() != this.water) {
            double force = c.water() ? Math.min(1.8, 0.22 + this.downSpeed * 0.09) : 0.28;
            this.pitch.velocity = this.pitch.velocity + force * (c.water() ? 5 : -3) * impacts;
            this.vertical.velocity -= force * 0.16 * impacts;
            this.roll.velocity += force * direction * 3.0 * impacts;
            this.events++;
        } else if (c.water() && c.submerged() != this.submerged) {
            this.pitch.velocity = this.pitch.velocity + (c.submerged() ? 1 : -1) * 1.8 * impacts;
            this.vertical.velocity = this.vertical.velocity + (c.submerged() ? -0.04 : 0.04) * impacts;
        }

        if (c.hurtTicks() > this.hurt) {
            this.roll.velocity += direction * 7.0 * impacts;
            this.pitch.velocity -= 3.0 * impacts;
            this.events++;
        }

        this.grounded = in.grounded();
        this.crouched = in.crouching();
        this.water = c.water();
        this.submerged = c.submerged();
        this.height = in.height();
        this.downSpeed = Math.max(0.0, -in.verticalSpeed());
        this.hurt = c.hurtTicks();
        int steps = Math.max(1, (int)Math.ceil(dt * 240.0));

        for (int i = 0; i < steps; i++) {
            double h = dt / steps;
            double f0 = this.forward;
            double s0 = this.sideways;
            double k = 1.0 - Math.exp(-h * 5.0);
            this.forward = this.forward + (in.forward() - this.forward) * k;
            this.sideways = this.sideways + (in.sideways() - this.sideways) * k;
            double fa = (this.forward - f0) / h;
            double sa = (this.sideways - s0) / h;
            double gain = !c.water() && !c.climbing() && !in.freeFlight() ? directionStrength : 0.0;
            this.pitch.step(Compat.clamp(-fa * 0.028, -0.65, 0.65) * gain, h * this.responseSpeed, this.responseSpeed != 1.0);
            this.roll.step(Compat.clamp(-sa * 0.035, -0.7, 0.7) * gain, h * this.responseSpeed, this.responseSpeed != 1.0);
            this.yaw.step(Compat.clamp(-sa * 0.012, -0.25, 0.25) * gain, h * this.responseSpeed, this.responseSpeed != 1.0);
            this.vertical.step(Compat.clamp(-Math.abs(fa) * 3.0E-4, -0.012, 0.0) * gain, h * this.responseSpeed, this.responseSpeed != 1.0);
            this.lateral.step(Compat.clamp(-sa * 4.5E-4, -0.014, 0.014) * gain, h * this.responseSpeed, this.responseSpeed != 1.0);
        }

        return new MotionModel.Pose(this.pitch.value, this.yaw.value, this.roll.value, this.vertical.value, this.lateral.value);
    }

    private static final class Axis {
        double value;
        double velocity;

        void reset() {
            this.value = this.velocity = 0.0;
        }

        void step(double target, double dt, boolean exact) {
            if (!exact) {
                this.velocity = this.velocity + ((target - this.value) * 144.0 - this.velocity * 18.0) * dt;
                this.value = this.value + this.velocity * dt;
            } else {
                double error = this.value - target;
                double w = Math.sqrt(63.0);
                double decay = Math.exp(-9.0 * dt);
                double c = Math.cos(w * dt);
                double s = Math.sin(w * dt);
                this.value = target + decay * (error * c + (this.velocity + 9.0 * error) * s / w);
                this.velocity = decay * (this.velocity * c - (9.0 * this.velocity + 144.0 * error) * s / w);
            }
        }
    }
}
