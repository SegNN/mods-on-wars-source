package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.ArrayList;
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

public class PantsirEntity extends SkynexEntity implements GunnerMissiles {
    public static final int MAX_AMMO = 500;
    public static final int MISSILES = 12;
    public static final double MISSILE_RANGE = 1600.0;
    private static final double MISSILES_FROM = 0.6;
    private static final int LAUNCH_GAP = 60;
    private static final int MISSILE_RELOAD = 1800;
    private static final int MISSILE_SEARCH = 5;
    private static final float RATE = 1.0F;
    private static final float MAX_HEALTH = 130.0F;
    private static final float GUN_SPREAD = 0.5F;
    private static final float GUN_HITS = 0.8F;
    private static final float MISSILE_KILL = 0.45F;
    private static final float MISSILE_MISS = 0.42F;
    public static final byte EVENT_RELOAD = 99;
    public static final byte EVENT_LAUNCH = 100;
    private static final double LAUNCH_PUSH = 0.012;
    private static final double MISSILE_CONE = 5.0;
    private static final double COS_CONE = Math.cos(Math.toRadians(5.0));
    private static final double COS_GUNS = Math.cos(Math.toRadians(25.0));
    private static final int GUNNER_GAP = 15;
    private static final double SIGHT_CONE = 6.0;
    private static final double SIGHT_MIN = 24.0;
    private static final double COS_SIGHT = Math.cos(Math.toRadians(6.0));
    private static final GroundVehicle.Body BODY = new GroundVehicle.Body(4.8125, 5.0, 1.45, 3.3F, 10, 5.8, 0.75, 0.18, 0.01, 0.028, 0.985, 0.002, 30.0);
    private static final WheeledVehicle.Axles AXLES = new WheeledVehicle.Axles(
        new double[]{3.375, 1.5, -1.9375, -3.3125}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.03125, 0.625, 32.0F
    );
    private static final double TURRET_FORWARD = -1.875;
    private static final double TRUNNION_AHEAD = -0.75;
    private static final double TRUNNION_Y = 3.5;
    private static final double SENSOR_Y = 4.5;
    private static final double[] BARREL_RIGHT = new double[]{-0.7625, 0.7625, -0.85, 0.85};
    private static final double BARREL_UP = 0.0375;
    private static final double MUZZLE = 1.53125;
    private static final double GUNS_AHEAD = 1.35;
    private static final double GUNS_Y = 3.4875;
    private static final double[] TUBE_RIGHT = new double[]{-18.3, -23.0, -18.3, -23.0, -18.3, -23.0, 18.3, 23.0, 18.3, 23.0, 18.3, 23.0};
    private static final double[] TUBE_UP = new double[]{-3.9, -3.9, 0.7, 0.7, 5.3, 5.3, -3.9, -3.9, 0.7, 0.7, 5.3, 5.3};
    private static final double TUBE_AHEAD = 3.725;
    private static final int[] ORDER = new int[]{0, 6, 1, 7, 2, 8, 3, 9, 4, 10, 5, 11};
    private static final Vec3 DRIVER = new Vec3(-0.6875, 1.5375, 3.5);
    private static final Vec3 OPERATOR = new Vec3(0.6875, 1.6875, 3.5);
    private static final float RIDER_SCALE = 0.85F;
    private static final double EYE_LIFT = 0.0;
    private static final AABB[] DOORS = new AABB[]{new AABB(-1.34, 1.5, 3.37, -1.09, 2.69, 4.38), new AABB(1.09, 1.5, 3.37, 1.34, 2.69, 4.38)};
    private static final AABB[] SEATS = new AABB[]{new AABB(-0.95, 1.43, 3.15, -0.43, 2.49, 3.85), new AABB(0.43, 1.43, 3.15, 0.95, 2.49, 3.85)};
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-0.90625, 1.46875, 4.6875), new Vec3(0.90625, 1.46875, 4.6875)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-0.96875, 1.5625, -5.0625), new Vec3(0.96875, 1.5625, -5.0625)};
    private static final EntityDataAccessor<Integer> DATA_MISSILES = SynchedEntityData.defineId(PantsirEntity.class, EntityDataSerializers.INT);
    private final List<StrelaMissileEntity> inFlight = new ArrayList<>();
    private int launchGap;
    private int missileReload;
    @Nullable
    private Entity missileAim;

    private boolean aloftAt(Entity target) {
        for (StrelaMissileEntity m : this.inFlight) {
            if (m.targetId() == target.getId()) {
                return true;
            }
        }

        return false;
    }

    public PantsirEntity(EntityType<? extends PantsirEntity> type, Level level) {
        super(type, level, BODY, AXLES);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MISSILES, 12);
    }

    @Override
    public int maxMissiles() {
        return 12;
    }

    @Override
    public boolean missilesUp() {
        return this.deployed();
    }

    @Override
    public int missiles() {
        return (Integer)this.entityData.get(DATA_MISSILES);
    }

    public boolean fired(int tube) {
        int gone = 12 - this.missiles();

        for (int n = 0; n < gone; n++) {
            if (ORDER[n] == tube) {
                return true;
            }
        }

        return false;
    }

    @Override
    protected String modelName() {
        return "pantsir";
    }

    @Override
    protected String scanAnimation() {
        return "radar_spin";
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.PANTSIR.get();
    }

    @Override
    protected float maxHealth() {
        return 130.0F;
    }

    @Override
    public int maxAmmo() {
        return 500;
    }

    @Override
    protected float rate() {
        return 1.0F;
    }

    @Override
    protected float turretRate() {
        return 8.0F;
    }

    @Override
    protected float gunRate() {
        return 6.0F;
    }

    @Override
    protected float minElevation() {
        return -5.0F;
    }

    @Override
    protected float maxElevation() {
        return 82.0F;
    }

    @Override
    protected boolean hasStance() {
        return true;
    }

    @Override
    protected int deployTicks() {
        return 64;
    }

    @Override
    protected float deployedGun() {
        return 20.0F;
    }

    @Override
    protected float stowedTurret() {
        return 0.0F;
    }

    @Override
    protected double turretForward() {
        return -1.875;
    }

    @Override
    protected double trunnionAhead() {
        return -0.75;
    }

    @Override
    protected double trunnionY() {
        return 3.5;
    }

    @Override
    protected double sensorY() {
        return 4.5;
    }

    @Override
    protected Vec3 driverSeat() {
        return DRIVER;
    }

    @Override
    protected Vec3 operatorSeat() {
        return OPERATOR;
    }

    @Override
    protected double driverEyeLift() {
        return 0.0;
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        GroundVehicle.SeenSeat seat = super.seenSeat(rider);
        return seat == null ? null : new GroundVehicle.SeenSeat(seat.hip(), seat.turn(), 0.85F);
    }

    @Override
    protected AABB[] doors() {
        return DOORS;
    }

    @Override
    protected AABB[] seats() {
        return SEATS;
    }

    @Override
    protected boolean intoCab(float turret, float gun) {
        return false;
    }

    @Override
    protected byte shotSound() {
        return 2;
    }

    @Override
    protected float spread() {
        return 0.5F;
    }

    @Override
    protected float hitFactor() {
        return 0.8F;
    }

    @Override
    public String computerName() {
        return "PANTSIR-S1";
    }

    @Override
    public byte siteKind() {
        return 6;
    }

    @Override
    public double reach() {
        return 1600.0;
    }

    @Override
    public double gunRange() {
        return 800.0;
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
        return new Vec3(0.8125, 0.5625, -0.8125);
    }

    @Override
    public Vec3 muzzle() {
        float t = this.laidOnHull(this.bearing(), this.gunPitch())[0] * (float) (Math.PI / 180.0);
        Vec3 guns = this.onHullPoint(Mth.sin(t) * 1.35, 3.4875, -1.875 + Mth.cos(t) * 1.35);
        return this.along(guns, BARREL_RIGHT[Math.floorMod(this.ammo(), BARREL_RIGHT.length)], 0.0375, 1.53125);
    }

    public Vec3 tubeExit(int tube) {
        return this.onLauncher(TUBE_RIGHT[tube] / 16.0, TUBE_UP[tube] / 16.0, 3.725);
    }

    private Vec3 onLauncher(double right, double up, double ahead) {
        return this.along(this.trunnion(), right, up, ahead);
    }

    private Vec3 along(Vec3 from, double right, double up, double ahead) {
        Vec3 along = this.gunDirection();
        Vec3 side = Vec3.directionFromRotation(0.0F, this.bearing() + 90.0F);
        Vec3 over = side.cross(along).normalize();
        return from.add(side.scale(right)).add(over.scale(up)).add(along.scale(ahead));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !this.isWreck()) {
            this.inFlight.removeIf(Entity::isRemoved);
            if (this.launchGap > 0) {
                this.launchGap--;
            }

            if (this.missiles() < 12 && --this.missileReload <= 0) {
                this.entityData.set(DATA_MISSILES, 12);
                this.level().broadcastEntityEvent(this, (byte)99);
                this.level()
                    .playSound(
                        null, this.getX(), this.getY() + 3.0, this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.2F, 0.6F
                    );
            }

            if (this.deployed() && this.mode() != Strela10Entity.Mode.OFF && this.missiles() > 0 && this.operator() == null) {
                this.missileAim = this.missileTarget();
                if (this.missileAim != null
                    && this.launchGap <= 0
                    && this.laidOn(this.missileAim)
                    && centre(this.missileAim).distanceTo(this.trunnion()) <= 1600.0 * this.rules().economy().missileReach) {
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
        GuidedMunition ordered = AirDefence.ordered(this, this.designated(), eye, 1600.0, m -> this.sees(eye, m));
        if (ordered != null && !this.aloftAt(ordered) && forMissiles(ordered, eye)) {
            return ordered;
        } else {
            Su24mEntity picked = AirDefence.orderedJet(this, eye, 1600.0);
            if (picked != null && !this.aloftAt(picked)) {
                return picked;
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
                    : Su24mEntity.nearestFor(this, eye, 1600.0, mode == Strela10Entity.Mode.ALL, jet -> !this.aloftAt(jet)));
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
                    && jet.middle().distanceTo(eye) <= 1600.0
                    && Ballistics.clearLine(this.level(), eye, jet.middle(), this);
        }
    }

    private boolean laidOn(Entity e) {
        Vec3 to = centre(e).subtract(this.trunnion());
        double d = to.length();
        return d > 0.01 && to.scale(1.0 / d).dot(this.gunDirection()) >= (this.gunTarget() == e.getId() ? COS_GUNS : COS_CONE);
    }

    private static Vec3 centre(Entity e) {
        return e instanceof Su24mEntity jet ? jet.middle() : e.getBoundingBox().getCenter();
    }

    private static boolean forMissiles(GuidedMunition m, Vec3 eye) {
        double d = m.getBoundingBox().getCenter().distanceTo(eye);
        return d <= 1600.0 && (d > 480.0 || AirDefence.fast(m));
    }

    @Override
    public void gunnerLaunch(Player player) {
        if (this.operator() == player && !this.isWreck() && this.deployed() && this.missiles() > 0 && this.launchGap <= 0) {
            Vec3 eye = this.trunnion();
            List<Entity> candidates = new ArrayList<>(GuidedMunition.airborne(this.level()));
            candidates.removeIf(e -> e instanceof GuidedMunition g && FireRules.never(g));
            candidates.addAll(this.level().getEntitiesOfClass(Su24mEntity.class, new AABB(eye, eye).inflate(1600.0)));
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
            return d >= 24.0 && d <= 1600.0 && Ballistics.clearLine(this.level(), eye, centre(e), this);
        } else {
            return false;
        }
    }

    private void launch(Entity target) {
        StrelaMissileEntity missile = (StrelaMissileEntity)((EntityType)ModEntities.TOR_MISSILE.get()).create(this.level());
        if (missile != null) {
            int tube = ORDER[12 - this.missiles()];
            Vec3 exit = this.tubeExit(tube);
            missile.fire(exit, this.gunDirection(), target);
            missile.setShooter(this);
            missile.setOdds(0.45F, 0.42F);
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
        if (id >= 100 && id < 112) {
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
        this.entityData.set(DATA_MISSILES, tag.contains("Missiles") ? Mth.clamp(tag.getInt("Missiles"), 0, 12) : 12);
        this.missileReload = tag.getInt("MissileReload");
    }
}
