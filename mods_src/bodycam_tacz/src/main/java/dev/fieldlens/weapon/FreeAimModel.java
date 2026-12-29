package dev.fieldlens.weapon;

public final class FreeAimModel {
    private boolean ready;
    private boolean wasAiming;
    private double lastYaw;
    private double lastPitch;
    private double relativeYaw;
    private double relativePitch;
    private double adsTime;
    private double adsDuration;
    private double adsYaw;
    private double adsPitch;
    private double projectedX;
    private double projectedY;
    private double projectedForward;

    public void reset() {
        this.ready = this.wasAiming = false;
        this.relativeYaw = this.relativePitch = this.adsTime = 0.0;
    }

    public void seed(double yaw, double pitch, FreeAimModel.Offset offset) {
        this.reset();
        this.ready = true;
        this.lastYaw = yaw;
        this.lastPitch = pitch;
        this.relativeYaw = -offset.yaw();
        this.relativePitch = -offset.pitch();
    }

    public FreeAimModel.Offset commitAction(double yaw, double pitch, FreeAimModel.Offset offset, double readiness) {
        double w = clamp(readiness, 0.0, 1.0);
        FreeAimModel.Offset visible = new FreeAimModel.Offset(offset.yaw() * w, offset.pitch() * w);
        if (w < 0.99999) {
            this.seed(yaw, pitch, visible);
        }

        return visible;
    }

    public FreeAimModel.Offset update(double yaw, double pitch, double dt, double fov, double aspect, double reach, boolean aiming, boolean recenter) {
        return this.update(yaw, pitch, dt, fov, aspect, reach, reach, aiming, recenter);
    }

    public FreeAimModel.Offset update(
        double yaw, double pitch, double dt, double fov, double aspect, double reachX, double reachY, boolean aiming, boolean recenter
    ) {
        if (!Double.isFinite(yaw + pitch + dt + fov + aspect + reachX + reachY)) {
            return new FreeAimModel.Offset(0.0, 0.0);
        } else if (!this.ready) {
            this.lastYaw = yaw;
            this.lastPitch = pitch;
            this.ready = true;
            return new FreeAimModel.Offset(0.0, 0.0);
        } else if (dt <= 0.0) {
            return new FreeAimModel.Offset(-this.relativeYaw, -this.relativePitch);
        } else {
            dt = Math.min(0.1, dt);
            double dx = wrap(yaw - this.lastYaw);
            double dy = pitch - this.lastPitch;
            double previousPitch = this.lastPitch;
            this.lastYaw = yaw;
            this.lastPitch = pitch;
            if (aiming) {
                if (!this.wasAiming) {
                    this.adsTime = 0.0;
                    this.adsYaw = this.relativeYaw;
                    this.adsPitch = this.relativePitch;
                    this.adsDuration = 0.22 + 0.18 * Math.min(1.0, Math.hypot(this.adsYaw, this.adsPitch) / 55.0);
                }

                this.wasAiming = true;
                this.adsTime += dt;
                double t = Math.min(1.0, this.adsTime / this.adsDuration);
                double remain = 1.0 - t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
                this.relativeYaw = this.adsYaw * remain;
                this.relativePitch = this.adsPitch * remain;
                return new FreeAimModel.Offset(-this.relativeYaw, -this.relativePitch);
            } else {
                this.wasAiming = false;
                double ty = tanHalf(fov);
                double tx = ty * clamp(aspect, 0.4, 5.0);
                reachX = clamp(reachX, 0.01, 0.95);
                reachY = clamp(reachY, 0.01, 0.95);
                this.projectState(Math.toRadians(previousPitch), tx, ty);
                int steps = Math.min(720, Math.max(1, (int)Math.ceil(Math.max(Math.hypot(dx, dy) / 0.25, dt / 0.004))));

                for (int i = 0; i < steps; i++) {
                    double oldX = this.projectedX / reachX;
                    double oldY = this.projectedY / reachY;
                    this.relativeYaw = clamp(this.relativeYaw + dx / steps, -89.999, 89.999);
                    this.relativePitch += dy / steps;
                    double p = Math.toRadians(previousPitch + dy * (i + 1) / steps);
                    this.projectState(p, tx, ty);
                    double radius = this.radius(reachX, reachY);
                    double h = dt / steps;
                    double base = recenter ? 1.2 : 0.75;
                    boolean inward = oldX * (this.projectedX / reachX - oldX) + oldY * (this.projectedY / reachY - oldY) < -1.0E-12;
                    double decay = Math.exp(-h * (base + (inward ? 0.0 : 24.0 * edge(radius))));
                    this.relativeYaw *= decay;
                    this.relativePitch *= decay;
                    this.projectState(p, tx, ty);
                    if (this.radius(reachX, reachY) > 1.0) {
                        this.fitOval(p, tx, ty, reachX, reachY);
                    }
                }

                return new FreeAimModel.Offset(-this.relativeYaw, -this.relativePitch);
            }
        }
    }

