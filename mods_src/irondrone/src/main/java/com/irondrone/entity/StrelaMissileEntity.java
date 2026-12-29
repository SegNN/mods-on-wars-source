package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.KillLog;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class StrelaMissileEntity extends Entity implements GeoEntity, LightSource, MunitionChunkLoader.Carried {
    private boolean carried;
    public static final StrelaMissileEntity.Flight STRELA = slowed(
        new StrelaMissileEntity.Flight(1.5, 26.0, 24.0, 0.9, 0.03, 45, 80, Math.toRadians(10.0), 3.0, 0.4F, 1.05625, 0.4F, Signature.Seeker.HEAT, 20.75, 1.3F)
    );
    public static final double SLOWER = 2.0;
    private static final byte EVENT_BURST = 80;
    private static final double PASSED = 40.0;
    private static final double DRAWING_AWAY = 3.0;
    private static final double SEEKER_CONE = Math.toRadians(60.0);
    private static final int FLIES_ON = 20;
    private static final int MISSED_LIFE = 600;
    private static final int TURN_OVER = 20;
    private static final double BEHIND_IT = Math.toRadians(90.0);
    private static final double VERTICAL = Math.sin(Math.toRadians(60.0));
    private double launchClimb = Double.NaN;
    private static final int TIP_TICKS = 6;
    private static final double TIP_RATE = Math.toRadians(6.0);
    private static final double TIP_MOST = Math.toRadians(40.0);
    @Nullable
    private Vec3 thrownAlong;
    private static final double DRIFT_TURN = Math.toRadians(1.2);
    private static final int BOOSTED = 8;
    private static final double TERMINAL = 40.0;
    private static final double TERMINAL_TURN = 2.5;
    private static final double NEAR_PASS = 3.0;
    private static final double WIDE_MIN = 11.0;
    private static final double WIDE_MAX = 20.0;
    public static final int EJECT_TICKS = 3;
    public static final int EJECT_LIT = 6;
    private static final double EJECT_SAG = 0.025;
    private static final byte EVENT_TUBE = 81;
    private static final double COAST_DRAG = 0.012;
    private static final double SLOWEST = 0.6;
    private static final double SAG = 0.03;
    private static final double COAST_TURN = 0.4;
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(StrelaMissileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_COLD = SynchedEntityData.defineId(StrelaMissileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double DECOY_RANGE = 160.0;
    private static final double DECOY_CONE = Math.toRadians(30.0);
    private static final float DECOY_ODDS = 0.1F;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int targetId = -1;
    private final Set<Integer> judged = new HashSet<>();
    @Nullable
    private Entity shooter;
    public static final Set<StrelaMissileEntity> FLYING = Collections.newSetFromMap(new WeakHashMap<>());
    private double speed;
    private double railSpeed = -1.0;
    private boolean missed;
    private boolean sighted;
    private int unguided = -1;
    private boolean lost;
    private Vec3 drift = Vec3.ZERO;
    private double closest = Double.MAX_VALUE;
    private double aimError = -1.0;
    private Vec3 errorAxis = Vec3.ZERO;
    @Nullable
    private Vec3 missOffset;
    private static final int SNAPS = 16;
    private static final int MOST_SKIPPED = 4;
    private static final int LIT_SETTLED = 8;
    private static final double SAME_PLACE = 1.0E-4;
    private static final double BEHIND = -0.5;
    private static final double CURVED = 2.0;
    private static final double PACE_EASE = 0.02;
    private static final double SLACK = 1.0;
    private static final double CATCH_UP = 0.1;
    private static final double MOST_SLOW = 0.3;
    private static final double MOST_FAST = 0.5;
    private static final double JUMP = 10.0;
    private static final int STALL = 15;
    private static final int CARRIED_ON = 2;
    private static final double AHEAD = 17.0;
    private final Vec3[] snaps = new Vec3[16];
    private int received;
    private double clock = -1.0;
    private int arrived;
    private double pace = 1.0;
    private int silent;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private int waited;
    private boolean fromSave;
    @Nullable
    public Object clientMotorSound;
    private boolean burst;
    private static final double LIFT_FROM = 0.3;
    protected static final float SMALLER_FIRE = 0.6F;
    private static final int DOWN = 0;
    private static final int CRIPPLED = 1;
    private static final int SHRUGGED = 2;
    private static final float BALLISTIC_LETHAL = 0.6F;
    private static final float BALLISTIC_DOWNED = 0.6F;
    private static final double SWING = 5.0;
    private Vec3 spin = Vec3.ZERO;
    private static final double LOFT = 0.18;
    private static final double LOFT_FROM = 300.0;
    private static final double LOFT_DOWN = 200.0;
    private double loftFrom = -1.0;
    private static final double HAND_OFF_KEPT = 0.85;
    private static final double STEEP_HEADING = 0.08;
    private static final double STEEP_BLEND = 0.4;
    @Nullable
    private Vec3 handedFrom;
    private Vec3 handOff = Vec3.ZERO;
    private Vec3 handedStep = Vec3.ZERO;
    private double speedHint = -1.0;
    @Nullable
    private static Vec3 lastWarhead;
    private float killOdds = -1.0F;
    private float missOdds = -1.0F;
    private static final float EJECT_IGNITE = 0.22F;
    private static final double TUBE_BACK = 1.8;
    private static final RawAnimation FLIGHT = RawAnimation.begin().thenPlay("animation.strela10_missile.launch").thenLoop("animation.strela10_missile.fly");

    public static StrelaMissileEntity.Flight slowed(StrelaMissileEntity.Flight f) {
        return new StrelaMissileEntity.Flight(
            f.launchSpeed(),
            f.maxSpeed() / 2.0,
            f.coastSpeed() / 2.0,
            f.boost() / 2.0,
            f.drag() / 2.0,
            (int)Math.round(f.burnTicks() * 2.0),
            (int)Math.round(f.lifeTicks() * 2.0),
            f.turnRate(),
            f.fuseRange(),
            f.killProbability(),
            f.nozzle(),
            f.missChance(),
            f.seeker(),
            f.fastest(),
            f.warhead(),
            f.start()
        );
    }

    private boolean unseen() {
        double reach = ((ServerLevel)this.level()).getServer().getPlayerList().getViewDistance() * 16.0;

        for (Player p : this.level().players()) {
            if (p.distanceToSqr(this) < reach * reach) {
                return false;
            }
        }

        return true;
    }

    public StrelaMissileEntity(EntityType<? extends StrelaMissileEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static double flightTicks(double distance) {
        return flightTicks(STRELA, distance);
    }

    public static double flightTicks(StrelaMissileEntity.Flight f, double distance) {
        double speed = f.launchSpeed();
        double flown = 0.0;

        for (int t = 0; t < f.lifeTicks(); t++) {
            speed = nextSpeed(f, t, speed);
            if (flown + speed >= distance) {
                return t + (distance - flown) / speed;
            }

            flown += speed;
        }

        return f.lifeTicks();
    }

    private static int liftOff(StrelaMissileEntity.Flight f) {
        return Mth.clamp(f.burnTicks() / 6, 6, 24);
    }

    private static double nextSpeed(StrelaMissileEntity.Flight f, int t, double speed) {
        StrelaMissileEntity.Start s = f.start();
        if (t < s.lit()) {
            return s.cold() ? s.thrown(t) : f.launchSpeed();
        } else if (t < s.lit() + f.burnTicks()) {
            double lit = smooth(0.0, 1.0, (double)(t - s.lit() + 1) / liftOff(f));
            return Math.min(f.maxSpeed(), speed + f.boost() * (s.from() + (1.0 - s.from()) * lit));
        } else {
            return Math.max(f.coastSpeed() * 0.6, speed * 0.988 - f.drag());
        }
    }

    protected StrelaMissileEntity.Flight flight() {
        return STRELA;
    }

    protected float trailThickness() {
        return 1.3F;
    }

    protected float motorSize() {
        return 0.6F;
    }

    public boolean torchFlame() {
        return true;
    }

    protected RawAnimation flightAnimation() {
        return FLIGHT;
    }

    @Nullable
    public UUID ownerId() {
        if (this.shooter instanceof AirDefence site) {
            return site.owner();
        } else if (this.shooter instanceof DroneOperatorEntity man) {
            return man.owner();
        } else {
            return this.shooter instanceof Player p ? p.getUUID() : null;
        }
    }

    public void setShooter(@Nullable Entity shooter) {
        this.shooter = shooter;
    }

    public void fireFrom(Vec3 pos, Vec3 dir, @Nullable Entity target, double jetSpeed) {
        this.fire(pos, dir, target);
        this.railSpeed = Math.max(this.flight().launchSpeed(), jetSpeed);
        this.speed = this.railSpeed;
        this.setDeltaMovement(dir.normalize().scale(this.speed));
    }

    public void fire(Vec3 pos, Vec3 dir, @Nullable Entity target) {
        float yaw = 0.0F;
        if (target != null && (target.getX() - pos.x) * (target.getX() - pos.x) + (target.getZ() - pos.z) * (target.getZ() - pos.z) > 1.0E-4) {
            yaw = (float)(Mth.atan2(-(target.getX() - pos.x), target.getZ() - pos.z) * 180.0F / (float)Math.PI);
        }

        this.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.aimAt(target == null ? -1 : target.getId());
        this.speed = this.flight().start().cold() ? this.flight().start().thrown(0) : this.flight().launchSpeed();
        this.thrownAlong = dir.normalize();
        this.setDeltaMovement(dir.normalize().scale(this.speed));
        this.faceVelocity();
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_COLD, false);
    }

    public void tick() {
        if (this.fromSave && !this.level().isClientSide) {
            this.discard();
        } else {
            if (this.level().isClientSide || MunitionChunkLoader.loaded(this.level(), this.getBoundingBox().inflate(2.0))) {
                super.tick();
            }

            if (!this.level().isClientSide && !this.isRemoved()) {
                FLYING.add(this);
            }

            if (this.level().isClientSide) {
                this.flyAlong();
                if (FlightTrace.ON && this.tickCount <= 900) {
                    this.trace("MC", String.format(Locale.ROOT, "got=%d clock=%.2f pace=%.2f still=%d", this.received, this.clock, this.pace, this.silent));
                }

                this.trail();
                ClientHooks.strelaMissileTick(this);
            } else {
                if (!this.carried) {
                    this.carried = true;
                    MunitionChunkLoader.carry(this);
                }

                StrelaMissileEntity.Flight f = this.flight();
                if (this.tickCount > f.lifeTicks() && !this.missed) {
                    this.burst(false);
                } else {
                    int steers = Math.max(3, f.start().lit());
                    int late = steers - 3;
                    this.speed = this.railSpeed >= 0.0 && this.tickCount < 3 ? this.railSpeed : nextSpeed(f, this.tickCount, this.speed);
                    if (late > 0 && this.tickCount == f.start().lit() && this.shooter instanceof Strela10Entity site) {
                        site.motorLit(this.position());
                    }

                    Vec3 dir = this.getDeltaMovement().lengthSqr() > 1.0E-6
                        ? this.getDeltaMovement().normalize()
                        : Vec3.directionFromRotation(this.getXRot(), this.getYRot());
                    Entity target = !this.missed && !this.lost ? this.target() : null;
                    if (target == null && !this.missed && !this.lost && this.closest < Double.MAX_VALUE) {
                        this.lost = true;
                        this.entityData.set(DATA_TARGET, -1);
                        this.drift = new Vec3(this.random.nextGaussian(), this.random.nextGaussian() * 0.5, this.random.nextGaussian());
                    }

                    if (target != null) {
                        Vec3 aim = this.aimPoint(target);
                        double distance = aim.distanceTo(this.position());
                        double off = distance < 1.0E-6 ? 0.0 : Math.acos(Mth.clamp(aim.subtract(this.position()).dot(dir) / distance, -1.0, 1.0));
                        if (off < SEEKER_CONE && this.tickCount > late) {
                            this.sighted = true;
                        }

                        if (Double.isNaN(this.launchClimb)) {
                            this.launchClimb = dir.y;
                        }

                        boolean pastIt = this.sighted && off > SEEKER_CONE || this.tickCount > 20 + late && off > BEHIND_IT;
                        boolean unlocked = this.tickCount >= steers && off > SEEKER_CONE && this.launchClimb < VERTICAL;
                        if (unlocked || this.tickCount > 8 + late && (pastIt || this.closest < 40.0 && distance > this.closest + 3.0)) {
                            if (this.closest < f.fuseRange() * 3.0 && !this.shaken(target)) {
                                float lethal = lethal(f, target);
                                this.strike(
                                    target,
                                    aim,
                                    target instanceof HimarsRocketEntity
                                        ? this.ballisticOutcome(f, target, dir)
                                        : (this.random.nextFloat() < this.killProbability(f) * lethal ? 0 : (this.random.nextFloat() < lethal ? 1 : 2))
                                );
                                return;
                            }

                            this.missed = true;
                            this.entityData.set(DATA_TARGET, -1);
                            target = null;
                        }
                    }

                    if (target == null && this.missed) {
                        if (++this.unguided > 600 || this.unguided > 20 && this.unseen()) {
                            this.discard();
                            return;
                        }
                    } else if (target == null && this.lost && ++this.unguided > 20) {
                        this.burst(false);
                        return;
                    }

                    if (target == null && this.tickCount >= steers) {
                        dir = this.swing(dir, dir, f.turnRate());
                    }

                    if (this.lost && this.drift.lengthSqr() > 1.0E-6) {
                        dir = turnToward(dir, dir.add(this.drift.normalize().scale(0.3)).normalize(), DRIFT_TURN);
                    }

                    if (target instanceof Su24mEntity jet) {
                        target = this.decoyed(jet, dir);
                    }

                    if (target != null) {
                        Vec3 aimx = this.aimPoint(target);
                        double distancex = aimx.distanceTo(this.position());
                        this.closest = Math.min(this.closest, distancex);
                        if (this.aimError < 0.0) {
                            this.aimError = target instanceof HimarsRocketEntity
                                ? 0.0
                                : (
                                    this.random.nextFloat() >= Math.min(0.97F, (1.0F - this.missChance(f)) * odds(f, target))
                                        ? 11.0 + this.random.nextDouble() * 9.0
                                        : 0.0
                                );
                            this.errorAxis = new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian());
                        }

                        Vec3 seen = aimx;
                        if (this.aimError > 0.0) {
                            if (this.missOffset == null) {
                                Vec3 los = aimx.subtract(this.position()).normalize();
                                Vec3 side = this.errorAxis.subtract(los.scale(this.errorAxis.dot(los)));
                                side = side.lengthSqr() > 1.0E-4 ? side : los.cross(new Vec3(0.0, 1.0, 0.0)).add(0.001, 0.0, 0.0);
                                this.missOffset = side.normalize().scale(this.aimError);
                            }

                            seen = aimx.add(this.missOffset);
                        }

                        Vec3 lead = seen.add(motionOf(target).scale(distancex / Math.max(this.speed, f.coastSpeed())));
                        double turn = this.tickCount > 8 + late && distancex < 40.0 && this.aimError <= 0.0 ? f.turnRate() * 2.5 : f.turnRate();
                        if (target instanceof Su24mEntity && !this.motorBurning()) {
                            turn *= Mth.clamp(this.speed / f.maxSpeed(), 0.4, 1.0);
                        }

                        if (this.tickCount >= steers) {
                            dir = this.swing(dir, this.lofted(f, target, lead).subtract(this.position()).normalize(), turn);
                        } else if (late > 0 && this.thrownAlong != null && f.start().cold() && this.tickCount >= f.start().lit() - 6) {
                            dir = this.tipOver(dir, this.lofted(f, target, lead).subtract(this.position()).normalize(), this.tickCount - (f.start().lit() - 6));
                        }

                        Vec3 rel = aimx.subtract(this.position());
                        Vec3 closing = motionOf(target).subtract(dir.scale(this.speed));
                        double t = closing.lengthSqr() < 1.0E-9 ? 0.0 : Mth.clamp(-rel.dot(closing) / closing.lengthSqr(), 0.0, 1.0);
                        double miss = rel.add(closing.scale(t)).length();
                        if (miss < f.fuseRange() && !this.shaken(target)) {
                            this.strike(
                                target,
                                aimx.add(motionOf(target).scale(t)),
                                target instanceof HimarsRocketEntity
                                    ? this.ballisticOutcome(f, target, dir)
                                    : (this.random.nextFloat() < lethal(f, target) ? 0 : 2)
                            );
                            return;
                        }
                    }

                    this.setDeltaMovement(
                        dir.scale(this.speed)
                            .add(0.0, this.motorBurning() ? 0.0 : (late > 0 && this.tickCount < steers ? (f.start().ejected() ? -0.025 : 0.0) : -0.03), 0.0)
                    );
                    this.faceVelocity();
                    Vec3 from = this.position();
                    if (MunitionChunkLoader.loaded(this.level(), this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0))) {
                        this.move(MoverType.SELF, this.getDeltaMovement());
                        if (this.horizontalCollision || this.verticalCollision) {
                            this.burst(true);
                            return;
                        }
                    } else {
                        this.flyFree(from.add(this.getDeltaMovement()));
                    }

                    if (FlightTrace.ON && this.tickCount <= 900) {
                        this.trace("MS", String.format(Locale.ROOT, "spd=%.2f", this.speed));
                    }

                    if (this.tickCount > 3) {
                        EntityHitResult struck = ProjectileUtil.getEntityHitResult(
                            this.level(),
                            this,
                            from,
                            this.position(),
                            this.getBoundingBox().expandTowards(from.subtract(this.position())).inflate(1.0),
                            this::flownInto
                        );
                        if (struck != null) {
                            Vec3 at = struck.getLocation();
                            if (!(struck.getEntity() instanceof GuidedMunition)
                                && !(struck.getEntity() instanceof Su24mEntity)
                                && !(struck.getEntity() instanceof HimarsRocketEntity)) {
                                if (MunitionChunkLoader.loaded(this.level(), BlockPos.containing(at))) {
                                    this.setPos(at.x, at.y, at.z);
                                }

                                this.burst(true);
                            } else {
                                this.strike(
                                    struck.getEntity(),
                                    at,
                                    struck.getEntity() instanceof HimarsRocketEntity
                                        ? this.ballisticOutcome(this.flight(), struck.getEntity(), this.getDeltaMovement().normalize())
                                        : 0
                                );
                            }
                        }
                    }
                }
            }
        }
    }

    private Vec3 tipOver(Vec3 dir, Vec3 want, int k) {
        Vec3 next = turnToward(dir, want, TIP_RATE * Math.min(1.0, (k + 1) / 2.0));
        double off = Math.acos(Mth.clamp(next.dot(this.thrownAlong), -1.0, 1.0));
        if (off > TIP_MOST) {
            Vec3 side = next.subtract(this.thrownAlong.scale(next.dot(this.thrownAlong)));
            if (side.lengthSqr() > 1.0E-9) {
                next = this.thrownAlong.scale(Math.cos(TIP_MOST)).add(side.normalize().scale(Math.sin(TIP_MOST)));
            }
        }

        return next;
    }

    public int motorTicks() {
        return this.tickCount - (this.coldStart() ? this.flight().start().lit() : 0);
    }

    private void trace(String side, String more) {
        FlightTrace.line(
            String.format(
                Locale.ROOT,
                "%s %4d #%d t=%d x=%.2f y=%.2f z=%.2f yaw=%.1f pitch=%.1f %s",
                side,
                this.tickCount,
                this.getId(),
                System.nanoTime() / 1000000L % 10000000L,
                this.getX(),
                this.getY(),
                this.getZ(),
                this.getYRot(),
                this.getXRot(),
                more
            )
        );
    }

    private void flyFree(Vec3 to) {
        if (this.isAddedToLevel()) {
            super.onRemovedFromLevel();
        }

        this.setPos(to.x, to.y, to.z);
        this.horizontalCollision = false;
        this.verticalCollision = false;
    }

    @Override
    public boolean fliesFree() {
        return true;
    }

    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    private boolean flownInto(Entity e) {
        if (e.isAlive() && !e.isSpectator() && !(e instanceof MunitionPart) && !(e instanceof StrelaMissileEntity)) {
            Entity base = this.shooter == null ? null : this.shooter.getRootVehicle();
            return base == null || e != base && !HullPart.of(e, base) && e.getRootVehicle() != base
                ? e instanceof LivingEntity
                    || e instanceof GroundVehicle
                    || e instanceof HullPart
                    || e instanceof Su24mEntity
                    || e instanceof GuidedMunition m && m.isFlying()
                    || e instanceof HimarsRocketEntity r && r.ballisticTarget()
                : false;
        } else {
            return false;
        }
    }

    private int ballisticOutcome(StrelaMissileEntity.Flight f, Entity target, Vec3 dir) {
        return this.random.nextFloat() < 0.6F ? 0 : 2;
    }

    private void strike(Entity target, Vec3 on, int outcome) {
        if (target instanceof HimarsRocketEntity && outcome == 2) {
            this.missed = true;
            this.entityData.set(DATA_TARGET, -1);
        } else {
            boolean down = outcome == 0;
            if (MunitionChunkLoader.loaded(this.level(), BlockPos.containing(on))) {
                this.setPos(on.x, on.y, on.z);
            } else {
                this.flyFree(on);
            }

            ServerLevel server = (ServerLevel)this.level();
            if (target instanceof GuidedMunition m) {
                server.getChunkSource().broadcast(m, new ClientboundTeleportEntityPacket(m));
            }

            server.getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            if (!(
                target instanceof GuidedMunition m
                    ? outcome == 2 || !m.logDown()
                    : (
                        target instanceof Su24mEntity jet
                            ? !down || jet.isWreck() || jet.doomed()
                            : !(target instanceof HimarsRocketEntity r) || outcome == 2 || !r.ballisticTarget()
                    )
            )) {
                KillLog.down(target, this.shooter, this.getType().getDescriptionId());
            }

            if (target instanceof GuidedMunition m) {
                if (down) {
                    m.intercept(this.shooter);
                } else if (outcome == 1) {
                    if (m.cruiseMissile()) {
                        m.intercept(this.shooter);
                    } else {
                        m.cripple();
                    }
                } else {
                    this.level().broadcastEntityEvent(m, (byte)85);
                }
            } else if (target instanceof Su24mEntity jet) {
                jet.struck(this.shooter, down);
            } else if (target instanceof HimarsRocketEntity r && outcome != 2) {
                r.shotDown();
            }

            this.burst(true, outcome != 2);
        }
    }

    private void aimAt(int id) {
        this.targetId = id;
        this.entityData.set(DATA_TARGET, id);
    }

    public int targetId() {
        return (Integer)this.entityData.get(DATA_TARGET);
    }

    public boolean heatSeeking() {
        return this.flight().seeker() == Signature.Seeker.HEAT;
    }

    private boolean shaken(Entity target) {
        if (target instanceof Su24mEntity jet && !(this.random.nextFloat() >= jet.evasion(this.getDeltaMovement(), this.motorBurning()))) {
            this.missed = true;
            this.entityData.set(DATA_TARGET, -1);
            return true;
        } else {
            return false;
        }
    }

    @Nullable
    private Entity decoyed(Su24mEntity jet, Vec3 dir) {
        Vec3 here = this.position();
        double cone = Math.cos(DECOY_CONE);

        for (Entity decoy : this.heatSeeking()
            ? this.level().getEntitiesOfClass(FlareEntity.class, this.getBoundingBox().inflate(160.0), FlareEntity::burning)
            : this.level().getEntitiesOfClass(ChaffEntity.class, this.getBoundingBox().inflate(160.0), ChaffEntity::dense)) {
            Vec3 to = decoy.position().subtract(here);
            double range = to.length();
            if (!(range < 1.0) && !(to.dot(dir) / range < cone) && this.judged.add(decoy.getId()) && this.random.nextFloat() < 0.1F) {
                this.aimAt(decoy.getId());
                this.closest = Double.MAX_VALUE;
                this.aimError = 0.0;
                return decoy;
            }
        }

        long now = this.level().getGameTime();

        for (Su24mEntity.Noted n : jet.noted) {
            Vec3 to = n.place(now).subtract(here);
            double range = to.length();
            if (n.flare() == this.heatSeeking()
                && n.works(now)
                && !(range < 1.0)
                && !(range > 160.0)
                && !(to.dot(dir) / range < cone)
                && this.judged.add(n.id())
                && this.random.nextFloat() < 0.1F) {
                this.missed = true;
                this.entityData.set(DATA_TARGET, -1);
                return null;
            }
        }

        return jet;
    }

    private Vec3 aimPoint(Entity target) {
        return target instanceof Su24mEntity jet ? (this.heatSeeking() ? jet.heat() : jet.middle()) : target.getBoundingBox().getCenter();
    }

    private static Vec3 motionOf(Entity target) {
        return target instanceof Su24mEntity jet ? jet.motion() : target.getDeltaMovement();
    }

    private static float odds(StrelaMissileEntity.Flight f, Entity target) {
        float held = target instanceof GuidedMunition m ? Signature.of(m).held(f.seeker(), AirDefence.heightOverGround(m)) : 1.0F;
        return held * Signature.speedOdds(motionOf(target).length(), f.fastest());
    }

    private static float lethal(StrelaMissileEntity.Flight f, Entity target) {
        return target instanceof GuidedMunition m ? Signature.of(m).lethal(f.warhead()) : (target instanceof HimarsRocketEntity ? 0.6F : 1.0F);
    }

    @Nullable
    private Entity target() {
        Entity e = this.targetId < 0 ? null : GuidedMunition.entity(this.level(), this.targetId);
        if (e instanceof GuidedMunition m) {
            return m.isFlying() && !m.isRemoved() ? m : null;
        } else if (e instanceof Su24mEntity jet) {
            return jet.heatTarget() ? jet : null;
        } else if (e instanceof HimarsRocketEntity r) {
            return r.ballisticTarget() ? r : null;
        } else if (e instanceof ChaffEntity chaff) {
            return chaff.dense() && !chaff.isRemoved() ? chaff : null;
        } else {
            return e instanceof FlareEntity flare && flare.burning() && !flare.isRemoved() ? flare : null;
        }
    }

    static Vec3 turnToward(Vec3 from, Vec3 to, double maxAngle) {
        double cos = Mth.clamp(from.dot(to), -1.0, 1.0);
        double angle = Math.acos(cos);
        if (!(angle <= maxAngle) && !(angle < 1.0E-6)) {
            double t = maxAngle / angle;
            return from.scale(1.0 - t).add(to.scale(t)).normalize();
        } else {
            return to;
        }
    }

    private Vec3 swing(Vec3 dir, Vec3 aim, double most) {
        double off = Math.acos(Mth.clamp(dir.dot(aim), -1.0, 1.0));
        double ease = most / 5.0;
        Vec3 axis = dir.cross(aim);
        if (axis.lengthSqr() < 1.0E-12 && off > 1.0E-6) {
            Vec3 any = Math.abs(dir.y) < 0.99 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            axis = any.subtract(dir.scale(any.dot(dir)));
        }

        Vec3 want = axis.lengthSqr() < 1.0E-12
            ? Vec3.ZERO
            : axis.normalize().scale(Math.min(Math.min(most, off), Math.sqrt(2.0 * ease * off + ease * ease / 4.0) - ease / 2.0));
        Vec3 held = this.spin.subtract(dir.scale(this.spin.dot(dir)));
        Vec3 change = want.subtract(held);
        double by = change.length();
        this.spin = by <= ease ? want : held.add(change.scale(ease / by));
        double turn = this.spin.length();
        if (turn < 1.0E-9) {
            return dir;
        } else {
            Vec3 k = this.spin.scale(1.0 / turn);
            return dir.scale(Math.cos(turn)).add(k.cross(dir).scale(Math.sin(turn))).add(k.scale(k.dot(dir) * (1.0 - Math.cos(turn)))).normalize();
        }
    }

    private Vec3 lofted(StrelaMissileEntity.Flight f, Entity target, Vec3 aim) {
        if (!(this.railSpeed >= 0.0) && f.seeker() == Signature.Seeker.RADAR && !(target instanceof HimarsRocketEntity)) {
            double flat = Math.hypot(aim.x - this.getX(), aim.z - this.getZ());
            if (this.loftFrom < 0.0) {
                this.loftFrom = flat;
            }

            return this.loftFrom < 300.0 ? aim : aim.add(0.0, 0.18 * flat * smooth(200.0, 400.0, flat), 0.0);
        } else {
            return aim;
        }
    }

    private static double smooth(double from, double to, double x) {
        double t = Mth.clamp((x - from) / (to - from), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private void flyAlong() {
        int came = this.arrived;
        int quiet = this.silent;
        this.arrived = 0;
        this.silent = came > 0 ? 0 : this.silent + 1;
        if (this.handedFrom != null) {
            this.handedFrom = this.handedFrom.add(this.handedStep);
        }

        if (this.received < 2) {
            if (this.handedFrom != null && this.level().hasChunk(Mth.floor(this.handedFrom.x) >> 4, Mth.floor(this.handedFrom.z) >> 4)) {
                this.setPos(this.handedFrom.x, this.handedFrom.y, this.handedFrom.z);
            } else if (this.handedFrom == null && this.received == 1 && this.getDeltaMovement().lengthSqr() > 1.0E-6) {
                Vec3 at = this.snaps[0].add(this.getDeltaMovement().scale(Math.max(0.0, ++this.waited - 1 - -0.5)));
                this.setPos(at.x, at.y, at.z);
            }
        } else {
            int newest = this.received - 1;
            int oldest = Math.max(0, this.received - 16);
            double want = newest - -0.5 + Math.min(this.silent, 15) * this.pace;
            if (this.clock < 0.0) {
                this.clock = Math.max(0.0, want);
                if (this.handedFrom != null) {
                    Vec3 c = this.snaps[newest % 16];
                    Vec3 way = c.subtract(this.snaps[(newest - 1) % 16]);
                    if (way.lengthSqr() > 1.0E-6) {
                        this.clock = newest + this.handedFrom.subtract(c).dot(way) / way.lengthSqr();
                    }
                }
            } else {
                if (came > 0 || this.silent > 15) {
                    int over = came > 0 ? Math.min(quiet, 15) + 1 : 1;
                    double per = Math.min((double)came / over, 4.0);
                    this.pace = per + (this.pace - per) * Math.pow(0.98, over);
                }

                double gap = want - this.clock;
                double off = Math.abs(gap) <= 1.0 ? 0.0 : gap - Math.copySign(1.0, gap);
                this.clock = gap > 10.0 ? want : this.clock + Math.max(0.0, this.pace + Mth.clamp(off * 0.1, -0.3, 0.5));
            }

            this.clock = Mth.clamp(this.clock, oldest, newest + 17.0);
            Vec3 next = this.pathAt(this.clock);
            Vec3 along;
            if (this.clock <= newest) {
                int i = Mth.clamp(Mth.floor(this.clock), oldest, newest - 1);
                along = this.snaps[(i + 1) % 16].subtract(this.snaps[i % 16]);
            } else {
                along = this.snaps[newest % 16].subtract(this.snaps[(newest - 1) % 16]);
            }

            if (this.handedFrom != null) {
                this.handOff = this.handedFrom.subtract(next);
                this.handedFrom = null;
            }

            if (this.handOff.lengthSqr() > 0.01) {
                next = next.add(this.handOff);
                this.handOff = this.handOff.scale(0.85);
            } else {
                this.handOff = Vec3.ZERO;
            }

            this.setPos(next.x, next.y, next.z);
            if (along.lengthSqr() > 1.0E-6) {
                this.face(along);
                this.setYRot(this.yRotO + Mth.wrapDegrees(this.getYRot() - this.yRotO));
            }
        }
    }

    private Vec3 pathAt(double t) {
        int newest = this.received - 1;
        int oldest = Math.max(0, this.received - 16);
        t = Mth.clamp(t, oldest, newest + 17.0);
        if (t <= newest) {
            int i = Mth.clamp(Mth.floor(t), oldest, newest - 1);
            Vec3 a = this.snaps[i % 16];
            Vec3 b = this.snaps[(i + 1) % 16];
            return a.add(b.subtract(a).scale(t - i));
        } else {
            double s = t - newest;
            Vec3 c = this.snaps[newest % 16];
            Vec3 b = this.snaps[(newest - 1) % 16];
            Vec3 way = c.subtract(b);
            Vec3 bend = newest - 2 >= oldest ? way.subtract(b.subtract(this.snaps[(newest - 2) % 16])) : Vec3.ZERO;
            double most = way.length() * 0.5;
            if (bend.lengthSqr() > most * most) {
                bend = bend.normalize().scale(most);
            }

            double curved = Math.min(s, 2.0);
            Vec3 next = c.add(way.scale(curved)).add(bend.scale(curved * (curved + 1.0) / 2.0));
            if (s > curved) {
                next = next.add(way.add(bend.scale(curved + 0.5)).scale(s - curved));
            }

            return next;
        }
    }

    public void handedOverAt(Vec3 shown, Vec3 way, Vec3 step) {
        this.handedFrom = shown;
        this.handedStep = step;
        this.speedHint = way.length();
    }

    private void faceVelocity() {
        this.face(this.getDeltaMovement());
    }

    private void face(Vec3 v) {
        double h = Math.sqrt(v.x * v.x + v.z * v.z);
        if (h > 0.08 * Math.abs(v.y)) {
            float heading = (float)(Mth.atan2(-v.x, v.z) * 180.0F / (float)Math.PI);
            float k = (float)Mth.clamp((h / Math.max(1.0E-9, Math.abs(v.y)) - 0.08) / 0.4, 0.0, 1.0);
            this.setYRot(this.getYRot() + Mth.wrapDegrees(heading - this.getYRot()) * k);
        }

        this.setXRot((float)(-Mth.atan2(v.y, h) * 180.0F / (float)Math.PI));
    }

    @Nullable
    public static Vec3 lastWarhead() {
        return lastWarhead;
    }

    @Override
    public void refreshChunks(ServerLevel level) {
    }

    private void burst(boolean warhead) {
        this.burst(warhead, warhead);
    }

    private void burst(boolean warhead, boolean seen) {
        Vec3 c = this.position();
        if (warhead) {
            lastWarhead = c;
        }

        this.level().broadcastEntityEvent(this, (byte)80);
        if (seen && MunitionChunkLoader.loaded(this.level(), new AABB(c, c).inflate(6.0))) {
            this.level()
                .explode(
                    this,
                    null,
                    BlastPressure.PLAIN,
                    c.x,
                    c.y,
                    c.z,
                    warhead ? 1.5F : 1.0F,
                    false,
                    ExplosionInteraction.NONE,
                    (ParticleOptions)ModParticles.FLASH.get(),
                    (ParticleOptions)ModParticles.FLASH.get(),
                    ModSounds.SILENT
                );
        }

        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(),
            null,
            c.x,
            c.y,
            c.z,
            3200.0,
            DistantSoundPayload.intercept(this, c.x, c.y, c.z, seen ? 2.0F : 0.0F),
            new CustomPacketPayload[0]
        );
        this.discard();
    }

    private void trail() {
        Vec3 dir = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
        Vec3 nozzle = this.position().add(0.0, 0.125, 0.0).add(dir.scale(-this.flight().nozzle()));
        boolean burning = this.motorBurning();
        int lit = this.flight().start().lit();
        if (burning) {
            int left = lit + this.flight().burnTicks() - this.tickCount;
            ClientHooks.motorSmoke(this, 0.125, this.flight().nozzle(), this.motorSize(), Math.min(1.0, left / 4.0), this.trailThickness());
        }

        if (this.tickCount < lit) {
            if (this.flight().start().ejected()) {
                return;
            }

            this.level()
                .addAlwaysVisibleParticle((ParticleOptions)ModParticles.EXHAUST.get(), true, nozzle.x, nozzle.y, nozzle.z, -dir.x * 0.05, 0.01, -dir.z * 0.05);
            if (this.flight().start().cold()) {
                Vec3 was = Vec3.directionFromRotation(this.xRotO, this.yRotO);
                Vec3 push = was.subtract(dir);
                if (push.lengthSqr() > 3.0E-4) {
                    ClientHooks.noseJets(
                        this.level(),
                        this.position().add(0.0, 0.125, 0.0).add(dir.scale(this.flight().nozzle() * 0.8)),
                        push.normalize(),
                        this.trailThickness() / 2.8F
                    );
                }
            }
        } else if (this.tickCount == lit) {
            this.level().addAlwaysVisibleParticle((ParticleOptions)ModParticles.IMPACT_FLASH.get(), true, nozzle.x, nozzle.y, nozzle.z, 0.9, 3.0, 0.0);
            if (this.flight().start().cold()) {
                ClientHooks.coldIgnite(this.level(), nozzle, dir, this.trailThickness() / 2.8F);
            } else if (this.flight().start().ejected()) {
                ClientHooks.coldIgnite(this.level(), nozzle, dir, 0.22F);
            }
        }
    }

    @Override
    public void lights(LightSource.Sink sink) {
        if (this.motorBurning()) {
            Vec3 dir = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
            sink.add(this.position().add(0.0, 0.125, 0.0).add(dir.scale(-this.flight().nozzle())), 15);
        }
    }

    public void setOdds(float kill, float miss) {
        this.killOdds = kill;
        this.missOdds = miss;
    }

    private float killProbability(StrelaMissileEntity.Flight f) {
        return this.killOdds >= 0.0F ? this.killOdds : f.killProbability();
    }

    private float missChance(StrelaMissileEntity.Flight f) {
        return this.missOdds >= 0.0F ? this.missOdds : f.missChance();
    }

    public boolean motorBurning() {
        int lit = this.flight().start().lit();
        return this.tickCount >= lit && this.tickCount < lit + this.flight().burnTicks();
    }

    public boolean coldStart() {
        return this.flight().start().cold();
    }

    public void thrownOut() {
        this.entityData.set(DATA_COLD, true);
    }

    protected boolean wasThrownOut() {
        return (Boolean)this.entityData.get(DATA_COLD);
    }

    public boolean canCollideWith(Entity entity) {
        return false;
    }

    public void standIn(Vec3 at, float yaw, float pitch, int age) {
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        this.setPos(at.x, at.y, at.z);
        this.setYRot(this.yRotO + Mth.wrapDegrees(yaw - this.yRotO));
        this.setXRot(pitch);
        this.tickCount = age;
        if (FlightTrace.ON && this.tickCount <= 900) {
            this.trace("MF", "");
        }

        this.trail();
        ClientHooks.strelaMissileTick(this);
    }

    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        ClientHooks.missileTracked(this);
    }

    public void onClientRemoval() {
        super.onClientRemoval();
        if (!this.burst) {
            ClientHooks.missileUntracked(this);
        }
    }

    public void kickedOut() {
        if (this.flight().start().ejected()) {
            this.level().broadcastEntityEvent(this, (byte)81);
        }
    }

    public void handleEntityEvent(byte id) {
        if (id == 81) {
            ClientHooks.tubeKick(this.level(), this.position(), Vec3.directionFromRotation(this.getXRot(), this.getYRot()), 1.8);
        } else if (id == 80) {
            if (this.received > 0) {
                this.moveTo(this.lerpX, this.lerpY, this.lerpZ, this.getYRot(), this.getXRot());
                if (this.motorBurning()) {
                    this.trail();
                }
            }

            this.burst = true;
            ClientHooks.missileWentOff(this.getId());
        } else {
            super.handleEntityEvent(id);
        }
    }

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        Vec3 at = new Vec3(x, y, z);
        Vec3 was = this.received >= 2 && this.clock >= 0.0 && this.handedFrom == null && this.silent >= 2 ? this.pathAt(this.clock) : null;
        if (this.received == 0) {
            if (this.handedFrom == null) {
                this.snaps[this.received++] = this.position();
                if (at.distanceToSqr(this.snaps[0]) < 1.0E-4) {
                    this.lerpX = x;
                    this.lerpY = y;
                    this.lerpZ = z;
                    return;
                }
            }
        } else {
            Vec3 last = this.snaps[(this.received - 1) % 16];
            double step = this.received >= 2 ? last.distanceTo(this.snaps[(this.received - 2) % 16]) : this.speedHint;
            if (step > 0.5 && (!this.coldStart() || this.tickCount >= this.flight().start().lit() + 8)) {
                int n = Mth.clamp((int)Math.round(at.distanceTo(last) / step), 1, 4);

                for (int k = 1; k < n; k++) {
                    this.snaps[this.received++ % 16] = last.lerp(at, (double)k / n);
                    this.arrived++;
                }
            }
        }

        this.snaps[this.received++ % 16] = at;
        this.arrived++;
        if (was != null) {
            this.handOff = this.handOff.add(was.subtract(this.pathAt(this.clock)));
        }

        if (FlightTrace.ON && this.tickCount <= 900) {
            FlightTrace.line(
                String.format(
                    Locale.ROOT,
                    "ML %4d #%d t=%d x=%.2f y=%.2f z=%.2f got=%d",
                    this.tickCount,
                    this.getId(),
                    System.nanoTime() / 1000000L % 10000000L,
                    x,
                    y,
                    z,
                    this.received
                )
            );
        }

        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
    }

    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(2.0);
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 409600.0;
    }

    public boolean shouldBeSaved() {
        return false;
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        this.fromSave = true;
    }

    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.level() instanceof ServerLevel server) {
            FLYING.remove(this);
        }
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController(this, "flight", 0, state -> state.setAndContinue(this.flightAnimation())));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public record Flight(
        double launchSpeed,
        double maxSpeed,
        double coastSpeed,
        double boost,
        double drag,
        int burnTicks,
        int lifeTicks,
        double turnRate,
        double fuseRange,
        float killProbability,
        double nozzle,
        float missChance,
        Signature.Seeker seeker,
        double fastest,
        float warhead,
        StrelaMissileEntity.Start start
    ) {
        public Flight(
            double launchSpeed,
            double maxSpeed,
            double coastSpeed,
            double boost,
            double drag,
            int burnTicks,
            int lifeTicks,
            double turnRate,
            double fuseRange,
            float killProbability,
            double nozzle,
            float missChance,
            Signature.Seeker seeker,
            double fastest,
            float warhead
        ) {
            this(
                launchSpeed,
                maxSpeed,
                coastSpeed,
                boost,
                drag,
                burnTicks,
                lifeTicks,
                turnRate,
                fuseRange,
                killProbability,
                nozzle,
                missChance,
                seeker,
                fastest,
                warhead,
                StrelaMissileEntity.Start.PLAIN
            );
        }

        public StrelaMissileEntity.Flight with(StrelaMissileEntity.Start start) {
            return new StrelaMissileEntity.Flight(
                this.launchSpeed,
                this.maxSpeed,
                this.coastSpeed,
                this.boost,
                this.drag,
                this.burnTicks,
                this.lifeTicks,
                this.turnRate,
                this.fuseRange,
                this.killProbability,
                this.nozzle,
                this.missChance,
                this.seeker,
                this.fastest,
                this.warhead,
                start
            );
        }
    }

    public record Start(int lit, double rise, double from) {
        public static final StrelaMissileEntity.Start PLAIN = new StrelaMissileEntity.Start(3, 0.0, 0.3);
        public static final StrelaMissileEntity.Start HOT = new StrelaMissileEntity.Start(0, 0.0, 1.0);
        public static final StrelaMissileEntity.Start EJECTED = new StrelaMissileEntity.Start(6, 0.0, 0.3);
        private static final double HANG = 0.06;
        private static final int HANG_TICKS = 4;

        public static StrelaMissileEntity.Start cold(int ticks, double rise) {
            return new StrelaMissileEntity.Start(ticks, rise, 0.8);
        }

        public boolean cold() {
            return this.rise > 0.0;
        }

        public boolean ejected() {
            return this.rise == 0.0 && this.lit > 3;
        }

        double thrown(int t) {
            int slowing = this.lit - 1 - 4;
            int k = Math.max(0, t - 1);
            double first = 0.06 + 2.0 * (this.rise - (this.lit - 1) * 0.06) / (slowing + 1);
            return k >= slowing ? 0.06 : 0.06 + (first - 0.06) * (1.0 - (double)k / slowing);
        }
    }
}
