package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ShilkaEntity extends GepardEntity {
    public static final int MAX_AMMO = 1000;
    private static final float MAX_HEALTH = 100.0F;
    private static final double[] WHEEL_Z = new double[]{-30.6, -16.3, -4.25, 7.85, 19.9, 32.0};
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        3.46875,
        3.25,
        1.4375,
        1.59375F,
        5,
        1.20625,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.20625, 2.8625, 0.25, false),
            new Suspension.Contact(1.20625, 2.8625, 0.25, false),
            new Suspension.Contact(-1.20625, -2.7, 0.2875, false),
            new Suspension.Contact(1.20625, -2.7, 0.2875, false),
            new Suspension.Contact(0.0, -1.8, 0.375, false),
            new Suspension.Contact(0.0, 0.0, 0.375, false),
            new Suspension.Contact(0.0, 1.8, 0.375, false)
        },
        3.7,
        0.5,
        0.15,
        0.01,
        0.035,
        2.8F,
        30.0
    );
    private static final double RING_FORWARD = 0.375;
    private static final double RING_Y = 1.59375;
    private static final double TRUNNION_BACK = -0.875;
    private static final double TRUNNION_Y = 1.96875;
    private static final double GUN_SIDE = 0.140625;
    private static final double BARREL_UP = 0.025;
    private static final double MUZZLE = 2.140625;
    private static final double SEAT_Y = 1.63625;
    private static final Vec3 DRIVER = new Vec3(-0.46875, 0.98, 2.5625);
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(DRIVER.x - 0.4, 1.0, DRIVER.z - 0.45, DRIVER.x + 0.4, 2.0, DRIVER.z + 0.45)),
        new GroundVehicle.SeatSpot(0, new AABB(-1.4, 1.5, -1.125, 1.4, 2.8, 1.875))
    };
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.18125, 1.46875, 2.925), new Vec3(1.18125, 1.46875, 2.925)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-1.2625, 1.48125, -2.975), new Vec3(1.2625, 1.48125, -2.975)};
    private static final int RADAR_UP_TICKS = 66;
    private static final float RADAR_AHEAD = 180.0F;
    private int radarUp;
    private boolean radarReturning;
    private boolean radarWasUp;

    public ShilkaEntity(EntityType<? extends ShilkaEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    public boolean radarOn() {
        return super.radarOn() && this.radarUp >= 66;
    }

    @Override
    public boolean radarTurnedByCode() {
        return this.radarUp >= 66 || this.radarReturning;
    }

    @Nullable
    @Override
    protected Boolean radarRaised() {
        if (this.isWreck()) {
            return null;
        } else if (!super.radarOn() && !this.radarReturning) {
            return this.radarWasUp ? Boolean.FALSE : null;
        } else {
            this.radarWasUp = true;
            return Boolean.TRUE;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (super.radarOn()) {
                this.radarReturning = false;
                if (++this.radarUp == 66) {
                    this.radar = this.radarO = 180.0F;
                }
            } else {
                if (this.radarUp >= 66) {
                    this.radarReturning = true;
                }

                this.radarUp = 0;
                if (this.radarReturning) {
                    float off = Mth.wrapDegrees(180.0F - this.radar);
                    if (Math.abs(off) < 1.0F) {
                        this.radar = 180.0F;
                        this.radarReturning = false;
                    } else {
                        this.radar += off * 0.3F;
                    }
                }
            }
        }
    }

    @Override
    protected String animationPrefix() {
        return "shilka";
    }

    @Override
    protected String hatchAnimation() {
        return "gunner_hatch";
    }

    @Override
    protected boolean hatchManned() {
        return this.operator() != null;
    }

    @Override
    protected String burningAnimation() {
        return "wreck";
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.SHILKA.get();
    }

    @Override
    public byte siteKind() {
        return 7;
    }

    @Override
    public int maxAmmo() {
        return 1000;
    }

    @Override
    protected float maxHealth() {
        return 100.0F;
    }

    @Override
    protected float turretRate() {
        return 7.0F;
    }

    @Override
    protected float gunRate() {
        return 6.0F;
    }

    @Override
    protected float minElevation() {
        return -4.0F;
    }

    @Override
    protected double ringForward() {
        return 0.375;
    }

    @Override
    protected double ringY() {
        return 1.59375;
    }

    @Override
    protected double trunnionBack() {
        return -0.875;
    }

    @Override
    protected double trunnionY() {
        return 1.96875;
    }

    @Override
    protected double gunSide() {
        return 0.140625;
    }

    @Override
    protected double barrelUp() {
        return 0.025;
    }

    @Override
    protected double muzzleAhead() {
        return 2.140625;
    }

    @Override
    protected double seatY() {
        return 1.63625;
    }

    @Override
    protected Vec3 driverSpot() {
        return DRIVER;
    }

    @Override
    protected double hullHalfWidth() {
        return 1.4375;
    }

    @Override
    protected double hullRear() {
        return 3.25;
    }

    @Override
    public double[] wheelZ() {
        return WHEEL_Z;
    }

    @Override
    protected byte shotSound() {
        return 2;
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
    public Vec3[] taillamps() {
        return TAILLAMPS;
    }

    @Override
    public Vec3 exhaust() {
        return new Vec3(1.0, 1.45625, -3.15625);
    }
}
