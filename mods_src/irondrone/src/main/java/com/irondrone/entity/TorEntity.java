package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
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

public class TorEntity extends SamVehicle {
    public static final int MAX_AMMO = 8;
    public static final double SEARCH_RANGE = 2000.0;
    public static final double ENGAGE_RANGE = 1400.0;
    public static final double[] WHEEL_Z = new double[]{-34.5, -23.0, -11.5, 0.0, 11.5, 23.0, 34.5};
    private static final double TURRET_UP = 1.875;
    private static final double TURRET_FORWARD = 0.4;
    private static final double CELL_UP = 1.38;
    private static final double[] CELL_X = new double[]{-8.2, -2.8, 2.8, 8.2, -8.2, -2.8, 2.8, 8.2};
    private static final double[] CELL_Z = new double[]{-3.6, -3.6, -3.6, -3.6, -10.8, -10.8, -10.8, -10.8};
    private static final double SIGHT_UP = 3.75;
    private static final double RIDER_EYE = 1.02;
    private static final double DRIVER_RIGHT = -0.71875;
    private static final double DRIVER_UP = 1.26;
    private static final double DRIVER_FORWARD = 2.65;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.28125, 1.5, 3.61875), new Vec3(1.28125, 1.5, 3.61875)};
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(-1.16875, 1.41, 2.1999999999999997, -0.26875, 2.31, 3.1)),
        new GroundVehicle.SeatSpot(0, new AABB(-1.25, 2.2, -1.6, 1.25, 3.6, 1.8))
    };
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        3.625,
        3.625,
        1.6875,
        2.06F,
        5,
        1.375,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.375, 2.75, 0.1875, false),
            new Suspension.Contact(1.375, 2.75, 0.1875, false),
            new Suspension.Contact(-1.375, -2.9375, 0.1875, false),
            new Suspension.Contact(1.375, -2.9375, 0.1875, false),
            new Suspension.Contact(0.0, -2.0, 0.3625, false),
            new Suspension.Contact(0.0, 0.0, 0.3625, false),
            new Suspension.Contact(0.0, 2.0, 0.3625, false)
        },
        3.6,
        0.5,
        0.17,
        0.011,
        0.045,
        3.2F,
        32.0
    );
    private static final int RAISE_TICKS = 64;
    private static final int FOLD_TICKS = 62;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.tor.idle");
    private static final RawAnimation DESTROY = RawAnimation.begin().thenPlay("animation.tor.destroy").thenLoop("animation.tor.wreck");
    private static final RawAnimation BURNING = RawAnimation.begin().thenLoop("animation.tor.wreck");
    private static final RawAnimation RAISE = RawAnimation.begin().thenPlayAndHold("animation.tor.radar_raise");
    private static final RawAnimation FOLD = RawAnimation.begin().thenPlayAndHold("animation.tor.radar_fold");
    private static final RawAnimation RAISED = RawAnimation.begin().thenLoop("animation.tor.radar_up");
    private static final float TOR_THROW = 0.6F;

    public TorEntity(EntityType<? extends TorEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    protected TorEntity(EntityType<? extends TorEntity> type, Level level, TrackedVehicle.Chassis chassis) {
        super(type, level, chassis);
    }

    protected TorEntity(EntityType<? extends TorEntity> type, Level level, TrackedVehicle.Chassis chassis, int extraParts) {
        super(type, level, chassis, extraParts);
    }

    @Override
    public byte siteKind() {
        return 4;
    }

    @Override
    public int maxAmmo() {
        return 8;
    }

    @Override
    public double searchRange() {
        return 2000.0;
    }

    @Override
    public double engageRange() {
        return 1400.0;
    }

    @Override
    protected double minRange() {
        return 40.0;
    }

    @Override
    protected float turretRate() {
        return 4.0F;
    }

    @Override
    protected float launcherRate() {
        return 6.0F;
    }

    @Override
    protected float maxElevation() {
        return 85.0F;
    }

    @Override
    protected float aimTolerance() {
        return 25.0F;
    }

    @Override
    protected boolean leadsTurret() {
        return false;
    }

    @Override
    protected double launchPush() {
        return 0.015;
    }

    @Override
    protected int launchGap() {
        return 50;
    }

    @Override
    protected int autoReloadTicks() {
        return 800;
    }

    @Override
    protected float maxHealth() {
        return 120.0F;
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
        return 8;
    }

    @Override
    protected int nextTube() {
        return Math.max(0, this.ammo() - 1);
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        StrelaMissileEntity missile = (StrelaMissileEntity)((EntityType)ModEntities.TOR_MISSILE.get()).create(this.level());
        if (missile != null) {
            missile.thrownOut();
        }

        return missile;
    }

    @Override
    public Vec3 launchHeading(int tube) {
        return new Vec3(0.0, 1.0, 0.0);
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.TOR_COLD, distance) + 8.0;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.TOR.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.TOR_MISSILE.get();
    }

    @Override
    protected String nameKey() {
        return "entity.irondrone.tor";
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(1.875, 0.4, 0.0, 1.38, 0.0);
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int k = Math.floorMod(tube, 8);
        return this.onTurret(1.875, 0.4, -CELL_X[k] / 16.0, 1.38, -(CELL_Z[k] / 16.0 + 0.4));
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return passenger == this.driver() ? this.onHull(-0.71875, 1.385, 3.3375) : this.onHull(0.0, 2.73, 0.4);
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
        return 64;
    }

    @Override
    protected int foldTicks() {
        return 62;
    }

    @Override
    protected float radarRate() {
        return 9.0F;
    }

    @Override
    protected boolean radarMayTurn() {
        return false;
    }

    @Override
    protected void launchSound(Vec3 exit) {
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, exit.x, exit.y, exit.z, 400.0, DistantSoundPayload.torLaunch(exit.x, exit.y, exit.z), new CustomPacketPayload[0]
        );
    }

    @Override
    protected void launched(int tube) {
        this.triggerAnim("lids", "fire_" + Math.floorMod(tube, 8));
        this.throwOut(tube);
    }

    protected void throwOut(int tube) {
        ClientHooks.coldThrow(this.level(), this.tubeExit(tube), this.launchHeading(tube), this.position(), 0.6F);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(CamoNet.controller(this, "tor"));
        controllers.add(
            new AnimationController(this, "main", 0, state -> state.setAndContinue(this.isWreck() ? (this.wreckAge() < 60L ? DESTROY : BURNING) : IDLE))
        );
        controllers.add(new AnimationController(this, "radar", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stage()) {
                    case DOWN -> PlayState.STOP;
                    case RAISING -> state.setAndContinue(RAISE);
                    case UP, RETURNING -> state.setAndContinue(this.raisedByAnimation() ? RAISE : RAISED);
                    case FOLDING -> state.setAndContinue(FOLD);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        AnimationController<TorEntity> lids = new AnimationController(this, "lids", 0, state -> PlayState.STOP);

        for (int k = 0; k < 8; k++) {
            lids.triggerableAnim("fire_" + k, RawAnimation.begin().thenPlayAndHold("animation.tor.fire_" + k));
        }

        controllers.add(lids);
    }
}
