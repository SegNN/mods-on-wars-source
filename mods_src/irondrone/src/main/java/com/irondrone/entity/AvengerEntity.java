package com.irondrone.entity;

import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;

public class AvengerEntity extends Strela10Entity {
    public static final int MAX_AMMO = 8;
    public static final double SEARCH_RANGE = 1100.0;
    public static final double ENGAGE_RANGE = 900.0;
    private static final double FRONT = 2.5625;
    private static final double REAR = 2.9375;
    private static final double HALF_WIDTH = 1.15625;
    private static final double ROOF = 2.6875;
    private static final double[] WHEELS = new double[]{1.6875, -1.6875};
    public static final double HALF_TRACK = 0.9375;
    public static final double WHEEL_RADIUS = 0.46875;
    private static final double WHEELBASE = WHEELS[0] - WHEELS[1];
    public static final float LOCK = 32.0F;
    private static final float STEER_RATE = 0.07F;
    private static final float STEER_SLOWING = 2.5F;
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        2.5625, 2.9375, 1.15625, 1.95F, 5, 0.9375, WHEELS, new Suspension.Contact[0], 2.6875, 1.0, 0.28, 0.016, 0.05, 4.0F, 38.0
    );
    private static final GroundVehicle.Body BODY = new GroundVehicle.Body(2.5625, 2.9375, 1.15625, 1.95F, 5, 2.6875, 1.0, 0.28, 0.016, 0.05, 0.985, 0.002, 38.0);
    private static final double TURRET_FORWARD = -1.5;
    private static final double TRUNNION_UP = 1.875;
    private static final double TRUNNION_BACK = 0.1875;
    private static final double MOUTH_AHEAD = 0.9375;
    private static final double OUTER = 1.0625;
    private static final double INNER = 0.8125;
    private static final double UPPER = 0.6875;
    private static final double LOWER = 0.4375;
    public static final int[] ORDER = new int[]{0, 4, 1, 5, 2, 6, 3, 7};
    private static final Vec3 DRIVER = new Vec3(-0.71875, 0.625, 0.0625);
    private static final double GUNNER_HIP = 1.375;
    private static final double GUNNER_BACK = 0.125;
    private static final double SIGHT_UP = 2.8125;
    private static final double RIDER_EYE = 1.02;
    private static final float RIDER_SCALE = 0.75F;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-0.59375, 0.90625, 2.3125), new Vec3(0.59375, 0.90625, 2.3125)};
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(-1.3, 0.5, -0.2, -0.3, 1.8, 0.85)), new GroundVehicle.SeatSpot(0, new AABB(-1.1, 1.0, -2.95, 1.1, 2.8, -0.3))
    };
    private static final EntityDataAccessor<Float> DATA_STEER = SynchedEntityData.defineId(AvengerEntity.class, EntityDataSerializers.FLOAT);
    private float steer;
    public float steerShown;
    public float steerShownO;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.avenger.idle");
    private static final RawAnimation DRIVE = RawAnimation.begin().thenLoop("animation.avenger.drive");
    private static final RawAnimation DRIVE_BACK = RawAnimation.begin().thenLoop("animation.avenger.drive_back");
    private static final RawAnimation DESTROY = RawAnimation.begin().thenPlay("animation.avenger.destroy").thenLoop("animation.avenger.wreck");
    private static final RawAnimation BURNING = RawAnimation.begin().thenLoop("animation.avenger.wreck");

    public AvengerEntity(EntityType<? extends AvengerEntity> type, Level level) {
        super(type, level, CHASSIS, BODY, wheels());
    }

    private static Suspension.Contact[] wheels() {
        double reach = Math.max(1.0, 0.46875);
        return new Suspension.Contact[]{
            new Suspension.Contact(-0.9375, WHEELS[0], 0.0, true, reach, false),
            new Suspension.Contact(-0.9375, WHEELS[1], 0.0, true, reach, false),
            new Suspension.Contact(0.9375, WHEELS[0], 0.0, true, reach, false),
            new Suspension.Contact(0.9375, WHEELS[1], 0.0, true, reach, false)
        };
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STEER, 0.0F);
    }

    @Override
    public byte siteKind() {
        return 9;
    }

    @Override
    public int maxAmmo() {
        return 8;
    }

    @Override
    public int maxReserve() {
        return 8;
    }

    @Override
    public double searchRange() {
        return 1100.0;
    }

    @Override
    public double engageRange() {
        return 900.0;
    }

    @Override
    protected float turretRate() {
        return 5.0F;
    }

    @Override
    protected float launcherRate() {
        return 4.0F;
    }

    @Override
    protected float maxElevation() {
        return 70.0F;
    }

    @Override
    protected int launchGap() {
        return 40;
    }

    @Override
    protected int autoReloadTicks() {
        return 240;
    }

    @Override
    protected float maxHealth() {
        return 70.0F;
    }

    @Override
    protected float armour() {
        return 0.8F;
    }

    @Override
    public int tubes() {
        return 8;
    }

    @Override
    protected int nextTube() {
        return ORDER[Mth.clamp(8 - this.ammo(), 0, 7)];
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.AVENGER_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.AVENGER.flight, distance);
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.AVENGER.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.AVENGER_MISSILE.get();
    }

    @Override
    protected String nameKey() {
        return "entity.irondrone.avenger";
    }

    @Override
    protected void launchSound(Vec3 exit) {
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, exit.x, exit.y, exit.z, 400.0, DistantSoundPayload.torLaunch(exit.x, exit.y, exit.z), new CustomPacketPayload[0]
        );
    }

    private Vec3 onTurret(double right, double up, double forward) {
        float bearing = (this.getYRot() + this.turretYaw()) * (float) (Math.PI / 180.0);
        Vec3 r = new Vec3(-Mth.cos(bearing), 0.0, -Mth.sin(bearing));
        Vec3 f = new Vec3(-Mth.sin(bearing), 0.0, Mth.cos(bearing));
        return this.local(0.0, 0.0, -1.5).add(r.scale(right)).add(f.scale(forward)).add(0.0, up, 0.0);
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(0.0, 1.875, -0.1875);
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int t = Math.floorMod(tube, 8);
        double across = (t < 4 ? -1 : 1) * (t % 2 == 0 ? 1.0625 : 0.8125);
        double over = t % 4 < 2 ? 0.6875 : 0.4375;
        double e = this.launcherPitch() * (float) (Math.PI / 180.0);
        double along = 0.9375 * Math.cos(e) - over * Math.sin(e);
        double up = 0.9375 * Math.sin(e) + over * Math.cos(e);
        return this.onTurret(across, 1.875 + up, -0.1875 + along);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return passenger == this.driver() ? this.onHull(DRIVER.x, DRIVER.y - 0.15 + 0.0625, DRIVER.z) : this.onHull(0.0, 1.7925, -1.5);
    }

    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        if (rider != this.driver() && (this.driver() != null || rider != this.operator())) {
            float t = this.turretYaw();
            double back = -0.125;
            return new GroundVehicle.SeenSeat(
                new Vec3(back * Mth.sin(t * (float) (Math.PI / 180.0)), 1.375, -1.5 + back * Mth.cos(t * (float) (Math.PI / 180.0))), t, 0.75F
            );
        } else {
            return new GroundVehicle.SeenSeat(DRIVER, 0.0F, 0.75F);
        }
    }

    @Override
    protected GroundVehicle.SeatSpot[] seatSpots() {
        return SEAT_SPOTS;
    }

    @Override
    public Vec3[] headlamps() {
        return HEADLAMPS;
    }

    @Override
    protected boolean onTracks() {
        return false;
    }

    @Override
    protected float turn(float turn, double speed, boolean grounded) {
        boolean further = Math.abs(turn) > Math.abs(this.steer) && (turn == 0.0F || Math.signum(turn) == Math.signum(this.steer) || this.steer == 0.0F);
        float rate = further ? 0.07F / (1.0F + 2.5F * (float)Math.abs(speed)) : 0.07F;
        float bears = (float)(Math.atan(0.017 * WHEELBASE / Math.max(speed * speed, 1.0E-4)) / 0.55850536F);
        turn = Mth.clamp(turn, -bears, bears);
        this.steer = this.steer + Mth.clamp(turn - this.steer, -rate, rate);
        if (Math.abs(this.steer) < 0.001) {
            this.steer = 0.0F;
        }

        return !grounded ? 0.0F : (float)Math.toDegrees(speed * Math.tan(this.steer * 32.0F * (float) (Math.PI / 180.0)) / WHEELBASE);
    }

    @Override
    protected double pivotBack() {
        return -WHEELS[1];
    }

    @Override
    protected boolean atRest() {
        return true;
    }

    public float steer() {
        return this.isControlledByLocalInstance() ? this.steer : (Float)this.entityData.get(DATA_STEER);
    }

    @Override
    protected void report(double moved, float turned) {
        super.report(moved, turned);
        if (Math.abs(moved) > 0.01) {
            double angle = Math.atan(-turned * (float) (Math.PI / 180.0) * WHEELBASE / moved);
            float shown = Mth.clamp((float)(angle / 0.55850536F), -1.0F, 1.0F);
            if (Math.abs(shown - (Float)this.entityData.get(DATA_STEER)) > 0.03) {
                this.entityData.set(DATA_STEER, shown);
            }
        }
    }

    @Override
    protected void runningGear() {
        super.runningGear();
        this.steerShownO = this.steerShown;
        this.steerShown = this.steerShown + (this.steer() - this.steerShown) * 0.5F;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(CamoNet.controller(this, "avenger"));
        controllers.add(
            new AnimationController(
                    this,
                    "main",
                    4,
                    state -> this.isWreck()
                        ? state.setAndContinue(this.wreckAge() < 60L ? DESTROY : BURNING)
                        : state.setAndContinue(!this.rolling() ? IDLE : (this.speed() < 0.0 ? DRIVE_BACK : DRIVE))
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
    }
}
