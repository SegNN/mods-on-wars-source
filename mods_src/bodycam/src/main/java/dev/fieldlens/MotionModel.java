package dev.fieldlens;

public final class MotionModel {
    private final MotionModel.Spring pitch = new MotionModel.Spring();
    private final MotionModel.Spring yaw = new MotionModel.Spring();
    private final MotionModel.Spring roll = new MotionModel.Spring();
    private final MotionModel.Spring vertical = new MotionModel.Spring();
    private final MotionModel.Spring lateral = new MotionModel.Spring();
    private boolean initialized;
    private boolean grounded;
    private boolean free;
    private double previousYaw;
    private double previousPitch;
    private double phase;
    private double time;
    private double speed;
    private double forward;
    private double sideways;
    private double upSpeed;
    private double sprint;
    private double fallingSpeed;
    private double fallDistance;
    private double apex;
    private double impactEnergy;
    private double impactAge;
    private double bodyYaw;
    private double bodyPitch;
    private double headYaw;
    private double headPitch;
    private double lagGain = 1.0;
    private double followDelay = 0.08;
    private double directionStrength = 1.25;
    private double stabilizationSpeed = 1.0;
    private int impacts;
    private boolean moving;
    private double breathPhase;
    private double exertion;
    private double onset;
    private double airTime;
    private double airGait;
    private final Respiration respiration = new Respiration();
    private MotionModel.Pose handBreathing = MotionModel.Pose.ZERO;
    private MotionModel.Pose lookInertia = MotionModel.Pose.ZERO;
    private double swimPhase;
    private double climbPhase;
    private final SituationalMotion situations = new SituationalMotion();
    private MotionModel.Pose extra = MotionModel.Pose.ZERO;
    private final LandingResponse landing = new LandingResponse();
    private final FallRecovery recovery = new FallRecovery();
    private double bracing;

    public void setStabilizationSpeed(double value) {
        this.stabilizationSpeed = Double.isFinite(value) ? Compat.clamp(value, 0.1, 5.0) : 1.0;
        this.situations.setResponseSpeed(this.stabilizationSpeed);
    }

    public void setDirectionStrength(double amount) {
        this.directionStrength = Double.isFinite(amount) ? Compat.clamp(amount, 0.0, 5.0) * 1.25 : 1.25;
    }

    public void setFollowDelay(double seconds) {
        this.followDelay = Double.isFinite(seconds) ? Compat.clamp(seconds, 0.0, 0.5) : 0.08;
    }

    public MotionModel.Pose handBreathing() {
        return this.handBreathing;
    }

    public MotionModel.Pose lookInertia() {
        return this.lookInertia;
    }

    public double bracing() {
        return Math.max(0.0, -this.bracing);
    }

    public void reset() {
        this.respiration.reset();
        this.handBreathing = this.lookInertia = MotionModel.Pose.ZERO;
        this.situations.reset();
        this.landing.reset();
        this.recovery.reset();
        this.bracing = 0.0;
        this.extra = MotionModel.Pose.ZERO;
        this.swimPhase = this.climbPhase = 0.0;
        this.initialized = false;
        this.moving = false;
        this.breathPhase = this.exertion = this.onset = this.airTime = this.airGait = 0.0;
        this.time = this.phase = this.speed = this.forward = this.sideways = this.upSpeed = this.sprint = 0.0;
        this.fallingSpeed = this.fallDistance = this.impactEnergy = this.impactAge = 0.0;
        this.apex = Double.NaN;
        this.impacts = 0;
        this.bodyYaw = this.bodyPitch = this.headYaw = this.headPitch = 0.0;
        this.lagGain = 1.0;
        this.pitch.reset();
        this.yaw.reset();
        this.roll.reset();
        this.vertical.reset();
        this.lateral.reset();
    }

    public MotionModel.Pose update(MotionModel.Input in, double dt, CameraProfile profile, double intensity) {
        return this.update(in, dt, profile, intensity, intensity);
    }

