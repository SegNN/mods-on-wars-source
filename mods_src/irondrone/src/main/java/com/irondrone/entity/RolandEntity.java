package com.irondrone.entity;

import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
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

public class RolandEntity extends SamVehicle {
    public static final int MAX_AMMO = 2;
    public static final double SEARCH_RANGE = 1800.0;
    public static final double ENGAGE_RANGE = 1400.0;
    public static final double[] WHEEL_Z = new double[]{-47.0, -24.0, 28.0, 50.0};
    private static final double TURRET_UP = 3.25;
    private static final double TURRET_FORWARD = -1.3125;
    private static final double ARM_SIDE = 0.78125;
    private static final double ARM_UP = 0.59375;
    private static final double MOUTH_ALONG = 2.15625;
    private static final double MOUTH_UNDER = 0.0;
    private static final double SIGHT_UP = 4.375;
    private static final double RIDER_EYE = 1.02;
    private static final double DRIVER_RIGHT = -0.7625;
    private static final double DRIVER_UP = 1.33;
    private static final double DRIVER_FORWARD = 3.875;
    private static final Vec3 DRIVER_HIP = new Vec3(-0.7625, 1.71875, 3.875);
    private static final float RIDER_SCALE = 0.8F;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-0.8, 1.55, 5.1), new Vec3(0.8, 1.55, 5.1)};
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(-1.3, 0.9, 3.1, 1.3, 2.7, 5.1)), new GroundVehicle.SeatSpot(0, new AABB(-1.4, 1.6, -5.0, 1.4, 5.6, 0.8))
    };
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        5.125,
        5.0,
        1.3125,
        3.2F,
        7,
        1.0625,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(0.0, -3.0, 0.75, false), new Suspension.Contact(0.0, 0.0, 0.75, false), new Suspension.Contact(0.0, 3.0, 0.75, false)
        },
        5.5,
        0.6,
        0.3,
        0.012,
        0.05,
        2.6F,
        28.0
    );
    private static final int RAISE_TICKS = 56;
    private static final int FOLD_TICKS = 55;
    private static final float ARMS_REST = 20.0F;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.flarakpz.idle");
    private static final RawAnimation DESTROY = RawAnimation.begin().thenPlay("animation.flarakpz.destroy").thenLoop("animation.flarakpz.wreck");
    private static final RawAnimation BURNING = RawAnimation.begin().thenLoop("animation.flarakpz.wreck");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlayAndHold("animation.flarakpz.deploy");
    private static final RawAnimation STOW = RawAnimation.begin().thenPlayAndHold("animation.flarakpz.stow");
    private static final RawAnimation STOWED = RawAnimation.begin().thenLoop("animation.flarakpz.stowed");

    public RolandEntity(EntityType<? extends RolandEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    public byte siteKind() {
        return 5;
    }

    @Override
    public int maxAmmo() {
        return 2;
    }

    @Override
    public int maxReserve() {
        return 8;
    }

    @Override
    public double searchRange() {
        return 1800.0;
    }

    @Override
    public double engageRange() {
        return 1400.0;
    }

    @Override
    protected double minRange() {
        return 30.0;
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
    protected float aimTolerance() {
        return 8.0F;
    }

    @Override
    protected double launchPush() {
        return 0.012;
    }

    @Override
    protected int launchGap() {
        return 40;
    }

    @Override
    protected int autoReloadTicks() {
        return 200;
    }

    @Override
    protected float maxHealth() {
        return 110.0F;
    }

    @Override
    protected float blastFactor() {
        return 1.5F;
    }

    @Override
    protected float armour() {
        return 0.4F;
    }

    @Override
    public int tubes() {
        return 2;
    }

    @Override
    protected int nextTube() {
        return Math.max(0, this.ammo() - 1);
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.ROLAND_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.ROLAND.flight, distance);
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.ROLAND.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.ROLAND_MISSILE.get();
    }

    @Override
    protected String nameKey() {
        return "entity.irondrone.roland";
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(3.25, -1.3125, 0.0, 0.59375, 0.0);
    }

    @Override
    public Vec3 tubeExit(int tube) {
        double e = this.launcherPitch() * (float) (Math.PI / 180.0);
        double along = 2.15625 * Math.cos(e) + 0.0 * Math.sin(e);
        double up = 2.15625 * Math.sin(e) - 0.0 * Math.cos(e);
        return this.onTurret(3.25, -1.3125, Math.floorMod(tube, 2) == 0 ? -0.78125 : 0.78125, 0.59375 + up, along);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return passenger == this.driver() ? this.onHull(-0.7625, 1.33, 3.875) : this.onHull(0.0, 3.355, -1.3125);
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        return rider != this.driver() && (this.driver() != null || rider != this.operator()) ? null : new GroundVehicle.SeenSeat(DRIVER_HIP, 0.0F, 0.8F);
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
    protected int raiseTicks() {
        return 56;
    }

    @Override
    protected int foldTicks() {
        return 55;
    }

    @Override
    protected float radarRate() {
        return 12.0F;
    }

    @Override
    protected float restElevation() {
        return 20.0F;
    }

    @Override
    protected boolean readyToFold() {
        return super.readyToFold() && Math.abs(this.launcherPitch() - 20.0F) < 0.5F;
    }

    public boolean armsUp() {
        return this.stage() == SamVehicle.Stage.UP || this.stage() == SamVehicle.Stage.RETURNING;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(CamoNet.controller(this, "flarakpz"));
        controllers.add(
            new AnimationController(this, "main", 0, state -> state.setAndContinue(this.isWreck() ? (this.wreckAge() < 60L ? DESTROY : BURNING) : IDLE))
        );
        controllers.add(new AnimationController(this, "launchers", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stage()) {
                    case DOWN -> state.setAndContinue(STOWED);
                    case RAISING -> state.setAndContinue(DEPLOY);
                    case UP, RETURNING -> this.raisedByAnimation() ? state.setAndContinue(DEPLOY) : PlayState.STOP;
                    case FOLDING -> state.setAndContinue(STOW);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        controllers.add(
            new AnimationController(this, "fire", 0, state -> PlayState.STOP)
                .triggerableAnim("fire_l", RawAnimation.begin().thenPlayAndHold("animation.flarakpz.fire_l"))
                .triggerableAnim("fire_r", RawAnimation.begin().thenPlayAndHold("animation.flarakpz.fire_r"))
        );
    }

    @Override
    protected void launchSound(Vec3 exit) {
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(),
            null,
            exit.x,
            exit.y,
            exit.z,
            400.0,
            DistantSoundPayload.rolandLaunch(exit.x, exit.y, exit.z),
            new CustomPacketPayload[0]
        );
    }

    @Override
    protected void launched(int tube) {
        this.triggerAnim("fire", Math.floorMod(tube, 2) == 0 ? "fire_l" : "fire_r");
    }
}
