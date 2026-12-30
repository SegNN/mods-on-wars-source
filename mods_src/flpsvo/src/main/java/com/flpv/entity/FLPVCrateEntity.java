package com.flpv.entity;

import com.flpv.data.FLPVTeam;
import com.flpv.explosives.entity.ShrapnelEntity;
import com.flpv.haul.FLPVHaul;
import com.flpv.ivf.IvfFleet;
import com.flpv.pvd.PvdCargo;
import com.flpv.supplier.FLPVSupplier;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FLPVCrateEntity extends Entity implements GeoEntity {
   private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> MATERIALS = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> LOCKED = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> HACK = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> VEHICLE = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> BEACON = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> WORK = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> LOAD = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SUPPLY = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> COOLDOWN = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Vector3f> BED_SLOT = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.defineId(FLPVCrateEntity.class, EntityDataSerializers.INT);
   public static final int MAX_TIER = 3;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private UUID hackerId;
   private boolean hackByEnemy;
   private float health = -1.0F;
   public int pointId = -1;
   public long loadSeq;
   public String lastHandler = "";
   public String workSide;
   public UUID maker;
   public String makerName = "";
   public String yard = "";
   public long madeMs;
   public long downMs;

   public static boolean carriedBy(Player var0) {
      return var0 == null
         ? false
         : !var0.level()
            .getEntitiesOfClass(FLPVCrateEntity.class, var0.getBoundingBox().inflate(4.0), var1 -> var1.isAlive() && var1.getCarrierId() == var0.getId())
            .isEmpty();
   }

   public void setWorkSide(String var1) {
      this.workSide = var1 != null && !var1.isEmpty() ? var1 : null;
      this.entityData.set(WORK, this.workSide != null);
   }

   public boolean isWork() {
      return (Boolean)this.entityData.get(WORK);
   }

   public FLPVCrateEntity(EntityType<? extends FLPVCrateEntity> var1, Level var2) {
      super(var1, var2);
      this.noCulling = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(TIER, 1);
      this.entityData.define(MATERIALS, 0);
      this.entityData.define(SIDE, FLPVTeam.NONE.ordinal());
      this.entityData.define(LOCKED, false);
      this.entityData.define(HACK, 0);
      this.entityData.define(CARRIER, -1);
      this.entityData.define(VEHICLE, -1);
      this.entityData.define(BEACON, false);
      this.entityData.define(WORK, false);
      this.entityData.define(LOAD, 0);
      this.entityData.define(SUPPLY, 0);
      this.entityData.define(COOLDOWN, 0);
      this.entityData.define(BED_SLOT, new Vector3f(Float.NaN, 0.0F, 0.0F));
      this.entityData.define(CARGO, 0);
   }

   public PvdCargo cargo() {
      int var1 = (Integer)this.entityData.get(CARGO);
      return var1 <= 0 ? null : PvdCargo.of(var1 - 1);
   }

   public void setCargo(PvdCargo var1) {
      this.entityData.set(CARGO, var1 == null ? 0 : var1.ordinal() + 1);
   }

   public int getTier() {
      return Math.max(1, Math.min(3, (Integer)this.entityData.get(TIER)));
   }

   public int getMaterials() {
      return (Integer)this.entityData.get(MATERIALS);
   }

   public FLPVTeam getSide() {
      return FLPVTeam.byId((Integer)this.entityData.get(SIDE));
   }

   public boolean isLocked() {
      return (Boolean)this.entityData.get(LOCKED);
   }

   public int getHackPct() {
      return (Integer)this.entityData.get(HACK);
   }

   public int getCarrierId() {
      return (Integer)this.entityData.get(CARRIER);
   }

   public int getVehicleId() {
      return (Integer)this.entityData.get(VEHICLE);
   }

   public Vector3f getBedSlot() {
      return (Vector3f)this.entityData.get(BED_SLOT);
   }

   public void setBedSlot(double var1, double var3, double var5) {
      Vector3f var7 = (Vector3f)this.entityData.get(BED_SLOT);
      if (!(Math.abs(var7.x - var1) < 1.0E-4) || !(Math.abs(var7.y - var3) < 1.0E-4) || !(Math.abs(var7.z - var5) < 1.0E-4)) {
         this.entityData.set(BED_SLOT, new Vector3f((float)var1, (float)var3, (float)var5));
      }
   }

   public boolean isBeacon() {
      return (Boolean)this.entityData.get(BEACON);
   }

   public int getSupplyId() {
      return (Integer)this.entityData.get(SUPPLY);
   }

   public void setSupplyId(int var1) {
      this.entityData.set(SUPPLY, Math.max(0, var1));
   }

   public int getCooldownSeconds() {
      return (Integer)this.entityData.get(COOLDOWN);
   }

   public void setCooldownSeconds(int var1) {
      int var2 = Math.max(0, var1);
      if (var2 != (Integer)this.entityData.get(COOLDOWN)) {
         this.entityData.set(COOLDOWN, var2);
      }
   }

   public int getLoadPct() {
      return (Integer)this.entityData.get(LOAD);
   }

   public void setLoadPct(int var1) {
      int var2 = Math.max(0, Math.min(199, var1));
      if (var2 != (Integer)this.entityData.get(LOAD)) {
         this.entityData.set(LOAD, var2);
      }
   }

   public boolean isDropBar() {
      return this.getLoadPct() > 100;
   }

   public int barPct() {
      int var1 = this.getLoadPct();
      return var1 > 100 ? var1 - 100 : var1;
   }

   public boolean isHacking() {
      return this.hackerId != null;
   }

   public boolean isOnGround() {
      return this.getCarrierId() < 0 && this.getVehicleId() < 0;
   }

   public static double bedDepth(int var0) {
      return switch (var0) {
         case 2 -> 1.25;
         case 3 -> 0.8;
         default -> 0.85;
      };
   }

   public static double bedHeight(int var0) {
      return switch (var0) {
         case 2 -> 0.65;
         case 3 -> 0.95;
         default -> 0.4;
      };
   }

   public static float maxHealth(int var0) {
      return 200.0F;
   }

   public void setup(int var1, int var2, FLPVTeam var3, boolean var4, boolean var5) {
      int var6 = Math.max(1, Math.min(3, var1));
      this.entityData.set(TIER, var6);
      this.entityData.set(MATERIALS, Math.max(0, var2));
      this.entityData.set(SIDE, var3 == null ? FLPVTeam.NONE.ordinal() : var3.ordinal());
      this.entityData.set(LOCKED, var4);
      this.entityData.set(BEACON, var5);
      this.health = maxHealth(var6);
   }

   public void setCarrierId(int var1) {
      this.entityData.set(CARRIER, var1);
      this.setNoGravity(var1 >= 0 || this.getVehicleId() >= 0);
   }

   public void setVehicleId(int var1) {
      this.entityData.set(VEHICLE, var1);
      this.setNoGravity(var1 >= 0 || this.getCarrierId() >= 0);
   }

   public void startHack(ServerPlayer var1, boolean var2) {
      this.hackerId = var1.getUUID();
      this.hackByEnemy = var2;
      this.entityData.set(HACK, 50);
   }

   public void cancelHack() {
      this.hackerId = null;
      this.entityData.set(HACK, 0);
   }

   public void unlock() {
      this.hackerId = null;
      this.entityData.set(LOCKED, false);
      this.entityData.set(HACK, 0);
   }

   public UUID hackerId() {
      return this.hackerId;
   }

   public boolean hackByEnemy() {
      return this.hackByEnemy;
   }

   public void onAddedToWorld() {
      super.onAddedToWorld();
      if (!this.level().isClientSide) {
         FLPVHaul.register(this);
      }
   }

   public void onRemovedFromWorld() {
      super.onRemovedFromWorld();
      if (!this.level().isClientSide) {
         FLPVHaul.unregister(this);
         RemovalReason var1 = this.getRemovalReason();
         if (this.getSupplyId() > 0 && var1 != null && var1.shouldDestroy()) {
            FLPVSupplier.onCrateRemoved(this);
         }
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         if (this.getCarrierId() >= 0) {
            FLPVCarry.mark(this.getCarrierId(), this.getTier());
         }
      } else if (this.level() instanceof ServerLevel var1) {
         if (this.hackerId != null && this.tickCount % 5 == 0) {
            this.checkHacker(var1);
         }

         int var7 = this.getCarrierId();
         if (var7 >= 0) {
            if (var1.getEntity(var7) instanceof ServerPlayer var9 && var9.isAlive() && !var9.isSpectator() && !var9.isPassenger() && var9.level() == var1) {
               Vec3 var10 = Vec3.directionFromRotation(0.0F, var9.getYRot());
               this.setPos(var9.getX() + var10.x * 0.65, var9.getY() + 0.5, var9.getZ() + var10.z * 0.65);
               this.setYRot(var9.getYRot());
               this.setDeltaMovement(Vec3.ZERO);
               if (this.tickCount % 10 == 0) {
                  var9.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, this.workSide != null ? 1 : FLPVHaul.config().carrySlowness, false, false, false));
               }
            } else {
               FLPVHaul.release(this);
            }
         } else if (this.getVehicleId() >= 0) {
            if (this.tickCount % 5 == 0) {
               FLPVHaul.checkLoaded(var1, this);
            }
         } else {
            if (this.isNoGravity()) {
               this.setNoGravity(false);
            }

            if ((this.tickCount + this.getId()) % 20 == 0) {
               this.liftOutOfBlocks(var1);
            }

            Vec3 var3 = this.getDeltaMovement();
            if (!this.onGround()
               || !(var3.x * var3.x + var3.z * var3.z < 1.0E-6)
               || !(Math.abs(var3.y) < 0.001)
               || (this.tickCount + this.getId()) % 10 == 0) {
               Vec3 var4 = this.getDeltaMovement();
               if (!this.isNoGravity()) {
                  var4 = var4.add(0.0, -0.04, 0.0);
               }

               this.move(MoverType.SELF, var4);
               float var5 = this.onGround() ? 0.54600006F : 0.91F;
               Vec3 var6 = this.getDeltaMovement();
               this.setDeltaMovement(var6.x * var5, this.onGround() ? 0.0 : var6.y * 0.98, var6.z * var5);
               if (this.getY() < var1.getMinBuildHeight() - 16) {
                  FLPVHaul.destroy(this, "пустота");
               }
            }
         }
      }
   }

   public boolean liftOutOfBlocks(ServerLevel var1) {
      AABB var2 = this.getBoundingBox().deflate(0.01);
      if (!this.insideBlocks(var1, var2)) {
         return false;
      } else {
         for (double var3 = 0.0625; var3 <= 2.0; var3 += 0.0625) {
            if (!this.insideBlocks(var1, var2.move(0.0, var3, 0.0))) {
               this.setPos(this.getX(), this.getY() + var3, this.getZ());
               this.setDeltaMovement(Vec3.ZERO);
               return true;
            }
         }

         return false;
      }
   }

   private boolean insideBlocks(ServerLevel var1, AABB var2) {
      for (VoxelShape var4 : var1.getBlockCollisions(this, var2)) {
         if (!var4.isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private void checkHacker(ServerLevel var1) {
      ServerPlayer var2 = var1.getServer().getPlayerList().getPlayer(this.hackerId);
      if (var2 == null || !var2.isAlive() || var2.isPassenger() || var2.distanceToSqr(this) > 100.0 || !this.isLocked()) {
         FLPVHaul.abortHack(this.hackerId);
         this.cancelHack();
      }
   }

   public InteractionResult interact(Player var1, InteractionHand var2) {
      if (var2 != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else {
         if (!this.level().isClientSide && var1 instanceof ServerPlayer var3) {
            FLPVHaul.onCrateUse(var3, this);
         }

         return InteractionResult.SUCCESS;
      }
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith() {
      return !this.isRemoved() && this.isOnGround();
   }

   public boolean isPushable() {
      return false;
   }

   public boolean skipAttackInteraction(Entity var1) {
      return true;
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (!this.level().isClientSide && !this.isRemoved() && !(var2 <= 0.0F)) {
         boolean var3 = var1.is(DamageTypes.GENERIC_KILL) || var1.is(DamageTypes.FELL_OUT_OF_WORLD);
         if (var3 || !var1.is(DamageTypeTags.IS_FALL) && !var1.is(DamageTypeTags.IS_FIRE) && !var1.is(DamageTypeTags.IS_DROWNING)) {
            if (!var3 && this.convoyBlastSpared(var1)) {
               return false;
            } else {
               if (this.health < 0.0F) {
                  this.health = maxHealth(this.getTier());
               }

               this.health -= var3 ? 1000000.0F : var2;
               if (this.health <= 0.0F) {
                  String var4 = var1.getEntity() != null ? var1.getEntity().getName().getString() : "взрыв";
                  FLPVHaul.destroy(this, var4);
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean convoyBlastSpared(DamageSource var1) {
      Entity var2 = var1.getDirectEntity();
      boolean var3 = var2 instanceof ShrapnelEntity;
      if (!var3 && !var1.is(DamageTypeTags.IS_EXPLOSION)) {
         return false;
      } else {
         return this.getSupplyId() > 0 && FLPVSupplier.isConvoyOrder(this.getSupplyId())
            ? var3 || this.tickCount < 200 || var2 == null || var2.distanceToSqr(this) > 9.0 || IvfFleet.isIvfVehicle(var2)
            : false;
      }
   }

   public boolean shouldRenderAtSqrDistance(double var1) {
      return this.isBeacon() ? var1 < 262144.0 : super.shouldRenderAtSqrDistance(var1);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
      int var2 = Math.max(1, Math.min(3, var1.getInt("Tier")));
      this.entityData.set(TIER, var2);
      this.entityData.set(MATERIALS, Math.max(0, var1.getInt("Materials")));
      this.entityData.set(SIDE, var1.getInt("Side"));
      this.entityData.set(LOCKED, var1.getBoolean("Locked"));
      this.entityData.set(BEACON, var1.getBoolean("Beacon"));
      this.health = var1.contains("Health") ? var1.getFloat("Health") : maxHealth(var2);
      this.pointId = var1.contains("Point") ? var1.getInt("Point") : -1;
      this.entityData.set(SUPPLY, Math.max(0, var1.getInt("Supply")));
      this.lastHandler = var1.getString("Handler");
      this.setWorkSide(var1.contains("WorkSide") ? var1.getString("WorkSide") : null);
      this.entityData.set(CARGO, Math.max(0, var1.getInt("PvdCargo")));
      this.maker = var1.hasUUID("Maker") ? var1.getUUID("Maker") : null;
      this.makerName = var1.getString("MakerName");
      this.yard = var1.getString("Yard");
      this.madeMs = var1.getLong("Made");
      this.downMs = var1.getLong("Down");
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
      var1.putInt("Tier", this.getTier());
      var1.putInt("Materials", this.getMaterials());
      var1.putInt("Side", (Integer)this.entityData.get(SIDE));
      var1.putBoolean("Locked", this.isLocked());
      var1.putBoolean("Beacon", this.isBeacon());
      var1.putFloat("Health", this.health < 0.0F ? maxHealth(this.getTier()) : this.health);
      var1.putInt("Point", this.pointId);
      var1.putInt("Supply", this.getSupplyId());
      var1.putString("Handler", this.lastHandler == null ? "" : this.lastHandler);
      if (this.workSide != null) {
         var1.putString("WorkSide", this.workSide);
      }

      if (this.cargo() != null) {
         var1.putInt("PvdCargo", (Integer)this.entityData.get(CARGO));
         if (this.maker != null) {
            var1.putUUID("Maker", this.maker);
         }

         var1.putString("MakerName", this.makerName);
         var1.putString("Yard", this.yard);
         var1.putLong("Made", this.madeMs);
         var1.putLong("Down", this.downMs);
      }
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
