package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.item.HimarsPodItem;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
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
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;

public class HimarsEntity extends ArmyTruckEntity implements Artillery {
    private static final HimarsEntity.Pod HIMARS_POD = new HimarsEntity.Pod(
        23.0, -37.5, 19.5, 28.0, 59.2, new double[]{6.0, 0.0, -6.0, 6.0, 0.0, -6.0}, new double[]{10.0, 10.0, 10.0, 4.0, 4.0, 4.0}, 45.0F
    );
    private static final HimarsEntity.Pod ATACMS_POD = new HimarsEntity.Pod(23.0, -37.5, 19.5, 28.0, 59.2, new double[]{0.0}, new double[]{7.0}, 45.0F);
    private static final double ATACMS_MIN = 2000.0;
    private static final double ATACMS_MAX = 40000.0;
    private static final double ATACMS_CEP = 8.0;
    private static final float SLEW = 1.5F;
    private static final float LAID = 0.5F;
    private static final int STAY_UP = 160;
    private static final int FIRST_WAIT = 30;
    private static final int LOAD_TICKS = 160;
    public static final byte EVENT_FIRE = 100;
    public static final byte EVENT_LOAD = 120;
    private static final EntityDataAccessor<Byte> DATA_STANCE = SynchedEntityData.defineId(HimarsEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_STANCE_AT = SynchedEntityData.defineId(HimarsEntity.class, EntityDataSerializers.INT);
    private static final int LONG_AGO = -1073741824;
    private static final int MOST_LEAD = 100000;
    private static final EntityDataAccessor<Float> DATA_LAUNCHER = SynchedEntityData.defineId(HimarsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TUBES = SynchedEntityData.defineId(HimarsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_AMMO = SynchedEntityData.defineId(HimarsEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_LOADING = SynchedEntityData.defineId(HimarsEntity.class, EntityDataSerializers.BOOLEAN);
    protected final HimarsEntity.Pod pod;
    private final Vec3[] mission;
    private final Vec3[] leaving;
    private final int[] leaveAt;
    private int stanceTicks;
    private int gap;
    private int stayUp;
    private int loadLeft;
    private long heldLand = Long.MIN_VALUE;
    private long heldTarget = Long.MIN_VALUE;
    private HimarsEntity.Ammo incoming = HimarsEntity.Ammo.NONE;
    @Nullable
    private Player orderedBy;
    private int area;
    private final Artillery.Ranging ranging = new Artillery.Ranging();
    private final int[] firedAt;
    private final boolean[] rocketSeen;
    private static final int AWAIT_ROCKET = 10;
    private static final double ROCKET_NEAR = 6.0;
    private int loadedAt = -100;
    private final boolean[] restart;
    public float launcherO;
    public float launcher;
    private static final double CEP = 5.0;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-0.46875, 1.15625, 4.25), new Vec3(0.46875, 1.15625, 4.25)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-0.875, 1.09375, -4.0), new Vec3(0.875, 1.09375, -4.0)};

    public HimarsEntity(EntityType<? extends HimarsEntity> type, Level level) {
        this(type, level, ArmyTruckEntity.Kind.HIMARS, HIMARS_POD);
    }

    public static HimarsEntity atacmsCarrier(EntityType<? extends HimarsEntity> type, Level level) {
        return new HimarsEntity(type, level, ArmyTruckEntity.Kind.HIMARS_ATACMS, HIMARS_POD);
    }

    protected HimarsEntity(EntityType<? extends HimarsEntity> type, Level level, ArmyTruckEntity.Kind kind, HimarsEntity.Pod pod) {
        super(type, level, kind);
        this.pod = pod;
        int n = pod.tubes();
        this.mission = new Vec3[n];
        this.leaving = new Vec3[n];
        this.leaveAt = new int[n];
        this.firedAt = new int[n];
        Arrays.fill(this.firedAt, -100);
        this.rocketSeen = new boolean[n];
        this.restart = new boolean[n + 1];
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STANCE, (byte)HimarsEntity.Stance.STOWED.ordinal());
        builder.define(DATA_STANCE_AT, -1073741824);
        builder.define(DATA_LAUNCHER, 0.0F);
        builder.define(DATA_TUBES, 0);
        builder.define(DATA_AMMO, (byte)HimarsEntity.Ammo.NONE.ordinal());
        builder.define(DATA_LOADING, false);
    }

