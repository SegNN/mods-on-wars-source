package com.irondrone.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public abstract class TrackedVehicle extends GroundVehicle {
    private static final EntityDataAccessor<Float> DATA_TRACK_L = SynchedEntityData.defineId(TrackedVehicle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TRACK_R = SynchedEntityData.defineId(TrackedVehicle.class, EntityDataSerializers.FLOAT);
    public final TrackedVehicle.Chassis chassis;
    private float yawRate;
    private float trackL;
    private float trackR;
    public double trackPosL;
    public double trackPosR;
    public double trackPosLO;
    public double trackPosRO;
    public final float[] wheelL;
    public final float[] wheelR;
    public final float[] wheelLO;
    public final float[] wheelRO;

    protected TrackedVehicle(EntityType<? extends TrackedVehicle> type, Level level, TrackedVehicle.Chassis chassis) {
        this(type, level, chassis, chassis.body(), chassis.contacts());
    }

    protected TrackedVehicle(EntityType<? extends TrackedVehicle> type, Level level, TrackedVehicle.Chassis chassis, int extraParts) {
        this(type, level, chassis, chassis.body(), chassis.contacts(), extraParts);
    }

    protected TrackedVehicle(
        EntityType<? extends TrackedVehicle> type, Level level, TrackedVehicle.Chassis chassis, GroundVehicle.Body body, Suspension.Contact[] contacts
    ) {
        this(type, level, chassis, body, contacts, 0);
    }

    private TrackedVehicle(
        EntityType<? extends TrackedVehicle> type,
        Level level,
        TrackedVehicle.Chassis chassis,
        GroundVehicle.Body body,
        Suspension.Contact[] contacts,
        int extraParts
    ) {
        super(type, level, body, contacts, false, 1.2, extraParts);
        this.chassis = chassis;
        int n = chassis.wheels().length;
        this.wheelL = new float[n];
        this.wheelR = new float[n];
        this.wheelLO = new float[n];
        this.wheelRO = new float[n];
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRACK_L, 0.0F);
        builder.define(DATA_TRACK_R, 0.0F);
    }

    public float trackSpeed(boolean right) {
        if (this.isControlledByLocalInstance()) {
            return right ? this.trackR : this.trackL;
        } else {
            return (Float)this.entityData.get(right ? DATA_TRACK_R : DATA_TRACK_L);
        }
    }

    @Override
    public double speed() {
        return (this.trackSpeed(false) + this.trackSpeed(true)) / 2.0F;
    }

    @Override
    protected boolean onTracks() {
        return true;
    }

    @Override
    protected float turn(float turn, double speed, boolean grounded) {
        TrackedVehicle.Chassis c = this.chassis;
        float want = turn * c.turnMax() * (float)(1.0 - 0.45 * Math.min(1.0, Math.abs(speed) / c.maxForward())) * (speed < -0.01 ? -1 : 1);
        this.yawRate = this.yawRate + Mth.clamp(want - this.yawRate, -0.35F, 0.35F);
        if (Math.abs(this.yawRate) < 0.01F) {
            this.yawRate = 0.0F;
        }

        return grounded ? this.yawRate : 0.0F;
    }

    @Override
    protected boolean atRest() {
        return this.yawRate == 0.0F;
    }

    @Override
    protected void takenOver() {
        this.yawRate = 0.0F;
    }

    @Override
    protected void parked() {
        this.trackL = this.trackR = 0.0F;
    }

    @Override
    protected void turnBlocked() {
        this.yawRate = 0.0F;
    }

    @Override
    protected void driven(float yaw, float heading) {
        double w = (yaw - heading) * (float) (Math.PI / 180.0) * this.chassis.halfTrack();
        this.trackL = (float)(this.speed - w);
        this.trackR = (float)(this.speed + w);
    }

    @Override
    protected boolean rolling() {
        return Math.abs((Float)this.entityData.get(DATA_TRACK_L)) + Math.abs((Float)this.entityData.get(DATA_TRACK_R)) >= 0.01;
    }

    @Override
    protected void report(double moved, float turned) {
        double w = -turned * (float) (Math.PI / 180.0) * this.chassis.halfTrack();
        float l = (float)(moved - w);
        float r = (float)(moved + w);
        if (Math.abs(l) < 0.002F) {
            l = 0.0F;
        }

        if (Math.abs(r) < 0.002F) {
            r = 0.0F;
        }

        float wasL = (Float)this.entityData.get(DATA_TRACK_L);
        float wasR = (Float)this.entityData.get(DATA_TRACK_R);
        if (Math.abs(l - wasL) > 0.003 || Math.abs(r - wasR) > 0.003 || l == 0.0F && wasL != 0.0F || r == 0.0F && wasR != 0.0F) {
            this.entityData.set(DATA_TRACK_L, l);
            this.entityData.set(DATA_TRACK_R, r);
        }
    }

    @Override
    protected void runningGear() {
        int n = this.wheelL.length;
        this.trackPosLO = this.trackPosL;
        this.trackPosRO = this.trackPosR;
        this.trackPosL = this.trackPosL + this.trackSpeed(false);
        this.trackPosR = this.trackPosR + this.trackSpeed(true);
        System.arraycopy(this.wheelL, 0, this.wheelLO, 0, n);
        System.arraycopy(this.wheelR, 0, this.wheelRO, 0, n);

        for (int i = 0; i < n; i++) {
            this.wheelL[i] = (float)(this.suspension.shown[i] * 16.0);
            this.wheelR[i] = (float)(this.suspension.shown[n + i] * 16.0);
        }
    }

    public record Chassis(
        double front,
        double rear,
        double halfWidth,
        float height,
        int rows,
        double halfTrack,
        double[] wheels,
        Suspension.Contact[] extra,
        double roof,
        double maxForward,
        double maxReverse,
        double accel,
        double brake,
        float turnMax,
        double maxClimb
    ) {
        GroundVehicle.Body body() {
            return new GroundVehicle.Body(
                this.front,
                this.rear,
                this.halfWidth,
                this.height,
                this.rows,
                this.roof,
                this.maxForward,
                this.maxReverse,
                this.accel,
                this.brake,
                0.96,
                0.004,
                this.maxClimb
            );
        }

        Suspension.Contact[] contacts() {
            int n = this.wheels.length;
            Suspension.Contact[] c = new Suspension.Contact[2 * n + this.extra.length];

            for (int side = 0; side < 2; side++) {
                for (int i = 0; i < n; i++) {
                    c[side * n + i] = new Suspension.Contact(side == 0 ? -this.halfTrack : this.halfTrack, this.wheels[i], 0.0, true);
                }
            }

            System.arraycopy(this.extra, 0, c, 2 * n, this.extra.length);
            return c;
        }
    }
}
