package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class IrisTEntity extends TorCarrierEntity implements CanisterCovers.Holder {
    public static final int MAX_AMMO = 8;
    public static final double SEARCH_RANGE = 4000.0;
    public static final double ENGAGE_RANGE = 3000.0;
    public static final double[] WHEEL_Z = new double[]{-58.0, -28.0, 28.0, 52.0};
    private static final double[] CELL_X = new double[]{-15.5, -7.0, 7.0, 15.5, -15.5, -7.0, 7.0, 15.5};
    private static final double[] CELL_Z = new double[]{83.5, 83.5, 83.5, 83.5, 92.0, 92.0, 92.0, 92.0};
    private static final double MOUTH_UP = 99.0;
    private static final double PACK_Z = 88.0;
    private static final double CANISTER = 63.0;
    private static final float RIDER_SCALE = 0.8F;
    private static final double EYE_LIFT = -0.125;
    private static final Vec3 DRIVER = new Vec3(-0.6875, 1.9, 3.90625);
    private static final Vec3 OPERATOR = new Vec3(0.6875, 1.9, 3.90625);
    private static final TorCarrierEntity.Layout LAYOUT = new TorCarrierEntity.Layout(
        "iris_t",
        34.0,
        79.0,
        CELL_X,
        CELL_Z,
        63.0,
        30.0,
        DRIVER,
        new Vec3[]{new Vec3(-0.796875, 1.03125, 5.375), new Vec3(0.796875, 1.03125, 5.375)},
        new GroundVehicle.SeatSpot[]{
            new GroundVehicle.SeatSpot(1, new AABB(-1.3, 1.6, 2.9, -0.05, 3.3, 5.2)), new GroundVehicle.SeatSpot(0, new AABB(0.05, 1.6, 2.9, 1.3, 3.3, 5.2))
        }
    );
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        5.375,
        5.25,
        1.3125,
        3.3F,
        7,
        1.0625,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(0.0, -3.0, 0.75, false), new Suspension.Contact(0.0, 0.0, 0.75, false), new Suspension.Contact(0.0, 3.0, 0.75, false)
        },
        4.0,
        0.6,
        0.3,
        0.012,
        0.05,
        2.6F,
        28.0
    );
    private final CanisterCovers covers = new CanisterCovers(8);

    public IrisTEntity(EntityType<? extends IrisTEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    protected TorCarrierEntity.Layout layout() {
        return LAYOUT;
    }

    @Override
    public byte siteKind() {
        return 20;
    }

    @Override
    public boolean hasConsole() {
        return true;
    }

    @Override
    public int maxAmmo() {
        return 8;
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
        return 30.0;
    }

    @Override
    protected float turretRate() {
        return 30.0F;
    }

    @Override
    protected float launcherRate() {
        return 30.0F;
    }

    @Override
    protected float aimTolerance() {
        return 180.0F;
    }

    @Override
    protected double launchPush() {
        return 0.018;
    }

    @Override
    protected int launchGap() {
        return 40;
    }

    @Override
    protected int autoReloadTicks() {
        return 900;
    }

    @Override
    protected float maxHealth() {
        return 110.0F;
    }

    @Override
    protected float armour() {
        return 0.3F;
    }

    @Override
    protected boolean foldsOnMove() {
        return true;
    }

    @Override
    protected boolean readyToFold() {
        return true;
    }

    @Override
    protected float radarRate() {
        return 0.0F;
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.IRIS_T_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.IRIS_T.flight, distance) + 8.0;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.IRIS_T.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.IRIS_T_MISSILE.get();
    }

    @Override
    public Vec3 trunnion() {
        return this.position().add(this.onHull(0.0, 6.1875, -5.5));
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int k = Math.floorMod(tube, 8);
        return this.position().add(this.onHull(CELL_X[k] / 16.0, 6.1875, -CELL_Z[k] / 16.0));
    }

    @Override
    protected void launched(int tube) {
        super.launched(tube);
        int k = Math.floorMod(tube, 8);
        this.covers.tornOff(k, this.tickCount);
        Vec3 up = this.onHull(0.0, 1.0, 0.0).normalize();
        ClientHooks.patriotLaunch(this.level(), this.tubeExit(k), up, 3.9375, this.position());
    }

    @Override
    protected void throwOut(int tube) {
    }

    @Override
    public boolean coverOn(int k) {
        return this.covers.on(k, this.ammo());
    }

    @Override
    public boolean coverFlying(int k) {
        return this.covers.flying(k, this.tickCount);
    }

    @Override
    protected boolean boardsAtWheel() {
        return true;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        Vec3 seat = passenger == this.driver() ? DRIVER : OPERATOR;
        return this.onHull(seat.x, seat.y + -0.125, seat.z);
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        Vec3 seat = rider == this.driver() ? DRIVER : OPERATOR;
        return new GroundVehicle.SeenSeat(seat.add(0.0, 0.15, 0.0), 0.0F, 0.8F);
    }
}
