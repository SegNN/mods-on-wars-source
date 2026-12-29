package com.irondrone.entity;

import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;

public class BukEntity extends SamVehicle {
    public static final int MAX_AMMO = 4;
    public static final double SEARCH_RANGE = 4000.0;
    public static final double ENGAGE_RANGE = 3000.0;
    public static final double MIN_RANGE = 35.0;
    public static final double[] WHEEL_Z = new double[]{-28.0, -15.0, -2.0, 11.0, 24.0, 37.0};
    private static final double RIDER_EYE = 1.02;
    private static final BukEntity.Rig RIG = new BukEntity.Rig(
        "buk",
        31.0,
        -8.0,
        44.0,
        37.0,
        40.0F,
        new double[]{16.5, 5.5, -5.5, -16.5},
        new double[]{55.0, 55.0, 55.0, 55.0},
        70.0,
        53.8,
        -43.4,
        -1.225,
        1.34,
        3.49375,
        new Vec3[]{new Vec3(-1.1875, 1.3125, 4.0625), new Vec3(1.1875, 1.3125, 4.0625)},
        new GroundVehicle.SeatSpot[]{
            new GroundVehicle.SeatSpot(1, new AABB(-1.675, 1.49, 2.2937499999999997, -0.7750000000000001, 2.39, 3.19375)),
            new GroundVehicle.SeatSpot(0, new AABB(-1.25, 2.0, -1.5, 1.25, 3.3, 2.6))
        },
        48,
        48
    );
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        3.875,
        3.8125,
        1.625,
        2.0F,
        5,
        1.3625,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.3625, 2.3125, 0.1875, false),
            new Suspension.Contact(1.3625, 2.3125, 0.1875, false),
            new Suspension.Contact(-1.3625, -2.9375, 0.1875, false),
            new Suspension.Contact(1.3625, -2.9375, 0.1875, false),
            new Suspension.Contact(0.0, -2.0, 0.3625, false),
            new Suspension.Contact(0.0, 0.0, 0.3625, false),
            new Suspension.Contact(0.0, 2.0, 0.3625, false)
        },
        3.7,
        0.48,
        0.16,
        0.01,
        0.045,
        3.0F,
        32.0
    );

    public BukEntity(EntityType<? extends BukEntity> type, Level level) {
        this(type, level, CHASSIS);
    }

    protected BukEntity(EntityType<? extends BukEntity> type, Level level, TrackedVehicle.Chassis chassis) {
        super(type, level, chassis);
    }

    protected BukEntity.Rig rig() {
        return RIG;
    }

    @Override
    public boolean hasConsole() {
        return true;
    }

    @Override
    protected boolean boardsAtWheel() {
        return true;
    }

    @Override
    public byte siteKind() {
        return 17;
    }

    @Override
    public int maxAmmo() {
        return 4;
    }

    @Override
    public double searchRange() {
        return 4000.0;
    }

    @Override
    public double engageRange() {
        return 3000.0;
    }

    @Override
    protected double minRange() {
        return 35.0;
    }

    @Override
    protected float turretRate() {
        return 3.0F;
    }

    @Override
    protected float launcherRate() {
        return 5.0F;
    }

    @Override
    protected float maxElevation() {
        return 85.0F;
    }

    @Override
    protected float aimTolerance() {
        return 20.0F;
    }

    @Override
    protected boolean leadsTurret() {
        return false;
    }

    @Override
    protected double launchPush() {
        return 0.02;
    }

    @Override
    protected int launchGap() {
        return 60;
    }

    @Override
    protected int autoReloadTicks() {
        return 1200;
    }

    @Override
    protected float maxHealth() {
        return 130.0F;
    }

    @Override
    protected float blastFactor() {
        return 1.6F;
    }

    @Override
    protected float armour() {
        return 0.45F;
    }

    @Override
    public int tubes() {
        return this.maxAmmo();
    }

    @Override
    protected int nextTube() {
        return Math.max(0, this.ammo() - 1);
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.BUK_MISSILE.get()).create(this.level());
    }

    @Override
    public Vec3 launchHeading(int tube) {
        return Vec3.directionFromRotation(-this.rig().elevation(), this.getYRot() + this.turretYaw());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.BUK.flight, distance) + 8.0;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.BUK.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.BUK_MISSILE.get();
    }

    @Override
    protected String nameKey() {
        return "entity.irondrone.buk";
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(
            this.rig().turretY() / 16.0,
            -this.rig().turretZ() / 16.0,
            0.0,
            (this.rig().hingeY() - this.rig().turretY()) / 16.0,
            -(this.rig().hingeZ() - this.rig().turretZ()) / 16.0
        );
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int k = Math.floorMod(tube, this.maxAmmo());
        double e = this.rig().elevation() * (float) (Math.PI / 180.0);
        double over = this.rig().tubeY()[k] - this.rig().hingeY();
        double along = this.rig().noseAhead() * Math.cos(e) - over * Math.sin(e);
        double up = this.rig().noseAhead() * Math.sin(e) + over * Math.cos(e);
        return this.onTurret(
            this.rig().turretY() / 16.0,
            -this.rig().turretZ() / 16.0,
            -this.rig().tubeX()[k] / 16.0,
            (this.rig().hingeY() - this.rig().turretY() + up) / 16.0,
            (-(this.rig().hingeZ() - this.rig().turretZ()) + along) / 16.0
        );
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return passenger == this.driver()
            ? this.onHull(this.rig().driverRight(), this.rig().driverUp(), this.rig().driverForward())
            : this.onHull(0.0, this.rig().sightY() / 16.0 - 1.02, -this.rig().turretZ() / 16.0);
    }

    @Override
    protected GroundVehicle.SeatSpot[] seatSpots() {
        return this.rig().seats();
    }

    @Override
    public Vec3[] headlamps() {
        return this.rig().headlamps();
    }

    @Override
    protected int raiseTicks() {
        return this.rig().raiseTicks();
    }

    @Override
    protected int foldTicks() {
        return this.rig().foldTicks();
    }

    @Override
    protected float radarRate() {
        return 0.0F;
    }

    @Override
    protected boolean foldsOnMove() {
        return true;
    }

    @Override
    protected boolean readyToFold() {
        return super.readyToFold() && Math.abs(Mth.wrapDegrees(this.turretYaw() - this.idleBearing())) < 1.5F;
    }

    @Override
    protected void launchSound(Vec3 exit) {
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, exit.x, exit.y, exit.z, 500.0, DistantSoundPayload.torLaunch(exit.x, exit.y, exit.z), new CustomPacketPayload[0]
        );
    }

    @Override
    protected void launched(int tube) {
        this.triggerAnim("fire", "fire_" + Math.floorMod(tube, this.maxAmmo()));
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        BukEntity.Rig rig = this.rig();
        String a = "animation." + rig.anim() + ".";
        RawAnimation idle = RawAnimation.begin().thenLoop(a + "idle");
        RawAnimation destroy = RawAnimation.begin().thenPlay(a + "destroy").thenLoop(a + "wreck");
        RawAnimation burning = RawAnimation.begin().thenLoop(a + "wreck");
        RawAnimation raise = RawAnimation.begin().thenPlayAndHold(a + "aim_up");
        RawAnimation fold = RawAnimation.begin().thenPlayAndHold(a + "aim_down");
        RawAnimation raised = RawAnimation.begin().thenLoop(a + "launcher_up");
        controllers.add(CamoNet.controller(this, rig.anim()));
        controllers.add(
            new AnimationController(this, "main", 0, state -> state.setAndContinue(this.isWreck() ? (this.wreckAge() < 60L ? destroy : burning) : idle))
        );
        controllers.add(new AnimationController(this, "launcher", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stage()) {
                    case DOWN -> PlayState.STOP;
                    case RAISING -> state.setAndContinue(raise);
                    case UP, RETURNING -> state.setAndContinue(this.raisedByAnimation() ? raise : raised);
                    case FOLDING -> state.setAndContinue(fold);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        AnimationController<BukEntity> fire = new AnimationController(this, "fire", 0, state -> PlayState.STOP);

        for (int k = 0; k < this.maxAmmo(); k++) {
            fire.triggerableAnim("fire_" + k, RawAnimation.begin().thenPlayAndHold(a + "fire_" + k));
        }

        controllers.add(fire);
    }

    protected record Rig(
        String anim,
        double turretY,
        double turretZ,
        double hingeY,
        double hingeZ,
        float elevation,
        double[] tubeX,
        double[] tubeY,
        double noseAhead,
        double sightY,
        double sightZ,
        double driverRight,
        double driverUp,
        double driverForward,
        Vec3[] headlamps,
        GroundVehicle.SeatSpot[] seats,
        int raiseTicks,
        int foldTicks
    ) {
    }
}
