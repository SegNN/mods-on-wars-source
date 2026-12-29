package com.irondrone.entity;

import com.irondrone.item.HimarsPodItem;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class TornadoEntity extends HimarsEntity {
    private static final HimarsEntity.Pod TORNADO_POD = new HimarsEntity.Pod(
        28.0,
        -64.0,
        23.0,
        34.0,
        109.0,
        new double[]{-15.0, -9.0, 9.0, 15.0, -15.0, -9.0, 9.0, 15.0, -9.0, -3.0, 3.0, 9.0},
        new double[]{1.5, 1.5, 1.5, 1.5, 7.5, 7.5, 7.5, 7.5, 13.5, 13.5, 13.5, 13.5},
        55.0F
    );
    private static final double RANGE_ERROR = 0.008;
    private static final double DEFLECTION_ERROR = 0.005;
    private double offsetAlong;
    private double offsetAcross;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.09375, 1.53125, 6.1875), new Vec3(1.09375, 1.53125, 6.1875)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-0.6875, 1.34375, -5.5), new Vec3(0.6875, 1.34375, -5.5)};

    public TornadoEntity(EntityType<? extends TornadoEntity> type, Level level) {
        super(type, level, ArmyTruckEntity.Kind.TORNADO, TORNADO_POD);
    }

    @Nullable
    @Override
    public Item podItem(HimarsEntity.Ammo ammo) {
        return switch (ammo) {
            case HE -> (HimarsPodItem)ModItems.TORNADO_ROCKETS_HE.get();
            case CLUSTER -> (HimarsPodItem)ModItems.TORNADO_ROCKETS_CLUSTER.get();
            case ATACMS, ISKANDER, NEPTUNE, NONE -> null;
        };
    }

    @Override
    public byte siteKind() {
        return 13;
    }

    @Override
    protected EntityType<HimarsRocketEntity> rocketType() {
        return (EntityType<HimarsRocketEntity>)ModEntities.TORNADO_ROCKET.get();
    }

    @Override
    protected int deployTicks() {
        return 68;
    }

    @Override
    protected double launchPush() {
        return 0.03;
    }

    @Override
    protected int salvoGap() {
        return 50 + this.random.nextInt(30);
    }

    @Override
    protected double exit() {
        return -4.0;
    }

    @Override
    public double minRange() {
        return 200.0;
    }

    @Override
    public double maxRange() {
        return 3600.0;
    }

    @Override
    public double[] spread(double far) {
        return Artillery.patch(far, 0.008, 0.005);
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
        return Artillery.fall(this.random, this.position(), target, 0.008, 0.005, this.offsetAlong, this.offsetAcross);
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
        return new Vec3(1.0, 2.4375, 4.125);
    }

    @Override
    protected double cullTop() {
        return Math.max(super.cullTop(), 8.5);
    }
}
