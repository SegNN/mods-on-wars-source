package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.item.TabletLink;
import com.irondrone.mission.KillLog;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModComponents;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class GuidedMunition extends Entity implements GeoEntity, LightSource {
    public static final byte EVENT_DETONATE = 80;
    public static final byte EVENT_WING_RIGHT_OFF = 81;
    public static final byte EVENT_WING_LEFT_OFF = 82;
    public static final byte EVENT_HIT = 83;
    public static final byte EVENT_LAUNCH = 84;
    public static final byte EVENT_GRAZE = 85;
    public static final byte EVENT_IGNITE = 86;
    public static final byte EVENT_SHOT_APART = 87;
    public static final byte EVENT_CRASH = 88;
    public static final byte EVENT_CRASH_BLAST = 89;
    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(GuidedMunition.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_WING_RIGHT = SynchedEntityData.defineId(GuidedMunition.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_WING_LEFT = SynchedEntityData.defineId(GuidedMunition.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(GuidedMunition.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SHOT_APART = SynchedEntityData.defineId(GuidedMunition.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_JAM = SynchedEntityData.defineId(GuidedMunition.class, EntityDataSerializers.BYTE);
    private static final int MAX_FLIGHT_TICKS = 18000;
    private static final TagKey<EntityType<?>> FOREIGN_AA = TagKey.create(
        Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("superbwarfare", "aa_missile")
    );
    private static final double FOREIGN_SEEN = 64.0;
    private static final double FOREIGN_CONE = 30.0;
    private static final double FOREIGN_TURN = 12.0;
    private static final double FOREIGN_FUSE = 3.5;
    private static final float FOREIGN_NEAR_MISS = 0.45F;
    private static final Map<Integer, Vec3> FOREIGN_WIDE = new HashMap<>();
    private static final Map<Integer, Integer> FOREIGN_CHASE = new HashMap<>();
    private static final float WARHEAD_HARM = 1.5F;
    private static final ExplosionDamageCalculator WARHEAD = new WarheadBlast(1.5F);
    private static final double DELAY_FUZE = 2.5;
    private static final float IN_BUILDING = 1.5F;
    private static final float BUILDING_HOLDS = 0.22F;
    private static final ExplosionDamageCalculator WARHEAD_IN_BUILDING = new WarheadBlast(1.0F, 0.22F, true);
    private static final float AIR_BURST_CHANCE = 0.7F;
    private static final float CRUISE_BURST_CHANCE = 0.9F;
    private static final float BULLET_BURST_CHANCE = 0.25F;
    private static final float DUD_CHANCE = 0.35F;
    private static final float CRASH_FLARE = 1.5F;
    public static final float HIT_FLARE = 2.5F;
    public static final Set<GuidedMunition> TRACKED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<UUID> GONE = Collections.newSetFromMap(new LinkedHashMap<UUID, Boolean>() {
        @Override
        protected boolean removeEldestEntry(Entry<UUID, Boolean> eldest) {
            return this.size() > 1024;
        }
    });
    private static List<GuidedMunition> airborne = List.of();
    private static long airborneTick = Long.MIN_VALUE;
    private final MunitionPart[] parts;
    private final MunitionChunkLoader chunks = new MunitionChunkLoader(this);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 target = Vec3.ZERO;
    private boolean targetGuessed;
    @Nullable
    private BlockPos ownAim;
    private final List<Vec3> route = new ArrayList<>();
    private int routeIndex;
    private double altitude;
    @Nullable
    private UUID owner;
    @Nullable
    private Entity launcher;
    private int stateTicks;
    private int flightTicks;
    private double speed;
    private int rotating;
    private double stripY;
    private boolean climbingOut;
    private Vec3 launchHeading = Vec3.ZERO;
    private double outClimb = Double.NaN;
    @Nullable
    private Vec3 station;
    private Vec3 navError = Vec3.ZERO;
    private Vec3 drift = Vec3.ZERO;
    private int wideTurn;
    private double cruiseLevel = Double.NaN;
    private double cruiseAim;
    private double entryClimb;
    private int levelTicks;
    private int heldTicks;
    private boolean rising;
    private boolean gliding;
    private boolean glidePlanned;
    private double glideFrom = 1.0;
    private double glideTop;
    private int glidePlanAt;
    private double glideSlope = Double.NaN;
    private double glideFillet;
    private double glideBend;
    private double glideBase;
    private double glideRiseFrom;
    private double glideRiseTo;
    private boolean overshot;
    private int roundTicks;
    private Vec3 spin = Vec3.ZERO;
    @Nullable
    private Vec3 strike;
    private boolean strikePicked;
    private boolean scanFresh;
    private long scanAt;
    @Nullable
    private LevelChunk scanChunk;
    private int scanMade;
    private float bodyHealth;
    private float wingRightHealth;
    private float wingLeftHealth;
    private int fallSide;
    private int lastRound = -1;
    private long lastRoundTick = Long.MIN_VALUE;
    @Nullable
    private GuidedMunition.PartDef lastRoundPart;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYRot;
    private double lerpXRot;
    private float roll;
    private float rollO;
    private float nose = Float.NaN;
    private float noseO;
    @Nullable
    public Object clientEngineSound;
    private Vec3 drawnOffset = Vec3.ZERO;
    private Vec3 drawnOffsetO = Vec3.ZERO;
    private int traceTicks;
    private Vec3 seenVel = Vec3.ZERO;
    private int landWait;
    private boolean landless;
    private static final int LAND_WAIT = 200;
    private static final double NEAR_MARK = 16.0;
    private static final double BLAST_LAND = 16.0;
    private long markHeld = Long.MIN_VALUE;
    @Nullable
    private UUID markTicket;
    private static final double LIFTOFF = 0.3;
    private static final double RUN_ACCEL = 0.0032;
    private static final int SPOOL_TICKS = 30;
    private static final int ROTATE_TICKS = 16;
    private static final float ROTATE_PITCH = 4.0F;
    private static final double CLIMB_OUT = 0.16;
    private static final double GEAR_UP = 8.0;
    private static final float WIDE_TURN = 1.5F;
    private static final float WIDE_TURN_ALIGNED = 6.0F;
    private static final int WIDE_TURN_TICKS = 200;
    private static final int CLIMB_EASE = 40;
    public static final double CRUISE_FLOOR = 120.0;
    private static final float NOSE_EASE = 0.55F;
    private static final float NOSE_RATE = 18.0F;
    public static final int DROP_TICKS = 18;
    private static final double DROP_PUSH = 0.15;
    private static final double DROP_GRAVITY = 0.045;
    private static final double DROP_DRAG = 0.992;
    private static final double WINGED_SINK = 0.35;
    private static final double WINGED_DAMPING = 0.94;
    private int dropAge;
    private int litAge;
    private static final int RUN_UP_TICKS = 70;
    private static final double FREE_PUSH = 0.16;
    private static final double FREE_GRAVITY = 0.0245;
    private static final double FREE_DRAG = 0.0012;
    private static final double FREE_WING_DRAG = 0.0028;
    private static final double FREE_SINK = 0.16;
    private static final double FREE_CATCH = 0.075;
    private static final float FREE_NOD = 0.7F;
    private static final float FREE_YAW = 0.25F;
    private static final float FREE_ROLL = 0.6F;
    private static final int FREE_FINS = 7;
    private static final int FREE_WINGS_FROM = 10;
    private static final int FREE_WINGS_OUT = 25;
    private static final int FREE_LOW_FROM = 18;
    private static final int FREE_LOW = 36;
    private float nodding;
    private float yawing;
    private float rolling;
    @Nullable
    private Vec3 loose;
    private boolean wasHung;
    private Vec3 hungWay = Vec3.ZERO;
    private static final double DRAWN_KEPT = 0.72;
    private static final double LOOSE_KEPT = 0.93;
    private double drawnKept = 0.72;
    private static final double TURN_RADIUS = 40.0;
    private static final double TURN_EASE = 7.0;
    private double commandedYaw = Double.NaN;
    private static final double DIVE_SWING = 1.1;
    private static final double DIVE_GENTLEST = 0.05;
    private static final double DIVE_HARDEST = 4.0;
    private static final double PILOT_TURN = 4.0;
    private static final double LOITER_TURN = 1.6;
    private static final double RUN_UNDER = 0.3;
    private static final double RUN_ROUND = 16.0;
    private static final double RUN_SINK = 2.0;
    private static final int ROUND_TICKS = 20;
    private static final double THRUST = 0.1;
    private static final double WEIGHT = 0.03;
    private static final double SLOWEST = 0.6;
    private static final double FASTEST = 1.15;
    private static final double BOOST_EASE = 0.25;
    private static final double BANK_PULL = 0.1;
    private static final double BANK_PER_SPEED = 0.25;
    private static final float BANK_MOST = 60.0F;
    private static final double POP_BASE = 70.0;
    private static final double POP_PER_SPEED = 7.0;
    private static final double POP_LOWEST = 90.0;
    private static final double POP_HIGHEST = 200.0;
    private static final double POP_LEAST = 15.0;
    private static final double POP_CLIMB = 0.35;
    private static final double POP_EASE = 10.0;
    private static final double POP_TURN = 0.5;
    private static final double FACING = Math.toRadians(45.0);
    private static final double CRUISE_DIVE = 50.0;
    private static final double GLIDE_LEVEL = 0.05;
    private static final double GLIDE_SLOPE_BASE = 0.32;
    private static final double GLIDE_SLOPE_RAISE = 1.06;
    private static final double GLIDE_SLOPE_LEAST = 0.1;
    private static final double GLIDE_SLOPE_MOST = 5.67;
    private static final double GLIDE_FAR = 150.0;
    private static final double GLIDE_ROOM = 50.0;
    private static final double GLIDE_LOOK = 5.0;
    private static final double GLIDE_LOOK_SHARE = 0.15;
    private static final double GLIDE_RISE_STEP = 6.0;
    private static final double GLIDE_RISE_MOST = 60.0;
    private static final double GLIDE_RISE_SLOPE = 0.3;
    private static final double GLIDE_COMFORT = 2.0;
    private static final double GLIDE_TIGHTEN = 0.75;
    private static final double GLIDE_LOCK_SHARE = 0.16;
    private static final double GLIDE_LOCK_MIN = 14.0;
    private static final double GLIDE_LOCK_MAX = 55.0;
    private static final double GLIDE_WIDE_SHARE = 0.75;
    private static final double GLIDE_CLEAR = 6.0;
    private static final double GLIDE_CLEAR_SLOPE = 0.2;
    private static final double GLIDE_SHORT = 12.0;
    private static final double GLIDE_STEP = 8.0;
    private static final double GLIDE_HANDOVER = 2.0;
    private static final double GLIDE_EASE = 1.2;
    private static final double GLIDE_CLIMB = 0.4;
    private static final int GLIDE_REPLAN = 10;
    private static final int GLIDE_SLOPE_TRIES = 48;
    private static final double GLIDE_NEAR = 8.0;
    private static final double GLIDE_REACH = 1536.0;
    private static final double GLIDE_MID = 512.0;
    private static final double GLIDE_FINE = 128.0;
    private static final double GLIDE_SIDE = 1.5;
    private static final double GLIDE_LOW = 1.5;
    private static final double STEEP_TURN = 6.0;
    private static final double STEEP_ROOM = 1.3;
    private static final double STEEP_AHEAD = 2.0;
    private static final int FACADE_REACH = 12;
    private static final int FACADE_LEAST = 7;
    private static final double FACADE_FROM = 1200.0;
    private static final float ROOF_SHARE = 0.25F;
    private static final float ROOF_SHARE_LOW = 0.95F;
    private static final int FACADE_LOW = 14;
    private static final int FACADE_TALL = 30;
    private static final int FACADE_CLEAR = 40;
    private static final double FACADE_OPEN = 0.45;
    private static final int RUN_SENT = 25;
    private static final double DRIFT = 0.4;
    private static final double MOST_DRIFT = 220.0;
    private static final int PILOT_HOLD = 10;
    @Nullable
    protected Vec3 pilot;
    @Nullable
    protected Vec3 pilotAt;
    protected long pilotUntil;
    private static final double MIDAIR_CLOSING = 0.25;
    private static final double WING_SOLID = 0.7;
    private static final int JET_CLEAR = 60;
    private static final double BORE_PATH = 6.0;
    private static final int DIVE_TICKS_MAX = 400;
    private static final float DIRECT_HIT = 12.0F;
    private static final double FOREIGN_REACH = 4.0;
    private int struckId = -1;
    private boolean downLogged;
    @Nullable
    private Entity hurtBy;
    @Nullable
    private Entity setOffBy;
    private static final int LOOK_NEAR = 12;
    private static final int LOOK_FAR = 40;
    private static final int LOOK_LEAD = 7;
    private static final double LOOK_LEAST = 320.0;
    private static final double LOOK_ASIDE = 2.0;
    private static final double CLIMB_EARLY = 0.12;
    private static final double HOLD_BAND = 3.0;
    private static final int HOLD_TICKS = 60;
    private static final double SINK_SHARE = 0.006;
    private static final double SINK_LEAST = 0.04;
    private static final double SINK_MOST = 0.3;
    private static final double LEVEL_EASE = 0.2;
    private static final int LEVEL_ENTRY = 15;
    private static final double LEVEL_GAIN = 0.04;
    private static final double OUT_GAIN = 0.02;
    private static final double OUT_DONE = 0.5;
    private final MutableBlockPos groundPos = new MutableBlockPos();
    private long watchedAt = Long.MIN_VALUE;
    private boolean watchedNow;
    private int orphanOf = -1;

    public static boolean gone(UUID munition) {
        return GONE.contains(munition);
    }

    @Nullable
    public static GuidedMunition find(ServerLevel level, UUID munition) {
        if (level.getEntity(munition) instanceof GuidedMunition m) {
            return m;
        } else {
            for (GuidedMunition m : TRACKED) {
                if (m.level() == level && !m.isRemoved() && m.getUUID().equals(munition)) {
                    return m;
                }
            }

            return null;
        }
    }

    public static List<GuidedMunition> airborne(Level level) {
        long now = level.getGameTime();
        if (now != airborneTick) {
            airborneTick = now;
            airborne = TRACKED.stream().filter(m -> !m.isRemoved() && m.isFlying() && m.getState() != GuidedMunition.State.FALLING).toList();
        }

        return airborne.stream().filter(m -> m.level() == level).toList();
    }

    protected GuidedMunition(EntityType<? extends GuidedMunition> type, Level level) {
        super(type, level);
        List<GuidedMunition.PartDef> defs = this.partDefs();
        this.parts = new MunitionPart[defs.size()];

        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i] = new MunitionPart(this, defs.get(i));
        }

        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.bodyHealth = this.spec().bodyHealth();
        this.wingRightHealth = this.wingLeftHealth = this.spec().wingHealth();
    }

    public abstract GuidedMunition.Spec spec();

    public boolean jetEngine() {
        return false;
    }

    public double exhaustBack() {
        return 1.9;
    }

    public double exhaustUp() {
        return 0.0;
    }

    public boolean rocketLaunch() {
        return true;
    }

    protected boolean runwayTakeoff() {
        return false;
    }

    public boolean groundLaunch() {
        return this.runwayTakeoff();
    }

    private double runPush(int tick) {
        return this.spec().cruiseSpeed() * 0.0032 * Math.min(1.0, (tick + 1) / 30.0);
    }

    public int runwayLength() {
        double liftoff = this.spec().cruiseSpeed() * 0.3;
        double v = 0.05;
        double run = 0.0;

        for (int t = 0; v < liftoff && t < 1000; t++) {
            v += this.runPush(t);
            run += v;
        }

        return (int)Math.ceil(run + liftoff * 16.0 / 2.0) + 4;
    }

    public boolean runwayClear(Vec3 from, Vec3 dir) {
        Level level = this.level();
        BlockPos start = BlockPos.containing(from.x, from.y + 0.5, from.z);

        for (int i = 0; i < 3 && level.getBlockState(start.below()).getCollisionShape(level, start.below()).isEmpty(); i++) {
            start = start.below();
        }

        int y = start.getY();
        Vec3 flat = new Vec3(dir.x, 0.0, dir.z).normalize();
        Vec3 side = new Vec3(-flat.z, 0.0, flat.x);

        for (int d = 0; d <= this.runwayLength(); d++) {
            for (int s = -1; s <= 1; s++) {
                Vec3 p = from.add(flat.scale(d)).add(side.scale(s));
                BlockPos feet = BlockPos.containing(p.x, y, p.z);
                if (!MunitionChunkLoader.loaded(level, feet)) {
                    return false;
                }

                BlockPos below = feet.below();
                BlockState under = level.getBlockState(below);
                if (under.getCollisionShape(level, below).isEmpty() || !under.getFluidState().isEmpty()) {
                    return false;
                }

                for (int up = 0; up < 3; up++) {
                    BlockPos at = feet.above(up);
                    if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    protected double loiterRadius() {
        return 0.0;
    }

    protected int loiterTicks() {
        return 0;
    }

    protected int maxFlightTicks() {
        return 18000;
    }

    protected double minAltitude() {
        return this.cruiseMissile() ? 120.0 : 50.0;
    }

    @Nullable
    public UUID ownerId() {
        return this.owner;
    }

    public Vec3 target() {
        return this.target;
    }

    protected abstract List<GuidedMunition.PartDef> partDefs();

    protected abstract Item item();

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_STATE, (byte)GuidedMunition.State.IDLE.ordinal());
        builder.define(DATA_WING_RIGHT, (byte)GuidedMunition.WingState.OK.ordinal());
        builder.define(DATA_WING_LEFT, (byte)GuidedMunition.WingState.OK.ordinal());
        builder.define(DATA_ROLL, 0.0F);
        builder.define(DATA_SHOT_APART, false);
        builder.define(DATA_JAM, (byte)0);
    }

    public boolean shotApart() {
        return (Boolean)this.entityData.get(DATA_SHOT_APART);
    }

    public boolean logDown() {
        if (!this.level().isClientSide && !this.downLogged && this.isFlying() && this.getState() != GuidedMunition.State.FALLING) {
            this.downLogged = true;
            return true;
        } else {
            return false;
        }
    }

    public GuidedMunition.State getState() {
        return GuidedMunition.State.values()[Mth.clamp((Byte)this.entityData.get(DATA_STATE), 0, GuidedMunition.State.values().length - 1)];
    }

    private void setState(GuidedMunition.State state) {
        this.entityData.set(DATA_STATE, (byte)state.ordinal());
        this.stateTicks = 0;
        this.cruiseLevel = Double.NaN;
        this.rising = false;
        if (state != GuidedMunition.State.LAUNCH && state != GuidedMunition.State.CRUISE) {
            this.outClimb = Double.NaN;
        }

        if (state != GuidedMunition.State.CRUISE) {
            this.glidePlanned = false;
        }

        if (state != GuidedMunition.State.DIVE) {
            this.overshot = false;
        }
    }

    public GuidedMunition.WingState wing(GuidedMunition.PartKind side) {
        byte b = (Byte)this.entityData.get(side == GuidedMunition.PartKind.WING_RIGHT ? DATA_WING_RIGHT : DATA_WING_LEFT);
        return GuidedMunition.WingState.values()[Mth.clamp(b, 0, 2)];
    }

    private void setWing(GuidedMunition.PartKind side, GuidedMunition.WingState state) {
        this.entityData.set(side == GuidedMunition.PartKind.WING_RIGHT ? DATA_WING_RIGHT : DATA_WING_LEFT, (byte)state.ordinal());
    }

    public boolean isIdle() {
        return this.getState() == GuidedMunition.State.IDLE;
    }

    @Override
    public void lights(LightSource.Sink sink) {
        if (this.isFlying()) {
            double cy = this.spec().centerY();
            boolean jet = this.jetEngine();
            if (this.getState() == GuidedMunition.State.LAUNCH && this.rocketLaunch()) {
                sink.add(this.localToWorld(0.0, cy, jet ? -1.9 : -1.5, 0.0F), 14);
            } else if (jet && this.getState() != GuidedMunition.State.FALLING && this.engineRunning()) {
                sink.add(this.localToWorld(0.0, cy, -1.9, 0.0F), 8);
            }

            if (this.getState() == GuidedMunition.State.FALLING
                && (
                    this.wing(GuidedMunition.PartKind.WING_RIGHT) == GuidedMunition.WingState.OFF
                        || this.wing(GuidedMunition.PartKind.WING_LEFT) == GuidedMunition.WingState.OFF
                )) {
                sink.add(this.localToWorld(0.0, cy, 0.0, 0.0F), 11);
            }
        }
    }

    public boolean isFlying() {
        GuidedMunition.State s = this.getState();
        return s != GuidedMunition.State.IDLE && s != GuidedMunition.State.DETONATED;
    }

    public float drawnPitch(float partialTick) {
        if (this.getVehicle() instanceof GuidedMunition carrier) {
            return carrier.drawnPitch(partialTick);
        } else if (this.isPassenger()) {
            return Mth.lerp(partialTick, this.xRotO, this.getXRot());
        } else {
            return Float.isNaN(this.nose) ? Mth.lerp(partialTick, this.xRotO, this.getXRot()) : Mth.lerp(partialTick, this.noseO, this.nose);
        }
    }

    private void easeNose() {
        if (!Float.isNaN(this.nose) && !this.isPassenger()) {
            this.noseO = this.nose;
            this.nose = this.nose + Mth.clamp((this.getXRot() - this.nose) * 0.55F, -18.0F, 18.0F);
        } else {
            this.nose = this.noseO = this.getXRot();
        }
    }

    public float getRoll(float partialTick) {
        return Mth.lerp(partialTick, this.rollO, this.roll);
    }

    public void bankWith(float bank) {
        this.roll = bank;
    }

    public void bankWith(float bank, float bankO) {
        this.roll = bank;
        this.rollO = bankO;
    }

    private float syncedRoll() {
        return (Float)this.entityData.get(DATA_ROLL);
    }

    public float bank() {
        return this.syncedRoll();
    }

    public void standIn(Vec3 at, float yaw, float pitch, float bank, GuidedMunition.State state) {
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        this.rollO = this.roll;
        this.setPos(at.x, at.y, at.z);
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.easeNose();
        this.roll = bank;
        this.entityData.set(DATA_STATE, (byte)state.ordinal());
        this.ages();
        this.tickCount++;
    }

    public void launch(Vec3 target, Player launcher) {
        this.launch(List.of(), target, this.spec().cruiseHeight(), launcher.getUUID());
    }

    public void launch(List<Vec3> route, Vec3 target, double altitude, @Nullable UUID launcher) {
        this.station = this.position();
        this.route.clear();
        this.route.addAll(route);
        this.routeIndex = 0;
        this.altitude = Math.max(altitude, this.minAltitude());
        this.target = target;
        this.targetGuessed = false;
        this.owner = launcher;
        if (this.getVehicle() instanceof LaunchRail rail) {
            rail.fire(this);
        } else {
            if (this.runwayTakeoff() && !this.isPassenger()) {
                if (this.runwayClear(this.position(), this.forwardFlat())) {
                    this.takeoff();
                    return;
                }

                this.tell(Component.translatable("message.irondrone.runway.blocked", new Object[]{this.runwayLength()}));
            }

            this.start(this.launchDirection());
        }
    }

    private void tell(Component text) {
        if (this.owner != null && this.level() instanceof ServerLevel server) {
            Player var5 = server.getPlayerByUUID(this.owner);
            if (var5 instanceof Player) {
                var5.displayClientMessage(text, true);
            }
        }
    }

    private void takeoff() {
        this.flightTicks = 0;
        this.speed = 0.05;
        this.rotating = 0;
        this.stripY = this.getY();
        this.setDeltaMovement(Vec3.ZERO);
        this.setXRot(0.0F);
        this.setState(GuidedMunition.State.TAKEOFF);
        if (this.level() instanceof ServerLevel server) {
            TRACKED.add(this);
            this.chunks.update(server);
        }
    }

    private void tickTakeoff() {
        GuidedMunition.Spec sp = this.spec();
        this.speed = Math.min(this.speed + this.runPush(this.stateTicks), sp.cruiseSpeed() * 0.8);
        if (this.speed >= sp.cruiseSpeed() * 0.3) {
            this.rotating++;
        }

        boolean off = this.rotating > 8;
        Vec3 fwd = this.forwardFlat();
        double climb = 0.0;
        if (off) {
            double t = Mth.clamp((this.rotating - 8) / 40.0, 0.0, 1.0);
            climb = Math.max(0.16 * t * t * (3.0 - 2.0 * t), this.clearing(fwd, this.stripY));
        }

        double vy = off ? this.speed * climb : -0.08;
        Vec3 v = new Vec3(fwd.x * this.speed, vy, fwd.z * this.speed);
        this.move(MoverType.SELF, v);
        if (this.horizontalCollision) {
            if (!off) {
                this.abortTakeoff();
            } else {
                this.setState(GuidedMunition.State.LAUNCH);
            }
        } else {
            this.setDeltaMovement(v);
            float nose = Math.min(this.rotating / 16.0F, 1.0F) * 4.0F;
            this.setXRot(-(nose + (float)Math.toDegrees(Math.atan(climb))));
            this.bankToward(0.0F, 0.2F);
            double ground = this.level().getHeight(Types.MOTION_BLOCKING, this.getBlockX(), this.getBlockZ());
            if (off && this.getY() - ground > 8.0) {
                this.climbingOut = true;
                this.setState(GuidedMunition.State.LAUNCH);
            }
        }
    }

    private double clearing(Vec3 fwd, double floor) {
        double need = 0.0;

        for (int d = 4; d <= 32; d += 4) {
            BlockPos at = BlockPos.containing(this.getX() + fwd.x * d, this.getY(), this.getZ() + fwd.z * d);
            if (MunitionChunkLoader.loaded(this.level(), at)) {
                double top = this.level().getHeight(Types.MOTION_BLOCKING, at.getX(), at.getZ());
                if (top > floor + 0.5) {
                    need = Math.max(need, (top + 1.5 - this.getY()) / d);
                }
            }
        }

        return Math.min(need, 0.45);
    }

    private void abortTakeoff() {
        this.speed = 0.0;
        this.setDeltaMovement(Vec3.ZERO);
        this.setXRot(0.0F);
        this.setState(GuidedMunition.State.IDLE);
        if (this.level() instanceof ServerLevel server) {
            TRACKED.remove(this);
            this.chunks.releaseAll(server);
        }

        this.tell(Component.translatable("message.irondrone.runway.aborted"));
    }

    public void leaveRail(Vec3 at, Vec3 dir, Entity launcher) {
        this.stopRiding();
        this.moveTo(
            at.x,
            at.y,
            at.z,
            (float)(Mth.atan2(-dir.x, dir.z) * 180.0F / (float)Math.PI),
            (float)(-Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * 180.0F / (float)Math.PI)
        );
        this.launcher = launcher;
        this.start(dir);
    }

    public void launchAloft(List<Vec3> route, Vec3 target, double altitude, @Nullable UUID launcher) {
        this.route.clear();
        this.route.addAll(route);
        this.routeIndex = 0;
        this.altitude = Math.max(altitude, this.minAltitude());
        this.target = target;
        this.targetGuessed = false;
        this.owner = launcher;
        this.setPos(this.getX(), this.aloftY(this.getX(), this.getY(), this.getZ(), this.altitude), this.getZ());
        Vec3 nav = route.isEmpty() ? target : route.get(0);
        Vec3 dir = new Vec3(nav.x - this.getX(), 0.0, nav.z - this.getZ());
        dir = dir.lengthSqr() > 1.0E-6 ? dir.normalize() : this.forwardFlat();
        this.flightTicks = 0;
        this.speed = this.spec().cruiseSpeed();
        this.setDeltaMovement(dir.scale(this.speed));
        this.faceVelocity();
        this.setState(GuidedMunition.State.CRUISE);
        if (this.level() instanceof ServerLevel server) {
            TRACKED.add(this);
            this.chunks.update(server);
        }
    }

    public double aloftY(double x, double y, double z, double altitude) {
        double ground = this.level() instanceof ServerLevel server
            ? MunitionChunkLoader.groundNow(server, Mth.floor(x), Mth.floor(z))
            : this.level().getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
        return Math.min(Math.max(y, ground + Math.max(altitude, this.minAltitude())), (double)(this.level().getMaxBuildHeight() - 4));
    }

    protected int dropTicks() {
        return 18;
    }

    protected int wingsOutAt() {
        return Integer.MAX_VALUE;
    }

    protected double dropDrag() {
        return 0.992;
    }

    public int dropAge() {
        return this.dropAge;
    }

    public int litAge() {
        return this.litAge;
    }

    private void ages() {
        GuidedMunition.State s = this.getState();
        if (s == GuidedMunition.State.DROP) {
            this.dropAge++;
            this.litAge = 0;
        } else {
            if (s != GuidedMunition.State.CRUISE) {
                this.litAge = 0;
            } else if (this.dropAge > 0 && this.fallsFree()) {
                this.litAge = 1;
            } else if (this.litAge > 0 && ++this.litAge > 70) {
                this.litAge = 0;
            }

            this.dropAge = 0;
        }
    }

    public float spool() {
        if (this.litAge <= 0) {
            return 1.0F;
        } else {
            float t = Math.min(1.0F, this.litAge / 70.0F);
            return t * t * (3.0F - 2.0F * t);
        }
    }

    public boolean fallsFree() {
        return false;
    }

    private static double smooth(double t) {
        double c = Mth.clamp(t, 0.0, 1.0);
        return c * c * (3.0 - 2.0 * c);
    }

    private void letFall(Vec3 velocity, @Nullable Entity carrier) {
        Vec3 down = new Vec3(0.0, -1.0, 0.0);
        float side = 0.0F;
        if (carrier instanceof Su24mEntity jet) {
            down = jet.toWorld(down).subtract(jet.toWorld(Vec3.ZERO));
            side = jet.toLocal(this.position()).x < 0.0 ? -1.0F : 1.0F;
            this.entityData.set(DATA_ROLL, jet.rollNow());
        }

        this.setDeltaMovement(velocity.add(down.scale(0.16)));
        this.speed = this.getDeltaMovement().length();
        this.nodding = 0.7F;
        this.yawing = 0.25F * side;
        this.rolling = 0.6F * side;
    }

    private void tickFreeFall() {
        int open = this.stateTicks - this.wingsOutAt();
        double lift = smooth((open - 10) / 15.0);
        float fins = 0.12F + 0.88F * (float)smooth(open / 7.0);
        Vec3 v = this.getDeltaMovement();
        double keep = 0.9988 - 0.0028 * lift;
        double vy = v.y - 0.0245 * (1.0 - lift);
        vy += (-0.16 - vy) * 0.075 * lift;
        v = new Vec3(v.x * keep, vy, v.z * keep);
        this.setDeltaMovement(v);
        float along = (float)(-Mth.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z)) * 180.0F / (float)Math.PI);
        float way = (float)(Mth.atan2(-v.x, v.z) * 180.0F / (float)Math.PI);
        float damping = 0.03F + 0.2F * fins;
        this.nodding = this.nodding + ((along - this.getXRot()) * 0.03F * fins - this.nodding * damping);
        this.yawing = this.yawing + (Mth.wrapDegrees(way - this.getYRot()) * 0.03F * fins - this.yawing * damping);
        this.rolling = this.rolling + (Mth.wrapDegrees(-this.syncedRoll()) * 0.02F * fins - this.rolling * damping);
        this.setXRot(Mth.clamp(this.getXRot() + this.nodding, -85.0F, 85.0F));
        this.setYRot(this.getYRot() + this.yawing);
        this.entityData.set(DATA_ROLL, Mth.wrapDegrees(this.syncedRoll() + this.rolling));
        this.flyAndCollide();
        if (this.getState() == GuidedMunition.State.DROP && (this.stateTicks >= this.dropTicks() || open >= 18 && this.nearGround())) {
            this.speed = this.getDeltaMovement().length();
            this.setState(GuidedMunition.State.CRUISE);
            this.litAge = 1;
            this.level().broadcastEntityEvent(this, (byte)86);
        }
    }

    private boolean nearGround() {
        this.scanFresh = false;
        double ground = this.groundAt(Mth.floor(this.getX()), Mth.floor(this.getZ()));
        return !Double.isNaN(ground) && this.getY() - ground < 36.0;
    }

    private void hangingTick() {
        if (this.isPassenger()) {
            this.wasHung = this.getVehicle() instanceof Su24mEntity;
            this.hungWay = this.getVehicle() instanceof Su24mEntity jet ? jet.flightPath() : Vec3.ZERO;
            this.loose = null;
        } else if (!this.isIdle()) {
            if (this.wasHung && this.dropAge > 0 && this.fallsFree()) {
                this.loose = this.position();
            }

            this.wasHung = false;
        }
    }

    private void looseTick() {
        if (this.loose != null) {
            Vec3 way = this.getDeltaMovement().lengthSqr() < 1.0E-4 ? this.hungWay : this.getDeltaMovement();
            Vec3 at = this.loose.add(way);
            at = at.add(this.position().subtract(at).scale(Mth.clamp((this.dropAge - 16) * 0.0015, 0.0, 0.04)));
            Vec3 off = at.subtract(this.position());
            if (this.dropAge != 0 && !(off.lengthSqr() > 1600.0)) {
                this.loose = at;
                this.drawnOffset = off;
                this.drawnKept = 0.93;
            } else {
                this.loose = null;
            }
        }
    }

    public boolean wingsFolded() {
        return this.isIdle() || this.getState() == GuidedMunition.State.DROP && this.dropAge < this.wingsOutAt();
    }

    public double pylonBack() {
        return 0.365625;
    }

    public void dropFrom(GuidedMunition carrier, Vec3 target) {
        this.dropFrom(carrier, target, -1.0);
    }

    public void dropFrom(GuidedMunition carrier, Vec3 target, double altitude) {
        this.dropFrom(carrier.getDeltaMovement(), carrier.forward(), carrier.ownerId(), target, altitude);
    }

    public void dropFrom(Vec3 velocity, Vec3 forward, @Nullable UUID owner, Vec3 target, double altitude) {
        Entity carrier = this.getVehicle();
        this.stopRiding();
        this.route.clear();
        this.routeIndex = 0;
        this.altitude = Math.max(altitude > 0.0 ? altitude : this.spec().cruiseHeight(), this.minAltitude());
        this.target = target;
        this.targetGuessed = false;
        this.owner = owner;
        this.flightTicks = 0;
        if (this.fallsFree()) {
            this.letFall(velocity, carrier);
        } else {
            Vec3 v = velocity.multiply(1.0, 0.0, 1.0);
            Vec3 flat = v.lengthSqr() > 1.0E-4 ? v.normalize() : forward.multiply(1.0, 0.0, 1.0).normalize();
            this.speed = Math.max(v.length(), this.spec().cruiseSpeed() * 0.3);
            this.setDeltaMovement(flat.scale(this.speed).add(0.0, -0.15, 0.0));
            this.faceVelocity();
        }

        this.setState(GuidedMunition.State.DROP);
        if (this.level() instanceof ServerLevel server) {
            TRACKED.add(this);
            this.chunks.update(server);
        }
    }

    public boolean reroute(List<Vec3> route, Vec3 target) {
        GuidedMunition.State s = this.getState();
        if (this.isFlying()
            && s != GuidedMunition.State.TAKEOFF
            && s != GuidedMunition.State.FALLING
            && s != GuidedMunition.State.DIVE
            && s != GuidedMunition.State.DROP) {
            this.route.clear();
            this.route.addAll(route);
            this.routeIndex = 0;
            this.target = target;
            this.targetGuessed = false;
            this.strike = null;
            this.strikePicked = false;
            if (s == GuidedMunition.State.LOITER) {
                this.setState(GuidedMunition.State.CRUISE);
            }

            this.wideTurn = 200;
            return true;
        } else {
            return false;
        }
    }

    public List<Vec3> course() {
        List<Vec3> ahead = new ArrayList<>(this.route.subList(Math.min(this.routeIndex, this.route.size()), this.route.size()));
        if (this.target != null) {
            ahead.add(this.target);
        }

        return ahead;
    }

    void refreshChunks(ServerLevel server) {
        this.chunks.refresh(server);
    }

    int chunksHeld() {
        return this.chunks.held();
    }

    private void start(Vec3 dir) {
        this.flightTicks = 0;
        Vec3 flat = new Vec3(dir.x, 0.0, dir.z);
        this.launchHeading = flat.lengthSqr() > 1.0E-6 ? flat.normalize() : this.forwardFlat();
        this.outClimb = flat.lengthSqr() > 1.0E-6 ? Math.max(0.0, dir.y / flat.length()) : this.spec().launchClimb();
        this.wideTurn = 200;
        this.speed = this.launchSpeed();
        this.setDeltaMovement(dir.scale(this.speed));
        this.setState(GuidedMunition.State.LAUNCH);
        if (FlightTrace.ON) {
            FlightTrace.line(
                String.format(
                    Locale.ROOT,
                    "LAUNCH #%d %s at %.1f %.1f %.1f dir %.2f %.2f %.2f target %.1f %.1f %.1f alt %.0f route %d %s",
                    this.getId(),
                    this.getClass().getSimpleName(),
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    dir.x,
                    dir.y,
                    dir.z,
                    this.target.x,
                    this.target.y,
                    this.target.z,
                    this.altitude,
                    this.route.size(),
                    this.launcher != null ? "off " + this.launcher.getClass().getSimpleName() : "from the ground"
                )
            );
        }

        if (this.level() instanceof ServerLevel server) {
            TRACKED.add(this);
            this.chunks.update(server);
        }

        if (this.rocketLaunch()) {
            this.level().broadcastEntityEvent(this, (byte)84);
            if (this.level() instanceof ServerLevel server) {
                PacketDistributor.sendToPlayersNear(
                    server,
                    null,
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    3200.0,
                    DistantSoundPayload.droneLaunch(this.getX(), this.getY(), this.getZ()),
                    new CustomPacketPayload[0]
                );
            }
        }
    }

    public void tick() {
        if (this.level().isClientSide || MunitionChunkLoader.loaded(this.level(), this.getBoundingBox().inflate(2.0))) {
            super.tick();
        }

        if (this.level().isClientSide) {
            this.clientTick();
        } else {
            this.serverTick();
        }

        this.updateParts();
    }

    private void clientTick() {
        this.drawnOffsetO = this.drawnOffset;
        this.drawnOffset = this.drawnOffset.lengthSqr() < 1.0E-4 ? Vec3.ZERO : this.drawnOffset.scale(this.drawnKept);
        if (this.drawnOffset == Vec3.ZERO) {
            this.drawnKept = 0.72;
        }

        this.ages();
        this.rehang();
        this.hangingTick();
        if (this.isPassenger()) {
            this.lerpSteps = 0;
        } else if (!ClientHooks.flown(this) && this.lerpSteps > 0) {
            this.lerpPositionAndRotationStep(this.lerpSteps, this.lerpX, this.lerpY, this.lerpZ, this.lerpYRot, this.lerpXRot);
            this.lerpSteps--;
        }

        Vec3 moved = this.position().subtract(this.xo, this.yo, this.zo);
        if (moved.lengthSqr() > 1.0E-6) {
            this.seenVel = moved;
        }

        this.looseTick();
        this.easeNose();
        this.rollO = this.roll;
        this.roll = this.roll + Mth.wrapDegrees(this.syncedRoll() + this.sway() - this.roll) * 0.5F;
        ClientHooks.munitionTick(this);
        if (FlightTrace.ON && this.isFlying() && ++this.traceTicks <= 900) {
            FlightTrace.line(
                String.format(
                    Locale.ROOT,
                    "C %4d #%d %-7s y=%.2f x=%.2f z=%.2f pitch=%.1f yaw=%.1f%s",
                    this.traceTicks,
                    this.getId(),
                    this.getState(),
                    this.getY(),
                    this.getX(),
                    this.getZ(),
                    -this.getXRot(),
                    this.getYRot(),
                    this.isPassenger() ? " RIDING" : ""
                )
            );
        }
    }

    private void traceServer() {
        Vec3 v = this.getDeltaMovement();
        double flat = Math.sqrt(v.x * v.x + v.z * v.z);
        double tx = this.target.x - this.getX();
        double tz = this.target.z - this.getZ();
        double horiz = Math.sqrt(tx * tx + tz * tz);
        double off = !(flat < 1.0E-6) && !(horiz < 1.0E-6) ? Math.toDegrees(Math.acos(Mth.clamp((v.x * tx + v.z * tz) / (flat * horiz), -1.0, 1.0))) : 0.0;
        FlightTrace.line(
            String.format(
                Locale.ROOT,
                "S %4d #%d %-7s%s y=%.2f x=%.2f z=%.2f pitch=%.1f yaw=%.1f spd=%.2f tgt=%.0f off=%.0f above=%.1f lvl=%.1f out=%.2f wide=%d leg=%d/%d",
                this.flightTicks,
                this.getId(),
                this.getState(),
                this.rising ? " RISE" : "",
                this.getY(),
                this.getX(),
                this.getZ(),
                Math.toDegrees(Math.atan2(v.y, flat)),
                this.getYRot(),
                this.speed,
                horiz,
                off,
                this.getY() - this.target.y,
                this.cruiseLevel,
                this.outClimb,
                this.wideTurn,
                this.routeIndex,
                this.route.size()
            )
        );
    }

    private float sway() {
        GuidedMunition.State s = this.getState();
        if (this.engineRunning() && s != GuidedMunition.State.FALLING && s != GuidedMunition.State.TAKEOFF && !this.isPassenger()) {
            float t = this.tickCount + this.getId() * 37 % 200;
            return (this.jetEngine() ? 0.8F : 2.2F) * (Mth.sin(t * 0.11F) + 0.5F * Mth.sin(t * 0.27F));
        } else {
            return 0.0F;
        }
    }

    private void serverTick() {
        this.stateTicks++;
        GuidedMunition.State state = this.getState();
        if (state == GuidedMunition.State.DETONATED) {
            if (this.stateTicks > this.spec().lingerTicks()) {
                this.discard();
            }
        } else if (!this.isFlying() || state == GuidedMunition.State.FALLING || !this.foreignMissileBy()) {
            if (state == GuidedMunition.State.IDLE) {
                this.tickIdle();
            } else {
                this.holdMark((ServerLevel)this.level());
                this.settleTarget();
                if (this.waitsForLand()) {
                    return;
                }

                this.flightTicks++;
                this.chunks.update((ServerLevel)this.level());
                if (state != GuidedMunition.State.FALLING) {
                    this.jam();
                }

                if (state == GuidedMunition.State.FALLING) {
                    this.tickFalling();
                } else if (state == GuidedMunition.State.DROP) {
                    this.tickDrop();
                } else if (state == GuidedMunition.State.TAKEOFF) {
                    this.tickTakeoff();
                } else {
                    this.tickGuided(state);
                }

                if (FlightTrace.ON && this.flightTicks <= 900) {
                    this.traceServer();
                }

                if (this.flightTicks > this.maxFlightTicks() && state != GuidedMunition.State.FALLING) {
                    this.cripple();
                }
            }

            if (this.getY() < this.level().getMinBuildHeight() - 64) {
                this.discard();
            }
        }
    }

    private void tickIdle() {
        if (!this.isPassenger()) {
            Vec3 v = this.getDeltaMovement().add(0.0, -0.04, 0.0);
            this.move(MoverType.SELF, v);
            v = this.getDeltaMovement();
            this.setDeltaMovement(this.onGround() ? v.multiply(0.5, 0.0, 0.5) : v.scale(0.98));
        }
    }

    private void tickGuided(GuidedMunition.State state) {
        GuidedMunition.Spec sp = this.spec();
        if (!this.strikePicked
            && this.routeIndex >= this.route.size()
            && state != GuidedMunition.State.LAUNCH
            && (state == GuidedMunition.State.DIVE || this.loiterRadius() <= 0.0)) {
            this.pickStrike();
        }

        Vec3 target = this.mark();
        boolean onRoute = this.routeIndex < this.route.size();
        Vec3 nav = onRoute ? this.route.get(this.routeIndex).add(this.navError) : target;
        double navDx = nav.x - this.getX();
        double navDz = nav.z - this.getZ();
        if (onRoute && this.passed(navDx, navDz)) {
            this.routeIndex++;
            onRoute = this.routeIndex < this.route.size();
            nav = onRoute ? this.route.get(this.routeIndex).add(this.navError) : target;
            navDx = nav.x - this.getX();
            navDz = nav.z - this.getZ();
        }

        Vec3 toTarget = target.subtract(this.position().add(0.0, sp.centerY(), 0.0));
        double horiz = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
        double navHoriz = Math.sqrt(navDx * navDx + navDz * navDz);
        Vec3 flatToTarget = navHoriz > 0.001 ? new Vec3(navDx / navHoriz, 0.0, navDz / navHoriz) : this.forwardFlat();
        double wantSpeed = sp.cruiseSpeed();
        double turn = sp.turnRate();
        double diveReach = -1.0;
        double most = this.turnMost();
        boolean arcing = false;
        Vec3 dir = this.getDeltaMovement().lengthSqr() > 1.0E-6 ? this.getDeltaMovement().normalize() : this.forward();
        this.commandedYaw = Double.NaN;
        Vec3 flown = null;
        boolean running = false;
        double runTo = -1.0;
        Vec3 desired;
        if (state == GuidedMunition.State.LAUNCH) {
            double k = Math.min(1.0, (double)this.stateTicks / sp.launchTicks());
            Vec3 heading = !this.climbingOut && !(this.launchHeading.lengthSqr() < 1.0E-6)
                ? this.launchHeading
                : this.forwardFlat().scale(1.0 - k).add(flatToTarget.scale(k)).normalize();
            double climb = 0.16;
            if (!this.climbingOut) {
                climb = Double.isNaN(this.outClimb) ? sp.launchClimb() : Math.max(this.outClimb, this.clearing(heading, Double.NEGATIVE_INFINITY));
                climb = Math.min(climb, Math.max(0.0, this.cruiseHeightAhead() - this.getY()) * 0.02);
            }

            desired = this.launchAim(heading.add(0.0, climb, 0.0).normalize(), k);
            if (this.launchArcs()) {
                arcing = true;
                most = this.turnMost() * 4.0;
            }

            turn *= this.climbingOut ? 0.8 : 1.5;
            if (this.stateTicks >= sp.launchTicks()) {
                this.setState(GuidedMunition.State.CRUISE);
            }
        } else if (state == GuidedMunition.State.CRUISE) {
            double above = this.getY() + sp.centerY() - target.y;
            boolean strikes = !onRoute && this.loiterRadius() <= 0.0;
            boolean glider = strikes && this.glideIn();
            boolean glides = glider && this.roundTicks <= 0;
            boolean fromAbove = strikes && this.topAttack() && !glider;
            if (this.roundTicks > 0) {
                this.roundTicks--;
            }

            if (!glides) {
                this.gliding = false;
                this.glidePlanned = false;
            }

            double top = Math.min(this.popHeight(), this.level().getMaxBuildHeight() - 4 - target.y);
            double flat = Math.hypot(dir.x, dir.z);
            double climbing = Math.max(0.0, Math.atan2(dir.y, flat));
            double pulling = flat < 0.001 ? 0.0 : Mth.clamp((this.spin.z * dir.x - this.spin.x * dir.z) / flat, 0.0, most);
            double lag = 7.0 * pulling / most;
            double far = horiz - this.speed * Math.cos(climbing) * lag;
            above += this.speed * Math.sin(climbing) * lag;
            climbing += pulling * lag / 2.0;
            double offNose = flat < 0.001 ? 0.0 : Math.acos(Mth.clamp((dir.x * flatToTarget.x + dir.z * flatToTarget.z) / flat, -1.0, 1.0));
            boolean facing = offNose < FACING;
            Vec3 way = strikes && !facing && this.withinTurn(navDx, navDz, dir) ? new Vec3(dir.x / flat, 0.0, dir.z / flat) : flatToTarget;
            if (fromAbove && !this.rising && facing && top - above >= 15.0 && horiz < this.popFrom(above, top)) {
                this.rising = true;
                this.outClimb = Double.NaN;
                this.cruiseLevel = Double.NaN;
            }

            if (!glides
                || !this.gliding && (!facing || this.climbingOut || !Double.isNaN(this.outClimb) || !(dir.y < 0.05) || !(horiz < this.glideRange(above)))) {
                if (this.rising && fromAbove) {
                    most *= 0.5;
                    double crest = above + this.speed / most * (1.0 - Math.cos(climbing));
                    double up = 0.35 * Mth.clamp((top - crest) / 10.0, 0.0, 1.0);
                    desired = new Vec3(flatToTarget.x, up, flatToTarget.z).normalize();
                    arcing = true;
                } else {
                    this.rising = false;
                    double climbx = this.cruiseClimb(this.climbingOut ? 0.2 : 0.4);
                    desired = new Vec3(way.x, climbx, way.z).normalize();
                }
            } else {
                if (!this.gliding) {
                    this.gliding = true;
                    this.glidePlanned = false;
                    this.glideFrom = Math.max(horiz, 1.0);
                    this.glideTop = this.getY() + sp.centerY();
                    this.glideSlope = Double.NaN;
                    this.glidePlanAt = this.tickCount;
                }

                this.cruiseLevel = Double.NaN;
                this.outClimb = Double.NaN;
                this.rising = false;
                flown = this.glideFollow(target, horiz, flatToTarget, dir);
                desired = flown;
                double span = Double.isNaN(this.glideSlope) ? this.glideFrom : Math.min(this.glideFrom, Math.max(this.glideBend, 1.0));
                wantSpeed = Mth.lerp(1.0 - Mth.clamp(horiz / span, 0.0, 1.0), sp.cruiseSpeed(), sp.diveSpeed());
                arcing = true;
            }

            if (!onRoute && this.loiterRadius() > 0.0 && horiz < this.loiterRadius() * 1.5) {
                this.setState(GuidedMunition.State.LOITER);
            } else if (this.gliding) {
                if (horiz < Math.max(6.0, this.speed * 2.0)) {
                    this.setState(GuidedMunition.State.DIVE);
                }
            } else if (strikes
                && (!glider || this.roundTicks <= 0)
                && (horiz < 6.0 || facing && Math.atan2(above, Math.max(far, 0.001)) >= (this.diveAngle() - climbing) / 2.0)) {
                this.setState(GuidedMunition.State.DIVE);
            }
        } else if (state == GuidedMunition.State.LOITER) {
            double r = Math.max(0.001, horiz);
            double radius = this.loiterRadius();
            Vec3 out = new Vec3(-toTarget.x / r, 0.0, -toTarget.z / r);
            Vec3 tangent = new Vec3(-out.z, 0.0, out.x);
            Vec3 flatx = tangent.add(out.scale(Mth.clamp((radius - r) / radius * 3.0, -1.5, 1.5))).normalize();
            turn *= 3.0;
            double climbx = this.cruiseClimb(0.4);
            desired = new Vec3(flatx.x, climbx, flatx.z).normalize();
            if (this.loiterTicks() > 0 && this.stateTicks >= this.loiterTicks()) {
                this.setState(GuidedMunition.State.DIVE);
            }
        } else if (this.glideIn()) {
            Vec3 c = this.position().add(0.0, sp.centerY(), 0.0);
            Vec3 aim = this.mark().add(0.0, -0.3, 0.0);
            Vec3 to = aim.subtract(c);
            wantSpeed = sp.diveSpeed();
            arcing = true;
            if (!this.overshot && (to.lengthSqr() < 0.01 || to.dot(dir) <= 0.0)) {
                if (!(-to.y > 16.0) && !(to.x * to.x + to.z * to.z > 256.0)) {
                    this.overshot = true;
                } else {
                    this.gliding = false;
                    this.glidePlanned = false;
                    this.glideSlope = Double.NaN;
                    this.outClimb = Double.NaN;
                    this.roundTicks = 20;
                    this.setState(GuidedMunition.State.CRUISE);
                }
            }

            if (this.getState() == GuidedMunition.State.CRUISE) {
                desired = dir;
                flown = dir;
            } else if (this.overshot) {
                if (!this.level().getFluidState(BlockPos.containing(c)).isEmpty()) {
                    this.detonate();
                    return;
                }

                double flatx = Math.hypot(dir.x, dir.z);
                double pitch = -1.35;
                desired = flatx < 0.001 ? dir : new Vec3(dir.x / flatx * Math.cos(pitch), Math.sin(pitch), dir.z / flatx * Math.cos(pitch));
                most = this.turnMost() * 2.0;
            } else {
                desired = to.normalize();
                diveReach = to.length();
                double arc = 2.0 * this.speed * Math.sin(Math.min(Math.acos(Mth.clamp(dir.dot(desired), -1.0, 1.0)), Math.PI / 2)) / Math.max(diveReach, 0.001);
                most = Mth.clamp(arc * 1.1, most * 0.05, most * 6.0);
                running = true;
                if (diveReach < this.speed && !this.level().getFluidState(BlockPos.containing(aim)).isEmpty()) {
                    runTo = diveReach;
                }
            }

            if (this.stateTicks > 400) {
                this.cripple();
            }
        } else {
            Vec3 toGround = this.diveAim().subtract(this.position().add(0.0, sp.centerY(), 0.0));
            desired = !(toGround.y < -0.5) && !(toGround.x * toGround.x + toGround.z * toGround.z > 0.25) ? new Vec3(0.0, -1.0, 0.0) : toGround.normalize();
            wantSpeed = sp.diveSpeed();
            diveReach = toGround.length();
            arcing = true;
            double arc = 2.0 * this.speed * Math.sin(Math.min(Math.acos(Mth.clamp(dir.dot(desired), -1.0, 1.0)), Math.PI / 2)) / Math.max(diveReach, 0.001);
            if (arc > most * 4.0 && diveReach > this.speed * 2.0 && dir.x * dir.x + dir.z * dir.z > 1.0E-4) {
                desired = new Vec3(dir.x, 0.0, dir.z).normalize();
            }

            most = Mth.clamp(arc * 1.1, most * 0.05, most * 4.0);
            if (this.stateTicks > 400) {
                this.cripple();
            }
        }

        Vec3 piloted = state == GuidedMunition.State.LAUNCH ? null : this.pilotDirection();
        if (piloted != null) {
            flown = null;
            running = false;
            runTo = -1.0;
            this.overshot = false;
            desired = piloted;
            wantSpeed = this.pilotSpeed(piloted);
            most = this.turnMost() * 4.0;
            arcing = true;
            this.wideTurn = 0;
            diveReach = -1.0;
            this.rising = false;
            this.gliding = false;
            this.glidePlanned = false;
            this.cruiseLevel = Double.NaN;
            this.outClimb = Double.NaN;
            if (state != GuidedMunition.State.CRUISE) {
                this.setState(GuidedMunition.State.CRUISE);
            }
        }

        if (this.climbingOut && (this.speed >= sp.cruiseSpeed() * 0.97 || state == GuidedMunition.State.DIVE || state == GuidedMunition.State.LOITER)) {
            this.climbingOut = false;
        }

        double accel = this.climbingOut ? sp.cruiseSpeed() * 0.0045 : 0.02 + sp.cruiseSpeed() * 0.016;
        if (state == GuidedMunition.State.LAUNCH) {
            accel = this.launchPush(accel, this.stateTicks);
        }

        boolean boosted = this.climbingOut || state == GuidedMunition.State.LAUNCH || state == GuidedMunition.State.CRUISE && !Double.isNaN(this.outClimb);
        double gain = accel * (0.08 + 0.92 * this.spool());
        if (this.litAge > 0 && ++this.litAge > 70) {
            this.litAge = 0;
        }

        this.speed = this.speed + Mth.clamp((wantSpeed - this.speed) * (boosted ? 0.25 : 0.1), -accel * 1.25, gain);
        Vec3 next;
        if (flown != null) {
            next = flown;
        } else if (diveReach >= 0.0 && diveReach <= this.speed * 1.5 && !running) {
            next = desired;
            Vec3 axis = dir.cross(desired);
            double s = axis.length();
            this.spin = s < 1.0E-9 ? Vec3.ZERO : axis.scale(Math.asin(Math.min(1.0, s)) / s);
        } else if (running) {
            next = swing(dir, desired, most);
            Vec3 axis = dir.cross(next);
            double s = axis.length();
            this.spin = s < 1.0E-9 ? Vec3.ZERO : axis.scale(Math.asin(Math.min(1.0, s)) / s);
        } else if (arcing) {
            next = this.pull(dir, desired, most);
        } else {
            double ease = 1.0 - Math.pow(1.0 - Math.min(turn, 0.95), this.speed);
            double dirFlat = Math.hypot(dir.x, dir.z);
            double from = Math.atan2(dir.y, dirFlat);
            double dp = (Math.atan2(desired.y, Math.hypot(desired.x, desired.z)) - from) * ease;
            double pitch = from + (state == GuidedMunition.State.CRUISE ? Mth.clamp(dp, -most, most) : dp);
            Vec3 soft = dirFlat < 1.0E-6
                ? dir.add(desired.subtract(dir).scale(ease)).normalize()
                : new Vec3(dir.x / dirFlat * Math.cos(pitch), Math.sin(pitch), dir.z / dirFlat * Math.cos(pitch));
            next = this.steer(dir, desired, soft, state == GuidedMunition.State.LOITER ? Math.max(most, 1.6 * this.speed / this.loiterRadius()) : most);
        }

        if (!boosted) {
            this.speed = Mth.clamp(
                this.speed * (1.0 - 0.03 * next.y), Math.min(this.speed, sp.cruiseSpeed() * 0.6), Math.max(this.speed, sp.diveSpeed() * 1.15)
            );
        }

        if (this.wideTurn > 0) {
            this.wideTurn--;
            if (state == GuidedMunition.State.CRUISE) {
                next = wideTurn(dir, next);
                if (!arcing) {
                    this.spin = new Vec3(0.0, -swung(dir, next), 0.0);
                }

                double h = Math.sqrt(next.x * next.x + next.z * next.z);
                double off = h < 1.0E-6
                    ? 0.0
                    : Math.acos(Mth.clamp((next.x * flatToTarget.x + next.z * flatToTarget.z) / h, -1.0, 1.0)) * 180.0F / (float)Math.PI;
                if (off < 6.0) {
                    this.wideTurn = 0;
                }
            } else if (state != GuidedMunition.State.LAUNCH) {
                this.wideTurn = 0;
            }
        }

        float oldYaw = this.getYRot();
        this.setDeltaMovement(next.scale(runTo >= 0.0 ? Math.min(this.speed, runTo) : this.speed));
        this.faceVelocity();
        float yawRate = Mth.wrapDegrees(this.getYRot() - oldYaw);
        double banking = yawRate * (float) (Math.PI / 180.0);
        if (!Double.isNaN(this.commandedYaw)) {
            banking = this.wideTurn > 0 && state == GuidedMunition.State.CRUISE ? Mth.clamp(this.commandedYaw, -0.02617994F, 0.02617994F) : this.commandedYaw;
        }

        double lean = Math.atan(this.speed * Math.hypot(next.x, next.z) * banking / (0.1 * (1.0 + this.speed * 0.25))) * 180.0F / (float)Math.PI;
        this.bankToward((float)Mth.clamp(lean, -60.0, 60.0), 0.15F);
        this.flyAndCollide();
        if (runTo >= 0.0 && this.getState() == GuidedMunition.State.DIVE) {
            this.detonate();
        }
    }

    protected double turnMost() {
        return Math.pow(this.spec().cruiseSpeed(), 0.25) / 40.0;
    }

    private static double swung(Vec3 from, Vec3 to) {
        return Mth.wrapDegrees((Mth.atan2(-to.x, to.z) - Mth.atan2(-from.x, from.z)) * 180.0F / (float)Math.PI) * (float) (Math.PI / 180.0);
    }

    private static double easedTurn(double off, double most) {
        double ease = most / 7.0;
        return Math.min(most, Math.sqrt(2.0 * ease * off + ease * ease / 4.0) - ease / 2.0);
    }

    private Vec3 pull(Vec3 dir, Vec3 aim, double most) {
        double off = Math.acos(Mth.clamp(dir.dot(aim), -1.0, 1.0));
        double ease = most / 7.0;
        Vec3 axis = dir.cross(aim);
        if (axis.lengthSqr() < 1.0E-10) {
            Vec3 any = Math.abs(dir.y) < 0.99 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            axis = any.subtract(dir.scale(any.dot(dir)));
        }

        Vec3 want = axis.normalize().scale(easedTurn(off, most));
        this.commandedYaw = -want.y;
        Vec3 held = this.spin.subtract(dir.scale(this.spin.dot(dir)));
        Vec3 change = want.subtract(held);
        double by = change.length();
        this.spin = by <= ease ? want : held.add(change.scale(ease / by));
        double turn = this.spin.length();
        if (turn < 1.0E-9) {
            return dir;
        } else {
            Vec3 k = this.spin.scale(1.0 / turn);
            return dir.scale(Math.cos(turn)).add(k.cross(dir).scale(Math.sin(turn))).add(k.scale(k.dot(dir) * (1.0 - Math.cos(turn)))).normalize();
        }
    }

    private static Vec3 swing(Vec3 dir, Vec3 aim, double by) {
        double off = Math.acos(Mth.clamp(dir.dot(aim), -1.0, 1.0));
        if (!(off <= by) && !(off < 1.0E-6)) {
            Vec3 axis = dir.cross(aim);
            if (axis.lengthSqr() < 1.0E-10) {
                Vec3 any = Math.abs(dir.y) < 0.99 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
                axis = any.subtract(dir.scale(any.dot(dir)));
            }

            Vec3 k = axis.normalize();
            return dir.scale(Math.cos(by)).add(k.cross(dir).scale(Math.sin(by))).add(k.scale(k.dot(dir) * (1.0 - Math.cos(by)))).normalize();
        } else {
            return aim;
        }
    }

    private Vec3 steer(Vec3 dir, Vec3 aim, Vec3 soft, double most) {
        double flat = Math.hypot(soft.x, soft.z);
        if (!(flat < 0.001) && !(aim.x * aim.x + aim.z * aim.z < 1.0E-6) && !(dir.x * dir.x + dir.z * dir.z < 1.0E-6)) {
            double off = swung(dir, aim);
            double ease = most / 7.0;
            double held = -this.spin.y;
            this.commandedYaw = Math.copySign(easedTurn(Math.abs(off), most), off);
            held += Mth.clamp(this.commandedYaw - held, -ease, ease);
            this.spin = new Vec3(0.0, -held, 0.0);
            double yaw = Mth.atan2(-dir.x, dir.z) + held;
            return new Vec3(-Math.sin(yaw) * flat, soft.y, Math.cos(yaw) * flat);
        } else {
            this.spin = Vec3.ZERO;
            return soft;
        }
    }

    private boolean passed(double dx, double dz) {
        double near = Math.max(8.0, this.speed * 3.0);
        if (dx * dx + dz * dz < near * near) {
            return true;
        } else {
            Vec3 v = this.getDeltaMovement();
            double flat = Math.hypot(v.x, v.z);
            double radius = this.speed / this.turnMost();
            if (!(flat < 0.001) && !(radius <= near)) {
                double sx = -v.z / flat * radius;
                double sz = v.x / flat * radius;
                double in = Mth.square(radius - near);
                return Mth.square(dx - sx) + Mth.square(dz - sz) < in || Mth.square(dx + sx) + Mth.square(dz + sz) < in;
            } else {
                return false;
            }
        }
    }

    private boolean withinTurn(double dx, double dz, Vec3 v) {
        double flat = Math.hypot(v.x, v.z);
        double rate = this.wideTurn > 0 ? Math.min(this.turnMost(), 0.02617994F) : this.turnMost();
        if (!(flat < 0.001) && !(rate < 1.0E-6)) {
            double radius = this.speed / rate * 1.2;
            double sx = -v.z / flat * radius;
            double sz = v.x / flat * radius;
            double r2 = radius * radius;
            return Mth.square(dx - sx) + Mth.square(dz - sz) < r2 || Mth.square(dx + sx) + Mth.square(dz + sz) < r2;
        } else {
            return false;
        }
    }

    protected boolean topAttack() {
        return true;
    }

    private double popHeight() {
        return Mth.clamp(70.0 + this.spec().diveSpeed() * 7.0, 90.0, 200.0);
    }

    private double diveAngle() {
        return Math.toRadians(this.cruiseMissile() ? 50.0 : (this.spec().diveSlope() >= 2.0 ? 40.0 : 45.0));
    }

    protected boolean cruiseMissile() {
        return false;
    }

    public boolean leavesPlume() {
        return this.cruiseMissile();
    }

    protected boolean glideIn() {
        return this.cruiseMissile();
    }

    private double glideRange(double above) {
        if (above <= 0.0) {
            return 0.0;
        } else {
            double angle = Math.atan(0.32);
            double xs = Math.min(Mth.clamp(above / 0.32 * 0.16, 14.0, 55.0), above / 0.32 * 0.35);
            double r = Math.max(1.0, (above - xs * 0.32) / (1.0 - Math.cos(angle)));
            double bend = above / 0.32 + r * Math.tan(angle / 2.0);
            double near = Mth.clamp(bend + this.spec().cruiseSpeed() * 12.0, 80.0, 1150.0);
            return above >= 50.0 ? Math.max(near, this.spec().cruiseSpeed() * 150.0) : near;
        }
    }

    private double glideHeight(double left, double markY) {
        double aimY = markY - 0.3;
        double top = Math.max(0.0, this.glideTop - aimY);
        if (Double.isNaN(this.glideSlope)) {
            return aimY + top;
        } else if (left > this.glideRiseTo && this.glideBase < this.glideTop) {
            double t = Mth.clamp((this.glideRiseFrom - left) / Math.max(this.glideRiseFrom - this.glideRiseTo, 0.001), 0.0, 1.0);
            return this.glideBase + (this.glideTop - this.glideBase) * t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
        } else {
            return aimY + steepHeight(left, top, this.glideSlope, this.glideFillet);
        }
    }

    private static double steepHeight(double left, double h, double slope, double r) {
        double corner = h / slope;
        double t = r * Math.tan(Math.atan(slope) / 2.0);
        if (left >= corner + t) {
            return h;
        } else if (left <= corner - t / Math.sqrt(1.0 + slope * slope)) {
            return slope * left;
        } else {
            double off = left - corner - t;
            return h - r + Math.sqrt(Math.max(0.0, r * r - off * off));
        }
    }

    private static double glideClear(double left) {
        return Math.min(6.0, 1.0 + left * 0.2);
    }

    private static double glideHeightRadius(double h, double slope) {
        double angle = Math.atan(slope);
        double xs = Math.min(Mth.clamp(h / slope * 0.16, 14.0, 55.0), h / slope * 0.35);
        return (h - xs * slope) / Math.max(1.0E-6, 1.0 - Math.cos(angle));
    }

    private double glideDistRadius(double h, double slope, double far) {
        double angle = Math.atan(slope);
        return (far - this.speed * 2.0 - h / slope) / Math.max(1.0E-6, Math.tan(angle / 2.0));
    }

    private void planGlide(Vec3 mark) {
        this.glidePlanAt = this.tickCount + 10;
        double ox = this.getX() - mark.x;
        double oz = this.getZ() - mark.z;
        double far = Math.hypot(ox, oz);
        double cy = this.getY() + this.spec().centerY();
        boolean wasPlanned = this.glidePlanned;
        if (!wasPlanned || !(far < 8.0)) {
            if (!wasPlanned) {
                this.glidePlanned = true;
                if (far < 8.0) {
                    return;
                }
            }

            ox /= Math.max(far, 1.0E-6);
            oz /= Math.max(far, 1.0E-6);
            double reach = Math.min(far, 1536.0);
            double[] at = new double[290];
            double[] need = new double[at.length];
            int n = 0;
            this.scanFresh = false;

            for (double r = 8.0; r <= reach && n < at.length; r += r < 128.0 ? 2.0 : (r < 512.0 ? 4.0 : 8.0)) {
                double x = mark.x + ox * r;
                double z = mark.z + oz * r;
                double land = higher(
                    this.groundAt(Mth.floor(x), Mth.floor(z)),
                    higher(this.groundAt(Mth.floor(x - oz * 1.5), Mth.floor(z + ox * 1.5)), this.groundAt(Mth.floor(x + oz * 1.5), Mth.floor(z - ox * 1.5)))
                );
                if (!Double.isNaN(land) && !(land <= mark.y + 1.5)) {
                    at[n] = r;
                    need[n++] = land + glideClear(r) - mark.y;
                }
            }

            if (wasPlanned && !Double.isNaN(this.glideSlope)) {
                boolean descending = far <= this.glideBend + this.speed * 4.0 && cy <= this.glideTop + 2.0;
                boolean climbing = this.glideBase < this.glideTop && far > this.glideBend && cy <= this.glideHeight(far, mark.y) + 3.0;
                if ((descending || climbing) && this.steepClears(mark.y, at, need, n)) {
                    return;
                }
            }

            double aimY = mark.y - 0.3;
            double h0 = Math.max(1.0, cy - aimY);
            double cone = 0.0;

            for (int j = 0; j < n; j++) {
                cone = Math.max(cone, (need[j] + 0.3) / at[j]);
            }

            double tightest = 1.3 * this.spec().diveSpeed() * 1.15 / (this.turnMost() * 6.0);
            double comfort = this.spec().diveSpeed() * 1.15 / (this.turnMost() * 2.0);
            double ceiling = this.level().getMaxBuildHeight() - 4 - aimY;

            for (int pass = 0; pass < 2; pass++) {
                double minShare = pass == 0 ? 0.75 : 0.0;
                double bestH = 0.0;
                double bestSlope = 0.0;
                double bestRad = -1.0;

                for (int k = 0; bestRad < comfort; k++) {
                    double h = h0 + k * 6.0;
                    double room = (h - h0) * 1.875 / 0.3;
                    if (k > 0 && (h - h0 > 60.0 || h > ceiling || room > far - 8.0)) {
                        break;
                    }

                    double mClose = h / Math.max(far - room - this.speed * 2.0, 1.0) * 1.1;
                    double slope = Mth.clamp(Math.max(0.32, Math.max(cone, mClose)), 0.1, 5.67);

                    for (int i = 0; i < 48; i++) {
                        double rh = glideHeightRadius(h, slope);
                        double rd = this.glideDistRadius(h, slope, far - room);
                        double rad = Math.min(rh, rd);

                        boolean clears;
                        for (clears = false; rad >= tightest && rd >= rh * minShare; rad *= 0.75) {
                            this.setSteep(aimY, h, slope, rad);
                            if (this.setRise(cy, far, mark.y, at, need, n) && this.steepClears(mark.y, at, need, n)) {
                                clears = true;
                                break;
                            }
                        }

                        if (clears) {
                            if (rad > bestRad) {
                                bestH = h;
                                bestSlope = slope;
                                bestRad = rad;
                            }
                            break;
                        }

                        if (slope >= 5.67) {
                            break;
                        }

                        slope = Math.min(slope * 1.06, 5.67);
                    }
                }

                if (bestRad >= 0.0) {
                    this.setSteep(aimY, bestH, bestSlope, bestRad);
                    this.setRise(cy, far, mark.y, at, need, n);
                    return;
                }
            }

            double mClose = h0 / Math.max(far - this.speed * 2.0, 1.0) * 1.1;
            double slope0 = Mth.clamp(Math.max(0.32, Math.max(cone, mClose)), 0.1, 5.67);
            double rh = glideHeightRadius(h0, slope0);
            double rd = this.glideDistRadius(h0, slope0, far);
            this.setSteep(aimY, h0, slope0, Math.max(1.0, Math.min(rh, rd)));
            this.glideBase = this.glideTop;
        }
    }

    private boolean setRise(double base, double far, double markY, double[] at, double[] need, int n) {
        if (this.glideTop <= base + 1.0E-6) {
            this.glideBase = this.glideTop;
            this.glideRiseFrom = this.glideRiseTo = far;
            return true;
        } else {
            double to = this.glideBend;

            for (int j = 0; j < n; j++) {
                if (need[j] + markY > base && at[j] > to) {
                    to = at[j];
                }
            }

            to += this.speed * 2.0;
            if (far - to < (this.glideTop - base) * 1.875 / 0.3) {
                return false;
            } else {
                this.glideBase = base;
                this.glideRiseFrom = far;
                this.glideRiseTo = to;
                return true;
            }
        }
    }

    private void setSteep(double aimY, double h, double slope, double r) {
        this.glideTop = aimY + h;
        this.glideSlope = slope;
        this.glideFillet = r;
        this.glideBend = h / slope + r * Math.tan(Math.atan(slope) / 2.0);
    }

    private boolean steepClears(double markY, double[] at, double[] need, int n) {
        for (int j = 0; j < n; j++) {
            if (this.glideHeight(at[j], markY) - markY < need[j]) {
                return false;
            }
        }

        return true;
    }

    private Vec3 glideFollow(Vec3 mark, double horiz, Vec3 flatTo, Vec3 dir) {
        double y = this.getY() + this.spec().centerY();
        if (this.tickCount >= this.glidePlanAt || horiz > this.glideBend && y > this.glideTop + 2.0) {
            this.planGlide(mark);
        }

        double flat = Math.hypot(dir.x, dir.z);
        double pitchNow = Math.atan2(dir.y, flat);
        double look = this.speed * 5.0;
        if (!Double.isNaN(this.glideSlope)) {
            look = Math.min(look, Math.max(this.speed, this.glideFillet * 0.15));
        }

        look = Math.max(0.001, Math.min(horiz, look * Math.cos(pitchNow)));
        double there = this.glideHeight(horiz - look, mark.y);
        double dpWant = 2.0 * this.speed * Math.sin(Math.atan2(there - y, look) - pitchNow) / Math.max(Math.hypot(look, there - y), 0.001);
        double rate = this.turnMost() * 6.0;
        double held = flat < 0.001 ? 0.0 : (this.spin.z * dir.x - this.spin.x * dir.z) / flat;
        double arcRate = this.speed / Math.max(this.glideFillet, 1.0);
        double ease = Math.max(this.turnMost() / 7.0 * 1.2, arcRate * 0.75);
        if (horiz > this.glideBend) {
            double ahead = Math.min(horiz, Math.max(320.0, this.speed * 40.0));
            double off = Math.atan(Math.min(this.glideFloorSlope(flatTo, horiz, ahead, mark.y, y), 0.4)) - pitchNow;
            double up = Math.copySign(Math.min(rate, Math.sqrt(2.0 * ease * Math.abs(off) + ease * ease / 4.0) - ease / 2.0), off);
            dpWant = Math.max(dpWant, up);
        }

        double dp = Mth.clamp(held + Mth.clamp(dpWant - held, -ease, ease), -rate, rate);
        double pitch = Mth.clamp(pitchNow + dp, -1.45, 1.45);
        double yawNow = Mth.atan2(-dir.x, dir.z);
        double yawTo = Mth.atan2(-flatTo.x, flatTo.z);
        double yawOff = Mth.wrapDegrees((yawTo - yawNow) * 180.0F / (float)Math.PI) * (float) (Math.PI / 180.0);
        double yawEase = this.turnMost() / 7.0;
        double yawHeld = -this.spin.y;
        yawHeld += Mth.clamp(Math.copySign(easedTurn(Math.abs(yawOff), this.turnMost()), yawOff) - yawHeld, -yawEase, yawEase);
        double yaw = yawNow + yawHeld;
        Vec3 next = new Vec3(-Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 axis = dir.cross(next);
        double s = axis.length();
        this.spin = s < 1.0E-9 ? Vec3.ZERO : axis.scale(Math.asin(Math.min(1.0, s)) / s);
        return next;
    }

    private double glideFloorSlope(Vec3 flat, double horiz, double upTo, double markY, double y) {
        double best = Double.NEGATIVE_INFINITY;
        double lead = this.speed * 7.0;
        this.scanFresh = false;

        for (double d = 0.0; d <= upTo && horiz - d >= 12.0; d += d < 32.0 ? 4.0 : 8.0) {
            double land = this.groundAt(Mth.floor(this.getX() + flat.x * d), Mth.floor(this.getZ() + flat.z * d));
            if (!Double.isNaN(land)) {
                double over = land + glideClear(horiz - d);
                if (land <= markY + 1.5) {
                    over = Math.min(over, this.glideHeight(horiz - d, markY));
                }

                double s;
                if (over > y) {
                    double early = over - 0.12 * Math.max(0.0, d - lead);
                    s = (early - y) * 0.04;
                    if (d > 0.0) {
                        s = Math.max(s, (over - y) / Math.max(d, this.speed));
                    }
                } else if (d > 0.0) {
                    s = (over - y) / d;
                } else {
                    s = Double.NEGATIVE_INFINITY;
                }

                if (s > best) {
                    best = s;
                }
            }
        }

        return best;
    }

    private double popFrom(double above, double top) {
        return top / Math.tan(this.diveAngle() / 2.0) + (top - above) / 0.35 + this.speed * 7.0;
    }

    private static Vec3 wideTurn(Vec3 dir, Vec3 next) {
        double h = Math.sqrt(next.x * next.x + next.z * next.z);
        if (!(dir.x * dir.x + dir.z * dir.z < 1.0E-6) && !(h < 1.0E-6)) {
            double from = Mth.atan2(-dir.x, dir.z);
            double to = Mth.atan2(-next.x, next.z);
            double d = Mth.wrapDegrees((to - from) * 180.0F / (float)Math.PI);
            if (Math.abs(d) <= 1.5) {
                return next;
            } else {
                double yaw = from + Math.copySign(1.5, d) * (float) (Math.PI / 180.0);
                return new Vec3(-Math.sin(yaw) * h, next.y, Math.cos(yaw) * h);
            }
        } else {
            return next;
        }
    }

    private void pickStrike() {
        double dx = this.getX() - this.target.x;
        double dz = this.getZ() - this.target.z;
        double far = Math.hypot(dx, dz);
        if (!(far < 0.001) && (!(far > 1200.0) || this.getState() == GuidedMunition.State.DIVE)) {
            dx /= far;
            dz /= far;
            MutableBlockPos at = new MutableBlockPos();
            int roof = 0;
            int last = 0;
            int lastX = 0;
            int lastZ = 0;

            for (int d = 0; d <= 12; d++) {
                int x = Mth.floor(this.target.x + dx * d);
                int z = Mth.floor(this.target.z + dz * d);
                if (!MunitionChunkLoader.loaded(this.level(), at.set(x, 0, z))) {
                    return;
                }

                int h = this.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (d == 0) {
                    roof = h;
                } else if (last - h >= 7 && roof - h >= 7) {
                    double lowest = h + 2;

                    for (int e = d; e <= d + 40; e++) {
                        int ex = Mth.floor(this.target.x + dx * e);
                        int ez = Mth.floor(this.target.z + dz * e);
                        if (!MunitionChunkLoader.loaded(this.level(), at.set(ex, 0, ez))) {
                            return;
                        }

                        lowest = Math.max(lowest, this.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, ex, ez) + 1 - (e - d + 1) * 0.45);
                    }

                    this.strikePicked = true;
                    float roofs = Mth.lerp(Mth.clamp((last - h - 14) / 16.0F, 0.0F, 1.0F), 0.95F, 0.25F);
                    if (lowest <= last - 2 && this.random.nextFloat() >= roofs) {
                        this.strike = new Vec3(lastX + 0.5, Math.max(lowest, h + 2 + this.random.nextDouble() * (last - h - 4)), lastZ + 0.5);
                    }

                    return;
                }

                last = h;
                lastX = x;
                lastZ = z;
            }

            this.strikePicked = true;
        }
    }

    public boolean byMark() {
        GuidedMunition.State s = this.getState();
        if (s == GuidedMunition.State.DIVE || s == GuidedMunition.State.CRUISE && this.gliding) {
            double reach = Math.max(this.speed, 1.0) * 25.0;
            return this.position().distanceToSqr(this.mark()) < reach * reach;
        } else {
            return false;
        }
    }

    private Vec3 mark() {
        return this.strike != null ? this.strike.add(this.navError) : this.aimed();
    }

    private Vec3 diveAim() {
        Vec3 target = this.mark();
        double groundY = target.y;
        BlockPos under = BlockPos.containing(target);
        if (MunitionChunkLoader.loaded(this.level(), under)) {
            groundY = Math.min(groundY, (double)this.level().getHeight(Types.OCEAN_FLOOR, under.getX(), under.getZ()));
        }

        return new Vec3(target.x, groundY - 1.0, target.z);
    }

    private void tickDrop() {
        if (this.fallsFree()) {
            this.tickFreeFall();
        } else {
            Vec3 v = this.getDeltaMovement();
            Vec3 fwd = this.forwardFlat();
            double hs = Math.sqrt(v.x * v.x + v.z * v.z) * this.dropDrag();
            double vy = Math.max(v.y - 0.045, -1.5);
            if (this.stateTicks >= this.wingsOutAt()) {
                vy = (v.y - 0.01575) * 0.94;
            }

            this.setDeltaMovement(fwd.x * hs, vy, fwd.z * hs);
            this.faceVelocity();
            this.bankToward(0.0F, 0.2F);
            this.flyAndCollide();
            if (this.getState() == GuidedMunition.State.DROP && this.stateTicks >= this.dropTicks()) {
                this.speed = this.getDeltaMovement().length();
                this.setState(GuidedMunition.State.CRUISE);
                this.level().broadcastEntityEvent(this, (byte)86);
            }
        }
    }

    private void jam() {
        Vec3 at = this.position().add(0.0, this.spec().centerY(), 0.0);
        double link = Jamming.link(this.level(), at, this.controlStation(), this.linkHardness());
        byte shown = (byte)Math.round(link * 100.0);
        if ((Byte)this.entityData.get(DATA_JAM) != shown) {
            this.entityData.set(DATA_JAM, shown);
        }

        double gnss = Jamming.gnss(this.level(), at);
        if (gnss > 0.15) {
            if (this.drift.lengthSqr() < 1.0E-6) {
                double a = this.random.nextDouble() * Math.PI * 2.0;
                this.drift = new Vec3(Math.cos(a), 0.0, Math.sin(a));
            }

            this.drift = this.drift.add(this.random.nextGaussian() * 0.08, 0.0, this.random.nextGaussian() * 0.08).normalize();
            Vec3 more = this.navError.add(this.drift.scale(0.4 * gnss));
            this.navError = more.length() > 220.0 ? more.normalize().scale(220.0) : more;
        } else if (this.navError.lengthSqr() > 1.0E-4) {
            this.navError = this.navError.scale(0.9);
        } else {
            this.navError = Vec3.ZERO;
        }
    }

    protected Vec3 aimed() {
        return this.target.add(this.navError);
    }

    public float linkJam() {
        return ((Byte)this.entityData.get(DATA_JAM)).byteValue() / 100.0F;
    }

    public double navigationError() {
        return this.navError.length();
    }

    @Nullable
    protected Vec3 controlStation() {
        return this.station;
    }

    protected double linkHardness() {
        return 1.0;
    }

    public boolean pilotable() {
        return true;
    }

    public void pilot(float yaw, float pitch, Vec3 from) {
        this.pilotAt = from;
        if (!(this.linkJam() >= 0.7F)) {
            this.pilot = Vec3.directionFromRotation(Mth.clamp(pitch, -70.0F, 80.0F), yaw);
            this.pilotUntil = this.level().getGameTime() + 10L;
        }
    }

    protected boolean flownByHand() {
        return this.pilot != null && this.level().getGameTime() <= this.pilotUntil;
    }

    public int lockedId() {
        return -1;
    }

    @Nullable
    protected Vec3 pilotDirection() {
        return this.flownByHand() ? this.pilot : null;
    }

    protected Vec3 launchDirection() {
        return this.forwardFlat().add(0.0, this.spec().launchClimb(), 0.0).normalize();
    }

    protected Vec3 launchAim(Vec3 planned, double k) {
        return planned;
    }

    protected boolean launchArcs() {
        return false;
    }

    protected double launchSpeed() {
        return this.spec().cruiseSpeed() * 0.4;
    }

    protected int launchGrace() {
        return 6;
    }

    protected double launchPush(double push, int ticks) {
        return push;
    }

    protected double pilotSpeed(Vec3 piloted) {
        return piloted.y < -0.35 ? this.spec().diveSpeed() : this.spec().cruiseSpeed();
    }

    public double cruiseAltitude() {
        return this.altitude;
    }

    public void setCruiseAltitude(double altitude) {
        this.altitude = Math.max(altitude, this.minAltitude());
    }

    public boolean engineRunning() {
        return this.isFlying() && this.getState() != GuidedMunition.State.DROP;
    }

    private void tickFalling() {
        GuidedMunition.Spec sp = this.spec();
        if (this.wing(GuidedMunition.PartKind.WING_RIGHT) == GuidedMunition.WingState.OFF
            && this.wing(GuidedMunition.PartKind.WING_LEFT) == GuidedMunition.WingState.OFF) {
            Vec3 v = this.getDeltaMovement();
            double vy = Math.max(v.y - 0.07, -2.4);
            this.setDeltaMovement(v.x * 0.975, vy, v.z * 0.975);
            this.bankToward(this.syncedRoll() + 30.0F, 0.12F);
            this.setXRot((float)(-Mth.atan2(vy, Math.max(Math.sqrt(v.x * v.x + v.z * v.z), 0.001)) * 180.0F / (float)Math.PI));
            this.flyAndCollide();
        } else {
            this.setYRot(this.getYRot() + this.fallSide * 7.0F);
            this.bankToward(this.fallSide == 0 ? this.syncedRoll() + 30.0F : this.fallSide * 80.0F, 0.12F);
            Vec3 v = this.getDeltaMovement();
            Vec3 fwd = this.forwardFlat();
            double hs = Math.max(sp.cruiseSpeed() * 0.45, Math.sqrt(v.x * v.x + v.z * v.z) * 0.97);
            double vy = Math.max(v.y - 0.05, -1.8);
            this.setDeltaMovement(fwd.x * hs, vy, fwd.z * hs);
            this.setXRot((float)(-Mth.atan2(vy, hs) * 180.0F / (float)Math.PI));
            this.flyAndCollide();
        }
    }

    private boolean foreignMissileBy() {
        Vec3 c = this.position().add(0.0, this.spec().centerY(), 0.0);
        if (FOREIGN_CHASE.size() > 32) {
            FOREIGN_CHASE.keySet().removeIf(id -> this.level().getEntity(id) == null);
            FOREIGN_WIDE.keySet().retainAll(FOREIGN_CHASE.keySet());
        }

        Iterator var2 = this.level().getEntities(this, this.getBoundingBox().inflate(64.0), x -> x.getType().is(FOREIGN_AA) && x.isAlive()).iterator();

        while (true) {
            Entity e;
            Vec3 m;
            Vec3 v;
            Vec3 to;
            double speed;
            double range;
            Integer chasing;
            while (true) {
                if (!var2.hasNext()) {
                    return false;
                }

                e = (Entity)var2.next();
                m = e.position();
                v = e.getDeltaMovement();
                to = c.subtract(m);
                speed = v.length();
                range = to.length();
                chasing = FOREIGN_CHASE.get(e.getId());
                if (chasing != null) {
                    break;
                }

                if (!(speed < 0.001) && !(range > 64.0) && !(v.dot(to) / (speed * range) < Math.cos(0.5235987715423107))) {
                    chasing = this.random.nextFloat()
                            < (1.0F - StrelaMissileEntity.STRELA.missChance())
                                * Signature.of(this).held(Signature.Seeker.HEAT, AirDefence.heightOverGround(this))
                        ? this.getId()
                        : -1;
                    FOREIGN_CHASE.put(e.getId(), chasing);
                    if (chasing == this.getId() && this.random.nextFloat() < 0.45F) {
                        FOREIGN_WIDE.put(
                            e.getId(),
                            new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian())
                                .normalize()
                                .scale(5.0 + this.random.nextDouble() * 4.0)
                        );
                    }
                    break;
                }
            }

            if (chasing == this.getId()) {
                Vec3 from = new Vec3(e.xo, e.yo, e.zo);
                Vec3 d = m.subtract(from);
                double t = d.lengthSqr() < 1.0E-9 ? 0.0 : Mth.clamp(c.subtract(from).dot(d) / d.lengthSqr(), 0.0, 1.0);
                Vec3 at = from.add(d.scale(t));
                if (at.distanceTo(c) <= 3.5 || range <= 3.5) {
                    Entity by = e instanceof Projectile p ? p.getOwner() : null;
                    FOREIGN_CHASE.remove(e.getId());
                    e.discard();
                    this.level()
                        .explode(
                            e,
                            null,
                            new BlastPressure() {
                                @Override
                                public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                                    return entity != GuidedMunition.this
                                        && !(entity instanceof MunitionPart part && part.getParent() == GuidedMunition.this)
                                        && super.shouldDamageEntity(explosion, entity);
                                }
                            },
                            at.x,
                            at.y,
                            at.z,
                            2.5F,
                            false,
                            ExplosionInteraction.NONE
                        );
                    this.intercept(by);
                    return true;
                }

                if (v.dot(to) < 0.0) {
                    FOREIGN_CHASE.put(e.getId(), -1);
                    FOREIGN_WIDE.remove(e.getId());
                } else if (speed > 0.001) {
                    Vec3 lead = c.add(this.getDeltaMovement().scale(range / Math.max(speed, 1.0)));
                    Vec3 wide = FOREIGN_WIDE.get(e.getId());
                    if (wide != null) {
                        Vec3 los = to.scale(1.0 / Math.max(range, 0.001));
                        Vec3 side = wide.subtract(los.scale(wide.dot(los)));
                        if (side.lengthSqr() > 1.0E-4) {
                            lead = lead.add(side.normalize().scale(wide.length()));
                        }
                    }

                    Vec3 dir = StrelaMissileEntity.turnToward(v.scale(1.0 / speed), lead.subtract(m).normalize(), 0.20943950861692429);
                    e.setDeltaMovement(dir.scale(speed));
                    e.hasImpulse = true;
                }
            }
        }
    }

    private void flyAndCollide() {
        Vec3 motion = this.getDeltaMovement();
        boolean grace = this.getState() == GuidedMunition.State.LAUNCH && this.stateTicks < this.launchGrace();
        if (!grace) {
            AABB swept = this.getBoundingBox().expandTowards(motion).inflate(0.2);
            Iterator c = this.level()
                .getEntities(
                    this,
                    swept,
                    e -> (e.canBeCollidedWith() || ForeignVehicles.is(e))
                        && !(e instanceof GuidedMunition)
                        && !(e instanceof MunitionPart)
                        && !(e instanceof StrelaMissileEntity)
                        && !this.fromLauncher(e)
                )
                .iterator();
            if (c.hasNext()) {
                Entity e = (Entity)c.next();
                Entity vehicle = e instanceof PartEntity<?> part ? part.getParent() : e;
                Vec3 from = this.position();
                Vec3 to = from.add(motion);
                Optional<Vec3> hit = e.getBoundingBox().inflate(this.getBbWidth() / 2.0F).clip(from, to);
                hit.ifPresent(p -> this.setPos(p.x, p.y, p.z));
                float harm = this.spec().explosionPower() * this.directHit();
                this.struckId = vehicle.getId();
                if (ForeignVehicles.is(vehicle)) {
                    vehicle.hurt(ForeignVehicles.blast(this.level(), this, this.firedBy()), harm * 20.0F);
                } else {
                    vehicle.hurt(this.level().damageSources().explosion(this, null), harm);
                }

                this.detonate();
                return;
            }
        }

        if (grace || !this.flewInto(motion)) {
            if (this.landless) {
                this.flyFree(motion);
            } else {
                GuidedMunition.State flown = this.getState();
                if (!grace
                    && (flown == GuidedMunition.State.DIVE || flown == GuidedMunition.State.CRUISE || flown == GuidedMunition.State.LOITER)
                    && motion.lengthSqr() > 1.0) {
                    Vec3 c = this.position().add(0.0, this.spec().centerY(), 0.0);
                    BlockHitResult hit = this.level().clip(new ClipContext(c, c.add(motion), Block.COLLIDER, Fluid.NONE, this));
                    if (hit.getType() == Type.BLOCK) {
                        Vec3 at = hit.getLocation();
                        this.setPos(at.x, at.y - this.spec().centerY(), at.z);
                        if (this.penetration() > 0) {
                            this.boreAndDetonate(motion);
                        } else {
                            this.detonate();
                        }
                    } else {
                        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
                        this.wingsStrike();
                    }
                } else {
                    this.move(MoverType.SELF, motion);
                    if (grace || !this.horizontalCollision && !this.verticalCollision) {
                        if (!grace && this.getState() != GuidedMunition.State.DROP && this.getState() != GuidedMunition.State.DETONATED) {
                            this.wingsStrike();
                        }
                    } else {
                        if (this.getState() == GuidedMunition.State.FALLING) {
                            this.crash();
                        } else if (this.penetration() > 0) {
                            this.boreAndDetonate(motion);
                        } else {
                            this.detonate();
                        }
                    }
                }
            }
        }
    }

    public boolean leaving() {
        GuidedMunition.State s = this.getState();
        return s == GuidedMunition.State.LAUNCH || s == GuidedMunition.State.TAKEOFF || s == GuidedMunition.State.DROP;
    }

    private boolean flewInto(Vec3 motion) {
        if (this.getState() == GuidedMunition.State.DROP) {
            return false;
        } else {
            AABB swept = this.getBoundingBox().expandTowards(motion).inflate(0.2);
            UUID owner = this.ownerId();
            Vec3 c = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);

            for (Entity e : this.level()
                .getEntities(
                    this,
                    swept,
                    ex -> ex.isAlive()
                        && !ex.isSpectator()
                        && !this.fromLauncher(ex)
                        && (
                            ex instanceof LivingEntity && !(ex instanceof ArmorStand)
                                || ex instanceof Su24mEntity && this.flightTicks > 60
                                || ex instanceof GuidedMunition m
                                    && m.isFlying()
                                    && !m.isPassenger()
                                    && !m.leaving()
                                    && !this.leaving()
                                    && (owner == null || !owner.equals(m.ownerId()))
                        )
                )) {
                if (!(e instanceof LivingEntity)
                    || this.getState() != GuidedMunition.State.LAUNCH
                    || (this.launcher == null || e.getVehicle() != this.launcher) && (owner == null || !owner.equals(e.getUUID()))) {
                    Vec3 rel = e instanceof GuidedMunition m ? motion.subtract(m.getDeltaMovement()) : motion;
                    AABB box = e.getBoundingBox().inflate(this.getBbWidth() / 2.0F, this.getBbHeight() / 2.0F, this.getBbWidth() / 2.0F);
                    Optional<Vec3> hit = box.contains(c) ? Optional.of(c) : box.clip(c, c.add(rel));
                    if (!hit.isEmpty()) {
                        if (!(e instanceof GuidedMunition mx)) {
                            Vec3 at = hit.get();
                            this.setPos(at.x, at.y - this.getBbHeight() / 2.0F, at.z);
                            if (this.getState() == GuidedMunition.State.FALLING) {
                                this.crash();
                            } else {
                                this.detonate();
                            }

                            return true;
                        }

                        if (!(rel.length() < 0.25)) {
                            this.level()
                                .playSound(null, hit.get().x, hit.get().y, hit.get().z, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 3.0F, 0.8F);
                            mx.intercept();
                            this.intercept();
                            return this.getState() == GuidedMunition.State.DETONATED;
                        }
                    }
                }
            }

            return false;
        }
    }

    private void wingsStrike() {
        for (MunitionPart part : this.parts) {
            GuidedMunition.PartDef d = part.def;
            if (d.kind() != GuidedMunition.PartKind.BODY && this.wing(d.kind()) != GuidedMunition.WingState.OFF) {
                Vec3 p = this.localToWorld(d.right(), d.up(), d.forward(), 1.0F);
                double w = d.width() * 0.7 / 2.0;
                double h = d.height() * 0.7 / 2.0;
                AABB wing = new AABB(p.x - w, p.y - h, p.z - w, p.x + w, p.y + h, p.z + w);
                if (MunitionChunkLoader.loaded(this.level(), wing.inflate(1.0)) && !this.level().noCollision(this, wing)) {
                    if (this.getState() == GuidedMunition.State.DIVE) {
                        this.detonate();
                        return;
                    }

                    this.damageWing(d.kind(), Float.MAX_VALUE);
                    if (this.getState() == GuidedMunition.State.DETONATED) {
                        return;
                    }
                }
            }
        }
    }

    private boolean wrecked() {
        return this.wing(GuidedMunition.PartKind.WING_RIGHT) == GuidedMunition.WingState.OFF
            || this.wing(GuidedMunition.PartKind.WING_LEFT) == GuidedMunition.WingState.OFF;
    }

    private void crash() {
        if (this.wrecked() && !(this.random.nextFloat() >= 0.35F)) {
            this.setState(GuidedMunition.State.DETONATED);
            this.setDeltaMovement(Vec3.ZERO);
            ((ServerLevel)this.level()).getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            this.level().broadcastEntityEvent(this, (byte)88);
            Vec3 c = this.position().add(0.0, this.spec().centerY(), 0.0);
            this.level()
                .explode(
                    this,
                    null,
                    null,
                    c.x,
                    c.y,
                    c.z,
                    1.5F,
                    false,
                    ExplosionInteraction.NONE,
                    (ParticleOptions)ModParticles.FLASH.get(),
                    (ParticleOptions)ModParticles.FLASH.get(),
                    ModSounds.SILENT
                );
            PacketDistributor.sendToPlayersNear(
                (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.explosion(this, c.x, c.y, c.z, 2.5F), new CustomPacketPayload[0]
            );
        } else {
            this.detonate();
        }
    }

    protected int penetration() {
        return 0;
    }

    private void boreAndDetonate(Vec3 motion) {
        if (motion.lengthSqr() < 1.0E-6) {
            this.detonate();
        } else {
            Vec3 dir = motion.normalize();
            double cy = this.spec().centerY();
            Vec3 start = this.position().add(0.0, cy, 0.0);
            Vec3 end = start;
            BlockPos last = null;
            int bored = 0;

            for (double s = 0.0; s <= 6.0 && bored < this.penetration(); s += 0.2) {
                Vec3 p = start.add(dir.scale(s));
                BlockPos b = BlockPos.containing(p);
                if (!b.equals(last)) {
                    last = b;
                    BlockState st = this.level().getBlockState(b);
                    if (!st.isAir() && !st.getCollisionShape(this.level(), b).isEmpty()) {
                        if (st.getDestroySpeed(this.level(), b) < 0.0F || st.getBlock().getExplosionResistance() >= 600.0F) {
                            break;
                        }

                        this.level().destroyBlock(b, false, this);
                        bored++;
                    }
                }

                end = p;
            }

            if (bored >= this.penetration() && last != null) {
                end = Vec3.atCenterOf(last);
            }

            this.setPos(end.x, end.y - cy, end.z);
            this.detonate();
        }
    }

    private boolean fromLauncher(Entity e) {
        return this.launcher != null && this.getState() == GuidedMunition.State.LAUNCH && (e == this.launcher || HullPart.of(e, this.launcher));
    }

    public boolean canCollideWith(Entity entity) {
        return !this.fromLauncher(entity) && !(entity instanceof MunitionPart part && part.getParent() == this) && super.canCollideWith(entity);
    }

    @Nullable
    public Entity setOffBy() {
        return this.setOffBy;
    }

    public void setOffBy(@Nullable Entity by) {
        if (by != this && this.setOffBy == null) {
            this.setOffBy = by;
        }
    }

    @Nullable
    public Vec3 launchedFrom() {
        return this.station;
    }

    @Nullable
    private Entity firedBy() {
        UUID by = this.ownerId();
        return by == null ? null : this.level().getPlayerByUUID(by);
    }

    public float hitOdds() {
        return Signature.of(this).gunOdds();
    }

    public boolean noticedBy(Entity site) {
        return true;
    }

    protected float directHit() {
        return 12.0F;
    }

    private void faceVelocity() {
        Vec3 v = this.getDeltaMovement();
        double h = Math.sqrt(v.x * v.x + v.z * v.z);
        this.setYRot((float)(Mth.atan2(-v.x, v.z) * 180.0F / (float)Math.PI));
        this.setXRot((float)(-Mth.atan2(v.y, h) * 180.0F / (float)Math.PI));
    }

    private void bankToward(float targetRoll, float rate) {
        float r = this.syncedRoll();
        this.entityData.set(DATA_ROLL, r + Mth.wrapDegrees(targetRoll - r) * rate);
    }

    private double cruiseHeightAhead() {
        return Math.min(this.landAhead()[0] + this.altitude, (double)(this.level().getMaxBuildHeight() - 4));
    }

    private double cruiseClimb(double steepest) {
        boolean out = !Double.isNaN(this.outClimb);
        if (out) {
            steepest = this.outClimb;
        }

        Vec3 v = this.getDeltaMovement();
        double flat = Math.sqrt(v.x * v.x + v.z * v.z);
        double top = this.level().getMaxBuildHeight() - 4;
        double[] ahead = this.landAhead();
        double need = Math.min(ahead[0] + this.altitude, top);
        double hold = Math.min(ahead[1] + this.altitude, top);
        if (Double.isNaN(this.cruiseLevel)) {
            this.cruiseLevel = Math.max(need, this.getY());
            this.cruiseAim = this.cruiseLevel;
            this.entryClimb = flat > 0.001 ? Mth.clamp(v.y / flat, -steepest, steepest) : 0.0;
            this.levelTicks = out ? 15 : 0;
            this.heldTicks = 61;
        } else if (need >= this.cruiseLevel) {
            this.cruiseLevel = need;
            this.heldTicks = 0;
        } else {
            if (this.heldTicks <= 60) {
                this.heldTicks = need >= this.cruiseLevel - 3.0 ? 0 : this.heldTicks + 1;
            }

            if (this.heldTicks > 60) {
                double floor = Math.max(need, Math.min(hold, this.cruiseLevel));
                this.cruiseLevel = Math.max(floor, this.cruiseLevel - Mth.clamp((this.cruiseLevel - floor) * 0.006, 0.04, 0.3) * flat);
            }
        }

        this.cruiseAim = this.cruiseAim + (this.cruiseLevel - this.cruiseAim) * 0.2;
        double climb = Mth.clamp((this.cruiseAim - this.getY()) * (out ? 0.02 : 0.04), -steepest, steepest);
        if (++this.levelTicks < 15) {
            double k = this.levelTicks / 15.0;
            climb = Mth.lerp(k * k * (3.0 - 2.0 * k), this.entryClimb, climb);
        }

        if (out && Math.abs(this.cruiseLevel - this.getY()) < 0.5) {
            this.outClimb = Double.NaN;
        }

        return climb;
    }

    private double[] landAhead() {
        Vec3 v = this.getDeltaMovement();
        this.scanFresh = false;
        double h = this.landAt(Mth.floor(this.getX()), Mth.floor(this.getZ()));
        if (Double.isNaN(h)) {
            h = this.level().getMinBuildHeight();
        }

        double peak = h;
        double flat = Math.sqrt(v.x * v.x + v.z * v.z);
        if (flat < 0.001) {
            return new double[]{h, h};
        } else {
            double fx = v.x / flat;
            double fz = v.z / flat;
            double near = flat * 12.0;
            double far = Math.max(flat * 40.0, 320.0);
            double lead = flat * 7.0;

            for (double d = 1.0; d <= far; d += d < near ? 1.0 : 2.0) {
                double x = this.getX() + fx * d;
                double z = this.getZ() + fz * d;
                double there = this.landAt(Mth.floor(x), Mth.floor(z));
                if (d < near) {
                    there = higher(there, this.landAt(Mth.floor(x - fz * 2.0), Mth.floor(z + fx * 2.0)));
                    there = higher(there, this.landAt(Mth.floor(x + fz * 2.0), Mth.floor(z - fx * 2.0)));
                }

                if (!Double.isNaN(there)) {
                    peak = Math.max(peak, there);
                    h = Math.max(h, there - 0.12 * Math.max(0.0, d - lead));
                }
            }

            return new double[]{h, peak};
        }
    }

    private static double higher(double a, double b) {
        return Double.isNaN(a) ? b : (Double.isNaN(b) ? a : Math.max(a, b));
    }

    private double groundAt(int x, int z) {
        double h = this.landAt(x, z);
        if (!Double.isNaN(h) && this.scanChunk != null) {
            BlockState top = this.scanChunk.getBlockState(this.groundPos.set(x, (int)h - 1, z));
            return !WarheadBlast.ground(top) && !top.is(BlockTags.LOGS) && !top.is(BlockTags.LEAVES) && top.getFluidState().isEmpty() ? Double.NaN : h;
        } else {
            return h;
        }
    }

    private double landAt(int x, int z) {
        long key = ChunkPos.asLong(x >> 4, z >> 4);
        if (!this.scanFresh || key != this.scanAt) {
            this.scanFresh = true;
            this.scanAt = key;
            this.scanChunk = null;
            this.scanMade = Integer.MIN_VALUE;
            if (this.level() instanceof ServerLevel server) {
                this.scanChunk = server.getChunkSource().getChunkNow(x >> 4, z >> 4);
                if (this.scanChunk == null) {
                    this.scanMade = UnloadedTerrain.heightAt(server, x, z);
                }
            } else if (this.level().hasChunk(x >> 4, z >> 4)) {
                this.scanChunk = this.level().getChunk(x >> 4, z >> 4);
            }
        }

        if (this.scanChunk != null) {
            return this.scanChunk.getHeight(Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
        } else {
            return this.scanMade == Integer.MIN_VALUE ? Double.NaN : this.scanMade;
        }
    }

    public void detonate() {
        if (!this.level().isClientSide && this.getState() != GuidedMunition.State.DETONATED) {
            boolean wreck = this.getState() == GuidedMunition.State.FALLING;
            if (!wreck && this.isFlying() && !this.shotApart() && !this.downLogged && !this.isPassenger()) {
                KillLog.hit(this);
            }

            Vec3 heading = this.getDeltaMovement();
            this.setState(GuidedMunition.State.DETONATED);
            this.setDeltaMovement(Vec3.ZERO);
            ((ServerLevel)this.level()).getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            if (this.shotApart() || wreck) {
                this.level().broadcastEntityEvent(this, (byte)(this.shotApart() ? 87 : 89));
            }

            this.level().broadcastEntityEvent(this, (byte)80);
            Vec3 c = this.position().add(0.0, this.spec().centerY(), 0.0);
            boolean building = this.cruiseMissile() && WarheadBlast.building(this.level(), c);
            Vec3 in = building && heading.lengthSqr() > 1.0E-4 ? c.add(heading.normalize().scale(2.5)) : c;
            float power = this.spec().explosionPower();
            float onWalls = building ? power * 1.5F : power;
            if (MunitionChunkLoader.loaded(this.level(), new AABB(c, c).inflate(16.0))) {
                if (building) {
                    BuildingCollapse.after((ServerLevel)this.level(), in, power);
                }

                this.level()
                    .explode(
                        this,
                        null,
                        building ? WARHEAD_IN_BUILDING : WARHEAD,
                        in.x,
                        in.y,
                        in.z,
                        onWalls,
                        false,
                        ExplosionInteraction.TNT,
                        (ParticleOptions)ModParticles.FLASH.get(),
                        (ParticleOptions)ModParticles.FLASH.get(),
                        ModSounds.SILENT
                    );
                WarheadBlast.crater((ServerLevel)this.level(), in, onWalls, !building);
                BlastWave.blast((ServerLevel)this.level(), c, power);
                Destruction.after((ServerLevel)this.level(), in, onWalls);
                Fragments.burst((ServerLevel)this.level(), this, this.firedBy(), c, Fragments.Kind.forPower(power));
            }

            for (Entity e : this.level().getEntities(this, new AABB(c, c).inflate(8.0), ForeignVehicles::is)) {
                double near = 1.0 - Math.sqrt(e.getBoundingBox().distanceToSqr(c)) / 4.0;
                if (e.getId() != this.struckId && near > 0.0) {
                    e.hurt(ForeignVehicles.blast(this.level(), this, this.firedBy()), (float)(this.spec().explosionPower() * this.directHit() * 20.0F * near));
                }
            }

            DistantSoundPayload heard = this.cruiseMissile()
                ? DistantSoundPayload.missileExplosion(this, c.x, c.y, c.z, this.spec().explosionPower(), building)
                : DistantSoundPayload.explosion(this, c.x, c.y, c.z, this.spec().explosionPower());
            if (this.shotApart() && heard.dy() == 0.0F) {
                heard = DistantSoundPayload.intercept(this, c.x, c.y, c.z, 3.0F);
            }

            PacketDistributor.sendToPlayersNear((ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, heard, new CustomPacketPayload[0]);
        }
    }

    public void intercept() {
        this.intercept(null);
    }

    public void intercept(@Nullable Entity by) {
        this.intercept(by, this.airBurstChance(), true);
    }

    private float airBurstChance() {
        return this.cruiseMissile() ? 0.9F : 0.7F;
    }

    public void shred(@Nullable Entity by) {
        this.intercept(by, 0.0F, false);
    }

    private void intercept(@Nullable Entity by, float burst, boolean wingsOff) {
        if (!this.level().isClientSide && this.isFlying() && this.getState() != GuidedMunition.State.FALLING) {
            this.setOffBy(by != null ? by : this.hurtBy);
            if (this.logDown()) {
                KillLog.down(this, by != null ? by : this.hurtBy, null);
            }

            if (this.random.nextFloat() < burst) {
                this.entityData.set(DATA_SHOT_APART, true);
                this.detonate();
            } else {
                this.level().broadcastEntityEvent(this, (byte)83);
                Vec3 c = this.position().add(0.0, this.spec().centerY(), 0.0);
                PacketDistributor.sendToPlayersNear(
                    (ServerLevel)this.level(),
                    null,
                    c.x,
                    c.y,
                    c.z,
                    3200.0,
                    DistantSoundPayload.intercept(this, c.x, c.y, c.z, 2.5F),
                    new CustomPacketPayload[0]
                );
                if (!wingsOff) {
                    this.cripple();
                } else {
                    this.damageWing(GuidedMunition.PartKind.WING_RIGHT, Float.MAX_VALUE);
                    this.damageWing(GuidedMunition.PartKind.WING_LEFT, Float.MAX_VALUE);
                }
            }
        }
    }

    public void cripple() {
        if (this.getState() != GuidedMunition.State.FALLING) {
            this.setState(GuidedMunition.State.FALLING);
        }
    }

    public boolean isPartActive(GuidedMunition.PartDef def) {
        return this.getState() != GuidedMunition.State.DETONATED && !this.orphaned()
            ? def.kind() == GuidedMunition.PartKind.BODY || this.wing(def.kind()) != GuidedMunition.WingState.OFF
            : false;
    }

    public void takeUp(Player player) {
        List<ItemStack> hung = Stores.strip(this);
        if (!player.getAbilities().instabuild) {
            this.spawnAtLocation(new ItemStack(this.item()));
            hung.forEach(this::spawnAtLocation);
        }

        this.discard();
    }

    boolean hurtPart(MunitionPart part, DamageSource source, float amount) {
        if (this.level().isClientSide || this.getState() == GuidedMunition.State.DETONATED || !this.isPartActive(part.def)) {
            return false;
        } else if (this.getState() == GuidedMunition.State.IDLE) {
            if (source.getEntity() instanceof Player player && source.getDirectEntity() == player) {
                this.takeUp(player);
                return true;
            } else if (!source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.IS_FIRE)) {
                return false;
            } else {
                this.setOffBy(KillLog.shooter(source));
                this.detonate();
                return true;
            }
        } else {
            boolean bullet = smallArms(source);
            if (bullet) {
                Entity round = source.getDirectEntity();
                long now = this.level().getGameTime();
                if (round.getId() == this.lastRound && now == this.lastRoundTick && part.def != this.lastRoundPart) {
                    return true;
                }

                this.lastRound = round.getId();
                this.lastRoundTick = now;
                this.lastRoundPart = part.def;
            }

            this.level().broadcastEntityEvent(this, (byte)83);
            if (part.def.kind() == GuidedMunition.PartKind.BODY) {
                this.bodyHealth -= amount;
                if (this.bodyHealth <= 0.0F) {
                    this.hurtBy = KillLog.shooter(source);
                    this.intercept(null, bullet ? 0.25F : this.airBurstChance(), true);
                }
            } else {
                this.damageWing(part.def.kind(), amount);
            }

            return true;
        }
    }

    public boolean isPickable() {
        return !this.isRemoved() && this.getState() != GuidedMunition.State.DETONATED && !this.orphaned();
    }

    public boolean hurt(DamageSource source, float amount) {
        return this.parts.length > 0 && this.hurtPart(this.parts[0], source, amount);
    }

    private static boolean smallArms(DamageSource source) {
        return !source.is(DamageTypeTags.IS_EXPLOSION)
                && source.getDirectEntity() != null
                && !source.typeHolder().unwrapKey().map(k -> "irondrone".equals(k.location().getNamespace())).orElse(false)
            ? GroundVehicle.bullet(source) || source.getDirectEntity() instanceof Projectile
            : false;
    }

    private void damageWing(GuidedMunition.PartKind side, float amount) {
        float hp = (side == GuidedMunition.PartKind.WING_RIGHT ? this.wingRightHealth : this.wingLeftHealth) - amount;
        if (side == GuidedMunition.PartKind.WING_RIGHT) {
            this.wingRightHealth = hp;
        } else {
            this.wingLeftHealth = hp;
        }

        GuidedMunition.WingState current = this.wing(side);
        if (hp <= 0.0F && current != GuidedMunition.WingState.OFF) {
            this.setWing(side, GuidedMunition.WingState.OFF);
            this.level().broadcastEntityEvent(this, (byte)(side == GuidedMunition.PartKind.WING_RIGHT ? 81 : 82));
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 2.0F, 0.7F);
            boolean right = this.wing(GuidedMunition.PartKind.WING_RIGHT) == GuidedMunition.WingState.OFF;
            boolean left = this.wing(GuidedMunition.PartKind.WING_LEFT) == GuidedMunition.WingState.OFF;
            this.fallSide = right && left ? 0 : (right ? 1 : -1);
            if (this.getState() != GuidedMunition.State.FALLING) {
                this.setState(GuidedMunition.State.FALLING);
            }
        } else if (hp <= this.spec().wingHealth() / 2.0F && current == GuidedMunition.WingState.OK) {
            this.setWing(side, GuidedMunition.WingState.DAMAGED);
        }
    }

    public void link(Player player, ItemStack stack) {
        if (this.isIdle()) {
            stack.set((DataComponentType)ModComponents.TABLET_LINK.get(), new TabletLink(this.getUUID(), this.getType().getDescriptionId()));
            player.displayClientMessage(Component.translatable("message.irondrone.linked", new Object[]{this.getName()}), true);
        } else {
            player.displayClientMessage(Component.translatable("message.irondrone.already_launched"), true);
        }
    }

    public ItemStack getPickResult() {
        return new ItemStack(this.item());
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

    private void updateParts() {
        for (MunitionPart part : this.parts) {
            GuidedMunition.PartDef d = part.def;
            Vec3 p = this.localToWorld(d.right(), d.up(), d.forward(), 1.0F);
            part.setOldPosAndRot();
            part.setPos(p.x, p.y - d.height() / 2.0F, p.z);
        }
    }

    public Vec3 localToWorld(double right, double up, double forward, float partialTick) {
        float yaw = (this.level().isClientSide ? Mth.rotLerp(partialTick, this.yRotO, this.getYRot()) : this.getYRot()) * (float) (Math.PI / 180.0);
        float pitch = (this.level().isClientSide ? this.drawnPitch(partialTick) : this.getXRot()) * (float) (Math.PI / 180.0);
        float rollRad = (this.level().isClientSide ? this.getRoll(partialTick) : this.syncedRoll()) * (float) (Math.PI / 180.0);
        Vec3 f = Vec3.directionFromRotation(pitch * (180.0F / (float)Math.PI), yaw * (180.0F / (float)Math.PI));
        Vec3 r0 = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 u0 = r0.cross(f);
        Vec3 r = r0.scale(Mth.cos(rollRad)).subtract(u0.scale(Mth.sin(rollRad)));
        Vec3 u = u0.scale(Mth.cos(rollRad)).add(r0.scale(Mth.sin(rollRad)));
        double cy = this.spec().centerY();
        Vec3 base = (this.level().isClientSide ? this.getPosition(partialTick) : this.position()).add(0.0, cy, 0.0);
        return base.add(r.scale(right)).add(u.scale(up - cy)).add(f.scale(forward));
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(this.getXRot(), this.getYRot());
    }

    private Vec3 forwardFlat() {
        return Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.orphanOf = -1;
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpXRot = xRot;
        this.lerpSteps = 3;
    }

    public double lerpTargetX() {
        return this.lerpSteps > 0 ? this.lerpX : this.getX();
    }

    public double lerpTargetY() {
        return this.lerpSteps > 0 ? this.lerpY : this.getY();
    }

    public double lerpTargetZ() {
        return this.lerpSteps > 0 ? this.lerpZ : this.getZ();
    }

    public float lerpTargetXRot() {
        return this.lerpSteps > 0 ? (float)this.lerpXRot : this.getXRot();
    }

    public float lerpTargetYRot() {
        return this.lerpSteps > 0 ? (float)this.lerpYRot : this.getYRot();
    }

    public void handleEntityEvent(byte id) {
        if (id >= 80 && id <= 89) {
            if ((id == 80 || id == 83 || id >= 87) && this.lerpSteps > 0) {
                this.moveTo(this.lerpX, this.lerpY, this.lerpZ, this.getYRot(), this.getXRot());
                this.lerpSteps = 0;
            }

            ClientHooks.munitionEvent(this, id);
        } else {
            super.handleEntityEvent(id);
        }
    }

    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(2.5).expandTowards(this.drawnOffset);
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 2560000.0;
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    private boolean waitsForLand() {
        this.landless = false;
        Vec3 v = this.getDeltaMovement();
        if (MunitionChunkLoader.loaded(this.level(), this.getBoundingBox().expandTowards(v).inflate(1.0))) {
            this.landWait = 0;
            return false;
        } else {
            GuidedMunition.State state = this.getState();
            boolean must = state == GuidedMunition.State.TAKEOFF || !this.getPassengers().isEmpty();
            boolean byMark = state != GuidedMunition.State.FALLING
                && Mth.square(this.target.x - this.getX()) + Mth.square(this.target.z - this.getZ()) < 256.0
                && !MunitionChunkLoader.loaded(
                    this.level(), new AABB(this.target.x - 16.0, 0.0, this.target.z - 16.0, this.target.x + 16.0, 0.0, this.target.z + 16.0)
                );
            if (must || byMark) {
                if (++this.landWait <= 200) {
                    if (this.landWait % 10 == 1) {
                        this.chunks.refresh((ServerLevel)this.level());
                    }

                    return true;
                }

                if (must) {
                    this.landWait = 0;
                    return false;
                }
            }

            this.landless = true;
            return false;
        }
    }

    private void flyFree(Vec3 motion) {
        if (this.isAddedToLevel()) {
            super.onRemovedFromLevel();
        }

        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        this.horizontalCollision = false;
        this.verticalCollision = false;
        this.setOnGround(false);
        GuidedMunition.State state = this.getState();
        if (state == GuidedMunition.State.FALLING) {
            int ground = UnloadedTerrain.heightAt((ServerLevel)this.level(), this.getX(), this.getZ());
            if (this.getY() < (ground == Integer.MIN_VALUE ? this.level().getSeaLevel() : ground)) {
                this.discard();
            }
        } else if (this.getY() < this.target.y - 1.0 && Mth.square(this.target.x - this.getX()) + Mth.square(this.target.z - this.getZ()) < 256.0) {
            this.detonate();
        } else if (this.flownByHand()) {
            int ground = UnloadedTerrain.heightAt((ServerLevel)this.level(), this.getX(), this.getZ());
            if (ground != Integer.MIN_VALUE && this.getY() < ground) {
                this.detonate();
            }
        }
    }

    boolean fliesFree() {
        return this.getPassengers().isEmpty() && !this.isPassenger();
    }

    boolean wantsLand() {
        return this.getState() == GuidedMunition.State.TAKEOFF || this.flownByHand();
    }

    public boolean watched() {
        if (!(this.level() instanceof ServerLevel server)) {
            return false;
        } else {
            long now = server.getGameTime();
            if (now != this.watchedAt) {
                this.watchedAt = now;
                this.watchedNow = false;

                for (ServerPlayer p : server.players()) {
                    if (p.getCamera() == this) {
                        this.watchedNow = true;
                        break;
                    }
                }
            }

            return this.watchedNow;
        }
    }

    public void guessedTarget() {
        this.targetGuessed = true;
    }

    public void ownAim(@Nullable BlockPos aim) {
        this.ownAim = aim;
    }

    @Nullable
    public BlockPos ownAim() {
        return this.ownAim;
    }

    private void settleTarget() {
        if (this.targetGuessed && MunitionChunkLoader.loaded(this.level(), BlockPos.containing(this.target.x, 0.0, this.target.z))) {
            this.targetGuessed = false;
            this.target = new Vec3(
                this.target.x, this.level().getHeight(Types.MOTION_BLOCKING, Mth.floor(this.target.x), Mth.floor(this.target.z)), this.target.z
            );
        }
    }

    private void holdMark(ServerLevel level) {
        GuidedMunition.State state = this.getState();
        long want = state != GuidedMunition.State.FALLING
                && state != GuidedMunition.State.DETONATED
                && state != GuidedMunition.State.IDLE
                && (this.target.x != 0.0 || this.target.z != 0.0)
            ? ChunkPos.asLong(Mth.floor(this.target.x) >> 4, Mth.floor(this.target.z) >> 4)
            : Long.MIN_VALUE;
        if (want != this.markHeld) {
            if (this.markTicket == null) {
                this.markTicket = UUID.nameUUIDFromBytes(("irondrone:mark:" + this.getUUID()).getBytes(StandardCharsets.UTF_8));
            }

            if (this.markHeld != Long.MIN_VALUE) {
                MunitionChunkLoader.letGoRound(level, this.markTicket, this.markHeld);
            }

            if (want != Long.MIN_VALUE) {
                MunitionChunkLoader.holdRound(level, this.markTicket, want);
            }

            this.markHeld = want;
        }
    }

    @Nullable
    public static Entity entity(Level level, int id) {
        Entity e = level.getEntity(id);
        if (e == null && id >= 0) {
            if (level.isClientSide) {
                return ClientHooks.standIn(id);
            } else {
                for (GuidedMunition m : TRACKED) {
                    if (m.getId() == id && m.level() == level && !m.isRemoved()) {
                        return m;
                    }
                }

                for (Su24mEntity jet : Su24mEntity.LOADED) {
                    if (jet.getId() == id && jet.level() == level && !jet.isRemoved()) {
                        return jet;
                    }
                }

                return HimarsRocketEntity.ballistic(level, id);
            }
        } else {
            return e;
        }
    }

    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    public Vec3 seenVelocity() {
        return this.seenVel;
    }

    public void takeUp(GuidedMunition standIn, Vec3 vel) {
        this.roll = this.rollO = standIn.roll;
        this.nose = this.noseO = standIn.nose;
        this.seenVel = vel;
    }

    public void drawnFrom(Vec3 offset) {
        this.drawnOffset = this.drawnOffsetO = offset;
    }

    public Vec3 drawnOffset(float partialTick) {
        return this.drawnOffsetO == Vec3.ZERO && this.drawnOffset == Vec3.ZERO ? Vec3.ZERO : this.drawnOffsetO.lerp(this.drawnOffset, partialTick);
    }

    public boolean orphaned() {
        return this.orphanOf >= 0 && this.isIdle() && !this.isPassenger();
    }

    public void removeVehicle() {
        Entity was = this.getVehicle();
        super.removeVehicle();
        if (this.level().isClientSide && was instanceof GuidedMunition && was.isRemoved() && this.getVehicle() == null && this.isIdle()) {
            this.orphanOf = was.getId();
        }
    }

    public boolean startRiding(Entity vehicle, boolean force) {
        boolean on = super.startRiding(vehicle, force);
        if (on) {
            this.orphanOf = -1;
        }

        return on;
    }

    private void rehang() {
        if (this.orphanOf >= 0
            && !this.isPassenger()
            && this.level().getEntity(this.orphanOf) instanceof GuidedMunition carrier
            && !carrier.isRemoved()
            && carrier instanceof Stores.Carrier) {
            this.startRiding(carrier, true);
        }
    }

    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        ClientHooks.munitionTracked(this);
    }

    public void onClientRemoval() {
        super.onClientRemoval();
        if (this.isFlying() && !this.isPassenger()) {
            ClientHooks.munitionUntracked(this);
        }
    }

    public boolean shouldBeSaved() {
        return super.shouldBeSaved()
            && (
                !(this.isFlying() && this.level() instanceof ServerLevel server)
                    || !server.getServer().isRunning()
                    || MunitionChunkLoader.loaded(server, this.blockPosition())
            );
    }

    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide && reason.shouldDestroy()) {
            for (Entity e : List.copyOf(this.getPassengers())) {
                if (e instanceof GuidedMunition m && m.isIdle()) {
                    m.discard();
                }
            }
        }

        super.remove(reason);
        if (this.level() instanceof ServerLevel server) {
            if (reason.shouldDestroy()) {
                GONE.add(this.getUUID());
            }

            TRACKED.remove(this);
            this.chunks.releaseAll(server);
            if (this.markHeld != Long.MIN_VALUE && this.markTicket != null) {
                MunitionChunkLoader.letGoRound(server, this.markTicket, this.markHeld);
                this.markHeld = Long.MIN_VALUE;
            }
        }
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putByte("State", (byte)this.getState().ordinal());
        tag.putByte("WingRight", (byte)this.wing(GuidedMunition.PartKind.WING_RIGHT).ordinal());
        tag.putByte("WingLeft", (byte)this.wing(GuidedMunition.PartKind.WING_LEFT).ordinal());
        tag.putDouble("TargetX", this.target.x);
        tag.putDouble("TargetY", this.target.y);
        tag.putDouble("TargetZ", this.target.z);
        if (this.targetGuessed) {
            tag.putBoolean("TargetGuessed", true);
        }

        if (this.ownAim != null) {
            tag.putLong("OwnAim", this.ownAim.asLong());
        }

        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }

        ListTag routeTag = new ListTag();

        for (Vec3 p : this.route) {
            CompoundTag point = new CompoundTag();
            point.putDouble("X", p.x);
            point.putDouble("Z", p.z);
            routeTag.add(point);
        }

        tag.put("Route", routeTag);
        tag.putInt("RouteIndex", this.routeIndex);
        tag.putDouble("Altitude", this.altitude);
        tag.putInt("StateTicks", this.stateTicks);
        tag.putInt("FlightTicks", this.flightTicks);
        tag.putDouble("Speed", this.speed);
        tag.putFloat("BodyHealth", this.bodyHealth);
        tag.putFloat("WingRightHealth", this.wingRightHealth);
        tag.putFloat("WingLeftHealth", this.wingLeftHealth);
        tag.putInt("FallSide", this.fallSide);
        tag.putFloat("Roll", this.syncedRoll());
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        GuidedMunition.State state = GuidedMunition.State.values()[Mth.clamp(tag.getByte("State"), 0, GuidedMunition.State.values().length - 1)];
        this.entityData.set(DATA_STATE, (byte)(state == GuidedMunition.State.DETONATED ? GuidedMunition.State.IDLE : state).ordinal());
        if (state == GuidedMunition.State.DETONATED) {
            this.discard();
        }

        this.entityData.set(DATA_WING_RIGHT, (byte)Mth.clamp(tag.getByte("WingRight"), 0, 2));
        this.entityData.set(DATA_WING_LEFT, (byte)Mth.clamp(tag.getByte("WingLeft"), 0, 2));
        this.target = new Vec3(tag.getDouble("TargetX"), tag.getDouble("TargetY"), tag.getDouble("TargetZ"));
        this.targetGuessed = tag.getBoolean("TargetGuessed");
        this.ownAim = tag.contains("OwnAim") ? BlockPos.of(tag.getLong("OwnAim")) : null;
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.route.clear();

        for (Tag t : tag.getList("Route", 10)) {
            CompoundTag point = (CompoundTag)t;
            this.route.add(new Vec3(point.getDouble("X"), 0.0, point.getDouble("Z")));
        }

        this.routeIndex = tag.getInt("RouteIndex");
        this.altitude = tag.contains("Altitude") ? tag.getDouble("Altitude") : this.spec().cruiseHeight();
        this.stateTicks = tag.getInt("StateTicks");
        this.flightTicks = tag.getInt("FlightTicks");
        this.speed = tag.getDouble("Speed");
        if (tag.contains("BodyHealth")) {
            this.bodyHealth = tag.getFloat("BodyHealth");
            this.wingRightHealth = tag.getFloat("WingRightHealth");
            this.wingLeftHealth = tag.getFloat("WingLeftHealth");
        }

        this.fallSide = tag.getInt("FallSide");
        this.entityData.set(DATA_ROLL, tag.getFloat("Roll"));
        if (!this.level().isClientSide && state != GuidedMunition.State.IDLE && state != GuidedMunition.State.DETONATED) {
            TRACKED.add(this);
        }
    }

    public record PartDef(String name, GuidedMunition.PartKind kind, float width, float height, double right, double up, double forward) {
    }

    public static enum PartKind {
        BODY,
        WING_RIGHT,
        WING_LEFT;
    }

    public record Spec(
        double cruiseSpeed,
        double diveSpeed,
        double turnRate,
        int launchTicks,
        double launchClimb,
        double cruiseHeight,
        double diveSlope,
        float explosionPower,
        float bodyHealth,
        float wingHealth,
        double centerY,
        int lingerTicks
    ) {
    }

    public static enum State {
        IDLE,
        LAUNCH,
        CRUISE,
        DIVE,
        FALLING,
        DETONATED,
        LOITER,
        TAKEOFF,
        DROP;
    }

    public static enum WingState {
        OK,
        DAMAGED,
        OFF;
    }
}
