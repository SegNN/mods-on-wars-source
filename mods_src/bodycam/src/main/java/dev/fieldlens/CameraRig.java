package dev.fieldlens;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class CameraRig {
    private final MotionModel motion = new MotionModel();
    private final LooseMount looseMount = new LooseMount();
    private final InterferenceModel interference = new InterferenceModel(System.nanoTime());
    private final BodyInterference bodyInterference = new BodyInterference(System.nanoTime());
    private long lastNanos;
    private Object previousPlayer;
    private Object previousLevel;
    private Vec3 previousPosition;
    private CameraProfile previousProfile;
    public MotionModel.Pose pose = MotionModel.Pose.ZERO;
    public InterferenceModel.Event event = new InterferenceModel.Event(0, 0.0, 0.0);
    public double seconds;
    public double exposure = 1.0;
    public double opticalFov = 90.0;
    public double burning;
    public double bodyCompression;
    public MotionModel.Pose handBreathing = MotionModel.Pose.ZERO;
    public MotionModel.Pose lookInertia = MotionModel.Pose.ZERO;
    public final SensorModel sensor = new SensorModel();
    public long generation;
    public final WetLensModel wet = new WetLensModel(System.nanoTime());
    private final LensThermalModel thermal = new LensThermalModel();
    private double lastWetYaw;
    private double lastWetVertical;
    private boolean lastInWater;
    private boolean wetOrientationInitialized;
    private boolean lensSubmerged;
    private boolean wetEnabled;
    private double lastWaterVelocity;
    private final AimDepth aimDepth = new AimDepth();
    private double aimSampleClock;
    private double aimSampleDistance = 64.0;
    private long aimTick = Long.MIN_VALUE;
    private Vec3 aimOrigin = Vec3.ZERO;
    private float aimYaw;
    private float aimPitch;
    private boolean wasActive;
    public Vec3 aimPoint = Vec3.ZERO;
    public Vec3 mountOffset = Vec3.ZERO;

    public void update(float partialTicks, Vec3 renderedEye, float renderedYaw, float renderedPitch) {
        OpticalMotion.clear();
        long now = System.nanoTime();
        if (!FieldLens.active()) {
            if (this.wasActive) {
                this.reset();
            }

            this.lastNanos = now;
            this.wasActive = false;
        } else {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            CameraProfile profile = FieldLens.profile();
            if (this.previousPlayer != p
                || this.previousLevel != mc.level
                || this.previousProfile != profile
                || this.previousPosition != null && this.previousPosition.distanceToSqr(p.position()) > 64.0) {
                this.reset();
            }

            this.previousPlayer = p;
            this.previousLevel = mc.level;
            this.previousProfile = profile;
            this.previousPosition = p.position();
            this.wasActive = true;
            double elapsed = this.lastNanos != 0L && !mc.isPaused() ? Math.max(0.0, (now - this.lastNanos) / 1.0E9) : 0.0;
            double dt = profile == CameraProfile.FIELDTAPE
                ? (elapsed > 0.05 ? 0.016666666666666666 : Math.min(elapsed, 0.03333333333333333))
                : Math.min(elapsed, 0.05);
            this.lastNanos = now;
            this.seconds += dt;
            boolean body = profile == CameraProfile.FIELDTAPE;
            float viewYaw = body ? renderedYaw : p.getYRot();
            float viewPitch = body ? renderedPitch : p.getXRot();
            if (body) {
                Vec3 direction = Vec3.directionFromRotation(renderedPitch, renderedYaw);
                Vec3 end = renderedEye.add(direction.scale(GunCompatibility.holdingGun() ? 128.0 : 6.0));
                if (this.aimTick != mc.level.getGameTime()
                    || this.aimOrigin.distanceToSqr(renderedEye) > 1.0E-8
                    || Math.abs(MotionModel.wrap(renderedYaw - this.aimYaw)) + Math.abs(renderedPitch - this.aimPitch) > 0.001) {
                    this.aimTick = mc.level.getGameTime();
                    this.aimOrigin = renderedEye;
                    this.aimYaw = renderedYaw;
                    this.aimPitch = renderedPitch;
                    BlockHitResult hit = mc.level.clip(new ClipContext(renderedEye, end, Block.OUTLINE, Fluid.NONE, p));
                    this.aimSampleDistance = hit.getType() == Type.MISS ? 64.0 : renderedEye.distanceTo(hit.getLocation());
                }

                double distance = this.aimSampleDistance;
                if (mc.hitResult instanceof EntityHitResult entityHit) {
                    Entity entity = entityHit.getEntity();
                    AABB box = entity.getBoundingBox().move(entity.getPosition(partialTicks).subtract(entity.position()));
                    Optional<Vec3> intersection = box.clip(renderedEye, end);
                    if (intersection.isPresent()) {
                        distance = Math.min(distance, renderedEye.distanceTo(intersection.get()));
                    }
                }

                this.aimPoint = renderedEye.add(
                    direction.scale(this.aimDepth.update(distance, dt, WeaponDynamicsBridge.installed() && GunCompatibility.holdingGun() ? 0.065 : 0.014))
                );
            }

            Vec3 velocity = p.getDeltaMovement().scale(20.0);
            double vx = Compat.clamp((p.getX() - p.xo) * 20.0, -15.0, 15.0);
            double vz = Compat.clamp((p.getZ() - p.zo) * 20.0, -15.0, 15.0);
            double yaw = Math.toRadians(viewYaw);
            boolean free = p.isFallFlying() || p.isSwimming() || p.getAbilities().flying || p.isPassenger();
            this.motion.setDirectionStrength(FieldLens.settings().directionLean);
            this.motion.setStabilizationSpeed(FieldLens.settings().stabilizationSpeed);
            this.motion.setFollowDelay(WeaponDynamicsBridge.independentAim() ? 0.0 : FieldLens.settings().followDelay);
            this.pose = this.motion
                .update(
                    new MotionModel.Input(
                        Math.hypot(vx, vz),
                        vx * Math.cos(yaw) + vz * Math.sin(yaw),
                        velocity.y,
                        viewYaw,
                        viewPitch,
                        p.onGround(),
                        p.isSprinting(),
                        p.isCrouching(),
                        free,
                        vz * Math.cos(yaw) - vx * Math.sin(yaw),
                        p.getY()
                    ),
                    dt,
                    profile,
                    FieldLens.settings().motion,
                    FieldLens.settings().inertia,
                    FieldLens.settings().breathing,
                    FieldLens.settings().impacts,
                    new MotionContext(p.isInWater(), p.isUnderWater(), p.isSwimming(), p.onClimbable(), p.hurtTime)
                );
            double loose = this.looseMount
                .update(
                    body && FieldLens.settings().looseMount, viewYaw, dt, FieldLens.settings().looseMountStrength, FieldLens.settings().looseMountReturnSpeed
                );
            if (loose != 0.0) {
                this.pose = new MotionModel.Pose(this.pose.pitch(), this.pose.yaw(), this.pose.roll() + loose, this.pose.vertical(), this.pose.lateral());
            }

            this.bodyCompression = this.motion.bracing();
            this.lookInertia = this.motion.lookInertia();
            this.handBreathing = this.motion.handBreathing();
            CameraAddons.update(Math.min(elapsed, 0.1));
            this.pose = CameraAddons.pose(WeaponDynamicsBridge.update(renderedEye, renderedYaw, renderedPitch, Math.min(elapsed, 0.1), this.pose));
            if (body) {
                boolean low = p.isVisuallySwimming() || p.isFallFlying() || p.getEyeHeight() < 0.8;
                double drop = low ? 0.0 : profile.drop * FieldLens.settings().height * 1.0 * (p.isCrouching() ? 0.65 : 1.0);
                double mountYaw = Math.toRadians(renderedYaw);
                double vertical = low && p.isInWater() ? this.pose.vertical() * 0.6 : (low ? 0.0 : this.pose.vertical());
                drop *= 1.0 - GunCompatibility.adsWeight();
                this.mountOffset = new Vec3(Math.cos(mountYaw) * this.pose.lateral(), -drop + vertical, Math.sin(mountYaw) * this.pose.lateral());
            }

            if (PresentationFeatures.EXPERIMENTAL) {
                this.mountOffset = CameraAddons.mount(this.mountOffset, renderedYaw, renderedPitch);
                this.event = profile == CameraProfile.FIELDTAPE
                    ? this.bodyInterference.update(dt, FieldLens.config.interferenceEnabled ? FieldLens.settings().interference : 0.0)
                    : this.interference.update(dt, FieldLens.settings().interference);
            }

            if (profile == CameraProfile.FIELDTAPE) {
                double fireTarget = p.isOnFire() && !p.isInWater() ? 1.0 : 0.0;
                this.burning = this.burning + (fireTarget - this.burning) * -Math.expm1(-dt * (fireTarget > this.burning ? 9 : 5));
                LensConfig.ProfileSettings settings = FieldLens.settings();
                if (!settings.waterDrops && (!settings.postProcessing || !settings.colorGrade)) {
                    SolarLens.reset();
                } else {
                    SolarLens.update(dt);
                }

                this.sensor.sunlight(SolarLens.metering());
                this.sensor.update(dt);
                this.exposure = this.sensor.exposure;
                if (settings.waterDrops || settings.condensation > 0.0) {
                    this.wet.effects(settings.waterDrops, settings.condensation);
                    this.wetEnabled = true;
                    double waterDt = WaterContact.stepSeconds(elapsed);
                    Vec3 lens = renderedEye.add(this.mountOffset);
                    BlockPos lensBlock = BlockPos.containing(lens);
                    FluidState fluid = mc.level.getFluidState(lensBlock);
                    double depth = lensBlock.getY() + fluid.getHeight(mc.level, lensBlock) - lens.y;
                    this.lensSubmerged = fluid.is(FluidTags.WATER) && depth > (this.lensSubmerged ? -0.008 : 0.008);
                    double rain = mc.level.isRainingAt(BlockPos.containing(p.getEyePosition())) ? mc.level.getRainLevel(1.0F) : 0.0;
                    double rate = waterDt > 0.0 && this.wetOrientationInitialized
                        ? Compat.clamp(MotionModel.wrap(renderedYaw + this.pose.yaw() - this.lastWetYaw) / waterDt, -540.0, 540.0)
                        : 0.0;
                    double shake = waterDt > 0.0 ? Math.abs(this.pose.vertical() - this.lastWetVertical) / waterDt * 0.8 : 0.0;
                    double sky = SolarLens.heat;
                    double drying = this.thermal
                        .update(sky, mc.level.getRainLevel(1.0F), Math.hypot(vx, vz) / 5.0, this.lensSubmerged, this.wet.film(), waterDt);
                    this.wet
                        .update(
                            new WetLensModel.Input(
                                this.lensSubmerged,
                                rain,
                                OpticalMotion.pose(this.pose).roll(),
                                renderedPitch + this.pose.pitch(),
                                rate,
                                shake,
                                drying,
                                (double)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight())
                            ),
                            waterDt
                        );
                    if (waterDt > 0.0 && this.wetOrientationInitialized && p.isInWater() && !this.lastInWater && !this.lensSubmerged) {
                        BlockPos feetBlock = p.blockPosition();
                        FluidState feetFluid = mc.level.getFluidState(feetBlock);
                        if (feetFluid.is(FluidTags.WATER)) {
                            double gap = lens.y - feetBlock.getY() - feetFluid.getHeight(mc.level, feetBlock);
                            double strength = WaterContact.splashStrength(
                                true, false, Math.max(0.0, -Math.min(this.lastWaterVelocity, velocity.y)), Math.hypot(vx, vz), gap
                            );
                            this.wet.splash(strength, (double)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()));
                        }
                    }
                } else if (this.wetEnabled || this.wet.visible()) {
                    this.wet.reset();
                    this.thermal.reset();
                    this.lensSubmerged = false;
                    this.wetOrientationInitialized = false;
                    this.wetEnabled = false;
                }

                this.lastWetYaw = renderedYaw + this.pose.yaw();
                this.wetOrientationInitialized = true;
                this.lastWetVertical = this.pose.vertical();
                this.lastInWater = p.isInWater();
                this.lastWaterVelocity = velocity.y;
            } else {
                float light = mc.level.getMaxLocalRawBrightness(p.blockPosition()) / 15.0F;
                double target = 0.94 + (1.0F - light) * 0.12;
                this.exposure = this.exposure + (target - this.exposure) * (1.0 - Math.exp(-dt * 2.2));
            }
        }
    }

    public void reset() {
        this.aimTick = Long.MIN_VALUE;
        this.aimDepth.reset();
        this.aimPoint = Vec3.ZERO;
        this.aimSampleClock = 0.0;
        this.aimSampleDistance = 64.0;
        this.wasActive = false;
        this.mountOffset = Vec3.ZERO;
        this.generation++;
        this.thermal.reset();
        this.sensor.reset();
        this.wet.reset();
        SolarLens.reset();
        this.lastWetYaw = this.lastWetVertical = this.lastWaterVelocity = 0.0;
        this.lastInWater = this.wetOrientationInitialized = this.lensSubmerged = this.wetEnabled = false;
        this.looseMount.reset();
        this.motion.reset();
        this.interference.reset();
        this.bodyInterference.reset();
        this.pose = MotionModel.Pose.ZERO;
        this.event = new InterferenceModel.Event(0, 0.0, 0.0);
        this.lastNanos = 0L;
        this.previousPlayer = this.previousLevel = null;
        this.previousPosition = null;
        this.previousProfile = null;
        this.seconds = 0.0;
        this.exposure = 1.0;
        this.opticalFov = 90.0;
        this.burning = this.bodyCompression = 0.0;
        this.handBreathing = this.lookInertia = MotionModel.Pose.ZERO;
    }
}