    public MotionModel.Pose update(MotionModel.Input in, double dt, CameraProfile profile, double intensity, double inertia) {
        return this.update(in, dt, profile, intensity, inertia, 1.0, 1.0);
    }

    public MotionModel.Pose update(
        MotionModel.Input in, double dt, CameraProfile profile, double intensity, double inertia, double breathing, double impactAmount
    ) {
        return this.update(in, dt, profile, intensity, inertia, breathing, impactAmount, MotionContext.NONE);
    }

    public MotionModel.Pose update(
        MotionModel.Input in, double dt, CameraProfile profile, double intensity, double inertia, double breathing, double impactAmount, MotionContext context
    ) {
        if (profile == CameraProfile.FIELDTAPE && Double.isFinite(dt) && dt > 0.0) {
            dt = Math.min(dt, 0.1);
            int n = Math.max(1, (int)Math.ceil(dt * 120.0));
            double startYaw = this.initialized ? this.previousYaw : in.yaw;
            double startPitch = this.initialized ? this.previousPitch : in.pitch;
            double turn = wrap(in.yaw - startYaw);
            MotionModel.Pose result = MotionModel.Pose.ZERO;

            for (int j = 1; j <= n; j++) {
                double t = (double)j / n;
                MotionModel.Input sample = new MotionModel.Input(
                    in.speed,
                    in.sideways,
                    in.verticalSpeed,
                    startYaw + turn * t,
                    startPitch + (in.pitch - startPitch) * t,
                    in.grounded,
                    in.sprinting,
                    in.crouching,
                    in.freeFlight,
                    in.forward,
                    in.height
                );
                result = this.updateStep(sample, dt / n, profile, intensity, inertia, breathing, impactAmount, context);
            }

            return result;
        } else {
            return this.updateStep(in, dt, profile, intensity, inertia, breathing, impactAmount, context);
        }
    }

