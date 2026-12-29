package dev.fieldlens.weapon;

import dev.fieldlens.MotionContext;
import dev.fieldlens.Respiration;
import dev.fieldlens.MotionModel.Input;
import dev.fieldlens.MotionModel.Pose;

public final class SightMotion {
    private final Respiration breathing = new Respiration();
    private double time;
    private double kick;
    private double velocity;
    private double gait;
    private double walking;
    private double recoilReturnSpeed = 1.0;

    public static double responseSpeed(double value) {
        return Double.isFinite(value) ? Math.max(0.1, Math.min(5.0, value)) : 1.0;
    }

    public void setRecoilReturnSpeed(double value) {
        this.recoilReturnSpeed = responseSpeed(value);
    }

    public void reset() {
        this.breathing.reset();
        this.time = this.kick = this.velocity = this.gait = this.walking = 0.0;
    }

    public void fire() {
        this.velocity = Math.min(this.velocity + 3.0, 6.0);
    }

    public Pose update(Input input, MotionContext context, double dt, double ads, double breathStrength, double swayStrength, double recoilStrength, Pose hip) {
        dt = Double.isFinite(dt) ? Math.max(0.0, Math.min(0.05, dt)) : 0.0;
        this.breathing.update(input, context, dt);
        this.time += dt;
        double target = input.grounded() && !input.freeFlight() ? unit(input.speed() / 4.3) : 0.0;
        double response = -Math.expm1(-dt * 9.0);
        double distance = target * dt + (this.walking - target) * response / 9.0;
        this.walking = this.walking + (target - this.walking) * response;
        this.gait = this.gait + (input.crouching() ? 4.1 : 6.2) * distance;
        double h = dt * this.recoilReturnSpeed;
        double b = this.velocity + 20.0 * this.kick;
        double decay = Math.exp(-20.0 * h);
        this.velocity = (this.velocity - 20.0 * b * h) * decay;
        this.kick = (this.kick + b * h) * decay;
        double a = unit(ads);
        double breath = strength(breathStrength) * this.breathing.amplitude();
        double sway = strength(swayStrength);
        double recoil = strength(recoilStrength);
        double warm = unit(this.time / 0.6);
        warm = warm * warm * (3.0 - 2.0 * warm);
        double chest = chest(this.breathing.phase());
        double side = Math.sin(this.time * 0.77) + 0.35 * Math.sin(this.time * 1.39 + 0.8);
        double movement = 1.0 + 0.45 * unit(input.speed() / 5.6);
        double step = Math.sin(this.gait);
        double heel = Math.cos(this.gait * 2.0);
        double pitch = warm * (breath * 0.055 * chest + sway * (0.012 * movement * Math.sin(this.time * 1.17) + this.walking * 0.024 * heel))
            - this.kick * recoil;
        double roll = warm * (breath * 0.006 * Math.sin(this.breathing.phase() - 0.18) + sway * (0.014 * side + this.walking * 0.018 * step));
        double vertical = warm * (breath * 6.5E-4 * chest + sway * (1.2E-4 * Math.sin(this.time * 1.17) + this.walking * 3.2E-4 * heel));
        double lateral = warm * sway * 2.0E-4 * movement * side;
        return a == 0.0
            ? hip
            : new Pose(
                hip.pitch() * (1.0 - a) + pitch * a,
                hip.yaw() * (1.0 - a),
                hip.roll() * (1.0 - a) + roll * a,
                hip.vertical() * (1.0 - a) + vertical * a,
                hip.lateral() * (1.0 - a) + lateral * a
            );
    }

    public static double breathingStrength(double master, double ads) {
        return strength(master) * strength(ads);
    }

    public double effort() {
        return this.breathing.amplitude();
    }

    private static double unit(double value) {
        return Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : 0.0;
    }

    public static double strength(double value) {
        return Double.isFinite(value) ? Math.max(0.0, Math.min(5.0, value)) : 1.0;
    }

    private static double chest(double phase) {
        double cycle = phase / (Math.PI * 2);
        cycle -= Math.floor(cycle);
        return 2.0 * (cycle < 0.38 ? smooth(cycle / 0.38) : (cycle < 0.93 ? 1.0 - smooth((cycle - 0.38) / 0.55) : 0.0)) - 0.93;
    }

    private static double smooth(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }
}
