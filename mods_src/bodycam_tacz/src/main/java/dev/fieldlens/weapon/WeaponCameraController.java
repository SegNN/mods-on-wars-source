package dev.fieldlens.weapon;

public final class WeaponCameraController {
    private final TrueCamMath math = new TrueCamMath();
    private final TrueCamCurve curve = new TrueCamCurve();
    private TrueCamSettings config = new TrueCamSettings();
    private boolean initialized;
    private double viewportX = 1.0;
    private double viewportY = 1.0;
    private double yaw;
    private double pitch;
    private double previousYaw;
    private double previousPitch;
    private double ads;
    private WeaponCameraController.View last = new WeaponCameraController.View(0.0, 0.0);
    public double radius;
    public double rate;
    public double yawOffset;
    public double pitchOffset;
    public double maxYaw;
    public double maxPitch;
    public double deltaTime;
    public double adsProgress;

    public void viewportProjection(double x, double y) {
        this.viewportX = Double.isFinite(x) ? TrueCamMath.clamp(x, 0.1, 4.0) : 1.0;
        this.viewportY = Double.isFinite(y) ? TrueCamMath.clamp(y, 0.1, 4.0) : 1.0;
    }

    public void configure(TrueCamSettings c) {
        this.config = c;
        this.curve.configure(c);
    }

    public void reset() {
        this.initialized = false;
        this.ads = 0.0;
        this.maxYaw = this.maxPitch = 0.0;
        this.radius = this.rate = this.yawOffset = this.pitchOffset = 0.0;
        this.last = new WeaponCameraController.View(0.0, 0.0);
    }

    public void seed(double ay, double ap, double oy, double op) {
        if (!Double.isFinite(ay + ap + oy + op)) {
            this.reset();
        } else {
            this.yaw = ay + oy;
            this.pitch = TrueCamMath.clamp(ap + op, -90.0, 90.0);
            this.previousYaw = ay;
            this.previousPitch = ap;
            this.initialized = true;
            this.last = new WeaponCameraController.View(TrueCamMath.wrap(oy), this.pitch - ap);
        }
    }

    public WeaponCameraController.View update(
        double ay,
        double ap,
        double bodyYaw,
        double bodyPitch,
        double dt,
        double fov,
        double aspect,
        double reach,
        double speed,
        double restore,
        double adsTarget,
        boolean recenter
    ) {
        return this.updateInput(ay, ap, Double.NaN, Double.NaN, dt, fov, aspect, reach, speed, restore, adsTarget, recenter);
    }

