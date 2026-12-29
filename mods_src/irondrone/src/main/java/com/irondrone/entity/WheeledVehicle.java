package com.irondrone.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public abstract class WheeledVehicle extends GroundVehicle {
    protected static final double DRIVING_OFF = 0.12;
    @Nullable
    private AABB leavingThrough;
    private int leaving = -1;
    private static final EntityDataAccessor<Float> DATA_SPEED = SynchedEntityData.defineId(WheeledVehicle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_STEER = SynchedEntityData.defineId(WheeledVehicle.class, EntityDataSerializers.FLOAT);
    private static final float STEER_RATE = 0.07F;
    private static final float STEER_SLOWING = 2.5F;
    public static final float OVER = 60.0F;
    private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(WheeledVehicle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_FLATS = SynchedEntityData.defineId(WheeledVehicle.class, EntityDataSerializers.INT);
    private static final double FLAT_SAG = 0.21875;
    private static final float PULL_STEERED = 0.12F;
    private static final float PULL_FIXED = 0.06F;
    private static final double FLAT_SLOWING = 0.15;
    private static final double FLAT_LEAST = 0.45;
    private static final double BLAST_REACH = 5.0;
    private static final double ROUND_CHANCE = 0.4;
    public final WheeledVehicle.Axles axles;
    private final double wheelbase;
    private float steer;
    private boolean wasOver;
    public double rolled;
    public double rolledO;
    public double rolledL;
    public double rolledLO;
    public double rolledR;
    public double rolledRO;
    public float steerShown;
    public float steerShownO;
    public final float[] axleTravel;
    public final float[] axleTravelO;
    public final float[] axleTilt;
    public final float[] axleTiltO;

    protected WheeledVehicle(EntityType<? extends WheeledVehicle> type, Level level, GroundVehicle.Body body, WheeledVehicle.Axles axles) {
        this(type, level, body, axles, false);
    }

    protected WheeledVehicle(EntityType<? extends WheeledVehicle> type, Level level, GroundVehicle.Body body, WheeledVehicle.Axles axles, boolean rolls) {
        this(type, level, body, axles, rolls, 1.2);
    }

    protected WheeledVehicle(
        EntityType<? extends WheeledVehicle> type, Level level, GroundVehicle.Body body, WheeledVehicle.Axles axles, boolean rolls, double massHeight
    ) {
        this(type, level, body, axles, rolls, massHeight, 0);
    }

    protected WheeledVehicle(
        EntityType<? extends WheeledVehicle> type,
        Level level,
        GroundVehicle.Body body,
        WheeledVehicle.Axles axles,
        boolean rolls,
        double massHeight,
        int extraParts
    ) {
        super(type, level, body, axles.contacts(), rolls, massHeight, extraParts);
        this.axles = axles;
        this.wheelbase = axles.wheelbase();
        int n = axles.forward().length;
        this.axleTravel = new float[n];
        this.axleTravelO = new float[n];
        this.axleTilt = new float[n];
        this.axleTiltO = new float[n];
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPEED, 0.0F);
        builder.define(DATA_STEER, 0.0F);
        builder.define(DATA_ROLL, 0.0F);
        builder.define(DATA_FLATS, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FLATS.equals(key) && this.suspension != null) {
            int flats = this.flats();

            for (int i = 0; i < 2 * this.axles.forward().length; i++) {
                this.suspension.sag(i, (flats >> i & 1) != 0 ? 0.21875 : 0.0);
            }
        }
    }

    public int flats() {
        return (Integer)this.entityData.get(DATA_FLATS);
    }

    public void puncture(int wheel) {
        int flats = this.flats();
        if ((flats >> wheel & 1) == 0 && !this.isWreck()) {
            this.entityData.set(DATA_FLATS, flats | 1 << wheel);
            Vec3 at = this.wheelAt(wheel);
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 1.0F, 0.55F);
        }
    }

    private Vec3 wheelAt(int wheel) {
        return this.local((wheel % 2 == 0 ? -1 : 1) * this.axles.halfTrack(), this.axles.wheelRadius(), this.axles.forward()[wheel / 2]);
    }

    protected void blastTyres(DamageSource source) {
        Vec3 at = source.getSourcePosition();
        if (at != null && source.is(DamageTypeTags.IS_EXPLOSION)) {
            for (int i = 0; i < 2 * this.axles.forward().length; i++) {
                double near = 1.0 - this.wheelAt(i).distanceTo(at) / 5.0;
                if (near > 0.0 && this.random.nextDouble() < near * 0.8) {
                    this.puncture(i);
                }
            }
        }
    }

    public void struck(Vec3 at) {
        Vec3 h = this.toHull(at);
        double r = this.axles.wheelRadius();
        double half = this.axles.halfTrack();
        if (!(h.y > 2.0 * r + 0.3) && !(Math.abs(h.x) < half - 0.5)) {
            for (int i = 0; i < 2 * this.axles.forward().length; i++) {
                if (i % 2 == 0 == h.x < 0.0 && Math.abs(h.z - this.axles.forward()[i / 2]) < r + 0.3) {
                    if (this.random.nextDouble() < 0.4) {
                        this.puncture(i);
                    }

                    return;
                }
            }
        }
    }

    private float pull() {
        int flats = this.flats();
        float pull = 0.0F;

        for (int i = 0; flats >> i != 0; i++) {
            if ((flats >> i & 1) != 0) {
                pull += (i % 2 == 0 ? 1 : -1) * (this.axles.steer()[i / 2] != 0.0 ? 0.12F : 0.06F);
            }
        }

        return pull;
    }

    @Override
    protected double topSpeed() {
        int flat = Integer.bitCount(this.flats());
        return Math.max(0.45, 1.0 - 0.15 * flat);
    }

    public float rollDegrees() {
        return this.level().isClientSide && this.isControlledByLocalInstance()
            ? (float)Math.toDegrees(this.suspension.roll)
            : (Float)this.entityData.get(DATA_ROLL);
    }

    public boolean overturned() {
        return this.suspension.rolls && Math.abs(this.rollDegrees()) > 60.0F;
    }

    @Override
    protected int lying() {
        float roll = this.rollDegrees();
        return this.suspension.rolls && !(Math.abs(roll) <= 60.0F) ? (Math.abs(roll) > 120.0F ? 2 : (roll > 0.0F ? -1 : 1)) : 0;
    }

    public void putBackUp() {
        Player by = this.controller();
        if (by != null) {
            by.stopRiding();
        }

        this.setXRot(0.0F);
        this.suspension.setRoll(0.0);
        this.entityData.set(DATA_ROLL, 0.0F);
        this.halt();
        this.autopilot(0.0F, 0.0F);
    }

    protected void rolledOver() {
    }

    @Override
    protected void settled(boolean local) {
        if (this.suspension.rolls) {
            float own = (float)Math.toDegrees(this.suspension.roll);
            if (!this.level().isClientSide) {
                float roll = local ? own : this.getXRot();
                if (!local && Math.abs(roll) > 60.0F) {
                    this.suspension.setRoll(roll * (float) (Math.PI / 180.0));
                }

                if (Math.abs(roll - (Float)this.entityData.get(DATA_ROLL)) > 0.5F) {
                    this.entityData.set(DATA_ROLL, roll);
                }

                boolean over = Math.abs(roll) > 60.0F;
                if (over && !this.wasOver && !this.isWreck()) {
                    this.halt();
                    this.autopilot(0.0F, 0.0F);
                    this.rolledOver();
                }

                this.wasOver = over;
            } else {
                if (local) {
                    this.setXRot(Mth.clamp(own, -90.0F, 90.0F));
                } else {
                    float reported = (Float)this.entityData.get(DATA_ROLL);
                    if (Math.abs(reported) > 25.0F || Math.abs(own) > 25.0F) {
                        this.suspension.setRoll(reported * (float) (Math.PI / 180.0));
                    }
                }
            }
        }
    }

    @Override
    protected boolean canDrive() {
        return super.canDrive() && !this.overturned();
    }

    @Override
    public double speed() {
        return this.isControlledByLocalInstance() ? this.speed : ((Float)this.entityData.get(DATA_SPEED)).floatValue();
    }

    protected void leaving(Entity passenger, @Nullable AABB door) {
        this.leaving = passenger.getId();
        this.leavingThrough = door;
    }

    @Nullable
    protected Vec3 dismountByDoor(LivingEntity passenger) {
        AABB door = passenger.getId() == this.leaving ? this.leavingThrough : null;
        double out = this.body.halfWidth() + 0.6;
        double behind = -this.body.rear() - 0.8;
        List<Vec3> spots = new ArrayList<>();
        if (door != null) {
            Vec3 c = door.getCenter();
            if (door.getXsize() < door.getZsize()) {
                double side = Math.signum(c.x);

                for (double along : new double[]{0.0, -0.8, 0.8}) {
                    spots.add(new Vec3(side * out, 0.0, c.z + along));
                }

                spots.add(new Vec3(-side * out, 0.0, c.z));
            } else {
                spots.add(new Vec3(c.x, 0.0, c.z < 0.0 ? behind : this.body.front() + 0.8));
            }
        }

        spots.add(new Vec3(-out, 0.0, 0.0));
        spots.add(new Vec3(out, 0.0, 0.0));
        spots.add(new Vec3(0.0, 0.0, behind));

        for (Vec3 s : spots) {
            BlockPos at = BlockPos.containing(this.local(s.x, 0.0, s.z));

            for (int up : new int[]{0, 1, -1}) {
                Vec3 standing = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), at.above(up), true);
                if (standing != null) {
                    return standing;
                }
            }
        }

        return null;
    }

    public float steer() {
        return this.isControlledByLocalInstance() ? this.steer : (Float)this.entityData.get(DATA_STEER);
    }

    @Override
    protected float turn(float turn, double speed, boolean grounded) {
        boolean further = Math.abs(turn) > Math.abs(this.steer) && (turn == 0.0F || Math.signum(turn) == Math.signum(this.steer) || this.steer == 0.0F);
        float rate = further ? 0.07F / (1.0F + 2.5F * (float)Math.abs(speed)) : 0.07F;
        if (this.overturned()) {
            turn = 0.0F;
        }

        float bears = (float)(Math.atan(0.017 * this.wheelbase / Math.max(speed * speed, 1.0E-4)) / (this.axles.lock() * (float) (Math.PI / 180.0)));
        turn = Mth.clamp(turn, -bears, bears);
        this.steer = this.steer + Mth.clamp(turn - this.steer, -rate, rate);
        if (Math.abs(this.steer) < 0.001) {
            this.steer = 0.0F;
        }

        if (!grounded) {
            return 0.0F;
        } else {
            double angle = Mth.clamp(this.steer + this.pull(), -1.0F, 1.0F) * this.axles.lock() * (float) (Math.PI / 180.0);
            return (float)Math.toDegrees(speed * Math.tan(angle) / this.wheelbase);
        }
    }

    @Override
    protected void takenOver() {
        this.steer = (Float)this.entityData.get(DATA_STEER);
    }

    @Override
    protected double pivotBack() {
        return this.wheelbase - this.axles.forward()[0];
    }

    @Override
    protected boolean atRest() {
        return true;
    }

    @Override
    protected boolean rolling() {
        return Math.abs((Float)this.entityData.get(DATA_SPEED)) >= 0.01;
    }

    @Override
    protected void report(double moved, float turned) {
        if (Math.abs(moved) < 0.002) {
            moved = 0.0;
        }

        if (Math.abs(moved - ((Float)this.entityData.get(DATA_SPEED)).floatValue()) > 0.003 || moved == 0.0 && (Float)this.entityData.get(DATA_SPEED) != 0.0F) {
            this.entityData.set(DATA_SPEED, (float)moved);
        }

        if (Math.abs(moved) > 0.01) {
            double angle = Math.atan(-turned * (float) (Math.PI / 180.0) * this.wheelbase / moved);
            float shown = Mth.clamp((float)(angle / (this.axles.lock() * (float) (Math.PI / 180.0))), -1.0F, 1.0F);
            if (Math.abs(shown - (Float)this.entityData.get(DATA_STEER)) > 0.03) {
                this.entityData.set(DATA_STEER, shown);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.overturned()) {
            tag.putFloat("Roll", this.rollDegrees());
        }

        if (this.flats() != 0) {
            tag.putInt("Flats", this.flats());
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        float roll = tag.getFloat("Roll");
        this.entityData.set(DATA_ROLL, roll);
        this.suspension.setRoll(roll * (float) (Math.PI / 180.0));
        this.wasOver = Math.abs(roll) > 60.0F;
        this.entityData.set(DATA_FLATS, tag.getInt("Flats"));
    }

    @Override
    protected void runningGear() {
        double run = this.isWreck() ? 0.0 : this.speed();
        double round = run == 0.0
            ? 0.0
            : -Mth.clamp(Mth.wrapDegrees(this.getYRot() - this.yRotO), -5.0F, 5.0F) * (float) (Math.PI / 180.0) * this.axles.halfTrack();
        this.rolledO = this.rolled;
        this.rolledLO = this.rolledL;
        this.rolledRO = this.rolledR;
        this.rolled += run;
        this.rolledL += run - round;
        this.rolledR += run + round;
        this.steerShownO = this.steerShown;
        this.steerShown = this.steerShown + (this.steer() - this.steerShown) * 0.5F;
        int n = this.axleTravel.length;
        System.arraycopy(this.axleTravel, 0, this.axleTravelO, 0, n);
        System.arraycopy(this.axleTilt, 0, this.axleTiltO, 0, n);

        for (int i = 0; i < n; i++) {
            double left = this.suspension.shown[2 * i];
            double right = this.suspension.shown[2 * i + 1];
            this.axleTravel[i] = (float)((left + right) / 2.0 * 16.0);
            this.axleTilt[i] = (float)Math.atan2(left - right, 2.0 * this.axles.halfTrack());
        }
    }

    public record Axles(double[] forward, double[] steer, double halfTrack, double wheelRadius, float lock) {
        Suspension.Contact[] contacts() {
            Suspension.Contact[] c = new Suspension.Contact[2 * this.forward.length];
            double reach = Math.max(1.0, this.wheelRadius);

            for (int i = 0; i < this.forward.length; i++) {
                c[2 * i] = new Suspension.Contact(-this.halfTrack, this.forward[i], 0.0, true, reach);
                c[2 * i + 1] = new Suspension.Contact(this.halfTrack, this.forward[i], 0.0, true, reach);
            }

            return c;
        }

        public double wheelbase() {
            double fixed = 0.0;
            int n = 0;

            for (int i = 0; i < this.forward.length; i++) {
                if (this.steer[i] == 0.0) {
                    fixed += this.forward[i];
                    n++;
                }
            }

            return this.forward[0] - (n == 0 ? this.forward[this.forward.length - 1] : fixed / n);
        }
    }
}
