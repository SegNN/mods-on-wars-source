package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.KillLog;
import com.irondrone.network.BallisticGonePayload;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.network.FallMarkPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class HimarsRocketEntity extends Entity implements GeoEntity, MunitionChunkLoader.Carried {
    private static final double START_SPEED = 1.0;
    private static final int BURN = 24;
    private static final int BURN_OUT = 20;
    private static final double GRAVITY = 0.7;
    private static final double DIVE_STEEPER = 1.5;
    private static final double DIVE_MORE = Math.toRadians(10.0);
    private static final double DIVE_MOST = Math.toRadians(75.0);
    private static final double TOP_SPEED = 0.65;
    private static final int PATH_POINTS = 128;
    private static final double SLOWEST = 0.3;
    private static final double SLOWEST_BURNOUT = 3.0;
    private static final double RESYNC = 10.0;
    private static final double CATCH_UP = 0.1;
    private static final double MOST_CATCH_UP = 0.3;
    private static final double LOST_BELOW = 64.0;
    private static final double PIERCE_SOLID = 3.0;
    private static final double PIERCE_IN = 1.5;
    private static final double PIERCE_STEP = 0.25;
    private static final double PIERCE_MOST = 10.0;
    private static final float HE_POWER = 14.0F;
    private static final float BIG_HE_POWER = 18.0F;
    private static final float THERMOBARIC_POWER = 16.0F;
    private static final float BOMBLET_POWER = 2.5F;
    private static final float ATACMS_POWER = 27.0F;
    private static final double BALLISTIC_CLIMB = Math.toRadians(80.0);
    private static final double BALLISTIC_RAMP = 2.0;
    private static final double TURN_SHARE = 0.125;
    private static final double FREE_ABOVE = 8.0;
    private static final double LAND_AHEAD = 1500.0;
    private static final double REAL_G = 0.0245;
    private static final double ATACMS_GRAVITY = 0.0245;
    private static final double ATACMS_START = 0.8;
    private static final double ATACMS_RISE = 40.0;
    private static final double ATACMS_TURN = 160.0;
    private static final int ATACMS_BURN = 120;
    private static final int ATACMS_BURN_OUT = 160;
    private static final double ISKANDER_GRAVITY = 0.0245;
    private static final double ISKANDER_START = 0.25;
    private static final double RISE = 140.0;
    private static final double TURN = 160.0;
    private static final double LEAN = 0.03;
    private static final int ISKANDER_BURN = 140;
    private static final int ISKANDER_BURN_OUT = 160;
    private static final float ISKANDER_POWER = 30.0F;
    public static final double ISKANDER_NOZZLE = 3.625;
    private static final int BOMBLETS = 50;
    private static final int BIG_BOMBLETS = 72;
    private static final double SPREAD = 45.0;
    private static final double BIG_SPREAD = 60.0;
    private static final double BURST_HEIGHT = 90.0;
    private static final double BIG_BURST_HEIGHT = 110.0;
    private static final int FALL_MIN = 10;
    private static final int FALL_MORE = 25;
    public static final double NOZZLE = 2.1;
    public static final double BIG_NOZZLE = 3.9;
    private static final double MOTOR_BACK = 2.0;
    private static final float HARM = 1.5F;
    private static final ExplosionDamageCalculator WARHEAD = new WarheadBlast(1.5F);
    private static final ExplosionDamageCalculator WARHEAD_IN_BUILDING = new WarheadBlast(1.5F, 0.4F, true);
    public static final byte EVENT_BURST = 60;
    private static final EntityDataAccessor<Vector3f> DATA_FROM = SynchedEntityData.defineId(HimarsRocketEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_DIR = SynchedEntityData.defineId(HimarsRocketEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_TO = SynchedEntityData.defineId(HimarsRocketEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_BURNOUT = SynchedEntityData.defineId(HimarsRocketEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_FIRED = SynchedEntityData.defineId(HimarsRocketEntity.class, EntityDataSerializers.INT);
    private static final int NOT_FIRED = Integer.MIN_VALUE;
    private static final EntityDataAccessor<Boolean> DATA_OPEN = SynchedEntityData.defineId(HimarsRocketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(HimarsRocketEntity.class, EntityDataSerializers.FLOAT);
    private static final float ROLL_FROM = 14.0F;
    private static final float ROLL_TO = 54.0F;
    public static final double MODEL_LIFT = 0.2;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private HimarsEntity.Ammo ammo = HimarsEntity.Ammo.HE;
    @Nullable
    private UUID owner;
    private int flown;
    private double clock;
    private boolean laid;
    private Vec3 pathFrom = Vec3.ZERO;
    private Vec3 pathOver = Vec3.ZERO;
    private Vec3 pathTo = Vec3.ZERO;
    private Vec3 turnFrom = Vec3.ZERO;
    private Vec3 turnOver = Vec3.ZERO;
    private Vec3 turnTo = Vec3.ZERO;
    private double turnShare;
    private double pathSpeed;
    private double pathBurnt = Double.NaN;
    private double pathEnd;
    private double pathApex;
    private final double[] pathTimes = new double[129];
    private final double[] pathRates = new double[129];
    @Nullable
    private MunitionChunkLoader chunks;
    private long targetChunk = Long.MIN_VALUE;
    private int landRings;
    private int blastRings;
    private int blastWait;
    private long blastChunk = Long.MIN_VALUE;
    @Nullable
    private Vec3 pending;
    private static final int BLAST_WAIT = 100;
    private static final double BLAST_LAND_MOST = 40.0;
    private static final double BOMBLET_LAND = 8.0;
    private final List<Vec3> bomblets = new ArrayList<>();
    private final List<Integer> bombletAt = new ArrayList<>();
    private boolean done;
    private static final Set<HimarsRocketEntity> BALLISTIC = Collections.newSetFromMap(new WeakHashMap<>());
    private static final float SHOT_DOWN_FLARE = 3.0F;
    private static final Map<Long, Double> FLIGHT_SECONDS = new ConcurrentHashMap<>();
    private static final int LONGEST_FLIGHT = 12000;
    private static final float LEAST_FADE = 20.0F;
    private static final double SMOKE_STEEP = Math.toRadians(70.0);
    private static final double SMOKE_FLAT = Math.toRadians(35.0);
    private static final float TOP_HIT = 45.0F;

    public HimarsRocketEntity(EntityType<? extends HimarsRocketEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static void launch(
        ServerLevel level, EntityType<HimarsRocketEntity> type, Vec3 from, Vec3 dir, Vec3 target, HimarsEntity.Ammo ammo, @Nullable UUID owner
    ) {
        launch(level, type, from, dir, target, ammo, owner, Float.NaN);
    }

    public static void launch(
        ServerLevel level, EntityType<HimarsRocketEntity> type, Vec3 from, Vec3 dir, Vec3 target, HimarsEntity.Ammo ammo, @Nullable UUID owner, float finYaw
    ) {
        HimarsRocketEntity r = (HimarsRocketEntity)type.create(level);
        if (r != null) {
            Vec3 leave = r.aim(from, dir, target);
            r.ammo = ammo;
            r.owner = owner;
            r.entityData.set(DATA_FIRED, (int)level.getGameTime());
            r.moveTo(from.x, from.y, from.z);
            r.face(leave);
            if (!Float.isNaN(finYaw)) {
                float roll = Mth.wrapDegrees(finYaw - r.getYRot());
                r.entityData.set(DATA_ROLL, roll - 90 * Math.round(roll / 90.0F));
            }

            r.enter(level, target);
        }
    }

    private void enter(ServerLevel level, Vec3 target) {
        level.addFreshEntity(this);
        MunitionChunkLoader.offLand(this);
        if (this.ballistic()) {
            BALLISTIC.add(this);
        }

        this.chunks = new MunitionChunkLoader(this);
        this.chunks.update(level);
        MunitionChunkLoader.carry(this);
        this.targetChunk = ChunkPos.asLong(BlockPos.containing(target));
        MunitionChunkLoader.hold(level, this.getUUID(), this.targetChunk, true);
        double reach = this.ammo == HimarsEntity.Ammo.CLUSTER ? (this.big() ? 60.0 : 45.0) + 8.0 : landReach(this.power());
        this.landRings = Mth.ceil(reach / 16.0);
        if (this.landRings > 2) {
            MunitionChunkLoader.holdLand(level, this.getUUID(), this.targetChunk, this.landRings);
        }
    }

    static ListTag aloft(ServerLevel level) {
        ListTag out = new ListTag();

        for (HimarsRocketEntity r : BALLISTIC) {
            if (r.level() == level && !r.done && !r.isRemoved() && !r.opened() && (Integer)r.entityData.get(DATA_FIRED) != Integer.MIN_VALUE) {
                out.add(r.flight());
            }
        }

        return out;
    }

    private CompoundTag flight() {
        CompoundTag t = new CompoundTag();
        t.putString("Type", EntityType.getKey(this.getType()).toString());
        put(t, "From", (Vector3f)this.entityData.get(DATA_FROM));
        put(t, "Dir", (Vector3f)this.entityData.get(DATA_DIR));
        put(t, "To", (Vector3f)this.entityData.get(DATA_TO));
        t.putFloat("Burnout", (Float)this.entityData.get(DATA_BURNOUT));
        t.putFloat("Roll", (Float)this.entityData.get(DATA_ROLL));
        t.putString("Ammo", this.ammo.name());
        t.putInt("Flown", this.flown);
        if (this.owner != null) {
            t.putUUID("Owner", this.owner);
        }

        return t;
    }

    static void resume(ServerLevel level, CompoundTag t) {
        Entity made = EntityType.byString(t.getString("Type")).map(type -> type.create(level)).orElse(null);
        if (made instanceof HimarsRocketEntity r && r.ballistic()) {
            r.entityData.set(DATA_FROM, vec(t, "From"));
            r.entityData.set(DATA_DIR, vec(t, "Dir"));
            r.entityData.set(DATA_TO, vec(t, "To"));
            r.entityData.set(DATA_BURNOUT, t.getFloat("Burnout"));
            r.entityData.set(DATA_ROLL, t.getFloat("Roll"));
            r.ammo = r.iskander() ? HimarsEntity.Ammo.ISKANDER : HimarsEntity.Ammo.ATACMS;

            for (HimarsEntity.Ammo kind : HimarsEntity.Ammo.values()) {
                if (kind.name().equals(t.getString("Ammo"))) {
                    r.ammo = kind;
                }
            }

            r.owner = t.hasUUID("Owner") ? t.getUUID("Owner") : null;
            r.flown = t.getInt("Flown");
            r.clock = r.flown;
            r.entityData.set(DATA_FIRED, (int)level.getGameTime() - r.flown);
            Vec3 at = r.at(r.flown);
            Vec3 v = r.velocity(r.flown);
            r.moveTo(at.x, at.y, at.z);
            r.setDeltaMovement(v);
            r.face(v);
            r.enter(level, r.to());
        }
    }

    private static void put(CompoundTag t, String key, Vector3f v) {
        t.putFloat(key + "X", v.x());
        t.putFloat(key + "Y", v.y());
        t.putFloat(key + "Z", v.z());
    }

    private static Vector3f vec(CompoundTag t, String key) {
        return new Vector3f(t.getFloat(key + "X"), t.getFloat(key + "Y"), t.getFloat(key + "Z"));
    }

    private Vec3 aim(Vec3 from, Vec3 dir, Vec3 target) {
        Vec3 way = this.ballistic() ? climbWay(from, target) : dir.normalize();
        Vec3 leave = this.iskander() ? new Vec3(way.x * 0.03, 1.0, way.z * 0.03).normalize() : dir.normalize();
        this.entityData.set(DATA_FROM, from.toVector3f());
        this.entityData.set(DATA_DIR, leave.toVector3f());
        this.entityData.set(DATA_TO, target.toVector3f());
        this.entityData.set(DATA_BURNOUT, (float)burnout(this.ballistic() ? this.turnEnd(from, leave, way) : from, way, target, this.gravity()));
        return leave;
    }

    public static double flightSeconds(Level level, EntityType<HimarsRocketEntity> type, double far, double climb) {
        long key = (long)BuiltInRegistries.ENTITY_TYPE.getId(type) << 32 | Math.round(far / 25.0) << 8 | Math.round(climb);
        return FLIGHT_SECONDS.computeIfAbsent(key, k -> {
            HimarsRocketEntity r = (HimarsRocketEntity)type.create(level);
            if (r == null) {
                return far / 300.0;
            } else {
                double c = Math.toRadians(climb);
                r.aim(Vec3.ZERO, new Vec3(0.0, Math.sin(c), Math.cos(c)), new Vec3(0.0, 0.0, Math.max(far, 1.0)));
                r.layFlight();
                return r.pathTimes[128] / 20.0;
            }
        });
    }

    private static Vec3 climbWay(Vec3 from, Vec3 target) {
        Vec3 flat = new Vec3(target.x - from.x, 0.0, target.z - from.z);
        flat = flat.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
        return flat.scale(Math.cos(BALLISTIC_CLIMB)).add(0.0, Math.sin(BALLISTIC_CLIMB), 0.0);
    }

    private double rise() {
        return this.iskander() ? 140.0 : 40.0;
    }

    private double turn() {
        return this.iskander() ? 160.0 : 160.0;
    }

    private Vec3 turnTop(Vec3 from, Vec3 leave) {
        return from.add(leave.scale(this.rise()));
    }

    private Vec3 turnEnd(Vec3 from, Vec3 leave, Vec3 way) {
        return this.turnTop(from, leave).add(way.scale(this.turn()));
    }

    private float power() {
        return this.iskander() ? 30.0F : (this.atacms() ? 27.0F : (this.thermobaric() ? 16.0F : (this.big() ? 18.0F : 14.0F)));
    }

    private double gravity() {
        return this.iskander() ? 0.0245 : (this.atacms() ? 0.0245 : 0.7);
    }

    private double startSpeed() {
        return this.iskander() ? 0.25 : (this.atacms() ? 0.8 : 1.0);
    }

    private int burn() {
        return this.iskander() ? 140 : (this.atacms() ? 120 : 24);
    }

    private int burnOut() {
        return this.iskander() ? 160 : (this.atacms() ? 160 : 20);
    }

    private double ramp() {
        return this.ballistic() ? 2.0 : 1.0;
    }

    private double burnSpeed(double t) {
        double start = this.startSpeed();
        return start + (this.pathSpeed - start) * Math.pow(Mth.clamp(t / this.burn(), 0.0, 1.0), this.ramp());
    }

    private double burnRun(double t) {
        double start = this.startSpeed();
        double p = this.ramp();
        return start * t + (this.pathSpeed - start) * Math.pow(t, p + 1.0) / ((p + 1.0) * Math.pow(this.burn(), p));
    }

    private double burnTime(double run) {
        double start = this.startSpeed();
        if (this.ramp() == 1.0) {
            double push = (this.pathSpeed - start) / this.burn();
            return (Math.sqrt(start * start + 2.0 * push * run) - start) / push;
        } else {
            double lo = 0.0;
            double hi = this.burn();

            for (int i = 0; i < 40; i++) {
                double mid = (lo + hi) / 2.0;
                if (this.burnRun(mid) < run) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }

            return (lo + hi) / 2.0;
        }
    }

    private static double landReach(float power) {
        return Math.min(40.0, (double)(power * 2.0F + 4.0F));
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_FROM, new Vector3f());
        builder.define(DATA_DIR, new Vector3f(0.0F, 1.0F, 0.0F));
        builder.define(DATA_TO, new Vector3f());
        builder.define(DATA_BURNOUT, 1.0F);
        builder.define(DATA_OPEN, false);
        builder.define(DATA_FIRED, Integer.MIN_VALUE);
        builder.define(DATA_ROLL, 0.0F);
    }

    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        this.xRotO = this.getXRot();
        this.yRotO = this.getYRot();
    }

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (this.opened()) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    public void lerpMotion(double x, double y, double z) {
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FROM.equals(key) || DATA_DIR.equals(key) || DATA_TO.equals(key) || DATA_BURNOUT.equals(key)) {
            this.laid = false;
        }
    }

    public boolean opened() {
        return (Boolean)this.entityData.get(DATA_OPEN);
    }

    public boolean thermobaric() {
        return this.getType() == ModEntities.TOS2_ROCKET.get();
    }

    public boolean big() {
        return this.getType() == ModEntities.TORNADO_ROCKET.get();
    }

    public boolean atacms() {
        return this.getType() == ModEntities.ATACMS.get();
    }

    public boolean iskander() {
        return this.getType() == ModEntities.ISKANDER_MISSILE.get();
    }

    public boolean ballistic() {
        return this.atacms() || this.iskander();
    }

    public float glowScale() {
        return this.iskander() ? 2.0F : (this.atacms() ? 1.6F : 1.0F);
    }

    @Override
    public boolean fliesFree() {
        return this.ballistic() && !this.opened() && this.pending == null && this.getY() > this.level().getMaxBuildHeight() + 8.0;
    }

    public boolean ballisticTarget() {
        return this.ballistic()
            && !this.done
            && !this.isRemoved()
            && !this.opened()
            && this.pending == null
            && (Integer)this.entityData.get(DATA_FIRED) != Integer.MIN_VALUE;
    }

    public static List<HimarsRocketEntity> ballistic(Level level) {
        return BALLISTIC.stream().filter(r -> r.level() == level && r.ballisticTarget()).toList();
    }

    @Nullable
    public static HimarsRocketEntity ballistic(Level level, int id) {
        for (HimarsRocketEntity r : BALLISTIC) {
            if (r.getId() == id && r.level() == level && !r.isRemoved()) {
                return r;
            }
        }

        return null;
    }

    @Nullable
    public UUID ownerId() {
        return this.owner;
    }

    public void shotDown() {
        if (!this.level().isClientSide && this.ballisticTarget()) {
            Vec3 c = this.getBoundingBox().getCenter();
            PacketDistributor.sendToPlayersNear(
                (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.intercept(this, c.x, c.y, c.z, 3.0F), new CustomPacketPayload[0]
            );
            this.finish();
        }
    }

    public boolean landless() {
        return this.fliesFree() && (!(this.getDeltaMovement().y < 0.0) || !(this.getY() < this.level().getMaxBuildHeight() + 8.0 + 1500.0));
    }

    public double nozzle() {
        return this.iskander() ? 3.625 : (this.big() ? 3.9 : 2.1);
    }

    private Vec3 from() {
        return new Vec3((Vector3f)this.entityData.get(DATA_FROM));
    }

    private Vec3 dir() {
        return new Vec3((Vector3f)this.entityData.get(DATA_DIR));
    }

    private Vec3 to() {
        return new Vec3((Vector3f)this.entityData.get(DATA_TO));
    }

    public Vec3 aimedAt() {
        return this.to();
    }

    private double burnout() {
        return ((Float)this.entityData.get(DATA_BURNOUT)).floatValue();
    }

    static double burnout(Vec3 from, Vec3 dir, Vec3 to, double gravity) {
        double cos = Math.max(Math.hypot(dir.x, dir.z), 0.05);
        double tan = dir.y / cos;
        double flat = Math.max(1.0, Math.hypot(to.x - from.x, to.z - from.z));
        double drop = Math.max(flat * tan - (to.y - from.y), flat * 0.05);
        return Math.max(3.0, Math.sqrt(gravity * flat * flat / (2.0 * cos * cos * drop)));
    }

    private void layFlight() {
        Vec3 from = this.from();
        Vec3 dir = this.dir();
        Vec3 to = this.to();
        this.turnShare = 0.0;
        if (this.ballistic()) {
            Vec3 way = climbWay(from, to);
            this.turnFrom = from;
            this.turnOver = this.turnTop(from, dir);
            this.turnTo = this.turnEnd(from, dir, way);
            this.turnShare = 0.125;
            from = this.turnTo;
            dir = way;
        }

        double v = this.burnout();
        double cos = Math.hypot(dir.x, dir.z);
        double climb = Math.atan2(dir.y, cos);
        double dive = Math.max(Math.atan(1.5 * Math.tan(Math.max(climb, 0.0))), climb + DIVE_MORE);
        double tan = Math.tan(Math.min(dive, Math.max(DIVE_MOST, Math.min(climb + Math.toRadians(3.0), Math.toRadians(88.0)))));
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double lo = 1.0;
        double hi = cos > 0.001 ? Math.max(1.0, (dx * dir.x + dz * dir.z) / (cos * cos)) : 1.0;

        for (int i = 0; i < 40; i++) {
            double mid = (lo + hi) / 2.0;
            if (from.y + dir.y * mid - to.y < tan * Math.hypot(dx - dir.x * mid, dz - dir.z * mid)) {
                lo = mid;
            } else {
                hi = mid;
            }
        }

        double far = (lo + hi) / 2.0;
        if (dir.y > 0.001) {
            double top = v * v * (1.0 - 0.42250000000000004 * cos * cos) / (2.0 * this.gravity());
            double rise = to.y - from.y;
            far = Math.max(1.0, Math.min(far, (top + Math.sqrt(Math.max(0.0, top * top - top * rise))) / dir.y));
        }

        this.pathFrom = from;
        this.pathOver = from.add(dir.scale(far));
        this.pathTo = to;
        this.pathSpeed = v;
        this.pathBurnt = Double.NaN;
        double start = this.startSpeed();
        int burn = this.burn();
        double burnt = this.burnRun(burn);
        double run = 0.0;
        double time = 0.0;
        double speed = start;
        double highest = Double.NEGATIVE_INFINITY;
        this.pathApex = 0.0;
        Vec3 last = this.point(0.0);

        for (int ix = 0; ix <= 128; ix++) {
            double u = ix / 128.0;
            Vec3 p = this.point(u);
            double step = p.distanceTo(last);
            run += step;
            if (run <= burnt) {
                time = this.burnTime(run);
                speed = this.burnSpeed(time);
            } else if (Double.isNaN(this.pathBurnt)) {
                this.pathBurnt = Mth.lerp((burnt - (run - step)) / step, last.y, p.y);
                speed = this.speedAt(p.y);
                time = burn + (run - burnt) / ((v + speed) / 2.0);
            } else {
                double now = this.speedAt(p.y);
                time += step / ((speed + now) / 2.0);
                speed = now;
            }

            this.pathTimes[ix] = time;
            this.pathRates[ix] = speed / Math.max(this.bend(u).length(), 1.0E-6);
            if (p.y > highest) {
                highest = p.y;
                this.pathApex = time;
            }

            last = p;
        }

        this.pathEnd = speed;
        this.laid = true;
    }

    private Vec3 point(double u) {
        if (this.turnShare > 0.0) {
            if (u < this.turnShare) {
                return curve(this.turnFrom, this.turnOver, this.turnTo, u / this.turnShare);
            }

            u = (u - this.turnShare) / (1.0 - this.turnShare);
        }

        return curve(this.pathFrom, this.pathOver, this.pathTo, u);
    }

    private Vec3 bend(double u) {
        if (this.turnShare > 0.0) {
            return u < this.turnShare
                ? slope(this.turnFrom, this.turnOver, this.turnTo, u / this.turnShare).scale(1.0 / this.turnShare)
                : slope(this.pathFrom, this.pathOver, this.pathTo, (u - this.turnShare) / (1.0 - this.turnShare)).scale(1.0 / (1.0 - this.turnShare));
        } else {
            return slope(this.pathFrom, this.pathOver, this.pathTo, u);
        }
    }

    private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, double u) {
        double w = 1.0 - u;
        return a.scale(w * w).add(b.scale(2.0 * w * u)).add(c.scale(u * u));
    }

    private static Vec3 slope(Vec3 a, Vec3 b, Vec3 c, double u) {
        return b.subtract(a).scale(2.0 * (1.0 - u)).add(c.subtract(b).scale(2.0 * u));
    }

    private double speedAt(double y) {
        double least = 0.3 * this.pathSpeed;
        return Math.sqrt(Math.max(this.pathSpeed * this.pathSpeed - 2.0 * this.gravity() * (y - this.pathBurnt), least * least));
    }

    private double along(double t) {
        int lo = 0;
        int hi = 128;

        while (hi - lo > 1) {
            int mid = lo + hi >>> 1;
            if (this.pathTimes[mid] <= t) {
                lo = mid;
            } else {
                hi = mid;
            }
        }

        double span = this.pathTimes[hi] - this.pathTimes[lo];
        double k = (t - this.pathTimes[lo]) / span;
        double k2 = k * k;
        double k3 = k2 * k;
        return ((2.0 * k3 - 3.0 * k2 + 1.0) * lo + (3.0 * k2 - 2.0 * k3) * hi) / 128.0
            + ((k3 - 2.0 * k2 + k) * this.pathRates[lo] + (k3 - k2) * this.pathRates[hi]) * span;
    }

    private Vec3 at(double t) {
        if (!this.laid) {
            this.layFlight();
        }

        return t >= this.pathTimes[128]
            ? this.pathTo.add(this.bend(1.0).normalize().scale(this.pathEnd * (t - this.pathTimes[128])))
            : this.point(this.along(t));
    }

    private Vec3 velocity(double t) {
        if (!this.laid) {
            this.layFlight();
        }

        if (t >= this.pathTimes[128]) {
            return this.bend(1.0).normalize().scale(this.pathEnd);
        } else {
            double u = this.along(t);
            return this.bend(u).normalize().scale(t <= this.burn() ? this.burnSpeed(t) : this.speedAt(this.point(u).y));
        }
    }

    public float roll(float partialTick) {
        float t = Mth.clamp((this.flown + partialTick - 14.0F) / 40.0F, 0.0F, 1.0F);
        return (Float)this.entityData.get(DATA_ROLL) * (1.0F - t * t * (3.0F - 2.0F * t));
    }

    public boolean burning() {
        return this.flown < this.burn() + this.fadeOut();
    }

    public int flownTicks() {
        return this.flown;
    }

    private float fadeOut() {
        if (!this.ballistic()) {
            return this.burnOut();
        } else {
            if (!this.laid) {
                this.layFlight();
            }

            return (float)Mth.clamp(this.pathApex - this.burn(), 20.0, this.burnOut());
        }
    }

    public float thrust(float partialTick) {
        float t = this.flown + partialTick - this.burn();
        if (t <= 0.0F) {
            return 1.0F;
        } else {
            float k = Mth.clamp(1.0F - t / this.fadeOut(), 0.0F, 1.0F);
            return k * k * (3.0F - 2.0F * k);
        }
    }

    private double smokeShare(Vec3 v) {
        if (!this.ballistic()) {
            return 1.0;
        } else {
            double climb = Math.atan2(v.y, Math.hypot(v.x, v.z));
            double k = Mth.clamp((climb - SMOKE_FLAT) / (SMOKE_STEEP - SMOKE_FLAT), 0.0, 1.0);
            return k * k * (3.0 - 2.0 * k) * (0.35 + 0.65 * this.thrust(0.0F));
        }
    }

    private void face(Vec3 d) {
        double h = Math.sqrt(d.x * d.x + d.z * d.z);
        this.setYRot((float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI));
        this.setXRot((float)(-Mth.atan2(d.y, h) * 180.0F / (float)Math.PI));
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(this.getXRot(), this.getYRot());
    }

    public void tick() {
        super.tick();
        if (this.opened()) {
            if (!this.level().isClientSide) {
                this.tickBomblets();
            }
        } else if (this.pending != null) {
            if (this.blastLand(this.pending) || ++this.blastWait > 100) {
                this.blast(this.pending, this.power());
                this.finish();
            }
        } else {
            int fired = (Integer)this.entityData.get(DATA_FIRED);
            int due = (int)this.level().getGameTime() - fired;
            boolean client = this.level().isClientSide;
            double gap = fired == Integer.MIN_VALUE ? 0.0 : due - (this.clock + 1.0);
            boolean jumped = fired != Integer.MIN_VALUE && (client ? Math.abs(gap) > 10.0 : due > this.flown + 1);
            double t = jumped ? Mth.clamp(due, 1, 12000) : (client ? Math.min(this.clock + 1.0 + Mth.clamp(gap * 0.1, -0.3, 0.3), 12000.0) : this.flown + 1);
            Vec3 was = this.position();
            Vec3 next = this.at(t);
            Vec3 v = this.velocity(t);
            Vec3 from = !client && jumped ? this.at(t - 1.0) : was;
            double top = this.level().getMaxBuildHeight() + 8.0;
            boolean free = this.ballistic() && Math.min(from.y, next.y) > top;
            if (!client && !free && !MunitionChunkLoader.loaded(this.level(), new AABB(from, next).inflate(1.0))) {
                if (this.chunks == null) {
                    this.chunks = new MunitionChunkLoader(this);
                }

                this.chunks.update((ServerLevel)this.level());
            } else {
                this.flown = (int)t;
                this.clock = t;
                this.setDeltaMovement(jumped ? v : next.subtract(was));
                this.face(v);
                if (this.level().isClientSide) {
                    this.setPos(next.x, next.y, next.z);
                    if (jumped) {
                        this.setOldPosAndRot();
                    } else {
                        if (this.burning()) {
                            Vec3 aft = this.forward().scale(2.1 - this.nozzle());
                            ClientHooks.rocketMotor(this.level(), was.add(aft), next.add(aft), this.forward(), this.flown, this.thrust(0.0F));
                            ClientHooks.motorSmoke(
                                this,
                                0.2,
                                2.0 + this.nozzle() - 2.1,
                                this.iskander() ? 5.0 : (this.atacms() ? 4.2 : (this.big() ? 3.2 : 2.5)),
                                this.thrust(0.0F),
                                this.iskander() ? 4.6 : (this.atacms() ? 4.0 : (this.big() ? 3.0 : (this.thermobaric() ? 1.8 : 2.6))),
                                this.smokeShare(v)
                            );
                        }
                    }
                } else {
                    ServerLevel server = (ServerLevel)this.level();
                    if (this.chunks == null) {
                        this.chunks = new MunitionChunkLoader(this);
                    }

                    this.chunks.update(server);
                    if (this.flown > 3) {
                        BlockHitResult hit = free
                            ? BlockHitResult.miss(next, Direction.UP, BlockPos.containing(next))
                            : this.level().clip(new ClipContext(from, next, Block.COLLIDER, Fluid.NONE, this));
                        Vec3 end = hit.getType() == Type.BLOCK ? hit.getLocation() : next;
                        EntityHitResult struck = ProjectileUtil.getEntityHitResult(
                            this.level(),
                            this,
                            from,
                            end,
                            new AABB(from, end).inflate(1.0),
                            e -> e.isAlive()
                                && !e.isSpectator()
                                && !(e instanceof MunitionPart)
                                && (
                                    e instanceof GroundVehicle
                                        || e instanceof HullPart
                                        || e instanceof Su24mEntity
                                        || e instanceof LivingEntity
                                        || e instanceof GuidedMunition m && m.isFlying()
                                )
                        );
                        if (struck != null) {
                            this.arrive(struck.getLocation());
                            return;
                        }

                        if (hit.getType() == Type.BLOCK) {
                            this.arrive(this.pierce(hit.getLocation(), next.subtract(from)));
                            return;
                        }
                    }

                    this.setPos(next.x, next.y, next.z);
                    boolean down = v.y < 0.0;
                    if (this.ammo == HimarsEntity.Ammo.CLUSTER && down && next.y - this.to().y <= (this.big() ? 110.0 : 90.0)) {
                        this.open(next);
                    } else if (down && next.y < this.to().y - 64.0 || this.flown >= 12000) {
                        this.arrive(next);
                    }
                }
            }
        }
    }

    private Vec3 pierce(Vec3 hit, Vec3 way) {
        if (this.ballistic() && !(way.lengthSqr() < 1.0E-8)) {
            Vec3 d = way.normalize();
            double solid = 0.0;
            double room = 0.0;

            for (double s = 0.25; s <= 10.0; s += 0.25) {
                Vec3 p = hit.add(d.scale(s));
                BlockPos at = BlockPos.containing(p);
                if (!this.level().isLoaded(at)) {
                    return hit;
                }

                if (!this.level().getBlockState(at).getCollisionShape(this.level(), at).isEmpty()) {
                    if (room > 0.0) {
                        return p.subtract(d.scale(0.25));
                    }

                    solid += 0.25;
                    if (solid > 3.0) {
                        return hit;
                    }
                } else if (solid > 0.0 && (room += 0.25) >= 1.5) {
                    return p;
                }
            }

            return room > 0.0 ? hit.add(d.scale(10.0)) : hit;
        } else {
            return hit;
        }
    }

    private void arrive(Vec3 at) {
        if (this.ballistic()) {
            KillLog.hit(this, at);
        }

        if (this.ammo == HimarsEntity.Ammo.CLUSTER) {
            this.open(at);
        } else if (!this.blastLand(at)) {
            this.pending = at;
        } else {
            this.blast(at, this.power());
            this.finish();
        }
    }

    private boolean blastLand(Vec3 at) {
        double reach = landReach(this.power());
        if (MunitionChunkLoader.loaded(this.level(), new AABB(at, at).inflate(reach, 0.0, reach))) {
            return true;
        } else {
            if (this.blastChunk == Long.MIN_VALUE) {
                this.blastChunk = ChunkPos.asLong(BlockPos.containing(at));
                this.blastRings = Mth.ceil(reach / 16.0);
                MunitionChunkLoader.holdLand((ServerLevel)this.level(), this.getUUID(), this.blastChunk, this.blastRings);
            }

            return false;
        }
    }

    private void open(Vec3 at) {
        this.entityData.set(DATA_OPEN, true);
        this.setPos(at.x, at.y, at.z);
        this.level().broadcastEntityEvent(this, (byte)60);
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, at.x, at.y, at.z, 3200.0, DistantSoundPayload.explosion(this, at.x, at.y, at.z, 2.0F), new CustomPacketPayload[0]
        );
        RandomSource r = this.random;
        Vec3 t = this.to();
        int count = this.big() ? 72 : 50;
        double spread = this.big() ? 60.0 : 45.0;

        for (int i = 0; i < count; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(r.nextDouble()) * spread;
            this.bomblets.add(new Vec3(t.x + Math.cos(a) * d, 0.0, t.z + Math.sin(a) * d));
            this.bombletAt.add(this.tickCount + 10 + r.nextInt(25));
        }
    }

    @Nullable
    private Entity roofUnder(double x, double z, int ground) {
        Entity top = null;

        for (Entity e : this.level()
            .getEntities(
                this,
                new AABB(x - 0.15, ground, z - 0.15, x + 0.15, ground + 24, z + 0.15),
                ex -> ex instanceof GroundVehicle || ex instanceof HullPart || ex instanceof Su24mEntity
            )) {
            if (top == null || e.getBoundingBox().maxY > top.getBoundingBox().maxY) {
                top = e;
            }
        }

        return top;
    }

    private void tickBomblets() {
        for (int i = this.bomblets.size() - 1; i >= 0; i--) {
            if (this.tickCount >= this.bombletAt.get(i)) {
                Vec3 b = this.bomblets.get(i);
                if (!MunitionChunkLoader.loaded(this.level(), new AABB(b.x - 8.0, 0.0, b.z - 8.0, b.x + 8.0, 0.0, b.z + 8.0))) {
                    if (this.tickCount - this.bombletAt.get(i) > 100) {
                        this.bomblets.remove(i);
                        this.bombletAt.remove(i);
                    }
                } else {
                    int ground = this.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(b.x), Mth.floor(b.z));
                    Vec3 at = new Vec3(b.x, ground + 0.2, b.z);
                    Entity roof = this.roofUnder(b.x, b.z, ground);
                    if (roof != null) {
                        at = new Vec3(b.x, roof.getBoundingBox().maxY + 0.1, b.z);
                        Fragments.strike(
                            (ServerLevel)this.level(), this, this.owner == null ? null : ((ServerLevel)this.level()).getPlayerByUUID(this.owner), roof, 45.0F
                        );
                    }

                    this.blast(at, 2.5F);
                    this.bomblets.remove(i);
                    this.bombletAt.remove(i);
                }
            }
        }

        if (this.bomblets.isEmpty()) {
            this.finish();
        }
    }

    private void blast(Vec3 at, float power) {
        ServerLevel server = (ServerLevel)this.level();
        boolean pop = (this.atacms() || this.iskander()) && power >= 14.0F;
        boolean building = pop && WarheadBlast.building(server, at);
        if (building) {
            BuildingCollapse.after(server, at, power);
        }

        this.level()
            .explode(
                this,
                null,
                building ? WARHEAD_IN_BUILDING : WARHEAD,
                at.x,
                at.y,
                at.z,
                power,
                this.thermobaric(),
                ExplosionInteraction.TNT,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        WarheadBlast.crater(server, at, power, !building);
        Fragments.burst(
            server, this, this.owner == null ? null : server.getPlayerByUUID(this.owner), at, power >= 14.0F ? Fragments.Kind.WARHEAD : Fragments.Kind.BOMBLET
        );
        if (power >= 4.0F) {
            BlastWave.blast(server, at, power);
            Destruction.after(server, at, power);
        }

        PacketDistributor.sendToPlayersNear(
            server, null, at.x, at.y, at.z, 3200.0, DistantSoundPayload.rocketBlast(at.x, at.y, at.z, power, pop, building), new CustomPacketPayload[0]
        );
        FallMarkPayload.send(server, at.x, at.y, at.z);
    }

    private void finish() {
        if (!this.done) {
            this.done = true;
            if (this.ballistic() && this.level() instanceof ServerLevel server) {
                BallisticGonePayload.send(server, this.getId());
            }

            this.discard();
        }
    }

    public void onClientRemoval() {
        super.onClientRemoval();
        if (this.ballistic() && !this.opened() && (Integer)this.entityData.get(DATA_FIRED) != Integer.MIN_VALUE) {
            ClientHooks.ballisticUntracked(this);
        }
    }

    public void followOn(HimarsRocketEntity real) {
        this.entityData.set(DATA_FROM, new Vector3f((Vector3fc)real.entityData.get(DATA_FROM)));
        this.entityData.set(DATA_DIR, new Vector3f((Vector3fc)real.entityData.get(DATA_DIR)));
        this.entityData.set(DATA_TO, new Vector3f((Vector3fc)real.entityData.get(DATA_TO)));
        this.entityData.set(DATA_BURNOUT, (Float)real.entityData.get(DATA_BURNOUT));
        this.entityData.set(DATA_FIRED, (Integer)real.entityData.get(DATA_FIRED));
        this.entityData.set(DATA_ROLL, (Float)real.entityData.get(DATA_ROLL));
        this.clock = real.clock;
        this.flown = real.flown;
        this.tickCount = real.tickCount;
        this.moveTo(real.getX(), real.getY(), real.getZ(), real.getYRot(), real.getXRot());
        this.xo = real.xo;
        this.yo = real.yo;
        this.zo = real.zo;
        this.yRotO = real.yRotO;
        this.xRotO = real.xRotO;
        this.setDeltaMovement(real.getDeltaMovement());
    }

    public boolean flightOver() {
        if ((Integer)this.entityData.get(DATA_FIRED) == Integer.MIN_VALUE) {
            return true;
        } else {
            if (!this.laid) {
                this.layFlight();
            }

            return this.clock >= this.pathTimes[128] || this.clock >= 12000.0;
        }
    }

    @Override
    public void refreshChunks(ServerLevel level) {
        if (this.chunks == null) {
            this.chunks = new MunitionChunkLoader(this);
        }

        this.chunks.refresh(level);
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (this.level().isClientSide) {
            ClientHooks.roundAdded(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.level() instanceof ServerLevel server) {
            if (this.chunks != null) {
                this.chunks.releaseAll(server);
            }

            if (this.targetChunk != Long.MIN_VALUE) {
                MunitionChunkLoader.letGo(server, this.getUUID(), this.targetChunk, true);
                if (this.landRings > 2) {
                    MunitionChunkLoader.letGoLand(server, this.getUUID(), this.targetChunk, this.landRings);
                }
            }

            if (this.blastChunk != Long.MIN_VALUE) {
                MunitionChunkLoader.letGoLand(server, this.getUUID(), this.blastChunk, this.blastRings);
            }
        }
    }

    public void handleEntityEvent(byte id) {
        if (id == 60) {
            ClientHooks.clusterOpen(this.level(), this.position());
        } else {
            super.handleEntityEvent(id);
        }
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 262144.0;
    }

    public boolean shouldBeSaved() {
        return false;
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public void registerControllers(ControllerRegistrar controllers) {
        String model = this.iskander() ? "iskander_missile" : (this.atacms() ? "atacms" : (this.big() ? "tornado_rocket" : "himars_rocket"));
        RawAnimation fins = RawAnimation.begin().thenPlayAndHold("animation." + model + ".launch");
        RawAnimation spin = RawAnimation.begin().thenLoop("animation." + model + ".fly");
        controllers.add(new AnimationController(this, "fins", 0, state -> state.setAndContinue(fins)));
        controllers.add(new AnimationController(this, "spin", 0, state -> state.setAndContinue(spin)));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
