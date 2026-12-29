package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class PatriotEntity extends TorCarrierEntity implements Trailer.Carrier, CanisterCovers.Holder {
    public static final int MAX_AMMO = 4;
    public static final double SEARCH_RANGE = 7500.0;
    public static final double ENGAGE_RANGE = 6500.0;
    public static final double[] WHEEL_Z = new double[]{-47.0, -24.0, 28.0, 50.0};
    static final double HITCH = 2.4375;
    static final double TRAILER = 6.84375;
    static final float LOCK = 40.0F;
    static final double BODY_FROM = -1.0625;
    static final double BODY_TO = 9.375;
    static final double BODY_HALF = 1.1875;
    static final int BODY_ROWS = 5;
    private static final double TURN_Z = 140.0;
    private static final double DECK_UP = 28.0;
    private static final double HINGE_UP = 35.0;
    private static final double HINGE_Z = 166.0;
    private static final double MOUTH_Z = 70.0;
    private static final double[] CAN_X = new double[]{-7.5, 7.5, -7.5, 7.5};
    private static final double[] CAN_Y = new double[]{43.0, 43.0, 57.5, 57.5};
    private static final float ELEVATION = 38.0F;
    private static final float RIDER_SCALE = 0.8F;
    private static final double EYE_LIFT = -0.25;
    private static final Vec3 DRIVER = new Vec3(-0.7625, 1.56875, 3.875);
    private static final Vec3 OPERATOR = new Vec3(0.7625, 1.56875, 3.875);
    private static final TorCarrierEntity.Layout LAYOUT = new TorCarrierEntity.Layout(
        "patriot",
        28.0,
        140.0,
        CAN_X,
        new double[]{0.0, 0.0, 0.0, 0.0},
        24.0,
        30.0,
        DRIVER,
        new Vec3[]{new Vec3(-0.8, 1.55, 5.1), new Vec3(0.8, 1.55, 5.1)},
        new GroundVehicle.SeatSpot[]{
            new GroundVehicle.SeatSpot(1, new AABB(-1.7, 0.9, 3.3, -0.4, 2.8, 4.8)), new GroundVehicle.SeatSpot(0, new AABB(0.4, 0.9, 3.3, 1.7, 2.8, 4.8))
        }
    );
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        5.125,
        4.5,
        1.3125,
        3.0F,
        6,
        1.0625,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(0.0, -3.0, 0.75, false), new Suspension.Contact(0.0, 0.0, 0.75, false), new Suspension.Contact(0.0, 3.0, 0.75, false)
        },
        2.8,
        0.5,
        0.2,
        0.009,
        0.05,
        2.0F,
        26.0
    );
    private final Trailer trailer = new Trailer(this, 2.4375, 6.84375, 40.0F);
    private final CanisterCovers covers = new CanisterCovers(4);
    private static final double CANISTER = 96.0;

    public PatriotEntity(EntityType<? extends PatriotEntity> type, Level level) {
        super(type, level, CHASSIS, 10);
    }

    @Override
    public Trailer trailer() {
        return this.trailer;
    }

    @Override
    public void tick() {
        super.tick();
        this.trailer.tick();
    }

    @Override
    protected Vec3 onTurret(double pivotUp, double pivotForward, double right, double up, double forward) {
        return this.trailer == null
            ? super.onTurret(pivotUp, pivotForward, right, up, forward)
            : this.trailer.onTurret(this, pivotUp, pivotForward, right, up, forward);
    }

    @Override
    protected void placeExtraParts(HullPart<GroundVehicle>[] parts, int from) {
        if (this.trailer != null) {
            this.trailer.place(parts, from, 5, -1.0625, 9.375, 1.1875, 3.4F);
        }
    }

    @Override
    protected TorCarrierEntity.Layout layout() {
        return LAYOUT;
    }

    @Override
    public byte siteKind() {
        return 24;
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
        return 7500.0;
    }

    @Override
    public double engageRange() {
        return 6500.0;
    }

    @Override
    protected double minRange() {
        return 80.0;
    }

    @Override
    public boolean engagesBallistic() {
        return true;
    }

    @Override
    protected float turretRate() {
        return this.lowered() ? 180.0F : 3.0F;
    }

    @Override
    protected float launcherRate() {
        return 30.0F;
    }

    @Override
    protected boolean laying() {
        return false;
    }

    @Override
    protected float restElevation() {
        return this.stage() == SamVehicle.Stage.UP ? 38.0F : 0.0F;
    }

    @Override
    protected float idleBearing() {
        return this.trailer == null ? 0.0F : this.trailer.bend();
    }

    public boolean lowered() {
        return this.stage() == SamVehicle.Stage.DOWN || this.stage() == SamVehicle.Stage.FOLDING;
    }

    @Override
    protected boolean readyToFold() {
        return this.trailer == null || Math.abs(Mth.wrapDegrees(this.turretYaw() - this.trailer.bend())) < 2.0F;
    }

    @Override
    protected float aimTolerance() {
        return 35.0F;
    }

    @Override
    protected double launchPush() {
        return 0.015;
    }

    @Override
    protected int launchGap() {
        return 40;
    }

    @Override
    protected int autoReloadTicks() {
        return 1200;
    }

    @Override
    protected float maxHealth() {
        return 140.0F;
    }

    @Override
    protected float armour() {
        return 0.2F;
    }

    @Override
    protected boolean foldsOnMove() {
        return true;
    }

    @Override
    protected float radarRate() {
        return 0.0F;
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.PATRIOT_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.PATRIOT.flight, distance) + 8.0;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.PATRIOT.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.PATRIOT_MISSILE.get();
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(1.75, -8.75, 0.0, 1.8, 0.0);
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int k = Math.floorMod(tube, 4);
        double e = 0.6632251F;
        double along = 99.0;
        double up = CAN_Y[k] - 35.0;
        double ahead = along * Math.cos(e) - up * Math.sin(e);
        double rise = along * Math.sin(e) + up * Math.cos(e);
        return this.onTurret(1.75, -8.75, CAN_X[k] / 16.0, (7.0 + rise) / 16.0, (-26.0 + ahead) / 16.0);
    }

    @Override
    public Vec3 launchHeading(int tube) {
        return Vec3.directionFromRotation(-38.0F, this.getYRot() + this.turretYaw());
    }

    @Override
    protected void launched(int tube) {
        super.launched(tube);
        int k = Math.floorMod(tube, 4);
        this.covers.tornOff(k, this.tickCount);
        ClientHooks.patriotLaunch(this.level(), this.tubeExit(k), this.launchHeading(k), 6.0, this.position());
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
        return this.onHull(seat.x, seat.y + -0.25, seat.z);
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        Vec3 seat = rider == this.driver() ? DRIVER : OPERATOR;
        return new GroundVehicle.SeenSeat(seat.add(0.0, 0.15, 0.0), 0.0F, 0.8F);
    }

    @Override
    protected double cullReach() {
        return Math.max(super.cullReach(), this.netShown() ? 17.0 : 12.8125);
    }
}