    @Nullable
    public Item podItem(HimarsEntity.Ammo ammo) {
        return switch (ammo) {
            case NONE, ISKANDER, NEPTUNE -> null;
            case HE -> (HimarsPodItem)ModItems.HIMARS_POD_HE.get();
            case CLUSTER -> (HimarsPodItem)ModItems.HIMARS_POD_CLUSTER.get();
            case ATACMS -> (HimarsPodItem)ModItems.HIMARS_POD_ATACMS.get();
        };
    }

    protected EntityType<HimarsRocketEntity> rocketType() {
        return (EntityType<HimarsRocketEntity>)ModEntities.HIMARS_ROCKET.get();
    }

    public boolean atacmsCarrier() {
        return this.kind == ArmyTruckEntity.Kind.HIMARS_ATACMS;
    }

    public boolean atacms() {
        return this.atacmsCarrier() || this.ammo() == HimarsEntity.Ammo.ATACMS;
    }

    protected boolean takes(HimarsEntity.Ammo ammo) {
        return ammo == HimarsEntity.Ammo.ATACMS == this.atacmsCarrier();
    }

    protected HimarsEntity.Pod layout() {
        return this.atacms() ? ATACMS_POD : this.pod;
    }

    protected int deployTicks() {
        return 52;
    }

    protected boolean traverses() {
        return true;
    }

    protected float cookOff(int left) {
        return this.atacms() ? 10.0F : Math.min(12, 3 + left);
    }

    protected double launchPush() {
        return this.atacms() ? 0.09 : 0.07;
    }

    protected int salvoGap() {
        return 90 + this.random.nextInt(40);
    }

    protected double exit() {
        return -2.0;
    }

    @Override
    public double minRange() {
        return this.atacms() ? 2000.0 : 150.0;
    }

    @Override
    public double maxRange() {
        return this.atacms() ? 40000.0 : 3000.0;
    }

    @Override
    public double[] spread(double far) {
        return this.atacms() ? new double[]{18.0, 18.0} : new double[]{12.0, 12.0};
    }

    protected boolean guided() {
        return true;
    }

    protected Vec3 fall(Vec3 target) {
        double sigma = (this.atacms() ? 8.0 : 5.0) / 1.1774;
        return target.add(Mth.clamp(this.random.nextGaussian(), -3.0, 3.0) * sigma, 0.0, Mth.clamp(this.random.nextGaussian(), -3.0, 3.0) * sigma);
    }

    @Override
    public boolean loading() {
        return (Boolean)this.entityData.get(DATA_LOADING);
    }

    public HimarsEntity.Stance stance() {
        return HimarsEntity.Stance.values()[Mth.clamp((Byte)this.entityData.get(DATA_STANCE), 0, HimarsEntity.Stance.values().length - 1)];
    }

    private void setStance(HimarsEntity.Stance stance) {
        this.entityData.set(DATA_STANCE, (byte)stance.ordinal());
        this.entityData.set(DATA_STANCE_AT, this.level() == null ? -1073741824 : (int)this.level().getGameTime());
        this.stanceTicks = 0;
    }

    private double stanceLead() {
        int at = (Integer)this.entityData.get(DATA_STANCE_AT);
        double lead = at == -1073741824 ? 100000.0 : Mth.clamp(this.level().getGameTime() - at, 0L, 100000L);
        return this.stance() == HimarsEntity.Stance.DEPLOYED ? lead + this.deployTicks() : lead;
    }

    public float launcherYaw() {
        return (Float)this.entityData.get(DATA_LAUNCHER);
    }

    public HimarsEntity.Ammo ammo() {
        return HimarsEntity.Ammo.values()[Mth.clamp((Byte)this.entityData.get(DATA_AMMO), 0, HimarsEntity.Ammo.values().length - 1)];
    }

