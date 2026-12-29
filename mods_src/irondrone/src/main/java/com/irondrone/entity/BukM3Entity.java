package com.irondrone.entity;

import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BukM3Entity extends BukEntity {
    public static final int MAX_AMMO = 6;
    public static final double SEARCH_RANGE = 5000.0;
    public static final double ENGAGE_RANGE = 4000.0;
    public static final double[] WHEEL_Z = new double[]{-47.0, -33.0, -19.0, -5.0, 9.0, 23.0, 37.0};
    private static final BukEntity.Rig RIG = new BukEntity.Rig(
        "buk_m3",
        31.0,
        -22.0,
        47.0,
        41.0,
        62.0F,
        new double[]{10.0, 0.0, -10.0, 10.0, 0.0, -10.0},
        new double[]{49.5, 49.5, 49.5, 59.5, 59.5, 59.5},
        83.0,
        69.8,
        -64.6,
        -0.4375,
        0.7875,
        3.9,
        new Vec3[]{new Vec3(-1.28125, 1.2625, 4.5875), new Vec3(1.28125, 1.2625, 4.5875)},
        new GroundVehicle.SeatSpot[]{
            new GroundVehicle.SeatSpot(1, new AABB(-0.8875, 1.1, 3.4499999999999997, 0.012500000000000011, 2.0, 4.35)),
            new GroundVehicle.SeatSpot(0, new AABB(-1.25, 2.0, -0.6, 1.25, 3.6, 4.8))
        },
        76,
        76
    );
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        4.4375,
        4.4375,
        1.6875,
        2.1F,
        6,
        1.3625,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.3625, 3.6875, 0.1875, false),
            new Suspension.Contact(1.3625, 3.6875, 0.1875, false),
            new Suspension.Contact(-1.3625, -2.9375, 0.1875, false),
            new Suspension.Contact(1.3625, -2.9375, 0.1875, false),
            new Suspension.Contact(0.0, -2.5, 0.3625, false),
            new Suspension.Contact(0.0, 0.0, 0.3625, false),
            new Suspension.Contact(0.0, 2.5, 0.3625, false)
        },
        4.1,
        0.46,
        0.15,
        0.01,
        0.045,
        2.8F,
        32.0
    );

    public BukM3Entity(EntityType<? extends BukM3Entity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    public byte siteKind() {
        return 18;
    }

    @Override
    protected BukEntity.Rig rig() {
        return RIG;
    }

    @Override
    public int maxAmmo() {
        return 6;
    }

    @Override
    public double searchRange() {
        return 5000.0;
    }

    @Override
    public double engageRange() {
        return 4000.0;
    }

    @Override
    protected int launchGap() {
        return 50;
    }

    @Override
    protected float maxHealth() {
        return 150.0F;
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.BUK_M3_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.BUK_M3.flight, distance) + 8.0;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.BUK_M3.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.BUK_M3_MISSILE.get();
    }

    @Override
    protected String nameKey() {
        return "entity.irondrone.buk_m3";
    }
}