    private MotionModel.Pose updateStep(
        MotionModel.Input in, double dt, CameraProfile profile, double intensity, double inertia, double breathing, double impactAmount, MotionContext context
    ) {
        boolean body = profile == CameraProfile.FIELDTAPE;
        double directionGain = body ? this.directionStrength : 1.0;
        if (body && (context.water() || context.climbing())) {
            in = new MotionModel.Input(
                in.speed, in.sideways, in.verticalSpeed, in.yaw, in.pitch, in.grounded, in.sprinting, in.crouching, true, in.forward, in.height
            );
        }

        if (Double.isFinite(dt) && !(dt <= 0.0)) {
            dt = Math.min(dt, 0.05);
            if (!this.initialized) {
                this.previousYaw = in.yaw;
                this.previousPitch = in.pitch;
                this.grounded = in.grounded;
                this.free = in.freeFlight;
                this.bodyYaw = this.headYaw = in.yaw;
                this.bodyPitch = this.headPitch = in.pitch;
                this.apex = in.height;
                this.lagGain = in.freeFlight ? 0.35 : 1.0;
                this.initialized = true;
            }

            double hitScale = Compat.clamp(impactAmount, 0.0, 5.0);
            boolean nowMoving = in.speed > 0.4;
            if (body && nowMoving && !this.moving && in.grounded && !in.freeFlight) {
                this.onset = 1.0;
            }

            this.moving = nowMoving;
            if (!in.grounded && this.grounded && !in.freeFlight) {
                this.airTime = 0.0;
                this.airGait = Math.min(this.speed, 1.35);
            }

            if (!in.grounded) {
                this.airTime += dt;
            }

            if (in.freeFlight) {
                this.airTime = this.airGait = 0.0;
            }

            double turn = wrap(in.yaw - this.previousYaw);
            double tilt = in.pitch - this.previousPitch;
            double yawRate = Compat.clamp(turn / dt, -540.0, 540.0);
            double pitchRate = Compat.clamp(tilt / dt, -360.0, 360.0);
            this.headYaw += turn;
            this.headPitch += tilt;
            this.previousYaw = in.yaw;
            this.previousPitch = in.pitch;
            if (body) {
                double rateScale = 0.08 / Math.max(0.004, this.followDelay);
                double follow = (11.0 + 4.0 * Compat.clamp(in.speed / 4.3, 0.0, 1.0)) * rateScale;
                this.lagGain = this.lagGain + ((in.freeFlight ? 0.35 : 1.0) - this.lagGain) * -Math.expm1(-dt * 6.0);
                if (this.followDelay == 0.0) {
                    this.bodyYaw = this.headYaw;
                    this.bodyPitch = this.headPitch;
                } else {
                    this.bodyYaw = followLinear(
                        this.bodyYaw, this.headYaw, turn, (follow + 0.06 * Math.max(0.0, Math.abs(this.bodyYaw - this.headYaw) - 30.0)) / this.lagGain, dt
                    );
                    this.bodyPitch = followLinear(
                        this.bodyPitch,
                        this.headPitch,
                        tilt,
                        (14.0 * rateScale + 0.1 * Math.max(0.0, Math.abs(this.bodyPitch - this.headPitch) - 12.0)) / this.lagGain,
                        dt
                    );
                }
            } else {
                this.bodyYaw = this.headYaw + Compat.clamp(this.bodyYaw - this.headYaw, -0.45, 0.45) * Math.exp(-dt * 65.0);
                this.bodyPitch = this.headPitch + Compat.clamp(this.bodyPitch - this.headPitch, -0.3, 0.3) * Math.exp(-dt * 65.0);
            }

            if (in.freeFlight || this.free != in.freeFlight) {
                this.fallingSpeed = this.fallDistance = 0.0;
                this.apex = in.height;
                this.grounded = in.grounded;
            }

            this.free = in.freeFlight;
            if (!in.grounded && !this.free) {
                this.fallingSpeed = Math.max(this.fallingSpeed, -in.verticalSpeed);
                if (Double.isFinite(in.height)) {
                    this.apex = Double.isFinite(this.apex) ? Math.max(this.apex, in.height) : in.height;
                    this.fallDistance = Math.max(this.fallDistance, this.apex - in.height);
                } else {
                    this.fallDistance = this.fallDistance + Math.max(0.0, -in.verticalSpeed) * dt;
                }
            }

            if (in.grounded && !this.grounded && !this.free) {
                if (Double.isFinite(in.height) && Double.isFinite(this.apex)) {
                    this.fallDistance = Math.max(this.fallDistance, this.apex - in.height);
                }

                double impact = Compat.clamp(0.16 + 0.28 * Math.sqrt(Math.max(0.0, this.fallDistance)) + 0.025 * this.fallingSpeed, 0.15, 3.4);
                double variation = 0.94 + 0.06 * Math.sin(++this.impacts * 2.39996);
                this.impactEnergy = impact * hitScale;
                this.impactAge = 0.0;
                if (body) {
                    this.landing.start(impact, this.impacts, in.forward, hitScale);
                    this.vertical.velocity *= 0.25;
                    this.pitch.velocity *= 0.35;
                    this.roll.velocity *= 0.45;
                } else {
                    this.vertical.velocity -= impact * 0.14 * variation * hitScale;
                    this.pitch.velocity += impact * 2.5 * variation * hitScale;
                    this.roll.velocity = this.roll.velocity + impact * Math.sin(this.impacts * 2.39996 + this.phase * 0.2) * 1.2 * hitScale;
                    this.yaw.velocity = this.yaw.velocity + impact * Math.cos(this.impacts * 1.7) * 0.3 * hitScale;
                }
            }

            if (!in.grounded && this.grounded && in.verticalSpeed > 0.5 && !this.free) {
                this.vertical.velocity += (body ? 0.18 : 0.025) * hitScale;
                this.pitch.velocity -= (body ? 7.0 : 0.6) * hitScale;
                this.roll.velocity = this.roll.velocity + Math.sin(this.phase + this.impacts) * (body ? 1.8 : 0.25) * hitScale;
            }

            if (body) {
                this.bracing = this.recovery.update(in, context, this.fallDistance, dt * this.stabilizationSpeed) * Math.min(1.0, hitScale);
            }

            if (in.grounded) {
                this.fallingSpeed = this.fallDistance = 0.0;
                this.apex = in.height;
            }

            this.grounded = in.grounded;
            int steps = Math.max(1, (int)Math.ceil(dt * (body ? 120 : 240)));

            for (int i = 0; i < steps; i++) {
                double h = dt / steps;
                double smoothing = 1.0 - Math.exp(-h * 7.0);
                double f0 = this.forward;
                double s0 = this.sideways;
                double u0 = this.upSpeed;
                this.speed = this.speed + (Math.min(in.speed / 4.3, 1.7) - this.speed) * smoothing;
                this.forward = this.forward + (Compat.clamp(in.forward / 4.3, -2.5, 2.5) - this.forward) * smoothing;
                this.sideways = this.sideways + (Compat.clamp(in.sideways / 4.3, -2.5, 2.5) - this.sideways) * smoothing;
                this.upSpeed = this.upSpeed + (Compat.clamp(in.verticalSpeed, -45.0, 45.0) - this.upSpeed) * smoothing;
                this.sprint = this.sprint + ((in.sprinting ? 1 : 0) - this.sprint) * (1.0 - Math.exp(-h * 8.0));
                double fa = (this.forward - f0) / h;
                double sa = (this.sideways - s0) / h;
                double ua = (this.upSpeed - u0) / h;
                this.time += h;
                this.impactAge += h;
                double effort = Math.min(1.0, this.speed * (0.35 + 0.65 * this.sprint));
                if (body && context.water()) {
                    effort = Math.min(1.0, in.speed / 4.0 + Math.abs(this.upSpeed) * 0.08);
                }

                if (body) {
                    this.respiration.update(in, context, h);
                    this.breathPhase = this.respiration.phase();
                } else {
                    this.exertion = this.exertion + (effort - this.exertion) * (1.0 - Math.exp(-h * 0.55));
                    this.breathPhase = this.breathPhase + h * (1.35 + this.exertion * 0.65);
                }

                this.onset = this.onset * Math.exp(-h * 2.3);
                double lateralWeight = Math.abs(this.sideways) / Math.max(0.01, Math.abs(this.forward) + Math.abs(this.sideways));
                double forwardWeight = 1.0 - lateralWeight;
                if (!this.free) {
                    this.phase = this.phase
                        + h
                            * (in.crouching ? (body ? 4.6 : 6.5) : (body ? 6.0 + this.sprint * 2.6 : 9.4 + this.sprint * 2.4))
                            * Math.min(this.speed, 1.15)
                            * (this.forward < -0.1 ? 0.88 : 1.0)
                            * (body && !in.grounded ? Math.exp(-this.airTime * 2.0) : 1.0);
                }

                double airborneCarry = body ? this.airGait * 0.38 * Math.exp(-this.airTime * 1.35) : 0.0;
                double movement = this.free ? 0.0 : (in.grounded ? Math.min(this.speed, 1.35) : airborneCarry) * (in.crouching ? 0.5 : 1.0);
                double step = Math.sin(this.phase);
                double twice = Math.cos(this.phase * 2.0);
                double variation = 1.0 + 0.045 * Math.sin(this.phase * 0.47);
                double life = body
                    ? (1.0 - this.sprint) * (0.085 * smoothNoise(this.phase / Math.PI) + 0.04 * smoothNoise(this.phase / Math.PI * 0.37 + 7.0))
                    : 0.0;
                double gaitLife = 1.0 + life + (body ? 0.18 * this.onset * (1.0 - this.sprint) : 0.0);
                variation *= gaitLife;
                double fall = !in.grounded && !this.free ? Compat.clamp(-in.verticalSpeed / 20.0, -1.0, 1.8) : 0.0;
                double ringing = this.impactEnergy
                    * Math.exp(-this.impactAge * (6.5 - Math.min(this.impactEnergy, 3.0)))
                    * Math.min(1.0, this.impactAge * 25.0);
                double targetPitch;
                double targetRoll;
                double targetY;
                double targetX;
                if (body && context.water()) {
                    double drive = Math.min(1.4, in.speed / 3.5 + Math.abs(this.upSpeed) * 0.1);
                    this.swimPhase = this.swimPhase + h * (context.swimming() ? 3.8 + drive : 2.1 + drive * 0.7);
                    double stroke = Math.sin(this.swimPhase);
                    double strokeVariation = 1.0 + 0.09 * smoothNoise(this.swimPhase / Math.PI);
                    double sub = context.submerged() ? 0.78 : 1.0;
                    targetPitch = sub
                            * (0.075 * Math.sin(this.time * 1.1) + drive * (context.swimming() ? 0.3 : 0.2) * Math.cos(this.swimPhase * 2.0) * strokeVariation)
                        - this.upSpeed * 0.045
                        - fa * 0.025;
                    targetRoll = sub * (0.11 * Math.sin(this.time * 0.8) + drive * (context.swimming() ? 0.65 : 0.36) * stroke * strokeVariation)
                        - sa * 0.045
                        - yawRate * 8.0E-4;
                    targetY = 0.0035 * Math.sin(this.time * 1.2) + drive * 0.004 * Math.cos(this.swimPhase * 2.0) - Compat.clamp(ua, -10.0, 10.0) * 5.0E-4;
                    targetX = drive * 0.004 * stroke - sa * 7.0E-4;
                } else if (body && context.climbing()) {
                    this.climbPhase = this.climbPhase + Math.abs(this.upSpeed) * h * 7.0;
                    double climb = Math.min(1.0, Math.abs(this.upSpeed));
                    targetPitch = climb * 0.22 * Math.cos(this.climbPhase * 2.0) - this.upSpeed * 0.055;
                    targetRoll = climb * 0.19 * Math.sin(this.climbPhase);
                    targetY = -climb * 0.003 * Math.cos(this.climbPhase * 2.0);
                    targetX = climb * 0.0015 * Math.sin(this.climbPhase);
                } else if (this.free) {
                    double airflow = Math.min(1.5, in.speed / 15.0);
                    targetPitch = -fa * 0.13 - this.upSpeed * 0.025 + Math.sin(this.time * 2.1) * 0.045 + Math.sin(this.time * 10.3) * airflow * 0.045;
                    targetRoll = -sa * 0.14 - this.sideways * 0.12 - yawRate * 0.0014 + Math.sin(this.time * 1.7) * 0.05;
                    targetY = -Compat.clamp(ua, -20.0, 20.0) * 3.5E-4 + Math.sin(this.time * 1.6) * 0.002;
                    targetX = -sa * 9.0E-4 + Math.sin(this.time * 1.3) * 0.001;
                } else {
                    double runBeat = twice + this.sprint * (0.22 * Math.sin(this.phase * 3.0 + 0.5));
                    targetPitch = movement
                            * ((0.38 + this.sprint * 0.22) * runBeat * forwardWeight + 0.1 * twice * lateralWeight)
                            * variation
                            * (this.forward < -0.1 ? -0.65 : 1.0)
                        - fa * 0.065 * directionGain
                        + (body ? 0.0 : fall * 0.4)
                        + Math.sin(this.time * 1.55) * 0.055
                        + (body ? 0.0 : ringing * Math.sin(this.impactAge * 29.0) * 0.12);
                    targetRoll = movement
                            * (
                                (0.63 + (body ? 0.025 : 0.0) * (1.0 - this.sprint) + this.sprint * 0.32) * step * forwardWeight
                                    + (body ? 0.335 : 0.3) * twice * lateralWeight * Math.signum(this.sideways)
                            )
                            * gaitLife
                        - this.sideways * 0.36
                        - sa * 0.035 * directionGain
                        - yawRate * 0.004
                        + (body ? 0.0 : ringing * Math.sin(this.impactAge * 23.0 + this.impacts) * 0.22);
                    targetY = (twice - 0.15) * movement * (0.009 + this.sprint * 0.004) * (1.0 - 0.45 * lateralWeight) + Math.sin(this.time * 1.7) * 0.0014;
                    targetX = movement * (step * 0.0035 * forwardWeight + Math.sin(this.phase * 2.0) * 0.005 * lateralWeight) - sa * 7.0E-4 * directionGain;
                    if (body && in.grounded) {
                        double heel = Math.exp(-Math.pow(Math.sin(this.phase) * 4.5, 2.0)) - 0.13;
                        double contactVariation = 1.0 + 0.12 * smoothNoise(this.phase / Math.PI + 0.2);
                        targetPitch += movement * heel * (0.18 + 0.28 * this.sprint) * contactVariation;
                        targetY -= movement * heel * (0.002 + 0.003 * this.sprint) * contactVariation;
                    }
                }

                if (body && in.grounded && !this.free && !context.water() && !context.climbing()) {
                    targetPitch -= Math.tanh(fa / 6.0) * 0.22 * this.sprint * directionGain;
                    targetRoll -= Math.tanh(sa / 6.0) * 0.3 * this.sprint * directionGain;
                    targetX -= Math.tanh(sa / 6.0) * 0.0015 * this.sprint * directionGain;
                }

                double targetYaw = (this.free ? 0.0 : step * movement * 0.1) - yawRate * 7.0E-4;
                if (body && !in.grounded && !this.free && in.verticalSpeed < -3.0) {
                    double air = Compat.clamp((this.airTime - 0.25) / 1.5, 0.0, 1.0) * Math.min(1.0, this.fallingSpeed / 24.0);
                    targetPitch += air * (0.075 * Math.sin(this.time * 3.1) + 0.025 * Math.sin(this.time * 4.7));
                    targetRoll += air * 0.09 * Math.sin(this.time * 2.4 + this.phase);
                }

                if (body && !this.free) {
                    double warm = Compat.clamp(this.time / 0.6, 0.0, 1.0);
                    warm = warm * warm * (3.0 - 2.0 * warm);
                    double breath = Compat.clamp(breathing, 0.0, 5.0) * this.respiration.amplitude() * warm;
                    double depth = 1.0 + 0.12 * smoothNoise(this.time * 0.19 + 17.0);
                    double chest = chestExpansion(this.breathPhase);
                    double laggedChest = chestExpansion(this.breathPhase - 0.18);
                    double balance = (1.0 - 0.65 * Math.min(1.0, this.speed)) * (in.grounded ? 1.0 : 0.25);
                    double sway = smoothNoise(this.time * 0.38 + 53.0);
                    double settle = smoothNoise(this.time * 0.21 + 79.0);
                    targetPitch += breath * (0.13 * chest * depth + 0.009 * settle * balance) - Math.sin(this.time * 1.55) * 0.055;
                    targetRoll += breath * (0.018 * laggedChest * depth + 0.012 * sway * balance);
                    targetYaw += breath * (0.009 * laggedChest + 0.009 * settle * balance);
                    targetY += breath * (0.0035 * laggedChest * depth + 2.5E-4 * settle * balance) - Math.sin(this.time * 1.7) * 0.0014;
                    targetX += breath * (5.0E-4 * laggedChest + 4.5E-4 * sway * balance);
                    double hands = breath * Compat.clamp(intensity, 0.0, 5.0);
                    this.handBreathing = hands == 0.0
                        ? MotionModel.Pose.ZERO
                        : new MotionModel.Pose(
                            Compat.clamp(hands * 0.045 * laggedChest, -0.35, 0.35),
                            0.0,
                            Compat.clamp(hands * 0.012 * sway, -0.12, 0.12),
                            Compat.clamp(hands * 0.0018 * laggedChest, -0.018, 0.018),
                            Compat.clamp(hands * 2.5E-4 * sway, -0.003, 0.003)
                        );
                } else if (body) {
                    this.handBreathing = MotionModel.Pose.ZERO;
                }

                targetPitch -= pitchRate * 0.0013;
                if (!body) {
                    targetPitch *= 0.09;
                    targetRoll *= 0.055;
                    targetYaw *= 0.05;
                    targetY *= 0.14;
                    targetX *= 0.09;
                }

                boolean exact = body || this.stabilizationSpeed != 1.0;
                this.pitch.step(targetPitch, (body ? 23 : 28) * this.stabilizationSpeed, 0.8, h, exact);
                this.yaw.step(targetYaw, 22.0 * this.stabilizationSpeed, 0.9, h, exact);
                this.roll.step(targetRoll, (body ? 22 : 30) * this.stabilizationSpeed, 0.84, h, exact);
                this.vertical.step(targetY, 26.0 * this.stabilizationSpeed, 0.72, h, exact);
                this.lateral.step(targetX, 20.0 * this.stabilizationSpeed, 0.86, h, exact);
            }

            if (body) {
                this.landing.advance(dt * this.stabilizationSpeed);
                this.extra = this.situations.update(in, context, dt, hitScale, directionGain);
            }

            return this.composed(in, intensity, inertia, body);
        } else {
            return this.composed(in, intensity, inertia, body);
        }
    }

