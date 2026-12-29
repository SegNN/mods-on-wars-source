package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.KillLog;
import com.irondrone.mission.Squads;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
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

public class Su24mEntity extends Entity implements GeoEntity, Packable, Banked, Markable, Stores.Carrier {
    public static final double CENTER_Y = 2.4375;
    public static final double EXHAUST_BACK = 10.78125;
    public static final double EXHAUST_SIDE = 0.6;
    private static final Vec3[] EYES = new Vec3[]{new Vec3(-0.303125, 3.46875, 5.1375), new Vec3(0.303125, 3.46875, 5.1375)};
    public static final double GLOVE_UNDER = 2.65;
    public static final double PYLON_DROP = 0.375;
    public static final double MISSILE_BACK = 0.365625;
    public static final Vec3[] PYLONS = new Vec3[]{new Vec3(2.375, 1.9093749999999998, -2.0625), new Vec3(-2.375, 1.9093749999999998, -2.0625)};
    public static final int MAX_MISSILES = 2;
    public static final int FLARES = 48;
    private static final int FLARE_PAIRS = 3;
    private static final int FLARE_GAP = 4;
    private static final int FLARE_REST = 10;
    public static final int CHAFF = 48;
    private static final int CHAFF_GAP = 8;
    public static final Set<Su24mEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    public static final double V_MIL = 3.1;
    public static final double V_AB = 3.9;
    public static final float AFTERBURNER = 0.9F;
    public static final double V_STALL = 1.4;
    public static final double V_ROTATE = 1.7;
    public static final double V_LAND = 2.4;
    private static final double ROLL_PUSH = 0.027;
    private static final double ROLL_FRICTION = 0.004;
    private static final float PUSH_FADE = 0.02F;
    private static final float ROTATE_RATE = 2.0F;
    private static final double ROLLING = 0.006;
    private static final double BRAKES = 0.03;
    public static final double REVERSE_SPEED = 0.12;
    private static final double REVERSE_PUSH = 0.004;
    private static final double REVERSE_STOP = 0.008;
    private static final float THROTTLE_RATE = 0.015F;
    private static final float MAX_BANK = 72.0F;
    private static final float ROLL_RATE = 6.0F;
    private static final float PITCH_RATE = 2.5F;
    private static final float MAX_TURN = 3.2F;
    private static final float WHEEL_LOCK = 40.0F;
    private static final float WHEEL_LOCK_FAST = 6.0F;
    private static final float WHEEL_RATE = 3.0F;
    private static final double TAXI_SPEED = 0.3;
    private static final double RUN_SPEED = 1.5;
    private static final double TURN_GRIP = 0.008575;
    private static final double SKID_GRIP = 0.01715;
    private static final float LEAN = 8.0F;
    private static final float LEAN_MOST = 3.0F;
    private static final float BRAKE_DIP = 1.5F;
    private static final double TOUCHDOWN_SINK = 0.4;
    private static final double TOUCHDOWN_SOFT = 0.12;
    private static final float TOUCHDOWN_BANK = 20.0F;
    private static final float TOUCHDOWN_NOSE_UP = 18.0F;
    private static final float TOUCHDOWN_NOSE_DOWN = 8.0F;
    private static final double CRASH_SPEED = 1.2;
    private static final float MAX_HEALTH = 70.0F;
    public static final int WRECK_TICKS = 3600;
    private static final float CRASH_POWER = 6.0F;
    private static final EntityDataAccessor<Float> DATA_THROTTLE = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_GEAR = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AIRBORNE = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DOOMED = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WRECK = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_FLARES = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CHAFF = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_LOST = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<CompoundTag> DATA_MARKINGS = SynchedEntityData.defineId(Su24mEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private Markings markings = Markings.EMPTY;
    private static final byte EVENT_CRASH = 90;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public double speed;
    public float throttle;
    public float roll;
    private final JetFlight flight;
    private int flownTick = -2;
    private int airTicks;
    private float boost;
    private float wheel;
    private double skid;
    public double load = 1.0;
    public double attack;
    public boolean stalled;
    public boolean gearCommand = true;
    public boolean airborne;
    public boolean crashed;
    public boolean flareKey;
    private int flareBurst;
    private int flareGap;
    private int flareRest;
    public boolean chaffKey;
    private int chaffGap;
    private int unsupported;
    public float rollShown;
    public float rollShownO;
    public float stabPull;
    public float stabPullO;
    public float stabRoll;
    public float stabRollO;
    public float rudder;
    public float rudderO;
    public double seenSpeed;
    @Nullable
    public Object clientSound;
    public double lastHeard = -1.0;
    public boolean wasApproaching;
    public int flybyCooldown;
    @Nullable
    public Object clientFallSound;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYRot;
    private float lerpXRot;
    @Nullable
    private UUID owner;
    @Nullable
    JetAutopilot autopilot;
    @Nullable
    private MunitionChunkLoader chunks;
    private float health;
    private int wreckAge;
    private Vec3 lastPos = Vec3.ZERO;
    private Vec3 velocity = Vec3.ZERO;
    public static final int MOST_PYLONS = 8;
    private static final Su24mEntity.PartBox[] PART_BOXES = new Su24mEntity.PartBox[]{
        new Su24mEntity.PartBox(new Vec3(-8.75, 2.5, -5.062), 0.25F, 0.25F, 0.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-8.5, 2.5, -4.375), 0.75F, 0.25F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-8.438, 2.5, -3.625), 0.625F, 0.25F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.5, 2.562, -4.312), 1.25F, 0.375F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-7.5, 2.562, -3.438), 1.25F, 0.375F, 0.625F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.25, 2.625, -4.312), 1.25F, 0.25F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-6.25, 2.625, -3.25), 1.25F, 0.25F, 1.0F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 2.625, -4.312), 1.25F, 0.5F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 2.562, -3.125), 1.25F, 0.625F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-4.438, 2.812, -2.438), 0.125F, 0.125F, 0.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 2.75, -4.312), 1.25F, 0.25F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 2.75, -3.125), 1.25F, 0.25F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 2.75, -2.312), 1.25F, 0.25F, 0.375F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.562, 2.75, -4.312), 1.125F, 0.25F, 1.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.812, -3.125), 1.25F, 0.375F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.812, -2.125), 1.25F, 0.375F, 0.75F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.688, 2.625, -10.5), 1.125F, 0.25F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(-3.625, 2.625, -9.375), 1.0F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.625, -10.438), 1.25F, 0.25F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.625, -9.375), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-2.5, 2.625, -8.125), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-2.0, 2.625, -7.312), 0.25F, 0.25F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(-2.312, 2.812, -4.0), 0.875F, 0.375F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(-2.312, 2.812, -3.125), 0.875F, 0.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-2.312, 2.812, -1.875), 0.875F, 0.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-2.188, 2.812, -0.625), 0.625F, 0.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.938, 2.812, 0.125), 0.125F, 0.375F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.375, -10.562), 1.25F, 1.25F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.625, -9.375), 1.25F, 2.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.25, -8.125), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.25, -6.875), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.062, 2.375, -5.625), 0.875F, 2.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.5, -4.375), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.5, -3.125), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.5, -1.875), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.5, -0.625), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.5, 0.625), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.062, 2.5, 1.875), 0.875F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.062, 2.5, 3.125), 0.875F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.75, 2.5, 4.375), 0.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.812, 2.438, 5.625), 0.375F, 1.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.812, 2.5, 6.875), 0.375F, 2.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.812, 2.25, 8.125), 0.375F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.688, 2.188, 8.875), 0.125F, 1.125F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.438, -11.688), 0.75F, 3.625F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.0, -10.625), 1.25F, 4.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.688, -9.375), 1.25F, 4.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.125, -8.125), 1.25F, 3.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.688, -6.875), 1.25F, 2.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.625, -5.625), 1.25F, 2.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.5, -4.375), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.5, -3.125), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.5, -1.875), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.5, -0.625), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.5, 0.625), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.625, 1.875), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.562, 3.125), 1.25F, 2.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.562, 4.375), 1.25F, 2.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.688, 5.625), 1.25F, 2.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.562, 6.875), 1.25F, 2.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.188, 8.125), 1.25F, 1.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.188, 9.375), 1.25F, 1.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.188, 10.625), 1.0F, 0.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.188, 11.812), 0.5F, 0.375F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.375, -10.562), 1.25F, 1.25F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.625, -9.375), 1.25F, 2.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.25, -8.125), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.25, -6.875), 1.25F, 2.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.062, 2.375, -5.625), 0.875F, 2.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.5, -4.375), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.5, -3.125), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.5, -1.875), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.438, -0.625), 1.25F, 2.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.438, 0.625), 1.25F, 2.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.062, 2.438, 1.875), 0.875F, 2.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.062, 2.5, 3.125), 0.875F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.75, 2.5, 4.375), 0.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.812, 2.438, 5.625), 0.375F, 1.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.812, 2.5, 6.875), 0.375F, 2.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.812, 2.25, 8.125), 0.375F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.688, 2.188, 8.875), 0.125F, 1.125F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.625, -10.438), 1.25F, 0.25F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.625, -9.375), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.625, -8.125), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(2.0, 2.625, -7.312), 0.25F, 0.25F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(2.312, 2.812, -4.0), 0.875F, 0.375F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(2.312, 2.812, -3.125), 0.875F, 0.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(2.312, 2.812, -1.875), 0.875F, 0.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(2.188, 2.812, -0.625), 0.625F, 0.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.938, 2.812, 0.125), 0.125F, 0.375F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(3.688, 2.625, -10.5), 1.125F, 0.25F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(3.625, 2.625, -9.375), 1.0F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(2.562, 2.75, -4.312), 1.125F, 0.25F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.812, -3.125), 1.25F, 0.375F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 2.812, -2.125), 1.25F, 0.375F, 0.75F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 2.75, -4.312), 1.25F, 0.25F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 2.75, -3.125), 1.25F, 0.25F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 2.75, -2.312), 1.25F, 0.25F, 0.375F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 2.625, -4.312), 1.25F, 0.5F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 2.562, -3.125), 1.25F, 0.625F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(4.438, 2.812, -2.438), 0.125F, 0.125F, 0.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.25, 2.625, -4.312), 1.25F, 0.25F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(6.25, 2.625, -3.25), 1.25F, 0.25F, 1.0F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.5, 2.562, -4.312), 1.25F, 0.375F, 1.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(7.5, 2.562, -3.438), 1.25F, 0.375F, 0.625F, true, 1),
        new Su24mEntity.PartBox(new Vec3(8.75, 2.5, -5.062), 0.25F, 0.25F, 0.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(8.5, 2.5, -4.375), 0.75F, 0.25F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(8.438, 2.5, -3.625), 0.625F, 0.25F, 0.25F, true, 1)
    };
    public static final Su24mEntity.Airframe FRAME = new Su24mEntity.Airframe(
        "su24m",
        2.4375,
        10.78125,
        0.6,
        2.4375,
        EYES,
        new Vec3[]{new Vec3(-0.303125, 2.55625, 5.1375), new Vec3(0.303125, 2.55625, 5.1375)},
        new Vec3[]{PYLONS[0].add(0.0, 0.365625, 0.0), PYLONS[1].add(0.0, 0.365625, 0.0)},
        3.1,
        3.9,
        0.9F,
        1.4,
        1.7,
        2.4,
        2.6875,
        8.5625,
        72.0F,
        6.0F,
        2.5F,
        3.2F,
        70.0F,
        6.0F,
        true,
        true,
        false,
        new String[]{"stab_l", "stab_r"},
        PART_BOXES
    );
    private final JetPart[] parts;
    public static final Vec3 WING_PIVOT = new Vec3(2.04375, 2.8, -2.65625);
    private static final double SWEPT = Math.toRadians(53.0);
    private static final int SWEEP_TICKS = 56;
    private boolean sweptBack;
    private int sweepTicks;
    private static final double V_MAX = 5.9;
    private final ArrayDeque<Su24mEntity.Shot> waiting = new ArrayDeque<>();
    private int releaseRest;
    private static final double G_TICK = 0.0245;
    private static final float PULL_FADE = 0.12F;
    private static final float EVADE_FROM_G = 3.0F;
    private static final float EVADE_FULL_G = 7.0F;
    private static final float EVADE_PULL = 0.6F;
    private static final float EVADE_SPEED = 0.3F;
    private static final float EVADE_MOST = 0.75F;
    private static final float EVADE_MOTOR = 0.6F;
    private final Vec3[] pastVelocity = new Vec3[4];
    private int pastAt;
    private float pull;
    final List<Su24mEntity.Noted> noted = new ArrayList<>();
    private static int notedIds = -2;
    private int heardAt = -1073741824;
    private static final int SILENT = 5;
    public static final double MIN_LAUNCH = 400.0;
    public static final int MIN_SENT_ALTITUDE = 250;
    public static final int MAX_SENT_ALTITUDE = 1000;
    private static final double SEAT_REACH = 2.0;
    private static final double SWEEP_BACK = 2.45;
    private static final double SWEEP_FORWARD = 2.15;
    private boolean gearWasUp;
    private boolean wingsBack;
    private boolean flapsDown;

    public Su24mEntity(EntityType<? extends Su24mEntity> type, Level level) {
        super(type, level);
        Su24mEntity.PartBox[] boxes = this.airframe().boxes();
        this.parts = new JetPart[boxes.length];

        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i] = new JetPart(this, boxes[i]);
        }

        this.health = this.airframe().maxHealth();
        Su24mEntity.Airframe af = this.airframe();
        this.flight = new JetFlight(af.vStall(), af.vMil(), af.vAb(), af.afterburner(), af.rollRate());
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    public Su24mEntity.Airframe airframe() {
        return FRAME;
    }

    protected Item item() {
        return (Item)ModItems.SU24M.get();
    }

    public float chaseScale() {
        return 1.0F;
    }

    public double launchRange() {
        return 5000.0;
    }

    @Nullable
    public Su24mEntity.Cabin cabin() {
        return null;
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
        for (JetPart part : this.parts) {
            part.place();
        }
    }

    private void sweepTick() {
        if (this.airframe().swingWings() && !this.isWreck()) {
            double v = this.level().isClientSide ? this.seenSpeed : this.velocity.length();
            this.sweptBack = this.sweptBack ? v > 2.15 : v > 2.45 && this.flying();
            this.sweepTicks = Mth.clamp(this.sweepTicks + (this.sweptBack ? 1 : -1), 0, 56);
        }
    }

    public double wingSweep() {
        return SWEPT * (1.0 - Math.cos(Math.PI * this.sweepTicks / 56.0)) / 2.0;
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_THROTTLE, 0.0F);
        builder.define(DATA_ROLL, 0.0F);
        builder.define(DATA_GEAR, true);
        builder.define(DATA_AIRBORNE, false);
        builder.define(DATA_DOOMED, false);
        builder.define(DATA_WRECK, false);
        builder.define(DATA_FLARES, 48);
        builder.define(DATA_CHAFF, 48);
        builder.define(DATA_HEALTH, this.airframe().maxHealth());
        builder.define(DATA_LOST, (byte)0);
        builder.define(DATA_MARKINGS, new CompoundTag());
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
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
        return !this.isWreck() && !this.flying();
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    public boolean isWreck() {
        return (Boolean)this.entityData.get(DATA_WRECK);
    }

    public boolean wingLost(int side) {
        return ((Byte)this.entityData.get(DATA_LOST) & (side > 0 ? 1 : 2)) != 0;
    }

    public boolean wreckMirrored() {
        int lost = this.lostWing();
        return lost != 0 ? lost > 0 : (this.getUUID().getLeastSignificantBits() & 1L) != 0L;
    }

    public int lostWing() {
        byte lost = (Byte)this.entityData.get(DATA_LOST);
        return (lost & 1) != 0 ? 1 : ((lost & 2) != 0 ? -1 : 0);
    }

    protected double wingRoot() {
        return 3.0;
    }

    private void wingStrikeTick() {
        if (!this.isWreck() && this.flying()) {
            for (int side = -1; side <= 1; side += 2) {
                if (!this.wingLost(side)) {
                    for (JetPart part : this.parts) {
                        if (part.wing() == side && this.inBlocks(part.getBoundingBox().deflate(0.05))) {
                            this.loseWing(side);
                            break;
                        }
                    }
                }
            }
        }
    }

    public void loseWing(int side) {
        if (!this.wingLost(side) && !this.isWreck()) {
            Vec3 mid = Vec3.ZERO;
            int n = 0;

            for (JetPart part : this.parts) {
                if (part.wing() == side) {
                    mid = mid.add(part.at);
                    n++;
                }
            }

            if (n != 0) {
                mid = mid.scale(1.0 / n);
                double sweep = this.airframe().swingWings() ? this.wingSweep() : 0.0;
                Vec3 swung = mid;
                if (sweep != 0.0) {
                    double a = -side * sweep;
                    double px = side * WING_PIVOT.x;
                    double pz = WING_PIVOT.z;
                    double dx = mid.x - px;
                    double dz = mid.z - pz;
                    swung = new Vec3(px + dx * Math.cos(a) - dz * Math.sin(a), mid.y, pz + dx * Math.sin(a) + dz * Math.cos(a));
                }

                this.entityData.set(DATA_LOST, (byte)((Byte)this.entityData.get(DATA_LOST) | (side > 0 ? 1 : 2)));
                Vec3[] feet = this.airframe().pylons();
                int i = 0;

                for (Entity e : List.copyOf(this.getPassengers())) {
                    if (e instanceof GuidedMunition m) {
                        if (i < feet.length && feet[i].x * side > this.wingRoot()) {
                            m.discard();
                        }

                        i++;
                    }
                }

                this.onWingLost(side);
                if (this.level() instanceof ServerLevel server) {
                    Vec3 at = this.toWorld(swung);
                    server.addFreshEntity(new JetWingEntity(server, this, side, mid, sweep, at, this.velocity));
                    Vec3 root = this.toWorld(new Vec3(side * 1.2, mid.y, mid.z));
                    server.sendParticles(ParticleTypes.EXPLOSION, root.x, root.y, root.z, 3, 0.6, 0.4, 0.6, 0.0);
                    server.sendParticles(ParticleTypes.LARGE_SMOKE, root.x, root.y, root.z, 20, 0.8, 0.5, 0.8, 0.05);
                    server.playSound(null, root.x, root.y, root.z, SoundEvents.ANVIL_DESTROY, SoundSource.NEUTRAL, 3.0F, 0.5F);
                    server.playSound(null, root.x, root.y, root.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 2.0F, 1.3F);
                }

                if (this.flying()) {
                    this.entityData.set(DATA_DOOMED, true);
                    this.airborne = true;
                }
            }
        }
    }

    protected void onWingLost(int side) {
    }

    private boolean inBlocks(AABB box) {
        return this.level().getBlockCollisions(this, box).iterator().hasNext();
    }

    public boolean doomed() {
        return (Boolean)this.entityData.get(DATA_DOOMED);
    }

    public float throttleShown() {
        return this.isControlledByLocalInstance() ? this.throttle : (Float)this.entityData.get(DATA_THROTTLE);
    }

    public float bankTold() {
        return this.level().isClientSide ? this.rollShown : this.roll;
    }

    public float rollNow() {
        return this.isControlledByLocalInstance() ? this.roll : (Float)this.entityData.get(DATA_ROLL);
    }

    public boolean gearDown() {
        return this.isControlledByLocalInstance() && this.level().isClientSide ? this.gearCommand : (Boolean)this.entityData.get(DATA_GEAR);
    }

    public boolean flying() {
        return this.isControlledByLocalInstance() ? this.airborne : (Boolean)this.entityData.get(DATA_AIRBORNE);
    }

    public boolean afterburner() {
        return !this.isWreck() && this.throttleShown() > this.airframe().afterburner();
    }

    public float integrity() {
        return (Float)this.entityData.get(DATA_HEALTH) / this.airframe().maxHealth();
    }

    public int missiles() {
        return Stores.hung(this).size();
    }

    @Override
    public Stores.Spec stores() {
        return Stores.of(MunitionTypes.SU24M);
    }

    @Override
    public boolean canHang() {
        return !this.flying();
    }

    @Nullable
    public Player pilot() {
        for (Entity e : this.getPassengers()) {
            if (e instanceof Player p) {
                return p;
            }
        }

        return null;
    }

    @Nullable
    public LivingEntity getControllingPassenger() {
        return !this.isWreck() && !this.doomed() ? this.pilot() : null;
    }

    public void tick() {
        if (this.level().isClientSide || MunitionChunkLoader.loaded(this.level(), this.getBoundingBox().inflate(2.0))) {
            super.tick();
        }

        if (this.isWreck()) {
            this.wreckTick();
            this.updateParts();
        } else {
            if (this.isControlledByLocalInstance()) {
                this.lerpSteps = 0;
                this.fly();
                if (this.isRemoved()) {
                    return;
                }

                if (this.level().isClientSide) {
                    this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
                    this.lerpX = this.getX();
                    this.lerpY = this.getY();
                    this.lerpZ = this.getZ();
                    this.lerpYRot = this.getYRot();
                    this.lerpXRot = this.getXRot();
                }

                if (!this.level().isClientSide) {
                    this.entityData.set(DATA_THROTTLE, this.throttle);
                    this.entityData.set(DATA_ROLL, this.roll);
                    this.entityData.set(DATA_AIRBORNE, this.airborne);
                }
            } else if ((!this.level().isClientSide || !ClientHooks.flown(this)) && this.lerpSteps > 0) {
                double f = 1.0 / this.lerpSteps;
                this.setPos(
                    this.getX() + (this.lerpX - this.getX()) * f, this.getY() + (this.lerpY - this.getY()) * f, this.getZ() + (this.lerpZ - this.getZ()) * f
                );
                if (Math.abs(Mth.wrapDegrees(this.lerpYRot - this.getYRot())) > 90.0F && Math.abs(this.lerpXRot) > 45.0F) {
                    this.setYRot(this.lerpYRot);
                    this.setXRot(this.lerpXRot);
                } else {
                    this.setYRot(this.getYRot() + Mth.wrapDegrees(this.lerpYRot - this.getYRot()) * (float)f);
                    this.setXRot(this.getXRot() + (this.lerpXRot - this.getXRot()) * (float)f);
                }

                this.lerpSteps--;
            }

            this.velocity = this.lastPos.equals(Vec3.ZERO) ? Vec3.ZERO : this.position().subtract(this.lastPos);
            this.lastPos = this.position();
            if (!this.level().isClientSide) {
                this.pullTick();
            }

            if (this.level().isClientSide) {
                this.rollShownO = this.rollShown;
                if (Math.abs(Mth.wrapDegrees(this.getYRot() - this.yRotO)) > 90.0F && Math.abs(this.xRotO) > 45.0F) {
                    this.yRotO += 180.0F;
                    this.xRotO = (this.xRotO < 0.0F ? -180 : 180) - this.xRotO;
                    this.rollShownO += 180.0F;
                }

                this.rollShown = this.rollShownO + Mth.wrapDegrees(this.rollNow() - this.rollShownO) * (this.isControlledByLocalInstance() ? 1.0F : 0.5F);
                this.surfacesTick();
                double moved = Math.sqrt(Mth.square(this.getX() - this.xo) + Mth.square(this.getY() - this.yo) + Mth.square(this.getZ() - this.zo));
                this.seenSpeed = this.seenSpeed + (moved - this.seenSpeed) * 0.2;
                ClientHooks.jetTick(this);
            } else {
                LOADED.add(this);
                this.flareTick();
                this.releaseTick();
                if (this.autopilot != null && this.pilot() == null) {
                    if (this.chunks == null) {
                        this.chunks = new MunitionChunkLoader(this);
                    }

                    this.chunks.update((ServerLevel)this.level());
                }
            }

            this.sweepTick();
            this.updateParts();
            if (!this.level().isClientSide) {
                this.wingStrikeTick();
            }
        }
    }

    private void surfacesTick() {
        this.stabPullO = this.stabPull;
        this.stabRollO = this.stabRoll;
        this.rudderO = this.rudder;
        float turned = Mth.wrapDegrees(this.getYRot() - this.yRotO) * Mth.cos(this.getXRot() * (float) (Math.PI / 180.0));
        float raised = this.xRotO - this.getXRot();
        float bank = this.rollShown * (float) (Math.PI / 180.0);
        float pull = raised * Mth.cos(bank) + turned * Mth.sin(bank);
        float yawed = turned * Mth.cos(bank) - raised * Mth.sin(bank);
        this.stabPull = this.stabPull + (Mth.clamp(pull * 6.0F, -20.0F, 20.0F) - this.stabPull) * 0.5F;
        this.stabRoll = this.stabRoll + (Mth.clamp((this.rollShown - this.rollShownO) * 3.0F, -15.0F, 15.0F) - this.stabRoll) * 0.5F;
        this.rudder = this.rudder + (Mth.clamp(yawed * 8.0F, -20.0F, 20.0F) - this.rudder) * 0.5F;
    }

    public Vec3 flightPath() {
        return new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
    }

    @Override
    public float bank(float partialTick) {
        return Mth.rotLerp(partialTick, this.rollShownO, this.rollShown);
    }

    private void fly() {
        if (!this.crashed) {
            Su24mEntity.Airframe af = this.airframe();
            Player pilot = this.pilot();
            boolean flown = pilot != null && this.level().isClientSide;
            float yawBefore = this.getYRot();
            float throttleIn = 0.0F;
            float rollIn = 0.0F;
            boolean brake = false;
            this.flareKey = false;
            this.chaffKey = false;
            float lookYaw = this.getYRot();
            float lookPitch = this.getXRot();
            if (flown) {
                float[] in = ClientHooks.driverInput();
                throttleIn = in[0];
                rollIn = -in[1];
                brake = in[2] > 0.0F;
                this.flareKey = brake;
                this.chaffKey = brake || ClientHooks.chaffKey();
                lookYaw = pilot.getYRot();
                lookPitch = pilot.getXRot();
            }

            float[] auto = pilot == null && this.autopilot != null && !this.level().isClientSide && this.airborne && !this.doomed()
                ? this.autopilot.steer(this)
                : null;
            if (auto != null) {
                lookYaw = auto[0];
                lookPitch = auto[1];
            }

            boolean doomed = this.doomed();
            if (flown) {
                this.throttle = Mth.clamp(this.throttle + throttleIn * 0.015F, 0.0F, 1.0F);
            } else if (auto != null) {
                this.throttle = Mth.approach(this.throttle, auto[2], 0.015F);
                this.gearCommand = false;
            } else {
                this.throttle = Math.max(0.0F, this.throttle - 0.015F);
                this.gearCommand = this.gearCommand || !this.airborne;
            }

            boolean resumed = this.tickCount - this.flownTick != 1;
            this.flownTick = this.tickCount;
            if (this.airborne && (resumed || !this.flight.is(this.getYRot(), this.getXRot(), this.roll))) {
                Vec3 way = this.flight.vel;
                if (resumed) {
                    Vec3 along = this.velocity.lengthSqr() > 0.01 ? this.velocity.normalize() : Vec3.directionFromRotation(this.getXRot(), this.getYRot());
                    way = along.scale(this.speed > 0.3 ? this.speed : Math.max(this.seenSpeed, this.velocity.length()));
                }

                this.flight.set(this.getYRot(), this.getXRot(), this.roll, way);
            }

            Vec3 move;
            if (this.airborne) {
                Vec3 aim = doomed
                    ? Vec3.directionFromRotation(55.0F, this.getYRot())
                    : (!flown && auto == null ? Vec3.directionFromRotation(8.0F, this.getYRot()) : Vec3.directionFromRotation(lookPitch, lookYaw));
                int lost = this.lostWing();
                float rollKey = doomed ? (lost != 0 ? lost : (this.roll >= 0.0F ? 0.6F : -0.6F)) : (flown ? rollIn : 0.0F);
                this.boost = Math.max(0.0F, this.boost - 0.02F);
                this.flight.step(aim, rollKey, this.throttle, this.gearCommand, this.boost * 0.027 * Math.min(this.throttle / af.afterburner(), 1.0F));
                if (this.getY() > this.level().getMaxBuildHeight() + 200 && this.flight.vel.y > 0.0) {
                    this.flight.moved(new Vec3(this.flight.vel.x, 0.0, this.flight.vel.z));
                }

                move = this.flight.vel;
                this.speed = move.length();
                this.setYRot(this.flight.yaw());
                this.setXRot(this.flight.pitch());
                this.roll = this.flight.roll();
                this.load = this.flight.load;
                this.attack = this.flight.attack;
                this.stalled = this.flight.stalled;
                this.airTicks++;
            } else {
                this.roll = Mth.approach(this.roll, 0.0F, af.rollRate());
                this.boost = 1.0F;
                this.airTicks = 0;
                this.load = 1.0;
                this.attack = 0.0;
                this.stalled = false;
                boolean backing = flown && this.throttle == 0.0F && throttleIn < 0.0F;
                boolean reverse = this.speed < 0.0 || backing && this.speed < 0.02;
                if (reverse) {
                    this.speed = backing && !brake
                        ? Math.max(this.speed - 0.004, -0.12)
                        : Math.min(0.0, this.speed + (brake ? 0.03 : 0.008) + this.flight.thrust(this.throttle));
                } else {
                    this.speed = this.speed
                        + (
                            this.flight.thrust(this.throttle)
                                + 0.027 * Math.min(this.throttle / af.afterburner(), 1.0F)
                                - this.flight.rollingDrag(this.speed)
                                - 0.004 * this.speed
                                - (this.throttle < 0.05 ? 0.006 : 0.0)
                                - (!brake && !backing ? 0.0 : 0.03)
                        );
                    this.speed = Mth.clamp(this.speed, 0.0, af.vAb() * 1.25);
                }

                brake |= backing && this.speed > 0.0;
                float yawErr = flown ? Mth.wrapDegrees(lookYaw - this.getYRot()) : 0.0F;
                float lock = 6.0F + 34.0F * (float)Mth.clamp(1.0 - (this.speed - 0.3) / 1.2, 0.0, 1.0);
                this.wheel = Mth.approach(this.wheel, Mth.clamp((reverse ? -1.5F : 1.5F) * yawErr, -lock, lock), 3.0F);
                double grip = 0.008575 / Math.max(Math.abs(this.speed), 0.05);
                float turned = (float)Math.toDegrees(Mth.clamp(this.speed * Math.tan(this.wheel * (float) (Math.PI / 180.0)) / af.wheelbase(), -grip, grip));
                if (turned * yawErr > 0.0F && Math.abs(turned) > Math.abs(yawErr)) {
                    turned = yawErr;
                }

                Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
                Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);
                this.setYRot(this.getYRot() + turned);
                float lean = (float)Mth.clamp(-this.speed * turned * (float) (Math.PI / 180.0) / 0.0245 * 8.0, -3.0, 3.0);
                this.roll = Mth.approach(this.roll, lean, Math.abs(this.roll - lean) > 3.0F ? af.rollRate() : 0.4F);
                if (flown && this.speed >= af.vRotate() && lookPitch < -4.0F) {
                    this.setXRot(Mth.approach(this.getXRot(), Math.max(lookPitch, -14.0F), 2.0F));
                } else {
                    this.setXRot(Mth.approach(this.getXRot(), brake && this.speed > 0.15 ? 1.5F : 0.0F, this.getXRot() < 0.0F ? 1.5F : 0.25F));
                }

                this.skid = this.skid - Mth.clamp(this.skid, -0.01715, 0.01715);
                boolean liftingOff = this.getXRot() < -4.0F && this.flight.lifts(this.speed, -this.getXRot());
                move = fwd.scale(this.speed)
                    .add(right.scale(this.skid))
                    .add(Vec3.directionFromRotation(0.0F, this.getYRot()).subtract(fwd).scale(af.mainGear()))
                    .add(0.0, liftingOff ? 0.03 : -0.3, 0.0);
                if (liftingOff) {
                    this.airborne = true;
                    this.unsupported = 0;
                    this.flight.set(this.getYRot(), this.getXRot(), this.roll, move);
                }
            }

            Vec3 from = this.position();
            double vy = move.y;
            boolean wasIn = !this.airborne && this.airframeInBlocks(true);
            if (!this.level().isClientSide
                && this.airborne
                && pilot == null
                && !MunitionChunkLoader.loaded(this.level(), this.getBoundingBox().expandTowards(move).inflate(1.0))) {
                this.flyFree(move);
                this.setDeltaMovement(move);
            } else {
                this.move(MoverType.SELF, move);
                boolean down = this.onGround() || this.verticalCollisionBelow;
                if (this.airborne) {
                    if (this.horizontalCollision && this.speed > 1.2) {
                        this.crash();
                        return;
                    }

                    if (down && vy <= 0.05) {
                        boolean landing = this.gearCommand
                            && vy > -0.4
                            && (this.speed < af.vLand() || vy > -0.12)
                            && Math.abs(Mth.wrapDegrees(this.roll)) < 20.0F
                            && this.getXRot() > -18.0F
                            && this.getXRot() < 8.0F
                            && !doomed;
                        if (!landing) {
                            this.crash();
                            return;
                        }

                        this.airborne = false;
                        Vec3 nose = Vec3.directionFromRotation(0.0F, this.getYRot());
                        this.speed = Math.max(0.0, move.x * nose.x + move.z * nose.z);
                        this.skid = move.z * nose.x - move.x * nose.z;
                        this.wheel = 0.0F;
                        if (this.airTicks > 10) {
                            this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.4F, 0.6F, false);
                        }
                    } else if (this.horizontalCollision || this.verticalCollision) {
                        this.flight.moved(this.position().subtract(from));
                    }
                } else {
                    if (this.horizontalCollision) {
                        if (this.speed > 1.2) {
                            this.crash();
                            return;
                        }

                        this.speed = 0.0;
                        this.skid = 0.0;
                    }

                    this.unsupported = down ? 0 : this.unsupported + 1;
                    if (this.unsupported > 4) {
                        this.airborne = true;
                        this.flight.set(this.getYRot(), this.getXRot(), this.roll, new Vec3(move.x, 0.0, move.z));
                        this.skid = 0.0;
                    }
                }

                if (this.horizontalCollision && !this.airborne) {
                    this.speed = 0.0;
                }

                if (this.airborne || !wasIn) {
                    this.updateParts();
                    if (this.airframeInBlocks(!this.airborne || this.gearCommand)) {
                        if (this.airborne || this.speed > 1.2) {
                            this.crash();
                            return;
                        }

                        this.setPos(from);
                        this.setYRot(yawBefore);
                        this.speed = 0.0;
                        this.skid = 0.0;
                        move = Vec3.ZERO;
                        this.updateParts();
                    }
                }

                this.setDeltaMovement(move);
            }
        }
    }

    private boolean airframeInBlocks(boolean overWheels) {
        double line = this.getY() + 0.1;

        for (JetPart part : this.parts) {
            if (!part.gone() && (!this.airborne || part.wing() == 0)) {
                AABB box = part.getBoundingBox().deflate(0.05);
                if (overWheels) {
                    if (box.maxY <= line) {
                        continue;
                    }

                    box = box.setMinY(Math.max(box.minY, line));
                }

                if (this.inBlocks(box)) {
                    return true;
                }
            }
        }

        return false;
    }

    private void flyFree(Vec3 move) {
        if (this.isAddedToLevel()) {
            super.onRemovedFromLevel();
        }

        this.setPos(this.getX() + move.x, this.getY() + move.y, this.getZ() + move.z);
        this.horizontalCollision = false;
        this.verticalCollision = false;
        this.verticalCollisionBelow = false;
        this.setOnGround(false);
        int known = UnloadedTerrain.heightAt((ServerLevel)this.level(), this.getX(), this.getZ());
        int ground = known == Integer.MIN_VALUE ? this.level().getSeaLevel() : known;
        if ((!this.doomed() || !(this.getY() < ground)) && !(this.getY() < this.level().getMinBuildHeight() - 64)) {
            if (known != Integer.MIN_VALUE && this.getY() < ground) {
                this.setPos(this.getX(), ground, this.getZ());
            }
        } else {
            for (Entity hung : List.copyOf(this.getPassengers())) {
                if (hung instanceof GuidedMunition m) {
                    m.discard();
                }
            }

            this.discard();
        }
    }

    boolean onItsOwn() {
        return this.fliesItself() && !this.isWreck() && this.autopilot != null;
    }

    boolean fliesItself() {
        return !this.isRemoved() && this.pilot() == null && (this.airborne || this.isWreck());
    }

    void tickByHand(ServerLevel level) {
        if (MunitionChunkLoader.loaded(level, this.blockPosition())) {
            level.tickNonPassenger(this);
        } else if (!this.isWreck() && this.airborne) {
            this.setOldPosAndRot();
            this.tickCount++;
            this.tick();

            for (Entity hung : this.getPassengers()) {
                if (hung.isAddedToLevel()) {
                    hung.onRemovedFromLevel();
                }

                hung.setOldPosAndRot();
                this.positionRider(hung);
            }
        }
    }

    private void crash() {
        this.speed = 0.0;
        if (this.level().isClientSide) {
            this.crashed = true;
        } else {
            this.wreck();
        }
    }

    public void pilotSays(Player player, float throttle, float roll, float speed, boolean gear, boolean airborne, boolean crash, boolean flares, boolean chaff) {
        if (player == this.pilot() && !this.isWreck() && !this.doomed()) {
            this.heardAt = this.tickCount;
            if (crash) {
                this.wreck();
            } else {
                this.throttle = Mth.clamp(throttle, 0.0F, 1.0F);
                this.flareKey = flares && airborne;
                this.chaffKey = chaff && airborne;
                this.roll = roll;
                this.speed = Mth.clamp(speed, -0.12, 5.9);
                this.airborne = airborne;
                this.entityData.set(DATA_THROTTLE, this.throttle);
                this.entityData.set(DATA_ROLL, roll);
                this.entityData.set(DATA_AIRBORNE, airborne);
                boolean was = (Boolean)this.entityData.get(DATA_GEAR);
                if (gear != was) {
                    if (!gear && !airborne) {
                        player.displayClientMessage(Component.translatable("message.irondrone.jet.gear_ground").withStyle(ChatFormatting.YELLOW), true);
                    } else {
                        this.entityData.set(DATA_GEAR, gear);
                        this.gearCommand = gear;
                    }
                }
            }
        }
    }

    public int flares() {
        return (Integer)this.entityData.get(DATA_FLARES);
    }

    public int chaff() {
        return (Integer)this.entityData.get(DATA_CHAFF);
    }

    public Vec3 middle() {
        return this.position().add(0.0, this.airframe().centerY(), 0.0);
    }

    @Nullable
    public static Su24mEntity nearestFor(AirDefence site, Vec3 eye, double range, boolean all, Predicate<Su24mEntity> free) {
        Entity self = site.entity();
        Player gunner = site.operator();
        if (gunner == null && !site.rules().engages(site.siteKind(), MunitionTypes.SU24M)) {
            return null;
        } else {
            Su24mEntity best = null;
            double nearest = range * range;

            for (Su24mEntity jet : List.copyOf(LOADED)) {
                UUID flier = jet.flier();
                if (jet.level() == self.level() && jet.targetable() && flier != null && free.test(jet)) {
                    boolean ours = flier.equals(site.owner())
                        || gunner != null && flier.equals(gunner.getUUID())
                        || Squads.allied(self.level().getServer(), flier, site.owner())
                        || gunner != null && Squads.allied(self.level().getServer(), flier, gunner.getUUID());
                    double d = jet.middle().distanceToSqr(eye);
                    if (d < nearest && (all || !ours) && Ballistics.clearLine(self.level(), eye, jet.middle(), self)) {
                        nearest = d;
                        best = jet;
                    }
                }
            }

            return best;
        }
    }

    @Nullable
    public UUID flier() {
        Player p = this.pilot();
        return p != null ? p.getUUID() : (this.autopilot != null ? this.autopilot.owner : null);
    }

    public static void sendOff(
        ServerLevel level,
        MunitionTypes type,
        @Nullable UUID by,
        Vec3 site,
        float yaw,
        List<Vec3> route,
        Vec3 target,
        int altitude,
        List<MunitionTypes> stores,
        List<BlockPos> aims,
        int kmh,
        JetAutopilot.Mission mission,
        Markings markings
    ) {
        Su24mEntity jet = type == MunitionTypes.TU95MS
            ? (Su24mEntity)((EntityType)ModEntities.TU95MS.get()).create(level)
            : (Su24mEntity)((EntityType)ModEntities.SU24M.get()).create(level);
        if (jet != null) {
            altitude = Mth.clamp(altitude, 250, 1000);
            jet.moveTo(site.x, site.y + altitude, site.z, yaw, 0.0F);
            jet.owner = by;
            jet.setMarkings(markings);
            if (level.addFreshEntity(jet)) {
                for (int i = 0; i < stores.size(); i++) {
                    if (Stores.hang(jet, stores.get(i)) && i < aims.size() && aims.get(i) != null) {
                        GuidedMunition hung = Stores.next(jet);
                        if (hung != null) {
                            hung.ownAim(aims.get(i));
                        }
                    }
                }

                MunitionChunkLoader.offLand(jet);
                LOADED.add(jet);
                jet.airborne = true;
                jet.gearCommand = false;
                jet.speed = 2.79;
                jet.throttle = 0.72F;
                jet.entityData.set(DATA_AIRBORNE, true);
                jet.entityData.set(DATA_GEAR, false);
                jet.entityData.set(DATA_THROTTLE, jet.throttle);
                jet.autopilot = new JetAutopilot(by, route, target, site, altitude, kmh / 72.0, mission);
                jet.chunks = new MunitionChunkLoader(jet);
                jet.chunks.update(level);
            }
        }
    }

    double airspeed() {
        return this.speed;
    }

    float throttleFor(double v) {
        return this.flight.throttleFor(v);
    }

    public boolean order(Vec3 spot, boolean fire) {
        if (this.autopilot == null || this.pilot() != null || this.isWreck() || this.doomed()) {
            return false;
        } else if (fire) {
            return this.autopilot.fireAt(this, spot);
        } else {
            this.autopilot.goTo(spot);
            return true;
        }
    }

    private Vec3 carriedWay() {
        Vec3 sum = Vec3.ZERO;
        int n = 0;

        for (Vec3 v : this.pastVelocity) {
            if (v != null) {
                sum = sum.add(v);
                n++;
            }
        }

        Vec3 way = n == 0 ? this.velocity : sum.scale(1.0 / n);
        return way.lengthSqr() > 1.0E-4 ? way : Vec3.directionFromRotation(this.getXRot(), this.getYRot()).scale(this.speed);
    }

    protected int launchGap() {
        return 30;
    }

    protected int releaseEvery() {
        return 0;
    }

    private void releaseTick() {
        if (this.releaseRest > 0) {
            this.releaseRest--;
        }

        if (!this.waiting.isEmpty()) {
            if (this.pilot() == null || !this.flying() || this.isWreck() || this.doomed()) {
                this.waiting.clear();
            } else if (this.releaseRest == 0) {
                Su24mEntity.Shot shot = this.waiting.poll();
                GuidedMunition next = Stores.next(this);
                if (next == null) {
                    this.waiting.clear();
                    return;
                }

                this.letGo(next, shot.target(), shot.by());
            }
        }
    }

    private void letGo(GuidedMunition missile, Vec3 target, UUID by) {
        missile.dropFrom(this.carriedWay(), Vec3.directionFromRotation(this.getXRot(), this.getYRot()), by, target, -1.0);
        this.releaseRest = this.releaseEvery();
    }

    void autoLaunch(Vec3 target, @Nullable UUID by) {
        this.autoLaunch(target, by, false);
    }

    void autoLaunch(Vec3 target, @Nullable UUID by, boolean own) {
        GuidedMunition next = Stores.next(this);
        if (next != null) {
            BlockPos aim = own ? next.ownAim() : null;
            boolean guessed = false;
            if (aim != null && this.level() instanceof ServerLevel server) {
                target = new Vec3(aim.getX() + 0.5, MunitionChunkLoader.groundNow(server, aim.getX(), aim.getZ()), aim.getZ() + 0.5);
                guessed = !MunitionChunkLoader.loaded(server, aim);
            }

            this.letGo(next, target, by != null ? by : this.getUUID());
            if (guessed) {
                next.guessedTarget();
            }
        }
    }

    void landHome(@Nullable UUID by) {
        ServerLevel server = (ServerLevel)this.level();
        List<ItemStack> back = new ArrayList<>(List.of(this.markings.onto(new ItemStack(this.item()))));
        back.addAll(Stores.strip(this));
        ServerPlayer player = by == null ? null : server.getServer().getPlayerList().getPlayer(by);
        if (player != null) {
            if (!player.getAbilities().instabuild) {
                for (ItemStack stack : back) {
                    if (!player.getInventory().add(stack)) {
                        player.drop(stack, false);
                    }
                }
            }

            player.displayClientMessage(
                Component.translatable("message.irondrone.jet.home", new Object[]{this.getType().getDescription()}).withStyle(ChatFormatting.GREEN), false
            );
        } else if (this.autopilot != null) {
            Vec3 h = this.autopilot.home();

            for (ItemStack stackx : back) {
                server.addFreshEntity(new ItemEntity(server, h.x, h.y + 1.0, h.z, stackx));
            }
        }

        this.discard();
    }

    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.chunks != null && this.level() instanceof ServerLevel server) {
            this.chunks.releaseAll(server);
        }
    }

    public boolean shouldBeSaved() {
        return super.shouldBeSaved()
            && !(
                this.level() instanceof ServerLevel server
                    && server.getServer().isRunning()
                    && this.fliesItself()
                    && !MunitionChunkLoader.loaded(server, this.blockPosition())
            );
    }

    public Vec3 heat() {
        return this.toWorld(new Vec3(0.0, this.airframe().exhaustUp(), -this.airframe().exhaustBack()));
    }

    public boolean heatTarget() {
        return !this.isRemoved() && !this.isWreck() && this.flying();
    }

    public boolean targetable() {
        return this.heatTarget() && !this.doomed();
    }

    public Vec3 motion() {
        return this.velocity;
    }

    private void pullTick() {
        Vec3 old = this.pastVelocity[this.pastAt];
        this.pastVelocity[this.pastAt] = this.velocity;
        this.pastAt = (this.pastAt + 1) % this.pastVelocity.length;
        float g = 0.0F;
        if (old != null && this.velocity.lengthSqr() > 1.0E-4 && old.lengthSqr() > 1.0E-4) {
            double turn = Math.acos(Mth.clamp(old.normalize().dot(this.velocity.normalize()), -1.0, 1.0)) / this.pastVelocity.length;
            g = (float)(turn * this.velocity.length() / 0.0245);
        }

        this.pull = Math.max(g, this.pull - 0.12F);
    }

    public float pull() {
        return this.pull;
    }

    public float evasion(Vec3 missileVelocity, boolean motorBurning) {
        if (this.flying() && !this.doomed()) {
            float pulled = Mth.clamp((this.pull - 3.0F) / 4.0F, 0.0F, 1.0F);
            Su24mEntity.Airframe af = this.airframe();
            double vs = this.velocity.length();
            double ms = missileVelocity.length();
            float fast = (float)Mth.clamp((vs - af.vMil() * 0.8) / (af.vAb() - af.vMil() * 0.8), 0.0, 1.0);
            float behind = !(vs < 0.001) && !(ms < 0.001) ? (float)Math.max(0.0, this.velocity.dot(missileVelocity) / (vs * ms)) : 0.0F;
            float odds = 0.6F * pulled + 0.3F * fast * behind;
            return Math.min(0.75F, odds * (motorBurning ? 0.6F : 1.0F));
        } else {
            return 0.0F;
        }
    }

    public void struck(@Nullable Entity by, boolean down) {
        if (!this.isWreck() && !this.doomed()) {
            this.health = down ? 0.0F : Math.max(1.0F, this.health - this.airframe().maxHealth() * 0.45F);
            this.entityData.set(DATA_HEALTH, Math.max(0.0F, this.health));
            if (this.health <= 0.0F) {
                if (this.flying()) {
                    this.entityData.set(DATA_DOOMED, true);
                    this.airborne = true;
                } else {
                    this.wreck();
                }
            }
        }
    }

    private void release(Vec3 at, Vec3 out, boolean flare) {
        ServerLevel server = (ServerLevel)this.level();
        if (server.isPositionEntityTicking(BlockPos.containing(at))) {
            server.addFreshEntity((Entity)(flare ? new FlareEntity(server, at, out) : new ChaffEntity(server, at, out)));
        } else {
            long now = server.getGameTime();
            this.noted.removeIf(n -> !n.works(now));
            this.noted.add(new Su24mEntity.Noted(notedIds--, at, out, now, flare));
        }
    }

    protected boolean pilotSilent() {
        return this.pilot() != null && this.tickCount - this.heardAt > 5;
    }

    private void flareTick() {
        if (this.pilot() == null && this.autopilot == null || !this.flying() || this.doomed() || this.pilotSilent()) {
            this.flareKey = false;
            this.chaffKey = false;
        }

        if (this.flareRest > 0) {
            this.flareRest--;
        }

        int left = this.flares();
        if (this.flareKey && this.flareBurst == 0 && this.flareRest == 0 && left > 0) {
            this.flareBurst = 3;
            this.flareGap = 0;
        }

        if (this.flareBurst > 0 && --this.flareGap <= 0) {
            if (left > 0 && this.flying()) {
                Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
                float yaw = this.getYRot() * (float) (Math.PI / 180.0);
                Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
                Vec3 tail = this.position().add(0.0, this.airframe().centerY() + 0.7, 0.0).subtract(fwd.scale(5.5));

                for (int side = -1; side <= 1; side += 2) {
                    Vec3 out = this.velocity
                        .scale(0.85)
                        .add(right.scale(side * (0.3 + this.random.nextDouble() * 0.08)))
                        .add(0.0, 0.2 + this.random.nextDouble() * 0.06, 0.0);
                    this.release(tail.add(right.scale(side * 0.9)), out, true);
                }

                this.level()
                    .playSound(null, tail.x, tail.y, tail.z, SoundEvents.DISPENSER_LAUNCH, SoundSource.NEUTRAL, 2.2F, 0.95F + this.random.nextFloat() * 0.1F);
                this.entityData.set(DATA_FLARES, Math.max(0, left - 2));
                this.flareGap = 4;
                if (--this.flareBurst == 0) {
                    this.flareRest = 10;
                }
            } else {
                this.flareBurst = 0;
            }
        }

        if (this.chaffGap > 0) {
            this.chaffGap--;
        }

        int bundles = this.chaff();
        if (this.chaffKey && this.chaffGap == 0 && bundles > 0) {
            Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
            float yaw = this.getYRot() * (float) (Math.PI / 180.0);
            Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
            Vec3 tail = this.position().add(0.0, this.airframe().centerY() - 0.6, 0.0).subtract(fwd.scale(4.5));

            for (int side = -1; side <= 1; side += 2) {
                Vec3 out = this.velocity.scale(0.7).add(right.scale(side * 0.16)).add(0.0, -0.08, 0.0);
                this.release(tail.add(right.scale(side * 1.1)), out, false);
            }

            this.level()
                .playSound(null, tail.x, tail.y, tail.z, SoundEvents.DISPENSER_LAUNCH, SoundSource.NEUTRAL, 2.0F, 0.7F + this.random.nextFloat() * 0.1F);
            this.entityData.set(DATA_CHAFF, Math.max(0, bundles - 2));
            this.chaffGap = 8;
        }

        if (!this.flying() && (left < 48 || bundles < 48) && this.velocity.lengthSqr() < 0.0025) {
            this.entityData.set(DATA_FLARES, 48);
            this.entityData.set(DATA_CHAFF, 48);
        }
    }

    private void wreck() {
        if (!this.isWreck()) {
            Vec3 c = this.position().add(0.0, 1.5, 0.0);
            List<Entity> aboard = List.copyOf(this.getPassengers());
            this.ejectPassengers();

            for (Entity e : aboard) {
                if (e instanceof GuidedMunition m) {
                    m.discard();
                }
            }

            this.entityData.set(DATA_WRECK, true);
            this.entityData.set(DATA_DOOMED, false);
            this.entityData.set(DATA_THROTTLE, 0.0F);
            this.speed = 0.0;
            this.setXRot(0.0F);
            this.level().broadcastEntityEvent(this, (byte)90);
            PacketDistributor.sendToPlayersNear(
                (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.explosion(this, c.x, c.y, c.z, 9.0F), new CustomPacketPayload[0]
            );
            this.level().explode(this, null, null, c.x, c.y, c.z, this.airframe().crashPower(), false, ExplosionInteraction.TNT);
        }
    }

    private void wreckTick() {
        this.setXRot(0.0F);
        this.xRotO = 0.0F;
        this.roll = 0.0F;
        this.rollShown = 0.0F;
        this.rollShownO = 0.0F;
        if (!this.level().isClientSide) {
            Vec3 v = this.getDeltaMovement().multiply(0.6, 1.0, 0.6).add(0.0, -0.08, 0.0);
            this.move(MoverType.SELF, v);
            this.setDeltaMovement(this.onGround() ? Vec3.ZERO : v);
            if (++this.wreckAge > 3600) {
                this.discard();
            }
        } else {
            if (this.lerpSteps > 0) {
                double f = 1.0 / this.lerpSteps;
                this.setPos(
                    this.getX() + (this.lerpX - this.getX()) * f, this.getY() + (this.lerpY - this.getY()) * f, this.getZ() + (this.lerpZ - this.getZ()) * f
                );
                this.setYRot(this.getYRot() + Mth.wrapDegrees(this.lerpYRot - this.getYRot()) * (float)f);
                this.lerpSteps--;
            }

            ClientHooks.jetTick(this);
        }
    }

    public void handleEntityEvent(byte id) {
        if (id == 90) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 2.0, 0.0), 9.0F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    public boolean launch(Player player, Vec3 target) {
        if (player == this.pilot() && !this.isWreck() && !this.doomed()) {
            GuidedMunition next = Stores.next(this);
            if (next == null || this.missiles() <= this.waiting.size()) {
                player.displayClientMessage(Component.translatable("message.irondrone.jet.empty").withStyle(ChatFormatting.YELLOW), true);
                return false;
            } else if (!this.flying()) {
                player.displayClientMessage(Component.translatable("message.irondrone.jet.on_ground").withStyle(ChatFormatting.YELLOW), true);
                return false;
            } else {
                double distance = Math.hypot(target.x - this.getX(), target.z - this.getZ());
                if (distance < 400.0) {
                    player.displayClientMessage(
                        Component.translatable("message.irondrone.jet.too_close", new Object[]{400}).withStyle(ChatFormatting.YELLOW), true
                    );
                    return false;
                } else {
                    if (this.releaseRest > 0) {
                        this.waiting.add(new Su24mEntity.Shot(target, player.getUUID()));
                    } else {
                        this.letGo(next, target, player.getUUID());
                    }

                    player.displayClientMessage(
                        Component.translatable("message.irondrone.jet.launched", new Object[]{Math.round(distance)}).withStyle(ChatFormatting.GREEN), true
                    );
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    public boolean isPickable() {
        return !this.isRemoved();
    }

    public boolean beside(Player player, double reach) {
        AABB about = player.getBoundingBox().inflate(reach);

        for (JetPart part : this.parts) {
            if (part.getBoundingBox().intersects(about)) {
                return true;
            }
        }

        return false;
    }

    public boolean board(Player player) {
        return !this.isWreck() && !this.doomed() && !player.isPassenger() && this.players() < this.airframe().seats() && player.startRiding(this);
    }

    private int players() {
        return (int)this.getPassengers().stream().filter(e -> e instanceof Player).count();
    }

    protected boolean canAddPassenger(Entity passenger) {
        if (this.isWreck()) {
            return false;
        } else {
            return passenger instanceof Player ? this.players() < this.airframe().seats() : Stores.accepts(this, passenger);
        }
    }

    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (passenger instanceof Player && !this.level().isClientSide) {
            this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.NEUTRAL, 1.0F, 1.1F);
        }
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (passenger instanceof GuidedMunition m) {
            int i = 0;

            for (Entity e : this.getPassengers()) {
                if (e == passenger) {
                    break;
                }

                if (e instanceof GuidedMunition) {
                    i++;
                }
            }

            Vec3[] feet = this.airframe().pylons();
            int foot = 0;
            int k = 0;

            for (int left = i; k < feet.length; k++) {
                int side = feet[k].x > this.wingRoot() ? 1 : (feet[k].x < -this.wingRoot() ? -1 : 0);
                if (side == 0 || !this.wingLost(side)) {
                    foot = k;
                    if (left-- == 0) {
                        break;
                    }
                }
            }

            Vec3 at = this.toWorld(feet[foot].add(0.0, -m.pylonBack(), 0.0));
            callback.accept(passenger, at.x, at.y - m.spec().centerY() - Stores.hoist(this, passenger, 0.55), at.z);
            passenger.setYRot(this.getYRot());
            passenger.setXRot(this.getXRot());
            if (this.level().isClientSide) {
                passenger.yRotO = this.yRotO;
                passenger.xRotO = this.xRotO;
                m.bankWith(this.rollShown, this.rollShownO);
            }
        } else {
            int seat = 0;

            for (Entity e : this.getPassengers()) {
                if (e == passenger) {
                    break;
                }

                if (e instanceof Player) {
                    seat++;
                }
            }

            Vec3[] eyes = this.airframe().eyes();
            Vec3 eye = this.toWorld(eyes[Math.min(seat, eyes.length - 1)]);
            callback.accept(passenger, eye.x, eye.y - passenger.getEyeHeight(), eye.z);
        }
    }

    public boolean canCollideWith(Entity other) {
        return !(other instanceof JetPart part && part.getParent() == this) && super.canCollideWith(other);
    }

    public Vec3 toLocal(Vec3 world) {
        float yaw = this.getYRot() * (float) (Math.PI / 180.0);
        float bank = (this.level().isClientSide ? this.rollShown : this.roll) * (float) (Math.PI / 180.0);
        Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
        Vec3 right0 = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 up0 = right0.cross(fwd);
        Vec3 right = right0.scale(Mth.cos(bank)).subtract(up0.scale(Mth.sin(bank)));
        Vec3 up = up0.scale(Mth.cos(bank)).add(right0.scale(Mth.sin(bank)));
        double axis = this.airframe().centerY();
        Vec3 d = world.subtract(this.position().add(0.0, axis, 0.0));
        return new Vec3(d.dot(right), d.dot(up) + axis, d.dot(fwd));
    }

    public boolean inCabin(Player player) {
        Su24mEntity.Cabin c = this.cabin();
        if (c != null && !this.isWreck()) {
            Vec3 at = this.toLocal(player.position());
            return Math.abs(at.x) < c.halfWidth() + 0.3 && at.z < c.front() && at.z > -c.back() && at.y > c.floor() - 0.8 && at.y < c.floor() + 2.2;
        } else {
            return false;
        }
    }

    public boolean bySeat(Player player) {
        Vec3 at = this.toLocal(player.position());

        for (Vec3 hip : this.airframe().hips()) {
            if (Mth.square(at.x - hip.x) + Mth.square(at.z - hip.z) < 4.0) {
                return true;
            }
        }

        return false;
    }

    public boolean enter(Player player) {
        Su24mEntity.Cabin c = this.cabin();
        if (c != null && !this.isWreck() && !this.doomed() && !this.flying() && !player.isPassenger()) {
            Vec3 at = this.toWorld(c.entry());
            player.teleportTo(at.x, at.y, at.z);
            player.resetFallDistance();
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return true;
        } else {
            return false;
        }
    }

    public boolean leave(Player player) {
        if (!player.isPassenger() && this.inCabin(player)) {
            Vec3 from = player.position();
            Vec3 at = this.outside(player);
            player.teleportTo(at.x, at.y, at.z);
            player.resetFallDistance();
            this.level().playSound(null, from.x, from.y, from.z, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return true;
        } else {
            return false;
        }
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Su24mEntity.Cabin c = this.cabin();
        return c != null && !this.flying() && !this.isWreck() && !this.doomed() ? this.toWorld(c.beside()) : this.outside(passenger);
    }

    protected Vec3 outside(LivingEntity passenger) {
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);

        for (Vec3 spot : new Vec3[]{
            this.position().add(right.scale(-3.0)).add(fwd.scale(4.0)),
            this.position().add(right.scale(3.0)).add(fwd.scale(4.0)),
            this.position().add(right.scale(-3.4))
        }) {
            for (int up : new int[]{0, 1, -1, 2}) {
                Vec3 standing = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), BlockPos.containing(spot).above(up), true);
                if (standing != null) {
                    return standing;
                }
            }
        }

        return super.getDismountLocationForPassenger(passenger);
    }

    public Vec3 toWorld(Vec3 local) {
        float yaw = this.getYRot() * (float) (Math.PI / 180.0);
        float bank = (this.level().isClientSide ? this.rollShown : this.roll) * (float) (Math.PI / 180.0);
        Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
        Vec3 right0 = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 up0 = right0.cross(fwd);
        Vec3 right = right0.scale(Mth.cos(bank)).subtract(up0.scale(Mth.sin(bank)));
        Vec3 up = up0.scale(Mth.cos(bank)).add(right0.scale(Mth.sin(bank)));
        double axis = this.airframe().centerY();
        return this.position().add(0.0, axis, 0.0).add(right.scale(local.x)).add(up.scale(local.y - axis)).add(fwd.scale(local.z));
    }

    @Override
    public void packUp() {
        if (!this.flying()) {
            List<ItemStack> hung = Stores.strip(this);
            this.ejectPassengers();
            this.spawnAtLocation(this.markings.onto(new ItemStack(this.item())));

            for (ItemStack stack : hung) {
                this.spawnAtLocation(stack);
            }

            this.discard();
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            boolean was = this.health > 0.0F && !this.doomed();
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 1.5F : amount * 0.6F);
            this.entityData.set(DATA_HEALTH, Math.max(0.0F, this.health));
            if (this.health <= 0.0F) {
                if (was && this.flying()) {
                    KillLog.down(this, KillLog.shooter(source), null);
                }

                if (this.flying()) {
                    this.entityData.set(DATA_DOOMED, true);
                    this.airborne = true;
                } else {
                    this.wreck();
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpXRot = xRot;
        this.lerpSteps = 3;
    }

    public float maxUpStep() {
        return 1.0F;
    }

    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(12.0, 10.0, 12.0);
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4000000.0;
    }

    public void standIn(Vec3 at, float yaw, float pitch, float bank, float throttle) {
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        this.rollShownO = this.rollShown;
        this.setPos(at.x, at.y, at.z);
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.rollShown = bank;
        this.entityData.set(DATA_ROLL, bank);
        this.entityData.set(DATA_AIRBORNE, true);
        this.entityData.set(DATA_GEAR, false);
        this.entityData.set(DATA_THROTTLE, throttle);
        this.tickCount++;
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }

        tag.putFloat("Health", this.health);
        tag.putBoolean("Wreck", this.isWreck());
        tag.putInt("WreckAge", this.wreckAge);
        tag.putBoolean("Gear", (Boolean)this.entityData.get(DATA_GEAR));
        tag.putBoolean("Airborne", this.airborne);
        tag.putDouble("Speed", this.speed);
        tag.putFloat("Throttle", this.throttle);
        tag.putByte("Lost", (Byte)this.entityData.get(DATA_LOST));
        tag.putBoolean("Doomed", this.doomed());
        tag.putInt("Flares", (Integer)this.entityData.get(DATA_FLARES));
        tag.putInt("Chaff", (Integer)this.entityData.get(DATA_CHAFF));
        if (this.autopilot != null) {
            tag.put("Autopilot", this.autopilot.save());
        }

        if (!this.markings.isEmpty()) {
            tag.put("Markings", this.markings.save());
        }
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.airframe().maxHealth();
        this.entityData.set(DATA_HEALTH, this.health);
        this.entityData.set(DATA_WRECK, tag.getBoolean("Wreck"));
        this.wreckAge = tag.getInt("WreckAge");
        this.gearCommand = !tag.contains("Gear") || tag.getBoolean("Gear");
        this.entityData.set(DATA_GEAR, this.gearCommand);
        this.airborne = tag.getBoolean("Airborne");
        this.entityData.set(DATA_AIRBORNE, this.airborne);
        this.speed = tag.getDouble("Speed");
        this.throttle = tag.getFloat("Throttle");
        this.entityData.set(DATA_LOST, tag.getByte("Lost"));
        this.entityData
            .set(
                DATA_DOOMED,
                !this.isWreck() && (tag.contains("Doomed") ? tag.getBoolean("Doomed") : this.airborne && (this.health <= 0.0F || this.lostWing() != 0))
            );
        this.entityData.set(DATA_FLARES, tag.contains("Flares") ? Mth.clamp(tag.getInt("Flares"), 0, 48) : 48);
        this.entityData.set(DATA_CHAFF, tag.contains("Chaff") ? Mth.clamp(tag.getInt("Chaff"), 0, 48) : 48);
        this.autopilot = tag.contains("Autopilot") ? JetAutopilot.load(tag.getCompound("Autopilot")) : null;
        if (!this.level().isClientSide && this.airborne && this.autopilot != null && !this.isWreck()) {
            LOADED.add(this);
        }

        this.setMarkings(Markings.load(tag.getCompound("Markings")));
    }

    public void registerControllers(ControllerRegistrar controllers) {
        String a = "animation." + this.airframe().id() + ".";
        RawAnimation GEAR_UP = RawAnimation.begin().thenPlay(a + "gear_up").thenLoop(a + "gear_up_held");
        RawAnimation GEAR_DOWN = RawAnimation.begin().thenPlayAndHold(a + "gear_down");
        RawAnimation WINGS_BACK = RawAnimation.begin().thenPlay(a + "wings_back").thenLoop(a + "wings_swept");
        RawAnimation WINGS_FORWARD = RawAnimation.begin().thenPlayAndHold(a + "wings_forward");
        RawAnimation FLAPS_DOWN = RawAnimation.begin().thenPlayAndHold(a + "flaps_down");
        RawAnimation FLAPS_UP = RawAnimation.begin().thenPlayAndHold(a + "flaps_up");
        RawAnimation DESTROY = RawAnimation.begin().thenPlay(a + "destroy").thenLoop(a + "wreck");
        controllers.add(
            new AnimationController(this, "main", 0, state -> this.isWreck() ? state.setAndContinue(DESTROY) : PlayState.STOP)
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
        controllers.add(new AnimationController(this, "gear", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else if (!this.gearDown()) {
                this.gearWasUp = true;
                return state.setAndContinue(GEAR_UP);
            } else {
                return this.gearWasUp ? state.setAndContinue(GEAR_DOWN) : PlayState.STOP;
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        controllers.add(new AnimationController(this, "wings", 0, state -> {
            if (!this.isWreck() && this.airframe().swingWings()) {
                if (this.wingsBack ? !(this.seenSpeed > 2.15) : !(this.seenSpeed > 2.45) || !this.flying()) {
                    return this.wingsBack ? state.setAndContinue(WINGS_FORWARD) : PlayState.STOP;
                } else {
                    this.wingsBack = true;
                    return state.setAndContinue(WINGS_BACK);
                }
            } else {
                return PlayState.STOP;
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        controllers.add(new AnimationController(this, "flaps", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else if (!this.gearDown() || !this.flying() && !(this.seenSpeed > 0.3)) {
                return this.flapsDown ? state.setAndContinue(FLAPS_UP) : PlayState.STOP;
            } else {
                this.flapsDown = true;
                return state.setAndContinue(FLAPS_DOWN);
            }
        }));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public boolean engineRunning() {
        return !this.isWreck() && (this.pilot() != null || this.flying() && this.throttleShown() > 0.02 || this.doomed());
    }

    public double heightOverGround() {
        if (this.level() instanceof ServerLevel server && !MunitionChunkLoader.loaded(server, this.blockPosition())) {
            int ground = UnloadedTerrain.heightAt(server, this.getX(), this.getZ());
            return this.getY() - (ground == Integer.MIN_VALUE ? server.getSeaLevel() : ground);
        } else {
            return this.getY() - this.level().getHeight(Types.MOTION_BLOCKING, this.getBlockX(), this.getBlockZ());
        }
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    public double groundSpeed() {
        return this.velocity.length();
    }

    public boolean onServer() {
        return this.level() instanceof ServerLevel;
    }

    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    public record Airframe(
        String id,
        double centerY,
        double exhaustBack,
        double exhaustSide,
        double exhaustUp,
        Vec3[] eyes,
        Vec3[] hips,
        Vec3[] pylons,
        double vMil,
        double vAb,
        float afterburner,
        double vStall,
        double vRotate,
        double vLand,
        double mainGear,
        double wheelbase,
        float maxBank,
        float rollRate,
        float pitchRate,
        float maxTurn,
        float maxHealth,
        float crashPower,
        boolean swingWings,
        boolean drawnPylons,
        boolean ailerons,
        String[] pitchBones,
        Su24mEntity.PartBox[] boxes
    ) {
        public int seats() {
            return this.eyes.length;
        }
    }

    public record Cabin(double floor, double front, double back, double halfWidth, Vec3 entry, Vec3 beside) {
    }

    record Noted(int id, Vec3 at, Vec3 out, long time, boolean flare) {
        boolean works(long now) {
            return now - this.time < (this.flare ? 110 : 125);
        }

        Vec3 place(long now) {
            double keeps = this.flare ? 0.93 : 0.8;
            double age = now - this.time;
            double gone = (1.0 - Math.pow(keeps, age)) / (1.0 - keeps);
            return this.at.add(this.out.scale(gone)).add(0.0, this.flare ? -0.457 * (age - gone) : -0.03 * age, 0.0);
        }
    }

    public record PartBox(Vec3 at, float width, float height, float depth, boolean solid, int wing) {
        public PartBox(Vec3 at, float width, float height) {
            this(at, width, height, width, true, 0);
        }

        public PartBox(Vec3 at, float width, float height, float depth) {
            this(at, width, height, depth, true, 0);
        }
    }

    private record Shot(Vec3 target, UUID by) {
    }
}
