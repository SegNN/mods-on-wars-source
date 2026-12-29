package dev.fieldlens.weapon;

import dev.fieldlens.MotionModel.Pose;

public final class ReadyMotion {
    private double previousSpeed;
    private double stop;
    private double velocity;
    private double time;
    private double run;
    private boolean ready;

    public void reset() {
        this.previousSpeed = this.stop = this.velocity = this.time = this.run = 0.0;
        this.ready = false;
    }

    public Pose update(double speed, boolean sprint, double ads, double effort, double dt, double settling, double grip) {
        return this.update(speed, sprint, ads, effort, dt, settling, grip, 1.0);
    }

    public Pose update(double speed, boolean sprint, double ads, double effort, double dt, double settling, double grip, double returnSpeed) {
        dt = Double.isFinite(dt) ? Math.max(0.0, Math.min(0.05, dt)) : 0.0;
        if (!this.ready) {
            this.previousSpeed = speed;
            this.ready = true;
        }

        if (dt > 0.0) {
            this.velocity = this.velocity + Math.min(1.5, Math.max(0.0, this.previousSpeed - speed)) * 0.12;
            this.previousSpeed = speed;
        }

        double h = dt * SightMotion.responseSpeed(returnSpeed);
        double b = this.velocity + 12.0 * this.stop;
        double e = Math.exp(-12.0 * h);
        this.velocity = (this.velocity - 12.0 * b * h) * e;
        this.stop = (this.stop + b * h) * e;
        this.run = this.run + ((sprint ? 1 : 0) - this.run) * -Math.expm1(-(sprint ? dt : h) / 0.2);
        this.time += dt;
        double a = 1.0 - 0.92 * Math.max(0.0, Math.min(1.0, ads));
        double cycle = this.time % 15.7;
        double hold = cycle > 11.0 && cycle < 12.4 ? Math.pow(Math.sin((cycle - 11.0) / 1.4 * Math.PI), 2.0) : 0.0;
        double still = Math.max(0.0, 1.0 - speed * 2.0);
        double warm = Math.min(1.0, this.time / 0.8);
        warm = warm * warm * (3.0 - 2.0 * warm);
        hold *= still;
        double balance = warm * still * (Math.sin(this.time * 0.63) + 0.38 * Math.sin(this.time * 1.11 + 0.8));
        double side = warm * still * (Math.sin(this.time * 0.47 + 0.2) + 0.29 * Math.sin(this.time * 1.37));
        double settle = SightMotion.strength(settling);
        double adjust = SightMotion.strength(grip);
        return new Pose(
            a * (settle * (this.stop * 2.0 + this.run * 0.07) + adjust * balance * 0.035),
            0.0,
            a * adjust * (hold * 0.1 * Math.sin(this.time * 3.0) + side * 0.025),
            -a * settle * (this.stop * 0.008 + this.run * 6.0E-4) + a * adjust * balance * 2.2E-4,
            a * adjust * (hold * 6.5E-4 * Math.min(1.8, effort) + side * 2.8E-4)
        );
    }
}
