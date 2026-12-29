package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.Squads;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.List;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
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

public class TechnicalEntity extends WheeledVehicle implements GeoEntity, CannonAirDefence {
    public static final int MAX_AMMO = 200;
    private static final int RELOAD_TICKS = 160;
    private static final int TOP_UP_AFTER = 200;
    public static final double ROUND_SPEED = 44.0;
    public static final double RANGE = 900.0;
    public static final double ENGAGE_RANGE = 450.0;
    public static final double MOB_RANGE = 96.0;
    private static final float RATE = 0.45F;
    private static final float TURRET_RATE = 14.0F;
    private static final float GUN_RATE = 9.0F;
    private static final float MIN_ELEVATION = -15.0F;
    private static final float MAX_ELEVATION = 70.0F;
    private static final float CAB_SECTOR = 40.0F;
    private static final float CAB_FLOOR = -6.0F;
    private static final float SPREAD = 0.4F;
    private static final float BOT_SPREAD = 0.6F;
    private static final float BOT_TOLERANCE = 3.0F;
    private static final float LIVING_DAMAGE = 9.0F;
    private static final float VEHICLE_DAMAGE = 5.0F;
    private static final float HIT_FACTOR = 0.4F;
    private static final float SIGHT_CONE = 20.0F;
    private static final int BURST = 10;
    private static final int BURST_PAUSE = 14;
    private static final int SEARCH_TICKS = 5;
    private static final int FAR_SEARCH = 20;
    private static final float MAX_HEALTH = 70.0F;
    private static final float BLAST_FACTOR = 2.5F;
    public static final int WRECK_TICKS = 3600;
    private static final float CAB_SCALE = 0.8F;
    public static final double PINTLE = -1.84;
    public static final double TRUNNION_Y = 2.061875;
    public static final double BORE_UP = 0.088125;
    public static final double MUZZLE = 1.4675;
    public static final double GUNNER_BACK = 0.4875;
    public static final double BED_FLOOR = 0.825;
    private static final Vec3 DRIVER = new Vec3(-0.41, 0.48249999999999993, 0.475);
    private static final double DRIVER_EYE_LIFT = 0.15625;
    private static final GroundVehicle.Body BODY = new GroundVehicle.Body(2.875, 2.90625, 1.0, 1.9F, 5, 1.85, 1.25, 0.3, 0.02, 0.05, 0.985, 0.002, 38.0);
    private static final WheeledVehicle.Axles AXLES = new WheeledVehicle.Axles(new double[]{1.89, -1.47}, new double[]{1.0, 0.0}, 0.8, 0.4, 34.0F);
    private static final AABB DOOR = new AABB(-1.15, 0.5, 0.3, -0.85, 1.8, 1.4);
    private static final AABB SEAT = new AABB(-0.85, 0.5, 0.2, -0.05, 1.75, 1.2);
    private static final AABB BED = new AABB(-0.85, 0.75, -2.9, 0.85, 2.4, -1.0);
    private static final int DOOR_TICKS = 30;
    private static final int SHUT_BEHIND = 15;
    private static final int LEFT_OPEN = 200;
    public static final byte EVENT_SHOT = 80;
    public static final byte EVENT_TRACER = 81;
    public static final byte EVENT_DESTROYED = 84;
    private static final EntityDataAccessor<Float> DATA_TURRET = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_GUN = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_AMMO = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_RELOAD = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_RESERVE = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GUNNER = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_DOOR = SynchedEntityData.defineId(TechnicalEntity.class, EntityDataSerializers.BOOLEAN);
    @Nullable
    public static Entity drawnRider;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID owner;
    private float health = 70.0F;
    private int reload;
    private int burstLeft = 10;
    private int burstPause;
    private int shutAt;
    private int lastShot;
    private int reserve = 400;
    private boolean doorUsed;
    private boolean doorSeen;
    private float rounds;
    private boolean trigger;
    private int designated = -1;
    private int aimHeldBy = -1;
    private FireRules rules = FireRules.DEFAULT;
    private final FireControl fireControl = new FireControl();
    public float turretO;
    public float turret;
    public float gunO;
    public float gun;
    public float recoil;
    private int lastShotTick = -100;
    private int shotsHeard;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-0.6875, 0.9375, 2.75), new Vec3(0.6875, 0.9375, 2.75)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-0.8125, 0.96875, -2.75), new Vec3(0.8125, 0.96875, -2.75)};

    public TechnicalEntity(EntityType<? extends TechnicalEntity> type, Level level) {
        super(type, level, BODY, AXLES, true, 0.8);
        this.suspension.steadyInTurns();
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURRET, 0.0F);
        builder.define(DATA_GUN, 0.0F);
        builder.define(DATA_AMMO, 200);
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_RELOAD, (byte)0);
        builder.define(DATA_RESERVE, 400);
        builder.define(DATA_GUNNER, -1);
        builder.define(DATA_HEALTH, 70.0F);
        builder.define(DATA_DOOR, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_DOOR.equals(key)) {
            boolean now = (Boolean)this.entityData.get(DATA_DOOR);
            this.doorUsed = this.doorUsed | now != this.doorSeen;
            this.doorSeen = now;
        }
    }

    public boolean doorOpen() {
        return (Boolean)this.entityData.get(DATA_DOOR);
    }

    private void setDoor(boolean open) {
        this.entityData.set(DATA_DOOR, open);
    }

    private void door(boolean in) {
        if (!this.level().isClientSide && !this.isWreck()) {
            this.setDoor(true);
            this.shutAt = this.tickCount + (in ? 15 : 30);
        }
    }

    @Nullable
    @Override
    public Player operator() {
        return this.seated(DATA_GUNNER);
    }

    @Nullable
    public M2GunnerEntity soldier() {
        int id = (Integer)this.entityData.get(DATA_GUNNER);

        for (Entity e : this.getPassengers()) {
            if (e.getId() == id && e instanceof M2GunnerEntity s) {
                return s;
            }
        }

        return null;
    }

    public boolean atGun(Entity e) {
        return e.getId() == (Integer)this.entityData.get(DATA_GUNNER) && this.hasPassenger(e);
    }

    public boolean gunFree() {
        return !this.isWreck() && this.operator() == null && this.soldier() == null;
    }

    @Override
    public boolean board(Player player, int seat) {
        EntityDataAccessor<Integer> slot = seat == 1 ? DATA_DRIVER : DATA_GUNNER;
        if (!this.isWreck() && (seat == 0 ? this.gunFree() : this.seated(DATA_DRIVER) == null)) {
            if (player.getVehicle() == this) {
                if (this.atGun(player)) {
                    this.entityData.set(DATA_GUNNER, -1);
                } else {
                    this.entityData.set(DATA_DRIVER, -1);
                }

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

    public boolean man(M2GunnerEntity soldier) {
        if (this.gunFree() && !soldier.isPassenger()) {
            this.entityData.set(DATA_GUNNER, soldier.getId());
            if (!soldier.startRiding(this)) {
                this.entityData.set(DATA_GUNNER, -1);
                return false;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    protected boolean canAddPassenger(Entity passenger) {
        if (this.isWreck() || this.getPassengers().size() >= 2) {
            return false;
        } else {
            return !(passenger instanceof M2GunnerEntity) ? passenger instanceof Player : this.operator() == null && this.soldier() == null;
        }
    }

    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.level().isClientSide) {
            if (passenger instanceof M2GunnerEntity) {
                this.entityData.set(DATA_GUNNER, passenger.getId());
            } else if ((Integer)this.entityData.get(DATA_GUNNER) != passenger.getId() && (Integer)this.entityData.get(DATA_DRIVER) != passenger.getId()) {
                this.entityData.set(this.gunFree() ? DATA_GUNNER : DATA_DRIVER, passenger.getId());
            }

            if (passenger instanceof Player && (Integer)this.entityData.get(DATA_DRIVER) == passenger.getId()) {
                this.door(true);
            }
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        boolean driver = (Integer)this.entityData.get(DATA_DRIVER) == passenger.getId();
        if (passenger instanceof Player && driver) {
            this.door(false);
            this.leaving(passenger, DOOR);
        } else if (this.atGun(passenger)) {
            this.leaving(passenger, null);
        }

        super.removePassenger(passenger);
        if (!this.level().isClientSide && (Integer)this.entityData.get(DATA_GUNNER) == passenger.getId()) {
            this.entityData.set(DATA_GUNNER, -1);
            this.trigger = false;
            this.fireControl.release();
        }
    }

    private Vec3 gunnerFeet(float turretOnHull) {
        float t = turretOnHull * (float) (Math.PI / 180.0);
        return new Vec3(-Mth.sin(t) * 0.4875, 0.825, -1.84 - Mth.cos(t) * 0.4875);
    }

    private float turretNow() {
        return this.level().isClientSide ? this.turret : this.turretYaw();
    }

    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        if (passenger.getId() == (Integer)this.entityData.get(DATA_DRIVER)) {
            return this.onHull(DRIVER.x, DRIVER.y + 0.15625, DRIVER.z);
        } else {
            Vec3 feet = this.gunnerFeet(this.turretNow());
            return this.onHull(feet.x, feet.y, feet.z).add(passenger.getVehicleAttachmentPoint(this));
        }
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        if (rider.getId() == (Integer)this.entityData.get(DATA_DRIVER)) {
            return new GroundVehicle.SeenSeat(DRIVER.add(0.0, 0.15, 0.0), 0.0F, 0.8F);
        } else {
            float t = this.turretNow();
            Vec3 feet = this.gunnerFeet(t);
            return new GroundVehicle.SeenSeat(feet.add(0.0, 0.15 + rider.getVehicleAttachmentPoint(this).y, 0.0), t, 1.0F);
        }
    }

    public boolean shouldRiderSit() {
        Entity drawn = drawnRider;
        return drawn == null || !this.atGun(drawn);
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (passenger instanceof M2GunnerEntity soldier) {
            float bearing = this.getYRot() + this.turretNow();
            float pitch = this.level().isClientSide ? this.gun : this.gunPitch();
            soldier.setYRot(bearing);
            soldier.setYBodyRot(bearing);
            soldier.setYHeadRot(bearing);
            soldier.setXRot(-pitch);
        } else {
            float turned = this.getYRot() - this.yRotO;
            passenger.setYRot(passenger.getYRot() + turned);
            passenger.setYHeadRot(passenger.getYHeadRot() + turned);
        }
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 out = this.dismountByDoor(passenger);
        return out != null ? out : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected boolean seatFree(int seat) {
        return seat == 1 ? this.seated(DATA_DRIVER) == null : this.gunFree();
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

    @Override
    public float turretShown(float partialTick) {
        return Mth.rotLerp(partialTick, this.turretO, this.turret);
    }

    public int shotsHeard() {
        return this.shotsHeard;
    }

    @Override
    public Vec3 trunnion() {
        return this.onHullPoint(0.0, 2.061875, -1.84);
    }

    @Override
    public Vec3 gunDirection() {
        return Vec3.directionFromRotation(-this.gunPitch(), this.bearing());
    }

    public Vec3 muzzle() {
        Vec3 up = Vec3.directionFromRotation(-this.gunPitch() - 90.0F, this.bearing());
        return this.trunnion().add(up.scale(0.088125)).add(this.gunDirection().scale(1.4675));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.turretO = this.turret;
            this.gunO = this.gun;
            this.turret = this.turret + Mth.wrapDegrees(this.turretYaw() - this.turret) * 0.6F;
            this.gun = this.gun + (this.gunPitch() - this.gun) * 0.6F;
            this.recoil *= 0.5F;
        } else if (this.isWreck()) {
            if (this.wreckAge() > 3600L) {
                this.discard();
            }
        } else {
            this.tickReload();
            if (this.shutAt > 0 && this.tickCount >= this.shutAt || Math.abs(this.speed()) > 0.12 && this.doorOpen()) {
                this.shutAt = 0;
                this.setDoor(false);
            }

            Player op = this.operator();
            M2GunnerEntity soldier = op == null ? this.soldier() : null;
            Entity target = null;
            boolean fire = false;
            if (op != null) {
                if (this.aimHeldBy != op.getId()) {
                    float[] laid = this.fireControl.laid(this.level(), this.trunnion(), 44.0);
                    this.slew(
                        Mth.wrapDegrees((laid != null ? laid[0] : op.getYRot()) - this.getYRot()),
                        Mth.clamp(laid != null ? laid[1] : -op.getXRot(), -15.0F, 70.0F)
                    );
                }

                target = this.inSight(op.getLookAngle());
                fire = this.trigger;
            } else if (soldier != null && soldier.mode() != Strela10Entity.Mode.OFF) {
                this.trigger = false;
                target = this.pickTarget(soldier);
                if (target == null) {
                    this.burstLeft = 10;
                } else {
                    Vec3 c = aimPoint(target);
                    Vec3 aim = Ballistics.lead(this.trunnion(), c, target.getDeltaMovement(), 44.0);
                    Vec3 to = (aim == null ? c : aim).subtract(this.trunnion());
                    float bearing = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
                    float elevation = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
                    float wantTurret = Mth.wrapDegrees(bearing - this.getYRot());
                    float wantGun = Mth.clamp(elevation, -15.0F, 70.0F);
                    this.slew(wantTurret, wantGun);
                    boolean onTarget = Math.abs(Mth.wrapDegrees(wantTurret - this.turretYaw())) < 3.0F && Math.abs(wantGun - this.gunPitch()) < 3.0F;
                    if (this.burstPause > 0) {
                        this.burstPause--;
                    } else if (onTarget) {
                        fire = true;
                    }
                }

                soldier.setBusy(target != null);
            } else {
                this.trigger = false;
                if (soldier != null) {
                    soldier.setBusy(false);
                }
            }

            this.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
            if (fire && this.ammo() > 0 && this.reload == 0) {
                this.rounds += 0.45F;
                if (this.rounds >= 1.0F) {
                    this.rounds--;
                    this.shoot(op, op == null);
                    if (op == null && --this.burstLeft <= 0) {
                        this.burstLeft = 10 + this.random.nextInt(5);
                        this.burstPause = 14 + this.random.nextInt(8);
                    }
                }
            }
        }
    }

    private void tickReload() {
        if ((Integer)this.entityData.get(DATA_RESERVE) != this.reserve) {
            this.entityData.set(DATA_RESERVE, this.reserve);
        }

        if (this.reload == 0 && this.reserve > 0 && (this.ammo() <= 0 || this.ammo() < 200 && this.tickCount - this.lastShot > 200)) {
            this.reload = 160;
        }

        if (this.reload > 0 && --this.reload == 0) {
            int take = Math.min(200 - this.ammo(), this.reserve);
            this.reserve -= take;
            this.entityData.set(DATA_AMMO, this.ammo() + take);
            this.level()
                .playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 0.9F);
        }

        int seconds = (this.reload + 19) / 20;
        if (seconds != this.reloadSeconds()) {
            this.entityData.set(DATA_RELOAD, (byte)seconds);
        }
    }

    private void slew(float wantTurret, float wantGun) {
        float t = this.turretYaw();
        float g = this.gunPitch();
        float t1 = Mth.wrapDegrees(t + Mth.clamp(Mth.wrapDegrees(wantTurret - t), -14.0F, 14.0F));
        float g1 = Mth.clamp(g + Mth.clamp(wantGun - g, -9.0F, 9.0F), floor(t1), 70.0F);
        this.entityData.set(DATA_TURRET, t1);
        this.entityData.set(DATA_GUN, g1);
    }

    private static float floor(float turret) {
        return Math.abs(Mth.wrapDegrees(turret)) < 40.0F ? -6.0F : -15.0F;
    }

    public void holdAim(Player gunner, boolean held) {
        this.aimHeldBy = held ? gunner.getId() : -1;
    }

    private static Vec3 aimPoint(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    private boolean sees(Vec3 eye, Vec3 at) {
        return Ballistics.clearLine(this.level(), eye, at, this);
    }

    @Nullable
    private Entity pickTarget(M2GunnerEntity s) {
        Vec3 eye = this.trunnion();
        Entity current = GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET));
        if (this.tickCount % 5 != 0) {
            return current != null && this.takes(s, current, eye) ? current : null;
        } else {
            Entity best = null;
            double nearest = Double.MAX_VALUE;

            for (GuidedMunition m : GuidedMunition.airborne(this.level())) {
                double d = m.getBoundingBox().getCenter().distanceToSqr(eye);
                if (d < nearest && this.takes(s, m, eye)) {
                    nearest = d;
                    best = m;
                }
            }

            for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                double d = jet.getBoundingBox().getCenter().distanceToSqr(eye);
                if (jet.level() == this.level() && d < nearest && this.takes(s, jet, eye)) {
                    nearest = d;
                    best = jet;
                }
            }

            if ((this.tickCount + this.getId()) % 20 < 5 && s.engages(FireRules.Category.AIR)) {
                for (Entity e : this.level().getEntities((Entity)null, this.getBoundingBox().inflate(270.0), ForeignVehicles::is)) {
                    double d = e.getBoundingBox().getCenter().distanceToSqr(eye);
                    if (d < nearest && this.takes(s, e, eye)) {
                        nearest = d;
                        best = e;
                    }
                }
            }

            if (s.takesMobs()) {
                for (Mob mob : this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(96.0), ex -> ex instanceof Enemy)) {
                    double d = mob.getBoundingBox().getCenter().distanceToSqr(eye);
                    if (d < nearest && this.takes(s, mob, eye)) {
                        nearest = d;
                        best = mob;
                    }
                }
            }

            return best;
        }
    }

    private boolean takes(M2GunnerEntity s, Entity e, Vec3 eye) {
        if (!e.isRemoved() && (e.isAlive() || e instanceof GuidedMunition) && !this.hasPassenger(e) && e != this) {
            boolean all = s.mode() == Strela10Entity.Mode.ALL;
            double reach;
            if (e instanceof GuidedMunition m) {
                if (!m.isFlying()
                    || m.getState() == GuidedMunition.State.FALLING
                    || m.isPassenger()
                    || FireRules.never(m)
                    || !s.engages(FireRules.Category.of(MunitionTypes.of(m)))
                    || !all && Squads.allied(this.level().getServer(), s.owner(), m.ownerId())) {
                    return false;
                }

                reach = 450.0;
            } else if (e instanceof Su24mEntity jet) {
                UUID flier = jet.flier();
                if (!jet.targetable()
                    || flier == null
                    || !s.engages(FireRules.Category.AIR)
                    || !all && Squads.allied(this.level().getServer(), s.owner(), flier)) {
                    return false;
                }

                reach = 450.0;
            } else if (e instanceof Enemy && e instanceof Mob) {
                if (!s.takesMobs()) {
                    return false;
                }

                reach = 96.0;
            } else {
                if (!ForeignVehicles.is(e)) {
                    return false;
                }

                if (!s.engages(FireRules.Category.AIR)
                    || e.onGround()
                    || !(e.getControllingPassenger() instanceof Player p)
                    || AirDefence.heightOverGround(e) < 4.0
                    || !all && Squads.allied(this.level().getServer(), s.owner(), p.getUUID())) {
                    return false;
                }

                reach = 450.0;
            }

            Vec3 at = aimPoint(e);
            return at.distanceToSqr(eye) <= reach * reach && this.sees(eye, at);
        } else {
            return false;
        }
    }

    @Nullable
    private GuidedMunition inSight(Vec3 dir) {
        Vec3 eye = this.trunnion();
        double best = Math.cos((float) (Math.PI / 9));
        GuidedMunition seen = null;

        for (GuidedMunition m : GuidedMunition.airborne(this.level())) {
            if (!FireRules.never(m)) {
                Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
                double range = to.length();
                double cos = range > 900.0 ? -1.0 : to.dot(dir) / range;
                if (cos > best) {
                    best = cos;
                    seen = m;
                }
            }
        }

        return seen;
    }

    private void shoot(@Nullable Player shooter, boolean bot) {
        int left = this.ammo() - 1;
        this.entityData.set(DATA_AMMO, left);
        this.lastShot = this.tickCount;
        if (left <= 0 && this.reserve > 0) {
            this.reload = 160;
        }

        float spread = (bot ? 0.6F : 0.4F) * (float) (Math.PI / 180.0);
        Vec3 dir = this.gunDirection()
            .add(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread, this.random.nextGaussian() * spread)
            .normalize();
        Entity by = (Entity)(shooter != null ? shooter : this.soldier());
        Ballistics.fire((ServerLevel)this.level(), this, this.muzzle(), dir, 44.0, 900.0, this::canHit, (e, at) -> {
            GuidedMunition munition = e instanceof MunitionPart p ? (GuidedMunition)p.getParent() : (e instanceof GuidedMunition m ? m : null);
            if (munition == null) {
                boolean vehicle = !(e instanceof LivingEntity);
                e.hurt(this.level().damageSources().mobProjectile(this, by instanceof LivingEntity l ? l : null), vehicle ? 5.0F : 9.0F);
            } else if (this.random.nextFloat() < GepardEntity.killChance(munition.getDeltaMovement().length()) * munition.hitOdds() * 0.4F) {
                munition.intercept(this);
            } else {
                this.level().broadcastEntityEvent(munition, (byte)85);
            }
        });
        this.level().broadcastEntityEvent(this, (byte)(left % 4 == 0 ? 81 : 80));
        DistantSoundPayload.shot(this, this.muzzle(), this.gunDirection(), left % 4 == 0, (byte)13);
    }

    private boolean canHit(Entity e) {
        if (e == this || this.hasPassenger(e) || HullPart.of(e, this) || !e.isPickable()) {
            return false;
        } else {
            return !(e instanceof MunitionPart) && !(e instanceof GuidedMunition)
                ? !(e instanceof Projectile) && !(e instanceof ItemEntity) && !(e instanceof HangingEntity)
                : true;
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
            this.lastShotTick = this.tickCount;
            this.shotsHeard++;
            ClientHooks.cannonShot(this, this.muzzle(), this.gunDirection(), id == 81);
        } else if (id == 84) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 1.2, 0.0), 4.5F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public byte siteKind() {
        return 27;
    }

    @Override
    public Strela10Entity.Mode mode() {
        M2GunnerEntity s = this.soldier();
        return s != null ? s.mode() : Strela10Entity.Mode.OFF;
    }

    @Override
    public void setMode(Strela10Entity.Mode mode) {
        M2GunnerEntity s = this.soldier();
        if (s != null && !this.level().isClientSide) {
            s.order(mode.ordinal(), s.targets());
        }
    }

    @Override
    public boolean radarOn() {
        return false;
    }

    @Override
    public float radarSweep(float partialTick) {
        return 0.0F;
    }

    @Override
    public int reloadSeconds() {
        return (Byte)this.entityData.get(DATA_RELOAD);
    }

    @Nullable
    @Override
    public GuidedMunition currentTarget() {
        return GuidedMunition.entity(this.level(), (Integer)this.entityData.get(DATA_TARGET)) instanceof GuidedMunition m ? m : null;
    }

    @Override
    public int ammo() {
        return (Integer)this.entityData.get(DATA_AMMO);
    }

    @Override
    public int maxAmmo() {
        return 200;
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
            this.reload = 160;
        }

        return took;
    }

    @Nullable
    @Override
    public UUID owner() {
        return this.owner;
    }

    @Override
    public double reach() {
        return 450.0;
    }

    @Override
    public void designate(int id) {
        this.designated = id;
    }

    @Override
    public int designated() {
        return this.designated;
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
    public float integrity() {
        return Mth.clamp((Float)this.entityData.get(DATA_HEALTH) / 70.0F, 0.0F, 1.0F);
    }

    @Override
    public boolean takesNet() {
        return false;
    }

    @Override
    public float engineTone() {
        return 1.25F;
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
        return new Vec3(0.215, 0.19, -0.695);
    }

    @Override
    public Vec3 exhaustDirection() {
        return new Vec3(0.0, -0.15, -1.0);
    }

    @Override
    protected boolean armoured() {
        return false;
    }

    @Override
    protected void rolledOver() {
        this.health -= 21.0F;
        this.entityData.set(DATA_HEALTH, Math.max(0.0F, this.health));
        if (this.health <= 0.0F) {
            this.knockOut();
        }
    }

    @Override
    public void packUp() {
        this.ejectPassengers();
        this.spawnAtLocation(this.packed(new ItemStack((ItemLike)ModItems.HILUX_M2.get())));
        this.discard();
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            this.blastTyres(source);
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.5F : amount);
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
        Vec3 c = this.position().add(0.0, 1.2, 0.0);
        this.markWrecked();
        this.entityData.set(DATA_TARGET, -1);
        this.trigger = false;
        this.level().broadcastEntityEvent(this, (byte)84);
        this.ejectPassengers();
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
            (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.explosion(this, c.x, c.y, c.z, 4.5F), new CustomPacketPayload[0]
        );
    }

    public ItemStack getPickResult() {
        return new ItemStack((ItemLike)ModItems.HILUX_M2.get());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Ammo", this.ammo());
        tag.putInt("Reserve", this.reserve);
        tag.putFloat("Health", this.health);
        tag.putInt("Reload", this.reload);
        tag.putFloat("Turret", this.turretYaw());
        tag.putFloat("Gun", this.gunPitch());
        tag.putLong("Rules", this.rules.pack());
        tag.putLongArray("RulesOwn", this.rules.own());
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_AMMO, tag.contains("Ammo") ? Mth.clamp(tag.getInt("Ammo"), 0, 200) : 200);
        this.reserve = tag.contains("Reserve") ? Mth.clamp(tag.getInt("Reserve"), 0, this.maxReserve()) : this.maxReserve();
        this.health = tag.contains("Health") ? tag.getFloat("Health") : 70.0F;
        this.entityData.set(DATA_HEALTH, this.health);
        this.reload = tag.getInt("Reload");
        this.entityData.set(DATA_TURRET, tag.getFloat("Turret"));
        this.entityData.set(DATA_GUN, tag.getFloat("Gun"));
        if (tag.contains("Rules")) {
            this.rules = FireRules.unpack(tag.getLong("Rules")).withOwn(tag.getLongArray("RulesOwn"));
        }

        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        String a = "animation.hilux_m2.";
        RawAnimation idle = RawAnimation.begin().thenLoop(a + "idle");
        RawAnimation destroy = RawAnimation.begin().thenPlay(a + "destroy").thenLoop(a + "wreck");
        RawAnimation burning = RawAnimation.begin().thenLoop(a + "wreck");
        controllers.add(
            new AnimationController(this, "main", 4, state -> {
                    if (this.isWreck()) {
                        return state.setAndContinue(this.wreckAge() < 30L ? destroy : burning);
                    } else {
                        return this.driver() != null ? state.setAndContinue(idle) : PlayState.STOP;
                    }
                })
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
                .setParticleKeyframeHandler(
                    event -> ClientHooks.vehicleParticle(this, event.getKeyframeData().getEffect(), event.getKeyframeData().getLocator())
                )
        );
        RawAnimation open = RawAnimation.begin().thenPlayAndHold(a + "door_fl_open");
        RawAnimation close = RawAnimation.begin().thenPlayAndHold(a + "door_fl_close");
        RawAnimation fire = RawAnimation.begin().thenLoop(a + "m2_fire");
        RawAnimation reloading = RawAnimation.begin().thenPlay(a + "m2_reload");
        controllers.add(new AnimationController(this, "gun", 2, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else if (this.reloadSeconds() > 0) {
                return state.setAndContinue(reloading);
            } else {
                return this.tickCount - this.lastShotTick < 6 ? state.setAndContinue(fire) : PlayState.STOP;
            }
        }));
        controllers.add(
            new AnimationController(
                    this,
                    "door",
                    0,
                    state -> !this.isWreck() && (this.doorUsed || this.doorOpen()) ? state.setAndContinue(this.doorOpen() ? open : close) : PlayState.STOP
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