    private MotionModel.Pose composed(MotionModel.Input in, double intensity, double inertia, boolean body) {
        MotionModel.Pose p = this.pose(in, intensity, inertia, body);
        if (!body) {
            return p;
        } else {
            double a = Compat.clamp(intensity, 0.0, 5.0);
            MotionModel.Pose hit = this.landing.pose();
            return new MotionModel.Pose(
                p.pitch + (Compat.clamp(this.extra.pitch, -1.5, 1.5) + hit.pitch) * a,
                p.yaw + (Compat.clamp(this.extra.yaw, -0.5, 0.5) + hit.yaw) * a,
                Compat.clamp(p.roll + (Compat.clamp(this.extra.roll, -1.5, 1.5) + hit.roll) * a, -3.0 * a, 3.0 * a),
                Compat.clamp(p.vertical + (Compat.clamp(this.extra.vertical, -0.035, 0.035) + hit.vertical) * a, -0.13 * a, 0.055 * a)
                    + this.bracing * Math.min(2.0, a),
                Compat.clamp(p.lateral + Compat.clamp(this.extra.lateral, -0.015, 0.015) * a, -0.025 * a, 0.025 * a)
            );
        }
    }

    private MotionModel.Pose pose(MotionModel.Input in, double intensity, double inertia, boolean body) {
        double amount = Compat.clamp(intensity, 0.0, 5.0);
        double lag = Compat.clamp(inertia, 0.0, 5.0) * (body ? 1.0 : (in.freeFlight ? 0.35 : 1.0));
        if (amount == 0.0 && lag == 0.0) {
            this.lookInertia = MotionModel.Pose.ZERO;
            return MotionModel.Pose.ZERO;
        } else {
            double yawLimit = 6.0 + Math.max(0.0, this.followDelay - 0.08) * 30.0;
            double pitchLimit = 3.0 + Math.max(0.0, this.followDelay - 0.08) * 12.0;
            this.lookInertia = new MotionModel.Pose(
                body ? pitchLimit * Math.tanh((this.bodyPitch - this.headPitch) * lag * 0.35 / pitchLimit) : (this.bodyPitch - this.headPitch) * lag,
                body ? yawLimit * Math.tanh((this.bodyYaw - this.headYaw) * lag * 0.35 / yawLimit) : (this.bodyYaw - this.headYaw) * lag,
                0.0,
                0.0,
                0.0
            );
            return new MotionModel.Pose(
                Compat.clamp(this.pitch.value, -5.0, 5.0) * amount + this.lookInertia.pitch(),
                Compat.clamp(this.yaw.value, -2.0, 2.0) * amount + this.lookInertia.yaw(),
                Compat.clamp(this.roll.value, -5.0, 5.0) * amount,
                Compat.clamp(this.vertical.value, -0.13, 0.055) * amount,
                Compat.clamp(this.lateral.value, -0.025, 0.025) * amount
            );
        }
    }

