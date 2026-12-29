package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.Arrays;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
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
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;
import software.bernie.geckolib.util.GeckoLibUtil;

public class GepardEntity extends TrackedVehicle implements GeoEntity, CannonAirDefence {
    public static final double SEARCH_RANGE = 1000.0;
    public static final double ENGAGE_RANGE = 800.0;
    public static final double RANGE = 1000.0;
    public static final double ROUND_SPEED = 58.0;
    public static final int MAX_AMMO = 640;
    public static final int RELOAD_TICKS = 400;
    private static final float TURRET_RATE = 6.0F;
    private static final float GUN_RATE = 5.0F;
    private static final float MIN_ELEVATION = -5.0F;
    private static final float MAX_ELEVATION = 85.0F;
    private static final float RESYNC = 40.0F;
    private static final float SPREAD = 0.35F;
    private static final float BOT_TOLERANCE = 2.0F;
    private static final float LIVING_DAMAGE = 14.0F;
    private static final float VEHICLE_DAMAGE = 25.0F;
    private static final float SIGHT_CONE = 25.0F;
    public static final int BURST = 20;
    public static final int BURST_PAUSE = 12;
    private static final int SEARCH_TICKS = 4;
    private static final float MAX_HEALTH = 120.0F;
    private static final float BLAST_FACTOR = 2.0F;
    private static final float ARMOUR = 0.4F;
    public static final int WRECK_TICKS = 3600;
    public static final float BEST_KILL_CHANCE = 0.05F;
    public static final double PROXIMITY = 2.5;
    public static final float FRAGMENTS = 0.5F;
    public static final double EASY_SPEED = 2.5;
    private static final double HULL_FRONT = 3.625;
    private static final double HULL_REAR = 3.9375;
    private static final double HULL_HALF_WIDTH = 1.6875;
    public static final double RING_FORWARD = 0.28125;
    public static final double RING_Y = 1.75;
    public static final double TRUNNION_BACK = 0.1875;
    public static final double TRUNNION_Y = 2.3125;
    public static final double GUN_SIDE = 1.03125;
    public static final double BARREL_UP = 0.0;
    public static final double MUZZLE = 3.79375;
    private static final double SEAT_Y = 2.55;
    private static final double DRIVER_RIGHT = 0.59375;
    private static final double DRIVER_UP = 1.23;
    private static final double DRIVER_FORWARD = 2.5;
    public static final double[] WHEEL_Z = new double[]{-40.0, -29.0, -18.0, -7.0, 5.0, 16.0, 27.0};
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        3.625,
        3.9375,
        1.6875,
        1.875F,
        5,
        1.34375,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.34375, 3.09375, 0.40625, false),
            new Suspension.Contact(1.34375, 3.09375, 0.40625, false),
            new Suspension.Contact(-1.34375, -2.4375, 0.34375, false),
            new Suspension.Contact(1.34375, -2.4375, 0.34375, false),
            new Suspension.Contact(0.0, -2.2, 0.4375, false),
            new Suspension.Contact(0.0, 0.0, 0.4375, false),
            new Suspension.Contact(0.0, 2.2, 0.4375, false)
        },
        2.9,
        0.55,
        0.16,
        0.009,
        0.035,
        2.6F,
        31.0
    );
    public static final byte EVENT_SHOT_RIGHT = 80;
    public static final byte EVENT_SHOT_LEFT = 81;
    public static final byte EVENT_TRACER_RIGHT = 82;
    public static final byte EVENT_TRACER_LEFT = 83;
    public static final byte EVENT_DESTROYED = 84;
    private static final EntityDataAccessor<Float> DATA_TURRET = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_GUNS = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_AMMO = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_MODE = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_RELOAD = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_RESERVE = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GUNNER = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(GepardEntity.class, EntityDataSerializers.FLOAT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID owner;
    private float health = 120.0F;
    private int reload;
    private int burstLeft = 20;
    private int burstPause;
    private int designated = -1;
    private boolean trigger;
    private boolean rightBarrel;
    private final FireControl fireControl = new FireControl();
    public float turretO;
    public float turret;
    public float gunsO;
    public float guns;
    public float radarO;
    public float radar;
    public float recoilRight;
    public float recoilLeft;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.34375, 1.46875, 3.5875), new Vec3(1.34375, 1.46875, 3.5875)};
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(0.19374999999999998, 1.4, 2.05, 0.99375, 2.3, 2.95)),
        new GroundVehicle.SeatSpot(0, new AABB(-1.45, 2.1, -1.16875, 1.45, 4.1, 1.73125))
    };
    private int reserve = 1280;
    private int lastShot;
    private static final int TOP_UP_AFTER = 200;
    private FireRules rules = FireRules.DEFAULT;

    public GepardEntity(EntityType<? extends GepardEntity> type, Level level) {
        this(type, level, CHASSIS);
    }

    protected GepardEntity(EntityType<? extends GepardEntity> type, Level level, TrackedVehicle.Chassis chassis) {
        super(type, level, chassis);
        this.health = this.maxHealth();
        this.reserve = this.maxAmmo() * 2;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURRET, 0.0F);
        builder.define(DATA_GUNS, 0.0F);
        builder.define(DATA_AMMO, this.maxAmmo());
        builder.define(DATA_MODE, (byte)Strela10Entity.Mode.HOSTILE.ordinal());
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_RELOAD, (byte)0);
        builder.define(DATA_RESERVE, this.maxAmmo() * 2);
        builder.define(DATA_GUNNER, -1);
        builder.define(DATA_HEALTH, this.maxHealth());
    }

    @Override
    public float integrity() {
        return Mth.clamp((Float)this.entityData.get(DATA_HEALTH) / this.maxHealth(), 0.0F, 1.0F);
    }

    @Override
    public float turretShown(float partialTick) {
        return Mth.rotLerp(partialTick, this.turretO, this.turret);
    }

    @Override
    public byte siteKind() {
        return 1;
    }

    @Override
    public Strela10Entity.Mode mode() {
        return Strela10Entity.Mode.values()[Mth.clamp((Byte)this.entityData.get(DATA_MODE), 0, 2)];
    }

    @Override
    public void setMode(Strela10Entity.Mode mode) {
        this.entityData.set(DATA_MODE, (byte)mode.ordinal());
    }

    @Override
    public int ammo() {
        return (Integer)this.entityData.get(DATA_AMMO);
    }

    @Override
    public int maxAmmo() {
        return 640;
    }

    @Override
    public int reloadSeconds() {
        return (Byte)this.entityData.get(DATA_RELOAD);
    }

    public float turretYaw() {
        return (Float)this.entityData.get(DATA_TURRET);
    }

    public float gunPitch() {
        return (Float)this.entityData.get(DATA_GUNS);
    }

    @Override
    public float bearing() {
        return this.getYRot() + this.turretYaw();
    }

    @Nullable
    @Override
    public UUID owner() {
        return this.owner;
    }

    @Nullable
    @Override
    public Player operator() {
        return this.seated(DATA_GUNNER);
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
        return this.seated(seat == 1 ? DATA_DRIVER : DATA_GUNNER) == null;
    }

    @Nullable
    @Override
    protected Player standInDriver() {
        return this.operator();
    }

    @Override
    public boolean board(Player player, int seat) {
        EntityDataAccessor<Integer> slot = seat == 1 ? DATA_DRIVER : DATA_GUNNER;
        if (!this.isWreck() && this.seated(slot) == null) {
            if (player.getVehicle() == this) {
                this.entityData.set(seat == 1 ? DATA_GUNNER : DATA_DRIVER, -1);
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

    @Nullable
    @Override
    public GuidedMunition currentTarget() {
        return GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET)) instanceof GuidedMunition m ? m : null;
    }

    @Nullable
    @Override
    public Entity engagedTarget() {
        return GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET));
    }

    @Override
    public boolean netBack() {
        return this.operator() != null
            || (Integer)this.entityData.get(DATA_TARGET) >= 0
            || Math.abs(this.turretYaw()) > 4.0F
            || Math.abs(this.gunPitch()) > 4.0F;
    }

    @Override
    public boolean radarOn() {
        return !this.isWreck() && !this.covered() && (this.mode() != Strela10Entity.Mode.OFF || this.operator() != null);
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(0.0, 0.0);
    }

    private Vec3 onTurret(double side, double up) {
        float t = this.laidOnHull(this.bearing(), this.gunPitch())[0] * (float) (Math.PI / 180.0);
        double sin = Mth.sin(t);
        double cos = Mth.cos(t);
        return this.onHullPoint(-sin * this.trunnionBack() + cos * side, this.trunnionY() + up, this.ringForward() - cos * this.trunnionBack() - sin * side);
    }

    @Override
    public Vec3 gunDirection() {
        return this.level().isClientSide
            ? Vec3.directionFromRotation(-this.guns, this.getYRot() + this.turret)
            : Vec3.directionFromRotation(-this.gunPitch(), this.bearing());
    }

    @Override
    public float radarSweep(float partialTick) {
        return Mth.lerp(partialTick, this.radarO, this.radar);
    }

    public boolean radarTurnedByCode() {
        return true;
    }

    public Vec3 muzzle(boolean right) {
        return this.onTurret(right ? this.gunSide() : -this.gunSide(), this.barrelUp()).add(this.gunDirection().scale(this.muzzleAhead()));
    }

    protected String animationPrefix() {
        return "gepard";
    }

    protected String hatchAnimation() {
        return "hatch";
    }

    protected boolean hatchManned() {
        return this.driver() != null;
    }

    protected String burningAnimation() {
        return "destroyed_burning";
    }

    protected Item vehicleItem() {
        return (Item)ModItems.GEPARD.get();
    }

    protected float maxHealth() {
        return 120.0F;
    }

    protected float turretRate() {
        return 6.0F;
    }

    protected float gunRate() {
        return 5.0F;
    }

    protected float minElevation() {
        return -5.0F;
    }

    protected float maxElevation() {
        return 85.0F;
    }

    protected double ringForward() {
        return 0.28125;
    }

    protected double ringY() {
        return 1.75;
    }

    protected double trunnionBack() {
        return 0.1875;
    }

    protected double trunnionY() {
        return 2.3125;
    }

    protected double gunSide() {
        return 1.03125;
    }

    protected double barrelUp() {
        return 0.0;
    }

    protected double muzzleAhead() {
        return 3.79375;
    }

    protected double seatY() {
        return 2.55;
    }

    protected Vec3 driverSpot() {
        return new Vec3(0.59375, 1.23, 2.5);
    }

    @Nullable
    protected Boolean radarRaised() {
        return this.covered() ? Boolean.FALSE : (!this.netted() && !this.netComingOff() ? null : Boolean.TRUE);
    }

    public boolean radarAnimated() {
        return this.radarRaised() != null;
    }

    protected double hullHalfWidth() {
        return 1.6875;
    }

    protected double hullRear() {
        return 3.9375;
    }

    public double[] wheelZ() {
        return WHEEL_Z;
    }

    protected byte shotSound() {
        return 2;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.turretO = this.turret;
            this.gunsO = this.guns;
            this.radarO = this.radar;
            Player op = this.operator();
            if (op != null && op.isLocalPlayer() && !this.isWreck() && Math.abs(Mth.wrapDegrees(this.turretYaw() - this.turret)) < 40.0F) {
                float want = Mth.wrapDegrees(op.getYRot() - this.getYRot());
                this.turret = Mth.wrapDegrees(this.turret + Mth.clamp(Mth.wrapDegrees(want - this.turret), -this.turretRate(), this.turretRate()));
                float wantGuns = Mth.clamp(-op.getXRot(), this.minElevation(), this.maxElevation());
                this.guns = this.guns + Mth.clamp(wantGuns - this.guns, -this.gunRate(), this.gunRate());
            } else {
                this.turret = this.turret + Mth.wrapDegrees(this.turretYaw() - this.turret) * 0.5F;
                this.guns = this.guns + (this.gunPitch() - this.guns) * 0.5F;
            }

            if (this.radarOn()) {
                this.radar += 9.0F;
            }

            this.recoilRight *= 0.55F;
            this.recoilLeft *= 0.55F;
        } else if (this.isWreck()) {
            if (this.wreckAge() > 3600L) {
                this.discard();
            }
        } else {
            this.tickReload();
            Player opx = this.operator();
            boolean fire = false;
            Entity target;
            if (opx != null) {
                float[] laid = this.fireControl.laid(this.level(), this.trunnion(), 58.0);
                this.slew(
                    Mth.wrapDegrees((laid != null ? laid[0] : opx.getYRot()) - this.getYRot()),
                    Mth.clamp(laid != null ? laid[1] : -opx.getXRot(), this.minElevation(), this.maxElevation())
                );
                target = this.inSight(opx.getLookAngle());
                fire = this.trigger;
            } else {
                this.trigger = false;
                target = this.mode() == Strela10Entity.Mode.OFF ? null : this.pickTarget();
                if (target == null) {
                    Vec3 other = this.mode() == Strela10Entity.Mode.OFF ? null : this.idleAim();
                    if (other != null) {
                        this.slewAt(other);
                    } else {
                        this.slew(
                            this.netted() ? 0.0F : this.turretYaw(),
                            this.netted() ? 0.0F : (this.mode() != Strela10Entity.Mode.OFF ? 15.0F : (this.driver() != null ? 25.0F : 0.0F))
                        );
                    }

                    this.burstLeft = 20;
                } else {
                    Vec3 c = CannonAirDefence.aimOf(target);
                    Vec3 aim = Ballistics.lead(this.trunnion(), c, CannonAirDefence.motionOf(target), 58.0);
                    Vec3 to = (aim == null ? c : aim).subtract(this.trunnion());
                    float bearing = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
                    float elevation = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
                    float wantTurret = Mth.wrapDegrees(bearing - this.getYRot());
                    float wantGuns = Mth.clamp(elevation, this.minElevation(), this.maxElevation());
                    this.slew(wantTurret, wantGuns);
                    boolean onTarget = Math.abs(Mth.wrapDegrees(wantTurret - this.turretYaw())) < 2.0F && Math.abs(wantGuns - this.gunPitch()) < 2.0F;
                    if (this.burstPause > 0) {
                        this.burstPause--;
                    } else if (onTarget && !this.holdFire(c.distanceTo(this.trunnion()))) {
                        fire = true;
                    }
                }
            }

            this.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
            if (fire && this.ammo() > 0) {
                this.shoot(opx);
                if (opx == null && --this.burstLeft <= 0) {
                    this.burstLeft = this.rules.economy().burst(20);
                    this.burstPause = this.rules.economy().pause(12);
                }
            }
        }
    }

    private void tickReload() {
        if (!this.level().isClientSide && (Integer)this.entityData.get(DATA_RESERVE) != this.reserve) {
            this.entityData.set(DATA_RESERVE, this.reserve);
        }

        if (!this.level().isClientSide
            && this.reload == 0
            && this.reserve > 0
            && (this.ammo() <= 0 || this.ammo() < this.maxAmmo() && this.tickCount - this.lastShot > 200)) {
            this.reload = 400;
        }

        if (this.reload > 0 && --this.reload == 0) {
            int take = Math.min(this.maxAmmo() - this.ammo(), this.reserve);
            this.reserve -= take;
            this.entityData.set(DATA_AMMO, this.ammo() + take);
            this.level()
                .playSound(
                    null,
                    this.getX(),
                    this.getY() + this.ringY(),
                    this.getZ(),
                    (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(),
                    SoundSource.NEUTRAL,
                    1.0F,
                    0.7F
                );
        }

        int seconds = (this.reload + 19) / 20;
        if (seconds != this.reloadSeconds()) {
            this.entityData.set(DATA_RELOAD, (byte)seconds);
        }
    }

    @Nullable
    protected Vec3 idleAim() {
        return null;
    }

    private void slewAt(Vec3 at) {
        Vec3 to = at.subtract(this.trunnion());
        float bearing = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
        float elevation = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
        this.slew(Mth.wrapDegrees(bearing - this.getYRot()), Mth.clamp(elevation, this.minElevation(), this.maxElevation()));
    }

    private void slew(float wantTurret, float wantGuns) {
        float t = this.turretYaw();
        float g = this.gunPitch();
        this.entityData.set(DATA_TURRET, Mth.wrapDegrees(t + Mth.clamp(Mth.wrapDegrees(wantTurret - t), -this.turretRate(), this.turretRate())));
        this.entityData.set(DATA_GUNS, g + Mth.clamp(wantGuns - g, -this.gunRate(), this.gunRate()));
    }

    @Nullable
    private Entity pickTarget() {
        Vec3 eye = this.trunnion();
        GuidedMunition ordered = AirDefence.ordered(this, this.designated(), eye, 800.0, m -> this.sees(eye, m));
        if (ordered != null) {
            return ordered;
        } else {
            Su24mEntity picked = this.gunsTakeJets() ? AirDefence.orderedJet(this, eye, 800.0) : null;
            if (picked != null) {
                return picked;
            } else if (this.tickCount % 4 == 0) {
                Strela10Entity.Mode mode = this.mode();
                GuidedMunition munition = GuidedMunition.airborne(this.level())
                    .stream()
                    .filter(
                        m -> m.getBoundingBox().getCenter().distanceTo(eye) <= 800.0
                            && (mode == Strela10Entity.Mode.ALL || !AirDefence.ours(this, m))
                            && AirDefence.wanted(this, m)
                    )
                    .sorted(Comparator.<GuidedMunition>comparingInt(m -> AirDefence.fast(m) ? 1 : 0).thenComparingDouble(m -> m.distanceToSqr(eye)))
                    .filter(m -> this.sees(eye, m))
                    .findFirst()
                    .orElse(null);
                return (Entity)(munition != null ? munition : this.jetForGuns(-1, 800.0, true));
            } else {
                return (Entity)(GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET)) instanceof GuidedMunition current
                        && current.isFlying()
                        && current.getState() != GuidedMunition.State.FALLING
                        && current.getBoundingBox().getCenter().distanceTo(eye) <= 800.0
                        && this.rules.engages(this.siteKind(), current)
                    ? current
                    : this.jetForGuns((Integer)this.entityData.get(DATA_TARGET), 800.0, false));
            }
        }
    }

    private boolean sees(Vec3 eye, GuidedMunition m) {
        Vec3 at = m.getBoundingBox().getCenter();
        return Ballistics.clearLine(this.level(), eye, at, this);
    }

    @Override
    public double reach() {
        return 800.0;
    }

    @Override
    public void designate(int id) {
        this.designated = id;
    }

    @Override
    public int designated() {
        if (this.designated >= 0 && !AirDefence.standing(this.level(), this.designated) && AirDefence.standingJet(this, this.designated) == null) {
            this.designated = -1;
        }

        return this.designated;
    }

    @Nullable
    private GuidedMunition inSight(Vec3 dir) {
        Vec3 eye = this.trunnion();
        double best = Math.cos(0.43633232F);
        GuidedMunition seen = null;

        for (GuidedMunition m : GuidedMunition.airborne(this.level())) {
            if (!FireRules.never(m)) {
                Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
                double range = to.length();
                double cos = range > 1000.0 ? -1.0 : to.dot(dir) / range;
                if (cos > best) {
                    best = cos;
                    seen = m;
                }
            }
        }

        return seen;
    }

    private void shoot(@Nullable Player shooter) {
        this.rightBarrel = !this.rightBarrel;
        int left = this.ammo() - 1;
        this.entityData.set(DATA_AMMO, left);
        this.lastShot = this.tickCount;
        if (left <= 0 && this.reserve > 0) {
            this.reload = 400;
        }

        Vec3 from = this.muzzle(this.rightBarrel);
        float spread = 0.0061086523F * (shooter == null && this.engagedTarget() instanceof Su24mEntity ? 2.0F : 1.0F);
        Vec3 dir = this.gunDirection()
            .add(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread, this.random.nextGaussian() * spread)
            .normalize();
        Ballistics.fire((ServerLevel)this.level(), this, from, dir, 58.0, 1000.0, this::canHit, (e, at) -> {
            GuidedMunition munition = e instanceof MunitionPart p ? (GuidedMunition)p.getParent() : (e instanceof GuidedMunition m ? m : null);
            if (munition == null) {
                boolean vehicle = !(e instanceof LivingEntity);
                e.hurt(this.level().damageSources().mobProjectile(this, shooter), vehicle ? 25.0F : 14.0F);
            } else if (this.random.nextFloat() < killChance(munition.getDeltaMovement().length()) * munition.hitOdds()) {
                munition.intercept(this);
            } else {
                this.level().broadcastEntityEvent(munition, (byte)85);
            }
        }, fuse(this));
        boolean tracer = left % 3 == 0;
        this.level().broadcastEntityEvent(this, (byte)(this.rightBarrel ? (tracer ? 82 : 80) : (tracer ? 83 : 81)));
        DistantSoundPayload.shot(this, this.muzzle(this.rightBarrel), this.gunDirection(), tracer, this.shotSound());
    }

    public static Ballistics.Fuse fuse(Entity gun) {
        return new Ballistics.Fuse(2.5, (munition, at) -> {
            if (gun.getRandom().nextFloat() < killChance(munition.getDeltaMovement().length()) * munition.hitOdds() * 0.5F) {
                munition.intercept(gun);
            }
        });
    }

    public static float killChance(double speed) {
        return 0.05F * (float)Mth.clamp(1.0 - (speed - 2.5) / 6.0, 0.2, 1.0);
    }

    private boolean canHit(Entity e) {
        if (e != this && !this.hasPassenger(e) && !HullPart.of(e, this) && e.isPickable()) {
            GuidedMunition munition = e instanceof MunitionPart p ? (GuidedMunition)p.getParent() : (e instanceof GuidedMunition m ? m : null);
            return munition != null ? true : !(e instanceof Projectile) && !(e instanceof ItemEntity) && !(e instanceof HangingEntity);
        } else {
            return false;
        }
    }

    @Override
    public void trigger(Player player, boolean down) {
        if (player == this.operator()) {
            this.trigger = down;
        }
    }

    @Override
    public void sighted(int target, float dYaw, float dPitch) {
        this.fireControl.sighted(this.level().getGameTime(), target, dYaw, dPitch);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= 80 && id <= 83) {
            boolean right = id == 80 || id == 82;
            if (right) {
                this.recoilRight = 1.0F;
            } else {
                this.recoilLeft = 1.0F;
            }

            ClientHooks.gepardShot(this, right, id == 82 || id == 83);
            this.suspension.kick(this.turretYaw(), 0.0012);
        } else if (id == 84) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 1.5, 0.0), 6.0F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    protected boolean canAddPassenger(Entity passenger) {
        return !this.isWreck() && this.getPassengers().size() < 2 && passenger instanceof Player;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        this.hatch(passenger);
        if (!this.level().isClientSide && (Integer)this.entityData.get(DATA_GUNNER) == passenger.getId()) {
            this.entityData.set(DATA_GUNNER, -1);
            this.trigger = false;
            this.fireControl.release();
        }
    }

    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        this.hatch(passenger);
        if (!this.level().isClientSide
            && (Integer)this.entityData.get(DATA_GUNNER) != passenger.getId()
            && (Integer)this.entityData.get(DATA_DRIVER) != passenger.getId()) {
            this.entityData.set(this.seated(DATA_GUNNER) == null ? DATA_GUNNER : DATA_DRIVER, passenger.getId());
        }
    }

    private void hatch(Entity passenger) {
        if (!this.level().isClientSide && passenger instanceof Player && !this.isWreck()) {
            this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 1.0F, 0.9F);
        }
    }

    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        Vec3 driver = this.driverSpot();
        return passenger.getId() == this.entityData.get(DATA_DRIVER)
            ? this.onHull(driver.x, driver.y, driver.z)
            : this.onHull(0.0, this.seatY(), this.ringForward());
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        float turned = this.getYRot() - this.yRotO;
        passenger.setYRot(passenger.getYRot() + turned);
        passenger.setYHeadRot(passenger.getYHeadRot() + turned);
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 side = new Vec3(-fwd.z, 0.0, fwd.x).scale(this.hullHalfWidth() + 0.8);

        for (Vec3 spot : new Vec3[]{this.position().add(side), this.position().subtract(side), this.position().add(fwd.scale(-this.hullRear() - 0.8))}) {
            for (int up : new int[]{0, 1, -1}) {
                Vec3 standing = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), BlockPos.containing(spot).above(up), true);
                if (standing != null) {
                    return standing;
                }
            }
        }

        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public void packUp() {
        this.ejectPassengers();
        this.spawnAtLocation(this.packed(new ItemStack(this.vehicleItem())));
        this.discard();
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount * 0.4F);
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
        Vec3 c = this.position().add(0.0, 1.5, 0.0);
        this.markWrecked();
        this.entityData.set(DATA_TARGET, -1);
        this.trigger = false;
        this.level().broadcastEntityEvent(this, (byte)84);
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
                4.0F,
                false,
                ExplosionInteraction.NONE,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.explosion(this, c.x, c.y, c.z, 6.0F), new CustomPacketPayload[0]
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
    public void setReserve(int rounds) {
        this.reserve = Mth.clamp(rounds, 0, this.maxReserve());
    }

    @Override
    public int resupply(int rounds) {
        int took = Math.max(0, Math.min(rounds, this.maxReserve() - this.reserve));
        this.reserve += took;
        if (took > 0 && this.ammo() <= 0 && this.reload == 0) {
            this.reload = 400;
        }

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
        tag.putInt("Reload", this.reload);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_AMMO, tag.contains("Ammo") ? Mth.clamp(tag.getInt("Ammo"), 0, this.maxAmmo()) : this.maxAmmo());
        this.entityData.set(DATA_MODE, tag.getByte("Mode"));
        if (tag.contains("Rules")) {
            this.rules = FireRules.unpack(tag.getLong("Rules")).withOwn(tag.getLongArray("RulesOwn"));
        }

        this.reserve = tag.contains("Reserve") ? Mth.clamp(tag.getInt("Reserve"), 0, this.maxReserve()) : this.maxReserve();
        this.entityData.set(DATA_TURRET, tag.getFloat("Turret"));
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.maxHealth();
        this.entityData.set(DATA_HEALTH, this.health);
        this.reload = tag.getInt("Reload");
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        String a = "animation." + this.animationPrefix() + ".";
        RawAnimation IDLE = RawAnimation.begin().thenLoop(a + "idle");
        RawAnimation RADAR_FOLD = RawAnimation.begin().thenPlayAndHold(a + "radar_fold");
        RawAnimation RADAR_RAISE = RawAnimation.begin().thenPlayAndHold(a + "radar_raise");
        RawAnimation HATCH_OPEN = RawAnimation.begin().thenPlayAndHold(a + this.hatchAnimation() + "_open");
        RawAnimation HATCH_CLOSE = RawAnimation.begin().thenPlayAndHold(a + this.hatchAnimation() + "_close");
        RawAnimation DESTROY = RawAnimation.begin().thenPlay(a + "destroy").thenLoop(a + this.burningAnimation());
        RawAnimation BURNING = RawAnimation.begin().thenLoop(a + this.burningAnimation());
        controllers.add(
            new AnimationController(
                    this, "wreck", 0, state -> !this.isWreck() ? PlayState.STOP : state.setAndContinue(this.wreckAge() < 40L ? DESTROY : BURNING)
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
                .setParticleKeyframeHandler(
                    event -> ClientHooks.vehicleParticle(this, event.getKeyframeData().getEffect(), event.getKeyframeData().getLocator())
                )
        );
        controllers.add(CamoNet.controller(this, this.animationPrefix()));
        controllers.add(new AnimationController(this, "radar", 0, state -> {
            Boolean up = this.radarRaised();
            return up == null ? PlayState.STOP : state.setAndContinue(up ? RADAR_RAISE : RADAR_FOLD);
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        controllers.add(
            new AnimationController(this, "main", 4, state -> !this.isWreck() && !this.getPassengers().isEmpty() ? state.setAndContinue(IDLE) : PlayState.STOP)
        );
        controllers.add(
            new AnimationController(
                    this, "hatch", 0, state -> this.isWreck() ? PlayState.STOP : state.setAndContinue(this.hatchManned() ? HATCH_OPEN : HATCH_CLOSE)
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