    public int tubes() {
        return this.pod.tubes();
    }

    @Override
    public boolean loaded(int tube) {
        return ((Integer)this.entityData.get(DATA_TUBES) >> tube & 1) != 0;
    }

    public int rockets() {
        return Integer.bitCount((Integer)this.entityData.get(DATA_TUBES) & this.full());
    }

    private int full() {
        return (1 << this.layout().tubes()) - 1;
    }

    @Override
    public String panelName() {
        return this.kind.model;
    }

    @Override
    public byte siteKind() {
        return (byte)(this.atacmsCarrier() ? 22 : 12);
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide && !this.isWreck()) {
            Artillery.LOADED.add(this);
        }
    }

    private void holdLand() {
        if (this.heldLand == Long.MIN_VALUE && this.level() instanceof ServerLevel server) {
            this.heldLand = this.chunkPosition().toLong();
            MunitionChunkLoader.holdAround(server, this.getUUID(), this.heldLand);
        }
    }

    private void holdTarget(BlockPos target) {
        long chunk = ChunkPos.asLong(target);
        if (chunk != this.heldTarget && this.level() instanceof ServerLevel server) {
            this.letGoOfTarget();
            this.heldTarget = chunk;
            MunitionChunkLoader.hold(server, this.getUUID(), this.heldTarget, false);
        }
    }

    private void letGoOfTarget() {
        if (this.heldTarget != Long.MIN_VALUE && this.level() instanceof ServerLevel server) {
            MunitionChunkLoader.letGo(server, this.getUUID(), this.heldTarget, false);
        }

        this.heldTarget = Long.MIN_VALUE;
    }

    private void letGoOfLand() {
        this.letGoOfTarget();
        if (this.heldLand != Long.MIN_VALUE && this.level() instanceof ServerLevel server) {
            MunitionChunkLoader.letGoAround(server, this.getUUID(), this.heldLand);
        }

        this.heldLand = Long.MIN_VALUE;
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        this.letGoOfLand();
        if (!this.level().isClientSide) {
            Artillery.LOADED.remove(this);
        }

        if (this.getRemovalReason() != null && this.getRemovalReason().shouldDestroy() && this.level() instanceof ServerLevel server) {
            AirDefenceSites.get(server.getServer()).remove(this.getUUID());
        }
    }

    @Override
    public double flightSeconds(double far) {
        return this.atacms()
            ? HimarsRocketEntity.flightSeconds(this.level(), (EntityType<HimarsRocketEntity>)ModEntities.ATACMS.get(), far, ATACMS_POD.elevation())
            : far * 1.45 / 300.0 + 1.0;
    }

    @Override
    public int rounds() {
        return this.rockets();
    }

    @Override
    public int capacity() {
        return this.layout().tubes();
    }

    @Override
    public int slotColumns() {
        return (int)Arrays.stream(this.layout().tubeRight()).distinct().count();
    }

    @Override
    public int maxSalvo() {
        return this.layout().tubes();
    }

    @Nullable
    @Override
    public String ammoKey() {
        return this.ammo() == HimarsEntity.Ammo.NONE ? null : this.ammo().key();
    }

    @Override
    public String stanceKey() {
        return "launcher." + this.stance().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean stowed() {
        return this.stance() == HimarsEntity.Stance.STOWED;
    }

    @Override
    public boolean netBack() {
        return this.stance() != HimarsEntity.Stance.STOWED || this.loading();
    }

    @Override
    protected boolean canDrive() {
        return this.stance() == HimarsEntity.Stance.STOWED && !this.loading() && super.canDrive();
    }

    @Override
    protected Component whyNotDriving() {
        return (Component)(this.stance() != HimarsEntity.Stance.STOWED
            ? Component.translatable("message.irondrone.artillery.deployed")
            : (this.loading() ? Component.translatable("message.irondrone.himars.loading") : super.whyNotDriving()));
    }

    public Vec3 mouth(int tube, float yaw) {
        HimarsEntity.Pod pod = this.layout();
        tube = Math.min(tube, pod.tubes() - 1);
        double e = pod.elevation() * (float) (Math.PI / 180.0);
        double u = pod.tubeUp()[tube];
        double ahead = pod.mouth() * Math.cos(e) - u * Math.sin(e);
        double up = pod.mouth() * Math.sin(e) + u * Math.cos(e);
        double r = pod.tubeRight()[tube];
        double f = -pod.hingeBack() + ahead;
        double a = yaw * (float) (Math.PI / 180.0);
        double right = r * Math.cos(a) + f * Math.sin(a);
        double forward = -r * Math.sin(a) + f * Math.cos(a);
        return this.onHullPoint(right / 16.0, (pod.hingeUp() + up) / 16.0, (pod.pivotForward() + forward) / 16.0);
    }

    public Vec3 tubeDirection(float yaw) {
        double e = this.pod.elevation() * (float) (Math.PI / 180.0);
        double a = yaw * (float) (Math.PI / 180.0);
        Vec3 d = this.onHullPoint(Math.cos(e) * Math.sin(a), Math.sin(e), Math.cos(e) * Math.cos(a)).subtract(this.onHullPoint(0.0, 0.0, 0.0));
        return d.normalize();
    }

    private float bearingTo(Vec3 target) {
        Vec3 pivot = this.onHullPoint(0.0, this.pod.pivotUp() / 16.0, this.pod.pivotForward() / 16.0);
        float bearing = (float)(Mth.atan2(-(target.x - pivot.x), target.z - pivot.z) * 180.0F / (float)Math.PI);
        return Mth.wrapDegrees(bearing - this.getYRot());
    }

    @Override
    public boolean order(Player player, @Nullable BlockPos target, int count, int area) {
        Arrays.fill(this.mission, null);
        if (target == null) {
            this.stayUp = 0;
            return false;
        } else if (this.overturned()) {
            player.displayClientMessage(Component.translatable("message.irondrone.artillery.overturned").withStyle(ChatFormatting.RED), true);
            return false;
        } else {
            double far = Math.hypot(target.getX() + 0.5 - this.getX(), target.getZ() + 0.5 - this.getZ());
            if (!(far < this.minRange()) && !(far > this.maxRange())) {
                int laid = 0;
                Vec3 aim = new Vec3(target.getX() + 0.5, Double.NaN, target.getZ() + 0.5);

                for (int tube = 0; tube < this.pod.tubes() && laid < count; tube++) {
                    if (this.loaded(tube)) {
                        this.mission[tube] = aim;
                        laid++;
                    }
                }

                if (laid == 0) {
                    return false;
                } else {
                    this.area = Mth.clamp(area, 0, 300);
                    if (this.area == 0) {
                        this.ranging.aimAt(aim, this.random);
                    }

                    this.orderedBy = player;
                    this.holdLand();
                    this.holdTarget(target);
                    player.displayClientMessage(
                        Math.abs(this.speed()) > 0.02 && this.stance() == HimarsEntity.Stance.STOWED
                            ? Component.translatable("message.irondrone.artillery.stopping")
                            : Component.translatable("message.irondrone.artillery.ordered", new Object[]{laid}),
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

    private boolean firing() {
        for (Vec3 t : this.mission) {
            if (t != null) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void tick() {
        super.tick();
        this.stanceTicks++;
        if (this.level().isClientSide) {
            this.launcherO = this.launcher;
            this.launcher = this.launcher + Mth.wrapDegrees(this.launcherYaw() - this.launcher) * 0.5F;
        } else if (!this.isWreck()) {
            if (this.loadLeft > 0 && --this.loadLeft == 0) {
                this.load(this.incoming);
            }

            if (this.overturned()) {
                Arrays.fill(this.mission, null);
            }

            for (int tube = 0; tube < this.pod.tubes(); tube++) {
                if (this.leaving[tube] != null && this.tickCount >= this.leaveAt[tube]) {
                    this.launchRocket(tube, this.leaving[tube]);
                    this.leaving[tube] = null;
                }
            }

            boolean wanted = this.firing();
            if (!wanted && this.stance() == HimarsEntity.Stance.STOWED && this.stanceTicks > 20) {
                this.letGoOfLand();
            }

            switch (this.stance()) {
                case STOWED:
                    if (wanted && Math.abs(this.speed()) < 0.02) {
                        this.setStance(HimarsEntity.Stance.DEPLOYING);
                        this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.5F, 0.6F);
                    }
                    break;
                case DEPLOYING:
                    if (this.stanceTicks >= this.deployTicks()) {
                        this.setStance(HimarsEntity.Stance.DEPLOYED);
                        this.gap = 30;
                    }
                    break;
                case DEPLOYED:
                    if (wanted) {
                        this.stayUp = 160;
                        this.lay();
                    } else if (this.stayUp > 0) {
                        this.stayUp--;
                    } else if (this.slew(0.0F)) {
                        this.setStance(HimarsEntity.Stance.STOWING);
                        this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.NEUTRAL, 1.5F, 0.6F);
                    }
                    break;
                case STOWING:
                    if (this.stanceTicks >= this.deployTicks()) {
                        this.setStance(HimarsEntity.Stance.STOWED);
                        this.entityData.set(DATA_LAUNCHER, 0.0F);
                    }
            }
        }
    }

    private void lay() {
        if (this.gap > 0) {
            this.gap--;
        }

        int tube = -1;

        for (int i = 0; i < this.pod.tubes(); i++) {
            if (this.mission[i] != null && this.loaded(i)) {
                tube = i;
                break;
            }

            if (this.mission[i] != null) {
                this.mission[i] = null;
            }
        }

        if (tube >= 0) {
            boolean laid = !this.traverses() || this.slew(this.bearingTo(this.mission[tube]));
            if (!laid && this.gap < 30) {
                this.gap = 30;
            }

            if (laid && this.gap == 0) {
                this.fire(tube, this.mission[tube]);
                this.mission[tube] = null;
                this.gap = this.salvoGap();
            }
        }
    }

    private boolean slew(float want) {
        float now = this.launcherYaw();
        float d = Mth.wrapDegrees(want - now);
        this.entityData.set(DATA_LAUNCHER, Mth.wrapDegrees(now + Mth.clamp(d, -1.5F, 1.5F)));
        return Math.abs(d) <= 0.5F;
    }

    private void fire(int tube, Vec3 target) {
        this.entityData.set(DATA_TUBES, (Integer)this.entityData.get(DATA_TUBES) & ~(1 << tube));
        this.level().broadcastEntityEvent(this, (byte)(100 + tube));
        this.leaving[tube] = this.fall(
            this.area > 0 ? Artillery.inArea(this.random, target, this.area) : (this.guided() ? target : this.ranging.next(target, this.random))
        );
        this.leaveAt[tube] = this.tickCount;
        Vec3 m = this.mouth(tube, this.launcherYaw());
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, m.x, m.y, m.z, 3200.0, DistantSoundPayload.himarsLaunch(m.x, m.y, m.z), new CustomPacketPayload[0]
        );
    }

    @Nullable
    protected UUID orderer() {
        return this.orderedBy != null ? this.orderedBy.getUUID() : this.owner();
    }

    protected void launchRocket(int tube, Vec3 target) {
        Vec3 dir = this.tubeDirection(this.launcherYaw());
        Vec3 from = this.mouth(tube, this.launcherYaw()).add(dir.scale(this.exit()));
        int x = Mth.floor(target.x);
        int z = Mth.floor(target.z);
        double ground = MunitionChunkLoader.loaded(this.level(), BlockPos.containing(target.x, 0.0, target.z))
            ? this.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z)
            : from.y;
        HimarsRocketEntity.launch(
            (ServerLevel)this.level(),
            this.atacms() ? (EntityType)ModEntities.ATACMS.get() : this.rocketType(),
            from,
            dir,
            new Vec3(target.x, ground, target.z),
            this.ammo(),
            this.orderedBy != null ? this.orderedBy.getUUID() : this.owner(),
            this.finYaw()
        );
    }

    public final boolean loads(HimarsEntity.Ammo ammo) {
        return this.podItem(ammo) != null && this.takes(ammo);
    }

    public void loadPod(Player player, ItemStack stack) {
        if (!this.isWreck() && stack.getItem() instanceof HimarsPodItem load) {
            Component no = load != this.podItem(load.ammo) || !this.takes(load.ammo)
                ? Component.translatable("message.irondrone.himars.wrong_rockets")
                : (
                    this.loading()
                        ? Component.translatable("message.irondrone.himars.loading")
                        : (
                            this.rockets() > 0
                                ? Component.translatable("message.irondrone.himars.still_loaded", new Object[]{this.rockets()})
                                : (this.stance() != HimarsEntity.Stance.STOWED ? Component.translatable("message.irondrone.artillery.deployed") : null)
                        )
                );
            if (no != null) {
                player.displayClientMessage(no.copy().withStyle(ChatFormatting.RED), true);
            } else {
                this.startLoading(load.ammo);
                stack.consume(1, player);
                player.displayClientMessage(Component.translatable("message.irondrone.himars.loaded", new Object[]{load.getDescription()}), true);
            }
        }
    }

    public void startLoading(HimarsEntity.Ammo ammo) {
        this.incoming = ammo;
        this.loadLeft = 160;
        this.entityData.set(DATA_LOADING, true);
        this.entityData.set(DATA_AMMO, (byte)HimarsEntity.Ammo.NONE.ordinal());
    }

    public void load(HimarsEntity.Ammo ammo) {
        this.loadLeft = 0;
        this.entityData.set(DATA_LOADING, false);
        this.entityData.set(DATA_AMMO, (byte)ammo.ordinal());
        this.entityData.set(DATA_TUBES, this.full());
        this.level().broadcastEntityEvent(this, (byte)120);
    }

    @Override
    public void packUp() {
        Item load = this.podItem(this.loading() ? this.incoming : this.ammo());
        if (load != null && (this.loading() || this.rockets() == this.capacity())) {
            this.spawnAtLocation(new ItemStack(load));
        }

        super.packUp();
    }

    @Override
    protected void knockOut() {
        int left = this.rockets();
        Arrays.fill(this.mission, null);
        Artillery.LOADED.remove(this);
        AirDefenceSites.get(((ServerLevel)this.level()).getServer()).remove(this.getUUID());
        super.knockOut();
        if (left > 0) {
            Vec3 c = this.onHullPoint(0.0, 2.2, (this.pod.pivotForward() - this.pod.hingeBack() + this.pod.mouth() / 2.0) / 16.0);
            float power = this.cookOff(left);
            this.level()
                .explode(
                    this,
                    null,
                    new WarheadBlast(1.0F),
                    c.x,
                    c.y,
                    c.z,
                    power,
                    false,
                    ExplosionInteraction.TNT,
                    (ParticleOptions)ModParticles.FLASH.get(),
                    (ParticleOptions)ModParticles.FLASH.get(),
                    ModSounds.SILENT
                );
            PacketDistributor.sendToPlayersNear(
                (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.blast(c.x, c.y, c.z, power, true), new CustomPacketPayload[0]
            );
            this.entityData.set(DATA_TUBES, 0);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= 100 && id < 100 + this.pod.tubes()) {
            int tube = id - 100;
            this.firedAt[tube] = this.tickCount;
            this.rocketSeen[tube] = false;
            this.restart[tube] = true;
            Vec3 m = this.mouth(tube, this.launcherYaw());
            ClientHooks.himarsLaunch(this.level(), m, this.tubeDirection(this.launcherYaw()), this.pod.mouth() / 16.0, this.position());
            this.rock(m, this.tubeDirection(this.launcherYaw()), this.launchPush());
        } else if (id == 120) {
            this.loadedAt = this.tickCount;
            this.restart[this.pod.tubes()] = true;
        } else {
            super.handleEntityEvent(id);
        }
    }

    public boolean leavingTube(int tube) {
        return this.tickCount - this.firedAt[tube] < 13;
    }

    public boolean awaitingRocket(int tube) {
        if (this.tickCount - this.firedAt[tube] < 10 && !this.rocketSeen[tube]) {
            Vec3 m = this.mouth(tube, this.launcherYaw());
            this.rocketSeen[tube] = !this.level().getEntitiesOfClass(HimarsRocketEntity.class, new AABB(m, m).inflate(6.0), r -> r.tickCount < 20).isEmpty();
            return !this.rocketSeen[tube];
        } else {
            return false;
        }
    }

    protected float finYaw() {
        return Float.NaN;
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
        return new Vec3(-1.0625, 2.875, 1.28125);
    }

    @Override
    public Vec3 exhaustDirection() {
        return new Vec3(0.0, 1.0, 0.0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Ammo", (byte)this.ammo().ordinal());
        tag.putInt("Tubes", (Integer)this.entityData.get(DATA_TUBES));
        HimarsEntity.Stance s = this.stance();
        tag.putBoolean("Deployed", s == HimarsEntity.Stance.DEPLOYED || s == HimarsEntity.Stance.DEPLOYING);
        tag.putFloat("Launcher", this.launcherYaw());
        if (this.loading()) {
            tag.putByte("Loading", (byte)this.incoming.ordinal());
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_AMMO, tag.getByte("Ammo"));
        this.entityData.set(DATA_TUBES, tag.getInt("Tubes") & this.full());
        boolean up = tag.getBoolean("Deployed");
        this.setStance(up ? HimarsEntity.Stance.DEPLOYED : HimarsEntity.Stance.STOWED);
        this.entityData.set(DATA_STANCE_AT, -1073741824);
        this.entityData.set(DATA_LAUNCHER, up ? tag.getFloat("Launcher") : 0.0F);
        if (tag.contains("Loading")) {
            this.entityData.set(DATA_AMMO, tag.getByte("Loading"));
            this.entityData.set(DATA_TUBES, this.full());
        }
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        RawAnimation deploy = RawAnimation.begin().thenPlayAndHold(this.anim("deploy"));
        RawAnimation stow = RawAnimation.begin().thenPlayAndHold(this.anim("stow"));
        controllers.add(new StanceController<>(this, "launcher", HimarsEntity::stanceLead, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stance()) {
                    case STOWED -> PlayState.STOP;
                    case DEPLOYING, DEPLOYED -> state.setAndContinue(deploy);
                    case STOWING -> state.setAndContinue(stow);
                };
            }
        }));

        for (int tube = 0; tube < this.pod.tubes(); tube++) {
            int t = tube;
            RawAnimation fire = RawAnimation.begin().thenPlayAndHold(this.anim("fire_" + t));
            controllers.add(new AnimationController(this, "tube_" + t, 0, state -> {
                if (!this.isWreck() && this.leavingTube(t)) {
                    if (this.restart[t]) {
                        this.restart[t] = false;
                        state.getController().forceAnimationReset();
                    }

                    return state.setAndContinue(fire);
                } else {
                    return PlayState.STOP;
                }
            }));
        }

        RawAnimation reload = RawAnimation.begin().thenPlayAndHold(this.anim("reload"));
        controllers.add(new AnimationController(this, "reload", 0, state -> {
            if (!this.isWreck() && this.tickCount - this.loadedAt < 17) {
                if (this.restart[this.pod.tubes()]) {
                    this.restart[this.pod.tubes()] = false;
                    state.getController().forceAnimationReset();
                }

                return state.setAndContinue(reload);
            } else {
                return PlayState.STOP;
            }
        }));
    }

    public static enum Ammo {
        NONE,
        HE,
        CLUSTER,
        ATACMS,
        ISKANDER,
        NEPTUNE;

        public String key() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    protected record Pod(
        double pivotUp, double pivotForward, double hingeBack, double hingeUp, double mouth, double[] tubeRight, double[] tubeUp, float elevation
    ) {
        public int tubes() {
            return this.tubeRight.length;
        }
    }

    public static enum Stance {
        STOWED,
        DEPLOYING,
        DEPLOYED,
        STOWING;
    }
}
