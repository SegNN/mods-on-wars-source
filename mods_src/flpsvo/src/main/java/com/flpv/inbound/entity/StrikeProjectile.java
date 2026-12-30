package com.flpv.inbound.entity;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.entity.flight.ChunkHold;
import com.flpv.inbound.entity.flight.ProximityFuse;
import com.flpv.inbound.entity.flight.TargetAreaHold;
import com.flpv.inbound.guidance.AltitudeHold;
import com.flpv.inbound.guidance.Autopilot;
import com.flpv.inbound.guidance.Bearing;
import com.flpv.inbound.guidance.Craft;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.guidance.Mission;
import com.flpv.inbound.guidance.Route;
import com.flpv.inbound.strike.CameraLink;
import com.flpv.inbound.strike.FlightLog;
import com.flpv.inbound.strike.FlightTickets;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.StrikeService;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.strike.VirtualFlights;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.target.TargetTracker;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Nbt;
import com.flpv.inbound.util.Relief;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.util.TerrainSurvey;
import com.flpv.inbound.warhead.DebrisSpawner;
import com.flpv.inbound.warhead.Warheads;
import java.lang.StackWalker.StackFrame;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public abstract class StrikeProjectile extends Entity implements IEntityAdditionalSpawnData {
   private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_SPEED = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Vector3f> DATA_VELOCITY = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.OPTIONAL_UUID);
   private static final EntityDataAccessor<Boolean> DATA_NUCLEAR = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_HIDDEN = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> DATA_PURSUIT = SynchedEntityData.defineId(StrikeProjectile.class, EntityDataSerializers.BYTE);
   private static final int AREA_WAIT_LIMIT = 1200;
   private static final double BELOW_AIM = 16.0;
   private static final int PRELOAD_TICKS = 300;
   public static final int AREA_TICK_LEAD = 160;
   public final FlightController flight = new FlightController(0.0F, 0.0F);
   public double speed;
   @Nullable
   public TargetTracker tracker;
   public int age;
   public float health = -1.0F;
   @Nullable
   private Air pinnedAir;
   private long pinnedAirTime;
   public final AltitudeHold altitude = new AltitudeHold();
   public final Craft craft = new Craft() {
      @Override
      public Vec3 position() {
         return StrikeProjectile.this.position();
      }

      @Override
      public FlightController flight() {
         return StrikeProjectile.this.flight;
      }

      @Override
      public AltitudeHold altitude() {
         return StrikeProjectile.this.altitude;
      }

      @Override
      public double speed() {
         return StrikeProjectile.this.speed;
      }

      @Override
      public void setSpeed(double var1) {
         StrikeProjectile.this.speed = var1;
      }

      @Override
      public FlightPhase phase() {
         return StrikeProjectile.this.flightPhase();
      }

      @Override
      public int phaseAge() {
         return StrikeProjectile.this.phaseAge();
      }

      @Override
      public void setPhase(FlightPhase var1) {
         StrikeProjectile.this.setPhase(var1);
      }

      @Override
      public double relief(int var1, int var2) {
         return StrikeProjectile.this.relief(StrikeProjectile.this.level(), var1, var2);
      }

      @Override
      public Relief reliefSurvey() {
         return Terrain.relief(StrikeProjectile.this.level(), StrikeProjectile.this.virtual ? Terrain.Allowed.VIRTUAL_RELIEF : Terrain.Allowed.RELIEF);
      }

      @Override
      public double clearAlong(Vec3 var1, double var2) {
         return StrikeProjectile.this.clearAlong(StrikeProjectile.this.level(), var1, var2);
      }
   };
   @Nullable
   public Route route;
   @Nullable
   public Vec3 launchPos;
   @Nullable
   private Mission mission;
   @Nullable
   public Loadout.Nuke nuclear;
   private int phaseStart;
   private byte clientPhase = -1;
   private int readyTicks;
   private int sirenLead = -1;
   private boolean virtual;
   private int areaWait;
   private boolean arrived;
   @Nullable
   private Vec3 grounded;
   private TargetAreaHold aimArea = new TargetAreaHold();
   private final ChunkHold chunks = new ChunkHold();
   private final ArrivalQueue arrivals = new ArrivalQueue();
   protected int flightClearance;
   static final double SURVEY_AHEAD = 1024.0;
   public static final double DRAW_RANGE = 1024.0;
   private static final Set<StrikeProjectile> LIVE = new LinkedHashSet<>();

   public StrikeProjectile(EntityType<? extends StrikeProjectile> var1, Level var2) {
      super(var1, var2);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public abstract WeaponType weapon();

   public WeaponSpec.Airframe airframe() {
      return this.weapon().spec().airframe();
   }

   public final double noseLength() {
      return this.airframe().noseLength();
   }

   public final double cruiseSpeed() {
      return this.airframe().cruiseSpeed();
   }

   private Mission mission() {
      if (this.mission == null) {
         this.mission = Mission.of(this.airframe().range());
      }

      return this.mission;
   }

   public final void setMission(Mission var1) {
      this.mission = var1;
   }

   public final boolean exhausted() {
      return this.mission().exhausted();
   }

   public double rangeLeft() {
      return this.mission().range();
   }

   public final float maxHealth() {
      return this.airframe().health();
   }

   public boolean fliesVirtually() {
      return true;
   }

   public final double clearance() {
      return this.airframe().clearance();
   }

   public final void setFlightClearance(int var1) {
      this.flightClearance = Mth.clamp(var1, 0, 120);
   }

   @Nullable
   public final WeaponSpec.LaunchProfile launchProfile() {
      return this.airframe().launchProfile();
   }

   public int readyTicks() {
      return this.readyTicks;
   }

   public int launchTicksLeft() {
      WeaponSpec.LaunchProfile var1 = this.launchProfile();
      if (var1 == null) {
         return 0;
      } else {
         return switch (this.flightPhase()) {
            case READY -> Math.max(0, this.readyTicks - this.phaseAge()) + var1.ignitionTicks() + var1.boostTicks();
            case IGNITION -> Math.max(0, var1.ignitionTicks() - this.phaseAge()) + var1.boostTicks();
            case BOOST -> Math.max(0, var1.boostTicks() - this.phaseAge());
            default -> 0;
         };
      }
   }

   public void launch(Vec3 var1, Target var2, Vec3 var3, @Nullable UUID var4) {
      this.tracker = new TargetTracker(var2, var3);
      float[] var5 = FlightController.anglesTo(var1, var3);
      this.flight.set(var5[0], 0.0F);
      this.moveTo(var1.x, var1.y, var1.z, var5[0], 0.0F);
      this.yRotO = var5[0];
      this.launchPos = var1;
      this.entityData.set(DATA_OWNER, Optional.ofNullable(var4));
      this.syncAim();
      this.syncSpeed();
   }

   public void placeOnLauncher(Vec3 var1, float var2, float var3, int var4, int var5, Target var6, Vec3 var7, @Nullable UUID var8) {
      this.entityData.set(DATA_HIDDEN, var5);
      this.launch(var1, var6, var7, var8);
      this.flight.set(var2, -var3);
      this.moveTo(var1.x, var1.y, var1.z, var2, -var3);
      this.yRotO = var2;
      this.xRotO = -var3;
      this.speed = 0.0;
      this.readyTicks = var4;
      this.altitude.reset(var1.y);
      this.setPhase(FlightPhase.READY);
   }

   public void armSiren(int var1) {
      this.sirenLead = var1;
   }

   @Nullable
   public Route route() {
      return this.route;
   }

   public void setRoute(@Nullable Route var1) {
      this.route = var1;
      this.mission = Mission.plan(this.pathToAim() + this.descent(), this.cruiseSpeed()).extend(this.extraRange());
   }

   private double descent() {
      return this.route != null && !this.route.finished() && this.tracker != null ? Math.max(0.0, this.getY() - this.tracker.point().y) : 0.0;
   }

   public double extraRange() {
      return 0.0;
   }

   public double plannedPathLeft() {
      return this.pathToAim() + this.descent();
   }

   public final double pathToAim() {
      Vec3 var1 = this.tracker == null ? this.position() : this.tracker.point();
      return this.route != null && !this.route.finished() ? this.route.remaining(this.position(), var1) : this.position().distanceTo(var1);
   }

   public void seed(long var1) {
      this.random.setSeed(var1);
      this.pinAir(Math.floorMod(var1, 720000L));
   }

   private void pinAir(long var1) {
      this.pinnedAirTime = var1;
      this.pinnedAir = Air.of(var1, 1.0, 0.0, 0.0);
   }

   final void shareAir(StrikeProjectile var1) {
      var1.pinnedAir = this.pinnedAir;
      var1.pinnedAirTime = this.pinnedAirTime;
   }

   public final Air air() {
      return this.pinnedAir != null ? this.pinnedAir : Air.of(this.level());
   }

   public void setNuclear(@Nullable Loadout.Nuke var1) {
      this.nuclear = var1;
      this.entityData.set(DATA_NUCLEAR, var1 != null);
   }

   public boolean isNuclear() {
      return (Boolean)this.entityData.get(DATA_NUCLEAR);
   }

   @Nullable
   public UUID ownerId() {
      return (UUID)((Optional)this.entityData.get(DATA_OWNER)).orElse(null);
   }

   @Nullable
   public ServerPlayer ownerPlayer() {
      UUID var1 = this.ownerId();
      return var1 != null && this.level() instanceof ServerLevel var3 ? var3.getServer().getPlayerList().getPlayer(var1) : null;
   }

   public StrikeProjectile.Pursuit pursuit() {
      return StrikeProjectile.Pursuit.values()[Mth.clamp((Byte)this.entityData.get(DATA_PURSUIT), 0, StrikeProjectile.Pursuit.values().length - 1)];
   }

   public Vec3 aimPoint() {
      Vector3f var1 = (Vector3f)this.entityData.get(DATA_AIM);
      return new Vec3(var1.x, var1.y, var1.z);
   }

   public FlightPhase flightPhase() {
      return FlightPhase.byId((Byte)this.entityData.get(DATA_PHASE));
   }

   public void setPhase(FlightPhase var1) {
      if (var1.ordinal() != (Byte)this.entityData.get(DATA_PHASE)) {
         this.entityData.set(DATA_PHASE, (byte)var1.ordinal());
         this.phaseStart = this.age;
      }
   }

   public int phaseAge() {
      return this.age - this.phaseStart;
   }

   public boolean boosterLit() {
      return this.flightPhase().boosterLit();
   }

   public float roll() {
      return (Float)this.entityData.get(DATA_ROLL);
   }

   public Vec3 velocity() {
      if (!this.level().isClientSide) {
         return this.getDeltaMovement();
      } else {
         Vector3f var1 = (Vector3f)this.entityData.get(DATA_VELOCITY);
         return new Vec3(var1.x, var1.y, var1.z);
      }
   }

   public double speed() {
      return this.level().isClientSide ? ((Float)this.entityData.get(DATA_SPEED)).floatValue() : this.speed;
   }

   public int age() {
      return this.age;
   }

   public boolean isActive() {
      return this.flightPhase() != FlightPhase.READY || this.phaseAge() >= (Integer)this.entityData.get(DATA_HIDDEN);
   }

   public boolean targetLost() {
      return this.tracker != null && this.tracker.isLost();
   }

   @Nullable
   public Target target() {
      return this.tracker == null ? null : this.tracker.target();
   }

   public final boolean isGrounded() {
      return this.grounded != null;
   }

   public boolean isVirtual() {
      return this.virtual;
   }

   public void markVirtual() {
      this.virtual = true;
   }

   public final void handOverTargetArea(StrikeProjectile var1) {
      if (var1 != this && var1.level() == this.level() && var1.getUUID().equals(this.getUUID()) && var1.aimArea.isEmpty()) {
         var1.aimArea = this.aimArea;
         this.aimArea = new TargetAreaHold();
      } else {
         throw new IllegalArgumentException("Target area handover needs a fresh copy of the same mission");
      }
   }

   public int etaTicks() {
      if (this.tracker == null) {
         return 0;
      } else {
         double var1 = Math.max(this.cruiseSpeed(), this.speed);
         return (int)Math.ceil(this.pathToAim() / var1) + this.launchTicksLeft();
      }
   }

   public final void settleAim(Vec3 var1) {
      this.tracker.settle(var1);
      this.syncAim();
   }

   public boolean retarget(Target var1, Vec3 var2) {
      if (this.tracker != null && this.acceptsRetarget()) {
         this.mission().retarget(this.tracker.retarget(var1, var2));
         if (this.route != null) {
            this.route.skip();
         }

         this.releaseTargetArea();
         this.syncAim();
         this.onRetarget();
         return true;
      } else {
         return false;
      }
   }

   public boolean climbs() {
      return true;
   }

   public boolean acceptsRetarget() {
      return true;
   }

   public void onRetarget() {
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         this.clientLerp();
         this.age++;
      } else {
         try {
            this.age++;
            if (this.tracker == null) {
               Inbound.LOG
                  .warn(
                     "Projectile {} {} at {} has no target (load failure or spawned without launch), removed",
                     new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition()}
                  );
               this.discard();
               return;
            }

            ServerLevel var1 = (ServerLevel)this.level();
            if (this.grounded != null) {
               Vec3 var2 = this.grounded;
               this.grounded = null;
               if (this.armed()) {
                  this.impact(var1, var2, (Entity)null);
               } else {
                  this.crashUnarmed(var1, var2);
               }

               return;
            }

            if (this.chunks.isEmpty()) {
               this.chunks.update(var1, this.getUUID(), this.position(), this.flight.forward(), this.speed, this.lookAhead(var1));
            }

            this.serverTick(var1);
            if (this.isRemoved()) {
               return;
            }

            this.updateVelocity();
            this.mission().spend(this.getDeltaMovement().length());
            this.checkSiren(var1);
            this.holdTargetArea(var1);
            this.surveyAhead(var1);
            this.syncSpeed();
         } catch (RuntimeException var3) {
            Inbound.LOG
               .error(
                  "Projectile {} {} at {} failed with an exception and was removed",
                  new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition(), var3}
               );
            this.discard();
         }
      }
   }

   public final void virtualTick(ServerLevel var1) {
      this.virtual = true;

      try {
         this.age++;
         if (this.tracker == null) {
            Inbound.LOG
               .warn(
                  "Projectile {} {} off-world at {} has no target (load failure), removed",
                  new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition()}
               );
            this.discard();
            return;
         }

         this.xo = this.getX();
         this.yo = this.getY();
         this.zo = this.getZ();
         this.serverTick(var1);
         if (this.isRemoved()) {
            return;
         }

         this.updateVelocity();
         this.mission().spend(this.getDeltaMovement().length());
         this.checkSiren(var1);
         this.holdTargetArea(var1);
         this.surveyAhead(var1);
      } catch (RuntimeException var3) {
         Inbound.LOG
            .error(
               "Projectile {} {} off-world at {} failed with an exception and was removed",
               new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition(), var3}
            );
         this.discard();
      }
   }

   public boolean canMaterialize(ServerLevel var1) {
      if (!this.arrived) {
         boolean var3 = FlightTickets.watched(var1, this.position(), 0.0);
         if (var3) {
            this.chunks.update(var1, this.getUUID(), this.position(), this.flight.forward(), this.speed, true);
         } else if (!this.chunks.isEmpty()) {
            this.chunks.release(var1, this.getUUID());
         }

         return this.clearAhead(var1, this.position());
      } else {
         BlockPos var2 = BlockPos.containing(this.position());
         return var1.isPositionEntityTicking(var2) && Terrain.ready(var1, var2);
      }
   }

   private boolean clearAhead(ServerLevel var1, Vec3 var2) {
      return VirtualFlights.clearAhead(
         var2,
         this.flight.forward(),
         this.speed,
         (var1x, var2x) -> Terrain.ready(var1, var1x, var2x) && var1.isPositionEntityTicking(new BlockPos(var1x << 4, 0, var2x << 4))
      );
   }

   public void materialize(ServerLevel var1) {
      this.virtual = false;
      if (!this.flightPhase().onLauncher() && this.grounded == null) {
         double var2 = Math.min(Math.max(80.0, this.speed * 5.0), this.pathLeft());
         double var4 = this.reliefStraightAhead(var1, var2) + this.clearance();
         if (this.getY() < var4) {
            this.setPos(this.getX(), var4, this.getZ());
            this.altitude.reset(var4);
         }
      }

      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      this.setYRot(this.flight.yaw());
      this.setXRot(this.flight.pitch());
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
      this.holdChunks(var1);
   }

   public void holdChunks(ServerLevel var1) {
      this.chunks.update(var1, this.getUUID(), this.position(), this.flight.forward(), this.speed, this.lookAhead(var1));
   }

   private boolean lookAhead(ServerLevel var1) {
      return this.flightPhase().launching() || this.aimArea.ticking() || FlightTickets.watched(var1, this.position(), 0.0);
   }

   private double pathLeft() {
      Vec3 var1 = this.pathEnd();
      if (var1 == null) {
         return Double.POSITIVE_INFINITY;
      } else {
         double var2 = var1.x - this.getX();
         double var4 = var1.z - this.getZ();
         double var6 = var2 * var2 + var4 * var4;
         Vec3 var8 = this.flight.forward();
         return var6 > 1.0 && var8.x * var2 + var8.z * var4 <= 0.0 ? Double.POSITIVE_INFINITY : Math.sqrt(var6);
      }
   }

   @Nullable
   public Vec3 pathEnd() {
      return this.tracker != null && this.onFinalLeg() ? this.tracker.point() : null;
   }

   public void holdTargetArea(ServerLevel var1) {
      if (this.tracker != null && !this.isRemoved()) {
         Vec3 var2 = this.grounded != null ? this.grounded : this.areaCenter();
         this.aimArea
            .hold(
               var1,
               this.getUUID(),
               this.position(),
               var2,
               this.preloadDistance(),
               this.targetArea(),
               this.targetAreaTicks(),
               this.visibleLeg(),
               this.route,
               this.age
            );
      }
   }

   public Vec3 areaCenter() {
      return this.tracker.point();
   }

   public boolean targetAreaTicks() {
      return this.grounded != null || this.etaTicks() <= 160;
   }

   public final double visibleLeg() {
      return this.airframe().visibleLeg();
   }

   public double preloadDistance() {
      return Math.max(400.0, Math.max(this.speed, this.cruiseSpeed()) * 300.0);
   }

   public final boolean aimAreaReady(ServerLevel var1, Vec3 var2) {
      BlockPos var3 = BlockPos.containing(var2);
      return Terrain.ready(var1, var3) && var1.isPositionEntityTicking(var3);
   }

   public final boolean waitForAimArea(Vec3 var1) {
      if (++this.areaWait > 1200) {
         Inbound.LOG
            .warn(
               "Projectile {} {} gave up waiting for target area {} to load, removed",
               new Object[]{this.getType().getDescriptionId(), this.getUUID(), BlockPos.containing(var1)}
            );
         this.discard();
         return false;
      } else {
         return true;
      }
   }

   private void releaseTargetArea() {
      if (this.level() instanceof ServerLevel var2) {
         this.aimArea.release(var2, this.getUUID());
      }
   }

   public int targetArea() {
      return 4;
   }

   private void checkSiren(ServerLevel var1) {
      if (this.sirenLead >= 0 && !this.isRemoved() && this.tracker != null && this.etaTicks() <= this.sirenLead) {
         this.sirenLead = -1;
         StrikeService.siren(var1, this.weapon(), this.tracker.point());
      }
   }

   public boolean launchTick(ServerLevel var1) {
      WeaponSpec.LaunchProfile var2 = this.launchProfile();
      FlightPhase var3 = this.flightPhase();
      if (var2 != null && var3.launching()) {
         switch (var3) {
            case READY:
               this.speed = 0.0;
               if (this.phaseAge() >= this.readyTicks) {
                  this.setPhase(FlightPhase.IGNITION);
               }
               break;
            case IGNITION:
               this.speed = 0.0;
               if (this.phaseAge() >= var2.ignitionTicks()) {
                  this.setPhase(FlightPhase.BOOST);
               }
               break;
            default:
               this.speed = var2.boost(this.flight, this.speed, this.phaseAge());
               if (!this.advance(var1, this.tracker.point(), 0.0)) {
                  return true;
               }

               if (this.phaseAge() >= var2.boostTicks()) {
                  this.separate(var1);
                  this.setPhase(FlightPhase.CLIMB);
               }
         }

         return true;
      } else {
         return false;
      }
   }

   public void separate(ServerLevel var1) {
      SpentBoosterEntity.spawn(var1, this, this.noseLength());
   }

   public abstract void serverTick(ServerLevel var1);

   public void impact(ServerLevel var1, Vec3 var2, @Nullable Entity var3) {
      this.discard();
      Warheads.detonate(var1, this.weapon(), var2, this, this.ownerId());
   }

   public boolean recall(ServerLevel var1) {
      if (!this.recallable()) {
         return false;
      } else {
         Inbound.LOG.debug("Projectile {} {} self-destructed on recall at {}", new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition()});
         this.crash(var1, this.position().add(this.flight.forward().scale(this.noseLength())));
         return true;
      }
   }

   public boolean recallable() {
      return true;
   }

   public void crash(ServerLevel var1, Vec3 var2) {
      this.discard();
      Warheads.whenReady(
         var1, var2, Warheads.reach(1.5F), var2x -> var2x.explode(this, var2.x, var2.y, var2.z, 1.5F, false, ExplosionInteraction.NONE)
      );
   }

   public final void crashUnarmed(ServerLevel var1, Vec3 var2) {
      Inbound.LOG
         .debug(
            "Projectile {} {} crashed before arming at {} (phase {})",
            new Object[]{this.getType().getDescriptionId(), this.getUUID(), BlockPos.containing(var2), this.flightPhase()}
         );
      int var3 = Math.floorMod(Math.round(this.flight.yaw() / 10.0F) * 10, 360);
      StrikeWorld.get(var1)
         .flightLog()
         .note(
            this.getType().getDescriptionId(),
            FlightLog.Event.CRASHED,
            BlockPos.containing(var2),
            this.targetLost(),
            0,
            "heading " + var3 + "°, phase " + this.flightPhase().getSerializedName()
         );
      this.crash(var1, var2);
   }

   public Vec3 updateTarget(ServerLevel var1) {
      boolean var2 = this.weapon().spec().tracking() == WeaponSpec.Tracking.CAMERA;
      this.mission().chase(this.tracker.tick(var1, var3x -> var2 && CameraLink.holds(var1, this, this.tracker.target().subject(), var3x)));
      StrikeProjectile.Pursuit var3 = var2 && this.tracker.target() instanceof Target.Sighted && !this.tracker.isLost()
         ? (this.tracker.inSight() ? StrikeProjectile.Pursuit.HELD : StrikeProjectile.Pursuit.WAITING)
         : StrikeProjectile.Pursuit.NONE;
      this.entityData.set(DATA_PURSUIT, (byte)var3.ordinal());
      if (this.tracker.isLost() && this.mission().lose(this.plannedPathLeft(), this.cruiseSpeed())) {
         this.onTargetLost(var1);
      }

      this.syncAim();
      return this.tracker.point();
   }

   private void onTargetLost(ServerLevel var1) {
      BlockPos var2 = BlockPos.containing(this.tracker.point());
      int var3 = (int)(Math.max(0.0, this.rangeLeft()) / this.cruiseSpeed()) / 20;
      Inbound.LOG
         .debug(
            "Projectile {} {} at {} lost its target, heading to {}, endurance {} s",
            new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition(), var2, var3}
         );
      StrikeWorld.get(var1)
         .flightLog()
         .note(this.getType().getDescriptionId(), this.tracker.outOfReach() ? FlightLog.Event.LOST_OUT_OF_REACH : FlightLog.Event.LOST_GONE, var2, true, var3);
   }

   private void noteExpired(ServerLevel var1, Vec3 var2, FlightLog.Event var3) {
      Inbound.LOG
         .debug(
            "Projectile {} {} did not reach {}, out of endurance ({}) at {}",
            new Object[]{this.getType().getDescriptionId(), this.getUUID(), BlockPos.containing(var2), var3, this.blockPosition()}
         );
      StrikeWorld.get(var1).flightLog().note(this.getType().getDescriptionId(), var3, BlockPos.containing(var2), this.targetLost(), 0);
   }

   public Vec3 navPoint(Vec3 var1) {
      if (this.route != null && !this.route.finished()) {
         this.route.update(this.position(), this.weapon().spec().capture());
         Vec3 var2 = this.route.current();
         if (var2 != null) {
            return new Vec3(var2.x, var1.y, var2.z);
         }

         if (this.route.byOperator()) {
            this.onRouteDone(var1);
         }
      }

      return var1;
   }

   public void onRouteDone(Vec3 var1) {
   }

   public boolean onFinalLeg() {
      return this.route == null || this.route.finished();
   }

   public final double horizontalPathTo(Vec3 var1) {
      if (this.route != null && !this.route.finished()) {
         return this.route.remaining(this.position(), var1);
      } else {
         double var2 = var1.x - this.getX();
         double var4 = var1.z - this.getZ();
         return Math.sqrt(var2 * var2 + var4 * var4);
      }
   }

   private void syncAim() {
      if (this.tracker != null) {
         Vec3 var1 = this.tracker.point();
         Vector3f var2 = (Vector3f)this.entityData.get(DATA_AIM);
         if (Math.abs(var2.x - var1.x) > 0.05 || Math.abs(var2.y - var1.y) > 0.05 || Math.abs(var2.z - var1.z) > 0.05) {
            this.entityData.set(DATA_AIM, new Vector3f((float)var1.x, (float)var1.y, (float)var1.z));
         }
      }
   }

   private void updateVelocity() {
      this.setDeltaMovement(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
      Vector3f var1 = (Vector3f)this.entityData.get(DATA_VELOCITY);
      Vec3 var2 = this.getDeltaMovement();
      if (var2.distanceToSqr(var1.x, var1.y, var1.z) > 1.0E-6) {
         this.entityData.set(DATA_VELOCITY, var2.toVector3f());
      }
   }

   private void syncSpeed() {
      if (Math.abs(((Float)this.entityData.get(DATA_SPEED)).floatValue() - this.speed) > 0.01) {
         this.entityData.set(DATA_SPEED, (float)this.speed);
      }
   }

   public Vec3 drift() {
      return Vec3.ZERO;
   }

   public final boolean insideTurn(Vec3 var1, double var2) {
      return Autopilot.insideTurn(this.position(), this.flight.forward(), this.speed, var1, var2);
   }

   public final Bearing bearingTo(Vec3 var1) {
      return Bearing.of(this.position(), var1);
   }

   public final void holdAltitude(double var1, double var3, WeaponSpec.Agility var5) {
      this.craft.holdAltitude(var1, var3, this.airframe().handling(), var5);
   }

   public final void throttle(double var1) {
      this.craft.throttle(this.airframe(), var1);
   }

   public boolean armed() {
      return ProximityFuse.armed(this.flightPhase(), this.position(), this.launchPos);
   }

   public static Vec3[] noseSweep(Vec3 var0, Vec3 var1, double var2, double var4) {
      return new Vec3[]{var0.add(var1.scale(var4 * 0.5)), var0.add(var1.scale(var2 + var4))};
   }

   public boolean advance(ServerLevel var1, Vec3 var2, double var3) {
      Vec3 var5 = this.flight.forward();
      Vec3 var6 = this.position();
      if (this.virtual) {
         return this.advanceVirtual(var1, var2, var3, var5);
      } else {
         boolean var7 = this.onFinalLeg() && var6.distanceTo(var2) <= this.speed + var3;
         if (var7 && this.armed()) {
            this.impact(var1, var2, (Entity)null);
            return false;
         } else if (this.exhausted()) {
            this.noteExpired(var1, var2, FlightLog.Event.EXPIRED);
            Vec3 var20 = var6.add(var5.scale(this.noseLength()));
            if (this.nuclear != null) {
               this.crash(var1, var20);
            } else {
               this.impact(var1, var20, (Entity)null);
            }

            return false;
         } else {
            Vec3[] var8 = noseSweep(var6, var5, this.speed, this.noseLength());
            var8[1] = var8[1].add(this.drift());
            Vec3 var9 = var8[0];
            Vec3 var10 = Terrain.readyUntil(var1, var9, var8[1]);
            Vec3 var11 = null;
            BlockHitResult var12 = var1.clip(new ClipContext(var9, var10, Block.COLLIDER, Fluid.ANY, this));
            if (var12.getType() != Type.MISS) {
               var11 = SubLevels.toWorld(var1, var12.getLocation());
            }

            Vec3 var13 = var11 != null ? var11 : var10;
            if (this.armed()) {
               UUID var15;
               if (this.tracker.target().subject() instanceof Target.OfEntity var16) {
                  var15 = var16.uuid();
               } else {
                  var15 = null;
               }

               Entity var17 = ProximityFuse.victim(var1, this, var9, var13, this.speed, var15, this.ownerId());
               if (var17 != null) {
                  Vec3 var18 = var17.getBoundingBox().getCenter();
                  Vec3 var19 = var17.getBoundingBox().inflate(0.15).clip(var9, var13).orElseGet(() -> ProximityFuse.closestOnSegment(var9, var13, var18));
                  this.impact(var1, var19, var17);
                  return false;
               }
            }

            if (var11 != null) {
               if (this.armed()) {
                  this.impact(var1, var11, (Entity)null);
               } else {
                  this.crashUnarmed(var1, var11);
               }

               return false;
            } else {
               Vec3 var21 = var6.add(var5.scale(this.speed)).add(this.drift());
               if (var21.y < var1.getMinBuildHeight() - 64) {
                  Inbound.LOG
                     .warn("Projectile {} {} fell below the world at {}, removed", new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition()});
                  this.discard();
                  return false;
               } else if (this.leavesTickingChunks(var1, var21)) {
                  return false;
               } else {
                  this.moveAlong(var1, var21, var5);
                  return true;
               }
            }
         }
      }
   }

   private boolean advanceVirtual(ServerLevel var1, Vec3 var2, double var3, Vec3 var5) {
      if (this.grounded != null) {
         if (!this.aimAreaReady(var1, this.grounded)) {
            return this.waitForAimArea(this.grounded);
         } else {
            this.grounded = new Vec3(this.grounded.x, groundBound(var1, this.grounded.x, this.grounded.z), this.grounded.z);
            this.moveAlong(var1, this.grounded, var5);
            this.arrived = true;
            return true;
         }
      } else if (this.exhausted()) {
         this.noteExpired(var1, var2, FlightLog.Event.EXPIRED_VIRTUAL);
         this.discard();
         return false;
      } else {
         Vec3 var6 = this.position();
         boolean var7 = this.onFinalLeg() && var6.distanceTo(var2) <= this.speed + var3 + 48.0;
         if (var7 && !this.aimAreaReady(var1, var2)) {
            return this.waitForAimArea(var2);
         } else if (this.onFinalLeg() && var6.distanceTo(var2) <= this.speed + var3) {
            this.moveAlong(var1, var2, var5);
            this.arrived = true;
            return true;
         } else {
            Vec3 var8 = var6.add(var5.scale(this.speed)).add(this.drift());
            Vec3 var9 = this.groundCrossing(var1, var2, var6, var8);
            if (var9 != null) {
               Inbound.LOG
                  .info(
                     "Projectile {} {} reached the surface off-world at {}, target {}",
                     new Object[]{this.getType().getDescriptionId(), this.getUUID(), BlockPos.containing(var9), BlockPos.containing(var2)}
                  );
               this.grounded = var9;
               this.moveAlong(var1, var9, var5);
               return true;
            } else {
               this.moveAlong(var1, var8, var5);
               return true;
            }
         }
      }
   }

   @Nullable
   private Vec3 groundCrossing(ServerLevel var1, Vec3 var2, Vec3 var3, Vec3 var4) {
      double var5 = Math.min((double)groundBound(var1, var4.x, var4.z), var2.y - 16.0);
      boolean var7 = !this.climbs() && var4.y < var5 && var4.y < var3.y;
      boolean var8 = var4.y < var1.getMinBuildHeight();
      if ((var7 || var8) && !this.clearAhead(var1, var4)) {
         double var9 = var3.y >= var5 && var3.y > var4.y ? (var3.y - var5) / (var3.y - var4.y) : 0.0;
         Vec3 var11 = var3.lerp(var4, var9);
         return new Vec3(var11.x, groundBound(var1, var11.x, var11.z), var11.z);
      } else {
         return null;
      }
   }

   private static int groundBound(ServerLevel var0, double var1, double var3) {
      return Terrain.estimate(var0, Types.MOTION_BLOCKING, Mth.floor(var1), Mth.floor(var3), Terrain.Allowed.FLIGHT).y();
   }

   public final boolean leavesTickingChunks(ServerLevel var1, Vec3 var2) {
      if (!this.virtual && !var1.isPositionEntityTicking(BlockPos.containing(var2))) {
         if (this.fliesVirtually()) {
            VirtualFlights.park(var1, this);
         } else {
            this.discard();
         }

         return true;
      } else {
         return false;
      }
   }

   public void moveAlong(ServerLevel var1, Vec3 var2, Vec3 var3) {
      this.setPos(var2.x, var2.y, var2.z);
      this.setYRot(this.flight.yaw());
      this.setXRot(this.flight.pitch());
      float var4 = this.flight.bankAngle(this.speed);
      if (Math.abs(var4 - (Float)this.entityData.get(DATA_ROLL)) > 0.2F) {
         this.entityData.set(DATA_ROLL, var4);
      }

      if (!this.virtual) {
         this.chunks.update(var1, this.getUUID(), var2, var3, this.speed, this.lookAhead(var1));
      }
   }

   public static double surfaceY(Level var0, double var1, double var3) {
      return Terrain.estimate(var0, Types.MOTION_BLOCKING, Mth.floor(var1), Mth.floor(var3), Terrain.Allowed.CHUNK).y();
   }

   public double relief(Level var1, int var2, int var3) {
      return Terrain.estimate(var1, Types.MOTION_BLOCKING, var2, var3, this.virtual ? Terrain.Allowed.VIRTUAL_RELIEF : Terrain.Allowed.RELIEF).y();
   }

   private void surveyAhead(ServerLevel var1) {
      if (!(this.airframe().reliefLookahead() <= 0.0) && this.age % 20 == 0) {
         Vec3 var2 = this.tracker.point();
         Vec3 var3 = this.position();
         Vec3 var4 = this.route != null && !this.route.finished() ? this.route.current() : null;
         double var5 = 1024.0;
         TerrainSurvey var7 = TerrainSurvey.get(var1);

         for (Vec3 var11 : var4 == null ? new Vec3[]{var2} : new Vec3[]{var4, var2}) {
            double var12 = Math.hypot(var11.x - var3.x, var11.z - var3.z);
            Vec3 var14 = var12 <= var5 ? var11 : var3.lerp(var11, var5 / var12);
            var7.ahead(var1, Types.MOTION_BLOCKING, var3, var14);
            var5 -= var12;
            if (var5 <= 0.0) {
               break;
            }

            var3 = var11;
         }
      }
   }

   public double reliefStraightAhead(Level var1, double var2) {
      Vec3 var4 = this.position();
      double var5 = Math.toRadians(this.flight.yaw());
      double[] var7 = new double[]{var4.x, var4.z, var4.x - Math.sin(var5) * var2, var4.z + Math.cos(var5) * var2};
      return Autopilot.reliefAlong(var7, Terrain.relief(var1, this.virtual ? Terrain.Allowed.VIRTUAL_RELIEF : Terrain.Allowed.RELIEF));
   }

   public double clearAlong(Level var1, Vec3 var2, double var3) {
      Vec3 var5 = this.position();
      double var6 = var5.distanceTo(var2);
      if (var6 <= var3) {
         return Double.POSITIVE_INFINITY;
      } else {
         Vec3 var8 = var5.lerp(var2, (var6 - var3) / var6);
         Vec3 var9 = var5;
         if (!this.virtual) {
            Vec3 var10 = Terrain.readyUntil(var1, var5, var8);
            BlockPos var11 = (BlockPos)BlockGetter.traverseBlocks(
               var5, var10, var1, (var0, var1x) -> var0.getBlockState(var1x).getCollisionShape(var0, var1x).isEmpty() ? null : var1x.immutable(), var0 -> null
            );
            if (var11 != null) {
               return var5.distanceTo(Vec3.atCenterOf(var11));
            }

            if (var10 == var8) {
               return Double.POSITIVE_INFINITY;
            }

            var9 = var10;
         }

         double var12 = Terrain.underRelief(var1, var9, var8, Terrain.Allowed.VIRTUAL_RELIEF);
         return var12 >= 1.0 ? Double.POSITIVE_INFINITY : var5.distanceTo(var9.lerp(var8, var12));
      }
   }

   public static Collection<StrikeProjectile> live() {
      return LIVE;
   }

   public static void forgetLive() {
      LIVE.clear();
   }

   public void onAddedToWorld() {
      super.onAddedToWorld();
      if (!this.level().isClientSide) {
         LIVE.add(this);
      }
   }

   public void onRemovedFromWorld() {
      LIVE.remove(this);
      RemovalReason var1 = this.getRemovalReason();
      if (this.level() instanceof ServerLevel var3
         && var3.getServer().isRunning()
         && this.isActive()
         && (var1 == null || var1 == RemovalReason.UNLOADED_TO_CHUNK)) {
         Inbound.LOG
            .warn(
               "Projectile {} {} unloaded in flight with its chunk at {} ({})",
               new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition(), var1 == null ? "chunk no longer tracked" : "chunk unloaded"}
            );
      }

      super.onRemovedFromWorld();
      this.releaseTickets();
   }

   public void remove(RemovalReason var1) {
      if (var1.shouldDestroy() && !this.isRemoved() && !this.level().isClientSide()) {
         this.noteForeignRemoval(var1);
      }

      super.remove(var1);
      this.releaseTickets();
   }

   private void noteForeignRemoval(RemovalReason var1) {
      List<StackFrame> var2 = StackWalker.getInstance().walk(var0 -> var0.skip(2L).limit(48L).toList());
      String var3 = StrikeProjectile.class.getPackageName().substring(0, StrikeProjectile.class.getPackageName().lastIndexOf(46));

      for (StackFrame var5 : var2) {
         if (var5.getClassName().startsWith(var3)) {
            return;
         }
      }

      StringBuilder var8 = new StringBuilder();

      for (int var9 = 0; var9 < Math.min(6, var2.size()); var9++) {
         StackFrame var6 = (StackFrame)var2.get(var9);
         if (var9 > 0) {
            var8.append(" ← ");
         }

         var8.append(var6.getClassName().substring(var6.getClassName().lastIndexOf(46) + 1)).append('.').append(var6.getMethodName());
      }

      String var10 = var2.stream().map(StackFrame::getClassName).filter(var0 -> !var0.startsWith("net.minecraft.world.entity.")).findFirst().orElse("?");
      Inbound.LOG
         .debug(
            "Projectile {} {} at {} (phase {}) removed externally ({}): {}",
            new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition(), this.flightPhase(), var1, var8}
         );
      if (this.level() instanceof ServerLevel var7) {
         StrikeWorld.get(var7)
            .flightLog()
            .note(
               this.getType().getDescriptionId(),
               FlightLog.Event.REMOVED,
               this.blockPosition(),
               this.targetLost(),
               0,
               var10.substring(var10.lastIndexOf(46) + 1) + " (" + var1 + ")"
            );
      }
   }

   private void releaseTickets() {
      if (this.level() instanceof ServerLevel var2) {
         this.chunks.release(var2, this.getUUID());
      }

      this.releaseTargetArea();
   }

   public void parkForShutdown(ServerLevel var1) {
      if (this.fliesVirtually()) {
         VirtualFlights.park(var1, this);
      }
   }

   public boolean isPickable() {
      return this.maxHealth() > 0.0F && !this.isRemoved() && this.isActive();
   }

   public boolean isAttackable() {
      return this.maxHealth() > 0.0F;
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (!this.isInvulnerableTo(var1) && !(this.maxHealth() <= 0.0F) && !this.isRemoved() && this.isActive()) {
         if (this.level() instanceof ServerLevel var4) {
            if (this.health < 0.0F) {
               this.health = this.maxHealth();
            }

            this.health -= var2;
            if (this.health <= 0.0F) {
               this.shotDown(var4, var1);
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public void shotDown(ServerLevel var1, DamageSource var2) {
      if (this.armed()) {
         this.impact(var1, this.position(), (Entity)null);
      } else {
         Inbound.LOG
            .debug(
               "Projectile {} {} shot down before arming at {} (phase {}, damage {})",
               new Object[]{this.getType().getDescriptionId(), this.getUUID(), this.blockPosition(), this.flightPhase(), var2.getMsgId()}
            );
         StrikeWorld.get(var1).flightLog().note(this.getType().getDescriptionId(), FlightLog.Event.SHOT_DOWN, this.blockPosition(), this.targetLost(), 0, var2.getMsgId());
         this.crash(var1, this.position());
      }
   }

   public void intercepted(ServerLevel var1, String var2) {
      if (!this.isRemoved()) {
         Vec3 var3 = this.position();
         StrikeWorld.get(var1).flightLog().note(this.getType().getDescriptionId(), FlightLog.Event.INTERCEPTED, BlockPos.containing(var3), this.targetLost(), 0, var2);
         if (this.virtual) {
            VirtualFlights.get(var1).clear(var1, var1x -> var1x == this);
         } else {
            Vec3 var4 = this.getDeltaMovement();
            this.discard();
            if (var1.isPositionEntityTicking(BlockPos.containing(var3))) {
               DebrisSpawner.wreck(var1, var3, var4, this.noseLength());
            }
         }
      }
   }

   public void defineSynchedData() {
      this.entityData.define(DATA_ROLL, 0.0F);
      this.entityData.define(DATA_SPEED, 0.0F);
      this.entityData.define(DATA_VELOCITY, new Vector3f());
      this.entityData.define(DATA_PHASE, (byte)FlightPhase.CRUISE.ordinal());
      this.entityData.define(DATA_AIM, new Vector3f());
      this.entityData.define(DATA_OWNER, Optional.empty());
      this.entityData.define(DATA_NUCLEAR, false);
      this.entityData.define(DATA_HIDDEN, 0);
      this.entityData.define(DATA_PURSUIT, (byte)StrikeProjectile.Pursuit.NONE.ordinal());
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> var1) {
      super.onSyncedDataUpdated(var1);
      if (DATA_PHASE.equals(var1) && this.level().isClientSide) {
         byte var2 = (Byte)this.entityData.get(DATA_PHASE);
         if (var2 != this.clientPhase) {
            this.clientPhase = var2;
            this.phaseStart = this.age;
         }
      }
   }

   public void writeSpawnData(FriendlyByteBuf var1) {
      var1.writeByte((Byte)this.entityData.get(DATA_PHASE));
      var1.writeVarInt(this.age);
      var1.writeVarInt(this.phaseAge());
   }

   public void recreateFromPacket(ClientboundAddEntityPacket var1) {
      super.recreateFromPacket(var1);
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
   }

   public void readSpawnData(FriendlyByteBuf var1) {
      this.clientPhase = var1.readByte();
      this.age = var1.readVarInt();
      this.phaseStart = this.age - var1.readVarInt();
   }

   public void lerpTo(double var1, double var3, double var5, float var7, float var8, int var9, boolean var10) {
      this.arrivals.add(new ArrivalQueue.Sample(var1, var3, var5, var7, var8));
   }

   private void clientLerp() {
      ArrivalQueue.Sample var1 = this.arrivals.next(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
      if (var1 != null) {
         super.lerpTo(var1.x(), var1.y(), var1.z(), var1.yRot(), var1.xRot(), 1, false);
      }
   }

   public double lerpTargetX() {
      ArrivalQueue.Sample var1 = this.arrivals.latest();
      return var1 != null ? var1.x() : this.getX();
   }

   public double lerpTargetY() {
      ArrivalQueue.Sample var1 = this.arrivals.latest();
      return var1 != null ? var1.y() : this.getY();
   }

   public double lerpTargetZ() {
      ArrivalQueue.Sample var1 = this.arrivals.latest();
      return var1 != null ? var1.z() : this.getZ();
   }

   public boolean shouldRenderAtSqrDistance(double var1) {
      return var1 < 1048576.0;
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      this.setFlightClearance(var1.getInt("flight_clearance"));
      if (var1.contains("pinned_air")) {
         this.pinAir(var1.getLong("pinned_air"));
      }

      this.flight.load(var1.getCompound("flight"));
      this.speed = var1.getDouble("speed");
      this.age = var1.getInt("age");
      this.altitude.reset(var1.getDouble("alt"));
      this.health = var1.contains("health") ? var1.getFloat("health") : -1.0F;
      this.entityData.set(DATA_PHASE, (byte)FlightPhase.byName(var1.getString("flight_phase")).ordinal());
      this.phaseStart = this.age - var1.getInt("phase_age");
      this.entityData.set(DATA_HIDDEN, var1.getInt("hidden_ticks"));
      if (var1.contains("tracker")) {
         this.tracker = TargetTracker.load(var1.getCompound("tracker"));
      }

      if (var1.hasUUID("owner")) {
         this.entityData.set(DATA_OWNER, Optional.of(var1.getUUID("owner")));
      }

      this.route = var1.contains("route") ? Route.load(var1.getCompound("route")) : null;
      this.launchPos = Nbt.getVec(var1, "launch");
      this.areaWait = var1.getInt("area_wait");
      this.mission = this.readMission(var1);
      this.grounded = Nbt.getVec(var1, "grounded");
      this.readyTicks = var1.getInt("ready_ticks");
      this.sirenLead = var1.contains("siren_lead") ? var1.getInt("siren_lead") : -1;
      this.setNuclear(
         var1.contains("nuclear") ? (Loadout.Nuke)Loadout.Nuke.CODEC.parse(NbtOps.INSTANCE, var1.get("nuclear")).result().orElse(null) : null
      );
      this.syncAim();
      this.syncSpeed();
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      if (this.flightClearance != 0) {
         var1.putInt("flight_clearance", this.flightClearance);
      }

      if (this.pinnedAir != null) {
         var1.putLong("pinned_air", this.pinnedAirTime);
      }

      CompoundTag var2 = new CompoundTag();
      this.flight.save(var2);
      var1.put("flight", var2);
      var1.putDouble("speed", this.speed);
      var1.putInt("age", this.age);
      var1.putDouble("alt", this.altitude.filter());
      var1.putFloat("health", this.health);
      var1.putString("flight_phase", this.flightPhase().getSerializedName());
      var1.putInt("phase_age", this.phaseAge());
      var1.putInt("hidden_ticks", (Integer)this.entityData.get(DATA_HIDDEN));
      if (this.tracker != null) {
         var1.put("tracker", this.tracker.save());
      }

      UUID var3 = this.ownerId();
      if (var3 != null) {
         var1.putUUID("owner", var3);
      }

      if (this.route != null) {
         var1.put("route", this.route.save());
      }

      if (this.launchPos != null) {
         Nbt.putVec(var1, "launch", this.launchPos);
      }

      var1.putInt("area_wait", this.areaWait);
      var1.put("mission", this.mission().save());
      if (this.grounded != null) {
         Nbt.putVec(var1, "grounded", this.grounded);
      }

      var1.putInt("ready_ticks", this.readyTicks);
      var1.putInt("siren_lead", this.sirenLead);
      if (this.nuclear != null) {
         Loadout.Nuke.CODEC.encodeStart(NbtOps.INSTANCE, this.nuclear).result().ifPresent(var1x -> var1.put("nuclear", var1x));
      }
   }

   @Nullable
   private Mission readMission(CompoundTag var1) {
      if (var1.contains("mission")) {
         return Mission.load(var1.getCompound("mission"));
      } else if (!var1.contains("lifetime")) {
         return null;
      } else {
         int var2 = var1.getInt("lifetime");
         double var3 = var2 > 0 ? var2 : this.airframe().range() / this.cruiseSpeed();
         return Mission.fromLifetime(
            var3 - (this.age - this.areaWait), var1.getDouble("lifetime_credit"), var1.getBoolean("lost_capped"), this.savedCruiseSpeed(var1)
         );
      }
   }

   public double savedCruiseSpeed(CompoundTag var1) {
      return this.cruiseSpeed();
   }

   public static enum Pursuit {
      NONE,
      HELD,
      WAITING;
   }
}
