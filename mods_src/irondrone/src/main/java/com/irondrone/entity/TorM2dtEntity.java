package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TorM2dtEntity extends TorCarrierEntity implements Trailer.Carrier {
    public static final double[] WHEEL_Z = new double[]{-36.0, -21.4, -6.8, 7.8, 22.4, 37.0};
    static final double HITCH = 4.25;
    static final double TRAILER = 4.15625;
    static final float LOCK = 38.0F;
    static final double BODY_FROM = 0.75;
    static final double BODY_TO = 7.25;
    static final double BODY_HALF = 1.5625;
    static final int BODY_ROWS = 4;
    private static final TorCarrierEntity.Layout LAYOUT = new TorCarrierEntity.Layout(
        "tor_m2dt",
        49.0,
        133.0,
        new double[]{-7.5, -2.5, 2.5, 7.5, -7.5, -2.5, 2.5, 7.5},
        new double[]{-4.0, -4.0, -4.0, -4.0, 3.0, 3.0, 3.0, 3.0},
        26.0,
        79.0,
        new Vec3(-0.6875, 1.55, 3.25),
        new Vec3[]{new Vec3(-0.9125, 1.625, 4.4875), new Vec3(0.9125, 1.625, 4.4875)},
        new GroundVehicle.SeatSpot[]{
            new GroundVehicle.SeatSpot(1, new AABB(-1.6, 1.0, -3.8, 1.6, 3.2, 4.6)), new GroundVehicle.SeatSpot(0, new AABB(-6.0, 0.5, -12.0, 6.0, 5.2, -3.8))
        }
    );
    static final TrackedVehicle.Chassis CHASSIS = chassis(5.0);
    private final Trailer trailer = new Trailer(this, 4.25, 4.15625, 38.0F);

    static TrackedVehicle.Chassis chassis(double roof) {
        return new TrackedVehicle.Chassis(
            4.5,
            3.75,
            1.5625,
            2.9F,
            5,
            1.1875,
            Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
            new Suspension.Contact[]{
                new Suspension.Contact(-1.1875, 3.1875, 0.28125, false),
                new Suspension.Contact(1.1875, 3.1875, 0.28125, false),
                new Suspension.Contact(-1.1875, -3.03125, 0.26875, false),
                new Suspension.Contact(1.1875, -3.03125, 0.26875, false),
                new Suspension.Contact(0.0, -2.0, 0.375, false),
                new Suspension.Contact(0.0, 0.0, 0.375, false),
                new Suspension.Contact(0.0, 2.0, 0.375, false)
            },
            roof,
            0.42,
            0.25,
            0.008,
            0.04,
            2.2F,
            30.0
        );
    }

    public TorM2dtEntity(EntityType<? extends TorM2dtEntity> type, Level level) {
        super(type, level, CHASSIS, 8);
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
    protected Vec3 turretSeat(double up, double forward) {
        double back = -forward - 4.25;
        return this.onHull(this.trailer.right(0.0, back), up + this.trailer.lift(back), this.trailer.forward(0.0, back));
    }

    @Override
    protected void placeExtraParts(HullPart<GroundVehicle>[] parts, int from) {
        if (this.trailer != null) {
            this.trailer.place(parts, from, 4, 0.75, 7.25, 1.5625, 3.06F);
        }
    }

    @Override
    protected TorCarrierEntity.Layout layout() {
        return LAYOUT;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.TOR_M2DT.get();
    }

    @Override
    protected double cullReach() {
        return Math.max(super.cullReach(), this.netShown() ? 16.5 : 12.5);
    }
}
