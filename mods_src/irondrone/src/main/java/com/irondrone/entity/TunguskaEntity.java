package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public class TunguskaEntity extends GepardEntity implements GunnerMissiles {
    public static final int MAX_AMMO = 1000;
    public static final int MISSILES = 8;
    public static final double MISSILE_RANGE = 1200.0;
    private static final double MISSILES_FROM = 0.6;
    private static final int LAUNCH_GAP = 60;
    private static final int MISSILE_RELOAD = 1800;
    private static final int MISSILE_SEARCH = 5;
    private static final float MISSILE_KILL = 0.5F;
    private static final float MISSILE_MISS = 0.5F;
    private static final float MAX_HEALTH = 110.0F;
    private static final int RADAR_UP_TICKS = 44;
    public static final byte EVENT_RELOAD = 99;
    public static final byte EVENT_LAUNCH = 100;
    private static final double LAUNCH_PUSH = 0.012;
    private static final int GUNNER_GAP = 15;
    private static final double SIGHT_CONE = 6.0;
    private static final double SIGHT_MIN = 24.0;
    private static final double COS_SIGHT = Math.cos(Math.toRadians(6.0));
    private static final double COS_CONE = Math.cos(Math.toRadians(5.0));
    private static final double COS_GUNS = Math.cos(Math.toRadians(25.0));
    private static final double[] WHEEL_Z = new double[]{-37.2, -23.2, -9.75, 5.2, 20.1, 34.8};
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        4.1625,
        4.0,
        1.71875,
        2.0625F,
        5,
        1.4,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.4, 3.1625, 0.41875, false),
            new Suspension.Contact(1.4, 3.1625, 0.41875, false),
            new Suspension.Contact(-1.4, -3.3375, 0.36875, false),
            new Suspension.Contact(1.4, -3.3375, 0.36875, false),
            new Suspension.Contact(0.0, -2.0, 0.45, false),
            new Suspension.Contact(0.0, 0.0, 0.45, false),
            new Suspension.Contact(0.0, 2.0, 0.45, false)
        },
        3.4,
        0.55,
        0.16,
        0.01,
        0.035,
        2.8F,
        30.0
    );
    private static final double RING_FORWARD = 0.865;
    private static final double RING_Y = 1.75;
    private static final double TRUNNION_BACK = 1.215;
    private static final double TRUNNION_Y = 2.55;
    private static final double GUN_SIDE = 0.8625;
    private static final double BARREL_UP = 0.0;
    private static final double MUZZLE = 2.85;
    private static final double PACK_BACK = 1.215;
    private static final double PACK_Y = 2.55;
    private static final double TUBE_AHEAD = 2.41;
    private static final double[] TUBE_RIGHT = new double[]{-17.2, -20.32, -17.2, -20.32, 17.2, 20.32, 17.2, 20.32};
    private static final double[] TUBE_UP = new double[]{-5.2, -5.2, -1.84, -1.84, -5.2, -5.2, -1.84, -1.84};
    private static final int[] ORDER = new int[]{3, 7, 2, 6, 1, 5, 0, 4};
    private static final double SEAT_Y = 2.1175;
    private static final Vec3 DRIVER = new Vec3(-0.5, 1.39, 2.575);
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(DRIVER.x - 0.45, 1.6, DRIVER.z - 0.5, DRIVER.x + 0.45, 2.6, DRIVER.z + 0.5)),
        new GroundVehicle.SeatSpot(0, new AABB(-1.5, 2.1, -0.7350000000000001, 1.5, 3.4, 2.465))
    };
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.21875, 1.3875, 4.1875), new Vec3(1.21875, 1.3875, 4.1875)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-1.34375, 1.6875, -3.90625), new Vec3(1.34375, 1.6875, -3.90625)};
    private static final EntityDataAccessor<Integer> DATA_MISSILES = SynchedEntityData.defineId(TunguskaEntity.class, EntityDataSerializers.INT);
    private final List<StrelaMissileEntity> inFlight = new ArrayList<>();
    private int launchGap;
    private int missileReload;
    @Nullable
    private Entity missileAim;
    private int radarUp;
    private boolean radarWasUp;

    private boolean aloftAt(Entity target) {
        for (StrelaMissileEntity m : this.inFlight) {
            if (m.targetId() == target.getId()) {
                return true;
            }
        }

        return false;
    }

    public TunguskaEntity(EntityType<? extends TunguskaEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MISSILES, 8);
    }

    @Override
    public int missiles() {
        return (Integer)this.entityData.get(DATA_MISSILES);
    }

    @Override
    public int maxMissiles() {
        return 8;
    }

    public boolean fired(int tube) {
        int gone = 8 - this.missiles();

        for (int n = 0; n < gone; n++) {
            if (ORDER[n] == tube) {
                return true;
            }
        }

        return false;
    }

    @Override
    protected String animationPrefix() {
        return "tunguska";
    }

    @Override
    protected String hatchAnimation() {
        return "commander_hatch";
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
        return (Item)ModItems.TUNGUSKA.get();
    }

    @Override
    public byte siteKind() {
        return 8;
    }

    @Override
    public int maxAmmo() {
        return 1000;
    }

    @Override
    protected float maxHealth() {
        return 110.0F;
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
        return -9.0F;
    }

    @Override
    protected float maxElevation() {
        return 85.0F;
    }

    @Override
    protected double ringForward() {
        return 0.865;
    }

    @Override
    protected double ringY() {
        return 1.75;
    }

    @Override
    protected double trunnionBack() {
        return 1.215;
    }

    @Override
    protected double trunnionY() {
        return 2.55;
    }

    @Override
    protected double gunSide() {
        return 0.8625;
    }

    @Override
    protected double barrelUp() {
        return 0.0;
    }

    @Override
    protected double muzzleAhead() {
        return 2.85;
    }

    @Override
    protected double seatY() {
        return 2.1175;
    }

    @Override
    protected Vec3 driverSpot() {
        return DRIVER;
    }

    @Override
    protected double hullHalfWidth() {
        return 1.61875;
    }

    @Override
    protected double hullRear() {
        return 4.0;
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
        return new Vec3(-0.925, 1.4375, -3.8125);
    }

    @Override
    public Vec3 exhaustDirection() {
        return new Vec3(0.0, 0.15, -1.0);
    }

    @Override
    public double reach() {
        return 1200.0;
    }

    @Override
    public double gunRange() {
        return 800.0;
    }

    @Override
    public boolean radarOn() {
        return super.radarOn() && this.radarUp >= 44;
    }

    @Nullable
    @Override
    protected Boolean radarRaised() {
        if (this.isWreck()) {
            return null;
        } else if (super.radarOn()) {
            this.radarWasUp = true;
            return Boolean.TRUE;
        } else {
            return this.radarWasUp ? Boolean.FALSE : null;
        }
    }

    public Vec3 tubeExit(int tube) {
        float t = this.laidOnHull(this.bearing(), this.gunPitch())[0] * (float) (Math.PI / 180.0);
        Vec3 pivot = this.onHullPoint(-Mth.sin(t) * 1.215, 2.55, 0.865 - Mth.cos(t) * 1.215);
        Vec3 along = this.gunDirection();
        Vec3 side = Vec3.directionFromRotation(0.0F, this.bearing() + 90.0F);
        Vec3 over = side.cross(along).normalize();
        return pivot.add(side.scale(TUBE_RIGHT[tube] / 16.0)).add(over.scale(TUBE_UP[tube] / 16.0)).add(along.scale(2.41));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.radarUp = super.radarOn() ? this.radarUp + 1 : 0;
            if (!this.radarOn()) {
                this.radar = this.radar - Mth.wrapDegrees(this.radar) * 0.3F;
            }
        } else if (!this.isWreck()) {
            this.inFlight.removeIf(Entity::isRemoved);
            if (this.launchGap > 0) {
                this.launchGap--;
            }

            if (this.missiles() < 8 && --this.missileReload <= 0) {
                this.entityData.set(DATA_MISSILES, 8);
                this.level().broadcastEntityEvent(this, (byte)99);
                this.level()
                    .playSound(
                        null, this.getX(), this.getY() + 3.0, this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.2F, 0.6F
                    );
            }

            if (this.mode() != Strela10Entity.Mode.OFF && !this.covered() && this.missiles() > 0 && this.operator() == null) {
                this.missileAim = this.missileTarget();
                if (this.missileAim != null
                    && this.launchGap <= 0
                    && this.laidOn(this.missileAim)
                    && centre(this.missileAim).distanceTo(this.trunnion()) <= 1200.0 * this.rules().economy().missileReach) {
                    this.launch(this.missileAim);
                    this.missileAim = null;
                }
            } else {
                this.missileAim = null;
            }
        }
    }

    @Override
    public boolean gunsTakeJets() {
        return this.missiles() <= 0 && super.gunsTakeJets();
    }

    @Nullable
    @Override
    protected Vec3 idleAim() {
        return this.missileAim != null && !this.missileAim.isRemoved() ? centre(this.missileAim) : null;
    }

    @Nullable
    private Entity missileTarget() {
        Vec3 eye = this.trunnion();
        GuidedMunition ordered = AirDefence.ordered(this, this.designated(), eye, 1200.0, m -> this.sees(eye, m));
        if (ordered != null && !this.aloftAt(ordered) && forMissiles(ordered, eye)) {
            return ordered;
        } else {
            Su24mEntity picked = AirDefence.orderedJet(this, eye, 1200.0);
            if (picked != null && !this.aloftAt(picked)) {
                return picked;
            } else {
                GuidedMunition guns = this.currentTarget();
                if (this.holds(guns, eye)) {
                    return guns;
                } else if (this.holds(this.missileAim, eye)) {
                    return this.missileAim;
                } else if (this.tickCount % 5 != 0) {
                    return null;
                } else {
                    Strela10Entity.Mode mode = this.mode();
                    GuidedMunition munition = GuidedMunition.airborne(this.level())
                        .stream()
                        .filter(
                            m -> !this.aloftAt(m)
                                && m.getState() != GuidedMunition.State.FALLING
                                && forMissiles(m, eye)
                                && (mode == Strela10Entity.Mode.ALL || !AirDefence.ours(this, m))
                                && AirDefence.wanted(this, m)
                        )
                        .sorted(Comparator.comparingDouble(m -> m.distanceToSqr(eye)))
                        .filter(m -> this.sees(eye, m))
                        .findFirst()
                        .orElse(null);
                    return (Entity)(munition != null
                        ? munition
                        : Su24mEntity.nearestFor(this, eye, 1200.0, mode == Strela10Entity.Mode.ALL, jet -> !this.aloftAt(jet)));
                }
            }
        }
    }

    private boolean holds(@Nullable Entity e, Vec3 eye) {
        if (e == null || e.isRemoved() || this.aloftAt(e)) {
            return false;
        } else {
            return e instanceof GuidedMunition m
                ? m.isFlying()
                    && m.getState() != GuidedMunition.State.FALLING
                    && forMissiles(m, eye)
                    && (this.mode() == Strela10Entity.Mode.ALL || !AirDefence.ours(this, m))
                    && AirDefence.wanted(this, m)
                    && this.sees(eye, m)
                : e instanceof Su24mEntity jet
                    && jet.targetable()
                    && jet.middle().distanceTo(eye) <= 1200.0
                    && Ballistics.clearLine(this.level(), eye, jet.middle(), this);
        }
    }

    private boolean laidOn(Entity e) {
        Vec3 to = centre(e).subtract(this.trunnion());
        double d = to.length();
        return d > 0.01 && to.scale(1.0 / d).dot(this.gunDirection()) >= (this.currentTarget() == e ? COS_GUNS : COS_CONE);
    }

    private boolean sees(Vec3 eye, GuidedMunition m) {
        return Ballistics.clearLine(this.level(), eye, m.getBoundingBox().getCenter(), this);
    }

    private static boolean forMissiles(GuidedMunition m, Vec3 eye) {
        double d = m.getBoundingBox().getCenter().distanceTo(eye);
        return d <= 1200.0 && (d > 480.0 || AirDefence.fast(m));
    }

    @Override
    public void gunnerLaunch(Player player) {
        if (this.operator() == player && !this.isWreck() && !this.covered() && this.missiles() > 0 && this.launchGap <= 0) {
            Vec3 eye = this.trunnion();
            List<Entity> candidates = new ArrayList<>(GuidedMunition.airborne(this.level()));
            candidates.removeIf(e -> e instanceof GuidedMunition g && FireRules.never(g));
            candidates.addAll(this.level().getEntitiesOfClass(Su24mEntity.class, new AABB(eye, eye).inflate(1200.0)));
            Entity target = this.sightTarget(candidates);
            if (target != null) {
                this.launch(target);
                this.launchGap = 15;
            }
        }
    }

    @Nullable
    @Override
    public Entity sightTarget(Iterable<? extends Entity> candidates) {
        Vec3 eye = this.trunnion();
        Vec3 line = this.gunDirection();
        GuidedMunition tracked = this.currentTarget();
        if (tracked != null && this.missileCan(tracked, eye)) {
            return tracked;
        } else {
            Entity best = null;
            double nearest = COS_SIGHT;

            for (Entity e : candidates) {
                Vec3 to = centre(e).subtract(eye);
                double d = to.length();
                double cos = d > 0.01 ? to.dot(line) / d : -1.0;
                if (cos > nearest && this.missileCan(e, eye)) {
                    best = e;
                    nearest = cos;
                }
            }

            return best;
        }
    }

    private boolean missileCan(Entity e, Vec3 eye) {
        boolean flying = e instanceof GuidedMunition m
            ? m.isFlying() && m.getState() != GuidedMunition.State.FALLING
            : e instanceof Su24mEntity jet && jet.targetable();
        if (flying && !e.isRemoved()) {
            double d = centre(e).distanceTo(eye);
            return d >= 24.0 && d <= 1200.0 && Ballistics.clearLine(this.level(), eye, centre(e), this);
        } else {
            return false;
        }
    }

    private static Vec3 centre(Entity e) {
        return e instanceof Su24mEntity jet ? jet.middle() : e.getBoundingBox().getCenter();
    }

    private void launch(Entity target) {
        StrelaMissileEntity missile = (StrelaMissileEntity)((EntityType)ModEntities.TUNGUSKA_MISSILE.get()).create(this.level());
        if (missile != null) {
            int tube = ORDER[8 - this.missiles()];
            Vec3 exit = this.tubeExit(tube);
            missile.fire(exit, this.gunDirection(), target);
            missile.setShooter(this);
            missile.setOdds(0.5F, 0.5F);
            this.level().addFreshEntity(missile);
            this.inFlight.add(missile);
            this.entityData.set(DATA_MISSILES, this.missiles() - 1);
            this.launchGap = 60;
            this.missileReload = 1800;
            PacketDistributor.sendToPlayersNear(
                (ServerLevel)this.level(),
                null,
                exit.x,
                exit.y,
                exit.z,
                400.0,
                DistantSoundPayload.torLaunch(exit.x, exit.y, exit.z),
                new CustomPacketPayload[0]
            );
            this.level().broadcastEntityEvent(this, (byte)(100 + tube));
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= 100 && id < 108) {
            ClientHooks.missileLaunch(this.level(), this.tubeExit(id - 100), this.gunDirection(), this.position());
            this.rock(this.tubeExit(id - 100), this.gunDirection(), 0.012);
        } else if (id != 99) {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Missiles", this.missiles());
        tag.putInt("MissileReload", this.missileReload);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_MISSILES, tag.contains("Missiles") ? Mth.clamp(tag.getInt("Missiles"), 0, 8) : 8);
        this.missileReload = tag.getInt("MissileReload");
    }
}
