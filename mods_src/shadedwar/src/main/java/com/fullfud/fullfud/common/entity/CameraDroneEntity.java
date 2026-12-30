package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.entity.drone.CameraDroneFlight;
import com.fullfud.fullfud.common.entity.drone.CameraGimbal;
import com.fullfud.fullfud.common.entity.drone.CameraOptics;
import com.fullfud.fullfud.common.entity.drone.DroneDamage;
import com.fullfud.fullfud.common.item.CameraDroneBatteryItem;
import com.fullfud.fullfud.common.item.CameraDroneControllerItem;
import com.fullfud.fullfud.common.item.CameraDroneItem;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.RebJamming;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CameraDroneEntity extends Entity implements GeoEntity {
   public static final double HOVER_SECONDS = 2700.0;
   public static final double LINK_RANGE = 5000.0;
   private static final double LINK_CLEAN = 2500.0;
   private static final double LINK_POOR = 4000.0;
   private static final double POOR_QUALITY = 0.35;
   public static final double MAX_OBSTRUCTION_DB = 16.0;
   public static final double LINK_POWER = 16.0;
   private static final int LOST_LINK_TICKS = 60;
   public static final double RTH_ALTITUDE = 60.0;
   private static final double RTH_CLIMB_DISTANCE = 50.0;
   private static final double TAKEOFF_HEIGHT = 1.2;
   private static final double OBSTACLE_MARGIN = 2.5;
   private static final double OBSTACLE_RANGE = 24.0;
   public static final float CRITICAL_BATTERY = 0.1F;
   public static final float LOW_BATTERY = 0.2F;
   private static final double CRASH_SPEED = 0.25;
   public static final float MAX_HEALTH = 6.0F;
   private static final int SHAKE_TICKS = 25;
   private static final int CONTROL_TIMEOUT_TICKS = 20;
   public static final int STATE_LANDED = 0;
   public static final int STATE_TAKEOFF = 1;
   public static final int STATE_FLYING = 2;
   public static final int STATE_RETURNING = 3;
   public static final int STATE_LANDING = 4;
   public static final int STATE_CRASHED = 5;
   public static final int WARN_LOW_BATTERY = 1;
   public static final int WARN_CRITICAL_BATTERY = 2;
   public static final int WARN_OBSTACLE = 4;
   public static final int WARN_LINK_LOST = 8;
   public static final int WARN_JAMMED = 16;
   public static final int WARN_SMART_RTH = 32;
   private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_WARNINGS = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_VIEW = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_PALETTE = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_HIGH_GAIN = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Float> DATA_ZOOM = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_IR_ZOOM = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_TILT = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_PAN = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_BODY_PITCH = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_BODY_ROLL = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> DATA_DAMAGE = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.INT);
   private static final DroneDamage.Layout LAYOUT = new DroneDamage.Layout(
      new Vec3[]{new Vec3(0.43, 0.22, 0.33), new Vec3(-0.43, 0.22, 0.33), new Vec3(-0.37, 0.15, -0.33), new Vec3(0.37, 0.15, -0.33)},
      0.28,
      0.05,
      List.of(
         new DroneDamage.Box(DroneDamage.Part.CAMERA, new AABB(-0.05, 0.05, 0.28, 0.05, 0.14, 0.4)),
         new DroneDamage.Box(DroneDamage.Part.BATTERY, new AABB(-0.12, 0.15, -0.4, 0.12, 0.23, -0.02)),
         new DroneDamage.Box(DroneDamage.Part.BODY, new AABB(-0.17, 0.03, -0.4, 0.17, 0.21, 0.3))
      )
   );
   private static final float AIRWORTHY_ROTOR = 0.5F;
   private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_YAW_RATE = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Vector3f> DATA_VELOCITY = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Integer> DATA_CONTROL_ACK = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.INT);
   private static final int MAX_STEPS_PER_TICK = 3;
   private static final int MAX_QUEUED_STICKS = 8;
   private static final int LATE_STICKS_TICKS = 3;
   private static final double LERP_TELEPORT_DISTANCE_SQR = 256.0;
   private static final EntityDataAccessor<Float> DATA_BATTERY = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_SIGNAL = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> DATA_HAS_HOME = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<BlockPos> DATA_HOME = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.BLOCK_POS);
   private static final EntityDataAccessor<Optional<UUID>> DATA_PILOT = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   private static final EntityDataAccessor<Boolean> DATA_HAS_PIN = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<BlockPos> DATA_PIN = SynchedEntityData.defineId(CameraDroneEntity.class, EntityDataSerializers.BLOCK_POS);
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   private final CameraDroneFlight flight;
   private final CameraGimbal gimbal = new CameraGimbal();
   private UUID operator;
   private CameraDroneControl lastInput = CameraDroneControl.NEUTRAL;
   private final ArrayDeque<CameraDroneControl> queuedSticks = new ArrayDeque<>();
   private final ArrayDeque<Integer> queuedSequences = new ArrayDeque<>();
   private int lastQueuedSequence;
   private int controlAck;
   private boolean obstacleBraking;
   private int inputAge = 20;
   private int lostLinkTicks;
   private double obstructionDb;
   private float health = 6.0F;
   private int shakeTicks;
   private float tumblePitch;
   private float tumbleRoll;
   private boolean smartRthOffered;
   private double homeY;
   private float previousYaw;
   public float renderTiltO;
   public float renderPanO;
   private float clientPan;
   public float bodyPitchO;
   public float bodyRollO;
   private float rotorAngle;
   private float rotorAngleO;
   private float rotorSpeed;
   private double lerpX;
   private double lerpY;
   private double lerpZ;
   private int lerpSteps;
   private boolean hasLerpTarget;
   private int clientControlSequence;
   private final CameraDronePrediction prediction = new CameraDronePrediction();
   private float predictedPitch;
   private float predictedRoll;
   private boolean predicting;
   private final CameraGimbal clientGimbal = new CameraGimbal();
   private final ArrayDeque<CameraDroneControl> gimbalInputs = new ArrayDeque<>();
   private boolean gimbalMirrored;
   private int gimbalInputAge;
   private int gimbalIdleTicks;
   private int batteryFireTicks;
   private int lastProjectileId = -1;
   private int lastProjectileTick = -1;

   public CameraDroneEntity(EntityType<? extends CameraDroneEntity> type, Level level) {
      super(type, level);
      this.flight = new CameraDroneFlight(this.getYRot());
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_STATE, 0);
      this.entityData.define(DATA_WARNINGS, 0);
      this.entityData.define(DATA_MODE, CameraDroneFlight.Mode.N.ordinal());
      this.entityData.define(DATA_VIEW, CameraOptics.View.WIDE.ordinal());
      this.entityData.define(DATA_PALETTE, 0);
      this.entityData.define(DATA_HIGH_GAIN, true);
      this.entityData.define(DATA_ZOOM, 2.0F);
      this.entityData.define(DATA_IR_ZOOM, 1.0F);
      this.entityData.define(DATA_TILT, 0.0F);
      this.entityData.define(DATA_PAN, 0.0F);
      this.entityData.define(DATA_BODY_PITCH, 0.0F);
      this.entityData.define(DATA_BODY_ROLL, 0.0F);
      this.entityData.define(DATA_DAMAGE, new DroneDamage().packed());
      this.entityData.define(DATA_YAW, 0.0F);
      this.entityData.define(DATA_YAW_RATE, 0.0F);
      this.entityData.define(DATA_VELOCITY, new Vector3f());
      this.entityData.define(DATA_CONTROL_ACK, 0);
      this.entityData.define(DATA_BATTERY, 1.0F);
      this.entityData.define(DATA_SIGNAL, 0.0F);
      this.entityData.define(DATA_HAS_HOME, false);
      this.entityData.define(DATA_HOME, BlockPos.ZERO);
      this.entityData.define(DATA_PILOT, Optional.empty());
      this.entityData.define(DATA_HAS_PIN, false);
      this.entityData.define(DATA_PIN, BlockPos.ZERO);
   }

   public void tick() {
      this.renderTiltO = this.getGimbalTilt();
      this.renderPanO = this.level().isClientSide ? this.clientPan : this.getGimbalPan();
      this.bodyPitchO = this.getBodyPitch();
      this.bodyRollO = this.getBodyRoll();
      this.previousYaw = this.getYRot();
      super.tick();
      if (this.level().isClientSide) {
         this.tickClientMotion();
         this.tickRotors();
      } else {
         this.tickServer();
         this.entityData.set(DATA_YAW, this.getYRot());
         this.entityData.set(DATA_YAW_RATE, this.flight.yawRate());
         this.entityData.set(DATA_VELOCITY, new Vector3f((float)this.flight.velocityX(), (float)this.flight.velocityY(), (float)this.flight.velocityZ()));
         this.entityData.set(DATA_CONTROL_ACK, this.controlAck);
      }
   }

   private void tickServer() {
      ServerPlayer pilot = this.resolvePilot();
      if (pilot != null && ++this.inputAge > 20) {
         this.endControl(pilot);
      }

      this.updateLink();
      this.drainBattery();
      this.tickPuncturedBattery();
      this.handleInputCommands();
      int state = this.getState();
      if (state == 0 || state == 5) {
         this.fallUnpowered();
      } else if (state == 2 && pilot != null && !this.queuedSequences.isEmpty()) {
         this.flyQueuedSticks();
      } else if (state != 2 || pilot == null || this.lastQueuedSequence <= 0 || this.inputAge > 3) {
         this.fly(state, this.lastInput);
      }

      if (this.getState() != 2) {
         this.queuedSticks.clear();
         this.queuedSequences.clear();
      }

      this.updateGimbal();
      if (this.isFlying()) {
         CameraDroneRemoteControl.ensureChunkTicket(this);
      } else {
         CameraDroneRemoteControl.releaseChunkTicket(this);
      }

      if (pilot != null) {
         CameraDroneRemoteControl.syncPilot(this, pilot);
      }
   }

   private void flyQueuedSticks() {
      for (int steps = 0; steps < 3 && !this.queuedSequences.isEmpty(); steps++) {
         this.controlAck = this.queuedSequences.poll();
         this.fly(2, this.queuedSticks.poll());
         if (this.getState() != 2 || this.isRemoved()) {
            return;
         }
      }
   }

   private void fly(int state, CameraDroneControl sticks) {
      CameraDroneFlight.Mode mode = this.getFlightMode();
      boolean linked = !this.hasWarning(8);
      CameraDroneFlight.Input input = CameraDroneFlight.Input.NEUTRAL;
      switch (state) {
         case 1:
            input = new CameraDroneFlight.Input(0.0F, 0.0F, 0.5F, 0.0F, 0.0);
            if (this.heightAboveGround() >= 1.2) {
               this.setState(2);
            }
            break;
         case 2:
            if (linked && this.resolvePilot() != null) {
               input = new CameraDroneFlight.Input(sticks.forward(), sticks.right(), sticks.throttle(), sticks.yaw(), Double.MAX_VALUE);
            }
            break;
         case 3:
            input = this.returnHomeInput(mode);
            break;
         case 4:
            double height = this.heightAboveGround();
            input = new CameraDroneFlight.Input(0.0F, 0.0F, height > 6.0 ? -0.5F : -0.17F, 0.0F, 0.0);
      }

      input = this.limitInput(input, mode, state, this.position(), this.flight.yaw());
      float throttle = input.throttle();
      this.setWarning(4, this.obstacleBraking);
      double[] motion = this.flight.step(input, mode);
      Vec3 before = this.position();
      Vec3 wanted = new Vec3(motion[0], motion[1], motion[2]);
      double impactSpeed = wanted.horizontalDistance();
      this.setDeltaMovement(wanted);
      this.move(MoverType.SELF, wanted);
      Vec3 moved = this.position().subtract(before);
      this.flight
         .collided(
            Math.abs(moved.x - wanted.x) > 1.0E-4,
            Math.abs(moved.y - wanted.y) > 1.0E-4,
            Math.abs(moved.z - wanted.z) > 1.0E-4
         );
      this.setYRot(this.flight.yaw());
      float shakePitch = 0.0F;
      float shakeRoll = 0.0F;
      float shake = this.shake();
      if (shake > 0.0F) {
         double kick = shake * 0.06;
         this.flight
            .setVelocity(
               this.getDeltaMovement().x + (this.random.nextDouble() - 0.5) * kick,
               this.getDeltaMovement().y + (this.random.nextDouble() - 0.5) * kick * 0.5,
               this.getDeltaMovement().z + (this.random.nextDouble() - 0.5) * kick
            );
         shakePitch = (this.random.nextFloat() - 0.5F) * 14.0F * shake;
         shakeRoll = (this.random.nextFloat() - 0.5F) * 14.0F * shake;
      }

      this.entityData.set(DATA_BODY_PITCH, this.flight.bodyPitch() + shakePitch);
      this.entityData.set(DATA_BODY_ROLL, this.flight.bodyRoll() + shakeRoll);
      if (this.horizontalCollision && impactSpeed > 0.25) {
         this.crash();
      } else {
         if (this.onGround() && (state == 4 || state == 2 && throttle < 0.0F)) {
            this.land();
         }
      }
   }

   private CameraDroneFlight.Input returnHomeInput(CameraDroneFlight.Mode mode) {
      if (!this.hasHome()) {
         this.setState(4);
         return CameraDroneFlight.Input.NEUTRAL;
      } else {
         BlockPos home = this.getHome();
         double dx = home.getX() + 0.5 - this.getX();
         double dz = home.getZ() + 0.5 - this.getZ();
         double distance = Math.hypot(dx, dz);
         double cruiseY = Math.max(this.homeY + 60.0, this.terrainTop() + 10.0);
         if (distance > 50.0 && this.getY() < cruiseY - 1.0) {
            return new CameraDroneFlight.Input(0.0F, 0.0F, 1.0F, 0.0F, 0.0);
         } else if (distance < 1.0) {
            this.setState(4);
            return CameraDroneFlight.Input.NEUTRAL;
         } else {
            float heading = CameraDroneFlight.headingTo(dx, dz);
            float turn = Mth.wrapDegrees(heading - this.flight.yaw());
            float yaw = Mth.clamp(turn / 20.0F, -1.0F, 1.0F);
            float forward = Math.abs(turn) < 20.0F ? 1.0F : 0.0F;
            double cap = CameraDroneFlight.stoppingSpeed(distance - 0.5, CameraDroneFlight.Mode.N);
            return new CameraDroneFlight.Input(forward, 0.0F, 0.0F, yaw, Math.min(cap, CameraDroneFlight.Mode.N.speedPerTick()));
         }
      }
   }

   CameraDroneFlight.Input limitInput(CameraDroneFlight.Input input, CameraDroneFlight.Mode mode, int state, Vec3 at, float yaw) {
      double speedCap = input.speedCap();
      this.obstacleBraking = false;
      if (mode.obstacleBraking() && (input.forward() != 0.0F || input.right() != 0.0F)) {
         double clear = this.clearDistance(input, at, yaw);
         double cap = CameraDroneFlight.stoppingSpeed(clear - 2.5, mode);
         if (cap < mode.speedPerTick()) {
            this.obstacleBraking = true;
            speedCap = Math.min(speedCap, cap);
         }
      }

      float throttle = input.throttle();
      if (throttle < 0.0F && state == 2 && at.y - this.groundY(at) < 3.0) {
         throttle = Math.max(throttle, -0.16666667F);
      }

      float rotor = this.getDamage().weakestRotor();
      if (rotor < 1.0F) {
         speedCap = Math.min(speedCap, (5.0 + 16.0 * rotor) / 20.0);
      }

      return new CameraDroneFlight.Input(input.forward(), input.right(), throttle, input.yaw(), speedCap);
   }

   Vec3 collide(Vec3 at, Vec3 motion) {
      return Entity.collideBoundingBox(this, motion, this.getDimensions(this.getPose()).makeBoundingBox(at), this.level(), List.of());
   }

   private double clearDistance(CameraDroneFlight.Input input, Vec3 at, float yaw) {
      double rad = Math.toRadians(yaw);
      double fx = -Math.sin(rad);
      double fz = Math.cos(rad);
      double rx = -Math.cos(rad);
      double rz = -Math.sin(rad);
      Vec3 direction = new Vec3(fx * input.forward() + rx * input.right(), 0.0, fz * input.forward() + rz * input.right());
      if (direction.lengthSqr() < 1.0E-6) {
         return 24.0;
      } else {
         Vec3 heading = direction.normalize();
         Vec3 side = new Vec3(-heading.z, 0.0, heading.x).scale(this.getBbWidth() * 0.5);
         Vec3 centre = at.add(0.0, this.getBbHeight() * 0.5, 0.0);
         double clear = 24.0;

         for (Vec3 from : new Vec3[]{
            centre,
            centre.add(side),
            centre.subtract(side),
            centre.add(0.0, this.getBbHeight() * 0.5, 0.0),
            centre.subtract(0.0, this.getBbHeight() * 0.45, 0.0)
         }) {
            HitResult hit = this.level().clip(new ClipContext(from, from.add(heading.scale(24.0)), Block.COLLIDER, Fluid.NONE, this));
            if (hit.getType() != Type.MISS) {
               clear = Math.min(clear, hit.getLocation().distanceTo(from));
            }
         }

         return clear;
      }
   }

   private void fallUnpowered() {
      boolean wasAirborne = !this.onGround();
      Vec3 motion = this.getDeltaMovement().add(0.0, -0.08, 0.0).scale(0.98);
      this.setDeltaMovement(this.onGround() ? new Vec3(0.0, Math.min(0.0, motion.y), 0.0) : motion);
      this.move(MoverType.SELF, this.getDeltaMovement());
      this.flight.setVelocity(0.0, 0.0, 0.0);
      if (this.tumblePitch == 0.0F && this.tumbleRoll == 0.0F) {
         if (this.getState() == 0) {
            this.entityData.set(DATA_BODY_PITCH, 0.0F);
            this.entityData.set(DATA_BODY_ROLL, 0.0F);
         }
      } else if (this.onGround()) {
         if (wasAirborne && motion.y < -0.3) {
            this.level()
               .playSound(
                  null,
                  this.getX(),
                  this.getY(),
                  this.getZ(),
                  (SoundEvent)FullfudRegistries.CAMERA_DRONE_CRASH.get(),
                  SoundSource.NEUTRAL,
                  1.0F,
                  0.9F + this.random.nextFloat() * 0.2F
               );
         }

         float roll = Math.abs(Mth.wrapDegrees(this.getBodyRoll())) > 90.0F ? 180.0F : 0.0F;
         this.tumblePitch = this.tumbleRoll = 0.0F;
         this.entityData.set(DATA_BODY_PITCH, 0.0F);
         this.entityData.set(DATA_BODY_ROLL, roll);
      } else {
         this.entityData.set(DATA_BODY_PITCH, Mth.wrapDegrees(this.getBodyPitch() + this.tumblePitch));
         this.entityData.set(DATA_BODY_ROLL, Mth.wrapDegrees(this.getBodyRoll() + this.tumbleRoll));
      }
   }

   private float shake() {
      return Math.max(
         this.shakeTicks-- > 0 ? this.shakeTicks / 25.0F : 0.0F, Math.max((1.0F - this.health / 6.0F) * 0.4F, (1.0F - this.getDamage().weakestRotor()) * 0.9F)
      );
   }

   private void shootDown() {
      this.setState(5);
      Vec3 motion = this.getDeltaMovement();
      this.flight.setVelocity(0.0, 0.0, 0.0);
      this.setDeltaMovement(motion);
      this.tumblePitch = (this.random.nextFloat() - 0.5F) * 40.0F;
      this.tumbleRoll = (this.random.nextFloat() - 0.5F) * 40.0F + (this.random.nextBoolean() ? 15.0F : -15.0F);
      this.health = Math.min(this.health, 0.0F);
      this.messagePilot("message.fullfud.camera_drone.shot_down");
   }

   private void updateGimbal() {
      CameraDroneControl c = this.isFlying() && this.resolvePilot() != null && !this.hasWarning(8) ? this.lastInput : CameraDroneControl.NEUTRAL;
      CameraGimbal.Command command = c.has(64) ? CameraGimbal.Command.RECENTER : (c.has(128) ? CameraGimbal.Command.DOWN : CameraGimbal.Command.NONE);
      this.gimbal.step(c.gimbal(), command, Mth.wrapDegrees(this.getYRot() - this.previousYaw));
      this.entityData.set(DATA_TILT, this.gimbal.tilt());
      this.entityData.set(DATA_PAN, this.gimbal.panOffset());
      CameraOptics.View view = this.getView();
      if (view != CameraOptics.View.WIDE) {
         EntityDataAccessor<Float> zoomData = view == CameraOptics.View.IR ? DATA_IR_ZOOM : DATA_ZOOM;
         double zoom = ((Float)this.entityData.get(zoomData)).floatValue();
         if (c.zoomStep() != 0) {
            zoom = CameraOptics.stepZoom(view, zoom, c.zoomStep());
         } else if (c.zoom() != 0.0F) {
            zoom *= Math.exp(c.zoom() * 0.06);
         }

         this.entityData.set(zoomData, (float)CameraOptics.clampZoom(view, zoom));
      }

      this.lastInput = this.lastInput.withoutOneShots();
   }

   private void handleInputCommands() {
      CameraDroneControl c = this.lastInput;
      if (c.commands() != 0 && !this.hasWarning(8)) {
         if (c.has(1)) {
            switch (this.getState()) {
               case 0:
                  this.takeOff();
                  break;
               case 1:
               case 2:
               case 3:
                  this.setState(4);
                  break;
               case 4:
                  this.setState(2);
            }
         }

         if (c.has(2)) {
            if (this.getState() == 3) {
               this.setState(2);
            } else if (this.isFlying() && this.hasHome()) {
               this.setState(3);
            }
         }

         if (c.has(4)) {
            this.entityData.set(DATA_MODE, this.getFlightMode().next().ordinal());
         }

         if (c.selectedView() >= 0) {
            this.entityData.set(DATA_VIEW, c.selectedView());
         } else if (c.has(8)) {
            this.entityData.set(DATA_VIEW, this.getView().next().ordinal());
         }

         if (c.has(16)) {
            this.entityData.set(DATA_PALETTE, (this.getPalette() + 1) % CameraDroneEntity.ThermalPalette.COUNT);
         }

         if (c.has(32)) {
            this.entityData.set(DATA_HIGH_GAIN, !this.isHighGain());
         }

         if (c.has(256)) {
            this.entityData.set(DATA_PIN, BlockPos.containing(this.getX(), this.groundY(), this.getZ()));
            this.entityData.set(DATA_HAS_PIN, true);
         }
      }
   }

   private void takeOff() {
      if (this.getBattery() <= 0.1F) {
         this.messagePilot("message.fullfud.camera_drone.battery_too_low");
      } else {
         BlockPos home = this.blockPosition();
         this.entityData.set(DATA_HOME, home);
         this.entityData.set(DATA_HAS_HOME, true);
         this.homeY = this.getY();
         this.smartRthOffered = false;
         this.flight.setYaw(this.getYRot());
         this.setState(1);
         this.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.get(), 0.4F, 1.6F);
      }
   }

   private void land() {
      this.setState(0);
      this.flight.setVelocity(0.0, 0.0, 0.0);
      this.setDeltaMovement(Vec3.ZERO);
   }

   private void crash() {
      this.setState(5);
      this.flight.setVelocity(0.0, 0.0, 0.0);
      this.level()
         .playSound(
            null,
            this.getX(),
            this.getY(),
            this.getZ(),
            (SoundEvent)FullfudRegistries.CAMERA_DRONE_CRASH.get(),
            SoundSource.NEUTRAL,
            0.9F,
            0.95F + this.random.nextFloat() * 0.15F
         );
      this.health = Math.min(this.health, 3.0F);
      this.messagePilot("message.fullfud.camera_drone.crashed");
   }

   private void drainBattery() {
      if (!this.isFlying()) {
         this.setWarning(1, false);
         this.setWarning(2, false);
      } else {
         double speedShare = this.flight.horizontalSpeed() / CameraDroneFlight.Mode.S.speedPerTick();
         double climb = Math.max(0.0, this.flight.verticalSpeed()) / 0.4;
         double load = 1.0 + 0.35 * speedShare * speedShare + 0.25 * climb;
         float battery = (float)Math.max(0.0, this.getBattery() - load / 54000.0);
         this.entityData.set(DATA_BATTERY, battery);
         this.setWarning(1, battery <= 0.2F);
         this.setWarning(2, battery <= 0.1F);
         if (battery <= 0.1F && this.getState() != 4) {
            this.setState(4);
            this.messagePilot("message.fullfud.camera_drone.critical_battery");
         } else if (!this.smartRthOffered && this.getState() == 2 && this.hasHome() && battery <= this.batteryNeededHome()) {
            this.smartRthOffered = true;
            this.setState(3);
            this.setWarning(32, true);
            this.messagePilot("message.fullfud.camera_drone.smart_rth");
         }
      }
   }

   public float batteryNeededHome() {
      if (!this.hasHome()) {
         return 0.0F;
      } else {
         BlockPos home = this.getHome();
         double distance = Math.hypot(home.getX() + 0.5 - this.getX(), home.getZ() + 0.5 - this.getZ());
         double seconds = distance / CameraDroneFlight.Mode.N.maxSpeed + Math.max(0.0, this.getY() - this.homeY) / 3.0 + 10.0;
         return (float)(seconds * 1.25 / 2700.0) + 0.1F;
      }
   }

   public int remainingSeconds() {
      return (int)Math.max(0.0, (this.getBattery() - 0.1F) * 2700.0);
   }

   public static double linkQuality(double distance, double lossDb) {
      return linkQuality(distance * Math.pow(10.0, Math.min(16.0, lossDb) / 20.0));
   }

   public static double linkQuality(double distance) {
      if (distance <= 2500.0) {
         return 1.0;
      } else {
         return distance <= 4000.0
            ? Mth.lerp((distance - 2500.0) / 1500.0, 1.0, 0.35)
            : Math.max(0.0, Mth.lerp((distance - 4000.0) / 1000.0, 0.35, 0.049));
      }
   }

   private double obstructionLossDb(Vec3 from, Vec3 to) {
      double length = from.distanceTo(to);
      if (length < 3.0) {
         return 0.0;
      } else {
         Vec3 step = to.subtract(from).scale(1.0 / length);
         MutableBlockPos pos = new MutableBlockPos();
         long last = Long.MIN_VALUE;
         double loss = 0.0;

         for (double t = 1.5; t < length - 1.5 && loss < 16.0; t += 0.5) {
            pos.set(from.x + step.x * t, from.y + step.y * t, from.z + step.z * t);
            long key = pos.asLong();
            if (key != last) {
               last = key;
               if (this.level().hasChunkAt(pos)) {
                  BlockState state = this.level().getBlockState(pos);
                  if (!state.isAir()) {
                     if (state.is(BlockTags.LEAVES)) {
                        loss += 0.2;
                     } else if (!state.getFluidState().isEmpty() && !state.blocksMotion()) {
                        loss++;
                     } else if (!state.blocksMotion()) {
                        loss += 0.02;
                     } else if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)) {
                        loss++;
                     } else if (!state.canOcclude()) {
                        loss += 0.6;
                     } else {
                        loss += 3.0;
                     }
                  }
               }
            }
         }

         return Math.min(16.0, loss);
      }
   }

   private void updateLink() {
      ServerPlayer operatorPlayer = this.resolveOperator();
      float quality = 0.0F;
      boolean jammed = false;
      if (operatorPlayer != null && operatorPlayer.level() == this.level() && this.holdsLinkedRemote(operatorPlayer)) {
         Vec3 antenna = operatorPlayer.getEyePosition();
         double distance = antenna.distanceTo(this.position());
         if (this.tickCount % 10 == 0 || this.lostLinkTicks > 0) {
            this.obstructionDb = this.obstructionLossDb(antenna, this.position().add(0.0, 0.1, 0.0));
         }

         quality = (float)linkQuality(distance, this.obstructionDb);
         float jamming = RebJamming.severityAt(this.level(), this.position(), distance, 16.0);
         jammed = jamming > 0.05F;
         quality *= 1.0F - jamming;
      }

      this.entityData.set(DATA_SIGNAL, quality);
      this.setWarning(16, jammed);
      boolean lost = quality < 0.05F;
      if (lost) {
         this.lostLinkTicks++;
      } else {
         this.lostLinkTicks = 0;
      }

      boolean wasLost = this.hasWarning(8);
      this.setWarning(8, lost && this.lostLinkTicks > 5);
      if (this.lostLinkTicks == 60 && (this.getState() == 2 || this.getState() == 1)) {
         this.setState(this.hasHome() ? 3 : 4);
      }

      if (wasLost && !lost) {
         this.lastInput = CameraDroneControl.NEUTRAL;
      }
   }

   public void acceptControl(ServerPlayer player, CameraDroneControl control) {
      this.acceptControl(player, control, -1);
   }

   public void acceptControl(ServerPlayer player, CameraDroneControl control, int sequence) {
      if (control.has(512)) {
         this.endControl(player);
      } else {
         ServerPlayer current = this.resolvePilot();
         if (current != null && current != player) {
            player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
         } else {
            if (current == null) {
               if (!CameraDroneRemoteControl.beginControl(this, player)) {
                  return;
               }

               this.entityData.set(DATA_PILOT, Optional.of(player.getUUID()));
               this.operator = player.getUUID();
            }

            this.inputAge = 0;
            this.lastInput = control.withCommands(this.lastInput.commands() | control.commands());
            if (sequence < 0) {
               this.queuedSticks.clear();
               this.queuedSequences.clear();
               this.lastQueuedSequence = 0;
            } else if (sequence > this.lastQueuedSequence) {
               this.lastQueuedSequence = sequence;
               if (this.getState() == 2) {
                  if (this.queuedSequences.size() >= 8) {
                     this.queuedSticks.poll();
                     this.queuedSequences.poll();
                  }

                  this.queuedSticks.add(control.withoutOneShots());
                  this.queuedSequences.add(sequence);
               } else {
                  this.controlAck = sequence;
               }
            }
         }
      }
   }

   public void endControl(ServerPlayer player) {
      Optional<UUID> pilot = (Optional<UUID>)this.entityData.get(DATA_PILOT);
      if (!pilot.isEmpty() && (player == null || pilot.get().equals(player.getUUID()))) {
         this.entityData.set(DATA_PILOT, Optional.empty());
         this.lastInput = CameraDroneControl.NEUTRAL;
         this.queuedSticks.clear();
         this.queuedSequences.clear();
         this.lastQueuedSequence = 0;
         CameraDroneRemoteControl.endControl(this, player != null ? player : this.resolvePilot());
      }
   }

   public boolean holdsLinkedRemote(Player player) {
      for (InteractionHand hand : InteractionHand.values()) {
         ItemStack stack = player.getItemInHand(hand);
         if (stack.getItem() instanceof CameraDroneControllerItem && CameraDroneControllerItem.getLinked(stack).filter(this.getUUID()::equals).isPresent()) {
            return true;
         }
      }

      return false;
   }

   public ServerPlayer resolvePilot() {
      return ((Optional<UUID>)this.entityData.get(DATA_PILOT)).map(this::playerById).orElse(null);
   }

   private ServerPlayer resolveOperator() {
      return this.operator == null ? null : this.playerById(this.operator);
   }

   private ServerPlayer playerById(UUID id) {
      return this.level() instanceof ServerLevel serverLevel ? serverLevel.getServer().getPlayerList().getPlayer(id) : null;
   }

   private void messagePilot(String key) {
      ServerPlayer player = this.resolveOperator();
      if (player != null) {
         player.displayClientMessage(Component.translatable(key), true);
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (held.getItem() instanceof CameraDroneControllerItem) {
         CameraDroneControllerItem.setLinked(held, this.getUUID());
         this.operator = player.getUUID();
         player.displayClientMessage(Component.translatable("message.fullfud.camera_drone.linked"), true);
         return InteractionResult.CONSUME;
      } else if (this.isFlying()) {
         return InteractionResult.PASS;
      } else if (held.getItem() instanceof CameraDroneBatteryItem) {
         float charge = CameraDroneBatteryItem.getCharge(held);
         ItemStack old = CameraDroneBatteryItem.withCharge(new ItemStack((ItemLike)FullfudRegistries.CAMERA_DRONE_BATTERY_ITEM.get()), this.getBattery());
         this.entityData.set(DATA_BATTERY, charge);
         player.setItemInHand(hand, old);
         DroneDamage damage = this.getDamage();
         damage.replaceBattery();
         this.setDamage(damage);
         this.batteryFireTicks = 0;
         if (this.getState() == 5 && this.health > 0.0F && damage.airworthy(0.5F)) {
            this.setState(0);
         }

         this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 0.5F, 1.6F);
         return InteractionResult.CONSUME;
      } else if (player.isShiftKeyDown() && held.isEmpty()) {
         player.setItemInHand(hand, this.createItemStack());
         this.discard();
         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.PASS;
      }
   }

   public ItemStack createItemStack() {
      return CameraDroneItem.withBattery(new ItemStack((ItemLike)FullfudRegistries.CAMERA_DRONE_ITEM.get()), this.getBattery());
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.isInvulnerableTo(source)) {
         boolean shot = source.getDirectEntity() instanceof Projectile;
         if (shot) {
            return this.shotBy(source.getDirectEntity(), amount);
         } else if (!this.isFlying() && !shot && source.getEntity() instanceof Player player && !player.isCreative()) {
            this.spawnAtLocation(this.createItemStack());
            this.discard();
            return true;
         } else {
            this.health -= amount;
            this.level()
               .playSound(
                  null,
                  this.getX(),
                  this.getY(),
                  this.getZ(),
                  (SoundEvent)FullfudRegistries.CAMERA_DRONE_HIT.get(),
                  SoundSource.NEUTRAL,
                  1.0F,
                  0.9F + this.random.nextFloat() * 0.25F
               );
            if (!this.isFlying()) {
               if (this.health <= -6.0F) {
                  this.discard();
               }

               return true;
            } else {
               Entity direct = source.getDirectEntity();
               Vec3 push = direct != null && direct.getDeltaMovement().lengthSqr() > 1.0E-4
                  ? direct.getDeltaMovement().normalize().scale(0.25)
                  : (direct != null ? this.position().subtract(direct.position()).normalize().scale(0.2) : Vec3.ZERO);
               this.setDeltaMovement(this.getDeltaMovement().add(push));
               this.flight.setVelocity(this.getDeltaMovement().x, this.getDeltaMovement().y, this.getDeltaMovement().z);
               this.shakeTicks = 25;
               if (this.health <= 0.0F) {
                  this.shootDown();
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private boolean shotBy(Entity projectile, float amount) {
      if (amount <= 0.0F) {
         return false;
      } else {
         Quaternionf toLocal = new Quaternionf()
            .rotateY((float)Math.toRadians(180.0F - this.getYRot()))
            .rotateX((float)Math.toRadians(-this.getBodyPitch()))
            .rotateZ((float)Math.toRadians(-this.getBodyRoll()))
            .conjugate();
         DroneDamage.Hit hit = DroneDamage.resolveShot(LAYOUT, projectile, this.position(), offset -> {
            Vector3f v = toLocal.transform(new Vector3f((float)offset.x, (float)offset.y, (float)offset.z));
            return new Vec3(v.x, v.y, -v.z);
         });
         if (hit == null) {
            return false;
         } else {
            DroneDamage damage = this.getDamage();
            DroneDamage.Outcome outcome = damage.apply(hit, amount, false, this.random);
            this.setDamage(damage);
            boolean first = projectile.getId() != this.lastProjectileId || this.tickCount != this.lastProjectileTick;
            this.lastProjectileId = projectile.getId();
            this.lastProjectileTick = this.tickCount;
            if (first) {
               this.level()
                  .playSound(
                     null,
                     this.getX(),
                     this.getY(),
                     this.getZ(),
                     (SoundEvent)FullfudRegistries.CAMERA_DRONE_HIT.get(),
                     SoundSource.NEUTRAL,
                     1.0F,
                     0.9F + this.random.nextFloat() * 0.25F
                  );
            }

            if (hit.part() == DroneDamage.Part.BODY) {
               this.health -= amount * 0.5F;
            }

            if (!this.isFlying()) {
               if (this.health <= -6.0F) {
                  this.discard();
               }

               return true;
            } else {
               if (first) {
                  Vec3 motion = projectile.getDeltaMovement();
                  if (motion.lengthSqr() > 1.0E-6) {
                     this.setDeltaMovement(this.getDeltaMovement().add(motion.normalize().scale(0.2)));
                     this.flight.setVelocity(this.getDeltaMovement().x, this.getDeltaMovement().y, this.getDeltaMovement().z);
                  }

                  this.shakeTicks = 25;
               }

               switch (outcome) {
                  case PROP_CHIPPED:
                     this.messagePilot("message.fullfud.drone_damage.prop_damaged");
                     break;
                  case PROP_LOST:
                     this.messagePilot("message.fullfud.drone_damage.prop_lost");
                     break;
                  case MOTOR_LOST:
                     this.messagePilot("message.fullfud.drone_damage.motor_lost");
                     break;
                  case CONTROLLER_LOST:
                     this.messagePilot("message.fullfud.drone_damage.controller_lost");
                     break;
                  case CAMERA_LOST:
                     this.messagePilot("message.fullfud.drone_damage.camera_lost");
                     break;
                  case BATTERY_PUNCTURED:
                     this.batteryFireTicks = 20 + this.random.nextInt(40);
                     this.messagePilot("message.fullfud.drone_damage.battery");
               }

               if (this.health <= 0.0F || damage.controllerLost() || damage.weakestRotor() < 0.5F) {
                  this.shootDown();
               }

               return true;
            }
         }
      }
   }

   private void tickPuncturedBattery() {
      if (this.getDamage().batteryPunctured()) {
         if (this.level() instanceof ServerLevel serverLevel && this.tickCount % 3 == 0) {
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.25, this.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
         }

         if (this.batteryFireTicks > 0 && --this.batteryFireTicks == 0) {
            this.entityData.set(DATA_BATTERY, 0.0F);
            this.setSecondsOnFire(12);
            this.messagePilot("message.fullfud.drone_damage.battery_fire");
            if (this.isFlying()) {
               this.shootDown();
            }
         }
      }
   }

   public DroneDamage getDamage() {
      return new DroneDamage((Integer)this.entityData.get(DATA_DAMAGE));
   }

   private void setDamage(DroneDamage damage) {
      this.entityData.set(DATA_DAMAGE, damage.packed());
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         ServerPlayer pilot = this.resolvePilot();
         if (pilot != null) {
            CameraDroneRemoteControl.endControl(this, pilot);
         }

         CameraDroneRemoteControl.releaseChunkTicket(this);
      }

      super.remove(reason);
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean isPushable() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 65536.0;
   }

   public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
      this.lerpX = x;
      this.lerpY = y;
      this.lerpZ = z;
      this.lerpSteps = 2;
      this.hasLerpTarget = true;
      if (teleport && this.distanceToSqr(x, y, z) > 256.0) {
         this.setPos(x, y, z);
         this.xo = this.xOld = x;
         this.yo = this.yOld = y;
         this.zo = this.zOld = z;
         this.lerpSteps = 0;
      }
   }

   private void tickClientMotion() {
      this.tickClientGimbal();
      this.predicting = this.prediction.tick(this);
      if (!this.predicting) {
         if (this.lerpSteps > 0) {
            this.setPos(
               this.getX() + (this.lerpX - this.getX()) / this.lerpSteps,
               this.getY() + (this.lerpY - this.getY()) / this.lerpSteps,
               this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps
            );
            this.lerpSteps--;
         }

         this.setYRot(this.getYRot() + Mth.wrapDegrees((Float)this.entityData.get(DATA_YAW) - this.getYRot()));
         this.clientPan = (Float)this.entityData.get(DATA_PAN);
      }
   }

   public int nextControlSequence() {
      this.clientControlSequence = Math.max(this.clientControlSequence, this.controlAck());
      return ++this.clientControlSequence;
   }

   public void predictControl(int sequence, CameraDroneControl control) {
      this.prediction.queue(sequence, control);
      this.gimbalInputs.add(control);
   }

   private void tickClientGimbal() {
      if (this.gimbalInputs.isEmpty()) {
         if (++this.gimbalInputAge > 3) {
            this.gimbalMirrored = false;
         }

         if (!this.gimbalMirrored) {
            return;
         }
      } else {
         this.gimbalInputAge = 0;
         if (!this.gimbalMirrored) {
            this.clientGimbal.set((Float)this.entityData.get(DATA_TILT), 0.0F);
            this.gimbalMirrored = true;
            this.gimbalIdleTicks = 0;
         }
      }

      while (!this.gimbalInputs.isEmpty()) {
         CameraDroneControl input = this.gimbalInputs.poll();
         CameraDroneControl c = this.isFlying() && !this.hasWarning(8) ? input : CameraDroneControl.NEUTRAL;
         CameraGimbal.Command command = c.has(64) ? CameraGimbal.Command.RECENTER : (c.has(128) ? CameraGimbal.Command.DOWN : CameraGimbal.Command.NONE);
         this.clientGimbal.step(c.gimbal(), command, 0.0F);
      }

      if (this.clientGimbal.moving()) {
         this.gimbalIdleTicks = 0;
      } else if (++this.gimbalIdleTicks > 10) {
         float difference = (Float)this.entityData.get(DATA_TILT) - this.clientGimbal.tilt();
         if (Math.abs(difference) > 0.01F) {
            this.clientGimbal.set(this.clientGimbal.tilt() + difference * 0.25F, 0.0F);
         }
      }
   }

   boolean predictable() {
      return this.getState() == 2 && !this.hasWarning(8);
   }

   int controlAck() {
      return (Integer)this.entityData.get(DATA_CONTROL_ACK);
   }

   Vec3 serverPosition() {
      return this.hasLerpTarget ? new Vec3(this.lerpX, this.lerpY, this.lerpZ) : this.position();
   }

   Vec3 syncedVelocity() {
      Vector3f v = (Vector3f)this.entityData.get(DATA_VELOCITY);
      return new Vec3(v.x, v.y, v.z);
   }

   float syncedYaw() {
      return (Float)this.entityData.get(DATA_YAW);
   }

   float syncedYawRate() {
      return (Float)this.entityData.get(DATA_YAW_RATE);
   }

   void showPredicted(float pan, float pitch, float roll) {
      this.clientPan = pan;
      this.predictedPitch = pitch;
      this.predictedRoll = roll;
   }

   private void tickRotors() {
      float target = this.isFlying() ? 1.0F : 0.0F;
      this.rotorSpeed = this.rotorSpeed + Mth.clamp(target - this.rotorSpeed, -0.05F, 0.08F);
      this.rotorAngleO = this.rotorAngle;
      this.rotorAngle = (this.rotorAngle + this.rotorSpeed * 72.0F) % 360.0F;
   }

   public float rotorAngle(float partialTick) {
      return Mth.lerp(partialTick, this.rotorAngleO, this.rotorAngle);
   }

   public float rotorSpeed() {
      return this.rotorSpeed;
   }

   public int getState() {
      return (Integer)this.entityData.get(DATA_STATE);
   }

   private void setState(int state) {
      this.entityData.set(DATA_STATE, state);
      if (state != 3) {
         this.setWarning(32, false);
      }
   }

   public boolean isFlying() {
      int state = this.getState();
      return state == 1 || state == 2 || state == 3 || state == 4;
   }

   public int getWarnings() {
      return (Integer)this.entityData.get(DATA_WARNINGS);
   }

   public boolean hasWarning(int flag) {
      return (this.getWarnings() & flag) != 0;
   }

   private void setWarning(int flag, boolean on) {
      int warnings = this.getWarnings();
      int next = on ? warnings | flag : warnings & ~flag;
      if (next != warnings) {
         this.entityData.set(DATA_WARNINGS, next);
      }
   }

   public CameraDroneFlight.Mode getFlightMode() {
      CameraDroneFlight.Mode[] modes = CameraDroneFlight.Mode.values();
      return modes[Mth.clamp((Integer)this.entityData.get(DATA_MODE), 0, modes.length - 1)];
   }

   public CameraOptics.View getView() {
      CameraOptics.View[] views = CameraOptics.View.values();
      return views[Mth.clamp((Integer)this.entityData.get(DATA_VIEW), 0, views.length - 1)];
   }

   public int getPalette() {
      return Mth.clamp((Integer)this.entityData.get(DATA_PALETTE), 0, CameraDroneEntity.ThermalPalette.COUNT - 1);
   }

   public boolean isHighGain() {
      return (Boolean)this.entityData.get(DATA_HIGH_GAIN);
   }

   public float getZoom() {
      return (Float)this.entityData.get(DATA_ZOOM);
   }

   public float getThermalZoom() {
      return (Float)this.entityData.get(DATA_IR_ZOOM);
   }

   public double viewZoom() {
      return switch (this.getView()) {
         case WIDE -> 1.0;
         case ZOOM -> this.getZoom();
         case IR -> this.getThermalZoom();
      };
   }

   public float getGimbalTilt() {
      return this.level().isClientSide && this.gimbalMirrored ? this.clientGimbal.tilt() : (Float)this.entityData.get(DATA_TILT);
   }

   public float getGimbalPan() {
      return this.level().isClientSide ? this.clientPan : (Float)this.entityData.get(DATA_PAN);
   }

   public float getBodyPitch() {
      return this.predicting ? this.predictedPitch : (Float)this.entityData.get(DATA_BODY_PITCH);
   }

   public float getBodyRoll() {
      return this.predicting ? this.predictedRoll : (Float)this.entityData.get(DATA_BODY_ROLL);
   }

   public float getBattery() {
      return (Float)this.entityData.get(DATA_BATTERY);
   }

   public void setBattery(float battery) {
      this.entityData.set(DATA_BATTERY, Mth.clamp(battery, 0.0F, 1.0F));
   }

   public float getSignal() {
      return (Float)this.entityData.get(DATA_SIGNAL);
   }

   public boolean hasHome() {
      return (Boolean)this.entityData.get(DATA_HAS_HOME);
   }

   public BlockPos getHome() {
      return (BlockPos)this.entityData.get(DATA_HOME);
   }

   public Optional<BlockPos> getPinPoint() {
      return this.entityData.get(DATA_HAS_PIN) ? Optional.of((BlockPos)this.entityData.get(DATA_PIN)) : Optional.empty();
   }

   public Optional<UUID> getPilotId() {
      return (Optional<UUID>)this.entityData.get(DATA_PILOT);
   }

   public double heightAboveGround() {
      return this.getY() - this.groundY();
   }

   private double groundY() {
      return this.groundY(this.position());
   }

   private double groundY(Vec3 from) {
      HitResult hit = this.level().clip(new ClipContext(from, from.add(0.0, -256.0, 0.0), Block.COLLIDER, Fluid.ANY, this));
      return hit.getType() == Type.MISS ? this.level().getMinBuildHeight() : hit.getLocation().y;
   }

   private double terrainTop() {
      BlockPos home = this.getHome();
      double top = this.level().getMinBuildHeight();

      for (int i = 0; i <= 8; i++) {
         double t = i / 8.0;
         int x = Mth.floor(Mth.lerp(t, this.getX(), home.getX()));
         int z = Mth.floor(Mth.lerp(t, this.getZ(), home.getZ()));
         top = Math.max(top, (double)this.level().getHeight(Types.MOTION_BLOCKING, x, z));
      }

      return top;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(DATA_BATTERY, tag.contains("Battery") ? tag.getFloat("Battery") : 1.0F);
      this.entityData.set(DATA_MODE, tag.getInt("Mode"));
      this.entityData.set(DATA_VIEW, tag.getInt("View"));
      this.entityData.set(DATA_PALETTE, tag.getInt("Palette"));
      this.entityData.set(DATA_HIGH_GAIN, !tag.getBoolean("LowGain"));
      this.entityData.set(DATA_ZOOM, tag.contains("Zoom") ? tag.getFloat("Zoom") : 2.0F);
      this.entityData.set(DATA_IR_ZOOM, tag.contains("IrZoom") ? tag.getFloat("IrZoom") : 1.0F);
      this.gimbal.set(tag.getFloat("Tilt"), 0.0F);
      this.entityData.set(DATA_TILT, this.gimbal.tilt());
      if (tag.contains("Home")) {
         this.entityData.set(DATA_HOME, BlockPos.of(tag.getLong("Home")));
         this.entityData.set(DATA_HAS_HOME, true);
         this.homeY = tag.getDouble("HomeY");
      }

      if (tag.hasUUID("Operator")) {
         this.operator = tag.getUUID("Operator");
      }

      this.health = tag.contains("Health") ? tag.getFloat("Health") : 6.0F;
      DroneDamage damage = new DroneDamage();
      damage.load(tag);
      this.setDamage(damage);
      this.batteryFireTicks = tag.getInt("BatteryFireTicks");
      int state = tag.getInt("State");
      this.entityData.set(DATA_STATE, state != 1 && state != 4 && state != 3 ? state : 2);
      this.flight.setYaw(this.getYRot());
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("Battery", this.getBattery());
      tag.putInt("Mode", (Integer)this.entityData.get(DATA_MODE));
      tag.putInt("View", (Integer)this.entityData.get(DATA_VIEW));
      tag.putInt("Palette", this.getPalette());
      tag.putBoolean("LowGain", !this.isHighGain());
      tag.putFloat("Zoom", this.getZoom());
      tag.putFloat("IrZoom", this.getThermalZoom());
      tag.putFloat("Tilt", this.getGimbalTilt());
      tag.putInt("State", this.getState());
      tag.putFloat("Health", this.health);
      this.getDamage().save(tag);
      tag.putInt("BatteryFireTicks", this.batteryFireTicks);
      if (this.hasHome()) {
         tag.putLong("Home", this.getHome().asLong());
         tag.putDouble("HomeY", this.homeY);
      }

      if (this.operator != null) {
         tag.putUUID("Operator", this.operator);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   public static final class ThermalPalette {
      public static final String[] NAMES = new String[]{
         "White Hot", "Black Hot", "Tint", "Iron Red", "Hot Iron", "Arctic", "Medical", "Fulgurite", "Rainbow 1", "Rainbow 2"
      };
      public static final int COUNT = NAMES.length;

      private ThermalPalette() {
      }
   }
}
