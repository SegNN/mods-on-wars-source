package com.irondrone.entity;

import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class Tos2Entity extends HimarsEntity {
    private static final HimarsEntity.Pod TOS2_POD = new HimarsEntity.Pod(
        26.0,
        -45.0,
        35.0,
        35.0,
        77.0,
        new double[]{-12.5, -7.5, -2.5, 2.5, 7.5, 12.5, -12.5, -7.5, -2.5, 2.5, 7.5, 12.5, -12.5, -7.5, -2.5, 2.5, 7.5, 12.5},
        new double[]{13.0, 13.0, 13.0, 13.0, 13.0, 13.0, 8.0, 8.0, 8.0, 8.0, 8.0, 8.0, 3.0, 3.0, 3.0, 3.0, 3.0, 3.0},
        40.0F
    );
    private static final double RANGE_ERROR = 0.012;
    private static final double DEFLECTION_ERROR = 0.008;
    private double offsetAlong;
    private double offsetAcross;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-0.78125, 1.0625, 5.1875), new Vec3(0.78125, 1.0625, 5.1875)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-0.96875, 1.21875, -4.5625), new Vec3(0.96875, 1.21875, -4.5625)};

    public Tos2Entity(EntityType<? extends Tos2Entity> type, Level level) {
        super(type, level, ArmyTruckEntity.Kind.TOS2, TOS2_POD);
    }

    @Nullable
    @Override
    public Item podItem(HimarsEntity.Ammo ammo) {
        return ammo == HimarsEntity.Ammo.HE ? (Item)ModItems.TOS2_ROCKETS.get() : null;
    }

    @Override
    public byte siteKind() {
        return 19;
    }

    @Override
    protected EntityType<HimarsRocketEntity> rocketType() {
        return (EntityType<HimarsRocketEntity>)ModEntities.TOS2_ROCKET.get();
    }

    @Override
    protected int deployTicks() {
        return 68;
    }

    @Override
    protected double launchPush() {
        return 0.01;
    }

    @Override
    protected int salvoGap() {
        return 10 + this.random.nextInt(8);
    }

    @Override
    public double minRange() {
        return 80.0;
    }

    @Override
    public double maxRange() {
        return 1200.0;
    }

    @Override
    public double[] spread(double far) {
        return Artillery.patch(far, 0.012, 0.008);
    }

    @Override
    public boolean order(Player player, @Nullable BlockPos target, int count, int area) {
        this.offsetAlong = area > 0 ? this.random.nextGaussian() * 0.6 : 0.0;
        this.offsetAcross = area > 0 ? this.random.nextGaussian() * 0.6 : 0.0;
        return super.order(player, target, count, area);
    }

    @Override
    protected boolean guided() {
        return false;
    }

    @Override
    protected Vec3 fall(Vec3 target) {
        return Artillery.fall(this.random, this.position(), target, 0.012, 0.008, this.offsetAlong, this.offsetAcross);
    }

    @Override
    public Vec3[] headlamps() {
        return HEADLAMPS;
    }

    @Override
    public Vec3[] taillamps() {
        return TAILLAMPS;
    }

    @Override
    public Vec3 exhaust() {
        return new Vec3(0.875, 0.875, 0.25);
    }
}
