package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.client.particle.Shahed136ClientVfx;
import com.fullfud.fullfud.common.item.MonitorItem;
import com.fullfud.fullfud.common.item.ShahedStrikePlannerItem;
import com.fullfud.fullfud.core.DroneExplosionEffects;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.ShahedLinkQuality;
import com.fullfud.fullfud.core.data.ShahedLinkData;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.ShahedControlPacket;
import com.fullfud.fullfud.core.network.packet.ShahedLinkPacket;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ShahedDroneEntity extends Entity implements GeoEntity {
   public static final String PLAYER_REMOTE_TAG = "fullfud_shahed_remote";
   private static final EntityDataAccessor<Float> DATA_THRUST = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.INT);
   static final EntityDataAccessor<Boolean> DATA_ON_LAUNCHER = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.BOOLEAN);
   static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.FLOAT);
   static final EntityDataAccessor<Float> DATA_SERVER_YAW = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.FLOAT);
   static final EntityDataAccessor<Float> DATA_SERVER_PITCH = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.FLOAT);
   public static final byte DAMAGE_FLAG_FUSELAGE_BURNING = 1;
   public static final byte DAMAGE_FLAG_LEFT_WING_BROKEN = 2;
   public static final byte DAMAGE_FLAG_RIGHT_WING_BROKEN = 4;
   public static final byte DAMAGE_FLAG_CRITICAL_SPIN = 8;
   static final EntityDataAccessor<Byte> DATA_DAMAGE_FLAGS = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Boolean> DATA_TEST_HOVER = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_BOOSTER = SynchedEntityData.defineId(ShahedDroneEntity.class, EntityDataSerializers.BOOLEAN);
   private Vec3 testHoverPos;
   private static final int STATUS_INTERVAL = 1;
   private static final int GHOST_BROADCAST_INTERVAL_TICKS = 2;
   private static final float FORCE_RELEASE_FAILSAFE_THRUST = 0.6F;
   static final double TICK_SECONDS = 0.05;
   static final double FUEL_CAPACITY_KG = 45.0;
   public static final float SCALE = 1.25F;
   private static final double SLOW_SPEED_SCALE = 0.5;
   private static final double WORLD_SPEED_SCALE = 0.7;
   private static final EntityDimensions SHAHEED_DIMENSIONS = EntityDimensions.scalable(3.75F, 1.25F);
   final Map<UUID, Integer> viewerDistances = new HashMap<>();
   float controlForward;
   float controlStrafe;
   float controlVertical;
   float inputMousePitchDelta;
   float inputMouseRollDelta;
   float mousePitchBacklog;
   float mouseRollBacklog;
   Vec3 linearVelocity = Vec3.ZERO;
   Vec3 lastFlightStart = Vec3.ZERO;
   double crippledHorizontalTargetSpeed = -1.0;
   double damageSmokeAccumulator;
   int projectileHitCount;
   int lastDamageSourceEntityId = -1;
   int lastDamageSourceTick = Integer.MIN_VALUE;
   double targetSpinRate;
   double wingDamageStartPitch;
   double wingDamageStartY;
   double wingDamageGroundY;
   int integratedBrokenWings;
   int burnTicks;
   int controlTimeout;
   int menuGraceTicks;
   double rollRate;
   int stationaryTicks;
   static final int STATIONARY_UNLOAD_THRESHOLD_TICKS = 200;
   double pitchRate;
   UUID ownerUUID;
   int ownerViewDistance = 8;
   int desiredChunkRadius;
   float jammerOverride;
   boolean jammerSuppressControls;
   boolean armed;
   boolean detonating;
   double launchBaselineY;
   double speedScale = 1.0;
   UUID controllingPlayer;
   ShahedRemoteControl.ControlSession controlSession;
   boolean keepChunksLoadedWithoutPlayer;
   boolean lastEngineActiveAudio;
   float lastThrustAudio;
   protected static final byte AUDIO_TYPE_SHAHED = 1;
   protected static final byte AUDIO_TYPE_SHAHED_238 = 2;
   private static final float ENGINE_IDLE_AUDIO_MIX = 0.22F;
   double fuelMass = 45.0;
   ShahedDroneEntity.FlightTelemetry telemetry = ShahedDroneEntity.FlightTelemetry.ZERO;
   double bodyYaw;
   double bodyPitch;
   double bodyRoll;
   double bodyPitchO;
   double bodyRollO;
   final Quaternionf rotationQuaternion = new Quaternionf();
   final Vector3f eulerAngles = new Vector3f();
   final Vector3f axisVector = new Vector3f();
   double engineOutput;
   boolean remoteInitialized;
   int boosterTicks;
   int launchTicks;
   double railLeft;
   ShahedMission mission;
   int launcherGraceTicks;
   ChunkPos lastSentViewCenter;
   int viewPointResyncCooldown;
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.model.idle");
   private static final RawAnimation RUN_ANIMATION = RawAnimation.begin().thenLoop("animation.model.running");
   int mountedLauncherId = -1;
   UUID mountedLauncherUuid;
   private int lerpSteps;
   private boolean hasLastServerPosition;
   private double lastServerX;
   private double lastServerY;
   private double lastServerZ;
   private Vec3 serverMotion = Vec3.ZERO;
   private boolean seatedOnLauncher;
   private double xO;
   private double yO;
   private double zO;
   protected static final float AUDIO_CRUISE_AIRSPEED = 44.0F;

   public ShahedDroneEntity(EntityType<? extends ShahedDroneEntity> entityType, Level level) {
      super(entityType, level);
      this.noPhysics = false;
      this.setNoGravity(true);
      this.launchBaselineY = this.getY();
      this.bodyYaw = this.getYRot();
      this.bodyPitch = 0.0;
      this.bodyPitchO = 0.0;
      this.bodyRoll = 0.0;
      this.bodyRollO = 0.0;
      this.setXRot((float)this.bodyPitch);
      this.engineOutput = 0.0;
      this.remoteInitialized = false;
      this.updateBoundingBox();
      this.refreshDimensions();
   }

   public static Optional<ShahedDroneEntity> find(ServerLevel level, UUID uuid) {
      Entity entity = level.getEntity(uuid);
      if (entity == null) {
         Optional<ChunkPos> lastChunk = ShahedLinkData.get(level).lastChunk(uuid);
         if (lastChunk.isPresent()) {
            ChunkPos pos = lastChunk.get();
            ShahedBroadcast.requestChunk(level, pos);
            entity = level.getEntity(uuid);
         }
      }

      return entity instanceof ShahedDroneEntity drone ? Optional.of(drone) : Optional.empty();
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_THRUST, 0.25F);
      this.entityData.define(DATA_COLOR, ShahedColor.WHITE.getId());
      this.entityData.define(DATA_ON_LAUNCHER, false);
      this.entityData.define(DATA_ROLL, 0.0F);
      this.entityData.define(DATA_SERVER_YAW, this.getYRot());
      this.entityData.define(DATA_SERVER_PITCH, this.getXRot());
      this.entityData.define(DATA_DAMAGE_FLAGS, (byte)0);
      this.entityData.define(DATA_TEST_HOVER, false);
      this.entityData.define(DATA_BOOSTER, false);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide()) {
         ShahedRemoteControl.updateJammerState(this);
      }

      if (this.isOnLauncher()) {
         if (!this.level().isClientSide) {
            ShahedLauncherMount.handleLauncherAttachment(this);
            if (this.isRemoved()) {
               return;
            }

            ShahedRemoteControl.ensureChunkTicket(this);
            ShahedBroadcast.broadcastEngineAudio(this);
            if (this.tickCount % 20 == 0) {
               ShahedBroadcast.broadcastGhostState(this);
            }
         }
      } else {
         if (this.isTestHover() && !this.level().isClientSide()) {
            if (this.testHoverPos == null) {
               this.testHoverPos = this.position();
            }

            this.setPos(this.testHoverPos.x, this.testHoverPos.y, this.testHoverPos.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.linearVelocity = Vec3.ZERO;
            this.setNoGravity(true);
            this.setThrust(0.65F);
         }

         this.bodyPitchO = this.bodyPitch;
         this.bodyRollO = this.bodyRoll;
         if (this.level().isClientSide()) {
            this.bodyRoll = ((Float)this.entityData.get(DATA_ROLL)).floatValue();
         }

         if (!this.level().isClientSide() || this.isControlledByLocalInstance()) {
            this.setXRot((float)this.bodyPitch);
            this.updateControlTimeout();
            if (!this.level().isClientSide()) {
               this.lastFlightStart = this.position();
            }

            if (!this.level().isClientSide() && this.mission != null) {
               this.mission.navigate(this);
            }

            ShahedFlight.updateFlight(this);
            if (!this.level().isClientSide()) {
               this.entityData.set(DATA_BOOSTER, this.boosterTicks > 0);
               if (this.launcherGraceTicks > 0) {
                  this.launcherGraceTicks--;
               }
            }

            if (!this.level().isClientSide()) {
               this.entityData.set(DATA_ROLL, (float)this.bodyRoll);
            }
         }

         this.handleClientSync();
         if (this.level().isClientSide() && !this.isControlledByLocalInstance()) {
            this.bodyPitch = this.getXRot();
            this.bodyYaw = this.getYRot();
            this.updateBoundingBox();
         }

         if (this.level().isClientSide() && this.isControlledByLocalInstance()) {
            this.setYRot((float)this.bodyYaw);
            this.setXRot((float)this.bodyPitch);
         }

         if (this.level().isClientSide() && this.isBoosterBurning()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Shahed136ClientVfx.boosterPlume(this));
         }

         if (this.level().isClientSide() && !this.isOnLauncher() && !(this instanceof Shahed238DroneEntity)) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Shahed136ClientVfx.tick(this));
         }

         if (!this.level().isClientSide()) {
            boolean hasMovement = this.getDeltaMovement().lengthSqr() > 4.0E-4;
            boolean activeFlight = this.getThrust() > 0.01F || this.controllingPlayer != null || this.armed || !this.viewerDistances.isEmpty();
            if (!hasMovement && !activeFlight) {
               this.stationaryTicks++;
            } else {
               this.stationaryTicks = 0;
            }

            this.updateLaunchState();
            ServerPlayer cp = this.getControllingPlayer();
            if (this.armed) {
               if (ShahedDamage.detectImpact(this)) {
                  ShahedDamage.detonate(this, this.position());
                  return;
               }

               for (Entity entity : this.level()
                  .getEntities(
                     this,
                     this.getBoundingBox().inflate(0.3),
                     e -> !e.isSpectator()
                        && e.isPickable()
                        && !(e instanceof Projectile)
                        && (this.launcherGraceTicks <= 0 || !(e instanceof ShahedLauncherEntity))
                        && (e.getId() != this.lastDamageSourceEntityId || this.tickCount - this.lastDamageSourceTick > 5)
                  )) {
                  if (this.controllingPlayer == null || !(entity instanceof ServerPlayer sp) || !this.controllingPlayer.equals(sp.getUUID())) {
                     if (this.level() instanceof ServerLevel serverLevel) {
                        DroneExplosionEffects.applyDirectImpactVehicleDamage(serverLevel, this, cp, entity);
                     }

                     ShahedDamage.detonate(this, ShahedDamage.resolveEntityImpactOrigin(this.lastFlightStart, this.position(), entity));
                     return;
                  }
               }
            }

            if (this.isSignalLostFor(cp)) {
               ShahedRemoteControl.releaseCameraFor(cp);
            }

            ShahedRemoteControl.ensureChunkTicket(this);
            ShahedRemoteControl.updateControllerBinding(this);
            if (cp != null && !this.isSignalLostFor(cp)) {
               ShahedRemoteControl.syncRemoteController(this, cp);
               ShahedRemoteControl.syncViewCenter(this, cp);
            }

            ShahedBroadcast.broadcastEngineAudio(this);
            if (this.tickCount % 2 == 0) {
               ShahedBroadcast.broadcastGhostState(this);
            }

            if (this.tickCount % 1 == 0) {
               ShahedBroadcast.broadcastStatus(this);
            }
         }
      }
   }

   protected byte getAudioDroneType() {
      return 1;
   }

   protected float computeAudioLoopPitch(float engineMix, float speedFactor, float airSpeed) {
      float throttle = 0.78F + 0.22F * engineMix;
      float overspeed = Mth.clamp((airSpeed - 44.0F) / 44.0F, 0.0F, 0.6F);
      return throttle * (1.0F + 0.9F * overspeed);
   }

   protected float computeAudioStrain(float airSpeed) {
      return Mth.clamp((airSpeed - 44.0F - 3.0F) / 16.0F, 0.0F, 1.0F);
   }

   public void lerpTo(double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport) {
      if (teleport) {
         this.setPos(x, y, z);
         this.setOldPosAndRot();
         this.lerpSteps = 0;
         this.serverMotion = Vec3.ZERO;
      } else if (this.hasLastServerPosition) {
         Vec3 displacement = new Vec3(x - this.lastServerX, y - this.lastServerY, z - this.lastServerZ);
         if (displacement.lengthSqr() > 1.0E-6) {
            this.serverMotion = ClientFlightSmoothing.packetVelocity(displacement, this.serverMotion);
         }
      } else {
         Vec3 networkMotion = this.getDeltaMovement();
         this.serverMotion = networkMotion.lengthSqr() < 100.0 ? networkMotion : Vec3.ZERO;
      }

      this.lastServerX = x;
      this.lastServerY = y;
      this.lastServerZ = z;
      this.hasLastServerPosition = true;
      this.xO = x;
      this.yO = y;
      this.zO = z;
      if (!teleport) {
         this.lerpSteps = 1;
      }
   }

   public float getVisualRoll(float partialTick) {
      return Mth.rotLerp(partialTick, (float)this.bodyRollO, (float)this.bodyRoll);
   }

   public float getVisualPitch(float partialTick) {
      return Mth.rotLerp(partialTick, (float)this.bodyPitchO, (float)this.bodyPitch);
   }

   private void handleClientSync() {
      if (this.level() instanceof ServerLevel) {
         this.entityData.set(DATA_SERVER_YAW, this.getYRot());
         this.entityData.set(DATA_SERVER_PITCH, this.getXRot());
      }

      if (this.isControlledByLocalInstance()) {
         this.lerpSteps = 0;
         this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
      } else {
         boolean receivedPacket = this.lerpSteps > 0;
         this.lerpSteps = 0;
         this.setYRot((Float)this.entityData.get(DATA_SERVER_YAW));
         this.setXRot((Float)this.entityData.get(DATA_SERVER_PITCH));
         if (this.hasLastServerPosition) {
            Vec3 latest = new Vec3(this.xO, this.yO, this.zO);
            if (this.isOnLauncher()) {
               if (receivedPacket) {
                  this.setPos(latest.x, latest.y, latest.z);
               }

               this.seatedOnLauncher = true;
            } else if (this.seatedOnLauncher) {
               if (receivedPacket) {
                  this.seatedOnLauncher = false;
                  this.setPos(latest.x, latest.y, latest.z);
                  this.setOldPosAndRot();
                  this.bodyPitch = this.getXRot();
                  this.bodyPitchO = this.bodyPitch;
                  this.serverMotion = Vec3.ZERO;
               }
            } else {
               Vec3 current = this.position();
               Vec3 motion = this.serverMotion.lengthSqr() > 1.0E-6 ? this.serverMotion : this.getDeltaMovement();
               Vec3 next = ClientFlightSmoothing.advance(current, latest, motion, receivedPacket);
               if (!(next.distanceToSqr(current) <= 1.0E-8)) {
                  Vec3 visible = next;
                  if (next.distanceToSqr(latest) > 1.0E-6) {
                     BlockHitResult hit = this.level().clip(new ClipContext(current, next, Block.COLLIDER, Fluid.NONE, this));
                     if (hit.getType() != Type.MISS && hit.getLocation().distanceToSqr(current) > 0.04) {
                        visible = hit.getLocation();
                     }
                  }

                  this.setPos(visible.x, visible.y, visible.z);
               }
            }
         }
      }
   }

   public void applyClientGhostState(
      double x,
      double y,
      double z,
      double velocityX,
      double velocityY,
      double velocityZ,
      float yaw,
      float pitch,
      float roll,
      float thrust,
      int colorId,
      boolean onLauncher,
      byte damageFlags
   ) {
      this.setPos(x, y, z);
      this.setYRot(Mth.wrapDegrees(yaw));
      this.yRotO = this.getYRot();
      this.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
      this.xRotO = this.getXRot();
      this.bodyYaw = this.getYRot();
      this.bodyPitch = this.getXRot();
      this.bodyPitchO = this.bodyPitch;
      this.bodyRoll = Mth.wrapDegrees(roll);
      this.bodyRollO = this.bodyRoll;
      this.entityData.set(DATA_ROLL, (float)this.bodyRoll);
      this.entityData.set(DATA_THRUST, Mth.clamp(thrust, 0.0F, 1.0F));
      this.entityData.set(DATA_COLOR, ShahedColor.byId(colorId).getId());
      this.entityData.set(DATA_ON_LAUNCHER, onLauncher);
      this.entityData.set(DATA_DAMAGE_FLAGS, damageFlags);
      this.noPhysics = onLauncher;
      this.setNoGravity(onLauncher);
      this.setDeltaMovement(velocityX, velocityY, velocityZ);
      this.linearVelocity = new Vec3(velocityX / 0.05, velocityY / 0.05, velocityZ / 0.05);
      this.lerpSteps = 0;
      this.updateBoundingBox();
   }

   private void updateControlTimeout() {
      if (this.controlTimeout > 0) {
         this.controlTimeout--;
      } else {
         this.controlForward = 0.0F;
         this.controlStrafe = 0.0F;
         this.controlVertical = 0.0F;
         this.inputMousePitchDelta = 0.0F;
         this.inputMouseRollDelta = 0.0F;
      }

      if (this.menuGraceTicks > 0) {
         this.menuGraceTicks--;
      }
   }

   public static int brokenWingCount(byte flags) {
      return ((flags & 2) != 0 ? 1 : 0) + ((flags & 4) != 0 ? 1 : 0);
   }

   public static byte manpadShootdownFlags(byte previous) {
      return (byte)(previous | 2 | 4 | 1 | 8);
   }

   public static double wingFallPitch(
      double initialPitch, double distanceFallen, double distanceToGround, double horizontalSpeed, double downwardSpeed, int brokenWings
   ) {
      return ShahedDamage.wingFallPitch(initialPitch, distanceFallen, distanceToGround, horizontalSpeed, downwardSpeed, brokenWings);
   }

   public static double advanceWingFallPitch(double currentPitch, double targetPitch, int brokenWings, double dt) {
      return ShahedDamage.advanceWingFallPitch(currentPitch, targetPitch, brokenWings, dt);
   }

   public static double wingLiftFraction(int brokenWings, double pitchDegrees) {
      return ShahedDamage.wingLiftFraction(brokenWings, pitchDegrees);
   }

   public static double wingDragFraction(int brokenWings, double pitchDegrees) {
      return ShahedDamage.wingDragFraction(brokenWings, pitchDegrees);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      ShahedSaveData.read(this, tag);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      ShahedSaveData.write(this, tag);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      ItemStack heldItem = player.getItemInHand(hand);
      if (heldItem.getItem() instanceof ShahedStrikePlannerItem) {
         if (player instanceof ServerPlayer serverPlayer) {
            ShahedStrikePlannerItem.open(serverPlayer, this, heldItem);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else if (heldItem.getItem() instanceof MonitorItem) {
         if (!this.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (!this.assignOwner(serverPlayer)) {
               player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
               return InteractionResult.FAIL;
            }

            MonitorItem.setLinkedDrone(heldItem, this.getUUID());
            FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> serverPlayer), new ShahedLinkPacket(this.getUUID(), true));
            String linkMsgKey = this instanceof Shahed238DroneEntity ? "message.fullfud.monitor.linked_238" : "message.fullfud.monitor.linked";
            player.displayClientMessage(Component.translatable(linkMsgKey), true);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else if (heldItem.isEmpty() && !this.level().isClientSide) {
         if (this.ownerUUID != null && !this.ownerUUID.equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
            return InteractionResult.FAIL;
         } else if (this.armed) {
            player.displayClientMessage(Component.translatable("message.fullfud.shahed.armed"), true);
            return InteractionResult.FAIL;
         } else {
            ItemStack droneStack = this.createItemStack();
            if (!player.addItem(droneStack)) {
               this.spawnAtLocation(droneStack);
            }

            String pickupMsgKey = this instanceof Shahed238DroneEntity ? "message.fullfud.shahed.picked_up_238" : "message.fullfud.shahed.picked_up";
            player.displayClientMessage(Component.translatable(pickupMsgKey), true);
            this.discard();
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public void addViewer(ServerPlayer player) {
      ShahedRemoteControl.addViewer(this, player);
   }

   public void removeViewer(ServerPlayer player) {
      ShahedRemoteControl.removeViewer(this, player);
   }

   public void applyControl(ShahedControlPacket packet, ServerPlayer sender) {
      ShahedRemoteControl.applyControl(this, packet, sender);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController[]{new AnimationController(this, "flight", 0, state -> {
         if (this.isOnLauncher()) {
            return PlayState.STOP;
         } else {
            return this.shouldUseRunningAnimation() ? state.setAndContinue(RUN_ANIMATION) : state.setAndContinue(IDLE_ANIMATION);
         }
      })});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   private boolean shouldUseRunningAnimation() {
      return this.getThrust() > 0.2F || this.linearVelocity.lengthSqr() > 4.0;
   }

   void updateBoundingBox() {
      float width = 3.75F;
      float height = 1.25F;
      float halfWidth = 1.875F;
      Vec3 center = this.position();
      double yawRad = Math.toRadians(this.getYRot());
      double cos = Math.cos(yawRad);
      double sin = Math.sin(yawRad);
      Vec3[] corners = new Vec3[]{new Vec3(-1.875, 0.0, -1.875), new Vec3(1.875, 0.0, -1.875), new Vec3(1.875, 0.0, 1.875), new Vec3(-1.875, 0.0, 1.875)};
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

      double minY = this.getY();
      double maxY = this.getY() + 1.25;
      AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
      this.setBoundingBox(box);
   }

   public AABB getBoundingBoxForCulling() {
      return super.getBoundingBoxForCulling().inflate(1.875, 1.875, 1.875);
   }

   double computeSignalDistance(ServerPlayer viewer) {
      if (this.controllingPlayer == null || !this.controllingPlayer.equals(viewer.getUUID()) || this.controlSession == null) {
         return Math.sqrt(viewer.distanceToSqr(this));
      } else if (this.controlSession.originPos == null) {
         return 0.0;
      } else {
         return !this.level().dimension().equals(this.controlSession.originDimension)
            ? Double.POSITIVE_INFINITY
            : Math.sqrt(this.controlSession.originPos.distanceToSqr(this.position()));
      }
   }

   RandomSource randomSource() {
      return this.random;
   }

   void setThrust(float thrust) {
      this.entityData.set(DATA_THRUST, thrust);
   }

   public float getThrust() {
      return (Float)this.entityData.get(DATA_THRUST);
   }

   public float getAudioEngineMix() {
      float mix = Mth.clamp(this.getThrust(), 0.0F, 1.0F);
      mix = Math.max(mix, (float)Mth.clamp(this.engineOutput, 0.0, 1.0));
      if (this.remoteInitialized || this.armed) {
         mix = Math.max(mix, 0.18F);
      }

      if (this.isOnLauncher()) {
         mix = Math.max(mix, 0.22F);
      }

      return Mth.clamp(mix, 0.0F, 1.0F);
   }

   public EntityDimensions getDimensions(Pose pose) {
      return SHAHEED_DIMENSIONS;
   }

   public byte getDamageFlags() {
      return (Byte)this.entityData.get(DATA_DAMAGE_FLAGS);
   }

   public boolean isFuselageBurning() {
      return (this.getDamageFlags() & 1) != 0;
   }

   public boolean isLeftWingBroken() {
      return (this.getDamageFlags() & 2) != 0;
   }

   public boolean isRightWingBroken() {
      return (this.getDamageFlags() & 4) != 0;
   }

   public boolean isCriticalSpin() {
      return (this.getDamageFlags() & 8) != 0;
   }

   public boolean isWingBroken() {
      return this.isLeftWingBroken() || this.isRightWingBroken();
   }

   public boolean isDamaged() {
      return this.getDamageFlags() != 0 || this.projectileHitCount > 0;
   }

   public boolean isTestHover() {
      return (Boolean)this.entityData.get(DATA_TEST_HOVER);
   }

   public void setTestHover(boolean hover) {
      this.entityData.set(DATA_TEST_HOVER, hover);
      if (hover) {
         this.testHoverPos = this.position();
         this.bodyYaw = this.getYRot();
         this.bodyPitch = this.getXRot();
         this.bodyRoll = 0.0;
         this.setNoGravity(true);
         this.setDeltaMovement(Vec3.ZERO);
         this.linearVelocity = Vec3.ZERO;
         this.setThrust(0.65F);
         this.updateBoundingBox();
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (this.level().isClientSide() || this.isRemoved()) {
         return false;
      } else if (this.isOnLauncher()) {
         return super.hurt(source, amount);
      } else {
         ShahedDamage.handleDamageHit(this, source, amount);
         return true;
      }
   }

   public void interceptedAt(Vec3 impactPos, boolean direct) {
      if (!this.level().isClientSide() && !this.isRemoved() && !this.isOnLauncher()) {
         if (direct) {
            ShahedDamage.detonate(this, impactPos);
         } else {
            this.shootDownByManpad(impactPos);
         }
      }
   }

   public void shootDownByManpad(Vec3 impactPos) {
      ShahedDamage.shootDownByManpad(this, impactPos);
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public ShahedColor getColor() {
      return ShahedColor.byId((Integer)this.entityData.get(DATA_COLOR));
   }

   public void setColor(ShahedColor color) {
      this.entityData.set(DATA_COLOR, color.getId());
   }

   public void setSpeedScale(double scale) {
      if (Double.isFinite(scale) && !(scale <= 0.0)) {
         this.speedScale = Mth.clamp(scale, 0.1, 2.0);
      } else {
         this.speedScale = 1.0;
      }
   }

   public double getSpeedScale() {
      return this.speedScale;
   }

   public ItemStack createItemStack() {
      return this.isSlowVariant()
         ? new ItemStack((ItemLike)FullfudRegistries.SHAHED_ITEM_SLOW.get())
         : new ItemStack((ItemLike)FullfudRegistries.SHAHED_ITEM.get());
   }

   protected boolean isSlowVariant() {
      return Math.abs(this.resolveSpeedScale() - 0.5) <= 0.001;
   }

   ShahedFlight.Powerplant powerplant() {
      return ShahedFlight.Powerplant.PROP;
   }

   public boolean isBoosterBurning() {
      return (Boolean)this.entityData.get(DATA_BOOSTER);
   }

   public String flightDebug() {
      return String.format(
         Locale.ROOT,
         "air=%.1f aoa=%.1f slip=%.1f engine=%.2f fuel=%.1f diving=%s",
         this.telemetry.airSpeed(),
         this.telemetry.angleOfAttack(),
         this.telemetry.slipAngle(),
         this.engineOutput,
         this.fuelMass,
         this.mission != null && this.mission.diving
      );
   }

   public boolean hasMission() {
      return this.mission != null;
   }

   public boolean startMission(List<Vec3> waypoints, Vec3 target, double cruiseY) {
      if (!this.level().isClientSide() && !this.armed && (!this.remoteInitialized || this.isOnLauncher())) {
         this.mission = new ShahedMission(target, cruiseY, this.random.nextDouble() * Math.PI * 2.0);
         this.mission.waypoints.addAll(waypoints.subList(0, Math.min(waypoints.size(), 15)));
         if (this.isOnLauncher()) {
            ShahedLauncherEntity launcher = ShahedLauncherMount.resolveLauncher(this);
            if (launcher != null) {
               this.launchFromLauncher(launcher);
               return true;
            }
         }

         ShahedLauncherMount.launchFromGround(this);
         return true;
      } else {
         return false;
      }
   }

   double resolveSpeedScale() {
      return this.speedScale > 0.0 ? this.speedScale : 1.0;
   }

   public double flightScale() {
      return this.resolveFlightScale();
   }

   double resolveFlightScale() {
      return this.resolveSpeedScale() * 0.7;
   }

   public void setLaunchVelocity(Vec3 velocity) {
      this.linearVelocity = velocity;
      this.setDeltaMovement(this.linearVelocity.scale(0.05));
   }

   public boolean isOnLauncher() {
      return (Boolean)this.entityData.get(DATA_ON_LAUNCHER);
   }

   public UUID getLauncherUuid() {
      return this.mountedLauncherUuid;
   }

   public void mountLauncher(ShahedLauncherEntity launcher) {
      ShahedLauncherMount.mountLauncher(this, launcher);
   }

   public void launchFromLauncher(ShahedLauncherEntity launcher) {
      ShahedLauncherMount.launchFromLauncher(this, launcher);
   }

   public void releaseFromLauncher(Vec3 velocity, float launcherYaw) {
      ShahedLauncherMount.releaseFromLauncher(this, velocity, launcherYaw);
   }

   public void remove(RemovalReason reason) {
      if (this.level().isClientSide() && !(this instanceof Shahed238DroneEntity)) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Shahed136ClientVfx.remove(this.getUUID()));
      }

      if (!this.level().isClientSide()) {
         ServerPlayer controller = this.getControllingPlayer();
         if (controller != null) {
            ShahedRemoteControl.forceReturnCamera(controller);
            this.endRemoteControl(controller);
         } else if (this.controllingPlayer != null && this.level() instanceof ServerLevel serverLevel) {
            ServerPlayer offlineController = serverLevel.getServer().getPlayerList().getPlayer(this.controllingPlayer);
            if (offlineController != null) {
               ShahedRemoteControl.forceReturnCamera(offlineController);
               this.endRemoteControl(offlineController);
            } else {
               this.endRemoteControl(null);
            }
         }

         if (this.level() instanceof ServerLevel serverLevelx) {
            ShahedBroadcast.broadcastEngineStop(this, serverLevelx);
            if (reason.shouldDestroy() && !this.detonating) {
               ShahedBroadcast.broadcastGhostRemoval(this, serverLevelx);
            }

            if (reason.shouldDestroy()) {
               ShahedLinkData.get(serverLevelx).forget(this.getUUID());
            } else {
               ShahedLinkData.get(serverLevelx).unlink(this.getUUID());
            }
         }

         this.viewerDistances.clear();
         ShahedRemoteControl.releaseChunkTicket(this);
      }

      super.remove(reason);
   }

   public void onAddedToWorld() {
      super.onAddedToWorld();
      if (!this.level().isClientSide() && this.ownerUUID != null && this.level() instanceof ServerLevel serverLevel) {
         ShahedLinkData.get(serverLevel).link(this.getUUID(), this.ownerUUID);
         ShahedRemoteControl.recalcDesiredChunkRadius(this);
         ShahedRemoteControl.ensureChunkTicket(this);
      }
   }

   public boolean assignOwner(ServerPlayer player) {
      if (player == null) {
         return false;
      } else {
         UUID playerId = player.getUUID();
         if (this.ownerUUID != null && !this.ownerUUID.equals(playerId)) {
            return false;
         } else {
            this.ownerUUID = playerId;
            this.ownerViewDistance = ShahedRemoteControl.resolveViewDistance(player);
            if (this.level() instanceof ServerLevel serverLevel) {
               ShahedLinkData.get(serverLevel).link(this.getUUID(), this.ownerUUID);
            }

            ShahedRemoteControl.recalcDesiredChunkRadius(this);
            ShahedRemoteControl.ensureChunkTicket(this);
            return true;
         }
      }
   }

   public Optional<UUID> getOwnerUUID() {
      return Optional.ofNullable(this.ownerUUID);
   }

   public boolean isKeepChunksLoadedWithoutPlayer() {
      return this.keepChunksLoadedWithoutPlayer;
   }

   public void setKeepChunksLoadedWithoutPlayer(boolean keep) {
      this.keepChunksLoadedWithoutPlayer = keep;
      if (!keep) {
         ShahedRemoteControl.releaseChunkTicket(this);
      }
   }

   ServerPlayer getControllingPlayer() {
      return this.controllingPlayer != null && this.level() instanceof ServerLevel serverLevel
         ? serverLevel.getServer().getPlayerList().getPlayer(this.controllingPlayer)
         : null;
   }

   private void updateLaunchState() {
      if (!this.armed && this.launchTicks <= 0) {
         double altitudeGain = this.getY() - this.launchBaselineY;
         double verticalSpeed = Math.abs(this.linearVelocity.y);
         if (altitudeGain > 1.5 || verticalSpeed > 5.0) {
            this.armed = true;
         }
      }
   }

   public void initializePlacement(double yPosition) {
      this.launchBaselineY = yPosition;
      this.armed = false;
      this.linearVelocity = Vec3.ZERO;
      this.setDeltaMovement(Vec3.ZERO);
      this.controlForward = 0.0F;
      this.controlStrafe = 0.0F;
      this.controlVertical = 0.0F;
      this.inputMousePitchDelta = 0.0F;
      this.inputMouseRollDelta = 0.0F;
      this.rollRate = 0.0;
      this.pitchRate = 0.0;
      this.fuelMass = 45.0;
      this.telemetry = ShahedDroneEntity.FlightTelemetry.ZERO;
      this.bodyYaw = this.getYRot();
      this.bodyPitch = 0.0;
      this.bodyPitchO = 0.0;
      this.bodyRoll = 0.0;
      this.bodyRollO = 0.0;
      this.setXRot((float)this.bodyPitch);
      this.engineOutput = 0.0;
      this.remoteInitialized = false;
   }

   public boolean beginRemoteControl(ServerPlayer player) {
      return ShahedRemoteControl.beginRemoteControl(this, player);
   }

   public void endRemoteControl(ServerPlayer player) {
      ShahedRemoteControl.endRemoteControl(this, player);
   }

   public void forceReleaseControlFor(UUID playerId) {
      if (playerId != null && this.controllingPlayer != null && this.controllingPlayer.equals(playerId)) {
         this.applyForcedReleaseFailsafe();
         this.controllingPlayer = null;
         this.controlSession = null;
      }
   }

   private void applyForcedReleaseFailsafe() {
      this.controlForward = 0.0F;
      this.controlStrafe = 0.0F;
      this.controlVertical = 0.0F;
      this.inputMousePitchDelta = 0.0F;
      this.inputMouseRollDelta = 0.0F;
      this.controlTimeout = 0;
      this.menuGraceTicks = 0;
      this.rollRate = 0.0;
      this.pitchRate = 0.0;
      if (this.isOnLauncher() && !this.remoteInitialized && !this.armed) {
         this.setThrust(0.0F);
         this.engineOutput = 0.0;
         this.linearVelocity = Vec3.ZERO;
         this.setDeltaMovement(Vec3.ZERO);
      } else {
         this.setThrust(0.6F);
         this.engineOutput = Math.min(this.engineOutput, 0.6F);
      }
   }

   public static void forceReleaseFromPersistentData(MinecraftServer server, UUID playerId, CompoundTag tag) {
      ShahedRemoteControl.forceReleaseFromPersistentData(server, playerId, tag);
   }

   public static void forceRestoreFromPersistentData(ServerPlayer player, CompoundTag tag) {
      ShahedRemoteControl.forceRestoreFromPersistentData(player, tag);
   }

   boolean isSignalLostFor(ServerPlayer p) {
      return p == null || ShahedLinkQuality.isSignalLost(this.computeSignalDistance(p));
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 1.6777216E7;
   }

   record FlightTelemetry(
      float airSpeed, float groundSpeed, float verticalSpeed, float angleOfAttack, float slipAngle, float throttle, float fuelKg, float airDensity
   ) {
      static final ShahedDroneEntity.FlightTelemetry ZERO = new ShahedDroneEntity.FlightTelemetry(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   private record OrientationBasis(Vec3 forward, Vec3 up, Vec3 right) {
   }
}
