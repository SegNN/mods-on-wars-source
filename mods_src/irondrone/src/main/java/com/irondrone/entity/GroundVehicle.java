package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.registry.ModItems;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags.Blocks;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

public abstract class GroundVehicle extends Entity implements LightSource, Nettable, Markable {
    private static final double SKIN = 0.05;
    private static final double CLIMB = 1.1;
    private static final double SHUFFLE = 0.08;
    private static final double ESCAPE = 0.2;
    private static final double[] ESCAPE_REACH = new double[]{0.3, 0.7, 1.2};
    private static final int ESCAPE_WAIT = 10;
    private static final int WEDGED_CHECK = 20;
    private static final double WEDGE_ALLOWANCE = 2.5;
    private static final double SLIDE = 0.04;
    private static final double EDGE_SLIDE = 0.15;
    private static final double EDGE_TILT = 12.0;
    private static final int OFF_TICKS = 16;
    private static final double SLOPE_PULL = 0.012;
    private static final double WHEEL_GRIP = 0.02;
    private static final double TRACK_GRIP = 0.022;
    private static final double SIDE_GRIP = 1.35;
    private static final double SCRAPE = 0.03;
    protected static final double WHEEL_TURN = 0.017;
    protected static final double TRACK_TURN = 0.0145;
    private static final double TRACK_SKID = 0.12;
    private static final double WHEEL_SCRUB = 0.03;
    private static final double HARD_LANDING = 0.75;
    private static final double LANDING_DAMAGE = 70.0;
    private static final double CRASH = 0.1;
    private static final double CRASH_HARM = 0.25;
    private static final double CRASH_DAMAGE = 50.0;
    private static final double CRASH_KICK = 0.08;
    private static final double CRASH_KICK_MOST = 0.05;
    private static final double BOUNCE = 0.2;
    private static final double RESTITUTION = 0.25;
    private static final double WALL_FRICTION = 0.5;
    private static final int CRASH_GAP = 8;
    private static final double CRASH_PROBE = 0.5;
    private static final double[] JOLTS = new double[]{0.12, 0.3, 0.6, 1.0};
    private static final double RUN_DOWN = 0.2;
    private static final double RUN_DOWN_DAMAGE = 40.0;
    private double offX;
    private double offZ;
    private int offTicks;
    private int escapeWait;
    private boolean wasWedged;
    private double leastStuck = Double.MAX_VALUE;
    private int crashGap;
    private int lastCrash = -100;
    private boolean touching;
    private boolean hullCacheOn;
    private final Long2ObjectOpenHashMap<double[]> hullTerrain = new Long2ObjectOpenHashMap();
    private int hullY0;
    private int hullY1;
    @Nullable
    private List<Entity> hullEntities;
    @Nullable
    private AABB hullEntitiesBox;
    private static final double[] NO_BOXES = new double[0];
    private static volatile byte[] crushableKnown = new byte[0];
    private static final EntityDataAccessor<Long> DATA_WRECKED = SynchedEntityData.defineId(GroundVehicle.class, EntityDataSerializers.LONG);
    protected static final EntityDataAccessor<Integer> DATA_DRIVER = SynchedEntityData.defineId(GroundVehicle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_NET = SynchedEntityData.defineId(GroundVehicle.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_TRAILER_BEND = SynchedEntityData.defineId(GroundVehicle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<CompoundTag> DATA_MARKINGS = SynchedEntityData.defineId(GroundVehicle.class, EntityDataSerializers.COMPOUND_TAG);
    private static final int NET_HINT_TICKS = 40;
    public final GroundVehicle.Body body;
    private final HullPart<GroundVehicle>[] parts;
    private final int hullParts;
    private final double rowLength;
    private int laidOut;
    public final Suspension suspension;
    public Object clientEngineSound;
    protected double speed;
    private double vx;
    private double vz;
    private double falling;
    private double lastY = Double.NaN;
    private float autoThrottle;
    private float autoTurn;
    private double lastX;
    private double lastZ;
    private float lastYaw;
    private boolean reported;
    private boolean wasLocal;
    private double seenX = Double.NaN;
    private double seenZ;
    private double goneX;
    private double goneZ;
    private int resync;
    private static final int RESYNC_TICKS = 9;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYRot;
    private double lastSpeed;
    private double accel;
    private boolean brakeHeld;
    private float lastHeading;
    public float pitch;
    public float pitchO;
    public float roll;
    public float rollO;
    private int netOff;
    private int netHinted;
    private Markings markings = Markings.EMPTY;
    protected static final float NET_REST = 4.0F;
    private static final String SMALL_ARMS = "tacz";
    private static final double NET_FALL = 1.6;
    private static final double NET_GIVES = 0.45;
    protected static final double REACH = 6.0;
    public static final double HIP = 0.15;
    private static final GroundVehicle.SeatSpot[] NO_SEAT_SPOTS = new GroundVehicle.SeatSpot[0];
    protected static final Vec3[] NO_LAMPS = new Vec3[0];
    public static boolean previewLights;
    private static final double BRAKING = 0.018;

    protected GroundVehicle(EntityType<? extends GroundVehicle> type, Level level, GroundVehicle.Body body, Suspension.Contact[] contacts) {
        this(type, level, body, contacts, false);
    }

    protected GroundVehicle(EntityType<? extends GroundVehicle> type, Level level, GroundVehicle.Body body, Suspension.Contact[] contacts, boolean rolls) {
        this(type, level, body, contacts, rolls, 1.2);
    }

    protected GroundVehicle(
        EntityType<? extends GroundVehicle> type, Level level, GroundVehicle.Body body, Suspension.Contact[] contacts, boolean rolls, double massHeight
    ) {
        this(type, level, body, contacts, rolls, massHeight, 0);
    }

    protected GroundVehicle(
        EntityType<? extends GroundVehicle> type,
        Level level,
        GroundVehicle.Body body,
        Suspension.Contact[] contacts,
        boolean rolls,
        double massHeight,
        int extraParts
    ) {
        super(type, level);
        this.body = body;
        this.suspension = new Suspension(
            rolls ? withEdges(contacts, body) : contacts, body.front() + body.rear(), 2.0 * body.halfWidth(), body.height(), rolls, massHeight
        );
        this.rowLength = (body.front() + body.rear()) / body.rows();
        float cell = (float)Math.max(this.rowLength, body.halfWidth());
        this.hullParts = body.rows() * 2;
        this.parts = new HullPart[this.hullParts + extraParts];

        for (int i = this.hullParts; i < this.parts.length; i++) {
            this.parts[i] = new HullPart<>(this, 0.0, 0.0, 0.5F, 0.5F);
        }

        for (int row = 0; row < body.rows(); row++) {
            double forward = -body.rear() + this.rowLength * (row + 0.5);

            for (int col = 0; col < 2; col++) {
                this.parts[row * 2 + col] = new HullPart<>(this, forward, (col == 0 ? -0.5 : 0.5) * body.halfWidth(), cell, body.height());
            }
        }

        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.noPhysics = true;
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_WRECKED, -1L);
        builder.define(DATA_DRIVER, -1);
        builder.define(DATA_NET, false);
        builder.define(DATA_MARKINGS, new CompoundTag());
        builder.define(DATA_TRAILER_BEND, 0.0F);
    }

    float syncedTrailerBend() {
        return (Float)this.entityData.get(DATA_TRAILER_BEND);
    }

    void syncTrailerBend(float bend) {
        if (Math.abs(Mth.wrapDegrees(bend - (Float)this.entityData.get(DATA_TRAILER_BEND))) > 0.5F) {
            this.entityData.set(DATA_TRAILER_BEND, bend);
        }
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_NET.equals(key) && this.level().isClientSide && !this.netted()) {
            this.netOff = 24;
        }

        if (DATA_MARKINGS.equals(key)) {
            this.markings = Markings.load((CompoundTag)this.entityData.get(DATA_MARKINGS));
        }
    }

    @Override
    public Markings markings() {
        return this.markings;
    }

    @Override
    public void setMarkings(Markings markings) {
        this.markings = markings;
        this.entityData.set(DATA_MARKINGS, markings.save());
    }

    @Override
    public boolean takesMarkings() {
        return !this.isWreck() && this.upright() && !this.netted();
    }

    protected ItemStack withMarkings(ItemStack stack) {
        if (this.netted()) {
            this.spawnAtLocation(new ItemStack((ItemLike)ModItems.CAMO_NET.get()));
        }

        return this.markings.onto(stack);
    }

    protected ItemStack packed(ItemStack stack) {
        CompoundTag mine = this.keptState();
        if (!(this.getType().create(this.level()) instanceof GroundVehicle fresh && fresh.keptState().equals(mine))) {
            mine.putInt("Hull", Math.max(1, Math.round(this.integrity() * 100.0F)));
            PackedState.onto(stack, mine);
        }

        return this.withMarkings(stack);
    }

    private CompoundTag keptState() {
        CompoundTag saved = new CompoundTag();
        this.addAdditionalSaveData(saved);
        return PackedState.kept(saved);
    }

    public void unpack(ItemStack stack) {
        CompoundTag kept = PackedState.kept(PackedState.of(stack));
        if (!kept.isEmpty()) {
            CompoundTag saved = new CompoundTag();
            this.addAdditionalSaveData(saved);
            this.readAdditionalSaveData(saved.merge(kept));
        }
    }

    @Override
    public boolean netted() {
        return (Boolean)this.entityData.get(DATA_NET);
    }

    @Override
    public void setNetted(boolean on) {
        this.entityData.set(DATA_NET, on);
    }

    @Override
    public boolean netComingOff() {
        return this.netOff > 0;
    }

    @Override
    public boolean takesNet() {
        return !this.isWreck() && this.upright();
    }

    public boolean upright() {
        return this.lying() == 0;
    }

    public boolean isWreck() {
        return (Long)this.entityData.get(DATA_WRECKED) >= 0L;
    }

    public long wreckAge() {
        long at = (Long)this.entityData.get(DATA_WRECKED);
        return at < 0L ? 0L : this.level().getGameTime() - at;
    }

    protected void markWrecked() {
        this.entityData.set(DATA_WRECKED, this.level().getGameTime());
    }

    public abstract float integrity();

    public float turretShown(float partialTick) {
        return 0.0F;
    }

    @Nullable
    public Player driver() {
        return this.seated(DATA_DRIVER);
    }

    @Nullable
    protected Player seated(EntityDataAccessor<Integer> seat) {
        int id = (Integer)this.entityData.get(seat);

        for (Entity e : this.getPassengers()) {
            if (e.getId() == id && e instanceof Player p) {
                return p;
            }
        }

        return null;
    }

    @Nullable
    public Player controller() {
        Player driver = this.driver();
        return driver != null ? driver : this.standInDriver();
    }

    @Nullable
    protected Player standInDriver() {
        return null;
    }

    @Nullable
    public LivingEntity getControllingPassenger() {
        return this.controller();
    }

    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide && (Integer)this.entityData.get(DATA_DRIVER) == passenger.getId()) {
            this.entityData.set(DATA_DRIVER, -1);
        }
    }

    public abstract double speed();

    public double groundSpeed() {
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 v = this.getDeltaMovement();
        if (this.level().isClientSide) {
            double seen = (this.getX() - this.xo) * f.x + (this.getZ() - this.zo) * f.z;
            return Math.abs(seen) > 2.0 ? 0.0 : seen;
        } else {
            return v.x * f.x + v.z * f.z;
        }
    }

    public void autopilot(float throttle, float turn) {
        this.autoThrottle = Mth.clamp(throttle, -1.0F, 1.0F);
        this.autoTurn = Mth.clamp(turn, -1.0F, 1.0F);
    }

    protected Vec3 local(double right, double up, double forward) {
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        return this.position().add(-f.z * right + f.x * forward, up, f.x * right + f.z * forward);
    }

    public Vec3 onHull(double right, double up, double forward) {
        double p = this.suspension.pitch;
        double r = this.suspension.roll;
        double r1 = right * Math.cos(r) - up * Math.sin(r);
        double u1 = right * Math.sin(r) + up * Math.cos(r);
        double f2 = forward * Math.cos(p) - u1 * Math.sin(p);
        double u2 = forward * Math.sin(p) + u1 * Math.cos(p);
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        double settled = this.suspension.started() ? this.suspension.heave - this.getY() : 0.0;
        return new Vec3(-fwd.z * r1 + fwd.x * f2, u2 + settled, fwd.x * r1 + fwd.z * f2);
    }

    public Vec3 onHullPoint(double right, double up, double forward) {
        return this.position().add(this.onHull(right, up, forward));
    }

    public float[] laidOnHull(float bearing, float elevation) {
        Vec3 d = Vec3.directionFromRotation(-elevation, bearing);
        Vec3 h = this.toHull(this.position().add(d)).subtract(this.toHull(this.position()));
        return new float[]{
            (float)(Mth.atan2(h.x, h.z) * 180.0F / (float)Math.PI), (float)(Mth.atan2(h.y, Math.sqrt(h.x * h.x + h.z * h.z)) * 180.0F / (float)Math.PI)
        };
    }

    public Vec3 toHull(Vec3 world) {
        double p = this.suspension.pitch;
        double r = this.suspension.roll;
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        double settled = this.suspension.started() ? this.suspension.heave - this.getY() : 0.0;
        double dx = world.x - this.getX();
        double dz = world.z - this.getZ();
        double u2 = world.y - this.getY() - settled;
        double r1 = -fwd.z * dx + fwd.x * dz;
        double f2 = fwd.x * dx + fwd.z * dz;
        double forward = f2 * Math.cos(p) + u2 * Math.sin(p);
        double u1 = -f2 * Math.sin(p) + u2 * Math.cos(p);
        return new Vec3(r1 * Math.cos(r) + u1 * Math.sin(r), -r1 * Math.sin(r) + u1 * Math.cos(r), forward);
    }

    protected void rock(Vec3 from, Vec3 way, double push) {
        Vec3 at = this.toHull(from);
        this.suspension.recoil(at, this.toHull(from.add(way.normalize())).subtract(at), push);
    }

    public float heaveOffset(float partialTick) {
        return !this.suspension.started()
            ? 0.0F
            : (float)(Mth.lerp(partialTick, this.suspension.heaveO, this.suspension.heave) - Mth.lerp(partialTick, this.yo, this.getY()));
    }

    public void tick() {
        super.tick();
        boolean local = this.isControlledByLocalInstance();
        if (local && !this.wasLocal) {
            this.takeOver();
        }

        this.wasLocal = local;
        if (local) {
            this.lerpSteps = 0;
            this.drive();
        } else if (this.lerpSteps > 0) {
            this.lerpPositionAndRotationStep(this.lerpSteps, this.lerpX, this.lerpY, this.lerpZ, this.lerpYRot, this.getXRot());
            this.lerpSteps--;
        }

        this.settle(local);
        if (local) {
            this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
            this.lerpX = this.getX();
            this.lerpY = this.getY();
            this.lerpZ = this.getZ();
            this.lerpYRot = this.getYRot();
        }

        this.updateParts();
        if (!Double.isNaN(this.seenX)) {
            double mx = this.getX() - this.seenX;
            double mz = this.getZ() - this.seenZ;
            boolean put = mx * mx + mz * mz > 4.0;
            this.goneX = this.goneX + ((put ? 0.0 : mx) - this.goneX) * 0.5;
            this.goneZ = this.goneZ + ((put ? 0.0 : mz) - this.goneZ) * 0.5;
        }

        this.seenX = this.getX();
        this.seenZ = this.getZ();
        if (this.level().isClientSide) {
            this.pitchO = this.pitch;
            this.rollO = this.roll;
            this.pitch = (float)Math.toDegrees(this.suspension.pitch);
            this.roll = (float)Math.toDegrees(this.suspension.roll);
            this.runningGear();
            if (this.netOff > 0) {
                this.netOff--;
            }

            ClientHooks.vehicleTick(this);
        } else {
            this.land();
            this.shove();
            if (this.covered()) {
                this.holdOff();
            }

            if (this.tickCount % 2 == 0) {
                this.crush();
            }

            this.reportMotion();
            if (this.resync > 0 && --this.resync % 3 == 0) {
                ((ServerLevel)this.level()).getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            }
        }
    }

    private void takeOver() {
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        boolean going = Math.abs(this.goneX) + Math.abs(this.goneZ) > 0.01;
        this.vx = going ? this.goneX : 0.0;
        this.vz = going ? this.goneZ : 0.0;
        this.speed = this.vx * f.x + this.vz * f.z;
        this.takenOver();
        if (!this.level().isClientSide && this.tickCount > 5) {
            this.resync = 9;
        }
    }

    protected void takenOver() {
    }

    private void land() {
        double vy = Double.isNaN(this.lastY) ? 0.0 : this.getY() - this.lastY;
        this.lastY = this.getY();
        if (vy < -0.3 && this.suspension.started() && !this.suspension.grounded()) {
            this.falling = Math.max(this.falling, -vy);
        } else {
            if (this.falling > 0.5 && !this.isWreck() && !this.isInWater()) {
                float loud = (float)Math.min(2.0, this.falling);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_BIG_FALL, SoundSource.NEUTRAL, loud, 0.55F);
                if (this.falling > 0.75) {
                    this.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, loud * 0.6F, 0.5F);
                    this.hurt(this.damageSources().fall(), (float)((this.falling - 0.75) * 70.0));
                }
            }

            this.falling = 0.0;
        }
    }

    protected void halt() {
        this.speed = 0.0;
        this.vx = this.vz = 0.0;
    }

    protected boolean onTracks() {
        return false;
    }

    protected boolean armoured() {
        return this.onTracks();
    }

    public float fragmentShare() {
        return this.armoured() ? 0.12F : 0.45F;
    }

    public boolean isInvulnerableTo(DamageSource source) {
        return this.armoured() && bullet(source) || super.isInvulnerableTo(source);
    }

    public static boolean bullet(DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        } else if (source.typeHolder().unwrapKey().map(k -> "tacz".equals(k.location().getNamespace())).orElse(false)) {
            return true;
        } else {
            Entity struck = source.getDirectEntity();
            return struck != null && "tacz".equals(BuiltInRegistries.ENTITY_TYPE.getKey(struck.getType()).getNamespace());
        }
    }

    private GroundVehicle.Surface surface() {
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        MutableBlockPos pos = new MutableBlockPos();
        double grip = 0.0;
        double wheels = 0.0;
        double tracks = 0.0;

        for (double along : new double[]{this.body.front() * 0.6, 0.0, -this.body.rear() * 0.6}) {
            pos.set(this.getX() + f.x * along, this.getY() - 0.25, this.getZ() + f.z * along);
            BlockState state = this.level().getBlockState(pos);
            if (state.isAir()) {
                state = this.level().getBlockState(pos.move(0, -1, 0));
            }

            GroundVehicle.Surface s = GroundVehicle.Surface.of(state);
            grip += s.grip() / 3.0;
            wheels += s.wheels() / 3.0;
            tracks += s.tracks() / 3.0;
        }

        return new GroundVehicle.Surface(grip, wheels, tracks);
    }

    private void drive() {
        double tilt = Math.max(this.body.front(), this.body.rear()) * Math.abs(Math.sin(this.suspension.pitch))
            + this.body.halfWidth() * Math.abs(Math.sin(this.suspension.roll));
        this.hullY0 = Mth.floor(this.getY() - tilt + 1.1) - 1;
        this.hullY1 = Mth.floor(this.getY() + tilt + this.body.roof());
        this.hullCacheOn = true;

        try {
            this.driveTick();
        } finally {
            this.hullCacheOn = false;
            this.hullTerrain.clear();
            this.hullEntities = null;
            this.hullEntitiesBox = null;
        }
    }

    private void driveTick() {
        float throttle = 0.0F;
        float turn = 0.0F;
        boolean brake = false;
        if (this.level().isClientSide && this.controller() != null && !this.isWreck()) {
            float[] in = ClientHooks.driverInput();
            throttle = in[0];
            turn = in[1];
            brake = in[2] > 0.0F;
        } else if (!this.level().isClientSide && this.controller() == null && !this.isWreck()) {
            throttle = this.autoThrottle;
            turn = this.autoTurn;
        }

        if (!this.canDrive()) {
            if (this.level().isClientSide && throttle != 0.0F && this.tickCount - this.netHinted > 40 && this.whyNotDriving() != null) {
                this.netHinted = this.tickCount;
                ClientHooks.hint(this.whyNotDriving());
            }

            throttle = 0.0F;
        }

        if (this.netted()) {
            if (this.level().isClientSide && (throttle != 0.0F || turn != 0.0F) && this.tickCount - this.netHinted > 40) {
                this.netHinted = this.tickCount;
                ClientHooks.hint(Component.translatable("message.irondrone.camo_net.blocks"));
            }

            throttle = 0.0F;
            turn = 0.0F;
        }

        this.brakeHeld = brake || throttle != 0.0F && this.speed != 0.0 && Math.signum(throttle) != Math.signum(this.speed);
        double pitchDeg = Math.toDegrees(this.suspension.pitch);
        double rollDeg = Math.toDegrees(this.suspension.roll);
        double tooSteep = this.body.maxClimb() + 2.0;
        double[] over = this.suspension.started() ? this.suspension.overhang() : null;
        if (over != null && (Math.abs(pitchDeg) > 12.0 || Math.abs(rollDeg) > 12.0 || !this.suspension.grounded())) {
            Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
            double wx = -f.z * over[0] + f.x * over[1];
            double wz = f.x * over[0] + f.z * over[1];
            double len = Math.hypot(wx, wz);
            if (len > 1.0E-6) {
                boolean off = !this.groundUnderMiddle();
                this.offX = (off ? 1 : -1) * wx / len * 0.15;
                this.offZ = (off ? 1 : -1) * wz / len * 0.15;
                this.offTicks = off ? 16 : 1;
            }
        }

        boolean overEdge = this.offTicks > 0;
        boolean sliding = overEdge
            || this.suspension.started() && this.suspension.grounded() && (Math.abs(pitchDeg) > tooSteep || Math.abs(rollDeg) > tooSteep);
        if (Math.abs(this.vx) + Math.abs(this.vz) < 0.002) {
            this.vx = this.vz = 0.0;
        }

        if (this.escapeWait > 0) {
            this.escapeWait--;
        }

        if (this.crashGap > 0) {
            this.crashGap--;
        }

        if (throttle != 0.0F
            || turn != 0.0F
            || this.speed != 0.0
            || this.vx != 0.0
            || this.vz != 0.0
            || !this.atRest()
            || sliding
            || !this.isWreck()
                && this.escapeWait <= 0
                && (this.wasWedged || this.tickCount % 20 == 0 && this.hullBlocked(this.getX(), this.getZ(), this.getYRot()))) {
            GroundVehicle.Body b = this.body;
            GroundVehicle.Surface under = this.surface();
            double top = this.topSpeed() * (this.onTracks() ? under.tracks() : under.wheels());
            if (throttle > 0.0F) {
                this.speed = this.speed + (this.speed < 0.0 ? b.brake() : b.accel() * top * (1.0 - this.speed / (b.maxForward() * top)));
            } else if (throttle < 0.0F) {
                this.speed = this.speed - (this.speed > 0.0 ? b.brake() : b.accel() * top * 0.7 * (1.0 + this.speed / (b.maxReverse() * top)));
            } else {
                this.speed = Math.signum(this.speed) * Math.max(0.0, Math.abs(this.speed) * b.coast() - b.drag());
            }

            if (brake) {
                this.speed *= 0.85;
            }

            if (this.isInWater()) {
                this.speed *= 0.9;
            }

            boolean grounded = this.suspension.grounded() || !this.suspension.started();
            if (grounded && this.suspension.started()) {
                this.speed = this.speed - 0.012 * Math.sin(this.suspension.pitch);
            }

            if (Math.abs(this.speed) < 0.002) {
                this.speed = 0.0;
            }

            float yaw = this.getYRot();
            Vec3 was = Vec3.directionFromRotation(0.0F, yaw);
            double going = this.vx * was.x + this.vz * was.z;
            float turned = this.turn(turn, this.onTracks() ? this.speed : going, grounded) * (float)(0.35 + 0.65 * under.grip());
            float most = (float)Math.toDegrees((this.onTracks() ? 0.0145 : 0.017) * (0.35 + 0.65 * under.grip()) / Math.max(Math.abs(going), 0.05));
            float heading = yaw - Mth.clamp(turned, -most, most);
            if (heading != yaw) {
                double scrub = (this.onTracks() ? 0.12 : 0.03) * Math.abs(heading - yaw) * (float) (Math.PI / 180.0) * under.grip();
                this.speed = this.speed - Math.signum(this.speed) * Math.min(Math.abs(this.speed), scrub);
            }

            Vec3 fwd = Vec3.directionFromRotation(0.0F, heading);
            double lon = this.vx * fwd.x + this.vz * fwd.z;
            double lat = this.vz * fwd.x - this.vx * fwd.z;
            double hold = grounded ? under.grip() * (this.onTracks() ? 0.022 : 0.02) : (this.suspension.rests() ? 0.03 : 0.0);
            double target = grounded ? this.speed : (this.suspension.rests() ? 0.0 : lon);
            lon += Mth.clamp(target - lon, -hold, hold);
            lat -= Mth.clamp(lat, -hold * 1.35, hold * 1.35);
            double dx = fwd.x * lon - fwd.z * lat;
            double dz = fwd.z * lon + fwd.x * lat;
            double stuck = this.intrusion(this.getX(), this.getZ(), yaw, false);
            boolean wedged = stuck > 0.0;
            this.wasWedged = wedged;
            boolean touched = wedged;
            double wayX = Double.NaN;
            double wayZ = 0.0;
            if (wedged) {
                this.leastStuck = Math.min(this.leastStuck, stuck);
                boolean driven = dx != 0.0 || dz != 0.0 || heading != yaw;
                if (driven) {
                    if (this.intrusion(this.getX() + dx, this.getZ() + dz, heading, false) > this.leastStuck + 2.5) {
                        heading = yaw;
                        dz = 0.0;
                        dx = 0.0;
                        this.speed *= 0.5;
                    }
                } else {
                    Vec3 out = this.escapeWait <= 0 && !this.isWreck() ? this.wayOut(stuck, yaw) : null;
                    if (out == null) {
                        this.escapeWait = 10;
                        dz = 0.0;
                        dx = 0.0;
                    } else {
                        dx = out.x;
                        dz = out.z;
                    }
                }
            } else {
                this.leastStuck = Double.MAX_VALUE;
                if (heading != yaw && this.hullBlocked(this.getX() + dx, this.getZ() + dz, heading)) {
                    Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(0.08 * (lon > 0.0 ? -1 : 1));
                    if (!this.hullBlocked(this.getX() + back.x, this.getZ() + back.z, heading)) {
                        dx = back.x;
                        dz = back.z;
                    } else if (!this.hullBlocked(this.getX() - back.x, this.getZ() - back.z, heading)) {
                        dx = -back.x;
                        dz = -back.z;
                    } else {
                        heading = yaw;
                        this.turnBlocked();
                        fwd = Vec3.directionFromRotation(0.0F, yaw);
                        dx = fwd.x * lon;
                        dz = fwd.z * lon;
                    }
                }

                if ((dx != 0.0 || dz != 0.0) && this.hullBlocked(this.getX() + dx, this.getZ() + dz, heading)) {
                    double nz;
                    double nx;
                    if (Math.abs(dx) > 0.02 && !this.hullBlocked(this.getX() + dx, this.getZ(), heading)) {
                        nx = 0.0;
                        nz = Math.signum(dz);
                    } else if (Math.abs(dz) > 0.02 && !this.hullBlocked(this.getX(), this.getZ() + dz, heading)) {
                        nx = Math.signum(dx);
                        nz = 0.0;
                    } else {
                        double l = Math.hypot(dx, dz);
                        nx = dx / l;
                        nz = dz / l;
                    }

                    double closing = dx * nx + dz * nz;
                    double tx = dx - nx * closing;
                    double tz = dz - nz * closing;
                    double ahead = dx * fwd.x + dz * fwd.z;
                    GroundVehicle other = this.vehicleIn(this.getX() + dx, this.getZ() + dz, heading);
                    if (!this.touching) {
                        this.crashed(nx, nz, closing);
                    }

                    touched = true;
                    double back = other == null ? -0.2 : (this.mass() - 0.25 * other.mass()) / (this.mass() + other.mass());
                    double slide = Math.hypot(tx, tz);
                    double keep = slide < 1.0E-6 ? 0.0 : Math.max(0.0, slide - 0.5 * closing) / slide;
                    tx *= keep;
                    tz *= keep;
                    double t = this.contact(nx * closing, nz * closing, heading);
                    dx = nx * closing * t;
                    dz = nz * closing * t;
                    if (!this.hullBlocked(this.getX() + dx + tx, this.getZ() + dz + tz, heading)) {
                        dx += tx;
                        dz += tz;
                    }

                    wayX = tx + nx * closing * back;
                    wayZ = tz + nz * closing * back;
                    if (Math.abs(ahead) > 1.0E-4) {
                        this.speed = this.speed * Mth.clamp((wayX * fwd.x + wayZ * fwd.z) / ahead, -0.2, 1.0);
                    }
                }
            }

            this.touching = touched;
            if (this.pitchClimbBlocked(dx, dz, b)) {
                dz = 0.0;
                dx = 0.0;
                wayX = Double.NaN;
            }

            this.vx = dx;
            this.vz = dz;
            if (!Double.isNaN(wayX)) {
                this.vx = wayX;
                this.vz = wayZ;
            }

            double pivot = this.pivotBack();
            if (pivot != 0.0 && heading != yaw) {
                Vec3 now = Vec3.directionFromRotation(0.0F, heading);
                double sx = (now.x - was.x) * pivot;
                double sz = (now.z - was.z) * pivot;
                if (wedged
                    ? this.intrusion(this.getX() + dx + sx, this.getZ() + dz + sz, heading, false) <= stuck
                    : !this.hullBlocked(this.getX() + dx + sx, this.getZ() + dz + sz, heading)) {
                    dx += sx;
                    dz += sz;
                }
            }

            Vec3 aheadx = Vec3.directionFromRotation(0.0F, yaw);
            if (sliding) {
                double sx;
                double sz;
                if (overEdge) {
                    sx = this.offX;
                    sz = this.offZ;
                    this.offTicks--;
                } else {
                    double down = Math.abs(pitchDeg) > tooSteep ? -Math.signum(pitchDeg) * 0.04 : 0.0;
                    double aside = Math.abs(rollDeg) > tooSteep ? -Math.signum(rollDeg) * 0.04 : 0.0;
                    sx = aheadx.x * down - aheadx.z * aside;
                    sz = aheadx.z * down + aheadx.x * aside;
                }

                if (wedged
                    ? this.intrusion(this.getX() + dx + sx, this.getZ() + dz + sz, heading, false) <= stuck
                    : !this.hullBlocked(this.getX() + dx + sx, this.getZ() + dz + sz, heading)) {
                    dx += sx;
                    dz += sz;
                }
            }

            this.setYRot(heading);
            this.setPos(this.getX() + dx, this.getY(), this.getZ() + dz);
            this.setDeltaMovement(dx, 0.0, dz);
            this.driven(yaw, heading);
        } else {
            this.parked();
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    private boolean pitchClimbBlocked(double dx, double dz, GroundVehicle.Body b) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, this.getYRot());
        return Math.toDegrees(this.suspension.pitch) * Math.signum(dx * ahead.x + dz * ahead.z) > b.maxClimb();
    }

    private boolean groundUnderMiddle() {
        MutableBlockPos pos = new MutableBlockPos();
        int x = Mth.floor(this.getX());
        int z = Mth.floor(this.getZ());
        int y = Mth.floor(this.getY() + 0.5);

        for (int down = 0; down < 4; down++) {
            if (!this.level().getBlockState(pos.set(x, y - down, z)).getCollisionShape(this.level(), pos).isEmpty()) {
                return true;
            }
        }

        return false;
    }

    protected boolean canDrive() {
        return true;
    }

    @Nullable
    protected Component whyNotDriving() {
        return null;
    }

    protected double topSpeed() {
        return 1.0;
    }

    protected abstract float turn(float var1, double var2, boolean var4);

    protected double pivotBack() {
        return 0.0;
    }

    protected abstract boolean atRest();

    protected void parked() {
    }

    protected void turnBlocked() {
    }

    protected void driven(float yaw, float heading) {
    }

    public boolean hullBlocked(double x, double z, float yaw) {
        return this.intrusion(x, z, yaw, true) > 0.0;
    }

    private double intrusion(double x, double z, float yaw, boolean any) {
        float a = yaw * (float) (Math.PI / 180.0);
        double fx = -Mth.sin(a);
        double fz = Mth.cos(a);
        double rx = -fz;
        double rz = fx;
        double front = this.body.front() - 0.05;
        double rear = this.body.rear() - 0.05;
        double half = this.body.halfWidth() - 0.05;
        double roof = this.body.roof();
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;

        for (double f : new double[]{front, -rear}) {
            for (double r : new double[]{-half, half}) {
                double cx = x + fx * f + rx * r;
                double cz = z + fz * f + rz * r;
                minX = Math.min(minX, cx);
                maxX = Math.max(maxX, cx);
                minZ = Math.min(minZ, cz);
                maxZ = Math.max(maxZ, cz);
            }
        }

        double base = this.getY();
        double sinP = Math.sin(this.suspension.pitch);
        double sinR = Math.sin(this.suspension.roll);
        double into = 0.0;
        Level level = this.level();

        for (int bx = Mth.floor(minX); bx <= Mth.floor(maxX); bx++) {
            for (int bz = Mth.floor(minZ); bz <= Mth.floor(maxZ); bz++) {
                double ox = bx + 0.5 - x;
                double oz = bz + 0.5 - z;
                double f = Mth.clamp(ox * fx + oz * fz, -rear, front);
                double r = Mth.clamp(ox * rx + oz * rz, -half, half);
                double under = base + f * sinP + r * sinR;
                double low = under + 1.1;
                double high = under + roof;
                double[] boxes = this.columnBoxes(level, bx, bz, Mth.floor(low) - 1, Mth.floor(high));

                for (int i = 0; i < boxes.length; i += 6) {
                    if (boxes[i + 1] > low
                        && boxes[i] < high
                        && overlaps(x, z, fx, fz, rx, rz, front, rear, half, boxes[i + 2], boxes[i + 3], boxes[i + 4], boxes[i + 5])) {
                        if (any) {
                            return 1.0;
                        }

                        into += Math.min(boxes[i + 1], high) - Math.max(boxes[i], low);
                    }
                }
            }
        }

        AABB around = new AABB(minX, base - 1.0, minZ, maxX, base + roof + 1.0, maxZ);

        for (Entity e : this.hullNeighbours(level, around)) {
            if (!e.isRemoved()) {
                AABB b = e.getBoundingBox();
                if (b.maxY > base + 0.3 && b.minY < base + roof && overlaps(x, z, fx, fz, rx, rz, front, rear, half, b.minX, b.minZ, b.maxX, b.maxZ)) {
                    if (any) {
                        return 1.0;
                    }

                    into++;
                }
            }
        }

        return into;
    }

    private double[] columnBoxes(Level level, int bx, int bz, int y0, int y1) {
        if (this.hullCacheOn && y0 >= this.hullY0 && y1 <= this.hullY1) {
            long key = ChunkPos.asLong(bx, bz);
            double[] boxes = (double[])this.hullTerrain.get(key);
            if (boxes == null) {
                boxes = solidBoxes(level, bx, bz, this.hullY0, this.hullY1);
                this.hullTerrain.put(key, boxes);
            }

            return boxes;
        } else {
            return solidBoxes(level, bx, bz, y0, y1);
        }
    }

    private static double[] solidBoxes(Level level, int bx, int bz, int y0, int y1) {
        MutableBlockPos pos = new MutableBlockPos();
        double[] out = NO_BOXES;
        int n = 0;

        for (int by = y0; by <= y1; by++) {
            BlockState state = level.getBlockState(pos.set(bx, by, bz));
            if (!state.isAir() && !crushable(state)) {
                VoxelShape shape = state.getCollisionShape(level, pos);
                if (!shape.isEmpty()) {
                    if (shape == Shapes.block()) {
                        out = grow(out, n);
                        out[n++] = by;
                        out[n++] = by + 1;
                        out[n++] = bx;
                        out[n++] = bz;
                        out[n++] = bx + 1;
                        out[n++] = bz + 1;
                    } else {
                        for (AABB box : shape.toAabbs()) {
                            out = grow(out, n);
                            out[n++] = by + box.minY;
                            out[n++] = by + box.maxY;
                            out[n++] = bx + box.minX;
                            out[n++] = bz + box.minZ;
                            out[n++] = bx + box.maxX;
                            out[n++] = bz + box.maxZ;
                        }
                    }
                }
            }
        }

        return n == out.length ? out : Arrays.copyOf(out, n);
    }

    private static double[] grow(double[] boxes, int used) {
        return used + 6 <= boxes.length ? boxes : Arrays.copyOf(boxes, Math.max(24, boxes.length * 2));
    }

    private List<Entity> hullNeighbours(Level level, AABB around) {
        if (!this.hullCacheOn) {
            return level.getEntities(this, around, this::inTheWay);
        } else {
            AABB box = this.hullEntitiesBox;
            if (this.hullEntities == null
                || box == null
                || around.minX < box.minX
                || around.minZ < box.minZ
                || around.maxX > box.maxX
                || around.maxZ > box.maxZ
                || around.minY < box.minY
                || around.maxY > box.maxY) {
                this.hullEntitiesBox = box = around.inflate(2.0, 0.0, 2.0);
                this.hullEntities = level.getEntities(this, box, this::inTheWay);
            }

            return this.hullEntities;
        }
    }

    private boolean inTheWay(Entity e) {
        return e.canBeCollidedWith() && !HullPart.of(e, this) && !this.hasPassenger(e) && !(e instanceof GuidedMunition) && !(e instanceof MunitionPart);
    }

    public static boolean crushable(BlockState state) {
        int id = Block.getId(state);
        byte[] known = crushableKnown;
        if (id >= 0 && id < known.length && known[id] != 0) {
            return known[id] > 0;
        } else {
            boolean crushed = crushes(state);
            if (id >= 0) {
                if (id >= known.length) {
                    known = Arrays.copyOf(known, Math.max(id + 1, Block.BLOCK_STATE_REGISTRY.size()));
                    crushableKnown = known;
                }

                known[id] = (byte)(crushed ? 1 : -1);
            }

            return crushed;
        }
    }

    public static void forgetCrushable() {
        crushableKnown = new byte[0];
    }

    private static boolean crushes(BlockState state) {
        return state.is(BlockTags.LEAVES)
            || state.is(BlockTags.WOODEN_FENCES)
            || state.is(BlockTags.FENCE_GATES)
            || state.is(Blocks.GLASS_PANES)
            || state.is(BlockTags.SAPLINGS)
            || state.is(BlockTags.FLOWER_POTS)
            || state.is(net.minecraft.world.level.block.Blocks.CACTUS)
            || state.is(net.minecraft.world.level.block.Blocks.BAMBOO)
            || state.is(net.minecraft.world.level.block.Blocks.COBWEB)
            || state.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)
            || state.is(net.minecraft.world.level.block.Blocks.SCAFFOLDING);
    }

    private double contact(double dx, double dz, float yaw) {
        double free = 0.0;
        double blocked = 1.0;

        for (int i = 0; i < 5; i++) {
            double t = (free + blocked) / 2.0;
            if (this.hullBlocked(this.getX() + dx * t, this.getZ() + dz * t, yaw)) {
                blocked = t;
            } else {
                free = t;
            }
        }

        return free;
    }

    public double mass() {
        return (this.body.front() + this.body.rear()) * 2.0 * this.body.halfWidth() * Math.min(this.body.roof(), 3.0) * (this.onTracks() ? 1.8 : 1.0);
    }

    @Nullable
    private GroundVehicle vehicleIn(double x, double z, float yaw) {
        float a = yaw * (float) (Math.PI / 180.0);
        double fx = -Mth.sin(a);
        double fz = Mth.cos(a);
        double rx = -fz;
        double rz = fx;
        double front = this.body.front() - 0.05;
        double rear = this.body.rear() - 0.05;
        double half = this.body.halfWidth() - 0.05;
        double reach = Math.max(front, rear) + half;
        double base = this.getY();
        AABB around = new AABB(x - reach, base - 1.0, z - reach, x + reach, base + this.body.roof() + 1.0, z + reach);

        for (Entity e : this.level().getEntities(this, around, ex -> !HullPart.of(ex, this) && !this.hasPassenger(ex))) {
            GroundVehicle v = e instanceof GroundVehicle g
                ? g
                : (e instanceof HullPart<?> part && part.getParent() instanceof GroundVehicle owner ? owner : null);
            AABB b = e.getBoundingBox();
            if (v != null
                && v != this
                && b.maxY > base + 0.3
                && b.minY < base + this.body.roof()
                && overlaps(x, z, fx, fz, rx, rz, front, rear, half, b.minX, b.minZ, b.maxX, b.maxZ)) {
                return v;
            }
        }

        return null;
    }

    private void crashed(double ux, double uz, double closing) {
        if (!(closing < 0.1) && this.crashGap <= 0 && !this.isWreck()) {
            this.crashGap = 8;
            if (!this.level().isClientSide) {
                this.crash(ux, uz, closing);
            } else {
                this.jolt(ux, uz, closing);
                Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
                double bearing = Math.atan2(-ux * f.z + uz * f.x, ux * f.x + uz * f.z);
                int way = Math.floorMod((int)Math.round(bearing / (Math.PI / 8)), 16);
                int hard = Mth.clamp((int)Math.round(closing * 10.0), 1, 15);
                ClientHooks.crashed(this.getId(), (byte)(way << 4 | hard));
            }
        }
    }

    public void crashReported(byte arg) {
        int a = arg & 255;
        double bearing = (a >> 4) * Math.PI / 8.0;
        double closing = Math.min((a & 15) * 0.1, this.body.maxForward() * 1.5 + 0.2);
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        double c = Math.cos(bearing);
        double s = Math.sin(bearing);
        this.crash(f.x * c - f.z * s, f.z * c + f.x * s, closing);
    }

    private void crash(double ux, double uz, double closing) {
        if (this.tickCount - this.lastCrash >= 6 && !this.isWreck()) {
            this.lastCrash = this.tickCount;
            GroundVehicle other = this.vehicleIn(this.getX() + ux * 0.5, this.getZ() + uz * 0.5, this.getYRot());
            Vec3 at = this.edge(ux, uz);
            float loud = (float)Mth.clamp(0.6 + closing * 2.0, 0.6, 2.5);
            this.level()
                .playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.NEUTRAL, loud, 0.55F + this.random.nextFloat() * 0.15F);
            if (closing > 0.25) {
                this.level().playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, loud * 0.5F, 0.5F);
                this.level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_BIG_FALL, SoundSource.NEUTRAL, loud, 0.6F);
            }

            double share = 1.0;
            if (other != null && !other.isRemoved()) {
                double m = this.mass();
                double mo = other.mass();
                share = 2.0 * mo / (m + mo);
                other.struck(ux, uz, closing * m * 1.25 / (m + mo), closing > 0.25 ? (closing - 0.25) * 50.0 * 2.0 * m / (m + mo) : 0.0);
            }

            this.jolt(ux, uz, closing);
            this.level().broadcastEntityEvent(this, this.joltEvent(ux, uz, closing, false));
            if (closing > 0.25) {
                this.hurt(this.damageSources().flyIntoWall(), (float)((closing - 0.25) * 50.0 * share));
            }
        }
    }

    private void struck(double ux, double uz, double give, double harm) {
        if (this.isControlledByLocalInstance()) {
            this.vx += ux * give;
            this.vz += uz * give;
        }

        this.jolt(-ux, -uz, give);
        this.level().broadcastEntityEvent(this, this.joltEvent(-ux, -uz, give, true));
        if (harm > 0.0) {
            this.hurt(this.damageSources().flyIntoWall(), (float)harm);
        }
    }

    private Vec3 edge(double ux, double uz) {
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        double along = ux * f.x + uz * f.z;
        double across = -ux * f.z + uz * f.x;
        double reach = Math.min(
            Math.abs(along) < 0.001 ? 1.0E9 : (along > 0.0 ? this.body.front() : this.body.rear()) / Math.abs(along),
            Math.abs(across) < 0.001 ? 1.0E9 : this.body.halfWidth() / Math.abs(across)
        );
        return this.position().add(ux * reach, 1.0, uz * reach);
    }

    private void jolt(double cx, double cz, double closing) {
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        float bearing = (float)Math.toDegrees(Math.atan2(-cx * f.z + cz * f.x, cx * f.x + cz * f.z));
        this.suspension.kick(bearing, -Math.min(0.05, closing * 0.08));
    }

    private byte joltEvent(double cx, double cz, double closing, boolean thrown) {
        Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
        double bearing = Math.atan2(-cx * f.z + cz * f.x, cx * f.x + cz * f.z);
        int way = Math.floorMod((int)Math.round(bearing / (Math.PI / 8)), 16);
        int hard = closing < 0.2 ? 0 : (closing < 0.45 ? 1 : (closing < 0.8 ? 2 : 3));
        return (byte)(-128 + (thrown ? 64 : 0) + way * 4 + hard);
    }

    public void handleEntityEvent(byte id) {
        if (id >= 0) {
            super.handleEntityEvent(id);
        } else {
            int e = id + 128;
            double bearing = (e >> 2 & 15) * Math.PI / 8.0;
            double hard = JOLTS[e & 3];
            Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
            double c = Math.cos(bearing);
            double s = Math.sin(bearing);
            double cx = f.x * c - f.z * s;
            double cz = f.z * c + f.x * s;
            if ((e & 64) != 0) {
                if (this.isControlledByLocalInstance()) {
                    this.vx -= cx * hard;
                    this.vz -= cz * hard;
                }

                this.jolt(cx, cz, hard);
            } else {
                if (!this.isControlledByLocalInstance()) {
                    this.jolt(cx, cz, hard);
                }

                Vec3 at = this.edge(cx, cz);

                for (int i = 0; i < 4 + 6 * (e & 3); i++) {
                    this.level()
                        .addParticle(
                            ParticleTypes.CRIT,
                            at.x + this.random.nextGaussian() * 0.3,
                            at.y + this.random.nextDouble() * 0.8 - 0.3,
                            at.z + this.random.nextGaussian() * 0.3,
                            -cx * 0.3 + this.random.nextGaussian() * 0.15,
                            0.15 + this.random.nextDouble() * 0.2,
                            -cz * 0.3 + this.random.nextGaussian() * 0.15
                        );
                }

                if ((e & 3) >= 2) {
                    for (int i = 0; i < 6; i++) {
                        this.level()
                            .addParticle(
                                ParticleTypes.POOF,
                                at.x + this.random.nextGaussian() * 0.4,
                                at.y + this.random.nextDouble() * 0.6 - 0.4,
                                at.z + this.random.nextGaussian() * 0.4,
                                0.0,
                                0.04,
                                0.0
                            );
                    }
                }
            }
        }
    }

    @Nullable
    private Vec3 wayOut(double stuck, float yaw) {
        for (double reach : ESCAPE_REACH) {
            Vec3 best = null;
            double least = stuck;

            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8.0;
                double ox = Math.cos(a) * reach;
                double oz = Math.sin(a) * reach;
                double in = this.intrusion(this.getX() + ox, this.getZ() + oz, yaw, false);
                if (in < least - 1.0E-6) {
                    least = in;
                    best = new Vec3(ox, 0.0, oz);
                }
            }

            if (best != null) {
                return best.length() > 0.2 ? best.normalize().scale(0.2) : best;
            }
        }

        return null;
    }

    private void crush() {
        if (this.rolling() && !this.isWreck()) {
            float a = this.getYRot() * (float) (Math.PI / 180.0);
            double fx = -Mth.sin(a);
            double fz = Mth.cos(a);
            double rx = -fz;
            double rz = fx;
            double front = this.body.front();
            double rear = this.body.rear();
            double half = this.body.halfWidth();
            double roof = this.body.roof();
            double reach = Math.max(front, rear) + half;
            double base = this.getY();
            MutableBlockPos pos = new MutableBlockPos();

            for (int bx = Mth.floor(this.getX() - reach); bx <= Mth.floor(this.getX() + reach); bx++) {
                for (int bz = Mth.floor(this.getZ() - reach); bz <= Mth.floor(this.getZ() + reach); bz++) {
                    if (overlaps(this.getX(), this.getZ(), fx, fz, rx, rz, front, rear, half, bx, bz, bx + 1, bz + 1)) {
                        for (int by = Mth.floor(base); by <= Mth.floor(base + roof); by++) {
                            BlockState state = this.level().getBlockState(pos.set(bx, by, bz));
                            if (!state.isAir() && crushable(state)) {
                                this.level().destroyBlock(pos, true, this);
                            }
                        }
                    }
                }
            }
        }
    }

    public boolean fitsHere() {
        return !this.hullBlocked(this.getX(), this.getZ(), this.getYRot()) && this.suspension.standsOn(this, 1.1);
    }

    private static boolean overlaps(
        double x, double z, double fx, double fz, double rx, double rz, double front, double rear, double half, double x0, double z0, double x1, double z1
    ) {
        double mid = (front - rear) / 2.0;
        double length = (front + rear) / 2.0;
        double dx = (x0 + x1) / 2.0 - (x + fx * mid);
        double dz = (z0 + z1) / 2.0 - (z + fz * mid);
        double hx = (x1 - x0) / 2.0;
        double hz = (z1 - z0) / 2.0;
        return Math.abs(dx) <= hx + Math.abs(fx) * length + Math.abs(rx) * half
            && Math.abs(dz) <= hz + Math.abs(fz) * length + Math.abs(rz) * half
            && Math.abs(dx * fx + dz * fz) <= length + hx * Math.abs(fx) + hz * Math.abs(fz)
            && Math.abs(dx * rx + dz * rz) <= half + hx * Math.abs(rx) + hz * Math.abs(rz);
    }

    protected abstract boolean rolling();

    private void holdOff() {
        for (LivingEntity e : this.level()
            .getEntitiesOfClass(
                LivingEntity.class, this.getBoundingBoxForCulling().inflate(3.0, 0.0, 3.0), ex -> ex.isAlive() && !ex.isPassenger() && !(ex instanceof Player)
            )) {
            double deep = 0.0;
            double ox = 0.0;
            double oz = 0.0;

            for (HullPart<GroundVehicle> part : this.parts) {
                AABB b = part.getBoundingBox();
                double dx = e.getX() - Mth.clamp(e.getX(), b.minX, b.maxX);
                double dz = e.getZ() - Mth.clamp(e.getZ(), b.minZ, b.maxZ);
                double off = Math.sqrt(dx * dx + dz * dz);
                double in = (b.maxY - e.getY()) / 1.6 - off;
                if (off > 0.001 && in > deep) {
                    deep = in;
                    ox = dx / off;
                    oz = dz / off;
                }
            }

            if (deep > 0.45) {
                Vec3 v = e.getDeltaMovement();
                double out = Math.min(0.2, 0.05 + 0.2 * (deep - 0.45));
                double now = v.x * ox + v.z * oz;
                if (now < out) {
                    e.setDeltaMovement(v.x + ox * (out - now), v.y, v.z + oz * (out - now));
                }
            }
        }
    }

    private void shove() {
        if (this.rolling() && !this.isWreck()) {
            Vec3 f = Vec3.directionFromRotation(0.0F, this.getYRot());
            double rx = -f.z;
            double rz = f.x;
            double half = this.body.halfWidth();

            for (LivingEntity e : this.level()
                .getEntitiesOfClass(LivingEntity.class, this.getBoundingBoxForCulling(), ex -> ex.isAlive() && !ex.isSpectator() && !this.hasPassenger(ex))) {
                AABB b = e.getBoundingBox();
                if (!(b.maxY < this.getY() + 0.2)
                    && !(b.minY > this.getY() + this.body.roof())
                    && overlaps(this.getX(), this.getZ(), f.x, f.z, rx, rz, this.body.front(), this.body.rear(), half, b.minX, b.minZ, b.maxX, b.maxZ)) {
                    double ox = e.getX() - this.getX();
                    double oz = e.getZ() - this.getZ();
                    double side = ox * rx + oz * rz;
                    double w = e.getBbWidth() / 2.0F;
                    double way = side >= 0.0 ? 1.0 : -1.0;
                    double out = half + w - Math.abs(side);
                    if (!this.level().noCollision(e, b.move(rx * way * (out + 0.1), 0.0, rz * way * (out + 0.1)))) {
                        way = -way;
                        out = half + w + Math.abs(side);
                    }

                    double push = Math.min(0.6, 0.15 + out * 0.3) + Math.abs(this.groundSpeed()) * 0.5;
                    e.push(rx * way * push, 0.05, rz * way * push);
                    double v = this.speed();
                    if (Math.abs(v) > 0.2 && (ox * f.x + oz * f.z) * v > 0.0) {
                        Player by = this.controller();
                        e.hurt(by != null ? this.damageSources().playerAttack(by) : this.damageSources().flyIntoWall(), (float)((Math.abs(v) - 0.2) * 40.0));
                        e.push(f.x * v * 0.6, 0.1 + Math.abs(v) * 0.25, f.z * v * 0.6);
                    }

                    e.hurtMarked = true;
                }
            }
        }
    }

    protected AABB makeBoundingBox() {
        return new AABB(this.getX() - 0.5, this.getY() + 1.0, this.getZ() - 0.5, this.getX() + 0.5, this.getY() + this.getBbHeight(), this.getZ() + 0.5);
    }

    public boolean isPushedByFluid() {
        return false;
    }

    private void reportMotion() {
        if (!this.reported) {
            this.reported = true;
            this.lastX = this.getX();
            this.lastZ = this.getZ();
            this.lastYaw = this.getYRot();
        }

        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        double moved = (this.getX() - this.lastX) * fwd.x + (this.getZ() - this.lastZ) * fwd.z;
        this.report(moved, Mth.wrapDegrees(this.getYRot() - this.lastYaw));
        this.lastX = this.getX();
        this.lastZ = this.getZ();
        this.lastYaw = this.getYRot();
    }

    protected abstract void report(double var1, float var3);

    private void settle(boolean local) {
        double v = this.isWreck() ? 0.0 : Mth.clamp(this.speed(), -1.0, 1.0);
        this.accel = this.accel + (Mth.clamp(v - this.lastSpeed, -0.05, 0.05) - this.accel) * 0.35;
        this.lastSpeed = v;
        double turned = Mth.clamp(Mth.wrapDegrees(this.getYRot() - this.lastHeading), -5.0F, 5.0F) * (float) (Math.PI / 180.0);
        this.lastHeading = this.getYRot();
        this.suspension.tick(this, Math.abs(this.accel) < 1.0E-4 ? 0.0 : this.accel, Math.abs(v * turned) < 1.0E-5 ? 0.0 : v * turned, local);
        if (local && this.suspension.heave != this.getY()) {
            this.setDeltaMovement(this.getDeltaMovement().x, this.suspension.heave - this.getY(), this.getDeltaMovement().z);
            this.setPos(this.getX(), this.suspension.heave, this.getZ());
        }

        this.setOnGround(this.suspension.rests());
        this.verticalCollisionBelow = this.suspension.rests();
        this.settled(local);
    }

    protected void settled(boolean local) {
    }

    protected abstract void runningGear();

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpSteps = 3;
    }

    @Nullable
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        return null;
    }

    protected GroundVehicle.SeatSpot[] seatSpots() {
        return NO_SEAT_SPOTS;
    }

    protected boolean seatFree(int seat) {
        return true;
    }

    public int clickedSeat(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 from = this.toHull(eye);
        Vec3 to = this.toHull(eye.add(player.getViewVector(1.0F).scale(6.0)));
        int seat = -1;
        double best = Double.MAX_VALUE;

        for (GroundVehicle.SeatSpot spot : this.seatSpots()) {
            double at = hit(spot.box(), from, to);
            if (at < best && this.seatFree(spot.seat())) {
                best = at;
                seat = spot.seat();
            }
        }

        return seat;
    }

    protected static double hit(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) ? 0.0 : box.clip(from, to).map(p -> p.distanceTo(from)).orElse(Double.MAX_VALUE);
    }

    public boolean isMultipartEntity() {
        return true;
    }

    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) {
            for (int i = 0; i < this.parts.length; i++) {
                this.parts[i].setId(id + i + 1);
            }
        }
    }

    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        if (this.parts != null) {
            this.updateParts();
        }
    }

    private static Suspension.Contact[] withEdges(Suspension.Contact[] contacts, GroundVehicle.Body body) {
        List<Suspension.Contact> all = new ArrayList<>(List.of(contacts));

        for (double forward : new double[]{body.front() - 0.4, 0.0, -body.rear() + 0.4}) {
            for (double right : new double[]{-body.halfWidth(), body.halfWidth()}) {
                all.add(Suspension.Contact.edge(right, forward, 0.3));
                all.add(Suspension.Contact.edge(right, forward, body.height()));
            }
        }

        return all.toArray(Suspension.Contact[]::new);
    }

    protected int lying() {
        return 0;
    }

    private void layOut(int lying) {
        this.laidOut = lying;
        double h = this.suspension.massHeight;
        double top = this.body.height();
        double half = this.body.halfWidth();

        for (int i = 0; i < this.hullParts; i++) {
            int col = i % 2;
            if (lying != 0 && lying != 2) {
                double from = lying > 0 ? -h : h - top;
                double across = from + top * (col == 0 ? 0.25 : 0.75);
                this.parts[i].place(across, h - half, (float)Math.max(this.rowLength, top / 2.0), (float)(2.0 * half));
            } else {
                this.parts[i].place((col == 0 ? -0.5 : 0.5) * half, lying == 0 ? 0.0 : 2.0 * h - top, (float)Math.max(this.rowLength, half), (float)top);
            }
        }
    }

    private void updateParts() {
        if (this.lying() != this.laidOut) {
            this.layOut(this.lying());
        }

        float yaw = (byte)Mth.floor(this.getYRot() * 256.0F / 360.0F) * 360.0F / 256.0F;
        Vec3 f = Vec3.directionFromRotation(0.0F, yaw);
        if (this.parts.length > this.hullParts) {
            this.placeExtraParts(this.parts, this.hullParts);
        }

        for (HullPart<GroundVehicle> part : this.parts) {
            Vec3 p = this.position().add(-f.z * part.right + f.x * part.forward, part.up, f.x * part.right + f.z * part.forward);
            part.setOldPosAndRot();
            part.setPos(p.x, p.y, p.z);
        }
    }

    protected void placeExtraParts(HullPart<GroundVehicle>[] parts, int from) {
    }

    public Vec3[] headlamps() {
        return NO_LAMPS;
    }

    public Vec3[] taillamps() {
        return NO_LAMPS;
    }

    @Nullable
    public Vec3 exhaust() {
        return null;
    }

    public Vec3 exhaustDirection() {
        return new Vec3(0.0, 1.0, 0.0);
    }

    public float engineTone() {
        return 1.0F;
    }

    public boolean pulling() {
        return this.accel > 0.0015;
    }

    public boolean lightsOn() {
        return !this.isWreck() && (this.controller() != null || this.rolling() || previewLights) ? this.dark() : false;
    }

    private boolean dark() {
        return dark(this);
    }

    public static boolean dark(Entity e) {
        long time = e.level().getDayTime() % 24000L;
        return time > 12500L && time < 23500L
            || e.level().isThundering()
            || e.level().getBrightness(LightLayer.SKY, BlockPos.containing(e.getX(), e.getY() + 2.0, e.getZ())) < 10;
    }

    public boolean braking() {
        if (this.isWreck()) {
            return false;
        } else {
            return this.isControlledByLocalInstance()
                ? this.brakeHeld && this.controller() != null
                : Math.abs(this.speed()) > 0.01 && this.accel * Math.signum(this.speed()) < -0.018;
        }
    }

    public boolean reversing() {
        return !this.isWreck() && this.speed() < -0.01;
    }

    public boolean searchlightOn() {
        return false;
    }

    public boolean dashLit() {
        return !this.isWreck() && !this.getPassengers().isEmpty() && (this.dark() || previewLights);
    }

    @Override
    public void lights(LightSource.Sink sink) {
        if (this.lightsOn() && this.headlamps().length != 0) {
            Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
            Vec3 lamp = this.headlamps()[0];
            sink.add(this.position().add(this.onHull(0.0, lamp.y, lamp.z)), 9);
            Vec3 nose = this.position().add(fwd.scale(this.body.front()));
            sink.add(nose.add(fwd.scale(3.0)).add(0.0, 1.0, 0.0), 13);
            sink.add(nose.add(fwd.scale(8.0)).add(0.0, 1.2, 0.0), 12);
            sink.add(nose.add(fwd.scale(13.0)).add(0.0, 1.5, 0.0), 10);
        }
    }

    public boolean canCollideWith(Entity entity) {
        return !HullPart.of(entity, this) && super.canCollideWith(entity);
    }

    public boolean isPickable() {
        return !this.isRemoved() && this.lying() == 0;
    }

    public boolean canBeCollidedWith() {
        return this.lying() == 0;
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 768.0 * getViewScale();
        return distance < range * range;
    }

    public AABB getBoundingBoxForCulling() {
        double reach = this.cullReach();
        AABB b = this.getBoundingBox();
        return new AABB(b.minX - reach, b.minY - 2.5, b.minZ - reach, b.maxX + reach, Math.max(b.maxY + 2.5, this.getY() + this.cullTop()), b.maxZ + reach);
    }

    protected double cullReach() {
        return Math.max(this.body.front(), this.body.rear()) + 1.0;
    }

    protected double cullTop() {
        return this.getBbHeight() + 2.5;
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.isWreck()) {
            tag.putLong("WreckAge", this.wreckAge());
        }

        if (this.netted()) {
            tag.putBoolean("CamoNet", true);
        }

        if (!this.markings.isEmpty()) {
            tag.put("Markings", this.markings.save());
        }

        if (this instanceof Trailer.Carrier c) {
            tag.putFloat("TrailerBend", c.trailer().bend());
        }
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("WreckAge")) {
            this.entityData.set(DATA_WRECKED, this.level().getGameTime() - tag.getLong("WreckAge"));
        }

        this.entityData.set(DATA_NET, tag.getBoolean("CamoNet"));
        this.setMarkings(Markings.load(tag.getCompound("Markings")));
        if (this instanceof Trailer.Carrier c && tag.contains("TrailerBend")) {
            c.trailer().restore(tag.getFloat("TrailerBend"));
        }
    }

    public record Body(
        double front,
        double rear,
        double halfWidth,
        float height,
        int rows,
        double roof,
        double maxForward,
        double maxReverse,
        double accel,
        double brake,
        double coast,
        double drag,
        double maxClimb
    ) {
    }

    protected record SeatSpot(int seat, AABB box) {
    }

    public record SeenSeat(Vec3 hip, float turn, float scale) {
        public SeenSeat(Vec3 hip, float turn) {
            this(hip, turn, 1.0F);
        }
    }

    public record Surface(double grip, double wheels, double tracks) {
        public static final GroundVehicle.Surface FIRM = new GroundVehicle.Surface(1.0, 1.0, 1.0);
        public static final GroundVehicle.Surface EARTH = new GroundVehicle.Surface(0.85, 0.85, 1.0);
        public static final GroundVehicle.Surface SAND = new GroundVehicle.Surface(0.7, 0.65, 0.9);
        public static final GroundVehicle.Surface MUD = new GroundVehicle.Surface(0.5, 0.55, 0.8);
        public static final GroundVehicle.Surface SNOW = new GroundVehicle.Surface(0.45, 0.7, 0.9);
        public static final GroundVehicle.Surface ICE = new GroundVehicle.Surface(0.12, 1.0, 0.95);

        public static GroundVehicle.Surface of(BlockState state) {
            if (state.getBlock().getFriction() > 0.9) {
                return ICE;
            } else if (state.is(BlockTags.SNOW)) {
                return SNOW;
            } else if (state.is(net.minecraft.world.level.block.Blocks.MUD)
                || state.is(net.minecraft.world.level.block.Blocks.CLAY)
                || state.is(net.minecraft.world.level.block.Blocks.FARMLAND)
                || state.is(BlockTags.SOUL_SPEED_BLOCKS)) {
                return MUD;
            } else if (state.is(BlockTags.SAND)
                || state.is(net.minecraft.world.level.block.Blocks.GRAVEL)
                || state.is(net.minecraft.world.level.block.Blocks.SUSPICIOUS_GRAVEL)) {
                return SAND;
            } else {
                return !state.is(BlockTags.DIRT) && !state.is(BlockTags.LEAVES) ? FIRM : EARTH;
            }
        }
    }
}