    private static double followLinear(double current, double target, double delta, double rate, double dt) {
        double k = rate * dt;
        double gain = -Math.expm1(-k);
        double ramp = k < 1.0E-4 ? k * 0.5 - k * k / 6.0 : 1.0 - gain / k;
        return current + (target - delta - current) * gain + delta * ramp;
    }

    private static double chestExpansion(double phase) {
        double cycle = phase / (Math.PI * 2);
        cycle -= Math.floor(cycle);
        double expansion = cycle < 0.38 ? smootherStep(cycle / 0.38) : (cycle < 0.93 ? 1.0 - smootherStep((cycle - 0.38) / 0.55) : 0.0);
        return 2.0 * expansion - 0.93;
    }

    private static double smootherStep(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double smoothNoise(double phase) {
        double index = Math.floor(phase);
        double t = phase - index;
        t = t * t * (3.0 - 2.0 * t);
        double a = Math.sin(index * 12.9898 + 3.1) * 43758.5453;
        double b = Math.sin((index + 1.0) * 12.9898 + 3.1) * 43758.5453;
        return ((a - Math.floor(a)) * (1.0 - t) + (b - Math.floor(b)) * t) * 2.0 - 1.0;
    }

    public static double wrap(double degrees) {
        return degrees - Math.floor((degrees + 180.0) / 360.0) * 360.0;
    }

    public record Input(
        double speed,
        double sideways,
        double verticalSpeed,
        double yaw,
        double pitch,
        boolean grounded,
        boolean sprinting,
        boolean crouching,
        boolean freeFlight,
        double forward,
        double height
    ) {
        public Input(
            double speed,
            double sideways,
            double verticalSpeed,
            double yaw,
            double pitch,
            boolean grounded,
            boolean sprinting,
            boolean crouching,
            boolean freeFlight
        ) {
            this(
                speed,
                sideways,
                verticalSpeed,
                yaw,
                pitch,
                grounded,
                sprinting,
                crouching,
                freeFlight,
                Math.sqrt(Math.max(0.0, speed * speed - sideways * sideways)),
                Double.NaN
            );
        }
    }

    public record Pose(double pitch, double yaw, double roll, double vertical, double lateral) {
        public static final MotionModel.Pose ZERO = new MotionModel.Pose(0.0, 0.0, 0.0, 0.0, 0.0);
    }

    private static final class Spring {
        double value;
        double velocity;

        void step(double target, double frequency, double damping, double dt, boolean exact) {
            if (!exact) {
                this.velocity = this.velocity + ((target - this.value) * frequency * frequency - 2.0 * damping * frequency * this.velocity) * dt;
                this.value = this.value + this.velocity * dt;
            } else {
                double old = this.value - target;
                double decay = Math.exp(-damping * frequency * dt);
                double w = frequency * Math.sqrt(1.0 - damping * damping);
                double c = Math.cos(w * dt);
                double s = Math.sin(w * dt);
                this.value = target + decay * (old * c + (this.velocity + damping * frequency * old) * s / w);
                this.velocity = decay * (this.velocity * c - (damping * frequency * this.velocity + frequency * frequency * old) * s / w);
            }
        }

        void reset() {
            this.value = this.velocity = 0.0;
        }
    }
}
