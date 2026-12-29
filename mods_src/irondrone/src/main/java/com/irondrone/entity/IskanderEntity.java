package com.irondrone.entity;

import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class IskanderEntity extends HimarsEntity {
    private static final double MIDDLE_UP = 88.0;
    private static final double MIDDLE_BACK = 88.0;
    private static final double HALF = 58.0;
    private static final HimarsEntity.Pod ISKANDER_POD = new HimarsEntity.Pod(
        88.0, -67.0, 0.0, 88.0, 58.0, new double[]{-11.0, 11.0}, new double[]{0.0, 0.0}, 90.0F
    );
    private static final double MIN = 2000.0;
    private static final double MAX = 40000.0;
    private static final double CEP = 6.0;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.3125, 1.3125, 6.5), new Vec3(1.3125, 1.3125, 6.5)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-1.171875, 1.078125, -6.35), new Vec3(1.171875, 1.078125, -6.35)};

    public IskanderEntity(EntityType<? extends IskanderEntity> type, Level level) {
        super(type, level, ArmyTruckEntity.Kind.ISKANDER, ISKANDER_POD);
    }

    @Nullable
    @Override
    public Item podItem(HimarsEntity.Ammo ammo) {
        return ammo == HimarsEntity.Ammo.ISKANDER ? (Item)ModItems.ISKANDER_MISSILES.get() : null;
    }

    @Override
    protected boolean takes(HimarsEntity.Ammo ammo) {
        return ammo == HimarsEntity.Ammo.ISKANDER;
    }

    @Override
    public byte siteKind() {
        return 23;
    }

    @Override
    protected EntityType<HimarsRocketEntity> rocketType() {
        return (EntityType<HimarsRocketEntity>)ModEntities.ISKANDER_MISSILE.get();
    }

    @Override
    protected int deployTicks() {
        return 88;
    }

    @Override
    protected double launchPush() {
        return 0.08;
    }

    @Override
    protected int salvoGap() {
        return 60 + this.random.nextInt(40);
    }

    @Override
    protected double exit() {
        return -0.2;
    }

    @Override
    protected float finYaw() {
        return this.getYRot();
    }

    @Override
    protected boolean traverses() {
        return false;
    }

    @Override
    public double minRange() {
        return 2000.0;
    }

    @Override
    public double maxRange() {
        return 40000.0;
    }

    @Override
    public double[] spread(double far) {
        return new double[]{14.0, 14.0};
    }

    @Override
    protected Vec3 fall(Vec3 target) {
        double sigma = 5.095974180397486;
        return target.add(Mth.clamp(this.random.nextGaussian(), -3.0, 3.0) * sigma, 0.0, Mth.clamp(this.random.nextGaussian(), -3.0, 3.0) * sigma);
    }

    @Override
    public double flightSeconds(double far) {
        return HimarsRocketEntity.flightSeconds(this.level(), (EntityType<HimarsRocketEntity>)ModEntities.ISKANDER_MISSILE.get(), far, 90.0);
    }

    @Override
    public Vec3 mouth(int tube, float yaw) {
        int t = Mth.clamp(tube, 0, this.pod.tubes() - 1);
        return this.onHullPoint(this.pod.tubeRight()[t] / 16.0, 5.5, -5.5);
    }

    @Override
    public Vec3 tubeDirection(float yaw) {
        return this.onHull(0.0, 1.0, 0.0).normalize();
    }

    @Override
    protected float cookOff(int left) {
        return 8 + 3 * left;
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
        return new Vec3(1.25, 3.5625, 1.75);
    }

    @Override
    protected double cullTop() {
        return Math.max(super.cullTop(), 10.5);
    }
}
