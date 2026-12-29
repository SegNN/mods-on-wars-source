package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TorM2kmEntity extends TorCarrierEntity {
    public static final double[] WHEEL_Z = new double[]{-54.0, -24.0, 31.0, 53.0};
    private static final TorCarrierEntity.Layout LAYOUT = new TorCarrierEntity.Layout(
        "tor_m2km",
        50.0,
        27.0,
        new double[]{-7.5, -2.5, 2.5, 7.5, -7.5, -2.5, 2.5, 7.5},
        new double[]{-4.0, -4.0, -4.0, -4.0, 3.0, 3.0, 3.0, 3.0},
        26.0,
        80.0,
        new Vec3(-0.6875, 1.5375, 3.5),
        new Vec3[]{new Vec3(-0.90625, 1.46875, 4.6875), new Vec3(0.90625, 1.46875, 4.6875)},
        new GroundVehicle.SeatSpot[]{
            new GroundVehicle.SeatSpot(1, new AABB(-1.3, 1.3, 2.75, 1.3, 3.0, 4.75)), new GroundVehicle.SeatSpot(0, new AABB(-1.4, 1.7, -4.9, 1.4, 5.0, 1.7))
        }
    );
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        4.875,
        5.0625,
        1.3125,
        3.1F,
        7,
        1.03125,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(0.0, -3.0, 0.75, false), new Suspension.Contact(0.0, 0.0, 0.75, false), new Suspension.Contact(0.0, 3.0, 0.75, false)
        },
        5.0,
        0.6,
        0.3,
        0.012,
        0.05,
        2.6F,
        28.0
    );

    public TorM2kmEntity(EntityType<? extends TorM2kmEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    protected TorCarrierEntity.Layout layout() {
        return LAYOUT;
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.TOR_M2KM.get();
    }
}
