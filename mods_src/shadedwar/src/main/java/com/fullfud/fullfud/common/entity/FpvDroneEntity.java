package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.client.FpvSoundHandler;
import com.fullfud.fullfud.client.sound.FpvEngineSoundInstance;
import com.fullfud.fullfud.common.entity.drone.DroneBattery;
import com.fullfud.fullfud.common.entity.drone.DroneDamage;
import com.fullfud.fullfud.common.entity.drone.DronePhysics;
import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.common.entity.drone.FpvDroneConfig;
import com.fullfud.fullfud.common.entity.drone.FpvRotationPrediction;
import com.fullfud.fullfud.common.entity.drone.P1SunPack;
import com.fullfud.fullfud.common.entity.drone.RotorSpool;
import com.fullfud.fullfud.common.item.FpvControllerItem;
import com.fullfud.fullfud.core.DroneExplosionEffects;
import com.fullfud.fullfud.core.network.packet.FpvControlPacket;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FpvDroneEntity extends Entity implements GeoEntity {
   public static final String PLAYER_REMOTE_TAG = "fullfud_fpv_remote";
   private static final EntityDataAccessor<Boolean> DATA_ARMED = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.BOOLEAN);
   static final EntityDataAccessor<Float> DATA_THRUST = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   static final EntityDataAccessor<Optional<UUID>> DATA_CONTROLLER = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   private static final EntityDataAccessor<Boolean> DATA_REMOTE_ACTIVE = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.BOOLEAN);
   static final EntityDataAccessor<Integer> DATA_BATTERY = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.INT);
   static final EntityDataAccessor<Float> DATA_BATTERY_AMPS = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   static final EntityDataAccessor<Float> DATA_SIGNAL_QUALITY = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_SIGNAL_RANGE_SCALE = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_SIGNAL_PENETRATION_SCALE = SynchedEntityData.defineId(
      FpvDroneEntity.class, EntityDataSerializers.FLOAT
   );
   private static final EntityDataAccessor<Float> DATA_QX = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_QY = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_QZ = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_QW = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.FLOAT);
   static final EntityDataAccessor<Integer> DATA_CONTROL_ACK = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_PRESET = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.INT);
   static final EntityDataAccessor<Boolean> DATA_HAS_BATTERY = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.BOOLEAN);
   static final EntityDataAccessor<Byte> DATA_STATUS = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> DATA_DAMAGE = SynchedEntityData.defineId(FpvDroneEntity.class, EntityDataSerializers.INT);
   static final byte STATUS_FAILSAFE = 1;
   static final byte STATUS_TURTLE = 2;
   static final byte STATUS_THERMAL = 4;
   static final byte STATUS_RPG_SPENT = 8;
   public static final byte CONTROL_FIRE = 3;
   private static final EntityDimensions DRONE_SIZE = EntityDimensions.scalable(0.7F, 0.25F);
   private static final EntityDimensions DRONE_WITH_LAUNCHER_SIZE = EntityDimensions.scalable(0.7F, 0.33F);
   public static final double LAUNCHER_MODEL_LIFT = 0.03;
   private static final float WHOOP_SCALE = 0.35F;
   private static final float LAUNCHER_BOTTOM_Y = 0.00675F;
   private static final float[] LAUNCHER_ENDS_Z = new float[]{0.50625F, -0.31875F};
   private static final float[] LAUNCHER_SIDES_X = new float[]{-0.04875F, 0.04875F};
   private static final double LERP_TELEPORT_DISTANCE_SQR = 256.0;
   static final double TICK_SECONDS = 0.05;
   static final int MAX_BATTERY_TICKS = 12000;
   public static final int MAX_BATTERY = 12000;
   public static final String TAG_BATTERY_ITEM = "Battery";
   double batteryDrainCarry;
   public static final float LOW_BATTERY_FRACTION = 0.2F;
   private static final float ARM_MAX_THROTTLE = 0.05F;
   private static final float ARM_SMALL_ANGLE_DEG = 25.0F;
   static final float TURTLE_MIN_TILT_DEG = 60.0F;
   int failsafeTicks;
   boolean everArmed;
   int beeperCooldown;
   static final int CONTROL_TIMEOUT_TICKS = 40;
   private static final int SIGNAL_CALC_INTERVAL_TICKS = 4;
   public static final String TAG_HAS_BATTERY = "HasBattery";
   public static final String TAG_THERMAL = "Thermal";
   public static final String TAG_RPG_SPENT = "RpgSpent";
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   final Quaternionf qRotation = new Quaternionf();
   private final Quaternionf qRotationO = new Quaternionf();
   final Quaternionf syncedQuaternionScratch = new Quaternionf();
   final Quaternionf zeroRollQuaternionScratch = new Quaternionf();
   final Vector3f cameraForwardScratch = new Vector3f();
   final Vector3f cameraUpScratch = new Vector3f();
   final Vector3f zeroRollUpScratch = new Vector3f();
   final Vector3f rollCrossScratch = new Vector3f();
   boolean physicsInitialized = false;
   private DronePreset dronePreset = DronePreset.STANDARD_STRIKE;
   FpvDroneConfig droneConfig = FpvDroneConfig.fromPreset(DronePreset.STANDARD_STRIKE);
   final DronePhysics dronePhysics = new DronePhysics();
   int batteryFireTicks;
   private int lastProjectileId = -1;
   private int lastProjectileTick = -1;
   float targetThrottle;
   float throttleOutput;
   float inputPitch;
   float inputRoll;
   float inputYaw;
   float inputMousePitchDelta;
   float inputMouseRollDelta;
   double droneRoll;
   double droneRollO;
   float headingYaw;
   Vec3 linearVelocity = Vec3.ZERO;
   private float pitchRateRadPerSec;
   private float rollRateRadPerSec;
   private float yawRateRadPerSec;
   UUID owner;
   FpvDroneRemoteControl.ControlSession session;
   private FpvControlPacket queuedControl;
   private UUID queuedControllerId;
   int attitudeStepsThisTick;
   int ticksWithoutControl;
   int lastControlSequence;
   private int clientControlSequence;
   FpvRotationPrediction clientRotationPrediction;
   final RotorSpool rotorSpool = new RotorSpool();
   final Quaternionf lastTickRotation = new Quaternionf();
   float airmodeMotor;
   int controlTimeoutTicks;
   boolean keepChunksLoadedWithoutPlayer;
   double signalRangeScale = 1.0;
   double signalPenetrationScale = 1.0;
   double lastSignalDistance;
   float lastSignalQuality;
   double lastSignalOcclusion;
   int lastSignalSteps;
   int lastSignalLoadedSteps;
   int lastSignalSolidSteps;
   long lastSignalCalcNanos;
   ChunkPos lastSentViewCenter;
   int viewPointResyncCooldown;
   int lerpSteps;
   double lerpX;
   double lerpY;
   double lerpZ;
   private double lerpYRot;
   private double lerpXRot;
   boolean wasArmedClient = false;
   Object clientSoundInstance = null;
   boolean lastArmedAudio;
   boolean lastLoopAudio;
   boolean detonating;
   private int stationaryTicks;
   private static final int STATIONARY_UNLOAD_THRESHOLD_TICKS = 200;
   private long lastControlPacketTime = 0L;
   private float controlPacketTokens = 4.0F;

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 1.6777216E7;
   }

   public FpvDroneEntity(EntityType<? extends FpvDroneEntity> type, Level level) {
      super(type, level);
      this.noPhysics = false;
      this.setNoGravity(true);
      this.refreshDimensions();
      this.refreshPhysicsConfiguration();
   }

   public void setDronePreset(DronePreset preset) {
      this.dronePreset = preset;
      this.entityData.set(DATA_PRESET, preset.ordinal());
      this.refreshPhysicsConfiguration();
   }

   public DronePreset getDronePreset() {
      return this.dronePreset;
   }

   public DronePreset getSyncedDronePreset() {
      return DronePreset.fromOrdinal((Integer)this.entityData.get(DATA_PRESET));
   }

   public boolean carriesWarhead() {
      return this.getSyncedDronePreset() == DronePreset.STRIKE_7INCH;
   }

   public boolean carriesLauncher() {
      return this.getSyncedDronePreset() == DronePreset.RPG26_10INCH;
   }

   public float getModelScale() {
      return this.getSyncedDronePreset() == DronePreset.TINY_WHOOP ? 0.35F : 1.0F;
   }

   public boolean isRpgLoaded() {
      return this.carriesLauncher() && ((Byte)this.entityData.get(DATA_STATUS) & 8) == 0;
   }

   public boolean isP1Sun() {
      return this.getSyncedDronePreset() == DronePreset.P1_SUN;
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (DATA_STATUS.equals(key) || DATA_PRESET.equals(key)) {
         this.refreshDimensions();
      }

      if (DATA_STATUS.equals(key) && this.level().isClientSide()) {
         this.applyLauncherMass();
      }

      if (DATA_PRESET.equals(key) && this.level().isClientSide() && this.dronePreset != this.getSyncedDronePreset()) {
         this.dronePreset = this.getSyncedDronePreset();
         this.droneConfig = FpvDroneConfig.fromPreset(this.dronePreset);
         this.refreshPhysicsConfiguration();
         if (this.dronePreset == DronePreset.P1_SUN) {
            this.rotorSpool.setRange(7000.0F, 40000.0F);
         } else {
            this.rotorSpool.setRange(3500.0F, 21000.0F);
         }
      }
   }

   public FpvDroneConfig getDroneConfig() {
      return this.droneConfig.copy();
   }

   public void setDroneConfig(FpvDroneConfig config) {
      this.droneConfig = config == null ? FpvDroneConfig.fromPreset(this.dronePreset) : config.copy();
      this.refreshPhysicsConfiguration();
   }

   public boolean canAccessPlayer(Player player) {
      return this.canAccess(player);
   }

   private void refreshPhysicsConfiguration() {
      this.dronePhysics.applyPreset(this.dronePreset);
      this.dronePhysics.applyConfig(this.droneConfig);
      this.applyLauncherMass();
   }

   void applyLauncherMass() {
      if (this.dronePreset == DronePreset.RPG26_10INCH) {
         this.dronePhysics.setPayloadAttached(((Byte)this.entityData.get(DATA_STATUS) & 8) == 0);
      }
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_ARMED, false);
      this.entityData.define(DATA_THRUST, 0.0F);
      this.entityData.define(DATA_ROLL, 0.0F);
      this.entityData.define(DATA_CONTROLLER, Optional.empty());
      this.entityData.define(DATA_REMOTE_ACTIVE, false);
      this.entityData.define(DATA_BATTERY, 12000);
      this.entityData.define(DATA_BATTERY_AMPS, 0.0F);
      this.entityData.define(DATA_SIGNAL_QUALITY, 1.0F);
      this.entityData.define(DATA_SIGNAL_RANGE_SCALE, 1.0F);
      this.entityData.define(DATA_SIGNAL_PENETRATION_SCALE, 1.0F);
      this.entityData.define(DATA_QX, 0.0F);
      this.entityData.define(DATA_QY, 0.0F);
      this.entityData.define(DATA_QZ, 0.0F);
      this.entityData.define(DATA_QW, 1.0F);
      this.entityData.define(DATA_CONTROL_ACK, 0);
      this.entityData.define(DATA_PRESET, DronePreset.STANDARD_STRIKE.ordinal());
      this.entityData.define(DATA_HAS_BATTERY, true);
      this.entityData.define(DATA_STATUS, (byte)0);
      this.entityData.define(DATA_DAMAGE, new DroneDamage().packed());
   }

   public DroneDamage getDamage() {
      return new DroneDamage((Integer)this.entityData.get(DATA_DAMAGE));
   }

   void setDamage(DroneDamage damage) {
      this.entityData.set(DATA_DAMAGE, damage.packed());
   }

   boolean firstHitBy(Entity projectile) {
      if (projectile.getId() == this.lastProjectileId && this.tickCount == this.lastProjectileTick) {
         return false;
      } else {
         this.lastProjectileId = projectile.getId();
         this.lastProjectileTick = this.tickCount;
         return true;
      }
   }

   public void setSignalScales(double rangeScale, double penetrationScale) {
      this.signalRangeScale = sanitizeScale(rangeScale);
      this.signalPenetrationScale = sanitizeScale(penetrationScale);
      this.entityData.set(DATA_SIGNAL_RANGE_SCALE, (float)this.signalRangeScale);
      this.entityData.set(DATA_SIGNAL_PENETRATION_SCALE, (float)this.signalPenetrationScale);
   }

   public double getSignalRangeScale() {
      return ((Float)this.entityData.get(DATA_SIGNAL_RANGE_SCALE)).floatValue();
   }

   public double getSignalPenetrationScale() {
      return ((Float)this.entityData.get(DATA_SIGNAL_PENETRATION_SCALE)).floatValue();
   }

   public int getDistance() {
      return this.level() instanceof ServerLevel serverLevel ? Math.max(2, serverLevel.getServer().getPlayerList().getViewDistance()) : 0;
   }

   static double sanitizeScale(double scale) {
      return !Double.isFinite(scale) ? 1.0 : Math.max(0.1, scale);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      FpvDroneSaveData.read(this, tag);
      DroneDamage damage = new DroneDamage();
      damage.load(tag);
      this.setDamage(damage);
      this.batteryFireTicks = tag.getInt("BatteryFireTicks");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      FpvDroneSaveData.write(this, tag);
      this.getDamage().save(tag);
      tag.putInt("BatteryFireTicks", this.batteryFireTicks);
   }

   public void tick() {
      super.tick();
      this.droneRollO = this.droneRoll;
      this.qRotationO.set(this.qRotation);
      DroneDamage damage = this.getDamage();

      for (int i = 0; i < 4; i++) {
         this.dronePhysics.setRotorThrust(i, damage.thrust(i));
      }

      if (!this.level().isClientSide()) {
         this.tickServer();
      } else {
         FpvDroneClientTick.tick(this);
      }
   }

   private void tickServer() {
      FpvDroneDamage.tickBattery(this);
      if (!this.physicsInitialized) {
         this.updateQuaternionFromEuler();
         this.syncQuaternionToData();
         this.physicsInitialized = true;
         this.linearVelocity = this.getDeltaMovement().scale(20.0);
      }

      if (this.isArmed() && !this.hasBattery()) {
         this.setArmed(false);
      }

      if (this.isArmed()) {
         this.everArmed = true;
         int currentBat = this.getBatteryTicks();
         if (currentBat > 0) {
            int drain;
            if (this.dronePreset == DronePreset.P1_SUN) {
               this.batteryDrainCarry = this.batteryDrainCarry + P1SunPack.drawPerTick(true, this.throttleOutput) * 12000.0;
               drain = (int)this.batteryDrainCarry;
               this.batteryDrainCarry -= drain;
            } else {
               this.batteryDrainCarry = this.batteryDrainCarry
                  + DroneBattery.drawPerTick(this.dronePhysics.getBatteryAmps(), this.dronePreset.batteryMah) * 12000.0;
               drain = (int)this.batteryDrainCarry;
               this.batteryDrainCarry -= drain;
            }

            this.entityData.set(DATA_BATTERY, Math.max(0, currentBat - drain));
         }
      } else {
         this.targetThrottle = 0.0F;
         this.inputPitch = 0.0F;
         this.inputRoll = 0.0F;
         this.inputYaw = 0.0F;
         this.inputMousePitchDelta = 0.0F;
         this.inputMouseRollDelta = 0.0F;
      }

      if (((Optional)this.entityData.get(DATA_CONTROLLER)).isPresent()) {
         ServerPlayer controller = this.getController();
         if (controller == null) {
            this.endRemoteControl(null);
         } else {
            if (this.controlTimeoutTicks > 0) {
               this.controlTimeoutTicks--;
            } else {
               this.endRemoteControl(controller);
               controller = null;
            }

            if (controller != null && this.queuedControl != null && controller.getUUID().equals(this.queuedControllerId)) {
               this.applyControl(this.queuedControl, controller);
               this.queuedControl = null;
               this.queuedControllerId = null;
            }

            if (controller != null && (this.tickCount % 4 == 0 || this.tickCount <= 5)) {
               FpvDroneSignal.calculateSignal(this, controller);
            }
         }
      }

      this.syncRemoteActiveState();
      FpvDroneFlight.tickFailsafe(this);
      FpvDroneFlight.tickBeeper(this);
      boolean hasMovement = this.getDeltaMovement().lengthSqr() > 4.0E-4;
      boolean activeControl = ((Optional)this.entityData.get(DATA_CONTROLLER)).isPresent() || this.isArmed() || this.keepChunksLoadedWithoutPlayer;
      if (!hasMovement && !activeControl) {
         this.stationaryTicks++;
      } else {
         this.stationaryTicks = 0;
      }

      if (this.stationaryTicks >= 200 && !this.keepChunksLoadedWithoutPlayer) {
         FpvDroneRemoteControl.releaseChunkTicket(this);
      } else {
         FpvDroneRemoteControl.ensureChunkTicket(this);
      }

      if (this.isTurtle()) {
         FpvDroneFlight.updateTurtle(this);
      } else {
         FpvDroneFlight.updateSimplePhysics(this);
      }

      FpvDroneRemoteControl.updateControllerBinding(this);
      ServerPlayer controller = this.getController();
      if (controller != null && ((Optional)this.entityData.get(DATA_CONTROLLER)).isPresent()) {
         FpvDroneRemoteControl.syncRemoteController(this, controller);
         FpvDroneRemoteControl.syncViewCenter(this, controller);
      }

      FpvDroneAudio.broadcastEngineAudio(this);
      Vec3 preMoveVelocity = this.getDeltaMovement();
      Vec3 moveStart = this.position();
      this.move(MoverType.SELF, preMoveVelocity);
      Vec3 moveEnd = this.position();
      if (this.isArmed() && !this.isTurtle()) {
         if (this.isP1Sun() && FpvDroneImpact.tryInterceptAirTarget(this, moveStart, moveEnd, controller)) {
            return;
         }

         if (this.horizontalCollision || this.verticalCollision) {
            double speed = this.linearVelocity.length();
            double crashThreshold = 10.0;
            if (speed > crashThreshold) {
               FpvDroneImpact.destroyOnImpact(this, FpvDroneImpact.resolveBlockImpactOrigin(this, moveStart, moveEnd));
               return;
            }

            Vec3 actualMovement = this.getDeltaMovement();
            Vec3 newVel = this.dronePhysics.handleCollision(preMoveVelocity, actualMovement);
            this.linearVelocity = newVel;
            this.dronePhysics.setVelocity(newVel);
         }

         for (Entity entity : this.level().getEntities(this, this.getBoundingBox().inflate(0.2), e -> !e.isSpectator() && e.isPickable())) {
            if (!(entity instanceof ServerPlayer sp) || !((Optional<UUID>)this.entityData.get(DATA_CONTROLLER)).map(sp.getUUID()::equals).orElse(false)) {
               if (FpvDroneImpact.isExplosivePreset(this) && this.level() instanceof ServerLevel serverLevel) {
                  DroneExplosionEffects.applyDirectImpactVehicleDamage(serverLevel, this, controller, entity);
               }

               FpvDroneImpact.destroyOnImpact(this, FpvDroneImpact.resolveEntityImpactOrigin(moveStart, moveEnd, entity));
               return;
            }
         }
      }

      if (this.onGround()) {
         this.linearVelocity = this.linearVelocity.multiply(0.5, 0.5, 0.5);
         this.dronePhysics.setVelocity(this.linearVelocity);
      }

      this.throttleOutput = this.targetThrottle;
      this.entityData.set(DATA_THRUST, this.throttleOutput);
      this.entityData.set(DATA_ROLL, (float)this.droneRoll);
      this.syncQuaternionToData();
   }

   public void lerpTo(double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport) {
      this.lerpX = x;
      this.lerpY = y;
      this.lerpZ = z;
      this.lerpYRot = yaw;
      this.lerpXRot = pitch;
      boolean jump = teleport && this.distanceToSqr(x, y, z) > 256.0;
      this.lerpSteps = 2;
      if (jump) {
         this.setPos(x, y, z);
         this.xo = x;
         this.yo = y;
         this.zo = z;
         this.xOld = x;
         this.yOld = y;
         this.zOld = z;
         this.lerpSteps = 0;
      }
   }

   void updateQuaternionFromEuler() {
      float yRad = (float)Math.toRadians(-this.getYRot());
      float xRad = (float)Math.toRadians(this.getXRot());
      float zRad = (float)Math.toRadians(this.droneRoll);
      this.qRotation.identity().rotateYXZ(yRad, xRad, zRad);
      this.headingYaw = this.getYRot();
   }

   void syncQuaternionToData() {
      this.entityData.set(DATA_QX, this.qRotation.x);
      this.entityData.set(DATA_QY, this.qRotation.y);
      this.entityData.set(DATA_QZ, this.qRotation.z);
      this.entityData.set(DATA_QW, this.qRotation.w);
      this.entityData.set(DATA_CONTROL_ACK, this.lastControlSequence);
   }

   private Quaternionf readQuaternionFromData() {
      return new Quaternionf(
            (Float)this.entityData.get(DATA_QX),
            (Float)this.entityData.get(DATA_QY),
            (Float)this.entityData.get(DATA_QZ),
            (Float)this.entityData.get(DATA_QW)
         )
         .normalize();
   }

   Quaternionf readQuaternionFromData(Quaternionf destination) {
      return destination.set(
            (Float)this.entityData.get(DATA_QX),
            (Float)this.entityData.get(DATA_QY),
            (Float)this.entityData.get(DATA_QZ),
            (Float)this.entityData.get(DATA_QW)
         )
         .normalize();
   }

   public boolean isRestingOnGround() {
      return this.onGround() && this.linearVelocity.y <= 0.05;
   }

   public float tiltDegrees() {
      Quaternionf q = this.level().isClientSide() ? this.readQuaternionFromData(this.syncedQuaternionScratch) : this.qRotation;
      Vector3f up = q.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      return (float)Math.toDegrees(Math.acos(Mth.clamp(up.y, -1.0F, 1.0F)));
   }

   public FpvDroneEntity.ArmBlock armBlock(float throttle) {
      if (!this.hasBattery()) {
         return FpvDroneEntity.ArmBlock.NO_BATTERY;
      } else if (this.getBatteryTicks() <= 0) {
         return FpvDroneEntity.ArmBlock.BATTERY;
      } else if (this.getSignalQuality() < 0.05F) {
         return FpvDroneEntity.ArmBlock.RXLOSS;
      } else if (throttle > 0.05F) {
         return FpvDroneEntity.ArmBlock.THROTTLE;
      } else {
         return this.onGround() && this.tiltDegrees() > 25.0F && !this.armsInTurtle() ? FpvDroneEntity.ArmBlock.ANGLE : null;
      }
   }

   public boolean armsInTurtle() {
      return this.onGround() && this.tiltDegrees() >= 60.0F;
   }

   void arm() {
      this.setStatus((byte)2, this.armsInTurtle());
      this.setStatus((byte)1, false);
      this.failsafeTicks = 0;
      this.dronePhysics.stopRotation();
      this.setArmed(true);
   }

   protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      return FpvDroneInteraction.interact(this, player, hand);
   }

   public boolean hasBattery() {
      return (Boolean)this.entityData.get(DATA_HAS_BATTERY);
   }

   public float getBatteryCharge() {
      return Mth.clamp(this.getBatteryTicks() / 12000.0F, 0.0F, 1.0F);
   }

   public boolean hasThermalCamera() {
      return ((Byte)this.entityData.get(DATA_STATUS) & 4) != 0;
   }

   public boolean isFailsafe() {
      return ((Byte)this.entityData.get(DATA_STATUS) & 1) != 0;
   }

   public boolean isTurtle() {
      return ((Byte)this.entityData.get(DATA_STATUS) & 2) != 0;
   }

   void setStatus(byte bit, boolean on) {
      byte status = (Byte)this.entityData.get(DATA_STATUS);
      byte next = (byte)(on ? status | bit : status & ~bit);
      if (next != status) {
         this.entityData.set(DATA_STATUS, next);
      }
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (this.level().isClientSide() || this.isRemoved()) {
         return false;
      } else if (this.detonating) {
         return false;
      } else if (source.getDirectEntity() instanceof Projectile projectile) {
         return FpvDroneDamage.shot(this, projectile, amount);
      } else if (source.is(DamageTypeTags.IS_FIRE)) {
         return false;
      } else if (this.isArmed()) {
         FpvDroneImpact.destroyOnImpact(this, this.position());
         return true;
      } else {
         this.dropAsItem();
         this.discard();
         return true;
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide()) {
         ServerPlayer controller = this.getController();
         if (controller != null) {
            FpvDroneRemoteControl.forceReturnCamera(controller);
            this.endRemoteControl(controller);
         } else if (((Optional)this.entityData.get(DATA_CONTROLLER)).isPresent() || this.session != null) {
            this.endRemoteControl(null);
         }

         FpvDroneRemoteControl.releaseChunkTicket(this);
         FpvDroneAudio.broadcastEngineStop(this);
      }

      super.remove(reason);
   }

   void dropAsItem() {
      this.spawnAtLocation(FpvDroneSaveData.createDropStack(this));
   }

   public void applyItemState(ItemStack stack) {
      FpvDroneSaveData.applyItemState(this, stack);
   }

   public void applyControl(FpvControlPacket packet, ServerPlayer sender) {
      FpvDroneRemoteControl.applyControl(this, packet, sender);
   }

   public void queueControl(FpvControlPacket packet, ServerPlayer sender) {
      if (packet != null && sender != null) {
         if (this.isController(sender)) {
            this.queuedControl = packet;
            this.queuedControllerId = sender.getUUID();
         }
      }
   }

   public void requestRelease(ServerPlayer sender) {
      if (this.isController(sender)) {
         if (!sender.isShiftKeyDown()) {
            this.endRemoteControl(sender);
         }
      }
   }

   boolean isController(ServerPlayer player) {
      return ((Optional<UUID>)this.entityData.get(DATA_CONTROLLER)).map(player.getUUID()::equals).orElse(false);
   }

   void syncRemoteActiveState() {
      this.entityData.set(DATA_REMOTE_ACTIVE, ((Optional)this.entityData.get(DATA_CONTROLLER)).isPresent() && this.session != null);
   }

   public boolean beginControl(ServerPlayer player) {
      return FpvDroneRemoteControl.beginControl(this, player);
   }

   public void endRemoteControl(ServerPlayer player) {
      if (((Optional)this.entityData.get(DATA_CONTROLLER)).isPresent() || this.session != null) {
         UUID controllerId = (UUID)((Optional)this.entityData.get(DATA_CONTROLLER)).orElse(null);
         ServerPlayer controlling = player != null ? player : FpvDroneRemoteControl.resolvePlayer(this, controllerId);
         FpvDroneRemoteControl.ControlSession endedSession = this.session;
         if (controlling != null) {
            FpvDroneRemoteControl.restoreRemoteController(this, controlling, endedSession);
            FpvDroneRemoteControl.clearRemoteTag(controlling);
         }

         this.entityData.set(DATA_CONTROLLER, Optional.empty());
         this.inputPitch = 0.0F;
         this.inputRoll = 0.0F;
         this.inputYaw = 0.0F;
         this.inputMousePitchDelta = 0.0F;
         this.inputMouseRollDelta = 0.0F;
         this.targetThrottle = 0.0F;
         this.throttleOutput = 0.0F;
         this.queuedControl = null;
         this.queuedControllerId = null;
         this.controlTimeoutTicks = 0;
         this.setArmed(false);
         this.session = null;
         this.syncRemoteActiveState();
         FpvDroneRemoteControl.releaseChunkTicket(this);
      }
   }

   private boolean isSignalLostFor(ServerPlayer p) {
      return p == null || this.getSignalQuality() <= 0.0F;
   }

   public void forceReleaseControlFor(UUID playerId) {
      if (playerId != null) {
         if (((Optional<UUID>)this.entityData.get(DATA_CONTROLLER)).map(playerId::equals).orElse(false)) {
            this.endRemoteControl(null);
         }
      }
   }

   public static void forceReleaseFromPersistentData(MinecraftServer server, UUID playerId, CompoundTag tag) {
      FpvDroneRemoteControl.forceReleaseFromPersistentData(server, playerId, tag);
   }

   public static void forceRestoreFromPersistentData(ServerPlayer player, CompoundTag tag) {
      FpvDroneRemoteControl.forceRestoreFromPersistentData(player, tag);
   }

   public static boolean isRemoteControlActive(MinecraftServer server, UUID playerId, CompoundTag tag) {
      return FpvDroneRemoteControl.isRemoteControlActive(server, playerId, tag);
   }

   ServerPlayer getController() {
      return this.level() instanceof ServerLevel serverLevel
         ? ((Optional<UUID>)this.entityData.get(DATA_CONTROLLER)).<ServerPlayer>map(serverLevel.getServer().getPlayerList()::getPlayer).orElse(null)
         : null;
   }

   public boolean holdsLinkedController(Player player) {
      for (ItemStack stack : player.getHandSlots()) {
         if (stack.getItem() instanceof FpvControllerItem && FpvControllerItem.getLinked(stack).filter(this.getUUID()::equals).isPresent()) {
            return true;
         }
      }

      return false;
   }

   public boolean isArmed() {
      return (Boolean)this.entityData.get(DATA_ARMED);
   }

   public float getThrust() {
      return (Float)this.entityData.get(DATA_THRUST);
   }

   public int getBatteryTicks() {
      return (Integer)this.entityData.get(DATA_BATTERY);
   }

   public float getBatteryAmps() {
      return (Float)this.entityData.get(DATA_BATTERY_AMPS);
   }

   public int getBatteryPercent() {
      return (int)(this.getBatteryTicks() / 12000.0F * 100.0F);
   }

   public float getSignalQuality() {
      return (Float)this.entityData.get(DATA_SIGNAL_QUALITY);
   }

   public UUID getControllerId() {
      return (UUID)((Optional)this.entityData.get(DATA_CONTROLLER)).orElse(null);
   }

   public boolean isRemoteControlActiveSynced() {
      return (Boolean)this.entityData.get(DATA_REMOTE_ACTIVE);
   }

   public void setOwner(ServerPlayer player) {
      this.owner = player.getUUID();
   }

   public boolean isKeepChunksLoadedWithoutPlayer() {
      return this.keepChunksLoadedWithoutPlayer;
   }

   public void setKeepChunksLoadedWithoutPlayer(boolean keep) {
      this.keepChunksLoadedWithoutPlayer = keep;
      if (!keep) {
         FpvDroneRemoteControl.releaseChunkTicket(this);
      }
   }

   public boolean hasOwner(UUID playerId) {
      return this.owner != null && this.owner.equals(playerId);
   }

   public Optional<UUID> getOwnerUUID() {
      return Optional.ofNullable(this.owner);
   }

   boolean canAccess(Player player) {
      return player != null && (this.owner == null || this.owner.equals(player.getUUID()));
   }

   public void setArmed(boolean armed) {
      if (!armed) {
         this.setStatus((byte)2, false);
      }

      this.entityData.set(DATA_ARMED, armed);
   }

   public boolean isControlledByLocalPlayer() {
      if (!this.level().isClientSide()) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.player != null) {
            if (mc.getCameraEntity() == this) {
               return true;
            } else {
               UUID controller = this.getControllerId();
               return controller != null && controller.equals(mc.player.getUUID());
            }
         } else {
            return false;
         }
      }
   }

   public int nextControlSequence() {
      this.clientControlSequence = Math.max(this.clientControlSequence, (Integer)this.entityData.get(DATA_CONTROL_ACK));
      return ++this.clientControlSequence;
   }

   public void rotateClient(FpvControlPacket input) {
      if (this.level().isClientSide()) {
         if (!this.onGround()) {
            if (this.clientRotationPrediction == null) {
               this.clientRotationPrediction = new FpvRotationPrediction();
            }

            this.dronePhysics.setBatteryState(this.getBatteryCharge(), this.getBatteryAmps());
            this.dronePhysics.setMotorsLive(this.hasBattery() && this.getBatteryTicks() > 0);
            this.clientRotationPrediction.predict(input, this.qRotation, this.dronePhysics);
            FpvDroneFlight.applyVisualOrientationFromQuaternion(this, this.qRotation);
            this.setRot(this.getYRot(), this.getXRot());
         }
      }
   }

   void setRotation(float yaw, float pitch) {
      this.setRot(yaw, pitch);
   }

   RandomSource randomSource() {
      return this.random;
   }

   public boolean checkAntiCheatRateLimit() {
      long now = System.currentTimeMillis();
      if (this.lastControlPacketTime == 0L) {
         this.lastControlPacketTime = now;
         this.controlPacketTokens = 4.0F;
         return true;
      } else {
         long elapsed = Math.max(0L, now - this.lastControlPacketTime);
         this.lastControlPacketTime = now;
         this.controlPacketTokens = Math.min(4.0F, this.controlPacketTokens + (float)elapsed * 0.022F);
         if (this.controlPacketTokens >= 1.0F) {
            this.controlPacketTokens--;
            return true;
         } else {
            return false;
         }
      }
   }

   public float getCameraRoll(float partialTick) {
      return Mth.rotLerp(partialTick, (float)this.droneRollO, (float)this.droneRoll);
   }

   public float getCameraPitch(float partialTick) {
      return Mth.rotLerp(partialTick, this.xRotO, this.getXRot());
   }

   public double getLauncherGroundLift(Quaternionf attitude) {
      if (this.isRpgLoaded() && this.onGround()) {
         Vector3f corner = new Vector3f();
         float lowest = 0.0F;

         for (float z : LAUNCHER_ENDS_Z) {
            for (float x : LAUNCHER_SIDES_X) {
               lowest = Math.min(lowest, attitude.transform(corner.set(x, 0.00675F, z)).y);
            }
         }

         return -lowest;
      } else {
         return 0.0;
      }
   }

   public Vec3 getCameraMountPosition(float partialTick) {
      Quaternionf attitude = this.getBodyQuaternion(partialTick);
      Vector3f eye = attitude.transform(new Vector3f(0.0F, this.getEyeHeight(), 0.0F));
      return this.getPosition(partialTick).add(eye.x, eye.y + this.getLauncherGroundLift(attitude), eye.z);
   }

   public Quaternionf getBodyQuaternion(float partialTick) {
      float clampedPartial = Mth.clamp(partialTick, 0.0F, 1.0F);
      Quaternionf start = new Quaternionf(this.qRotationO);
      Quaternionf end = new Quaternionf(this.qRotation);
      if (start.dot(end) < 0.0F) {
         end.mul(-1.0F);
      }

      return start.slerp(end, clampedPartial);
   }

   public Quaternionf getCameraQuaternion(float partialTick) {
      Quaternionf body = this.getBodyQuaternion(partialTick);
      return this.getSyncedDronePreset().noseCamera ? body.rotateX((float)Math.toRadians(-90.0)) : body;
   }

   public FpvDroneEntity.CameraOrientation getCameraOrientation(float partialTick) {
      return FpvDroneFlight.cameraOrientation(this, partialTick);
   }

   public float getVisualRoll(float partialTick) {
      return Mth.rotLerp(partialTick, (float)this.droneRollO, (float)this.droneRoll);
   }

   public float getVisualPitch(float partialTick) {
      return Mth.rotLerp(partialTick, this.xRotO, this.getXRot());
   }

   public float getVisualYaw(float partialTick) {
      return Mth.wrapDegrees(Mth.rotLerp(partialTick, this.yRotO, this.getYRot()));
   }

   public EntityDimensions getDimensions(Pose pose) {
      return (this.isRpgLoaded() ? DRONE_WITH_LAUNCHER_SIZE : DRONE_SIZE).scale(this.getModelScale());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public RotorSpool getRotorSpool() {
      return this.rotorSpool;
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   public void stopClientSound() {
      if (this.level().isClientSide) {
         FpvSoundHandler.stopForDrone(this.getUUID());
         if (this.clientSoundInstance instanceof FpvEngineSoundInstance sound) {
            sound.stopSound();
         }

         this.clientSoundInstance = null;
      }
   }

   public static enum ArmBlock {
      NO_BATTERY("NO BATTERY"),
      BATTERY("BATTERY"),
      RXLOSS("RXLOSS"),
      THROTTLE("THROTTLE"),
      ANGLE("ANGLE");

      public final String osd;

      private ArmBlock(String osd) {
         this.osd = osd;
      }
   }

   public record CameraOrientation(float yaw, float pitch, float roll, Vec3 forward, Vec3 up, Vec3 right) {
   }
}
