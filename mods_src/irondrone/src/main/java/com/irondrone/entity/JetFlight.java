package com.irondrone.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class JetFlight {
    public static final double G = 0.0245;
    public static final double N_POS = 6.5;
    public static final double N_NEG = 2.0;
    private static final double A_STALL = Math.toRadians(15.0);
    private static final double INCIDENCE = Math.toRadians(2.0);
    private static final double FLAP_CL = 0.25;
    private static final double FLAP_MAX = 1.3;
    private static final double PULL_MOST = 0.94;
    private static final double K_SIDE = 0.006;
    private static final double K_SLIP = 0.5;
    private static final double RISE_FROM = 0.6;
    private static final double RISE = 0.12;
    private static final double GEAR_DRAG = 0.8;
    private static final double KP = 0.08;
    private static final double TURN_MOST = 0.07;
    private static final double PITCH_MOST = Math.toRadians(4.0);
    private static final double SLIP_MOST = Math.toRadians(6.0);
    private final double vStall;
    private final double vMil;
    private final double vMax;
    private final double vFull;
    private final double afterburner;
    private final double rollMost;
    private final double kLift;
    private final double kD0;
    private final double kI;
    private final double kRise;
    private final double vRise;
    private final double tMil;
    private final double tAb;
    private Vec3 fwd = new Vec3(0.0, 0.0, 1.0);
    private Vec3 up = new Vec3(0.0, 1.0, 0.0);
    public Vec3 vel = Vec3.ZERO;
    private double rollRate;
    private double pitchRate;
    private double yawRate;
    private float yaw;
    private float pitch;
    private float roll;
    public double load = 1.0;
    public double attack;
    public boolean stalled;

    public JetFlight(double vStall, double vMil, double vAb, double afterburner, double rollRate) {
        this.vStall = vStall;
        this.vMil = vMil;
        this.vMax = vAb * 1.5;
        this.vFull = vStall * 1.5;
        this.afterburner = afterburner;
        this.rollMost = Math.toRadians(rollRate * 0.92);
        this.kLift = 0.0245 / (vStall * vStall);
        double best = vStall * 1.4;
        this.kD0 = 0.0245 / (18.0 * best * best);
        this.kI = best * best / 0.441;
        this.kRise = 0.00294;
        this.vRise = 0.6 * vMil;
        this.tMil = this.levelDrag(vMil);
        this.tAb = this.levelDrag(vAb);
    }

    public double levelDrag(double v) {
        v = Math.max(v, this.vStall * 0.8);
        return v * v * this.kD0 + this.kRise * Math.max(0.0, v - this.vRise) + this.kI * 0.0245 * 0.0245 / (v * v);
    }

    public double thrust(double throttle) {
        if (this.afterburner >= 1.0) {
            return this.tMil * throttle;
        } else {
            return throttle <= this.afterburner
                ? this.tMil * throttle / this.afterburner
                : this.tMil + (this.tAb - this.tMil) * (throttle - this.afterburner) / (1.0 - this.afterburner);
        }
    }

    public float throttleFor(double v) {
        double t = this.levelDrag(v);
        return this.afterburner >= 1.0
            ? (float)Math.min(1.0, t / this.tMil)
            : (float)(
                t <= this.tMil
                    ? this.afterburner * t / this.tMil
                    : this.afterburner + (1.0 - this.afterburner) * Math.min(1.0, (t - this.tMil) / (this.tAb - this.tMil))
            );
    }

    public double rollingDrag(double v) {
        return v * v * this.kD0 * 1.8 + this.kRise * Math.max(0.0, v - this.vRise);
    }

    public boolean lifts(double v, double noseUp) {
        return this.kLift * v * v * lift(noseUp + Math.toDegrees(INCIDENCE), true) > 0.025725;
    }

    private static double lift(double attack, boolean flaps) {
        double add = flaps ? 0.25 : 0.0;
        double most = flaps ? 1.3 : 1.0;
        double least = -0.7;
        double straight = attack / 15.0 + add;
        double plate = 0.8 * Math.sin(2.0 * Math.toRadians(attack));
        if (straight > most) {
            return Math.max(plate, most - (attack - (most - add) * 15.0) * 0.05);
        } else {
            return straight < least ? Math.min(plate, least + ((least - add) * 15.0 - attack) * 0.05) : straight;
        }
    }

    public void set(float yaw, float pitch, float roll, Vec3 vel) {
        this.yaw = yaw;
        this.pitch = pitch;
        this.roll = roll;
        this.vel = vel;
        this.fwd = Vec3.directionFromRotation(pitch, yaw);
        double y = yaw * (float) (Math.PI / 180.0);
        double r = roll * (float) (Math.PI / 180.0);
        Vec3 right0 = new Vec3(-Math.cos(y), 0.0, -Math.sin(y));
        Vec3 up0 = right0.cross(this.fwd);
        this.up = up0.scale(Math.cos(r)).add(right0.scale(Math.sin(r)));
        this.rollRate = this.pitchRate = this.yawRate = 0.0;
        this.load = 1.0;
        this.attack = 0.0;
        this.stalled = false;
    }

    public boolean is(float yaw, float pitch, float roll) {
        return Math.abs(Mth.wrapDegrees(yaw - this.yaw)) < 0.01F && Math.abs(pitch - this.pitch) < 0.01F && Math.abs(Mth.wrapDegrees(roll - this.roll)) < 0.01F;
    }

    public float yaw() {
        return this.yaw;
    }

    public float pitch() {
        return this.pitch;
    }

    public float roll() {
        return this.roll;
    }

    public void step(Vec3 aim, float rollKey, double throttle, boolean gear, double boost) {
        Vec3 right = this.fwd.cross(this.up);
        double v = this.vel.length();
        double q = v * v;
        Vec3 way = v > 1.0E-4 ? this.vel.scale(1.0 / v) : this.fwd;
        double alpha = Math.atan2(-way.dot(this.up), way.dot(this.fwd));
        double beta = Math.atan2(way.dot(right), way.dot(this.fwd));
        double add = gear ? 0.25 : 0.0;
        double most = gear ? 1.3 : 1.0;
        Vec3 liftDir = across(this.up, way);
        Vec3 sideDir = across(right, way);
        double ahead = aim.dot(this.fwd);
        double theta = Math.acos(Mth.clamp(ahead, -1.0, 1.0));
        Vec3 toward = across(aim.subtract(this.fwd.scale(ahead)), way);
        Vec3 turn = toward.scale(v * Math.min(0.08 * theta, 0.07));
        Vec3 hold = new Vec3(0.0, 0.0245, 0.0).subtract(way.scale(0.0245 * way.y));
        double liftMost = Math.min(0.15925, 0.94 * most * this.kLift * q);
        Vec3 want = turn.add(hold);
        if (want.length() > liftMost) {
            double held = hold.length();
            if (held >= liftMost) {
                want = hold.scale(liftMost / held);
            } else {
                double a = turn.lengthSqr();
                double b = turn.dot(hold);
                double c = held * held - liftMost * liftMost;
                want = turn.scale((-b + Math.sqrt(b * b - a * c)) / a).add(hold);
            }
        }

        Vec3 wantAcross = want.subtract(this.fwd.scale(want.dot(this.fwd)));
        double rollPull = Math.atan2(wantAcross.dot(right), wantAcross.dot(this.up));
        boolean push = want.y < 0.0 && theta < Math.toRadians(60.0) && Math.abs(rollPull) > (float) (Math.PI / 2);
        double rollOff = push ? Math.atan2(-wantAcross.dot(right), -wantAcross.dot(this.up)) : rollPull;
        rollOff *= Mth.clamp(wantAcross.length() / 0.00735, 0.0, 1.0);
        double liftAsked = push ? Math.max(want.dot(liftDir), -0.049) : Math.max(want.dot(liftDir), 0.0);
        double clAsked = Mth.clamp(liftAsked / Math.max(this.kLift * q, 1.0E-6), -0.6, 0.94 * most);
        double alphaAsked = (clAsked - add) * A_STALL - INCIDENCE;
        double side = want.dot(sideDir);
        double yawOff = Math.atan2(aim.dot(right), ahead);
        double full = Mth.clamp(q / (this.vFull * this.vFull), 0.0, 1.0);
        double betaAsked = side * yawOff > 0.0
            ? -Math.copySign(Math.min(Math.min(Math.abs(side) / Math.max(0.006 * q, 1.0E-6), SLIP_MOST * full), 0.7 * Math.abs(yawOff)), side)
            : 0.0;
        double rollMostNow = this.rollMost * Mth.clamp(v / this.vFull, 0.08, 1.0) / (1.0 + 0.04 * Mth.square(Math.max(0.0, v - 1.15 * this.vMil)));
        double rollAsked = rollKey != 0.0F ? rollKey * rollMostNow : Mth.clamp(0.15 * rollOff, -rollMostNow, rollMostNow);
        double stiff = Mth.clamp(v / (1.25 * this.vStall), 0.12, 1.0);
        double pitchMost = PITCH_MOST * Mth.clamp(q / (this.vFull * this.vFull), 0.06, 1.0);
        double pitchAsked = Mth.clamp(0.2 * stiff * (alphaAsked - alpha), -pitchMost, pitchMost);
        double yawAsked = Mth.clamp(0.2 * stiff * (beta - betaAsked), -pitchMost * 0.6, pitchMost * 0.6);
        this.pitchRate = this.pitchRate + (pitchAsked - this.pitchRate) * 0.4;
        this.yawRate = this.yawRate + (yawAsked - this.yawRate) * 0.4;
        this.rollRate = this.rollRate + (rollAsked - this.rollRate) * 0.3;
        double wing = alpha + INCIDENCE;
        double stallAt = (most - add) * A_STALL;
        double lift = this.kLift * q * lift(Math.toDegrees(wing), gear);
        double torn = Math.abs(wing) > stallAt ? this.kLift * 1.6 * Math.max(0.0, Mth.square(Math.sin(wing)) - Mth.square(Math.sin(stallAt))) : 0.0;
        double drag = q * (this.kD0 * (gear ? 1.8 : 1.0) + torn + 0.5 * this.kLift * Mth.square(Math.sin(beta)))
            + this.kRise * Math.max(0.0, v - this.vRise)
            + this.kI * lift * lift / Math.max(q, 0.25);
        Vec3 next = this.vel
            .add(this.fwd.scale(this.thrust(throttle) + boost))
            .add(liftDir.scale(lift))
            .add(sideDir.scale(-0.006 * q * Math.sin(beta)))
            .add(way.scale(-drag))
            .add(0.0, -0.0245, 0.0);
        double nextV = next.length();
        if (nextV > this.vMax) {
            next = next.scale(this.vMax / nextV);
            nextV = this.vMax;
        }

        Vec3 nextWay = nextV > 1.0E-4 ? next.scale(1.0 / nextV) : way;
        Vec3 spin = right.scale(this.pitchRate)
            .add(this.fwd.scale(this.rollRate))
            .add(this.up.scale(-this.yawRate))
            .add(way.cross(nextWay).scale(Mth.clamp(v / this.vStall, 0.0, 1.0)));
        Vec3 f = turned(this.fwd, spin).normalize();
        Vec3 u = turned(this.up, spin);
        this.fwd = f;
        this.up = u.subtract(f.scale(u.dot(f))).normalize();
        this.vel = next;
        this.load = lift / 0.0245;
        this.attack = Math.toDegrees(alpha);
        this.stalled = Math.abs(wing) > stallAt;
        this.read();
    }

    public void moved(Vec3 really) {
        this.vel = really;
    }

    private void read() {
        this.pitch = (float)(-Math.toDegrees(Math.asin(Mth.clamp(this.fwd.y, -1.0, 1.0))));
        if (this.fwd.x * this.fwd.x + this.fwd.z * this.fwd.z < 1.0E-8) {
            Vec3 h = this.fwd.y > 0.0 ? this.up.scale(-1.0) : this.up;
            this.yaw = (float)Math.toDegrees(Math.atan2(-h.x, h.z));
        } else {
            this.yaw = (float)Math.toDegrees(Math.atan2(-this.fwd.x, this.fwd.z));
        }

        double y = this.yaw * (float) (Math.PI / 180.0);
        Vec3 right0 = new Vec3(-Math.cos(y), 0.0, -Math.sin(y));
        Vec3 up0 = right0.cross(this.fwd);
        this.roll = (float)Math.toDegrees(Math.atan2(this.up.dot(right0), this.up.dot(up0)));
    }

    private static Vec3 across(Vec3 v, Vec3 axis) {
        Vec3 a = v.subtract(axis.scale(v.dot(axis)));
        double l = a.length();
        return l > 1.0E-9 ? a.scale(1.0 / l) : Vec3.ZERO;
    }

    private static Vec3 turned(Vec3 v, Vec3 spin) {
        double angle = spin.length();
        if (angle < 1.0E-9) {
            return v;
        } else {
            Vec3 k = spin.scale(1.0 / angle);
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            return v.scale(c).add(k.cross(v).scale(s)).add(k.scale(k.dot(v) * (1.0 - c)));
        }
    }
}
