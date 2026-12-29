package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.data.SoundKeyframeData;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Strela10Entity extends TrackedVehicle implements GeoEntity, AirDefence {
    public static final int MAX_AMMO = 4;
    public static final double SEARCH_RANGE = 1200.0;
    public static final double ENGAGE_RANGE = 1000.0;
    public static final double MIN_RANGE = 25.0;
    private static final float TURRET_RATE = 6.0F;
    private static final float LAUNCHER_RATE = 5.0F;
    private static final float MAX_ELEVATION = 80.0F;
    private static final float AIM_TOLERANCE = 10.0F;
    private static final int RELOAD_TICKS = 50;
    public static final int AUTO_RELOAD_TICKS = 300;
    private static final float MAX_HEALTH = 80.0F;
    private static final float BLAST_FACTOR = 2.0F;
    private static final float ARMOUR = 0.7F;
    public static final int WRECK_TICKS = 3600;
    public static final float LOCK_CONE = 4.0F;
    public static final int LOCK_TICKS = 12;
    private static final double HULL_FRONT = 3.5;
    private static final double HULL_REAR = 3.1875;
    private static final double HULL_HALF_WIDTH = 1.5625;
    public static final double TURRET_BACK = 1.375;
    public static final double TRUNNION_Y = 2.90625;
    private static final double TUBE_FORWARD = 1.53125;
    private static final double TUBE_UP = 0.03125;
    private static final double[] TUBE_RIGHT = new double[]{-0.53125, -0.875, 0.53125, 0.875};
    private static final double SIGHT_OVER_TRUNNION = 0.6125;
    private static final double RIDER_EYE = 1.02;
    private static final double DRIVER_RIGHT = -0.71875;
    private static final double DRIVER_UP = 1.25;
    private static final double DRIVER_FORWARD = 1.5;
    public static final int SEAT_OPERATOR = 0;
    public static final int SEAT_DRIVER = 1;
    public static final double[] WHEEL_Z = new double[]{-30.5, -18.0, -5.5, 7.0, 18.0, 29.5};
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        3.5,
        3.1875,
        1.5625,
        2.0F,
        4,
        1.3125,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.3125, 2.6875, 0.20625, false),
            new Suspension.Contact(1.3125, 2.6875, 0.20625, false),
            new Suspension.Contact(-1.3125, -2.5625, 0.20625, false),
            new Suspension.Contact(1.3125, -2.5625, 0.20625, false),
            new Suspension.Contact(0.0, -2.0, 0.25, false),
            new Suspension.Contact(0.0, 0.0, 0.25, false),
            new Suspension.Contact(0.0, 2.0, 0.25, false)
        },
        3.3,
        0.5,
        0.18,
        0.013,
        0.045,
        3.4F,
        35.0
    );
    private static final EntityDataAccessor<Float> DATA_TURRET = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LAUNCHER = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_AMMO = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_MODE = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_RELOAD = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_RESERVE = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_LOCK = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_COOLING = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_OPERATOR = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DESIGNATED = SynchedEntityData.defineId(Strela10Entity.class, EntityDataSerializers.INT);
    private static final byte EVENT_DESTROYED = 80;
    private static final byte EVENT_LAUNCH = 81;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID owner;
    private float health = this.maxHealth();
    private int cooldown;
    private int autoReload;
    private int targetless = 40;
    private static final int LOST_HOLD = 40;
    private int nextTube;
    private final List<StrelaMissileEntity> inFlight = new ArrayList<>();
    public float turretO;
    public float turret;
    public float launcherO;
    public float launcher;
    private boolean lidsOpened;
    public static final double BALLISTIC_CEILING = 3000.0;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.3, 1.3125, 2.5375), new Vec3(1.3, 1.3125, 2.5375)};
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(-1.11875, 1.4, 1.1, -0.31875, 2.3, 1.9)),
        new GroundVehicle.SeatSpot(0, new AABB(-1.25, 1.8, -2.45, 1.25, 3.45, 0.2))
    };
    private int reserve = this.maxReserve();
    private FireRules rules = FireRules.DEFAULT;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.strela10.idle");
    private static final RawAnimation DESTROY = RawAnimation.begin().thenPlay("animation.strela10.destroy").thenLoop("animation.strela10.wreck");
    private static final RawAnimation BURNING = RawAnimation.begin().thenLoop("animation.strela10.wreck");
    private static final RawAnimation LIDS_OPEN = RawAnimation.begin().thenPlay("animation.strela10.lids_open");
    private static final RawAnimation LIDS_CLOSE = RawAnimation.begin().thenPlay("animation.strela10.lids_close");

    public Strela10Entity(EntityType<? extends Strela10Entity> type, Level level) {
        super(type, level, CHASSIS);
    }

    protected Strela10Entity(
        EntityType<? extends Strela10Entity> type, Level level, TrackedVehicle.Chassis chassis, GroundVehicle.Body body, Suspension.Contact[] contacts
    ) {
        super(type, level, chassis, body, contacts);
    }

    protected Strela10Entity(EntityType<? extends Strela10Entity> type, Level level, TrackedVehicle.Chassis chassis) {
        super(type, level, chassis);
    }

    protected Strela10Entity(EntityType<? extends Strela10Entity> type, Level level, TrackedVehicle.Chassis chassis, int extraParts) {
        super(type, level, chassis, extraParts);
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    @Override
    public byte siteKind() {
        return 0;
    }

    @Override
    public int maxAmmo() {
        return 4;
    }

    public double searchRange() {
        return 1200.0;
    }

    public double engageRange() {
        return 1000.0;
    }

    protected double minRange() {
        return 25.0;
    }

    protected float turretRate() {
        return 6.0F;
    }

    protected float launcherRate() {
        return 5.0F;
    }

    protected float maxElevation() {
        return 80.0F;
    }

    protected float aimTolerance() {
        return 10.0F;
    }

    protected float minElevation() {
        return 0.0F;
    }

    protected float restElevation() {
        return 0.0F;
    }

    protected boolean laying() {
        return true;
    }

    protected boolean stowedForTravel() {
        return false;
    }

    protected boolean folding() {
        return false;
    }

    protected int launchGap() {
        return 50;
    }

    protected boolean oneAtATime() {
        return true;
    }

    private boolean guiding() {
        for (StrelaMissileEntity m : this.inFlight) {
            if (!m.isRemoved() && m.targetId() >= 0) {
                return true;
            }
        }

        return false;
    }

    protected int autoReloadTicks() {
        return 300;
    }

    protected float maxHealth() {
        return 80.0F;
    }

    protected float blastFactor() {
        return 2.0F;
    }

    protected float armour() {
        return 0.7F;
    }

    public int tubes() {
        return 4;
    }

    protected int nextTube() {
        int tube = this.nextTube;
        this.nextTube = (this.nextTube + 1) % this.tubes();
        return tube;
    }

    @Nullable
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.STRELA_MISSILE.get()).create(this.level());
    }

    public Vec3 launchHeading(int tube) {
        return this.launchDirection();
    }

    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(distance);
    }

    protected Item vehicleItem() {
        return (Item)ModItems.STRELA10.get();
    }

    protected Item missileItem() {
        return (Item)ModItems.STRELA_MISSILE.get();
    }

    @Override
    public float bearing() {
        return this.getYRot() + this.turretYaw();
    }

    @Override
    public void trigger(Player player, boolean down) {
        if (down) {
            this.operatorFire(player);
        }
    }

    @Nullable
    @Override
    public UUID owner() {
        return this.owner;
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURRET, 0.0F);
        builder.define(DATA_LAUNCHER, 0.0F);
        builder.define(DATA_AMMO, this.maxAmmo());
        builder.define(DATA_MODE, (byte)Strela10Entity.Mode.HOSTILE.ordinal());
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_LOCK, (byte)0);
        builder.define(DATA_COOLING, false);
        builder.define(DATA_RELOAD, (byte)0);
        builder.define(DATA_RESERVE, this.maxReserve());
        builder.define(DATA_OPERATOR, -1);
        builder.define(DATA_HEALTH, this.maxHealth());
        builder.define(DATA_DESIGNATED, -1);
    }

    @Override
    public void setMode(Strela10Entity.Mode mode) {
        this.entityData.set(DATA_MODE, (byte)mode.ordinal());
    }

    @Nullable
    @Override
    public GuidedMunition currentTarget() {
        return GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET)) instanceof GuidedMunition m ? m : null;
    }

    @Override
    public double reach() {
        return this.engageRange();
    }

    @Override
    public void designate(int id) {
        this.entityData.set(DATA_DESIGNATED, id);
    }

    @Override
    public int designated() {
        int id = (Integer)this.entityData.get(DATA_DESIGNATED);
        if (!this.level().isClientSide
            && id >= 0
            && !AirDefence.standing(this.level(), id)
            && !this.standingBallistic(id)
            && AirDefence.standingJet(this, id) == null) {
            this.entityData.set(DATA_DESIGNATED, -1);
            return -1;
        } else {
            return id;
        }
    }

    @Nullable
    private Su24mEntity standingJet(@Nullable Entity e) {
        return e instanceof Su24mEntity jet && jet.targetable() && this.takesJets() ? jet : null;
    }

    @Nullable
    private Su24mEntity orderedJet() {
        int id = this.designated();
        Su24mEntity jet = id < 0 ? null : this.standingJet(GuidedMunition.entity(this.level(), id));
        return jet != null && this.aimOf(jet).distanceTo(this.trunnion()) <= this.searchRange() && this.canSee(jet) ? jet : null;
    }

    private boolean standingBallistic(int id) {
        HimarsRocketEntity r = this.engagesBallistic() ? HimarsRocketEntity.ballistic(this.level(), id) : null;
        return r != null && r.ballisticTarget();
    }

    public boolean hasConsole() {
        return false;
    }

    public float lockProgress() {
        return Math.min(1.0F, ((Byte)this.entityData.get(DATA_LOCK)).byteValue() / 12.0F);
    }

    public boolean locked() {
        return (Byte)this.entityData.get(DATA_LOCK) >= 12;
    }

    @Nullable
    @Override
    public Player operator() {
        return this.seated(DATA_OPERATOR);
    }

    public boolean reloading() {
        return this.level().isClientSide ? (Boolean)this.entityData.get(DATA_COOLING) : this.cooldown > 0;
    }

    public List<StrelaMissileEntity> missilesInFlight() {
        return Collections.unmodifiableList(this.inFlight);
    }

    private boolean aloftAt(Entity target) {
        for (StrelaMissileEntity m : this.inFlight) {
            if (m.targetId() == target.getId()) {
                return true;
            }
        }

        for (StrelaMissileEntity mx : List.copyOf(StrelaMissileEntity.FLYING)) {
            if (!mx.isRemoved() && mx.level() == this.level() && mx.targetId() == target.getId()) {
                return true;
            }
        }

        return false;
    }

    private boolean heldByOther(Entity target) {
        for (AirDefence other : List.copyOf(AirDefence.LOADED)) {
            Entity e = other.entity();
            if (other != this
                && e instanceof Strela10Entity site
                && !e.isRemoved()
                && e.level() == this.level()
                && e.getId() < this.getId()
                && Objects.equals(other.owner(), this.owner())
                && site.targetId() == target.getId()) {
                return true;
            }
        }

        return false;
    }

    public int reloadSeconds() {
        return (Byte)this.entityData.get(DATA_RELOAD);
    }

    @Override
    public Strela10Entity.Mode mode() {
        return Strela10Entity.Mode.values()[Mth.clamp((Byte)this.entityData.get(DATA_MODE), 0, 2)];
    }

    @Override
    public int ammo() {
        return (Integer)this.entityData.get(DATA_AMMO);
    }

    public float turretYaw() {
        return (Float)this.entityData.get(DATA_TURRET);
    }

    public float launcherPitch() {
        return (Float)this.entityData.get(DATA_LAUNCHER);
    }

    @Override
    public float integrity() {
        return Mth.clamp((Float)this.entityData.get(DATA_HEALTH) / this.maxHealth(), 0.0F, 1.0F);
    }

    @Override
    public float turretShown(float partialTick) {
        return Mth.rotLerp(partialTick, this.turretO, this.turret);
    }

    public boolean ready() {
        return !this.isWreck() && this.ammo() > 0 && (this.operator() != null || this.mode() != Strela10Entity.Mode.OFF && this.currentTarget() != null);
    }

    public boolean boardAny(Player player) {
        return this.board(player, 0) || this.board(player, 1);
    }

    public boolean board(Player player, int seat) {
        EntityDataAccessor<Integer> slot = seat == 1 ? DATA_DRIVER : DATA_OPERATOR;
        if (!this.isWreck() && this.seated(slot) == null) {
            if (player.getVehicle() == this) {
                this.entityData.set(seat == 1 ? DATA_OPERATOR : DATA_DRIVER, -1);
                this.entityData.set(slot, player.getId());
                return true;
            } else {
                this.entityData.set(slot, player.getId());
                if (!player.startRiding(this)) {
                    this.entityData.set(slot, -1);
                    return false;
                } else {
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.turretO = this.turret;
            this.launcherO = this.launcher;
            this.turret = this.turret + Mth.wrapDegrees(this.turretYaw() - this.turret) * 0.5F;
            this.launcher = this.launcher + (this.launcherPitch() - this.launcher) * 0.5F;
        } else {
            if ((Integer)this.entityData.get(DATA_RESERVE) != this.reserve) {
                this.entityData.set(DATA_RESERVE, this.reserve);
            }

            if (this.isWreck()) {
                if (this.wreckAge() > 3600L) {
                    this.discard();
                }
            } else {
                this.inFlight.removeIf(Entity::isRemoved);
                if (this.cooldown > 0) {
                    this.cooldown--;
                }

                if ((Boolean)this.entityData.get(DATA_COOLING) != this.cooldown > 0) {
                    this.entityData.set(DATA_COOLING, this.cooldown > 0);
                }

                this.autoReloadTick();
                if (!this.stowedForTravel() && !this.folding()) {
                    Player op = this.operator();
                    if (op != null) {
                        this.tickOperator(op);
                    } else {
                        this.entityData.set(DATA_LOCK, (byte)0);
                        Entity target = this.mode() == Strela10Entity.Mode.OFF ? null : this.orderedJet();
                        if (target == null && this.mode() != Strela10Entity.Mode.OFF) {
                            target = this.pickBallistic();
                        }

                        if (target == null && this.mode() != Strela10Entity.Mode.OFF) {
                            target = this.pickTarget();
                        }

                        if (target == null && this.mode() != Strela10Entity.Mode.OFF) {
                            target = this.pickJet();
                        }

                        this.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
                        if (target == null) {
                            if (this.mode() == Strela10Entity.Mode.OFF || ++this.targetless > 40) {
                                this.slew(this.idleBearing(), this.restElevation());
                            }
                        } else {
                            this.targetless = 0;
                            Vec3 pivot = this.trunnion();
                            Vec3 aim = this.aimOf(target);
                            double flight = this.flightTicks(aim.distanceTo(pivot));
                            Vec3 lead = (this.leadsTurret() ? aim.add(motionOf(target).scale(flight)) : aim).subtract(pivot);
                            float bearing = (float)(Mth.atan2(-lead.x, lead.z) * 180.0F / (float)Math.PI);
                            float elevation = (float)(Mth.atan2(lead.y, Math.sqrt(lead.x * lead.x + lead.z * lead.z)) * 180.0F / (float)Math.PI);
                            float wantTurret = Mth.wrapDegrees(bearing - this.getYRot());
                            float wantLauncher = Mth.clamp(elevation, this.minElevation(), this.maxElevation());
                            this.slew(wantTurret, wantLauncher);
                            boolean onTarget = Math.abs(Mth.wrapDegrees(wantTurret - this.turretYaw())) < this.aimTolerance()
                                && Math.abs(wantLauncher - this.launcherPitch()) < this.aimTolerance()
                                && elevation > -5.0F;
                            double range = aim.distanceTo(pivot);
                            if (onTarget
                                && this.cooldown == 0
                                && this.ammo() > 0
                                && this.canLaunch()
                                && range >= this.minRange()
                                && range <= this.engageRange()
                                && !this.aloftAt(target)
                                && (!this.oneAtATime() || !this.guiding())
                                && !this.holdFire(range)
                                && !(target instanceof HimarsRocketEntity r && !this.inWindow(r, pivot))) {
                                this.fire(target);
                            }
                        }
                    }
                } else {
                    this.entityData.set(DATA_LOCK, (byte)0);
                    this.entityData.set(DATA_TARGET, -1);
                    this.slew(this.idleBearing(), this.restElevation());
                }
            }
        }
    }

    private void tickOperator(Player op) {
        Entity ordered = this.hasConsole() ? this.ordered() : null;
        if (ordered != null) {
            this.layOn(ordered);
        } else {
            this.slew(Mth.wrapDegrees(op.getYRot() - this.getYRot()), Mth.clamp(-op.getXRot(), this.minElevation(), this.maxElevation()));
            Vec3 pivot = this.trunnion();
            Vec3 dir = this.sightDirection(op);
            Entity seen = null;
            double best = Math.cos(0.06981317F);
            boolean jets = FireRules.possible(this.siteKind(), MunitionTypes.SU24M);

            for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                if (jets && jet.level() == this.level() && jet.targetable()) {
                    Vec3 to = this.aimOf(jet).subtract(pivot);
                    double range = to.length();
                    double cos = !(range < this.minRange()) && !(range > this.engageRange()) ? to.dot(dir) / range : -1.0;
                    if (cos > best) {
                        best = cos;
                        seen = jet;
                    }
                }
            }

            for (GuidedMunition m : GuidedMunition.airborne(this.level())) {
                if (!FireRules.never(m) && FireRules.possible(this.siteKind(), MunitionTypes.of(m))) {
                    Vec3 to = m.getBoundingBox().getCenter().subtract(pivot);
                    double range = to.length();
                    double cos = !(range < this.minRange()) && !(range > this.engageRange()) ? to.dot(dir) / range : -1.0;
                    if (cos > best) {
                        best = cos;
                        seen = m;
                    }
                }
            }

            if (this.engagesBallistic()) {
                for (HimarsRocketEntity r : HimarsRocketEntity.ballistic(this.level())) {
                    if (this.inWindow(r, pivot)) {
                        Vec3 to = r.getBoundingBox().getCenter().subtract(pivot);
                        double range = to.length();
                        double cos = !(range < this.minRange()) && !(range > this.engageRange()) ? to.dot(dir) / range : -1.0;
                        if (cos > best) {
                            best = cos;
                            seen = r;
                        }
                    }
                }
            }

            if (seen != null && !this.canSee(seen)) {
                seen = null;
            }

            int previous = (Integer)this.entityData.get(DATA_TARGET);
            int lock = seen == null ? 0 : (seen.getId() == previous ? Math.min(12, (Byte)this.entityData.get(DATA_LOCK) + 1) : 1);
            this.entityData.set(DATA_TARGET, seen == null ? -1 : seen.getId());
            this.entityData.set(DATA_LOCK, (byte)lock);
        }
    }

    @Nullable
    private Entity ordered() {
        int id = this.designated();
        Entity e = id < 0 ? null : GuidedMunition.entity(this.level(), id);
        if (e instanceof GuidedMunition m) {
            return !FireRules.never(m) && FireRules.possible(this.siteKind(), MunitionTypes.of(m)) ? m : null;
        } else {
            return (Entity)(e instanceof HimarsRocketEntity r && this.engagesBallistic() && r.ballisticTarget() ? r : this.standingJet(e));
        }
    }

    private void layOn(Entity target) {
        Vec3 pivot = this.trunnion();
        Vec3 aim = this.aimOf(target);
        double range = aim.distanceTo(pivot);
        Vec3 lead = (this.leadsTurret() ? aim.add(motionOf(target).scale(this.flightTicks(range))) : aim).subtract(pivot);
        float wantTurret = Mth.wrapDegrees((float)(Mth.atan2(-lead.x, lead.z) * 180.0F / (float)Math.PI) - this.getYRot());
        float wantLauncher = Mth.clamp(
            (float)(Mth.atan2(lead.y, Math.sqrt(lead.x * lead.x + lead.z * lead.z)) * 180.0F / (float)Math.PI), this.minElevation(), this.maxElevation()
        );
        this.slew(wantTurret, wantLauncher);
        boolean onTarget = Math.abs(Mth.wrapDegrees(wantTurret - this.turretYaw())) < this.aimTolerance()
            && Math.abs(wantLauncher - this.launcherPitch()) < this.aimTolerance();
        boolean reachable = !(target instanceof HimarsRocketEntity r && !this.inWindow(r, pivot));
        boolean seen = onTarget && reachable && range >= this.minRange() && range <= this.engageRange() && this.canSee(target);
        int lock = !seen ? 0 : (target.getId() == this.entityData.get(DATA_TARGET) ? Math.min(12, (Byte)this.entityData.get(DATA_LOCK) + 1) : 1);
        this.entityData.set(DATA_TARGET, target.getId());
        this.entityData.set(DATA_LOCK, (byte)lock);
    }

    public boolean operatorFire(Player player) {
        Entity target = this.engagedTarget();
        if (player == this.operator() && this.locked() && target != null && this.cooldown <= 0 && this.ammo() > 0 && this.canLaunch()) {
            this.fire(target);
            return true;
        } else {
            this.level().playSound(null, this.getX(), this.trunnion().y, this.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6F, 1.4F);
            return false;
        }
    }

    private void autoReloadTick() {
        if (this.ammo() < this.maxAmmo() && this.reserve > 0) {
            if (++this.autoReload >= this.autoReloadTicks()) {
                this.autoReload = 0;
                this.reserve--;
                this.entityData.set(DATA_AMMO, this.ammo() + 1);
                this.level()
                    .playSound(
                        null, this.getX(), this.trunnion().y, this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 0.8F, 0.8F
                    );
            }
        } else {
            this.autoReload = 0;
        }

        int seconds = this.ammo() < this.maxAmmo() && this.reserve > 0 ? (this.autoReloadTicks() - this.autoReload + 19) / 20 : 0;
        if (seconds != this.reloadSeconds()) {
            this.entityData.set(DATA_RELOAD, (byte)seconds);
        }
    }

    private void slew(float wantTurret, float wantLauncher) {
        if (!this.laying()) {
            wantLauncher = this.restElevation();
        }

        float t = this.turretYaw();
        float l = this.launcherPitch();
        this.entityData.set(DATA_TURRET, Mth.wrapDegrees(t + Mth.clamp(Mth.wrapDegrees(wantTurret - t), -this.turretRate(), this.turretRate())));
        this.entityData.set(DATA_LAUNCHER, l + Mth.clamp(wantLauncher - l, -this.launcherRate(), this.launcherRate()));
    }

    @Nullable
    private GuidedMunition pickTarget() {
        GuidedMunition ordered = AirDefence.ordered(
            this, this.designated(), this.trunnion(), this.searchRange(), m -> FireRules.possible(this.siteKind(), MunitionTypes.of(m)) && this.canSee(m)
        );
        if (ordered != null) {
            return ordered;
        } else {
            GuidedMunition current = GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET)) instanceof GuidedMunition m
                    && m.isFlying()
                    && m.getState() != GuidedMunition.State.FALLING
                    && m.distanceTo(this) <= this.searchRange()
                    && this.rules.engages(this.siteKind(), m)
                ? m
                : null;
            if (Math.floorMod(this.tickCount + this.getId(), 5) != 0) {
                return current;
            } else {
                Strela10Entity.Mode mode = this.mode();
                GuidedMunition best = GuidedMunition.airborne(this.level())
                    .stream()
                    .filter(
                        mx -> mx.distanceTo(this) <= this.searchRange()
                            && (mode == Strela10Entity.Mode.ALL || !AirDefence.ours(this, mx))
                            && AirDefence.wanted(this, mx)
                    )
                    .sorted(Comparator.comparingInt(this::rank).thenComparingDouble(mx -> mx.distanceToSqr(this)))
                    .filter(this::canSee)
                    .findFirst()
                    .orElse(null);
                if (best != null
                    && best != current
                    && current != null
                    && this.canSee(current)
                    && (mode == Strela10Entity.Mode.ALL || !AirDefence.ours(this, current))
                    && AirDefence.wanted(this, current)) {
                    int b = this.rank(best);
                    int c = this.rank(current);
                    return b >= c && (b != c || !(best.distanceToSqr(this) < current.distanceToSqr(this) * 0.25)) ? current : best;
                } else {
                    return best;
                }
            }
        }
    }

    public boolean engagesBallistic() {
        return false;
    }

    @Nullable
    private HimarsRocketEntity pickBallistic() {
        if (this.engagesBallistic()
            && (
                !AirDefence.standing(this.level(), this.designated())
                    || !FireRules.possible(this.siteKind(), MunitionTypes.of((GuidedMunition)GuidedMunition.entity(this.level(), this.designated())))
            )) {
            Vec3 eye = this.trunnion();
            double reach = this.searchRange();
            HimarsRocketEntity picked = HimarsRocketEntity.ballistic(this.level(), this.designated());
            if (picked != null && this.wantedBallistic(picked, eye, reach) && this.canSee(picked)) {
                return picked;
            } else {
                HimarsRocketEntity current = GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET)) instanceof HimarsRocketEntity r
                        && this.wantedBallistic(r, eye, reach)
                    ? r
                    : null;
                if (Math.floorMod(this.tickCount + this.getId(), 5) != 0) {
                    return current;
                } else {
                    List<HimarsRocketEntity> wanted = HimarsRocketEntity.ballistic(this.level())
                        .stream()
                        .filter(rx -> this.wantedBallistic(rx, eye, reach) && !this.takenByOther(rx))
                        .toList();
                    boolean free = wanted.stream().anyMatch(rx -> !this.aloftAt(rx) && !this.heldByOther(rx));
                    return current == null || !this.canSee(current) || free && this.heldByOther(current)
                        ? wanted.stream()
                            .sorted(
                                Comparator.<HimarsRocketEntity, Boolean>comparing(rx -> this.aloftAt(rx) || this.heldByOther(rx))
                                    .thenComparing(rx -> rx.getDeltaMovement().y >= 0.0)
                                    .thenComparingDouble(rx -> rx.getBoundingBox().getCenter().distanceToSqr(eye))
                            )
                            .filter(this::canSee)
                            .findFirst()
                            .orElse(null)
                        : current;
                }
            }
        } else {
            return null;
        }
    }

    private boolean wantedBallistic(HimarsRocketEntity r, Vec3 eye, double reach) {
        return r.ballisticTarget()
            && r.getBoundingBox().getCenter().distanceToSqr(eye) <= reach * reach
            && motionOf(r).y < 0.0
            && (this.mode() == Strela10Entity.Mode.ALL || !AirDefence.ours(this, r.ownerId()));
    }

    private boolean inWindow(HimarsRocketEntity r, Vec3 eye) {
        Vec3 at = this.aimOf(r);
        Vec3 v = motionOf(r);
        if (v.y >= 0.0) {
            return false;
        } else {
            Vec3 meet = at.add(v.scale(this.flightTicks(at.distanceTo(eye))));
            meet = at.add(v.scale(this.flightTicks(meet.distanceTo(eye))));
            return meet.distanceTo(eye) <= this.engageRange() && meet.y - eye.y <= 3000.0 && meet.y > eye.y;
        }
    }

    private boolean takenByOther(HimarsRocketEntity r) {
        int most = this.rules().economy().oneEach ? 1 : 3;
        int on = 0;

        for (AirDefence other : List.copyOf(AirDefence.LOADED)) {
            Entity e = other.entity();
            if (other != this
                && e instanceof Strela10Entity site
                && !e.isRemoved()
                && e.level() == this.level()
                && e.getId() < this.getId()
                && Objects.equals(other.owner(), this.owner())
                && site.targetId() == r.getId()) {
                if (++on >= most) {
                    return true;
                }
            }
        }

        return false;
    }

    private int rank(GuidedMunition m) {
        return (this.aloftAt(m) ? 4 : 0) + (this.heldByOther(m) ? 2 : 0) + (AirDefence.fast(m) ? 0 : 1);
    }

    private boolean canSee(Entity m) {
        Vec3 eye = this.trunnion();
        Vec3 at = this.aimOf(m);
        return Ballistics.clearLine(this.level(), eye, at, this);
    }

    public Vec3 trunnion() {
        return this.local(0.0, 2.90625, -1.375);
    }

    public Vec3 sightDirection(Player op) {
        return this.launchDirection();
    }

    public Vec3 launchDirection() {
        return Vec3.directionFromRotation(-this.launcherPitch(), this.getYRot() + this.turretYaw());
    }

    public Vec3 tubeExit(int tube) {
        float bearing = (this.getYRot() + this.turretYaw()) * (float) (Math.PI / 180.0);
        Vec3 right = new Vec3(-Mth.cos(bearing), 0.0, -Mth.sin(bearing));
        Vec3 dir = this.launchDirection();
        Vec3 up = dir.cross(right).normalize().scale(-1.0);
        return this.trunnion().add(right.scale(TUBE_RIGHT[Math.floorMod(tube, 4)])).add(up.scale(0.03125)).add(dir.scale(1.53125));
    }

    @Nullable
    @Override
    public Entity engagedTarget() {
        Entity e = GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET));
        return !(e instanceof GuidedMunition)
                && !(e instanceof Su24mEntity jet && jet.targetable())
                && !(e instanceof HimarsRocketEntity r && r.ballisticTarget())
            ? null
            : e;
    }

    @Nullable
    private Su24mEntity pickJet() {
        return Su24mEntity.nearestFor(this, this.trunnion(), this.searchRange(), this.mode() == Strela10Entity.Mode.ALL, e -> true);
    }

    @Override
    public boolean netBack() {
        return this.operator() != null
            || this.targetId() >= 0
            || Math.abs(Mth.wrapDegrees(this.turretYaw() - this.idleBearing())) > 4.0F
            || Math.abs(this.launcherPitch() - this.restElevation()) > 4.0F;
    }

    protected float idleBearing() {
        return 0.0F;
    }

    protected boolean leadsTurret() {
        return true;
    }

    public int targetId() {
        return (Integer)this.entityData.get(DATA_TARGET);
    }

    private Vec3 aimOf(Entity e) {
        return e instanceof Su24mEntity jet ? (this instanceof SamVehicle ? jet.middle() : jet.heat()) : e.getBoundingBox().getCenter();
    }

    private static Vec3 motionOf(Entity e) {
        return e instanceof Su24mEntity jet ? jet.motion() : e.getDeltaMovement();
    }

    private void fire(Entity target) {
        StrelaMissileEntity missile = this.newMissile();
        if (missile != null) {
            int tube = this.nextTube();
            Vec3 exit = this.tubeExit(tube);
            missile.fire(exit, this.launchHeading(tube), target);
            missile.setShooter(this);
            this.level().addFreshEntity(missile);
            this.inFlight.add(missile);
            this.entityData.set(DATA_AMMO, this.ammo() - 1);
            this.cooldown = this.launchGap();
            if (!missile.coldStart()) {
                this.launchSound(exit);
            }

            this.level().broadcastEntityEvent(this, (byte)(81 + tube));
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 80) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 1.0, 0.0), 5.0F);
        } else if (id >= 81 && id < 81 + this.tubes()) {
            ClientHooks.missileLaunch(this.level(), this.tubeExit(id - 81), this.launchHeading(id - 81), this.position());
            this.launched(id - 81);
            this.rock(this.tubeExit(id - 81), this.launchHeading(id - 81), this.launchPush());
        } else {
            super.handleEntityEvent(id);
        }
    }

    public void motorLit(Vec3 at) {
        this.launchSound(at);
    }

    protected void launchSound(Vec3 exit) {
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, exit.x, exit.y, exit.z, 400.0, DistantSoundPayload.launch(exit.x, exit.y, exit.z), new CustomPacketPayload[0]
        );
    }

    protected double launchPush() {
        return 0.01;
    }

    protected boolean canLaunch() {
        return true;
    }

    protected String nameKey() {
        return "entity.irondrone.strela10";
    }

    protected void launched(int tube) {
    }

    @Override
    public Vec3[] headlamps() {
        return HEADLAMPS;
    }

    @Override
    protected GroundVehicle.SeatSpot[] seatSpots() {
        return SEAT_SPOTS;
    }

    @Override
    protected boolean seatFree(int seat) {
        return this.seated(seat == 1 ? DATA_DRIVER : DATA_OPERATOR) == null;
    }

    @Nullable
    @Override
    protected Player standInDriver() {
        return this.operator();
    }

    public final Item missile() {
        return this.missileItem();
    }

    public void loadMissiles(Player player, ItemStack stack) {
        if (!this.isWreck() && stack.is(this.missileItem())) {
            int load = Math.min(this.maxAmmo() - this.ammo(), player.getAbilities().instabuild ? this.maxAmmo() : stack.getCount());
            if (load > 0) {
                this.entityData.set(DATA_AMMO, this.ammo() + load);
                stack.consume(load, player);
                this.level()
                    .playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
            }

            this.status(player);
        }
    }

    @Override
    public void packUp() {
        this.ejectPassengers();
        this.spawnAtLocation(this.packed(new ItemStack(this.vehicleItem())));
        this.discard();
    }

    protected boolean canAddPassenger(Entity passenger) {
        return !this.isWreck() && this.getPassengers().size() < 2 && passenger instanceof Player;
    }

    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        this.hatch(passenger);
        if (!this.level().isClientSide
            && (Integer)this.entityData.get(DATA_OPERATOR) != passenger.getId()
            && (Integer)this.entityData.get(DATA_DRIVER) != passenger.getId()) {
            this.entityData.set(this.seated(DATA_OPERATOR) == null ? DATA_OPERATOR : DATA_DRIVER, passenger.getId());
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        this.hatch(passenger);
        if (!this.level().isClientSide && (Integer)this.entityData.get(DATA_OPERATOR) == passenger.getId()) {
            this.entityData.set(DATA_OPERATOR, -1);
        }
    }

    private void hatch(Entity passenger) {
        if (!this.level().isClientSide && passenger instanceof Player && !this.isWreck()) {
            this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 1.0F, 0.9F);
        }
    }

    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        if (passenger.getId() == (Integer)this.entityData.get(DATA_DRIVER)) {
            return this.onHull(-0.71875, 1.25, 1.5);
        } else {
            double p = this.launcherPitch() * (float) (Math.PI / 180.0);
            double t = this.turretYaw() * (float) (Math.PI / 180.0);
            double ahead = -0.6125 * Math.sin(p);
            return this.onHull(ahead * Math.sin(t), 2.90625 + 0.6125 * Math.cos(p) - 1.02, -1.375 + ahead * Math.cos(t));
        }
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        float turned = this.getYRot() - this.yRotO;
        passenger.setYRot(passenger.getYRot() + turned);
        passenger.setYHeadRot(passenger.getYHeadRot() + turned);
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 side = new Vec3(-fwd.z, 0.0, fwd.x).scale(this.body.halfWidth() + 0.8);

        for (Vec3 spot : new Vec3[]{this.position().add(side), this.position().subtract(side), this.position().add(fwd.scale(-this.body.rear() - 0.8))}) {
            for (int up : new int[]{0, 1, -1}) {
                Vec3 standing = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), BlockPos.containing(spot).above(up), true);
                if (standing != null) {
                    return standing;
                }
            }
        }

        return super.getDismountLocationForPassenger(passenger);
    }

    private void status(Player player) {
        player.displayClientMessage(
            Component.translatable(
                    "message.irondrone.sam.status",
                    new Object[]{
                        Component.translatable(this.nameKey()),
                        Component.translatable("message.irondrone.strela.mode." + this.mode().name().toLowerCase(Locale.ROOT)),
                        this.ammo(),
                        this.maxAmmo()
                    }
                )
                .withStyle(this.mode() == Strela10Entity.Mode.OFF ? ChatFormatting.GRAY : ChatFormatting.GREEN),
            true
        );
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * this.blastFactor() : amount * this.armour());
            this.entityData.set(DATA_HEALTH, Math.max(0.0F, this.health));
            if (this.health <= 0.0F) {
                this.knockOut();
            }

            return true;
        } else {
            return false;
        }
    }

    private void knockOut() {
        Vec3 c = this.position().add(0.0, 1.0, 0.0);
        this.markWrecked();
        this.entityData.set(DATA_TARGET, -1);
        this.level().broadcastEntityEvent(this, (byte)80);
        this.ejectPassengers();
        LOADED.remove(this);
        AirDefenceSites.get(((ServerLevel)this.level()).getServer()).remove(this.getUUID());
        this.level()
            .explode(
                this,
                null,
                null,
                c.x,
                c.y,
                c.z,
                3.0F,
                false,
                ExplosionInteraction.NONE,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.explosion(this, c.x, c.y, c.z, 5.0F), new CustomPacketPayload[0]
        );
    }

    public ItemStack getPickResult() {
        return new ItemStack(this.vehicleItem());
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide && !this.isWreck()) {
            LOADED.add(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.level().isClientSide) {
            LOADED.remove(this);
        }

        if (this.getRemovalReason() != null && this.getRemovalReason().shouldDestroy() && this.level() instanceof ServerLevel server) {
            AirDefenceSites.get(server.getServer()).remove(this.getUUID());
        }
    }

    @Override
    public int reserve() {
        return this.level().isClientSide ? (Integer)this.entityData.get(DATA_RESERVE) : this.reserve;
    }

    @Override
    public void setReserve(int missiles) {
        this.reserve = Mth.clamp(missiles, 0, this.maxReserve());
    }

    @Override
    public int resupply(int missiles) {
        int took = Math.max(0, Math.min(missiles, this.maxReserve() - this.reserve));
        this.reserve += took;
        return took;
    }

    @Override
    public FireRules rules() {
        return this.rules;
    }

    @Override
    public void setRules(FireRules rules) {
        this.rules = rules;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Ammo", this.ammo());
        tag.putByte("Mode", (byte)this.mode().ordinal());
        tag.putLong("Rules", this.rules.pack());
        tag.putLongArray("RulesOwn", this.rules.own());
        tag.putInt("Reserve", this.reserve);
        tag.putFloat("Health", this.health);
        tag.putFloat("Turret", this.turretYaw());
        tag.putInt("AutoReload", this.autoReload);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_AMMO, Mth.clamp(tag.getInt("Ammo"), 0, this.maxAmmo()));
        this.entityData.set(DATA_MODE, tag.getByte("Mode"));
        if (tag.contains("Rules")) {
            this.rules = FireRules.unpack(tag.getLong("Rules")).withOwn(tag.getLongArray("RulesOwn"));
        }

        this.reserve = tag.contains("Reserve") ? Mth.clamp(tag.getInt("Reserve"), 0, this.maxReserve()) : this.maxReserve();
        this.entityData.set(DATA_TURRET, tag.getFloat("Turret"));
        this.autoReload = tag.getInt("AutoReload");
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.maxHealth();
        this.entityData.set(DATA_HEALTH, this.health);
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(CamoNet.controller(this, "strela10"));
        controllers.add(
            new AnimationController(
                    this, "main", 0, state -> this.isWreck() ? state.setAndContinue(this.wreckAge() < 60L ? DESTROY : BURNING) : state.setAndContinue(IDLE)
                )
                .setSoundKeyframeHandler(event -> {
                    SoundKeyframeData data = event.getKeyframeData();
                    SoundEvent sound = (SoundEvent)BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.tryParse(data.getSound()));
                    if (sound != null) {
                        this.level().playLocalSound(this.getX(), this.getY() + 1.0, this.getZ(), sound, SoundSource.NEUTRAL, 1.0F, 1.0F, false);
                    }
                })
        );
        controllers.add(new AnimationController(this, "lids", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else if (this.ready()) {
                this.lidsOpened = true;
                return state.setAndContinue(LIDS_OPEN);
            } else {
                return this.lidsOpened ? state.setAndContinue(LIDS_CLOSE) : PlayState.STOP;
            }
        }));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public static enum Mode {
        OFF,
        ALL,
        HOSTILE;
    }
}
