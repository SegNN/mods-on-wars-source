package com.flpv.entity;

import com.flpv.client.render.FLPVMissileTrailEngine;
import com.flpv.data.AirstrikeTrajectory;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVAirstrike;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AirstrikeMissileEntity extends Entity implements IEntityAdditionalSpawnData, GeoEntity {
   public static final int DEFAULT_FLIGHT_TICKS = 300;
   private static final EntityDataAccessor<Integer> DATA_ELAPSED = SynchedEntityData.defineId(AirstrikeMissileEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_TEAM = SynchedEntityData.defineId(AirstrikeMissileEntity.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private double startX;
   private double startY;
   private double startZ;
   private double targetX;
   private double targetY;
   private double targetZ;
   private int totalFlightTicks = 300;
   private int flightTicks;
   private AirstrikeTrajectory trajectory;
   private Vec3 lastRenderDir = new Vec3(0.0, 1.0, 0.0);
   private Vec3 velocity = Vec3.ZERO;
   private Vec3 acceleration = Vec3.ZERO;
   private FlightPhase phase = FlightPhase.LAUNCH;
   private boolean clientFlybySoundPlayed = false;
   private final Set<Long> forcedChunks = new HashSet<>();
   private int strikeId = -1;

   public AirstrikeMissileEntity(EntityType<? extends AirstrikeMissileEntity> var1, Level var2) {
      super(var1, var2);
      this.noPhysics = true;
      this.setNoGravity(true);
      this.noCulling = true;
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void configure(Vec3 var1, Vec3 var2, int var3) {
      this.configure(var1, var2, var3, FLPVTeam.NONE, -1);
   }

   public void configure(Vec3 var1, Vec3 var2, int var3, FLPVTeam var4) {
      this.configure(var1, var2, var3, var4, -1);
   }

   public void configure(Vec3 var1, Vec3 var2, int var3, FLPVTeam var4, int var5) {
      this.startX = var1.x;
      this.startY = var1.y;
      this.startZ = var1.z;
      this.targetX = var2.x;
      this.targetY = var2.y;
      this.targetZ = var2.z;
      this.totalFlightTicks = Math.max(20, var3);
      this.strikeId = var5;
      this.trajectory = null;
      this.setPos(var1.x, var1.y, var1.z);
      this.entityData.set(DATA_TEAM, var4 != null ? var4.ordinal() : FLPVTeam.NONE.ordinal());
   }

   public int getTeamId() {
      return (Integer)this.entityData.get(DATA_TEAM);
   }

   public Vec3 getTargetPos() {
      return new Vec3(this.targetX, this.targetY, this.targetZ);
   }

   public FlightPhase getFlightPhase() {
      return this.phase;
   }

   public Vec3 getVelocityVector() {
      return this.velocity;
   }

   public float getSecondsToImpact() {
      return Math.max(0.0F, (this.totalFlightTicks - this.flightTicks) / 20.0F);
   }

   public Vec3 getInterpolatedPos(float var1) {
      if (this.totalFlightTicks <= 0) {
         return this.position();
      } else {
         double var2 = this.flightTicks + var1;
         return this.trajectory().positionAtTick(var2);
      }
   }

   public float getInterpolatedElapsed(float var1) {
      return this.flightTicks + var1;
   }

   public AirstrikeTrajectory getTrajectory() {
      return this.trajectory();
   }

   public Vec3 getFlightDirection() {
      return this.lastRenderDir;
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_ELAPSED, 0);
      this.entityData.define(DATA_TEAM, FLPVTeam.NONE.ordinal());
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         int var1 = (Integer)this.entityData.get(DATA_ELAPSED);
         if (Math.abs(var1 - this.flightTicks) > 3) {
            this.flightTicks = var1;
         }
      }

      this.flightTicks++;
      if (!this.level().isClientSide) {
         this.entityData.set(DATA_ELAPSED, this.flightTicks);
      }

      double var12 = this.trajectory().progress(this.flightTicks);
      boolean var3 = this.getTeamId() == FLPVTeam.BLUE.ordinal();
      if (var12 <= 0.08) {
         this.phase = FlightPhase.LAUNCH;
      } else if (var12 <= 0.18) {
         this.phase = FlightPhase.BOOST;
      } else if (var12 <= 0.65) {
         this.phase = FlightPhase.CRUISE;
      } else if (var12 <= 0.85) {
         this.phase = FlightPhase.TERMINAL_ENTRY;
      } else {
         this.phase = FlightPhase.TERMINAL_DESCENT;
      }

      if (this.flightTicks < this.totalFlightTicks && !(var12 >= 1.0)) {
         Vec3 var13 = this.position();
         Vec3 var14 = this.trajectory().positionAt(var12);
         if (!this.level().isClientSide && var12 >= 0.92) {
            Vec3 var6 = var14.subtract(var13);
            BlockHitResult var7 = this.level().clip(new ClipContext(var13, var14, Block.COLLIDER, Fluid.NONE, this));
            boolean var8 = var7.getType() != Type.MISS;
            boolean var9 = var14.distanceToSqr(this.getTargetPos()) <= 9.0 || var14.y <= this.targetY + 0.5;
            if (var8 || var9 || var12 >= 0.99) {
               Vec3 var10 = var8 ? var7.getLocation() : new Vec3(this.targetX, this.targetY, this.targetZ);
               this.phase = FlightPhase.IMPACT;
               ServerLevel var11 = (ServerLevel)this.level();
               FLPVAirstrike.triggerEarlyDetonation(this.strikeId, var11, var10, this);
               this.releaseForcedChunks();
               this.discard();
               return;
            }
         }

         this.setPos(var14.x, var14.y, var14.z);
         Vec3 var15 = var14.subtract(var13);
         this.acceleration = var15.subtract(this.velocity);
         this.velocity = var15;
         this.lastRenderDir = var15.lengthSqr() > 1.0E-6 ? var15.normalize() : this.trajectory().directionAt(var12);
         this.setDeltaMovement(this.velocity);
         this.applyRotationFrom(this.lastRenderDir);
         if (this.level() instanceof ServerLevel var16) {
            this.spawnTrail(var16, var13, var14);
            this.keepChunksLoaded(var16);
         } else {
            this.spawnClientTrail(var13, var14);
         }
      } else {
         this.phase = FlightPhase.IMPACT;
         if (!this.level().isClientSide && this.level() instanceof ServerLevel var4) {
            FLPVAirstrike.triggerEarlyDetonation(this.strikeId, var4, new Vec3(this.targetX, this.targetY, this.targetZ), this);
         }

         this.releaseForcedChunks();
         this.discard();
      }
   }

   private void keepChunksLoaded(ServerLevel var1) {
      int var2 = (int)Math.floor(this.getX() / 16.0);
      int var3 = (int)Math.floor(this.getZ() / 16.0);
      HashSet var4 = new HashSet();

      for (int var5 = -1; var5 <= 1; var5++) {
         for (int var6 = -1; var6 <= 1; var6++) {
            long var7 = ChunkPos.asLong(var2 + var5, var3 + var6);
            var4.add(var7);
            if (this.forcedChunks.add(var7)) {
               var1.setChunkForced(var2 + var5, var3 + var6, true);
            }
         }
      }

      Iterator var9 = this.forcedChunks.iterator();

      while (var9.hasNext()) {
         long var10 = (Long)var9.next();
         if (!var4.contains(var10)) {
            var9.remove();
            ChunkPos var8 = new ChunkPos(var10);
            var1.setChunkForced(var8.x, var8.z, false);
         }
      }
   }

   private void releaseForcedChunks() {
      if (!this.forcedChunks.isEmpty()) {
         if (this.level() instanceof ServerLevel var1) {
            for (long var3 : this.forcedChunks) {
               ChunkPos var5 = new ChunkPos(var3);
               var1.setChunkForced(var5.x, var5.z, false);
            }
         }

         this.forcedChunks.clear();
      }
   }

   public void onRemovedFromWorld() {
      this.releaseForcedChunks();
      super.onRemovedFromWorld();
   }

   public void lerpTo(double var1, double var3, double var5, float var7, float var8, int var9, boolean var10) {
   }

   private void applyRotationFrom(Vec3 var1) {
      double var2 = Math.sqrt(var1.x * var1.x + var1.z * var1.z);
      this.setYRot((float)(Mth.atan2(var1.z, var1.x) * (180.0 / Math.PI)) - 90.0F);
      this.setXRot((float)(-(Mth.atan2(var1.y, var2) * (180.0 / Math.PI))));
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
   }

   private AirstrikeTrajectory trajectory() {
      if (this.trajectory == null) {
         this.trajectory = new AirstrikeTrajectory(
            new Vec3(this.startX, this.startY, this.startZ),
            new Vec3(this.targetX, this.targetY, this.targetZ),
            this.totalFlightTicks,
            this.getTeamId() == FLPVTeam.BLUE.ordinal()
         );
      }

      return this.trajectory;
   }

   private void spawnClientTrail(Vec3 var1, Vec3 var2) {
      if (this.level().isClientSide) {
         boolean var3 = this.getTeamId() == FLPVTeam.BLUE.ordinal();
         Vec3 var4 = this.getFlightDirection();
         FLPVMissileTrailEngine.spawnTrail(this.level(), var1, var2, var4, var3);
      }
   }

   private void spawnTrail(ServerLevel var1, Vec3 var2, Vec3 var3) {
   }

   public Vec3 getTrailPoint(int var1) {
      return this.trajectory().positionAtTick(Math.max(0, this.flightTicks - var1));
   }

   public boolean isPickable() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double var1) {
      return true;
   }

   public boolean isAttackable() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
      this.startX = var1.getDouble("StartX");
      this.startY = var1.getDouble("StartY");
      this.startZ = var1.getDouble("StartZ");
      this.targetX = var1.getDouble("TargetX");
      this.targetY = var1.getDouble("TargetY");
      this.targetZ = var1.getDouble("TargetZ");
      this.totalFlightTicks = Math.max(20, var1.getInt("TotalTicks"));
      this.flightTicks = var1.getInt("FlightTicks");
      this.trajectory = null;
      this.entityData.set(DATA_TEAM, var1.getInt("Team"));
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
      var1.putDouble("StartX", this.startX);
      var1.putDouble("StartY", this.startY);
      var1.putDouble("StartZ", this.startZ);
      var1.putDouble("TargetX", this.targetX);
      var1.putDouble("TargetY", this.targetY);
      var1.putDouble("TargetZ", this.targetZ);
      var1.putInt("TotalTicks", this.totalFlightTicks);
      var1.putInt("FlightTicks", this.flightTicks);
      var1.putInt("Team", (Integer)this.entityData.get(DATA_TEAM));
   }

   public void writeSpawnData(FriendlyByteBuf var1) {
      var1.writeDouble(this.startX);
      var1.writeDouble(this.startY);
      var1.writeDouble(this.startZ);
      var1.writeDouble(this.targetX);
      var1.writeDouble(this.targetY);
      var1.writeDouble(this.targetZ);
      var1.writeInt(this.totalFlightTicks);
      var1.writeInt(this.flightTicks);
      var1.writeInt((Integer)this.entityData.get(DATA_TEAM));
   }

   public void readSpawnData(FriendlyByteBuf var1) {
      this.startX = var1.readDouble();
      this.startY = var1.readDouble();
      this.startZ = var1.readDouble();
      this.targetX = var1.readDouble();
      this.targetY = var1.readDouble();
      this.targetZ = var1.readDouble();
      this.totalFlightTicks = var1.readInt();
      this.flightTicks = var1.readInt();
      this.entityData.set(DATA_TEAM, var1.readInt());
      this.trajectory = null;
      this.setPos(this.startX, this.startY, this.startZ);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
