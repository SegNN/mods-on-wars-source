package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.Comparator;
import java.util.UUID;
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

public class SkynexEntity extends WheeledVehicle implements GeoEntity, CannonAirDefence {
    public static final int MAX_AMMO = 252;
    public static final int RELOAD_TICKS = 400;
    private static final float RATE = 0.8333333F;
    private static final float TURRET_RATE = 7.0F;
    private static final float GUN_RATE = 5.0F;
    private static final float MIN_ELEVATION = -10.0F;
    private static final float MAX_ELEVATION = 85.0F;
    private static final float CAB_SECTOR = 38.0F;
    private static final float CAB_CLEAR = 26.0F;
    private static final float SPREAD = 0.35F;
    private static final float BOT_TOLERANCE = 2.0F;
    private static final float LIVING_DAMAGE = 14.0F;
    private static final float VEHICLE_DAMAGE = 25.0F;
    private static final float SIGHT_CONE = 25.0F;
    private static final int BURST = 17;
    private static final int BURST_PAUSE = 12;
    private static final int SEARCH_TICKS = 4;
    private static final float MAX_HEALTH = 130.0F;
    private static final float BLAST_FACTOR = 2.0F;
    public static final int WRECK_TICKS = 3600;
    private static final int DEPLOY_TICKS = 80;
    private static final float DEPLOYED_GUN = 30.0F;
    private static final float RIDER_SCALE = 0.8F;
    private static final double TURRET_FORWARD = -0.625;
    private static final double TRUNNION_AHEAD = 0.625;
    private static final double TRUNNION_Y = 3.1875;
    private static final double MUZZLE = 4.84375;
    private static final double BARREL_UP = -0.34375;
    private static final double SENSOR_Y = 3.84375;
    private static final Vec3 DRIVER = new Vec3(-0.6875, 1.9, 3.90625);
    private static final Vec3 OPERATOR = new Vec3(0.6875, 2.05, 3.90625);
    private static final GroundVehicle.Body BODY = new GroundVehicle.Body(5.375, 5.25, 1.3, 3.3F, 10, 4.25, 0.75, 0.18, 0.01, 0.028, 0.985, 0.002, 30.0);
    private static final WheeledVehicle.Axles AXLES = new WheeledVehicle.Axles(
        new double[]{3.625, 1.75, -1.75, -3.25}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.0625, 0.6875, 30.0F
    );
    public static final byte EVENT_SHOT = 80;
    public static final byte EVENT_TRACER = 81;
    public static final byte EVENT_DESTROYED = 84;
    private static final EntityDataAccessor<Float> DATA_TURRET = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_GUN = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_AMMO = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_MODE = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_RELOAD = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_RESERVE = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GUNNER = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_STANCE = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.BYTE);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Byte> DATA_DOORS = SynchedEntityData.defineId(SkynexEntity.class, EntityDataSerializers.BYTE);
    private static final AABB[] DOORS = new AABB[]{new AABB(-1.42, 1.69, 3.75, -1.07, 3.25, 4.88), new AABB(1.07, 1.69, 3.75, 1.42, 3.25, 4.88)};
    private static final AABB[] SEATS = new AABB[]{new AABB(-1.07, 1.65, 3.4, -0.3, 3.25, 4.6), new AABB(0.3, 1.65, 3.4, 1.07, 3.25, 4.6)};
    private static final int DOOR_TICKS = 30;
    private static final int SHUT_BEHIND = 15;
    private static final int LEFT_OPEN = 200;
    private final int[] shutAt = new int[2];
    private final boolean[] doorUsed = new boolean[2];
    private byte doorsSeen;
    @Nullable
    private UUID owner;
    private float health = 130.0F;
    private int reload;
    private int burstLeft = 17;
    private int burstPause;
    private int stanceTicks;
    private int designated = -1;
    private float rounds;
    private boolean trigger;
    private final FireControl fireControl = new FireControl();
    private int aimHeldBy = -1;
    public float turretO;
    public float turret;
    public float gunO;
    public float gun;
    public float recoil;
    public float radarO;
    public float radar;
    private static final Vec3[] HEADLAMPS = new Vec3[]{
        new Vec3(-0.625, 1.03125, 5.375), new Vec3(-0.96875, 1.03125, 5.375), new Vec3(0.625, 1.03125, 5.375), new Vec3(0.96875, 1.03125, 5.375)
    };
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-0.984375, 1.0875, -5.1625), new Vec3(0.984375, 1.0875, -5.1625)};
    private int reserve = 504;
    private int lastShot;
    private static final int TOP_UP_AFTER = 200;
    private FireRules rules = FireRules.DEFAULT;

    public SkynexEntity(EntityType<? extends SkynexEntity> type, Level level) {
        this(type, level, BODY, AXLES);
    }

    protected SkynexEntity(EntityType<? extends SkynexEntity> type, Level level, GroundVehicle.Body body, WheeledVehicle.Axles axles) {
        super(type, level, body, axles);
        this.health = this.maxHealth();
        this.reserve = this.maxAmmo() * 2;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURRET, this.stowedTurret());
        builder.define(DATA_GUN, 0.0F);
        builder.define(DATA_AMMO, this.maxAmmo());
        builder.define(DATA_MODE, (byte)Strela10Entity.Mode.HOSTILE.ordinal());
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_RELOAD, (byte)0);
        builder.define(DATA_RESERVE, this.maxAmmo() * 2);
        builder.define(DATA_GUNNER, -1);
        builder.define(DATA_HEALTH, this.maxHealth());
        builder.define(DATA_STANCE, (byte)SkynexEntity.Stance.STOWED.ordinal());
        builder.define(DATA_DOORS, (byte)0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_DOORS.equals(key) && this.doorUsed != null) {
            byte now = (Byte)this.entityData.get(DATA_DOORS);

            for (int door = 0; door < 2; door++) {
                this.doorUsed[door] = this.doorUsed[door] | ((now ^ this.doorsSeen) >> door & 1) != 0;
            }

            this.doorsSeen = now;
        }
    }

    public boolean doorOpen(int door) {
        return ((Byte)this.entityData.get(DATA_DOORS) >> door & 1) != 0;
    }

    public void setDoor(int door, boolean open) {
        byte doors = (Byte)this.entityData.get(DATA_DOORS);
        this.entityData.set(DATA_DOORS, (byte)(open ? doors | 1 << door : doors & ~(1 << door)));
    }

    private static int doorOf(int seat) {
        return seat == 1 ? 0 : 1;
    }

    private void door(int seat, boolean in) {
        if (!this.level().isClientSide && !this.isWreck()) {
            this.setDoor(doorOf(seat), true);
            this.shutAt[doorOf(seat)] = this.tickCount + (in ? 15 : 30);
        }
    }

    public SkynexEntity.Stance stance() {
        return SkynexEntity.Stance.values()[Mth.clamp((Byte)this.entityData.get(DATA_STANCE), 0, SkynexEntity.Stance.values().length - 1)];
    }

    private void setStance(SkynexEntity.Stance stance) {
        this.entityData.set(DATA_STANCE, (byte)stance.ordinal());
        this.stanceTicks = 0;
    }

    protected boolean hasStance() {
        return false;
    }

    @Override
    public boolean needsDeploying() {
        return this.hasStance();
    }

    @Override
    public boolean deployed() {
        return !this.hasStance() || this.stance() == SkynexEntity.Stance.DEPLOYED;
    }

    @Override
    public boolean netBack() {
        return this.hasStance()
            ? this.stance() != SkynexEntity.Stance.STOWED
            : this.operator() != null
                || this.gunTarget() >= 0
                || Math.abs(Mth.wrapDegrees(this.turretYaw() - this.stowedTurret())) > 4.0F
                || Math.abs(this.gunPitch()) > 4.0F;
    }

    @Override
    public void deploy(boolean on) {
        if (!this.isWreck() && this.hasStance()) {
            SkynexEntity.Stance s = this.stance();
            if (on && s == SkynexEntity.Stance.STOWED && Math.abs(this.speed) < 0.01) {
                this.setStance(SkynexEntity.Stance.DEPLOYING);
                this.entityData.set(DATA_TURRET, 0.0F);
                this.entityData.set(DATA_GUN, this.deployedGun());
            } else if (!on && s == SkynexEntity.Stance.DEPLOYED) {
                this.setStance(SkynexEntity.Stance.RETURNING);
                this.trigger = false;
            }
        }
    }

    @Override
    protected boolean canDrive() {
        return !this.hasStance() || this.stance() == SkynexEntity.Stance.STOWED;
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
        return 2;
    }

    @Override
    public Strela10Entity.Mode mode() {
        return Strela10Entity.Mode.values()[Mth.clamp((Byte)this.entityData.get(DATA_MODE), 0, 2)];
    }

    @Override
    public void setMode(Strela10Entity.Mode mode) {
        this.entityData.set(DATA_MODE, (byte)mode.ordinal());
        if (mode != Strela10Entity.Mode.OFF && !this.level().isClientSide) {
            this.deploy(true);
        }
    }

    @Override
    public int ammo() {
        return (Integer)this.entityData.get(DATA_AMMO);
    }

    @Override
    public int maxAmmo() {
        return 252;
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
    public boolean radarOn() {
        return !this.isWreck() && this.deployed() && (this.mode() != Strela10Entity.Mode.OFF || this.operator() != null);
    }

    @Override
    public float radarSweep(float partialTick) {
        return Mth.lerp(partialTick, this.radarO, this.radar);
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
        return new Vec3(-0.9375, 3.5, 1.9375);
    }

    @Override
    public Vec3 trunnion() {
        float t = this.laidOnHull(this.bearing(), this.gunPitch())[0] * (float) (Math.PI / 180.0);
        return this.onHullPoint(Mth.sin(t) * this.trunnionAhead(), this.trunnionY(), this.turretForward() + Mth.cos(t) * this.trunnionAhead());
    }

    @Override
    public Vec3 gunDirection() {
        return Vec3.directionFromRotation(-this.gunPitch(), this.bearing());
    }

    public Vec3 muzzle() {
        Vec3 up = Vec3.directionFromRotation(-this.gunPitch() - 90.0F, this.bearing());
        return this.trunnion().add(up.scale(-0.34375)).add(this.gunDirection().scale(4.84375));
    }

    protected String modelName() {
        return "skynex";
    }

    protected String scanAnimation() {
        return "scan";
    }

    protected Item vehicleItem() {
        return (Item)ModItems.SKYNEX.get();
    }

    protected float maxHealth() {
        return 130.0F;
    }

    protected float rate() {
        return 0.8333333F;
    }

    protected float turretRate() {
        return 7.0F;
    }

    protected float gunRate() {
        return 5.0F;
    }

    protected float minElevation() {
        return -10.0F;
    }

    protected float maxElevation() {
        return 85.0F;
    }

    protected int deployTicks() {
        return 80;
    }

    protected float deployedGun() {
        return 30.0F;
    }

    protected float stowedTurret() {
        return 180.0F;
    }

    protected double turretForward() {
        return -0.625;
    }

    protected double trunnionAhead() {
        return 0.625;
    }

    protected double trunnionY() {
        return 3.1875;
    }

    protected double sensorY() {
        return 3.84375;
    }

    protected Vec3 driverSeat() {
        return DRIVER;
    }

    protected Vec3 operatorSeat() {
        return OPERATOR;
    }

    protected AABB[] doors() {
        return DOORS;
    }

    protected AABB[] seats() {
        return SEATS;
    }

    protected byte shotSound() {
        return 5;
    }

    protected float spread() {
        return 0.35F;
    }

    protected float hitFactor() {
        return 1.0F;
    }

    public String computerName() {
        return "SKYNEX";
    }

    @Override
    public void tick() {
        super.tick();
        this.stanceTicks++;
        if (this.level().isClientSide) {
            this.turretO = this.turret;
            this.gunO = this.gun;
            this.radarO = this.radar;
            this.turret = this.turret + Mth.wrapDegrees(this.turretYaw() - this.turret) * 0.5F;
            this.gun = this.gun + (this.gunPitch() - this.gun) * 0.5F;
            if (this.radarOn()) {
                this.radar += 9.0F;
            }

            this.recoil *= 0.55F;
        } else if (this.isWreck()) {
            if (this.wreckAge() > 3600L) {
                this.discard();
            }
        } else {
            this.tickReload();
            boolean drivingOff = Math.abs(this.speed()) > 0.12;

            for (int door = 0; door < 2; door++) {
                if (this.shutAt[door] > 0 && this.tickCount >= this.shutAt[door] || drivingOff && this.doorOpen(door)) {
                    this.shutAt[door] = 0;
                    this.setDoor(door, false);
                }
            }

            switch (this.stance()) {
                case DEPLOYING:
                    if (this.stanceTicks >= this.deployTicks()) {
                        this.setStance(SkynexEntity.Stance.DEPLOYED);
                    }
                case DEPLOYED:
                default:
                    break;
                case RETURNING:
                    this.slew(0.0F, this.deployedGun());
                    if (Math.abs(Mth.wrapDegrees(this.turretYaw())) < 1.0F && Math.abs(this.gunPitch() - this.deployedGun()) < 1.0F) {
                        this.setStance(SkynexEntity.Stance.STOWING);
                    }
                    break;
                case STOWING:
                    if (this.stanceTicks >= this.deployTicks()) {
                        this.setStance(SkynexEntity.Stance.STOWED);
                        this.entityData.set(DATA_TURRET, this.stowedTurret());
                        this.entityData.set(DATA_GUN, 0.0F);
                    }
            }

            if (!this.deployed()) {
                this.entityData.set(DATA_TARGET, -1);
            } else {
                Player op = this.operator();
                boolean fire = false;
                Entity target;
                if (op != null) {
                    if (this.aimHeldBy != op.getId()) {
                        float[] laid = this.fireControl.laid(this.level(), this.trunnion(), 58.0);
                        this.slew(
                            Mth.wrapDegrees((laid != null ? laid[0] : op.getYRot()) - this.getYRot()),
                            Mth.clamp(laid != null ? laid[1] : -op.getXRot(), this.minElevation(), this.maxElevation())
                        );
                    }

                    target = this.inSight(op.getLookAngle());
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
                                this.netted() ? this.stowedTurret() : this.turretYaw(),
                                !this.netted() && this.mode() != Strela10Entity.Mode.OFF ? this.deployedGun() : 0.0F
                            );
                        }

                        this.burstLeft = 17;
                    } else {
                        Vec3 c = CannonAirDefence.aimOf(target);
                        Vec3 aim = Ballistics.lead(this.trunnion(), c, CannonAirDefence.motionOf(target), 58.0);
                        Vec3 to = (aim == null ? c : aim).subtract(this.trunnion());
                        float bearing = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
                        float elevation = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
                        float wantTurret = Mth.wrapDegrees(bearing - this.getYRot());
                        float wantGun = Mth.clamp(elevation, this.minElevation(), this.maxElevation());
                        this.slew(wantTurret, wantGun);
                        boolean onTarget = Math.abs(Mth.wrapDegrees(wantTurret - this.turretYaw())) < 2.0F && Math.abs(wantGun - this.gunPitch()) < 2.0F;
                        if (this.burstPause > 0) {
                            this.burstPause--;
                        } else if (onTarget && !this.holdFire(c.distanceTo(this.trunnion()))) {
                            fire = true;
                        }
                    }
                }

                this.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
                if (fire && this.ammo() > 0) {
                    this.rounds = this.rounds + this.rate();
                    if (this.rounds >= 1.0F) {
                        this.rounds--;
                        this.shoot(op);
                        if (op == null && --this.burstLeft <= 0) {
                            this.burstLeft = this.rules.economy().burst(17);
                            this.burstPause = this.rules.economy().pause(12);
                        }
                    }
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
                .playSound(null, this.getX(), this.getY() + 2.5, this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 0.7F);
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

    protected void slewAt(Vec3 at) {
        Vec3 to = at.subtract(this.trunnion());
        float bearing = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
        float elevation = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
        this.slew(Mth.wrapDegrees(bearing - this.getYRot()), Mth.clamp(elevation, this.minElevation(), this.maxElevation()));
    }

    protected int gunTarget() {
        return (Integer)this.entityData.get(DATA_TARGET);
    }

    private void slew(float wantTurret, float wantGun) {
        float t = this.turretYaw();
        float g = this.gunPitch();
        float t1 = Mth.wrapDegrees(t + Mth.clamp(Mth.wrapDegrees(wantTurret - t), -this.turretRate(), this.turretRate()));
        float g1 = g + Mth.clamp(wantGun - g, -this.gunRate(), this.gunRate());
        if (this.intoCab(t1, g1)) {
            if (g >= 26.0F && !this.intoCab(t1, 26.0F)) {
                g1 = 26.0F;
            } else if (!this.intoCab(t, g1)) {
                t1 = Math.copySign(38.0F, Mth.wrapDegrees(t));
            } else {
                t1 = t;
                g1 = g;
            }
        }

        this.entityData.set(DATA_TURRET, t1);
        this.entityData.set(DATA_GUN, g1);
    }

    protected boolean intoCab(float turret, float gun) {
        return Math.abs(Mth.wrapDegrees(turret)) < 38.0F && gun < 26.0F;
    }

    public void holdAim(Player gunner, boolean held) {
        this.aimHeldBy = held ? gunner.getId() : -1;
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

    protected boolean sees(Vec3 eye, GuidedMunition m) {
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
        int left = this.ammo() - 1;
        this.entityData.set(DATA_AMMO, left);
        this.lastShot = this.tickCount;
        if (left <= 0 && this.reserve > 0) {
            this.reload = 400;
        }

        float spread = this.spread() * (float) (Math.PI / 180.0) * (shooter == null && this.engagedTarget() instanceof Su24mEntity ? 2.0F : 1.0F);
        Vec3 dir = this.gunDirection()
            .add(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread, this.random.nextGaussian() * spread)
            .normalize();
        Ballistics.fire((ServerLevel)this.level(), this, this.muzzle(), dir, 58.0, 1000.0, this::canHit, (e, at) -> {
            GuidedMunition munition = e instanceof MunitionPart p ? (GuidedMunition)p.getParent() : (e instanceof GuidedMunition m ? m : null);
            if (munition == null) {
                boolean vehicle = !(e instanceof LivingEntity);
                e.hurt(this.level().damageSources().mobProjectile(this, shooter), vehicle ? 25.0F : 14.0F);
            } else if (this.random.nextFloat() < GepardEntity.killChance(munition.getDeltaMovement().length()) * munition.hitOdds() * this.hitFactor()) {
                munition.intercept(this);
            } else {
                this.level().broadcastEntityEvent(munition, (byte)85);
            }
        }, GepardEntity.fuse(this));
        this.level().broadcastEntityEvent(this, (byte)(left % 3 == 0 ? 81 : 80));
        DistantSoundPayload.shot(this, this.muzzle(), this.gunDirection(), left % 3 == 0, this.shotSound());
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
            this.suspension.kick(this.turretYaw(), 6.0E-4);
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
        if (passenger instanceof Player
            && ((Integer)this.entityData.get(DATA_GUNNER) == passenger.getId() || (Integer)this.entityData.get(DATA_DRIVER) == passenger.getId())) {
            int seat = this.entityData.get(DATA_GUNNER) == passenger.getId() ? 0 : 1;
            this.door(seat, false);
            this.leaving(passenger, this.doors()[doorOf(seat)]);
        }

        super.removePassenger(passenger);
        if (!this.level().isClientSide && (Integer)this.entityData.get(DATA_GUNNER) == passenger.getId()) {
            this.entityData.set(DATA_GUNNER, -1);
            this.trigger = false;
            this.fireControl.release();
        }
    }

    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.level().isClientSide
            && (Integer)this.entityData.get(DATA_GUNNER) != passenger.getId()
            && (Integer)this.entityData.get(DATA_DRIVER) != passenger.getId()) {
            this.entityData.set(this.seated(DATA_GUNNER) == null ? DATA_GUNNER : DATA_DRIVER, passenger.getId());
        }

        if (passenger instanceof Player) {
            this.door(this.entityData.get(DATA_GUNNER) == passenger.getId() ? 0 : 1, true);
        }
    }

    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        Vec3 driver = this.driverSeat();
        return passenger.getId() == this.entityData.get(DATA_DRIVER)
            ? this.onHull(driver.x, driver.y + this.driverEyeLift(), driver.z)
            : this.onHull(0.0, this.sensorY() - 1.02, this.turretForward());
    }

    protected double driverEyeLift() {
        return -0.125;
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        boolean wheel = rider.getId() == (Integer)this.entityData.get(DATA_DRIVER) || this.driver() == null && rider == this.operator();
        return wheel
            ? new GroundVehicle.SeenSeat(this.driverSeat().add(0.0, 0.15, 0.0), 0.0F, 0.8F)
            : new GroundVehicle.SeenSeat(this.operatorSeat(), 0.0F, 0.8F);
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        float turned = this.getYRot() - this.yRotO;
        passenger.setYRot(passenger.getYRot() + turned);
        passenger.setYHeadRot(passenger.getYHeadRot() + turned);
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 out = this.dismountByDoor(passenger);
        return out != null ? out : super.getDismountLocationForPassenger(passenger);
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

    public boolean useAt(Player player, Vec3 eye, Vec3 look) {
        int[] use = this.pick(eye, look);
        if (use == null) {
            return false;
        } else {
            int seat = use[0];
            int door = use[1];
            if (!this.level().isClientSide) {
                if (seat >= 0) {
                    this.board(player, seat);
                } else {
                    this.setDoor(door, !this.doorOpen(door));
                    this.shutAt[door] = this.doorOpen(door) ? this.tickCount + 200 : 0;
                }
            }

            return true;
        }
    }

    @Nullable
    private int[] pick(Vec3 eye, Vec3 look) {
        Vec3 from = this.toHull(eye);
        Vec3 to = this.toHull(eye.add(look.scale(6.0)));
        int seat = -1;
        int door = -1;
        double best = Double.MAX_VALUE;

        for (int d = 0; d < 2; d++) {
            int s = d == 0 ? 1 : 0;
            double at = this.doorOpen(d) ? Math.min(hit(this.seats()[d], from, to), hit(this.doors()[d], from, to)) : hit(this.doors()[d], from, to);
            if ((!this.doorOpen(d) || this.seatFree(s)) && at < best) {
                best = at;
                seat = this.doorOpen(d) ? s : -1;
                door = d;
            }
        }

        if (door < 0) {
            for (int dx = 0; dx < 2; dx++) {
                double at = this.doorOpen(dx) ? hit(this.doors()[dx], from, to) : Double.MAX_VALUE;
                if (at < best) {
                    best = at;
                    door = dx;
                }
            }
        }

        return door < 0 ? null : new int[]{seat, door};
    }

    @Override
    public void packUp() {
        this.ejectPassengers();
        this.spawnAtLocation(this.packed(new ItemStack(this.vehicleItem())));
        this.discard();
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            this.blastTyres(source);
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount);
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
        tag.putInt("Reload", this.reload);
        SkynexEntity.Stance s = this.stance();
        tag.putBoolean("Deployed", s == SkynexEntity.Stance.DEPLOYED || s == SkynexEntity.Stance.DEPLOYING);
        tag.putFloat("Turret", this.turretYaw());
        tag.putFloat("Gun", this.gunPitch());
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
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.maxHealth();
        this.entityData.set(DATA_HEALTH, this.health);
        this.reload = tag.getInt("Reload");
        boolean deployed = this.hasStance() && tag.getBoolean("Deployed");
        boolean aimed = deployed || !this.hasStance() && tag.contains("Turret");
        this.setStance(deployed ? SkynexEntity.Stance.DEPLOYED : SkynexEntity.Stance.STOWED);
        this.entityData.set(DATA_TURRET, aimed ? tag.getFloat("Turret") : this.stowedTurret());
        this.entityData.set(DATA_GUN, aimed ? tag.getFloat("Gun") : 0.0F);
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        String a = "animation." + this.modelName() + ".";
        RawAnimation idle = RawAnimation.begin().thenLoop(a + "idle");
        RawAnimation destroy = RawAnimation.begin().thenPlay(a + "destroy").thenLoop(a + "wreck");
        RawAnimation burning = RawAnimation.begin().thenLoop(a + "wreck");
        controllers.add(CamoNet.controller(this, this.modelName()));
        controllers.add(
            new AnimationController(this, "main", 4, state -> {
                    if (this.isWreck()) {
                        return state.setAndContinue(this.wreckAge() < 30L ? destroy : burning);
                    } else {
                        return this.driver() == null && this.operator() == null ? PlayState.STOP : state.setAndContinue(idle);
                    }
                })
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
                .setParticleKeyframeHandler(
                    event -> ClientHooks.vehicleParticle(this, event.getKeyframeData().getEffect(), event.getKeyframeData().getLocator())
                )
        );
        RawAnimation deploy = RawAnimation.begin().thenPlayAndHold(a + "deploy");
        RawAnimation stow = RawAnimation.begin().thenPlayAndHold(a + "stow");
        controllers.add(new AnimationController(this, "jacks", 4, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stance()) {
                    case STOWED -> PlayState.STOP;
                    case DEPLOYING, DEPLOYED, RETURNING -> state.setAndContinue(deploy);
                    case STOWING -> state.setAndContinue(stow);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));

        for (int door = 0; door < 2; door++) {
            int d = door;
            String name = door == 0 ? "cab_door_l" : "cab_door_r";
            RawAnimation open = RawAnimation.begin().thenPlayAndHold(a + name + "_open");
            RawAnimation close = RawAnimation.begin().thenPlayAndHold(a + name + "_close");
            controllers.add(
                new AnimationController(
                        this,
                        "door_" + door,
                        0,
                        state -> !this.isWreck() && (this.doorUsed[d] || this.doorOpen(d))
                            ? state.setAndContinue(this.doorOpen(d) ? open : close)
                            : PlayState.STOP
                    )
                    .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
            );
        }

        RawAnimation scan = RawAnimation.begin().thenLoop(a + this.scanAnimation());
        controllers.add(new AnimationController(this, "scan", 10, state -> this.radarOn() ? state.setAndContinue(scan) : PlayState.STOP));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public static enum Stance {
        STOWED,
        DEPLOYING,
        DEPLOYED,
        RETURNING,
        STOWING;
    }
}
