package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.client.particle.Fp5ClientVfx;
import com.fullfud.fullfud.common.item.MonitorItem;
import com.fullfud.fullfud.core.ChunkLoadManager;
import com.fullfud.fullfud.core.DroneExplosionEffects;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.data.ShahedLinkData;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.Fp5GhostUpdatePacket;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Fp5FlamingoEntity extends Entity implements GeoEntity {
   public static final float SCALE = 2.25F;
   private static final EntityDataAccessor<Boolean> DATA_ON_LAUNCHER = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_LAUNCHER_ID = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> DATA_SERVER_YAW = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_SERVER_PITCH = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_SERVER_ROLL = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> DATA_LAUNCHED = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_BOOSTER_ACTIVE = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_TEST_HOVER = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_DAMAGE_HITS = SynchedEntityData.defineId(Fp5FlamingoEntity.class, EntityDataSerializers.INT);
   private Vec3 testHoverPos;
   private static final EntityDimensions FLAMINGO_SIZE = EntityDimensions.scalable(4.359375F, 2.7F);
   private static final String TAG_ON_LAUNCHER = "OnLauncher";
   private static final String TAG_LAUNCHER_UUID = "Launcher";
   private static final String TAG_LAUNCHED = "Launched";
   private static final String TAG_HAS_TARGET = "HasTarget";
   private static final String TAG_TARGET_X = "TargetX";
   private static final String TAG_TARGET_Y = "TargetY";
   private static final String TAG_TARGET_Z = "TargetZ";
   private static final String TAG_FLIGHT_PHASE = "FlightPhase";
   private static final String TAG_CRUISE_ALTITUDE = "CruiseAltitude";
   private static final String TAG_CLIMB_X = "ClimbWaypointX";
   private static final String TAG_CLIMB_Z = "ClimbWaypointZ";
   private static final String TAG_FLIGHT_SPEED = "FlightSpeed";
   private static final String TAG_LAUNCH_ORIGIN_X = "LaunchOriginX";
   private static final String TAG_LAUNCH_ORIGIN_Z = "LaunchOriginZ";
   private static final String TAG_LAUNCH_LOCKED_YAW = "LaunchLockedYaw";
   private static final String TAG_LAUNCH_LOCKED_PITCH = "LaunchLockedPitch";
   private static final String TAG_BODY_ROLL = "BodyRoll";
   private static final String TAG_YAW_RATE = "YawRate";
   private static final String TAG_LAUNCH_TICKS = "LaunchTicks";
   private static final String TAG_PITCH_RATE = "PitchRate";
   private static final String TAG_LATERAL_SLIP = "LateralSlip";
   private static final float HITBOX_WIDTH = 4.359375F;
   private static final float HITBOX_LENGTH = 12.375F;
   private static final float HITBOX_HEIGHT = 2.7F;
   private static final double LAUNCHER_MOUNT_VERTICAL_OFFSET = 0.0;
   private static final double LAUNCHER_MOUNT_FORWARD_OFFSET = 0.33749999999999997;
   private static final float MODEL_FORWARD_YAW_OFFSET = 180.0F;
   private static final float MODEL_BASE_PITCH_DEGREES = 12.5F;
   private static final int FLIGHT_PHASE_IDLE = 0;
   private static final int FLIGHT_PHASE_CLIMB = 1;
   private static final int FLIGHT_PHASE_CRUISE = 2;
   private static final int FLIGHT_PHASE_TERMINAL = 3;
   public static final int LAUNCH_RAIL_LOCK_TICKS = 70;
   public static final int LAUNCHER_CLEARANCE_TICKS = 20;
   public static final double LAUNCHER_CLEARANCE_DISTANCE = 16.0;
   public static final double MIN_LAUNCH_DISTANCE = 400.0;
   private static final double CLIMB_TARGET_FORWARD = 24.0;
   private static final double INITIAL_STRAIGHT_DISTANCE = 200.0;
   private static final double CLIMB_ALTITUDE_MIN = 20.0;
   private static final double CLIMB_ALTITUDE_RANDOM = 31.0;
   private static final double TARGET_ALTITUDE_BUFFER = 8.0;
   private static final double CLIMB_ALTITUDE_RESPONSE_DISTANCE = 18.0;
   private static final double CRUISE_ALTITUDE_RESPONSE_DISTANCE = 40.0;
   public static final int BOOSTER_KICK_TICKS = 15;
   public static final int BOOSTER_BURN_TICKS = 70;
   public static final int MAX_FLIGHT_TICKS = 6000;
   public static final int BOOSTER_TRANSITION_TICKS = 45;
   public static final double BOOSTER_PEAK_SPEED = 5.2;
   public static final double BOOSTER_SUSTAIN_SPEED = 4.2;
   public static final double BOOSTER_ACCEL_STEP = 0.38;
   public static final double BOOSTER_SUSTAIN_STEP = 0.08;
   public static final double BOOSTER_TRANSITION_STEP = 0.08;
   public static final double CRUISE_SPEED_TARGET = 2.95;
   public static final double TERMINAL_SPEED_TARGET = 3.65;
   private static final double MIN_SPEED_STEP = 0.02;
   private static final double MAX_SPEED_STEP = 0.09;
   private static final float CLIMB_PITCH_RATE_LIMIT = 0.85F;
   private static final float CRUISE_PITCH_RATE_LIMIT = 0.28F;
   private static final float TERMINAL_PITCH_RATE_LIMIT = 0.45F;
   private static final float PITCH_RATE_RESPONSE = 0.045F;
   public static final float CLIMB_BANK_LIMIT = 15.0F;
   public static final float CRUISE_BANK_LIMIT = 30.0F;
   public static final float TERMINAL_BANK_LIMIT = 40.0F;
   public static final float BANK_RESPONSE_STEP = 0.4F;
   private static final double CLIMB_LATERAL_SLIP_LIMIT = 0.025;
   private static final double CRUISE_LATERAL_SLIP_LIMIT = 0.075;
   private static final double TERMINAL_LATERAL_SLIP_LIMIT = 0.05;
   private static final double SLIP_BUILD_STEP = 0.0035;
   private static final double SLIP_DECAY_STEP = 0.005;
   private static final double CRUISE_STEER_BLEND = 0.045;
   private static final double TERMINAL_STEER_BLEND = 0.09;
   private static final float MAX_CLIMB_YAW_RATE = 0.45F;
   private static final float MAX_CRUISE_YAW_RATE = 0.38F;
   private static final float MAX_TERMINAL_YAW_RATE = 0.48F;
   private static final float CLIMB_YAW_ACCEL = 0.038F;
   private static final float CRUISE_YAW_ACCEL = 0.03F;
   private static final float TERMINAL_YAW_ACCEL = 0.04F;
   private static final float CLIMB_YAW_DAMPING = 0.018F;
   private static final float CRUISE_YAW_DAMPING = 0.015F;
   private static final float TERMINAL_YAW_DAMPING = 0.02F;
   private static final float YAW_MISMATCH_BRAKE = 0.06F;
   private static final double CLIMB_PHASE_THRESHOLD = 3.0;
   public static final double CRUISE_TERRAIN_CLEARANCE = 100.0;
   public static final double TERMINAL_APPROACH_DISTANCE = 350.0;
   private static final double TERMINAL_HORIZONTAL_THRESHOLD = 14.0;
   private static final double TERMINAL_DISTANCE_THRESHOLD = 1.2;
   private static final float TERMINAL_DIVE_PITCH = 16.0F;
   private static final float TERMINAL_MAX_PITCH = 35.0F;
   private static final double TERMINAL_GROUND_OFFSET = 0.15;
   private static final float TNT_POWER = 4.0F;
   public static final int GUIDANCE_RAMP_TICKS = 45;
   private static final double EXHAUST_REAR_OFFSET = 5.5125;
   private static final double EXHAUST_VERTICAL_OFFSET = 0.36;
   private static final double EXHAUST_SIDE_SPREAD = 0.40499999999999997;
   private static final Vector3f BOOSTER_SMOKE_COLOR = new Vector3f(0.96F, 0.96F, 0.96F);
   private static final DustParticleOptions BOOSTER_SMOKE_PARTICLE = new DustParticleOptions(BOOSTER_SMOKE_COLOR, 2.5F);
   private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   private int mountedLauncherId = -1;
   private UUID mountedLauncherUuid;
   private UUID ownerUUID;
   private boolean dropItemOnRemove = true;
   private boolean detonating;
   private final FlamingoDamageFlight.Hits damageHits = new FlamingoDamageFlight.Hits(this.getDetonationHits());
   private int damageFlightTicks;
   private float damageBankSide = 1.0F;
   private boolean launched;
   private boolean hasTarget;
   private BlockPos targetPos = BlockPos.ZERO;
   private int flightPhase = 0;
   private double cruiseAltitude;
   private double climbWaypointX;
   private double climbWaypointZ;
   private double flightSpeed;
   private double launchOriginX;
   private double launchOriginZ;
   private float launchLockedYaw;
   private float launchLockedPitch = this.getLaunchRailPitch();
   private float bodyRoll;
   private float bodyRollO;
   private float yawRate;
   private float pitchRate;
   private double lateralSlip;
   private int launchTicks;
   @Nullable
   private RailLaunch railLaunch;
   private int stationaryTicks;
   private static final int STATIONARY_UNLOAD_THRESHOLD_TICKS = 200;
   private int lerpSteps;
   private double lerpX;
   private double lerpY;
   private double lerpZ;
   private double motionX;
   private double motionY;
   private double motionZ;
   private double lastServerX;
   private double lastServerY;
   private double lastServerZ;
   private boolean hasLastServerPosition;
   public static final float LAUNCH_STEEP_CLIMB_PITCH = -46.0F;

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 1.6777216E7;
   }

   public Fp5FlamingoEntity(EntityType<? extends Fp5FlamingoEntity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
      this.noPhysics = true;
      this.setNoGravity(true);
      this.launchLockedPitch = this.getLaunchRailPitch();
      this.updateBoundingBox();
   }

   public static Optional<Fp5FlamingoEntity> find(ServerLevel level, UUID flamingoId) {
      if (level != null && flamingoId != null) {
         Entity entity = level.getEntity(flamingoId);
         if (entity == null) {
            Optional<ChunkPos> lastChunk = ShahedLinkData.get(level).lastChunk(flamingoId);
            if (lastChunk.isPresent()) {
               ChunkPos pos = lastChunk.get();
               ShahedBroadcast.requestChunk(level, pos);
               entity = level.getEntity(flamingoId);
            }
         }

         return entity instanceof Fp5FlamingoEntity flamingo && flamingo.isAlive() ? Optional.of(flamingo) : Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_ON_LAUNCHER, false);
      this.entityData.define(DATA_LAUNCHER_ID, -1);
      this.entityData.define(DATA_SERVER_YAW, this.getYRot());
      this.entityData.define(DATA_SERVER_PITCH, this.getXRot());
      this.entityData.define(DATA_SERVER_ROLL, 0.0F);
      this.entityData.define(DATA_LAUNCHED, false);
      this.entityData.define(DATA_BOOSTER_ACTIVE, false);
      this.entityData.define(DATA_TEST_HOVER, false);
      this.entityData.define(DATA_DAMAGE_HITS, 0);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.ownerUUID = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
      this.damageHits.load(tag);
      this.entityData.set(DATA_DAMAGE_HITS, this.damageHits.count());
      this.damageFlightTicks = Math.max(0, tag.getInt("DamageFlightTicks"));
      this.damageBankSide = tag.getFloat("DamageBankSide") < 0.0F ? -1.0F : 1.0F;
      boolean onLauncher = tag.getBoolean("OnLauncher");
      this.entityData.set(DATA_ON_LAUNCHER, onLauncher);
      if (onLauncher && tag.hasUUID("Launcher")) {
         this.mountedLauncherUuid = tag.getUUID("Launcher");
         this.mountedLauncherId = -1;
      } else {
         this.mountedLauncherId = -1;
         this.mountedLauncherUuid = null;
      }

      this.launched = tag.getBoolean("Launched");
      this.hasTarget = tag.getBoolean("HasTarget");
      if (this.hasTarget) {
         this.targetPos = new BlockPos(tag.getInt("TargetX"), tag.getInt("TargetY"), tag.getInt("TargetZ"));
      } else {
         this.targetPos = BlockPos.ZERO;
      }

      this.flightPhase = tag.getInt("FlightPhase");
      this.cruiseAltitude = tag.getDouble("CruiseAltitude");
      this.climbWaypointX = tag.getDouble("ClimbWaypointX");
      this.climbWaypointZ = tag.getDouble("ClimbWaypointZ");
      this.flightSpeed = tag.getDouble("FlightSpeed");
      this.launchOriginX = tag.getDouble("LaunchOriginX");
      this.launchOriginZ = tag.getDouble("LaunchOriginZ");
      this.launchLockedYaw = tag.getFloat("LaunchLockedYaw");
      if (tag.contains("LaunchLockedPitch")) {
         this.launchLockedPitch = tag.getFloat("LaunchLockedPitch");
      } else {
         this.launchLockedPitch = this.getLaunchRailPitch();
      }

      this.bodyRoll = tag.getFloat("BodyRoll");
      this.bodyRollO = this.bodyRoll;
      this.yawRate = tag.getFloat("YawRate");
      this.launchTicks = tag.getInt("LaunchTicks");
      this.pitchRate = tag.getFloat("PitchRate");
      this.lateralSlip = tag.getDouble("LateralSlip");
      this.entityData.set(DATA_LAUNCHED, this.launched);
      this.entityData.set(DATA_BOOSTER_ACTIVE, this.launched && !this.isDamaged() && this.launchTicks <= 70);
      if (this.isOnLauncher()) {
         this.noPhysics = true;
         this.setNoGravity(true);
         this.setDeltaMovement(Vec3.ZERO);
      } else if (this.launched) {
         this.noPhysics = !this.isDamaged() && this.launchTicks <= 20;
         this.setNoGravity(true);
      }

      this.updateBoundingBox();
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ownerUUID != null) {
         tag.putUUID("Owner", this.ownerUUID);
      }

      this.damageHits.save(tag);
      tag.putInt("DamageFlightTicks", this.damageFlightTicks);
      tag.putFloat("DamageBankSide", this.damageBankSide);
      tag.putBoolean("OnLauncher", this.isOnLauncher());
      if (this.mountedLauncherUuid != null) {
         tag.putUUID("Launcher", this.mountedLauncherUuid);
      }

      tag.putBoolean("Launched", this.launched);
      tag.putBoolean("HasTarget", this.hasTarget);
      if (this.hasTarget) {
         tag.putInt("TargetX", this.targetPos.getX());
         tag.putInt("TargetY", this.targetPos.getY());
         tag.putInt("TargetZ", this.targetPos.getZ());
      }

      tag.putInt("FlightPhase", this.flightPhase);
      tag.putDouble("CruiseAltitude", this.cruiseAltitude);
      tag.putDouble("ClimbWaypointX", this.climbWaypointX);
      tag.putDouble("ClimbWaypointZ", this.climbWaypointZ);
      tag.putDouble("FlightSpeed", this.flightSpeed);
      tag.putDouble("LaunchOriginX", this.launchOriginX);
      tag.putDouble("LaunchOriginZ", this.launchOriginZ);
      tag.putFloat("LaunchLockedYaw", this.launchLockedYaw);
      tag.putFloat("LaunchLockedPitch", this.launchLockedPitch);
      tag.putFloat("BodyRoll", this.bodyRoll);
      tag.putFloat("YawRate", this.yawRate);
      tag.putInt("LaunchTicks", this.launchTicks);
      tag.putFloat("PitchRate", this.pitchRate);
      tag.putDouble("LateralSlip", this.lateralSlip);
   }

   public void tick() {
      super.tick();
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
      this.bodyRollO = this.bodyRoll;
      if (this.level().isClientSide()) {
         this.handleClientSync();
         this.bodyRoll = (Float)this.entityData.get(DATA_SERVER_ROLL);
         if (this.isLaunched()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Fp5ClientVfx.tick(this));
         }
      }

      if (this.isOnLauncher()) {
         this.setDeltaMovement(Vec3.ZERO);
         Fp5LauncherEntity launcher = this.resolveLauncher();
         if (launcher != null) {
            this.keepMountedOnLauncher(launcher);
         } else if (!this.level().isClientSide()) {
            this.dropAsItem();
            this.dropItemOnRemove = false;
            this.discard();
            return;
         }

         if (!this.level().isClientSide()) {
            this.handleClientSync();
            if (this.level() instanceof ServerLevel serverLevel) {
               ShahedLinkData.get(serverLevel).updateChunk(this.getUUID(), this.chunkPosition());
               ChunkLoadManager.ensureChunksLoaded(serverLevel, this.getId(), this.chunkPosition(), 1);
            }
         }

         this.updateBoundingBox();
         this.broadcastGhostState();
      } else {
         if (this.isTestHover() && !this.level().isClientSide()) {
            if (this.testHoverPos == null) {
               this.testHoverPos = this.position();
            }

            this.setPos(this.testHoverPos.x, this.testHoverPos.y, this.testHoverPos.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.setNoGravity(true);
            this.flightSpeed = this.getCruiseSpeedTarget();
         }

         if (!this.level().isClientSide()) {
            boolean hasMovement = this.getDeltaMovement().lengthSqr() > 4.0E-4;
            boolean activeFlight = this.launched || this.hasTarget;
            if (!hasMovement && !activeFlight) {
               this.stationaryTicks++;
            } else {
               this.stationaryTicks = 0;
            }

            if (this.level() instanceof ServerLevel serverLevel) {
               ShahedLinkData.get(serverLevel).updateChunk(this.getUUID(), this.chunkPosition());
               if (this.stationaryTicks < 200) {
                  ChunkLoadManager.ensureChunksLoaded(serverLevel, this.getId(), this.chunkPosition(), 3);
               } else {
                  ChunkLoadManager.releaseChunks(serverLevel, this.getId());
               }
            }
         }

         if (!this.level().isClientSide() && this.launched) {
            if (!this.isTestHover()) {
               this.tickAutopilot();
            }

            this.handleClientSync();
         }

         this.updateBoundingBox();
         this.broadcastGhostState();
      }
   }

   private void broadcastGhostState() {
      if (!this.level().isClientSide() && (this.launched || this.tickCount % 10 == 0) && this.level() instanceof ServerLevel serverLevel) {
         Fp5GhostUpdatePacket packet = new Fp5GhostUpdatePacket(
            this.getUUID(),
            this.getX(),
            this.getY(),
            this.getZ(),
            this.getYRot(),
            this.getXRot(),
            this.bodyRoll,
            this.isOnLauncher(),
            this.launched,
            this.isBoosterActive(),
            false,
            this.getDamageHits(),
            this instanceof Geran5Entity,
            this.getDamageVariant()
         );

         for (ServerPlayer player : serverLevel.players()) {
            double distSqr = player.distanceToSqr(this);
            if (distSqr <= 1.6777216E7 && (distSqr <= 262144.0 || !this.launched || this.tickCount % 5 < 2)) {
               FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
         }
      }
   }

   private void broadcastGhostRemoval(ServerLevel serverLevel) {
      Fp5GhostUpdatePacket packet = new Fp5GhostUpdatePacket(
         this.getUUID(),
         this.getX(),
         this.getY(),
         this.getZ(),
         this.getYRot(),
         this.getXRot(),
         this.bodyRoll,
         this.isOnLauncher(),
         this.launched,
         this.isBoosterActive(),
         true,
         this.getDamageHits(),
         this instanceof Geran5Entity,
         this.getDamageVariant()
      );

      for (ServerPlayer player : serverLevel.players()) {
         if (player.distanceToSqr(this) <= 1.6777216E7) {
            FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> player), packet);
         }
      }
   }

   public void applyClientGhostState(
      double x, double y, double z, float yaw, float pitch, float roll, boolean onLauncher, boolean launched, boolean booster, int hits
   ) {
      this.setPos(x, y, z);
      this.xo = x;
      this.yo = y;
      this.zo = z;
      this.setRot(yaw, pitch);
      this.yRotO = yaw;
      this.xRotO = pitch;
      this.bodyRoll = roll;
      this.bodyRollO = roll;
      this.entityData.set(DATA_ON_LAUNCHER, onLauncher);
      this.entityData.set(DATA_LAUNCHED, launched);
      this.entityData.set(DATA_BOOSTER_ACTIVE, booster);
      this.entityData.set(DATA_DAMAGE_HITS, Mth.clamp(hits, 0, this.getDetonationHits()));
      this.updateBoundingBox();
   }

   public void lerpTo(double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport) {
      if (!this.isOnLauncher()) {
         if (teleport) {
            this.setPos(x, y, z);
            this.setOldPosAndRot();
            this.lerpSteps = 0;
            this.motionX = 0.0;
            this.motionY = 0.0;
            this.motionZ = 0.0;
            this.lastServerX = x;
            this.lastServerY = y;
            this.lastServerZ = z;
            this.hasLastServerPosition = true;
         } else {
            double sampleMotionX = x - (this.hasLastServerPosition ? this.lastServerX : this.getX());
            double sampleMotionY = y - (this.hasLastServerPosition ? this.lastServerY : this.getY());
            double sampleMotionZ = z - (this.hasLastServerPosition ? this.lastServerZ : this.getZ());
            Vec3 sampleDisplacement = new Vec3(sampleMotionX, sampleMotionY, sampleMotionZ);
            if (sampleDisplacement.lengthSqr() > 1.0E-6) {
               Vec3 perTick = ClientFlightSmoothing.packetVelocity(sampleDisplacement, new Vec3(this.motionX, this.motionY, this.motionZ));
               this.motionX = perTick.x;
               this.motionY = perTick.y;
               this.motionZ = perTick.z;
            }

            this.lastServerX = x;
            this.lastServerY = y;
            this.lastServerZ = z;
            this.hasLastServerPosition = true;
            this.lerpX = x;
            this.lerpY = y;
            this.lerpZ = z;
            this.lerpSteps = 1;
         }
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (held.getItem() instanceof MonitorItem) {
         if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
         } else {
            if (player instanceof ServerPlayer serverPlayer) {
               MonitorItem.linkAndOpenFp5Monitor(serverPlayer, held, this);
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide());
         }
      } else if (!this.level().isClientSide() && !this.canAccess(player)) {
         return InteractionResult.FAIL;
      } else if (!this.isOnLauncher()) {
         return InteractionResult.PASS;
      } else if (this.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         Fp5LauncherEntity launcher = this.resolveLauncher();
         return launcher != null ? launcher.interact(player, hand) : InteractionResult.FAIL;
      }
   }

   public boolean isTestHover() {
      return (Boolean)this.entityData.get(DATA_TEST_HOVER);
   }

   public void setTestHover(boolean hover) {
      this.entityData.set(DATA_TEST_HOVER, hover);
      if (hover) {
         this.testHoverPos = this.position();
         this.setNoGravity(true);
         this.setDeltaMovement(Vec3.ZERO);
         this.launched = true;
         this.hasTarget = true;
         this.targetPos = this.blockPosition().below(60);
         this.entityData.set(DATA_LAUNCHED, true);
         this.entityData.set(DATA_BOOSTER_ACTIVE, false);
         this.flightSpeed = this.getCruiseSpeedTarget();
         this.flightPhase = 2;
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && this.isAlive() && !this.detonating && !this.isInvulnerableTo(source)) {
         Entity direct = source.getDirectEntity();
         if (direct == null
            && source.getEntity() == null
            && !source.is(DamageTypes.GENERIC)
            && !source.is(DamageTypeTags.IS_PROJECTILE)
            && !source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
         } else {
            UUID projectile = this.damageProjectileId(source, direct);
            if (!this.damageHits.accept(amount, projectile)) {
               return false;
            } else {
               this.entityData.set(DATA_DAMAGE_HITS, this.damageHits.count());
               Vec3 impact = this.damageImpactPosition(source);
               this.onDamageAccepted(impact);
               this.updateBoundingBox();
               if (this.damageHits.count() < this.getDetonationHits()) {
                  if (this.damageHits.count() == 1) {
                     Vec3 right = Vec3.directionFromRotation(0.0F, this.getYRot() + 180.0F + 90.0F);
                     this.damageBankSide = impact.subtract(this.position()).dot(right) < 0.0 ? -1.0F : 1.0F;
                     this.damageFlightTicks = 0;
                  }

                  this.entityData.set(DATA_BOOSTER_ACTIVE, false);
                  if (this.isTestHover()) {
                     this.setTestHover(false);
                  }

                  if (this.launched && !this.isOnLauncher()) {
                     this.noPhysics = false;
                  }

                  return true;
               } else {
                  boolean mounted = this.isOnLauncher();
                  if (mounted) {
                     Fp5LauncherEntity launcher = this.resolveLauncher();
                     if (launcher != null) {
                        launcher.onStoredFlamingoRemoved(this);
                     }
                  }

                  this.detonate(this.position(), mounted ? null : Vec3.ZERO);
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
         ChunkLoadManager.releaseChunks(serverLevel, this.getId());
         if (reason.shouldDestroy()) {
            ShahedLinkData.get(serverLevel).forget(this.getUUID());
         }
      }

      if (!this.level().isClientSide && reason.shouldDestroy() && this.dropItemOnRemove) {
         if (this.level() instanceof ServerLevel serverLevelx) {
            this.broadcastGhostRemoval(serverLevelx);
         }

         Fp5LauncherEntity launcher = this.resolveLauncher();
         if (launcher != null) {
            launcher.onStoredFlamingoRemoved(this);
         }

         this.dropAsItem();
         this.dropItemOnRemove = false;
      }

      super.remove(reason);
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isAttackable() {
      return true;
   }

   protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
   }

   public boolean isOnLauncher() {
      return (Boolean)this.entityData.get(DATA_ON_LAUNCHER);
   }

   public boolean isLaunched() {
      return (Boolean)this.entityData.get(DATA_LAUNCHED);
   }

   public boolean isBoosterActive() {
      return (Boolean)this.entityData.get(DATA_BOOSTER_ACTIVE);
   }

   public int getDamageHits() {
      return (Integer)this.entityData.get(DATA_DAMAGE_HITS);
   }

   public boolean isDamaged() {
      return this.getDamageHits() > 0;
   }

   public UUID getLauncherUuid() {
      return this.mountedLauncherUuid;
   }

   public BlockPos getMonitorTarget() {
      return this.hasTarget ? this.targetPos : this.blockPosition();
   }

   public void setMonitorTarget(BlockPos target) {
      if (!this.launched && target != null) {
         this.targetPos = target.immutable();
         this.hasTarget = true;
      }
   }

   public void detonateMounted() {
      if (!this.level().isClientSide() && this.isOnLauncher() && this.isAlive()) {
         this.detonate(this.position());
      }
   }

   public void mountLauncher(Fp5LauncherEntity launcher) {
      this.mountedLauncherId = launcher.getId();
      this.mountedLauncherUuid = launcher.getUUID();
      this.entityData.set(DATA_ON_LAUNCHER, true);
      this.entityData.set(DATA_LAUNCHER_ID, launcher.getId());
      this.entityData.set(DATA_LAUNCHED, false);
      this.entityData.set(DATA_BOOSTER_ACTIVE, false);
      this.launched = false;
      this.hasTarget = false;
      this.targetPos = BlockPos.ZERO;
      this.flightPhase = 0;
      this.cruiseAltitude = 0.0;
      this.climbWaypointX = 0.0;
      this.climbWaypointZ = 0.0;
      this.flightSpeed = 0.0;
      this.launchOriginX = this.getX();
      this.launchOriginZ = this.getZ();
      this.launchLockedYaw = this.getYRot();
      this.launchLockedPitch = this.getLaunchRailPitch();
      this.bodyRoll = 0.0F;
      this.bodyRollO = 0.0F;
      this.yawRate = 0.0F;
      this.pitchRate = 0.0F;
      this.lateralSlip = 0.0;
      this.launchTicks = 0;
      this.railLaunch = null;
      this.keepMountedOnLauncher(launcher);
      this.handleClientSync();
   }

   public boolean launchToCoordinates(BlockPos targetPos) {
      if (!this.level().isClientSide() && this.isAlive() && !this.launched && !this.isDamaged() && this.isOnLauncher() && targetPos != null) {
         double dx = targetPos.getX() + 0.5 - this.getX();
         double dz = targetPos.getZ() + 0.5 - this.getZ();
         if (dx * dx + dz * dz < 160000.0) {
            return false;
         } else {
            Fp5LauncherEntity launcher = this.resolveLauncher();
            if (launcher != null) {
               launcher.onStoredFlamingoRemoved(this);
            }

            this.entityData.set(DATA_ON_LAUNCHER, false);
            this.entityData.set(DATA_LAUNCHER_ID, -1);
            this.entityData.set(DATA_LAUNCHED, true);
            this.entityData.set(DATA_BOOSTER_ACTIVE, !this.isDamaged());
            this.mountedLauncherId = -1;
            this.mountedLauncherUuid = null;
            this.launched = true;
            this.hasTarget = true;
            this.targetPos = targetPos.immutable();
            this.launchOriginX = this.getX();
            this.launchOriginZ = this.getZ();
            this.launchLockedYaw = this.getYRot();
            this.launchLockedPitch = this.getLaunchRailPitch();
            this.bodyRoll = 0.0F;
            this.bodyRollO = 0.0F;
            this.yawRate = 0.0F;
            this.pitchRate = 0.0F;
            this.lateralSlip = 0.0;
            this.launchTicks = 0;
            this.railLaunch = new RailLaunch(
               this.launchLockedYaw + 180.0F, this.getLaunchRailPitch(), this.getRailRunLength(), this.getBoosterThrust(), this.getBoosterSpeedTarget(true), 70
            );
            double currentGroundY = this.sampleSurfaceY(this.getX(), this.getZ());
            this.flightPhase = 1;
            this.cruiseAltitude = currentGroundY + 100.0;
            Vec3 launchDirection = this.getCourseDirection();
            this.climbWaypointX = this.getX() + launchDirection.x * 24.0;
            this.climbWaypointZ = this.getZ() + launchDirection.z * 24.0;
            this.flightSpeed = 0.3;
            this.noPhysics = true;
            this.setNoGravity(true);
            this.setDeltaMovement(Vec3.ZERO);
            if (this.getLaunchSoundVolume() > 0.0F) {
               this.level()
                  .playSound(
                     null, this.getX(), this.getY(), this.getZ(), this.getLaunchSound(), SoundSource.NEUTRAL, this.getLaunchSoundVolume(), 1.0F
                  );
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public boolean assignOwner(ServerPlayer player) {
      if (player != null && !player.isSpectator() && this.canAccess(player)) {
         this.ownerUUID = player.getUUID();
         if (this.level() instanceof ServerLevel serverLevel) {
            ShahedLinkData.get(serverLevel).link(this.getUUID(), this.ownerUUID);
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean canAccess(Player player) {
      return player != null && (this.ownerUUID == null || this.ownerUUID.equals(player.getUUID()));
   }

   public Optional<UUID> getOwnerUUID() {
      return Optional.ofNullable(this.ownerUUID);
   }

   public void onClientRemoval() {
      super.onClientRemoval();
      if (this.level().isClientSide()) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Fp5ClientVfx.remove(this.getUUID()));
      }
   }

   public ItemStack createItemStack() {
      return new ItemStack((ItemLike)FullfudRegistries.FP5_FLAMINGO_ITEM.get());
   }

   protected int getDetonationHits() {
      return 3;
   }

   protected UUID damageProjectileId(DamageSource source, Entity direct) {
      return direct == null
            || direct == this
            || direct instanceof LivingEntity
            || direct == source.getEntity() && !(direct instanceof Projectile) && !source.is(DamageTypeTags.IS_PROJECTILE)
         ? null
         : direct.getUUID();
   }

   protected Vec3 damageImpactPosition(DamageSource source) {
      Vec3 position = source.getSourcePosition();
      return position == null ? this.position() : position;
   }

   protected void onDamageAccepted(Vec3 impact) {
   }

   public int getDamageVariant() {
      return this.getDamageHits();
   }

   public void applyClientDamageVariant(int variant) {
   }

   public void restoreItemDamage(ItemStack stack) {
   }

   protected final void saveDamageState(CompoundTag tag) {
      this.damageHits.save(tag);
   }

   protected final void loadDamageState(CompoundTag tag) {
      this.damageHits.load(tag);
      this.entityData.set(DATA_DAMAGE_HITS, this.damageHits.count());
   }

   public float getLaunchSoundVolume() {
      return 5.0F;
   }

   protected SoundEvent getLaunchSound() {
      return (SoundEvent)FullfudRegistries.FP5_LAUNCH_BOOST.get();
   }

   public float getEngineSoundGain(boolean booster) {
      return 1.0F;
   }

   public SoundEvent getBoosterLoopSound() {
      return (SoundEvent)FullfudRegistries.FP5_BOOSTER_LOOP.get();
   }

   public SoundEvent getInletLoopSound() {
      return (SoundEvent)FullfudRegistries.FP5_CRUISE_WHISTLE.get();
   }

   public SoundEvent getExhaustLoopSound() {
      return (SoundEvent)FullfudRegistries.FP5_CRUISE_RUMBLE.get();
   }

   public SoundEvent getAirframeLoopSound() {
      return (SoundEvent)FullfudRegistries.FP5_FLYBY.get();
   }

   public float getSoundRangeScale() {
      return 1.0F;
   }

   public float getFlybySoundVolume() {
      return 1.4F;
   }

   protected Vec3 stepDamageFlight(Vec3 velocity) {
      return FlamingoDamageFlight.step(velocity, this.getDamageHits());
   }

   protected float damageFlightRoll(int ticks, float side) {
      return FlamingoDamageFlight.roll(this.getDamageHits(), ticks, side);
   }

   public float getModelScale() {
      return 2.25F;
   }

   public float getModelBasePitch() {
      return 12.5F;
   }

   public float getLaunchRailPitch() {
      return -12.5F;
   }

   protected double getLauncherMountHeight() {
      return 0.0;
   }

   protected double getLauncherMountForwardOffset() {
      return 0.33749999999999997;
   }

   public Vec3 getNozzleModelPosition(boolean booster) {
      double markerY = booster ? 16.75687 : 30.75687;
      double markerZ = booster ? 20.03455 : 42.53455;
      double angle = Math.toRadians(12.5);
      double y = markerY - 22.56254;
      double z = markerZ - 13.02244;
      return new Vec3(0.0, (22.56254 + y * Math.cos(angle) - z * Math.sin(angle)) / 16.0, -(13.02244 + y * Math.sin(angle) + z * Math.cos(angle)) / 16.0);
   }

   public float getExhaustScale(boolean booster) {
      return 1.0F;
   }

   public Vec3 getNozzleModelForward() {
      double pitch = Math.toRadians(this.getModelBasePitch());
      return new Vec3(0.0, Math.sin(pitch), Math.cos(pitch));
   }

   public Vec3 getNozzleModelForward(boolean booster) {
      return this.getNozzleModelForward();
   }

   public Vec3 getWingModelPosition(boolean left, boolean debris) {
      return new Vec3((left ? 1.0 : -1.0) * (debris ? 1.05 : 0.4), 0.35, debris ? 0.06666666666666667 : 0.1);
   }

   public Component getMonitorTitle() {
      return Component.translatable("menu.fullfud.fp5_monitor");
   }

   public void suppressItemDrop() {
      this.dropItemOnRemove = false;
   }

   private void keepMountedOnLauncher(Fp5LauncherEntity launcher) {
      this.noPhysics = true;
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      this.bodyRoll = 0.0F;
      this.bodyRollO = 0.0F;
      this.yawRate = 0.0F;
      this.pitchRate = 0.0F;
      this.lateralSlip = 0.0;
      this.launchTicks = 0;
      this.updateLauncherPose(launcher);
   }

   private void handleClientSync() {
      if (this.level() instanceof ServerLevel) {
         this.entityData.set(DATA_SERVER_YAW, this.getYRot());
         this.entityData.set(DATA_SERVER_PITCH, this.getXRot());
         this.entityData.set(DATA_SERVER_ROLL, this.bodyRoll);
         this.entityData.set(DATA_LAUNCHED, this.launched);
         this.entityData.set(DATA_BOOSTER_ACTIVE, this.launched && !this.isTestHover() && this.launchTicks <= 70);
      } else if (this.isOnLauncher()) {
         Fp5LauncherEntity launcher = this.resolveLauncher();
         if (launcher != null) {
            this.updateLauncherPose(launcher);
         } else {
            float serverYaw = (Float)this.entityData.get(DATA_SERVER_YAW);
            float serverPitch = (Float)this.entityData.get(DATA_SERVER_PITCH);
            this.setYRot(serverYaw);
            this.setXRot(serverPitch);
            this.setYBodyRot(serverYaw);
            this.setYHeadRot(serverYaw);
            this.setOldPosAndRot();
         }

         this.bodyRoll = 0.0F;
         this.bodyRollO = 0.0F;
         this.lerpSteps = 0;
      } else {
         float targetYaw = (Float)this.entityData.get(DATA_SERVER_YAW);
         float targetPitch = (Float)this.entityData.get(DATA_SERVER_PITCH);
         float diffY = Mth.wrapDegrees(targetYaw - this.getYRot());
         float diffX = Mth.wrapDegrees(targetPitch - this.getXRot());
         if (!(Math.abs(diffY) > 90.0F) && !(Math.abs(diffX) > 90.0F)) {
            this.setYRot(this.getYRot() + diffY * 0.45F);
            this.setXRot(this.getXRot() + diffX * 0.45F);
         } else {
            this.setYRot(targetYaw);
            this.setXRot(targetPitch);
         }

         this.setYBodyRot(this.getYRot());
         this.setYHeadRot(this.getYRot());
         if (this.isControlledByLocalInstance()) {
            this.lerpSteps = 0;
            this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
         } else {
            boolean receivedPacket = this.lerpSteps > 0;
            this.lerpSteps = 0;
            if (this.hasLastServerPosition) {
               Vec3 latest = new Vec3(this.lerpX, this.lerpY, this.lerpZ);
               if (!this.isLaunched()) {
                  if (receivedPacket) {
                     this.setPos(latest.x, latest.y, latest.z);
                  }
               } else {
                  Vec3 current = this.position();
                  Vec3 next = ClientFlightSmoothing.advance(current, latest, new Vec3(this.motionX, this.motionY, this.motionZ), receivedPacket);
                  if (!(next.distanceToSqr(current) <= 1.0E-8)) {
                     Vec3 visible = next;
                     if (!this.isBoosterActive() && next.distanceToSqr(latest) > 1.0E-6) {
                        BlockHitResult hit = this.level().clip(new ClipContext(current, next, Block.COLLIDER, Fluid.NONE, this));
                        if (hit.getType() != Type.MISS) {
                           visible = hit.getLocation();
                        }
                     }

                     this.setPos(visible.x, visible.y, visible.z);
                  }
               }
            }
         }
      }
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (this.level().isClientSide() && (DATA_SERVER_YAW.equals(key) || DATA_SERVER_PITCH.equals(key)) && this.isOnLauncher()) {
         float sy = (Float)this.entityData.get(DATA_SERVER_YAW);
         float sp = (Float)this.entityData.get(DATA_SERVER_PITCH);
         this.setYRot(sy);
         this.setXRot(sp);
         this.setYBodyRot(sy);
         this.setYHeadRot(sy);
         this.yRotO = sy;
         this.xRotO = sp;
      }
   }

   private Fp5LauncherEntity resolveLauncher() {
      int syncedLauncherId = (Integer)this.entityData.get(DATA_LAUNCHER_ID);
      if (syncedLauncherId > 0 && this.level().getEntity(syncedLauncherId) instanceof Fp5LauncherEntity launcher && launcher.isAlive()) {
         this.mountedLauncherId = syncedLauncherId;
         return launcher;
      } else {
         if (this.mountedLauncherId > 0) {
            if (this.level().getEntity(this.mountedLauncherId) instanceof Fp5LauncherEntity launcher && launcher.isAlive()) {
               return launcher;
            }

            this.mountedLauncherId = -1;
         }

         if (this.mountedLauncherUuid != null && this.level() instanceof ServerLevel serverLevel) {
            if (serverLevel.getEntity(this.mountedLauncherUuid) instanceof Fp5LauncherEntity launcher && launcher.isAlive()) {
               this.mountedLauncherId = launcher.getId();
               return launcher;
            }

            this.mountedLauncherUuid = null;
         }

         return null;
      }
   }

   private void updateLauncherPose(Fp5LauncherEntity launcher) {
      float yaw = launcher.getYRot();
      Vec3 forward = Vec3.directionFromRotation(0.0F, yaw).normalize();
      Vec3 anchor = launcher.position().add(0.0, this.getLauncherMountHeight(), 0.0).add(forward.scale(this.getLauncherMountForwardOffset()));
      this.setPos(anchor.x, anchor.y, anchor.z);
      this.setCourseOrientation(yaw, this.getLaunchRailPitch());
      this.setOldPosAndRot();
      this.lerpSteps = 0;
   }

   private void tickAutopilot() {
      boolean damaged = this.isDamaged();
      if (!this.hasTarget && !this.isTestHover() && !damaged) {
         this.launched = false;
         this.entityData.set(DATA_LAUNCHED, false);
         this.entityData.set(DATA_BOOSTER_ACTIVE, false);
         this.flightPhase = 0;
         this.setDeltaMovement(Vec3.ZERO);
         this.yawRate = 0.0F;
         this.pitchRate = 0.0F;
         this.lateralSlip = 0.0;
         this.launchTicks = 0;
         this.railLaunch = null;
      } else {
         this.launchTicks++;
         if (!damaged && this.launchTicks >= 6000) {
            this.detonate(this.position(), Vec3.ZERO);
         } else {
            boolean boosterActive = !damaged && this.launchTicks <= 70;
            if ((Boolean)this.entityData.get(DATA_BOOSTER_ACTIVE) != boosterActive) {
               this.entityData.set(DATA_BOOSTER_ACTIVE, boosterActive);
            }

            if (!(Boolean)this.entityData.get(DATA_LAUNCHED)) {
               this.entityData.set(DATA_LAUNCHED, true);
            }

            if (!damaged && this.launchTicks <= 20) {
               this.noPhysics = true;
            } else {
               this.noPhysics = false;
            }

            Vec3 currentPos = this.position();
            Vec3 impactTarget = damaged ? currentPos : this.resolveImpactPoint();
            Vec3 phaseTarget = this.resolvePhaseTarget(impactTarget);
            Vec3 flightMotion = damaged ? this.computeDamageFlightMotion() : this.computeFlightMotion(currentPos, phaseTarget, impactTarget);
            this.spawnExhaustParticles();
            if (damaged || this.launchTicks > 20) {
               double distFromOriginSqr = currentPos.distanceToSqr(this.launchOriginX, currentPos.y, this.launchOriginZ);
               if (damaged || distFromOriginSqr >= 256.0) {
                  HitResult blockHit = this.level()
                     .clip(new ClipContext(currentPos, currentPos.add(flightMotion), Block.COLLIDER, Fluid.NONE, this));
                  if (blockHit.getType() != Type.MISS) {
                     Direction hitDir = ((BlockHitResult)blockHit).getDirection();
                     this.detonate(blockHit.getLocation(), new Vec3(hitDir.getStepX(), hitDir.getStepY(), hitDir.getStepZ()));
                     return;
                  }
               }

               Vec3 nextPos = currentPos.add(flightMotion);
               AABB sweptArea = this.getBoundingBox().expandTowards(flightMotion).inflate(1.0);
               List<Entity> candidates = this.level()
                  .getEntities(this, sweptArea, entity -> !(entity instanceof Projectile) && !entity.isSpectator() && entity.isPickable() && !entity.isPassengerOfSameVehicle(this));
               Entity closestHitEntity = null;
               Vec3 closestHitPos = null;
               double closestDistanceSq = Double.MAX_VALUE;

               for (Entity candidate : candidates) {
                  if (!(candidate instanceof Fp5LauncherEntity) || !(distFromOriginSqr < 256.0)) {
                     AABB candidateAabb = candidate.getBoundingBox().inflate(0.3);
                     Optional<Vec3> clip = candidateAabb.clip(currentPos, nextPos);
                     if (clip.isPresent()) {
                        double distSq = currentPos.distanceToSqr(clip.get());
                        if (distSq < closestDistanceSq) {
                           closestDistanceSq = distSq;
                           closestHitEntity = candidate;
                           closestHitPos = clip.get();
                        }
                     }
                  }
               }

               if (closestHitEntity != null && closestHitPos != null) {
                  if (DroneExplosionEffects.isSuperbWarfareVehicle(closestHitEntity) || DroneExplosionEffects.isMtsVehicle(closestHitEntity)) {
                     DroneExplosionEffects.applyDirectImpactVehicleDamage((ServerLevel)this.level(), this, null, closestHitEntity, 4500.0F);
                  }

                  this.detonate(closestHitPos, null);
                  return;
               }
            }

            this.move(MoverType.SELF, flightMotion);
            this.setDeltaMovement(flightMotion);
            if (damaged || this.launchTicks > 20) {
               if (this.horizontalCollision || this.verticalCollision || this.minorHorizontalCollision) {
                  Vec3 impactNormal = this.verticalCollision
                     ? (flightMotion.y < 0.0 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(0.0, -1.0, 0.0))
                     : (flightMotion.lengthSqr() > 1.0E-4 ? flightMotion.normalize().scale(-1.0) : new Vec3(0.0, 1.0, 0.0));
                  this.detonate(this.position(), impactNormal);
                  return;
               }

               double movedDistSq = this.position().distanceToSqr(currentPos);
               if (flightMotion.lengthSqr() > 0.25 && movedDistSq < 0.04) {
                  this.detonate(this.position(), new Vec3(0.0, 1.0, 0.0));
                  return;
               }
            }

            if (!damaged) {
               this.advanceFlightPhase(impactTarget);
            }

            if (!damaged && this.position().distanceTo(impactTarget) <= 1.2) {
               this.detonate(this.position(), null);
            } else if (this.getY() <= this.level().getMinBuildHeight() + 1) {
               this.detonate(this.position(), new Vec3(0.0, 1.0, 0.0));
            }
         }
      }
   }

   private Vec3 computeDamageFlightMotion() {
      Vec3 velocity = this.stepDamageFlight(this.getDeltaMovement());
      this.damageFlightTicks++;
      float desiredPitch = FlamingoDamageFlight.pitch(velocity);
      float nextPitch = Mth.approachDegrees(this.getCoursePitch(), desiredPitch, 1.0F);
      float yaw = velocity.horizontalDistanceSqr() > 1.0E-6
         ? Mth.wrapDegrees((float)(-Math.toDegrees(Math.atan2(velocity.x, velocity.z))) + 180.0F)
         : this.getYRot();
      this.setCourseOrientation(yaw, nextPitch);
      this.bodyRoll = Mth.approachDegrees(this.bodyRoll, this.damageFlightRoll(this.damageFlightTicks, this.damageBankSide), 0.45F);
      this.flightSpeed = velocity.length();
      this.yawRate = 0.0F;
      this.pitchRate = 0.0F;
      this.lateralSlip = 0.0;
      return velocity;
   }

   private Vec3 resolvePhaseTarget(Vec3 impactTarget) {
      if (!this.hasTarget) {
         return this.position();
      } else {
         return switch (this.flightPhase) {
            case 1 -> new Vec3(this.climbWaypointX, this.cruiseAltitude, this.climbWaypointZ);
            case 2 -> new Vec3(this.targetPos.getX() + 0.5, this.cruiseAltitude, this.targetPos.getZ() + 0.5);
            case 3 -> impactTarget;
            default -> this.position();
         };
      }
   }

   private Vec3 resolveImpactPoint() {
      double targetX = this.targetPos.getX() + 0.5;
      double targetZ = this.targetPos.getZ() + 0.5;
      return new Vec3(targetX, this.sampleSurfaceY(targetX, targetZ), targetZ);
   }

   private Vec3 computeFlightMotion(Vec3 currentPos, Vec3 phaseTarget, Vec3 impactTarget) {
      if (this.isLaunchTurnLocked()) {
         return this.stepRailLaunch();
      } else {
         this.railLaunch = null;
         Vec3 delta = phaseTarget.subtract(currentPos);
         float targetYaw = Mth.wrapDegrees((float)(-(Mth.atan2(delta.x, delta.z) * 180.0F / (float)Math.PI)) + 180.0F);

         float desiredPitch = switch (this.flightPhase) {
            case 1 -> this.computeAltitudeHoldPitch(this.cruiseAltitude - currentPos.y, 18.0, 30.0F);
            case 3 -> this.computeTerminalPitch(currentPos, impactTarget);
            default -> this.computeAltitudeHoldPitch(this.cruiseAltitude - currentPos.y, 40.0, 12.0F);
         };
         float currentYaw = this.getYRot();
         float currentCoursePitch = this.getCoursePitch();
         float turnAuthority = this.flightPhase == 3 ? 1.0F : this.getTurnAuthority();

         float pitchRateLimit = switch (this.flightPhase) {
            case 1 -> 0.85F;
            case 3 -> 0.45F;
            default -> 0.28F;
         };

         float bankLimit = switch (this.flightPhase) {
            case 1 -> 15.0F;
            case 3 -> 40.0F;
            default -> 30.0F;
         };
         float yawError = Mth.wrapDegrees(targetYaw - currentYaw);
         float effectiveBankLimit = this.flightPhase == 3 ? bankLimit : bankLimit * turnAuthority;
         float targetBank = Mth.clamp(yawError * 0.5F, -effectiveBankLimit, effectiveBankLimit);
         float nextRoll = (float)approachValue(this.bodyRoll, targetBank, 0.4F);

         float maxYawRate = switch (this.flightPhase) {
            case 1 -> 0.45F;
            case 3 -> 0.48F;
            default -> 0.38F;
         };

         float yawAccelGain = switch (this.flightPhase) {
            case 1 -> 0.038F;
            case 3 -> 0.04F;
            default -> 0.03F;
         };

         float yawDamping = switch (this.flightPhase) {
            case 1 -> 0.018F;
            case 3 -> 0.02F;
            default -> 0.015F;
         };
         float yawAcceleration = (float)(
            Math.sin(Math.toRadians(nextRoll)) * yawAccelGain * Mth.clamp(this.flightSpeed / this.getCruiseSpeedTarget(), 0.45, 1.2) * turnAuthority
         );
         this.yawRate += yawAcceleration;
         this.yawRate = this.yawRate - this.yawRate * yawDamping;
         if (Math.abs(yawError) < 0.5F) {
            this.yawRate = (float)approachValue(this.yawRate, 0.0, yawDamping);
         } else if (Math.signum(this.yawRate) != 0.0F && Math.signum(this.yawRate) != Math.signum(yawError)) {
            this.yawRate = (float)approachValue(this.yawRate, 0.0, 0.06F);
         }

         this.yawRate = Mth.clamp(this.yawRate, -maxYawRate, maxYawRate);
         float nextYaw = currentYaw + this.yawRate;
         float pitchError = desiredPitch - currentCoursePitch;
         float desiredPitchRate = Mth.clamp(pitchError * 0.08F, -pitchRateLimit, pitchRateLimit);
         float pitchRateResponse = this.flightPhase == 3 ? 0.056250002F : 0.045F;
         this.pitchRate = (float)approachValue(this.pitchRate, desiredPitchRate, pitchRateResponse);
         if (Math.abs(pitchError) < 0.25F) {
            this.pitchRate = (float)approachValue(this.pitchRate, 0.0, pitchRateResponse * 0.5F);
         }

         float nextPitch = Mth.clamp(currentCoursePitch + this.pitchRate, -85.0F, 85.0F);
         this.bodyRoll = nextRoll;
         this.setCourseOrientation(nextYaw, nextPitch);
         double speedTarget = this.resolveSpeedTarget();
         this.flightSpeed = approachValue(this.flightSpeed, speedTarget, this.computeSpeedStep(speedTarget));
         Vec3 forward = Vec3.directionFromRotation(nextPitch, nextYaw + 180.0F);
         Vec3 right = Vec3.directionFromRotation(0.0F, nextYaw + 180.0F - 90.0F);

         double slipLimit = switch (this.flightPhase) {
            case 1 -> 0.025;
            case 3 -> 0.05;
            default -> 0.075;
         };
         double bankRadians = Math.toRadians(nextRoll);
         double desiredLateralSlip = Mth.clamp(
            Math.sin(bankRadians) * slipLimit * Mth.clamp(this.flightSpeed / this.getCruiseSpeedTarget(), 0.45, 1.25) * turnAuthority, -slipLimit, slipLimit
         );
         double slipStep = Math.abs(desiredLateralSlip) > Math.abs(this.lateralSlip) ? 0.0035 : 0.005;
         this.lateralSlip = approachValue(this.lateralSlip, desiredLateralSlip, slipStep);
         Vec3 desiredMotion = forward.add(right.scale(this.lateralSlip)).normalize();
         Vec3 previousMotion = this.getDeltaMovement().lengthSqr() > 1.0E-6 ? this.getDeltaMovement().normalize() : desiredMotion;
         double steerBlend = this.flightPhase == 3 ? 0.09 : Mth.lerp(turnAuthority, 0.03, 0.045);
         return previousMotion.lerp(desiredMotion, steerBlend).normalize().scale(this.flightSpeed);
      }
   }

   private Vec3 stepRailLaunch() {
      if (this.railLaunch == null) {
         this.railLaunch = RailLaunch.resume(
            this.launchLockedYaw + 180.0F, this.getCoursePitch(), this.getDeltaMovement(), this.getBoosterThrust(), this.getBoosterSpeedTarget(true), 70
         );
      }

      Vec3 motion = this.railLaunch.step(this.launchTicks);
      this.yawRate = 0.0F;
      this.pitchRate = 0.0F;
      this.lateralSlip = 0.0;
      this.bodyRoll = 0.0F;
      this.setCourseOrientation(this.launchLockedYaw, this.railLaunch.bodyPitch());
      this.flightSpeed = motion.length();
      return motion;
   }

   protected double getRailRunLength() {
      return 8.2265625 - this.getLauncherMountForwardOffset();
   }

   protected double getBoosterThrust() {
      return 0.14;
   }

   private void advanceFlightPhase(Vec3 impactTarget) {
      if (this.hasTarget) {
         if (this.launchTicks > 70) {
            if (this.flightPhase == 1) {
               Vec3 climbTarget = new Vec3(this.climbWaypointX, this.cruiseAltitude, this.climbWaypointZ);
               if (this.position().distanceTo(climbTarget) <= 3.0 || this.getY() >= this.cruiseAltitude - 1.0) {
                  this.cruiseAltitude = Math.max(this.cruiseAltitude, this.getY());
                  this.flightPhase = 2;
               }
            } else if (this.flightPhase == 2) {
               Vec3 forward = this.getCourseDirection();
               double peakSurfaceY = this.sampleAheadSurfaceY(this.position(), forward);
               double targetAltitude = peakSurfaceY + 100.0;
               if (targetAltitude > this.cruiseAltitude) {
                  this.cruiseAltitude = approachValue(this.cruiseAltitude, targetAltitude, 0.45);
               } else {
                  this.cruiseAltitude = approachValue(this.cruiseAltitude, targetAltitude, 0.2);
               }

               if (this.isLaunchTurnLocked()) {
                  return;
               }

               double dx = impactTarget.x - this.getX();
               double dz = impactTarget.z - this.getZ();
               double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
               if (horizontalDistance <= 350.0) {
                  this.flightPhase = 3;
               }
            }
         }
      }
   }

   private double sampleAheadSurfaceY(Vec3 currentPos, Vec3 forwardDir) {
      double h0 = this.sampleSurfaceY(currentPos.x, currentPos.z);
      double h1 = this.sampleSurfaceY(currentPos.x + forwardDir.x * 40.0, currentPos.z + forwardDir.z * 40.0);
      double h2 = this.sampleSurfaceY(currentPos.x + forwardDir.x * 80.0, currentPos.z + forwardDir.z * 80.0);
      double h3 = this.sampleSurfaceY(currentPos.x + forwardDir.x * 130.0, currentPos.z + forwardDir.z * 130.0);
      double h4 = this.sampleSurfaceY(currentPos.x + forwardDir.x * 200.0, currentPos.z + forwardDir.z * 200.0);
      return Math.max(h0, Math.max(Math.max(h1, h2), Math.max(h3, h4)));
   }

   private float computeAltitudeHoldPitch(double altitudeError, double responseDistance, float maxPitch) {
      float desiredPitch = (float)(-(Mth.atan2(altitudeError, Math.max(responseDistance, 1.0)) * 180.0F / (float)Math.PI));
      return Mth.clamp(desiredPitch, -maxPitch, maxPitch);
   }

   private float computeTerminalPitch(Vec3 currentPos, Vec3 impactTarget) {
      Vec3 delta = impactTarget.subtract(currentPos);
      double horizontalDistance = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
      float impactPitch = (float)(-(Mth.atan2(delta.y, Math.max(horizontalDistance, 1.0E-6)) * 180.0F / (float)Math.PI));
      return Mth.clamp(impactPitch, 0.0F, 35.0F);
   }

   private double sampleSurfaceY(double x, double z) {
      int surfaceY = this.level().getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
      return surfaceY + 0.15;
   }

   private boolean isLaunchTurnLocked() {
      return this.flightPhase == 3 ? false : this.launchTicks <= 70;
   }

   public float getTurnAuthority() {
      if (this.launchTicks <= 70) {
         return 0.0F;
      } else if (this.launchTicks >= 115) {
         return 1.0F;
      } else {
         float s = (this.launchTicks - 70) / 45.0F;
         return s * s * (3.0F - 2.0F * s);
      }
   }

   public float getVisualRoll(float partialTick) {
      return Mth.rotLerp(partialTick, this.bodyRollO, this.bodyRoll);
   }

   public double resolveSpeedTarget() {
      if (this.launchTicks <= 15) {
         return this.getBoosterSpeedTarget(true);
      } else if (this.launchTicks <= 70) {
         return this.getBoosterSpeedTarget(false);
      } else {
         double phaseTarget = switch (this.flightPhase) {
            case 3 -> this.resolveTerminalSpeedTarget();
            default -> this.getCruiseSpeedTarget();
         };
         if (this.launchTicks <= 115) {
            double s = (this.launchTicks - 70) / 45.0;
            double h = s * s * (3.0 - 2.0 * s);
            return Mth.lerp(h, this.getBoosterSpeedTarget(false), phaseTarget);
         } else {
            return phaseTarget;
         }
      }
   }

   private double computeSpeedStep(double speedTarget) {
      if (this.launchTicks <= 15) {
         return 0.38;
      } else if (this.launchTicks <= 70) {
         return 0.08;
      } else {
         return this.launchTicks <= 115 ? 0.08 : Mth.clamp(Math.abs(speedTarget - this.flightSpeed) * 0.09, 0.02, 0.09);
      }
   }

   public double getCruiseSpeedTarget() {
      return 2.95;
   }

   protected double getBoosterSpeedTarget(boolean kick) {
      return kick ? 5.2 : 4.2;
   }

   protected double resolveTerminalSpeedTarget() {
      double diveFactor = Mth.clamp(this.getCoursePitch() / 25.0, 0.0, 1.0);
      return Mth.lerp(diveFactor, 3.65, 4.0);
   }

   private void spawnExhaustParticles() {
   }

   public float getCoursePitch() {
      return this.getXRot() - this.getModelBasePitch();
   }

   public Vec3 getCourseDirection() {
      float motionYaw = this.getYRot() + 180.0F;
      Vec3 forward = Vec3.directionFromRotation(this.getCoursePitch(), motionYaw);
      return forward.lengthSqr() > 1.0E-6 ? forward.normalize() : Vec3.directionFromRotation(this.getLaunchRailPitch(), motionYaw).normalize();
   }

   private void setCourseOrientation(float yaw, float pitch) {
      float entityPitch = Mth.clamp(pitch + this.getModelBasePitch(), -89.0F, 89.0F);
      this.setRot(yaw, entityPitch);
      this.setYBodyRot(yaw);
      this.setYHeadRot(yaw);
   }

   private void detonate(Vec3 impactPos) {
      this.detonate(impactPos, null);
   }

   public void interceptedAt(Vec3 impactPos) {
      if (this.launched && !this.isOnLauncher()) {
         this.detonate(impactPos);
      }
   }

   private void detonate(Vec3 impactPos, @Nullable Vec3 explicitNormal) {
      if (!this.level().isClientSide() && !this.isRemoved() && !this.detonating) {
         this.detonating = true;
         this.dropItemOnRemove = false;
         this.launched = false;
         this.entityData.set(DATA_ON_LAUNCHER, false);
         this.entityData.set(DATA_LAUNCHED, false);
         this.entityData.set(DATA_BOOSTER_ACTIVE, false);
         this.mountedLauncherId = -1;
         this.mountedLauncherUuid = null;
         this.setPos(impactPos.x, impactPos.y, impactPos.z);
         if (this.level() instanceof ServerLevel serverLevel) {
            this.broadcastGhostRemoval(serverLevel);
         }

         try {
            this.spawnTntEffect(explicitNormal);
         } finally {
            this.discard();
         }
      }
   }

   protected void spawnTntEffect(@Nullable Vec3 explicitNormal) {
      if (this.level() instanceof ServerLevel serverLevel) {
         DroneExplosionEffects.afterFlamingoExplosion(serverLevel, this, null, this.getDeltaMovement(), explicitNormal);
      }
   }

   private void dropAsItem() {
      this.spawnAtLocation(this.createItemStack());
   }

   protected void updateBoundingBox() {
      float halfWidth = 2.1796875F;
      float halfLength = 6.1875F;
      Vec3 center = this.position();
      double yawRad = Math.toRadians(this.getYRot());
      double cos = Math.cos(yawRad);
      double sin = Math.sin(yawRad);
      Vec3[] corners = new Vec3[]{
         new Vec3(-2.1796875, 0.0, -6.1875), new Vec3(2.1796875, 0.0, -6.1875), new Vec3(2.1796875, 0.0, 6.1875), new Vec3(-2.1796875, 0.0, 6.1875)
      };
      double minX = Double.POSITIVE_INFINITY;
      double minZ = Double.POSITIVE_INFINITY;
      double maxX = Double.NEGATIVE_INFINITY;
      double maxZ = Double.NEGATIVE_INFINITY;

      for (Vec3 corner : corners) {
         double rotX = corner.x * cos - corner.z * sin;
         double rotZ = corner.x * sin + corner.z * cos;
         minX = Math.min(minX, center.x + rotX);
         minZ = Math.min(minZ, center.z + rotZ);
         maxX = Math.max(maxX, center.x + rotX);
         maxZ = Math.max(maxZ, center.z + rotZ);
      }

      this.setBoundingBox(new AABB(minX, this.getY(), minZ, maxX, this.getY() + 2.7F, maxZ));
   }

   public EntityDimensions getDimensions(Pose pose) {
      return FLAMINGO_SIZE;
   }

   public AABB getBoundingBoxForCulling() {
      return super.getBoundingBoxForCulling().inflate(this.getModelScale(), 0.5 * this.getModelScale(), this.getModelScale());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController[]{new AnimationController(this, "fp5_flamingo", 0, state -> {
         state.setAndContinue(IDLE_ANIMATION);
         return PlayState.CONTINUE;
      })});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   private static double approachValue(double current, double target, double maxStep) {
      return current < target ? Math.min(current + maxStep, target) : Math.max(current - maxStep, target);
   }
}
