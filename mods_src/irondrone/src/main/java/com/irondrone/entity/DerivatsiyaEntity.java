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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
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

public class DerivatsiyaEntity extends TrackedVehicle implements GeoEntity, CannonAirDefence {
    public static final double SEARCH_RANGE = 1200.0;
    public static final double ENGAGE_RANGE = 1000.0;
    public static final double RANGE = 1200.0;
    public static final double ROUND_SPEED = 50.0;
    public static final int MAX_AMMO = 148;
    public static final int RELOAD_TICKS = 600;
    private static final int SHOT_TICKS = 10;
    private static final float TURRET_RATE = 5.0F;
    private static final float GUN_RATE = 4.5F;
    private static final float MIN_ELEVATION = -5.0F;
    private static final float MAX_ELEVATION = 75.0F;
    private static final float SPREAD = 0.25F;
    private static final float BOT_TOLERANCE = 1.5F;
    private static final float LIVING_DAMAGE = 24.0F;
    private static final float VEHICLE_DAMAGE = 34.0F;
    private static final float SIGHT_CONE = 25.0F;
    private static final int SEARCH_TICKS = 4;
    private static final float MAX_HEALTH = 140.0F;
    private static final float BLAST_FACTOR = 2.0F;
    private static final float ARMOUR = 0.5F;
    public static final int WRECK_TICKS = 3600;
    public static final float BEST_KILL_CHANCE = 0.1F;
    public static final double EASY_SPEED = 2.5;
    public static final double PROXIMITY = 4.0;
    public static final float FRAGMENTS = 0.4F;
    private static final double HULL_FRONT = 3.5;
    private static final double HULL_REAR = 3.625;
    private static final double HULL_HALF_WIDTH = 1.6875;
    public static final double RING_FORWARD = 0.25;
    public static final double RING_Y = 1.875;
    public static final double TRUNNION_AHEAD = 0.3125;
    public static final double TRUNNION_Y = 2.5;
    public static final double MUZZLE = 3.78125;
    public static final double BARREL_UP = 0.0;
    private static final double SEAT_Y = 2.3;
    private static final double DRIVER_RIGHT = 0.0;
    private static final double DRIVER_UP = 1.26;
    private static final double DRIVER_FORWARD = 2.65625;
    public static final double[] WHEEL_Z = new double[]{-30.0, -17.0, -1.5, 11.5, 23.0, 36.0};
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        3.5,
        3.625,
        1.6875,
        2.0F,
        4,
        1.35625,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(-1.35625, 2.8125, 0.21875, false),
            new Suspension.Contact(1.35625, 2.8125, 0.21875, false),
            new Suspension.Contact(-1.35625, -2.9375, 0.21875, false),
            new Suspension.Contact(1.35625, -2.9375, 0.21875, false),
            new Suspension.Contact(0.0, -2.0, 0.375, false),
            new Suspension.Contact(0.0, 0.0, 0.375, false),
            new Suspension.Contact(0.0, 2.0, 0.375, false)
        },
        3.0,
        0.62,
        0.2,
        0.011,
        0.04,
        3.0F,
        35.0
    );
    public static final byte EVENT_SHOT = 80;
    public static final byte EVENT_TRACER = 81;
    public static final byte EVENT_DESTROYED = 84;
    private static final EntityDataAccessor<Float> DATA_TURRET = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_GUN = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_AMMO = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_MODE = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_RELOAD = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_RESERVE = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GUNNER = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(DerivatsiyaEntity.class, EntityDataSerializers.FLOAT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID owner;
    private float health = 140.0F;
    private int reload;
    private int shotCooldown;
    private int designated = -1;
    private boolean trigger;
    private final FireControl fireControl = new FireControl();
    public float turretO;
    public float turret;
    public float gunO;
    public float gun;
    public float sensorO;
    public float sensor;
    public float recoil;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.425, 1.19375, 3.35625), new Vec3(1.425, 1.19375, 3.35625)};
    private static final Vec3 EXHAUST = new Vec3(1.73125, 1.2875, -2.5625);
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(-0.4, 1.4, 2.25625, 0.4, 2.3, 3.05625)),
        new GroundVehicle.SeatSpot(0, new AABB(-1.1, 1.95, -0.95, 1.1, 3.1, 1.45))
    };
    private int reserve = 296;
    private int lastShot;
    private static final int TOP_UP_AFTER = 200;
    private FireRules rules = FireRules.DEFAULT;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.derivatsiya.idle");
    private static final RawAnimation HATCH_OPEN = RawAnimation.begin().thenPlayAndHold("animation.derivatsiya.hatch_open");
    private static final RawAnimation HATCH_CLOSE = RawAnimation.begin().thenPlayAndHold("animation.derivatsiya.hatch_close");
    private static final RawAnimation DESTROY = RawAnimation.begin().thenPlay("animation.derivatsiya.destroy").thenLoop("animation.derivatsiya.wreck");
    private static final RawAnimation BURNING = RawAnimation.begin().thenLoop("animation.derivatsiya.wreck");

    public DerivatsiyaEntity(EntityType<? extends DerivatsiyaEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURRET, 0.0F);
        builder.define(DATA_GUN, 0.0F);
        builder.define(DATA_AMMO, 148);
        builder.define(DATA_MODE, (byte)Strela10Entity.Mode.HOSTILE.ordinal());
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_RELOAD, (byte)0);
        builder.define(DATA_RESERVE, 296);
        builder.define(DATA_GUNNER, -1);
        builder.define(DATA_HEALTH, 140.0F);
    }

    @Override
    public float integrity() {
        return Mth.clamp((Float)this.entityData.get(DATA_HEALTH) / 140.0F, 0.0F, 1.0F);
    }

    @Override
    public float turretShown(float partialTick) {
        return Mth.rotLerp(partialTick, this.turretO, this.turret);
    }

    @Override
    public byte siteKind() {
        return 3;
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
        return 148;
    }

    @Override
    public int reloadSeconds() {
        return (Byte)this.entityData.get(DATA_RELOAD);
    }

    public float turretYaw() {
        return (Float)this.entityData.get(DATA_TURRET);
    }

    public float gunPitch() {
        return (Float)this.entityData.get(DATA_GUN);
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
    public Vec3 exhaust() {
        return EXHAUST;
    }

    @Override
    public Vec3 exhaustDirection() {
        return new Vec3(1.0, 0.1, 0.0);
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
        return !this.isWreck() && (this.mode() != Strela10Entity.Mode.OFF || this.operator() != null);
    }

    @Override
    public float radarSweep(float partialTick) {
        return Mth.lerp(partialTick, this.sensorO, this.sensor);
    }

    @Override
    public Vec3 trunnion() {
        float t = this.laidOnHull(this.bearing(), this.gunPitch())[0] * (float) (Math.PI / 180.0);
        return this.onHullPoint(Mth.sin(t) * 0.3125, 2.5, 0.25 + Mth.cos(t) * 0.3125);
    }

    @Override
    public Vec3 gunDirection() {
        return Vec3.directionFromRotation(-this.gunPitch(), this.bearing());
    }

    public Vec3 muzzle() {
        Vec3 dir = this.gunDirection();
        Vec3 up = Vec3.directionFromRotation(-this.gunPitch() - 90.0F, this.bearing());
        return this.trunnion().add(dir.scale(3.78125)).add(up.scale(0.0));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.turretO = this.turret;
            this.gunO = this.gun;
            this.sensorO = this.sensor;
            this.turret = this.turret + Mth.wrapDegrees(this.turretYaw() - this.turret) * 0.5F;
            this.gun = this.gun + (this.gunPitch() - this.gun) * 0.5F;
            if (this.radarOn()) {
                this.sensor += 3.0F;
            }

            this.recoil *= 0.7F;
        } else if (this.isWreck()) {
            if (this.wreckAge() > 3600L) {
                this.discard();
            }
        } else {
            this.tickReload();
            if (this.shotCooldown > 0) {
                this.shotCooldown--;
            }

            Player op = this.operator();
            boolean fire = false;
            Entity target;
            if (op != null) {
                float[] laid = this.fireControl.laid(this.level(), this.trunnion(), 50.0);
                this.slew(
                    Mth.wrapDegrees((laid != null ? laid[0] : op.getYRot()) - this.getYRot()), Mth.clamp(laid != null ? laid[1] : -op.getXRot(), -5.0F, 75.0F)
                );
                target = this.inSight(op.getLookAngle());
                fire = this.trigger;
            } else {
                this.trigger = false;
                target = this.mode() == Strela10Entity.Mode.OFF ? null : this.pickTarget();
                if (target == null) {
                    this.slew(
                        this.netted() ? 0.0F : this.turretYaw(),
                        this.netted() ? 0.0F : (this.mode() != Strela10Entity.Mode.OFF ? 15.0F : (this.driver() != null ? 20.0F : 0.0F))
                    );
                } else {
                    Vec3 c = CannonAirDefence.aimOf(target);
                    Vec3 aim = Ballistics.lead(this.trunnion(), c, CannonAirDefence.motionOf(target), 50.0);
                    Vec3 to = (aim == null ? c : aim).subtract(this.trunnion());
                    float bearing = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
                    float elevation = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
                    float wantTurret = Mth.wrapDegrees(bearing - this.getYRot());
                    float wantGun = Mth.clamp(elevation, -5.0F, 75.0F);
                    this.slew(wantTurret, wantGun);
                    fire = Math.abs(Mth.wrapDegrees(wantTurret - this.turretYaw())) < 1.5F
                        && Math.abs(wantGun - this.gunPitch()) < 1.5F
                        && !this.holdFire(c.distanceTo(this.trunnion()));
                }
            }

            this.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
            if (fire && this.shotCooldown == 0 && this.ammo() > 0) {
                this.shoot(op);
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
            && (this.ammo() <= 0 || this.ammo() < 148 && this.tickCount - this.lastShot > 200)) {
            this.reload = 600;
        }

        if (this.reload > 0 && --this.reload == 0) {
            int take = Math.min(148 - this.ammo(), this.reserve);
            this.reserve -= take;
            this.entityData.set(DATA_AMMO, this.ammo() + take);
            this.level()
                .playSound(
                    null, this.getX(), this.getY() + 1.875, this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 0.6F
                );
        }

        int seconds = (this.reload + 19) / 20;
        if (seconds != this.reloadSeconds()) {
            this.entityData.set(DATA_RELOAD, (byte)seconds);
        }
    }

    private void slew(float wantTurret, float wantGun) {
        float t = this.turretYaw();
        float g = this.gunPitch();
        this.entityData.set(DATA_TURRET, Mth.wrapDegrees(t + Mth.clamp(Mth.wrapDegrees(wantTurret - t), -5.0F, 5.0F)));
        this.entityData.set(DATA_GUN, g + Mth.clamp(wantGun - g, -4.5F, 4.5F));
    }

    @Nullable
    private Entity pickTarget() {
        Vec3 eye = this.trunnion();
        GuidedMunition ordered = AirDefence.ordered(this, this.designated(), eye, 1000.0, m -> this.sees(eye, m));
        if (ordered != null) {
            return ordered;
        } else {
            Su24mEntity picked = this.gunsTakeJets() ? AirDefence.orderedJet(this, eye, 1000.0) : null;
            if (picked != null) {
                return picked;
            } else if (this.tickCount % 4 == 0) {
                Strela10Entity.Mode mode = this.mode();
                GuidedMunition munition = GuidedMunition.airborne(this.level())
                    .stream()
                    .filter(
                        m -> m.getBoundingBox().getCenter().distanceTo(eye) <= 1000.0
                            && (mode == Strela10Entity.Mode.ALL || !AirDefence.ours(this, m))
                            && AirDefence.wanted(this, m)
                    )
                    .sorted(Comparator.<GuidedMunition>comparingInt(m -> AirDefence.fast(m) ? 1 : 0).thenComparingDouble(m -> m.distanceToSqr(eye)))
                    .filter(m -> this.sees(eye, m))
                    .findFirst()
                    .orElse(null);
                return (Entity)(munition != null ? munition : this.jetForGuns(-1, 1000.0, true));
            } else {
                return (Entity)(GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET)) instanceof GuidedMunition current
                        && current.isFlying()
                        && current.getState() != GuidedMunition.State.FALLING
                        && current.getBoundingBox().getCenter().distanceTo(eye) <= 1000.0
                        && this.rules.engages(this.siteKind(), current)
                    ? current
                    : this.jetForGuns((Integer)this.entityData.get(DATA_TARGET), 1000.0, false));
            }
        }
    }

    private boolean sees(Vec3 eye, GuidedMunition m) {
        Vec3 at = m.getBoundingBox().getCenter();
        return Ballistics.clearLine(this.level(), eye, at, this);
    }

    @Override
    public double reach() {
        return 1000.0;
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
                double cos = range > 1200.0 ? -1.0 : to.dot(dir) / range;
                if (cos > best) {
                    best = cos;
                    seen = m;
                }
            }
        }

        return seen;
    }

    private void shoot(@Nullable Player shooter) {
        this.shotCooldown = shooter == null ? this.rules.economy().shot(10) : 10;
        int left = this.ammo() - 1;
        this.entityData.set(DATA_AMMO, left);
        this.lastShot = this.tickCount;
        if (left <= 0 && this.reserve > 0) {
            this.reload = 600;
        }

        float spread = 0.004363323F;
        Vec3 dir = this.gunDirection()
            .add(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread, this.random.nextGaussian() * spread)
            .normalize();
        double fuse = 1200.0;
        Ballistics.fire((ServerLevel)this.level(), this, this.muzzle(), dir, 50.0, fuse, this::canHit, (e, at) -> {
            GuidedMunition munition = e instanceof MunitionPart p ? (GuidedMunition)p.getParent() : (e instanceof GuidedMunition m ? m : null);
            if (munition == null) {
                boolean vehicle = !(e instanceof LivingEntity);
                e.hurt(this.level().damageSources().mobProjectile(this, shooter), vehicle ? 34.0F : 24.0F);
            } else if (this.random.nextFloat() < killChance(munition.getDeltaMovement().length()) * munition.hitOdds()) {
                munition.intercept(this);
            } else {
                this.level().broadcastEntityEvent(munition, (byte)85);
            }
        }, fuse(this));
        this.level().broadcastEntityEvent(this, (byte)(left % 2 == 0 ? 81 : 80));
        DistantSoundPayload.shot(this, this.muzzle(), this.gunDirection(), left % 2 == 0, (byte)3);
    }

    public static Ballistics.Fuse fuse(Entity gun) {
        return new Ballistics.Fuse(4.0, (munition, at) -> {
            if (gun.getRandom().nextFloat() < killChance(munition.getDeltaMovement().length()) * munition.hitOdds() * 0.4F) {
                munition.intercept(gun);
            }
        });
    }

    public static float killChance(double speed) {
        return 0.1F * (float)Mth.clamp(1.0 - (speed - 2.5) / 6.0, 0.2, 1.0);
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
        if (id == 80 || id == 81) {
            this.recoil = 1.0F;
            ClientHooks.cannonShot(this, this.muzzle(), this.gunDirection(), id == 81);
            this.suspension.kick(this.turretYaw(), 0.0025);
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
            this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 1.0F, 0.85F);
        }
    }

    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return passenger.getId() == this.entityData.get(DATA_DRIVER) ? this.onHull(0.0, 1.26, 2.65625) : this.onHull(0.0, 2.3, 0.25);
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        float turned = this.getYRot() - this.yRotO;
        passenger.setYRot(passenger.getYRot() + turned);
        passenger.setYHeadRot(passenger.getYHeadRot() + turned);
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 side = new Vec3(-fwd.z, 0.0, fwd.x).scale(2.4875);

        for (Vec3 spot : new Vec3[]{this.position().add(side), this.position().subtract(side), this.position().add(fwd.scale(-4.425))}) {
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
        this.spawnAtLocation(this.packed(new ItemStack((ItemLike)ModItems.DERIVATSIYA.get())));
        this.discard();
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount * 0.5F);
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
        return new ItemStack((ItemLike)ModItems.DERIVATSIYA.get());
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
            this.reload = 600;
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
        this.entityData.set(DATA_AMMO, tag.contains("Ammo") ? Mth.clamp(tag.getInt("Ammo"), 0, 148) : 148);
        this.entityData.set(DATA_MODE, tag.getByte("Mode"));
        if (tag.contains("Rules")) {
            this.rules = FireRules.unpack(tag.getLong("Rules")).withOwn(tag.getLongArray("RulesOwn"));
        }

        this.reserve = tag.contains("Reserve") ? Mth.clamp(tag.getInt("Reserve"), 0, this.maxReserve()) : this.maxReserve();
        this.entityData.set(DATA_TURRET, tag.getFloat("Turret"));
        this.health = tag.contains("Health") ? tag.getFloat("Health") : 140.0F;
        this.entityData.set(DATA_HEALTH, this.health);
        this.reload = tag.getInt("Reload");
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController(
                    this, "wreck", 0, state -> !this.isWreck() ? PlayState.STOP : state.setAndContinue(this.wreckAge() < 40L ? DESTROY : BURNING)
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
                .setParticleKeyframeHandler(
                    event -> ClientHooks.vehicleParticle(this, event.getKeyframeData().getEffect(), event.getKeyframeData().getLocator())
                )
        );
        controllers.add(CamoNet.controller(this, "derivatsiya"));
        controllers.add(
            new AnimationController(this, "main", 4, state -> !this.isWreck() && !this.getPassengers().isEmpty() ? state.setAndContinue(IDLE) : PlayState.STOP)
        );
        controllers.add(
            new AnimationController(
                    this, "hatch", 0, state -> this.isWreck() ? PlayState.STOP : state.setAndContinue(this.driver() != null ? HATCH_OPEN : HATCH_CLOSE)
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
