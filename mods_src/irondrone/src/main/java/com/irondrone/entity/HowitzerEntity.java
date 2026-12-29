package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.item.ShellItem;
import com.irondrone.item.VehicleItem;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class HowitzerEntity extends TrackedVehicle implements GeoEntity, Packable, Artillery {
    public static final int SEAT_COMMANDER = 0;
    public static final int SEAT_DRIVER = 1;
    public static final int DEPLOY_TICKS = 60;
    private static final float TURRET_RATE = 1.2F;
    private static final float GUN_RATE = 0.8F;
    private static final float LAID = 0.4F;
    private static final int FIRST_WAIT = 30;
    private static final int STAY_UP = 160;
    private static final int DIRECT_UP = 400;
    private static final float DIRECT_LOW = -3.0F;
    public static final int MAX_SALVO = 10;
    private static final int DOOR_TICKS = 50;
    private static final float BLAST_FACTOR = 2.0F;
    private static final float ARMOUR = 0.45F;
    public static final int WRECK_TICKS = 3600;
    public static final byte EVENT_FIRE = 90;
    public static final byte EVENT_DESTROYED = 84;
    private static final EntityDataAccessor<Byte> DATA_STANCE = SynchedEntityData.defineId(HowitzerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_TURRET = SynchedEntityData.defineId(HowitzerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_GUN = SynchedEntityData.defineId(HowitzerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_ROUNDS = SynchedEntityData.defineId(HowitzerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COMMANDER = SynchedEntityData.defineId(HowitzerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(HowitzerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_REAR_DOOR = SynchedEntityData.defineId(HowitzerEntity.class, EntityDataSerializers.BOOLEAN);
    public final HowitzerEntity.Gun gun;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID owner;
    private float health;
    @Nullable
    private Vec3 target;
    private int missionLeft;
    private int stanceTicks;
    private int gap;
    private int stayUp;
    private int doorShut;
    private int area;
    private final Artillery.Ranging ranging = new Artillery.Ranging();
    @Nullable
    private Vec3 roundAim;
    private boolean trigger;
    private int directUp;
    private long heldChunk = Long.MIN_VALUE;
    private long heldLand = Long.MIN_VALUE;
    private double offsetAlong;
    private double offsetAcross;
    public float turretO;
    public float turret;
    public float gunO;
    public float gunShown;
    private int firedAt = -100;
    private boolean refire;
    private final boolean[] hatchUsed = new boolean[4];
    private static final int TURRET_ALONG = 3;
    private static final int TURRET_ACROSS = 2;
    private GroundVehicle.SeatSpot[] seatSpots;

    public HowitzerEntity(EntityType<? extends HowitzerEntity> type, Level level, HowitzerEntity.Gun gun) {
        super(type, level, gun.chassis, 6);
        this.gun = gun;
        this.health = gun.maxHealth;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STANCE, (byte)HowitzerEntity.Stance.STOWED.ordinal());
        builder.define(DATA_TURRET, 0.0F);
        builder.define(DATA_GUN, 0.0F);
        builder.define(DATA_ROUNDS, 0);
        builder.define(DATA_COMMANDER, -1);
        builder.define(DATA_HEALTH, 100.0F);
        builder.define(DATA_REAR_DOOR, false);
    }

    @Override
    public float integrity() {
        return Mth.clamp((Float)this.entityData.get(DATA_HEALTH) / this.gun.maxHealth, 0.0F, 1.0F);
    }

    public HowitzerEntity.Stance stance() {
        return HowitzerEntity.Stance.values()[Mth.clamp((Byte)this.entityData.get(DATA_STANCE), 0, HowitzerEntity.Stance.values().length - 1)];
    }

    private void setStance(HowitzerEntity.Stance stance) {
        this.entityData.set(DATA_STANCE, (byte)stance.ordinal());
        this.stanceTicks = 0;
    }

    private static double[] turretBox(HowitzerEntity.Gun gun) {
        return switch (gun) {
            case AKATSIYA -> new double[]{19.0, 35.0, 22.0, 45.0};
            case M109 -> new double[]{25.0, 42.0, 26.0, 43.0};
            case PZH2000 -> new double[]{39.0, 37.0, 26.0, 55.0};
        };
    }

    @Override
    protected void placeExtraParts(HullPart<GroundVehicle>[] parts, int from) {
        if (this.gun != null) {
            double[] box = turretBox(this.gun);
            double ahead = box[0] / 16.0;
            double behind = box[1] / 16.0;
            double half = box[2] / 16.0;
            double bottom = this.gun.chassis.height();
            double top = box[3] / 16.0;
            double along = (ahead + behind) / 3.0;
            double across = 2.0 * half / 2.0;
            float side = (float)Math.max(along, across);
            float height = (float)Math.max(0.3, top - bottom);
            float t = this.turretYaw() * (float) (Math.PI / 180.0);
            double sin = Mth.sin(t);
            double cos = Mth.cos(t);

            for (int i = 0; i < 3; i++) {
                double u = ahead - along * (i + 0.5);

                for (int j = 0; j < 2; j++) {
                    double v = -half + across * (j + 0.5);
                    parts[from + i * 2 + j].place(this.gun.ringForward + cos * u - sin * v, sin * u + cos * v, bottom, side, height);
                }
            }
        }
    }

    public float turretYaw() {
        return (Float)this.entityData.get(DATA_TURRET);
    }

    public float gunPitch() {
        return (Float)this.entityData.get(DATA_GUN);
    }

    @Override
    public float turretShown(float partialTick) {
        return Mth.rotLerp(partialTick, this.turretO, this.turret);
    }

    public boolean rearDoorOpen() {
        return (Boolean)this.entityData.get(DATA_REAR_DOOR);
    }

    @Nullable
    @Override
    public UUID owner() {
        return this.owner;
    }

    @Nullable
    public Player commander() {
        return this.seated(DATA_COMMANDER);
    }

    @Override
    public String panelName() {
        return this.gun.model;
    }

    @Override
    public byte siteKind() {
        return switch (this.gun) {
            case AKATSIYA -> 14;
            case M109 -> 15;
            case PZH2000 -> 16;
        };
    }

    @Override
    public double minRange() {
        return this.gun.minRange;
    }

    @Override
    public double maxRange() {
        return this.gun.maxRange;
    }

    @Override
    public double[] spread(double far) {
        return Artillery.patch(far, this.gun.rangeError, this.gun.deflectionError);
    }

    @Override
    public double flightSeconds(double far) {
        return ShellEntity.flightTicks(far, 0.0, this.gun.maxRange) / 20.0;
    }

    @Override
    public int rounds() {
        return (Integer)this.entityData.get(DATA_ROUNDS);
    }

    @Override
    public int capacity() {
        return this.gun.capacity;
    }

    @Override
    public boolean loaded(int slot) {
        return slot < this.rounds();
    }

    @Override
    public int slotColumns() {
        return this.gun.capacity % 10 == 0 ? 10 : 9;
    }

    @Override
    public int maxSalvo() {
        return 10;
    }

    @Nullable
    @Override
    public String ammoKey() {
        return this.rounds() > 0 ? "he" : null;
    }

    @Override
    public boolean loading() {
        return false;
    }

    @Override
    public String stanceKey() {
        return "gun." + this.stance().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean stowed() {
        return this.stance() == HowitzerEntity.Stance.STOWED;
    }

    public float bearing() {
        return this.getYRot() + this.turretYaw();
    }

    public Vec3 trunnion() {
        float t = this.laidOnHull(this.bearing(), this.gunPitch())[0] * (float) (Math.PI / 180.0);
        return this.onHullPoint(Mth.sin(t) * this.gun.trunnionAhead, this.gun.trunnionUp, this.gun.ringForward + Mth.cos(t) * this.gun.trunnionAhead);
    }

    public Vec3 gunDirection() {
        return Vec3.directionFromRotation(-this.gunPitch(), this.bearing());
    }

    public Vec3 muzzle() {
        return this.trunnion().add(this.gunDirection().scale(this.gun.muzzle));
    }

    @Override
    public boolean order(Player player, @Nullable BlockPos target, int count, int area) {
        if (target == null) {
            this.missionLeft = 0;
            this.stayUp = 0;
            this.letGoOfTarget();
            return false;
        } else {
            double far = Math.hypot(target.getX() + 0.5 - this.getX(), target.getZ() + 0.5 - this.getZ());
            if (!(far < this.minRange()) && !(far > this.maxRange())) {
                int rounds = Math.min(Math.min(count, 10), this.rounds());
                if (rounds <= 0) {
                    player.displayClientMessage(Component.translatable("message.irondrone.howitzer.empty").withStyle(ChatFormatting.RED), true);
                    return false;
                } else {
                    this.letGoOfTarget();
                    this.target = new Vec3(target.getX() + 0.5, Double.NaN, target.getZ() + 0.5);
                    this.missionLeft = rounds;
                    this.area = Mth.clamp(area, 0, 300);
                    this.roundAim = null;
                    if (this.area == 0) {
                        this.ranging.aimAt(this.target, this.random);
                        this.offsetAlong = this.offsetAcross = 0.0;
                    } else {
                        this.offsetAlong = this.random.nextGaussian() * 0.6;
                        this.offsetAcross = this.random.nextGaussian() * 0.6;
                    }

                    this.heldChunk = ChunkPos.asLong(target);
                    MunitionChunkLoader.hold((ServerLevel)this.level(), this.getUUID(), this.heldChunk, false);
                    if (this.heldLand == Long.MIN_VALUE) {
                        this.heldLand = this.chunkPosition().toLong();
                        MunitionChunkLoader.holdAround((ServerLevel)this.level(), this.getUUID(), this.heldLand);
                    }

                    player.displayClientMessage(
                        Math.abs(this.speed()) > 0.02 && this.stance() == HowitzerEntity.Stance.STOWED
                            ? Component.translatable("message.irondrone.artillery.stopping")
                            : Component.translatable("message.irondrone.artillery.ordered", new Object[]{rounds}),
                        true
                    );
                    return true;
                }
            } else {
                player.displayClientMessage(
                    Component.translatable("message.irondrone.artillery.out_of_range", new Object[]{(int)this.minRange(), (int)this.maxRange()})
                        .withStyle(ChatFormatting.RED),
                    true
                );
                return false;
            }
        }
    }

    private void letGoOfTarget() {
        if (this.heldChunk != Long.MIN_VALUE && this.level() instanceof ServerLevel server) {
            MunitionChunkLoader.letGo(server, this.getUUID(), this.heldChunk, false);
        }

        this.heldChunk = Long.MIN_VALUE;
    }

    private void letGoOfLand() {
        if (this.heldLand != Long.MIN_VALUE && this.level() instanceof ServerLevel server) {
            MunitionChunkLoader.letGoAround(server, this.getUUID(), this.heldLand);
        }

        this.heldLand = Long.MIN_VALUE;
    }

    private boolean firing() {
        return this.target != null && this.missionLeft > 0 && this.rounds() > 0;
    }

    @Override
    public void tick() {
        super.tick();
        this.stanceTicks++;
        if (this.level().isClientSide) {
            this.turretO = this.turret;
            this.gunO = this.gunShown;
            this.turret = this.turret + Mth.wrapDegrees(this.turretYaw() - this.turret) * 0.5F;
            this.gunShown = this.gunShown + (this.gunPitch() - this.gunShown) * 0.5F;
        } else if (this.isWreck()) {
            if (this.wreckAge() > 3600L) {
                this.discard();
            }
        } else {
            if (this.doorShut > 0 && --this.doorShut == 0) {
                this.entityData.set(DATA_REAR_DOOR, false);
            }

            Player eye = this.commander();
            if (eye == null) {
                this.trigger = false;
                this.directUp = 0;
            }

            boolean wanted = this.firing() || this.directUp > 0;
            if (!wanted && this.stance() == HowitzerEntity.Stance.STOWED && this.stanceTicks > 20) {
                this.letGoOfLand();
            }

            switch (this.stance()) {
                case STOWED:
                    if (this.directUp > 0 && !this.firing()) {
                        this.directUp--;
                    }

                    if (wanted && Math.abs(this.speed()) < 0.02) {
                        this.setStance(HowitzerEntity.Stance.DEPLOYING);
                        this.entityData.set(DATA_GUN, this.gun.stowElevation);
                    }
                    break;
                case DEPLOYING:
                    if (this.stanceTicks >= 60) {
                        this.setStance(HowitzerEntity.Stance.DEPLOYED);
                        this.gap = 30;
                    }
                    break;
                case DEPLOYED:
                    if (this.firing()) {
                        this.stayUp = 160;
                        this.lay();
                    } else {
                        if (this.target != null) {
                            this.target = null;
                            this.letGoOfTarget();
                        }

                        if (this.directUp > 0 && eye != null) {
                            this.directUp--;
                            this.stayUp = 160;
                            this.layByEye(eye);
                        } else if (this.stayUp > 0) {
                            this.stayUp--;
                        } else if (this.slew(0.0F, this.gun.stowElevation)) {
                            this.setStance(HowitzerEntity.Stance.STOWING);
                        }
                    }
                    break;
                case STOWING:
                    if (this.stanceTicks >= 60) {
                        this.setStance(HowitzerEntity.Stance.STOWED);
                        this.entityData.set(DATA_TURRET, 0.0F);
                        this.entityData.set(DATA_GUN, 0.0F);
                    }
            }
        }
    }

    private void lay() {
        if (this.gap > 0) {
            this.gap--;
        }

        Vec3 aim = this.aimPoint();
        Vec3 from = this.trunnion();
        Vec3 v = ShellEntity.velocity(from, aim, this.gun.maxRange);
        float bearing = (float)(Mth.atan2(-v.x, v.z) * 180.0F / (float)Math.PI);
        float elevation = (float)(Mth.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z)) * 180.0F / (float)Math.PI);
        boolean laid = this.slew(Mth.wrapDegrees(bearing - this.getYRot()), Mth.clamp(elevation, 5.0F, this.gun.maxElevation));
        if (!laid && this.gap < 30) {
            this.gap = 30;
        }

        if (laid && this.gap == 0) {
            this.fire(aim);
            this.gap = this.gun.shotGap + this.random.nextInt(30);
        }
    }

    private Vec3 aimPoint() {
        if (this.roundAim == null) {
            this.roundAim = this.area > 0 ? Artillery.inArea(this.random, this.target, this.area) : this.ranging.next(this.target, this.random);
        }

        Vec3 t = this.roundAim;
        int x = Mth.floor(t.x);
        int z = Mth.floor(t.z);
        double ground = MunitionChunkLoader.loaded(this.level(), BlockPos.containing(t.x, 0.0, t.z))
            ? this.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z)
            : this.getY();
        return new Vec3(t.x, ground, t.z);
    }

    private void layByEye(Player eye) {
        if (this.gap > 0) {
            this.gap--;
        }

        this.slew(Mth.wrapDegrees(eye.getYRot() - this.getYRot()), Mth.clamp(-eye.getXRot(), -3.0F, this.gun.maxElevation));
        if (this.trigger && this.gap == 0 && this.rounds() > 0) {
            this.fireAlong();
            this.gap = this.gun.shotGap + this.random.nextInt(30);
            this.directUp = 400;
        }
    }

    public void trigger(Player player, boolean down) {
        if (player == this.commander() && !this.isWreck()) {
            this.trigger = down;
            if (down) {
                if (!this.firing()) {
                    if (this.rounds() <= 0) {
                        player.displayClientMessage(Component.translatable("message.irondrone.howitzer.empty").withStyle(ChatFormatting.RED), true);
                    } else {
                        this.directUp = 400;
                        if (this.stance() == HowitzerEntity.Stance.STOWED && Math.abs(this.speed()) > 0.02) {
                            player.displayClientMessage(Component.translatable("message.irondrone.artillery.stopping"), true);
                        }
                    }
                }
            }
        }
    }

    private void fireAlong() {
        this.entityData.set(DATA_ROUNDS, this.rounds() - 1);
        Vec3 m = this.muzzle();
        double spread = this.gun.deflectionError;
        Vec3 dir = this.gunDirection()
            .add(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread, this.random.nextGaussian() * spread)
            .normalize();
        ShellEntity.fireAlong((ServerLevel)this.level(), this.gun.shellType(), m, dir.scale(this.muzzleVelocity()), this.gun.shellPower);
        this.report(m);
    }

    public double muzzleVelocity() {
        return Math.sqrt(0.2 * this.gun.maxRange);
    }

    private boolean slew(float wantTurret, float wantGun) {
        float t = this.turretYaw();
        float g = this.gunPitch();
        float dt = Mth.wrapDegrees(wantTurret - t);
        float dg = wantGun - g;
        this.entityData.set(DATA_TURRET, Mth.wrapDegrees(t + Mth.clamp(dt, -1.2F, 1.2F)));
        this.entityData.set(DATA_GUN, g + Mth.clamp(dg, -0.8F, 0.8F));
        return Math.abs(dt) <= 0.4F && Math.abs(dg) <= 0.4F;
    }

    private void fire(Vec3 aim) {
        this.entityData.set(DATA_ROUNDS, this.rounds() - 1);
        this.missionLeft--;
        this.roundAim = null;
        Vec3 at = Artillery.fall(this.random, this.position(), aim, this.gun.rangeError, this.gun.deflectionError, this.offsetAlong, this.offsetAcross);
        if (MunitionChunkLoader.loaded(this.level(), BlockPos.containing(at))) {
            at = new Vec3(at.x, this.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)), at.z);
        }

        Vec3 m = this.muzzle();
        ShellEntity.fire((ServerLevel)this.level(), this.gun.shellType(), m, at, this.gun.shellPower, this.gun.maxRange);
        this.report(m);
    }

    private void report(Vec3 m) {
        this.level().broadcastEntityEvent(this, (byte)90);
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(),
            null,
            m.x,
            m.y,
            m.z,
            3200.0,
            DistantSoundPayload.howitzer(m.x, m.y, m.z, this.gun.reportPitch),
            new CustomPacketPayload[0]
        );
    }

    @Override
    protected GroundVehicle.SeatSpot[] seatSpots() {
        if (this.seatSpots == null) {
            Vec3 d = this.gun.driver;
            double ring = this.gun.ringForward;
            this.seatSpots = new GroundVehicle.SeatSpot[]{
                new GroundVehicle.SeatSpot(1, new AABB(d.x - 0.45, d.y + 0.2, d.z - 0.45, d.x + 0.45, d.y + 1.1, d.z + 0.45)),
                new GroundVehicle.SeatSpot(0, new AABB(-1.3, this.gun.ringUp + 0.3, ring - 1.4, 1.3, this.gun.commander.y + 0.9, ring + 1.4))
            };
        }

        return this.seatSpots;
    }

    @Override
    protected boolean seatFree(int seat) {
        return this.seated(seat == 1 ? DATA_DRIVER : DATA_COMMANDER) == null;
    }

    @Nullable
    @Override
    protected Player standInDriver() {
        return this.commander();
    }

    public boolean board(Player player, int seat) {
        EntityDataAccessor<Integer> slot = seat == 1 ? DATA_DRIVER : DATA_COMMANDER;
        if (!this.isWreck() && this.seated(slot) == null) {
            if (player.getVehicle() == this) {
                this.entityData.set(seat == 1 ? DATA_COMMANDER : DATA_DRIVER, -1);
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

    public boolean boardAny(Player player) {
        return this.board(player, 0) || this.board(player, 1);
    }

    public boolean switchSeat(Player player) {
        return this.board(player, player == this.commander() ? 1 : 0);
    }

    protected boolean canAddPassenger(Entity passenger) {
        return !this.isWreck() && this.getPassengers().size() < 2 && passenger instanceof Player;
    }

    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        this.hatch(passenger);
        if (!this.level().isClientSide
            && (Integer)this.entityData.get(DATA_COMMANDER) != passenger.getId()
            && (Integer)this.entityData.get(DATA_DRIVER) != passenger.getId()) {
            this.entityData.set(this.seated(DATA_COMMANDER) == null ? DATA_COMMANDER : DATA_DRIVER, passenger.getId());
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        this.hatch(passenger);
        if (!this.level().isClientSide && (Integer)this.entityData.get(DATA_COMMANDER) == passenger.getId()) {
            this.entityData.set(DATA_COMMANDER, -1);
        }
    }

    private void hatch(Entity passenger) {
        if (!this.level().isClientSide && passenger instanceof Player && !this.isWreck()) {
            this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 1.0F, 0.85F);
        }
    }

    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        if (passenger.getId() == (Integer)this.entityData.get(DATA_DRIVER)) {
            return this.onHull(this.gun.driver.x, this.gun.driver.y, this.gun.driver.z);
        } else {
            float t = (this.level().isClientSide ? this.turret : this.turretYaw()) * (float) (Math.PI / 180.0);
            Vec3 c = this.gun.commander;
            double right = c.x * Mth.cos(t) + c.z * Mth.sin(t);
            double forward = -c.x * Mth.sin(t) + c.z * Mth.cos(t);
            return this.onHull(right, c.y, this.gun.ringForward + forward);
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
        Vec3 side = new Vec3(-fwd.z, 0.0, fwd.x).scale(this.gun.chassis.halfWidth() + 0.8);

        for (Vec3 spot : new Vec3[]{this.position().add(side), this.position().subtract(side), this.position().add(fwd.scale(-this.gun.chassis.rear() - 0.8))}) {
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
    public boolean netBack() {
        return this.stance() != HowitzerEntity.Stance.STOWED;
    }

    @Override
    protected boolean canDrive() {
        return this.stance() == HowitzerEntity.Stance.STOWED && super.canDrive();
    }

    @Override
    protected Component whyNotDriving() {
        return (Component)(this.stance() != HowitzerEntity.Stance.STOWED
            ? Component.translatable("message.irondrone.artillery.deployed")
            : super.whyNotDriving());
    }

    public void loadShells(Player player, ItemStack stack) {
        if (!this.isWreck() && stack.getItem() == this.gun.shell()) {
            int take = Math.min(stack.getCount(), this.gun.capacity - this.rounds());
            if (take <= 0) {
                player.displayClientMessage(
                    Component.translatable("message.irondrone.howitzer.full", new Object[]{this.rounds()}).withStyle(ChatFormatting.YELLOW), true
                );
            } else {
                this.entityData.set(DATA_ROUNDS, this.rounds() + take);
                stack.consume(take, player);
                if (!this.rearDoorOpen()) {
                    this.level().playSound(null, this.getX(), this.getY() + 1.5, this.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 1.0F, 0.8F);
                }

                this.entityData.set(DATA_REAR_DOOR, true);
                this.doorShut = 50;
                this.level()
                    .playSound(
                        null, this.getX(), this.getY() + 1.5, this.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 0.6F
                    );
                player.displayClientMessage(
                    Component.translatable("message.irondrone.howitzer.loaded", new Object[]{take, this.rounds(), this.gun.capacity}), true
                );
            }
        }
    }

    @Override
    public void packUp() {
        this.ejectPassengers();
        this.letGoOfTarget();
        this.spawnAtLocation(this.withMarkings(new ItemStack(this.gun.item())));
        int left = this.rounds();

        while (left > 0) {
            int n = Math.min(left, this.gun.shell().getDefaultMaxStackSize());
            this.spawnAtLocation(new ItemStack(this.gun.shell(), n));
            left -= n;
        }

        this.discard();
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount * 0.45F);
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
        Vec3 c = this.onHullPoint(0.0, 1.5, this.gun.ringForward);
        float power = 4.0F + this.rounds() / 8.0F;
        this.markWrecked();
        Artillery.LOADED.remove(this);
        AirDefenceSites.get(((ServerLevel)this.level()).getServer()).remove(this.getUUID());
        this.target = null;
        this.missionLeft = 0;
        this.letGoOfTarget();
        this.entityData.set(DATA_ROUNDS, 0);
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
                power,
                false,
                ExplosionInteraction.NONE,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(),
            null,
            c.x,
            c.y,
            c.z,
            3200.0,
            DistantSoundPayload.explosion(this, c.x, c.y, c.z, power + 2.0F),
            new CustomPacketPayload[0]
        );
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 90) {
            this.firedAt = this.tickCount;
            this.refire = true;
            ClientHooks.howitzerShot(this.level(), this.muzzle(), this.gunDirection(), this.position());
            this.rock(this.muzzle(), this.gunDirection(), 0.12);
        } else if (id == 84) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 1.5, 0.0), 6.0F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    public ItemStack getPickResult() {
        return new ItemStack(this.gun.item());
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide && !this.isWreck()) {
            Artillery.LOADED.add(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        this.letGoOfTarget();
        this.letGoOfLand();
        if (!this.level().isClientSide) {
            Artillery.LOADED.remove(this);
        }

        if (this.getRemovalReason() != null && this.getRemovalReason().shouldDestroy() && this.level() instanceof ServerLevel server) {
            AirDefenceSites.get(server.getServer()).remove(this.getUUID());
        }
    }

    @Override
    public Vec3[] headlamps() {
        return this.gun.headlamps;
    }

    @Override
    public Vec3[] taillamps() {
        return this.gun.taillamps;
    }

    @Override
    public Vec3 exhaust() {
        return this.gun.exhaust;
    }

    @Override
    public Vec3 exhaustDirection() {
        return new Vec3(1.0, 0.15, 0.0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rounds", this.rounds());
        tag.putFloat("Health", this.health);
        HowitzerEntity.Stance s = this.stance();
        tag.putBoolean("Deployed", s == HowitzerEntity.Stance.DEPLOYED || s == HowitzerEntity.Stance.DEPLOYING);
        tag.putFloat("Turret", this.turretYaw());
        tag.putFloat("Gun", this.gunPitch());
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_ROUNDS, Mth.clamp(tag.getInt("Rounds"), 0, this.gun.capacity));
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.gun.maxHealth;
        this.entityData.set(DATA_HEALTH, this.health);
        boolean up = tag.getBoolean("Deployed");
        this.setStance(up ? HowitzerEntity.Stance.DEPLOYED : HowitzerEntity.Stance.STOWED);
        this.entityData.set(DATA_TURRET, up ? tag.getFloat("Turret") : 0.0F);
        this.entityData.set(DATA_GUN, up ? tag.getFloat("Gun") : 0.0F);
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    private String anim(String name) {
        return "animation." + this.gun.model + "." + name;
    }

    public boolean firingNow() {
        return this.tickCount - this.firedAt < 40;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        RawAnimation destroy = RawAnimation.begin().thenPlay(this.anim("destroy")).thenLoop(this.anim("wreck"));
        RawAnimation burning = RawAnimation.begin().thenLoop(this.anim("wreck"));
        controllers.add(
            new AnimationController(
                    this, "wreck", 0, state -> !this.isWreck() ? PlayState.STOP : state.setAndContinue(this.wreckAge() < 40L ? destroy : burning)
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
                .setParticleKeyframeHandler(
                    event -> ClientHooks.vehicleParticle(this, event.getKeyframeData().getEffect(), event.getKeyframeData().getLocator())
                )
        );
        controllers.add(CamoNet.controller(this, this.gun.model));
        RawAnimation idle = RawAnimation.begin().thenLoop(this.anim("idle"));
        controllers.add(
            new AnimationController(this, "main", 4, state -> !this.isWreck() && !this.getPassengers().isEmpty() ? state.setAndContinue(idle) : PlayState.STOP)
        );
        RawAnimation deploy = RawAnimation.begin().thenPlayAndHold(this.anim("deploy"));
        RawAnimation stow = RawAnimation.begin().thenPlayAndHold(this.anim("stow"));
        controllers.add(new AnimationController(this, "gun", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stance()) {
                    case STOWED -> PlayState.STOP;
                    case DEPLOYING, DEPLOYED -> state.setAndContinue(deploy);
                    case STOWING -> state.setAndContinue(stow);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        RawAnimation fire = RawAnimation.begin().thenPlay(this.anim("fire"));
        controllers.add(new AnimationController(this, "fire", 0, state -> {
            if (!this.isWreck() && this.firingNow()) {
                if (this.refire) {
                    this.refire = false;
                    state.getController().forceAnimationReset();
                }

                return state.setAndContinue(fire);
            } else {
                return PlayState.STOP;
            }
        }));
        this.hatch(controllers, 3, "rear_door", this::rearDoorOpen);
    }

    private void hatch(ControllerRegistrar controllers, int index, String name, BooleanSupplier open) {
        RawAnimation opening = RawAnimation.begin().thenPlayAndHold(this.anim(name + "_open"));
        RawAnimation closing = RawAnimation.begin().thenPlayAndHold(this.anim(name + "_close"));
        controllers.add(new AnimationController(this, name, 0, state -> {
            boolean now = open.getAsBoolean();
            this.hatchUsed[index] = this.hatchUsed[index] | now;
            return !this.isWreck() && this.hatchUsed[index] ? state.setAndContinue(now ? opening : closing) : PlayState.STOP;
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected double cullReach() {
        return Math.max(super.cullReach(), Math.abs(this.gun.ringForward) + this.gun.trunnionAhead + this.gun.muzzle + 1.0);
    }

    @Override
    protected double cullTop() {
        return Math.max(super.cullTop(), this.gun.trunnionUp + this.gun.muzzle + 0.5);
    }

    public static enum Gun {
        AKATSIYA(
            "akatsiya",
            new TrackedVehicle.Chassis(
                3.4625,
                3.5375,
                1.625,
                1.625F,
                6,
                1.378125,
                wheels(-37.1, -19.2, -2.3, 11.2, 24.2, 36.9),
                new Suspension.Contact[]{
                    new Suspension.Contact(-1.378125, 3.0625, 0.3125, false),
                    new Suspension.Contact(1.378125, 3.0625, 0.3125, false),
                    new Suspension.Contact(-1.378125, -3.225, 0.34375, false),
                    new Suspension.Contact(1.378125, -3.225, 0.34375, false),
                    new Suspension.Contact(0.0, -2.0, 0.4375, false),
                    new Suspension.Contact(0.0, 0.0, 0.4375, false),
                    new Suspension.Contact(0.0, 2.0, 0.4375, false)
                },
                4.1,
                0.55,
                0.16,
                0.009,
                0.035,
                2.6F,
                30.0
            ),
            new double[]{-37.1, -19.2, -2.3, 11.2, 24.2, 36.9},
            -1.0,
            1.625,
            0.9375,
            2.0625,
            4.375,
            40.0F,
            60.0F,
            new Vec3(-0.8125, 1.15, 1.3125),
            new Vec3(-0.8125, 2.2875, -0.5),
            new Vec3[]{new Vec3(-1.3125, 1.4, 2.9), new Vec3(1.3125, 1.4, 2.9)},
            new Vec3[]{new Vec3(-0.9375, 1.0, -3.40625), new Vec3(0.9375, 1.0, -3.40625)},
            new Vec3(1.60625, 1.375, 1.09375),
            40,
            5.0F,
            100.0,
            2400.0,
            0.005,
            0.0012,
            110,
            160.0F
        ),
        M109(
            "m109",
            new TrackedVehicle.Chassis(
                3.2875,
                3.0375,
                1.6875,
                1.6875F,
                5,
                1.3875,
                wheels(-33.6, -22.4, -11.2, 0.0, 11.2, 22.4, 33.6),
                new Suspension.Contact[]{
                    new Suspension.Contact(-1.3875, 2.90625, 0.29375, false),
                    new Suspension.Contact(1.3875, 2.90625, 0.29375, false),
                    new Suspension.Contact(-1.3875, -2.75, 0.3125, false),
                    new Suspension.Contact(1.3875, -2.75, 0.3125, false),
                    new Suspension.Contact(0.0, -1.6, 0.4375, false),
                    new Suspension.Contact(0.0, 0.0, 0.4375, false),
                    new Suspension.Contact(0.0, 1.6, 0.4375, false)
                },
                4.35,
                0.52,
                0.16,
                0.009,
                0.035,
                2.6F,
                30.0
            ),
            new double[]{-33.6, -22.4, -11.2, 0.0, 11.2, 22.4, 33.6},
            -1.0,
            1.6875,
            1.4375,
            2.125,
            5.6875,
            45.0F,
            75.0F,
            new Vec3(-1.0, 1.2125, 1.5625),
            new Vec3(0.875, 2.4, -0.4375),
            new Vec3[]{new Vec3(-1.421875, 1.125, 3.375), new Vec3(1.421875, 1.125, 3.375)},
            new Vec3[]{new Vec3(-1.5625, 1.41875, -2.84375), new Vec3(1.5625, 1.41875, -2.84375)},
            new Vec3(1.58125, 1.74375, 0.60625),
            36,
            5.5F,
            100.0,
            2800.0,
            0.0045,
            0.0011,
            90,
            150.0F
        ),
        PZH2000(
            "pzh2000",
            new TrackedVehicle.Chassis(
                3.9125,
                3.8125,
                1.78125,
                1.875F,
                6,
                1.475,
                wheels(-43.0, -30.45, -17.8, -4.85, 11.1, 24.0, 37.0),
                new Suspension.Contact[]{
                    new Suspension.Contact(-1.475, 3.49375, 0.475, false),
                    new Suspension.Contact(1.475, 3.49375, 0.475, false),
                    new Suspension.Contact(-1.475, -3.125, 0.51875, false),
                    new Suspension.Contact(1.475, -3.125, 0.51875, false),
                    new Suspension.Contact(0.0, -2.0, 0.375, false),
                    new Suspension.Contact(0.0, 0.0, 0.375, false),
                    new Suspension.Contact(0.0, 2.0, 0.375, false)
                },
                5.1875,
                0.6,
                0.18,
                0.01,
                0.035,
                2.6F,
                30.0
            ),
            new double[]{-43.0, -30.45, -17.8, -4.85, 11.1, 24.0, 37.0},
            -1.875,
            1.875,
            1.75,
            2.5625,
            7.75,
            45.0F,
            65.0F,
            new Vec3(0.9375, 1.59375, 1.6875),
            new Vec3(0.4375, 2.76875, -0.625),
            new Vec3[]{new Vec3(-1.34375, 1.55625, 3.525), new Vec3(1.34375, 1.55625, 3.525)},
            new Vec3[]{new Vec3(-1.5, 1.6875, -3.84375), new Vec3(1.5, 1.6875, -3.84375)},
            new Vec3(-1.75625, 1.5625, 0.9375),
            54,
            5.5F,
            100.0,
            3600.0,
            0.0035,
            9.0E-4,
            50,
            180.0F
        );

        public final String model;
        public final TrackedVehicle.Chassis chassis;
        public final double[] wheelZ;
        public final double ringForward;
        public final double ringUp;
        public final double trunnionAhead;
        public final double trunnionUp;
        public final double muzzle;
        public final float stowElevation;
        public final float maxElevation;
        public final Vec3 driver;
        public final Vec3 commander;
        public final Vec3[] headlamps;
        public final Vec3[] taillamps;
        public final Vec3 exhaust;
        public final int capacity;
        public final float shellPower;
        public final double minRange;
        public final double maxRange;
        public final double rangeError;
        public final double deflectionError;
        public final int shotGap;
        public final float maxHealth;
        public final float reportPitch;

        private Gun(
            String model,
            TrackedVehicle.Chassis chassis,
            double[] wheelZ,
            double ringForward,
            double ringUp,
            double trunnionAhead,
            double trunnionUp,
            double muzzle,
            float stowElevation,
            float maxElevation,
            Vec3 driver,
            Vec3 commander,
            Vec3[] headlamps,
            Vec3[] taillamps,
            Vec3 exhaust,
            int capacity,
            float shellPower,
            double minRange,
            double maxRange,
            double rangeError,
            double deflectionError,
            int shotGap,
            float maxHealth
        ) {
            this.model = model;
            this.chassis = chassis;
            this.wheelZ = wheelZ;
            this.ringForward = ringForward;
            this.ringUp = ringUp;
            this.trunnionAhead = trunnionAhead;
            this.trunnionUp = trunnionUp;
            this.muzzle = muzzle;
            this.stowElevation = stowElevation;
            this.maxElevation = maxElevation;
            this.driver = driver;
            this.commander = commander;
            this.headlamps = headlamps;
            this.taillamps = taillamps;
            this.exhaust = exhaust;
            this.capacity = capacity;
            this.shellPower = shellPower;
            this.minRange = minRange;
            this.maxRange = maxRange;
            this.rangeError = rangeError;
            this.deflectionError = deflectionError;
            this.shotGap = shotGap;
            this.maxHealth = maxHealth;
            this.reportPitch = this.model.equals("akatsiya") ? 1.0F : 0.93F;
        }

        private static double[] wheels(double... z) {
            return Arrays.stream(z).map(v -> -v / 16.0).toArray();
        }

        public Item item() {
            return switch (this) {
                case AKATSIYA -> (VehicleItem)ModItems.AKATSIYA.get();
                case M109 -> (VehicleItem)ModItems.M109.get();
                case PZH2000 -> (VehicleItem)ModItems.PZH2000.get();
            };
        }

        public Item shell() {
            return switch (this) {
                case AKATSIYA -> (ShellItem)ModItems.SHELL_152.get();
                case M109, PZH2000 -> (ShellItem)ModItems.SHELL_155.get();
            };
        }

        public EntityType<ShellEntity> shellType() {
            return switch (this) {
                case AKATSIYA -> (EntityType)ModEntities.SHELL_152.get();
                case M109, PZH2000 -> (EntityType)ModEntities.SHELL_155.get();
            };
        }
    }

    public static enum Stance {
        STOWED,
        DEPLOYING,
        DEPLOYED,
        STOWING;
    }
}