    private void projectState(double pitch, double tx, double ty) {
        double c = pitch - Math.toRadians(this.relativePitch);
        double a = Math.toRadians(this.relativeYaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        this.projectedForward = cp * Math.cos(a) * Math.cos(c) + sp * Math.sin(c);
        double z = Math.max(1.0E-6, this.projectedForward);
        this.projectedX = Math.sin(a) * cp / z / tx;
        this.projectedY = (sp * Math.cos(c) - cp * Math.cos(a) * Math.sin(c)) / z / ty;
    }

    public static FreeAimModel.Screen project(FreeAimModel.Offset offset, double playerPitch, double fov, double aspect) {
        double p = Math.toRadians(playerPitch);
        double c = p + Math.toRadians(offset.pitch());
        double a = Math.toRadians(-offset.yaw());
        double cp = Math.cos(p);
        double sp = Math.sin(p);
        double z = cp * Math.cos(a) * Math.cos(c) + sp * Math.sin(c);
        double ty = tanHalf(fov);
        return new FreeAimModel.Screen(Math.sin(a) * cp / z / (ty * clamp(aspect, 0.4, 5.0)), (sp * Math.cos(c) - cp * Math.cos(a) * Math.sin(c)) / z / ty);
    }

    private static double tanHalf(double fov) {
        return Math.tan(Math.toRadians(clamp(fov, 10.0, 140.0)) * 0.5);
    }

    private double radius(double x, double y) {
        return this.projectedForward > 1.0E-6 ? Math.hypot(this.projectedX / x, this.projectedY / y) : Double.POSITIVE_INFINITY;
    }

    private void fitOval(double p, double tx, double ty, double x, double y) {
        double yaw = this.relativeYaw;
        double pitch = this.relativePitch;
        double lo = 0.0;
        double hi = 1.0;

        for (int i = 0; i < 18; i++) {
            double mid = (lo + hi) * 0.5;
            this.relativeYaw = yaw * mid;
            this.relativePitch = pitch * mid;
            this.projectState(p, tx, ty);
            if (this.radius(x, y) > 1.0) {
                hi = mid;
            } else {
                lo = mid;
            }
        }

        this.relativeYaw = yaw * lo;
        this.relativePitch = pitch * lo;
        this.projectState(p, tx, ty);
    }

    public static FreeAimModel.Screen viewportReach(double setting, double weaponReach) {
        double vertical = 0.44 * clamp(setting / 0.86, 0.1, 2.0) * clamp(weaponReach, 0.1, 2.0);
        return new FreeAimModel.Screen(vertical, vertical);
    }

    private static double edge(double normalized) {
        double t = clamp((normalized - 0.55) / 0.4, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public FreeAimModel.Offset centerMoving(double movement, boolean sprint, double dt) {
        double decay = Math.exp(-Math.max(0.0, Math.min(0.1, dt)) * Math.max(0.0, Math.min(1.0, movement)) * (sprint ? 3.8 : 2.4));
        this.relativeYaw *= decay;
        this.relativePitch *= decay;
        return new FreeAimModel.Offset(-this.relativeYaw, -this.relativePitch);
    }

    private static double wrap(double a) {
        a %= 360.0;
        if (a >= 180.0) {
            a -= 360.0;
        }

        if (a < -180.0) {
            a += 360.0;
        }

        return a;
    }

    public record Offset(double yaw, double pitch) {
    }

    public record Screen(double x, double y) {
    }
}
