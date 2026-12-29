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

public class S300Entity extends TorCarrierEntity implements CanisterCovers.Holder {
    public static final int MAX_AMMO = 4;
    public static final double SEARCH_RANGE = 7000.0;
    public static final double ENGAGE_RANGE = 6000.0;
    public static final double[] WHEEL_Z = new double[]{-56.0, -21.0, 31.0, 66.0};
    private static final double[] CELL_X = new double[]{-8.0, 8.0, -8.0, 8.0};
    private static final double[] CELL_Z = new double[]{99.0, 99.0, 115.0, 115.0};
    private static final double MOUTH_UP = 128.6;
    private static final double PACK_Z = 107.0;
    private static final float RIDER_SCALE = 0.8F;
    private static final double DRIVER_EYE_LIFT = 0.125;
    private static final Vec3 DRIVER = new Vec3(-1.015625, 1.5375, 4.9375);
    private static final Vec3 OPERATOR = new Vec3(-1.015625, 1.725, 3.875);
    private static final TorCarrierEntity.Layout LAYOUT = new TorCarrierEntity.Layout(
        "s300_5p85",
        29.0,
        90.0,
        CELL_X,
        CELL_Z,
        63.0,
        30.0,
        DRIVER,
        new Vec3[]{new Vec3(-1.3125, 1.4375, 6.0), new Vec3(1.3125, 1.4375, 6.0)},
        new GroundVehicle.SeatSpot[]{
            new GroundVehicle.SeatSpot(1, new AABB(-1.6, 1.3, 4.4, -0.45, 3.1, 6.0)), new GroundVehicle.SeatSpot(0, new AABB(-1.6, 1.6, 3.4, -0.45, 3.1, 4.4))
        }
    );
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        6.09375,
        6.25,
        1.53125,
        3.8F,
        8,
        1.1875,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(0.0, -3.0, 0.78125, false),
            new Suspension.Contact(0.0, 0.0, 0.78125, false),
            new Suspension.Contact(0.0, 3.0, 0.78125, false)
        },
        3.9,
        0.55,
        0.25,
        0.01,
        0.05,
        2.3F,
        28.0
    );
    private final CanisterCovers covers = new CanisterCovers(4);

    public S300Entity(EntityType<? extends S300Entity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    protected TorCarrierEntity.Layout layout() {
        return LAYOUT;
    }

    @Override
    protected boolean boardsAtWheel() {
        return true;
    }

    @Override
    public byte siteKind() {
        return 21;
    }

    @Override
    public boolean hasConsole() {
        return true;
    }

    @Override
    public int maxAmmo() {
        return 4;
    }

    @Override
    public int tubes() {
        return 4;
    }

    @Override
    public double searchRange() {
        return 7000.0;
    }

    @Override
    public double engageRange() {
        return 6000.0;
    }

    @Override
    protected double minRange() {
        return 60.0;
    }

    @Override
    public boolean engagesBallistic() {
        return true;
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
        return 0.02;
    }

    @Override
    protected int launchGap() {
        return 50;
    }

    @Override
    protected int autoReloadTicks() {
        return 1200;
    }

    @Override
    protected float maxHealth() {
        return 150.0F;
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
        return (StrelaMissileEntity)((EntityType)ModEntities.S300_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.S300.flight, distance) + 8.0;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.S300.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.S300_MISSILE.get();
    }

    @Override
    public Vec3 trunnion() {
        return this.position().add(this.onHull(0.0, 8.0375, -6.6875));
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int k = Math.floorMod(tube, 4);
        return this.position().add(this.onHull(CELL_X[k] / 16.0, 8.0375, -CELL_Z[k] / 16.0));
    }

    @Override
    protected void launched(int tube) {
        super.launched(tube);
        int k = Math.floorMod(tube, 4);
        this.covers.tornOff(k, this.tickCount);
        ClientHooks.s300Launch(this.level(), this.tubeExit(k), this.onHull(0.0, 1.0, 0.0).normalize(), this.position());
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
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        Vec3 seat = passenger == this.driver() ? DRIVER : OPERATOR;
        return this.onHull(seat.x, seat.y + (passenger == this.driver() ? 0.125 : 0.0), seat.z);
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        Vec3 seat = rider == this.driver() ? DRIVER : OPERATOR;
        return new GroundVehicle.SeenSeat(seat.add(0.0, 0.15, 0.0), 0.0F, 0.8F);
    }
}