    public WeaponCameraController.View updateInput(
        double ay,
        double ap,
        double inputYaw,
        double inputPitch,
        double dt,
        double fov,
        double aspect,
        double reach,
        double speed,
        double restore,
        double adsTarget,
        boolean recenter
    ) {
        if (!Double.isFinite(ay + ap + dt + fov + aspect + reach + speed + restore + adsTarget)) {
            return this.last;
        } else {
            if (!this.initialized) {
                this.seed(ay, ap, 0.0, 0.0);
            }

            if (dt <= 0.0) {
                return this.last;
            } else {
                dt = Math.min(0.05, dt);
                this.deltaTime = dt;
                aspect = TrueCamMath.clamp(aspect, 0.15, 8.0);
                fov = TrueCamMath.clamp(fov, 20.0, 140.0);
                double dy = TrueCamMath.wrap(ay - this.previousYaw);
                double dp = TrueCamMath.clamp(ap, -90.0, 90.0) - this.previousPitch;
                ay = this.previousYaw + dy;
                ap = TrueCamMath.clamp(ap, -90.0, 90.0);
                this.yaw = ay + TrueCamMath.wrap(this.yaw - ay);
                double iy = Double.isFinite(inputYaw) ? inputYaw : dy;
                double ip = Double.isFinite(inputPitch) ? inputPitch : dp;
                this.yaw += dy - iy;
                this.pitch = TrueCamMath.clamp(this.pitch + dp - ip, -90.0, 90.0);
                double baseYaw = this.previousYaw + dy - iy;
                double basePitch = this.previousPitch + dp - ip;
                int n = Math.max(1, (int)Math.ceil(dt / 0.002));
                double h = dt / n;
                double extent = this.config.freeAimStrength * TrueCamMath.clamp(reach, 0.15, 0.95);
                double hipYaw = TrueCamMath.viewportYaw(fov, aspect, extent * this.viewportX, this.config.hipYaw / 12.0);
                double hipPitch = TrueCamMath.viewportPitch(fov, extent * this.viewportY, this.config.hipPitch / 8.0);
                double scale = TrueCamMath.clamp(Math.tan(Math.toRadians(fov) * 0.5), 0.5, 2.0);
                double wide = TrueCamMath.clamp(Math.sqrt(aspect / 1.7777777777777777), 0.5, 2.0);
                double nativeLock = TrueCamMath.clamp(adsTarget, 0.0, 1.0);
                double alignment = TrueCamMath.smooth(nativeLock);

                for (int j = 0; j < n; j++) {
                    this.ads = this.ads + (nativeLock - this.ads) * -Math.expm1(-h / this.config.adsTransition);
                    double t = (j + 1.0) / n;
                    double ty = baseYaw + iy * t;
                    double tp = TrueCamMath.clamp(basePitch + ip * t, -90.0, 90.0);
                    double desiredYaw = (1.0 - this.ads) * hipYaw + this.ads * this.config.adsYaw * this.config.adsRange * (extent / 0.86) * wide * scale;
                    double desiredPitch = (1.0 - this.ads) * hipPitch + this.ads * this.config.adsPitch * this.config.adsRange * (extent / 0.86) / wide * scale;
                    double rangeFollow = -Math.expm1(-h / 0.05);
                    this.maxYaw = this.maxYaw == 0.0 ? desiredYaw : this.maxYaw + (desiredYaw - this.maxYaw) * rangeFollow;
                    this.maxPitch = this.maxPitch == 0.0 ? desiredPitch : this.maxPitch + (desiredPitch - this.maxPitch) * rangeFollow;
                    this.radius = this.math.radius(this.yaw, this.pitch, ty, tp, this.maxYaw, this.maxPitch);
                    double edge = TrueCamMath.smooth((this.radius - this.config.yellow) / (1.0 - this.config.yellow));
                    double pole = TrueCamMath.smooth((Math.abs(tp) - 80.0) / 10.0);
                    double transfer = 0.02 + 0.98 * edge;
                    transfer += (1.0 - transfer) * pole;
                    transfer += (1.0 - transfer) * alignment;
                    this.yaw += iy / n * transfer;
                    this.pitch = TrueCamMath.clamp(this.pitch + ip / n * transfer, -90.0, 90.0);
                    this.rate = (0.8 * (recenter ? restore : 0.0) + (this.curve.rate(this.radius) - 0.8) * speed)
                        * (1.0 - this.ads + this.ads * this.config.adsFollow);
                    double lockReturn = 18.0 * alignment;
                    double fy = -Math.expm1(-(this.rate + 30.0 * pole + lockReturn) * h);
                    double fp = -Math.expm1(-(this.rate * this.config.verticalFollow + lockReturn) * h);
                    double ey = baseYaw + iy * (j + 1) / n - this.yaw;
                    double ep = TrueCamMath.clamp(basePitch + ip * (j + 1) / n, -90.0, 90.0) - this.pitch;
                    this.yaw += ey * fy;
                    this.pitch += ep * fp;
                }

                if (nativeLock == 1.0) {
                    this.yaw = ay;
                    this.pitch = ap;
                }

                if (this.math.radius(this.yaw, this.pitch, ay, ap, this.maxYaw, this.maxPitch) > 1.0) {
                    double y0 = this.yaw;
                    double p0 = this.pitch;
                    double lo = 0.0;
                    double hi = 1.0;
                    double ey = TrueCamMath.wrap(ay - y0);
                    double ep = ap - p0;

                    for (int j = 0; j < 18; j++) {
                        double t = (lo + hi) * 0.5;
                        if (this.math.radius(y0 + ey * t, p0 + ep * t, ay, ap, this.maxYaw, this.maxPitch) > 1.0) {
                            lo = t;
                        } else {
                            hi = t;
                        }
                    }

                    this.yaw = y0 + ey * hi;
                    this.pitch = p0 + ep * hi;
                }

                this.radius = this.math.radius(this.yaw, this.pitch, ay, ap, this.maxYaw, this.maxPitch);
                this.yawOffset = this.math.localYaw;
                this.pitchOffset = this.math.localPitch;
                this.adsProgress = this.ads;
                this.previousYaw = ay;
                this.previousPitch = ap;
                double strength = this.config.strength * (1.0 - this.ads + this.ads * this.config.adsStrength);
                return this.last = new WeaponCameraController.View(TrueCamMath.wrap(this.yaw - ay) * strength, (this.pitch - ap) * strength);
            }
        }
    }

    public record View(double yaw, double pitch, double roll) {
        public View(double yaw, double pitch, double roll) {
            yaw = yaw == 0.0 ? 0.0 : yaw;
            pitch = pitch == 0.0 ? 0.0 : pitch;
            roll = roll == 0.0 ? 0.0 : roll;
            this.yaw = yaw;
            this.pitch = pitch;
            this.roll = roll;
        }

        public View(double yaw, double pitch) {
            this(yaw, pitch, 0.0);
        }
    }
}
