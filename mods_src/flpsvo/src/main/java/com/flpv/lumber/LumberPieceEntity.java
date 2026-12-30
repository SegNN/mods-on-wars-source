package com.flpv.lumber;

import com.flpv.haul.FLPVTrucker;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

public class LumberPieceEntity extends Entity {
   public static final int LOG = 0;
   public static final int CHUNK = 1;
   public static final int SHEET = 2;
   public static final int PACK = 3;
   public static final int CARGO = 4;
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(LumberPieceEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.defineId(LumberPieceEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> VEHICLE = SynchedEntityData.defineId(LumberPieceEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Vector3f> BED_SLOT = SynchedEntityData.defineId(LumberPieceEntity.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Boolean> FALLING = SynchedEntityData.defineId(LumberPieceEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(LumberPieceEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(LumberPieceEntity.class, EntityDataSerializers.INT);
   public static final int LOST_SECONDS = 300;
   public static final int STORE_SECONDS = 600;
   public static final int STORE_WARN = 120;
   public String side = "";
   public boolean stored;
   public UUID owner;
   public String ownerName = "";
   public int chops;
   private int pause = 10;
   private int wait;
   private long since;

   public LumberPieceEntity(EntityType<? extends LumberPieceEntity> var1, Level var2) {
      super(var1, var2);
      this.noCulling = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(KIND, 1);
      this.entityData.define(CARRIER, -1);
      this.entityData.define(VEHICLE, -1);
      this.entityData.define(BED_SLOT, new Vector3f(Float.NaN, 0.0F, 0.0F));
      this.entityData.define(FALLING, false);
      this.entityData.define(LEFT, -1);
      this.entityData.define(LOOK, 0);
   }

   public int secondsLeft() {
      return (Integer)this.entityData.get(LEFT);
   }

   public int getLook() {
      return (Integer)this.entityData.get(LOOK);
   }

   public void setLook(int var1) {
      this.entityData.set(LOOK, var1);
   }

   public int getKind() {
      return (Integer)this.entityData.get(KIND);
   }

   public void setKind(int var1) {
      this.entityData.set(KIND, var1);
      this.refreshDimensions();
   }

   public int getCarrierId() {
      return (Integer)this.entityData.get(CARRIER);
   }

   public void setCarrierId(int var1) {
      if (var1 >= 0 && this.getCarrierId() < 0) {
         this.wakeAbove();
      }

      this.pause = this.wait = 0;
      this.entityData.set(CARRIER, var1);
   }

   public int getVehicleId() {
      return (Integer)this.entityData.get(VEHICLE);
   }

   public void setVehicleId(int var1) {
      this.entityData.set(VEHICLE, var1);
      if (var1 < 0) {
         this.entityData.set(BED_SLOT, new Vector3f(Float.NaN, 0.0F, 0.0F));
      }
   }

   public Vector3f getBedSlot() {
      return (Vector3f)this.entityData.get(BED_SLOT);
   }

   public void setBedSlot(double var1, double var3, double var5) {
      Vector3f var7 = (Vector3f)this.entityData.get(BED_SLOT);
      if (!(Math.abs(var7.x - var1) < 0.001) || !(Math.abs(var7.y - var3) < 0.001) || !(Math.abs(var7.z - var5) < 0.001)) {
         this.entityData.set(BED_SLOT, new Vector3f((float)var1, (float)var3, (float)var5));
      }
   }

   public boolean isFalling() {
      return (Boolean)this.entityData.get(FALLING);
   }

   public void setFalling(boolean var1) {
      this.entityData.set(FALLING, var1);
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> var1) {
      super.onSyncedDataUpdated(var1);
      if (KIND.equals(var1)) {
         this.refreshDimensions();
      }
   }

   public EntityDimensions getDimensions(Pose var1) {
      return switch (this.getKind()) {
         case 0 -> EntityDimensions.fixed(1.4F, 0.8F);
         default -> EntityDimensions.fixed(0.8F, 0.8F);
         case 2 -> EntityDimensions.fixed(1.2F, 0.25F);
         case 3 -> EntityDimensions.fixed(1.6F, 0.9F);
         case 4 -> EntityDimensions.fixed(1.4F, 1.0F);
      };
   }

   public static String name(int var0) {
      return switch (var0) {
         case 0 -> "бревно";
         default -> "чурбак";
         case 2 -> "связка фанеры";
         case 3 -> "стопка фанеры";
         case 4 -> "груз дальнобоя";
      };
   }

   public String title() {
      return this.getLook() == 1 && (this.getKind() == 2 || this.getKind() == 3)
         ? (this.getKind() == 3 ? "стопка досок" : "связка досок")
         : name(this.getKind());
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.level() instanceof ServerLevel var1) {
         if (this.isFalling() && this.tickCount > 25) {
            this.setFalling(false);
         }

         int var8 = this.getCarrierId();
         if (var8 >= 0) {
            this.since = 0L;
            if (var1.getEntity(var8) instanceof ServerPlayer var12 && var12.isAlive() && !var12.isSpectator() && !var12.isPassenger() && var12.level() == var1) {
               Vec3 var14 = Vec3.directionFromRotation(0.0F, var12.getYRot());
               this.setPos(var12.getX() + var14.x * 0.7, var12.getY() + 0.45, var12.getZ() + var14.z * 0.7);
               this.setYRot(var12.getYRot());
               this.setDeltaMovement(Vec3.ZERO);
               if (this.tickCount % 10 == 0) {
                  var12.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, this.getKind() == 3 ? 2 : 1, false, false, false));
               }

               if (this.tickCount % 5 == 0) {
                  FLPVLumber.carried(var1, var12, this);
               }
            } else {
               this.setCarrierId(-1);
            }
         } else if (this.getKind() == 4) {
            if (this.getVehicleId() >= 0 && (this.tickCount % 40 != 0 || FLPVTrucker.cargoWanted(this.getVehicleId()))) {
               if (this.tickCount % 5 == 0) {
                  FLPVLumber.checkLoaded(var1, this);
               }

               if (this.getVehicleId() < 0) {
                  this.discard();
               }
            } else {
               this.discard();
            }
         } else if (this.getVehicleId() >= 0) {
            this.since = 0L;
            if (this.tickCount % 5 == 0) {
               FLPVLumber.checkLoaded(var1, this);
            }
         } else {
            if (this.tickCount % 20 == 0) {
               boolean var3 = this.getKind() == 3;
               boolean var4 = var3 ? FLPVLumber.atPlywoodStore(this) : this.stored;
               int var5 = -1;
               if (var3 || !var4) {
                  long var6 = System.currentTimeMillis();
                  if (this.since == 0L) {
                     this.since = var6;
                  }

                  var5 = (var4 ? 600 : 300) - (int)((var6 - this.since) / 1000L);
                  if (var5 <= 0) {
                     this.discard();
                     return;
                  }

                  if (var4 && var5 > 120) {
                     var5 = -1;
                  }
               }

               if ((Integer)this.entityData.get(LEFT) != var5) {
                  this.entityData.set(LEFT, var5);
               }
            }

            Vec3 var9 = this.getDeltaMovement();
            if (!this.onGround() || !(var9.lengthSqr() < 1.0E-6) || --this.wait <= 0) {
               if (!this.isNoGravity()) {
                  var9 = var9.add(0.0, -0.04, 0.0);
               }

               Vec3 var11 = this.position();
               this.move(MoverType.SELF, var9);
               this.pause = this.onGround() && this.position().distanceToSqr(var11) < 1.0E-8 ? Math.min(400, Math.max(this.stored ? 40 : 10, this.pause) * 2) : 10;
               this.wait = this.pause + (this.getId() & 7);
               if (var11.y - this.getY() > 0.01) {
                  this.wakeAbove();
               }

               Vec3 var13 = this.getDeltaMovement();
               float var15 = this.onGround() ? 0.55F : 0.91F;
               this.setDeltaMovement(var13.x * var15, this.onGround() ? 0.0 : var13.y * 0.98, var13.z * var15);
               if (this.getY() < var1.getMinBuildHeight() - 16) {
                  this.discard();
               }
            }
         }
      }
   }

   private void wakeAbove() {
      if (!this.level().isClientSide) {
         for (LumberPieceEntity var2 : this.level()
            .getEntitiesOfClass(LumberPieceEntity.class, this.getBoundingBox().inflate(0.4, 0.0, 0.4).expandTowards(0.0, 1.2, 0.0), var1 -> var1 != this)) {
            var2.wait = var2.pause = 0;
         }
      }
   }

   public void remove(RemovalReason var1) {
      if (var1.shouldDestroy() && this.getCarrierId() < 0 && this.getVehicleId() < 0) {
         this.wakeAbove();
      }

      super.remove(var1);
   }

   public InteractionResult interact(Player var1, InteractionHand var2) {
      if (var2 == InteractionHand.MAIN_HAND && this.getKind() != 4) {
         if (!this.level().isClientSide && var1 instanceof ServerPlayer var3) {
            FLPVLumber.onUse(var3, this);
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (this.level().isClientSide || this.isRemoved()) {
         return false;
      } else if (!var1.is(DamageTypes.GENERIC_KILL) && !var1.is(DamageTypes.FELL_OUT_OF_WORLD)) {
         if (this.getKind() != 4 && var1.getEntity() instanceof ServerPlayer var3 && var1.getDirectEntity() == var3) {
            FLPVLumber.onHit(var3, this);
            return true;
         } else {
            return false;
         }
      } else {
         this.discard();
         return true;
      }
   }

   public boolean isPickable() {
      return !this.isRemoved() && this.getKind() != 4;
   }

   public boolean shouldBeSaved() {
      return this.getKind() != 4 && super.shouldBeSaved();
   }

   public boolean canBeCollidedWith() {
      return !this.isRemoved() && this.getCarrierId() < 0 && this.getVehicleId() < 0;
   }

   public boolean isPushable() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
      this.setKind(var1.getInt("Kind"));
      this.side = var1.getString("Side");
      this.stored = var1.getBoolean("Stored");
      this.chops = var1.getInt("Chops");
      this.owner = var1.hasUUID("Owner") ? var1.getUUID("Owner") : null;
      this.ownerName = var1.getString("OwnerName");
      this.setLook(var1.getInt("Look"));
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
      var1.putInt("Kind", this.getKind());
      var1.putString("Side", this.side == null ? "" : this.side);
      var1.putBoolean("Stored", this.stored);
      var1.putInt("Chops", this.chops);
      if (this.owner != null) {
         var1.putUUID("Owner", this.owner);
      }

      var1.putString("OwnerName", this.ownerName == null ? "" : this.ownerName);
      var1.putInt("Look", this.getLook());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
