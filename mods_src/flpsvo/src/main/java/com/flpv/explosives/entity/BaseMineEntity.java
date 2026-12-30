package com.flpv.explosives.entity;

import com.flpv.explosives.MineField;
import com.flpv.explosives.MinePlanting;
import com.flpv.ivf.IvfFleet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class BaseMineEntity extends Entity implements GeoEntity, OwnableEntity, IDefusableMine {
   protected static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(BaseMineEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   protected static final EntityDataAccessor<Boolean> ARMED = SynchedEntityData.defineId(BaseMineEntity.class, EntityDataSerializers.BOOLEAN);
   protected static final EntityDataAccessor<Boolean> IS_BURIED = SynchedEntityData.defineId(BaseMineEntity.class, EntityDataSerializers.BOOLEAN);
   public static final int DEFAULT_DEFUSE_PROGRESS = 60;
   private static final int LIVE = 10;
   private static final int STILL = 3;
   private static final double BOUNCE = 0.2;
   private static final double SLIDE = 0.55;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   protected int fuseTime = 0;
   private boolean detonating = false;
   private boolean resting;
   private int since;
   private int still;
   private long cell;
   @Nullable
   private Player planter;
   private double toX;
   private double toY;
   private double toZ;
   private float toYaw;
   private int steps;
   private int unheard;

   public BaseMineEntity(EntityType<?> var1, Level var2) {
      super(var1, var2);
   }

   protected void defineSynchedData() {
      this.entityData.define(OWNER_UUID, Optional.empty());
      this.entityData.define(ARMED, true);
      this.entityData.define(IS_BURIED, false);
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
      if (var1.hasUUID("Owner")) {
         this.setOwnerUUID(var1.getUUID("Owner"));
      }

      if (var1.contains("Armed")) {
         this.entityData.set(ARMED, var1.getBoolean("Armed"));
      }

      if (var1.contains("IsBuried")) {
         this.entityData.set(IS_BURIED, var1.getBoolean("IsBuried"));
      }
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
      if (this.getOwnerUUID() != null) {
         var1.putUUID("Owner", this.getOwnerUUID());
      }

      var1.putBoolean("Armed", (Boolean)this.entityData.get(ARMED));
      var1.putBoolean("IsBuried", (Boolean)this.entityData.get(IS_BURIED));
   }

   @Nullable
   public UUID getOwnerUUID() {
      return (UUID)((Optional)this.entityData.get(OWNER_UUID)).orElse(null);
   }

   public void setOwnerUUID(@Nullable UUID var1) {
      this.entityData.set(OWNER_UUID, Optional.ofNullable(var1));
   }

   @Nullable
   public LivingEntity getOwner() {
      try {
         UUID var1 = this.getOwnerUUID();
         return var1 == null ? null : this.level().getPlayerByUUID(var1);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   public void tick() {
      if (this.level().isClientSide) {
         this.follow();
      } else if (this.planter != null) {
         if (!MinePlanting.holds(this.planter, this)) {
            this.discard();
         }
      } else if (this.resting) {
         this.rest();
      } else {
         super.tick();
         if (!this.isRemoved()) {
            this.fall();
         }
      }
   }

   private void fall() {
      if (!this.inBlock() || this.lift()) {
         Vec3 var1 = this.getDeltaMovement();
         if (!this.isNoGravity()) {
            var1 = var1.add(0.0, -0.04, 0.0);
         }

         if (this.isInWater()) {
            var1 = var1.scale(0.8);
         }

         double var2 = var1.y;
         this.setDeltaMovement(var1);
         this.move(MoverType.SELF, var1);
         var1 = this.getDeltaMovement();
         if (!this.onGround()) {
            this.still = 0;
            this.setDeltaMovement(var1.scale(0.98));
         } else {
            if (var2 < -0.12) {
               this.thud((float)Mth.clamp(-var2, 0.15, 0.8));
            }

            BlockPos var4 = this.getBlockPosBelowThatAffectsMyMovement();
            double var5 = Math.min(0.92, this.level().getBlockState(var4).getFriction(this.level(), var4, this) * 0.55 + (this.isInWater() ? 0.2 : 0.0));
            var1 = new Vec3(var1.x * var5, var2 < -0.3 ? -var2 * 0.2 : 0.0, var1.z * var5);
            this.setDeltaMovement(var1);
            this.still = var1.lengthSqr() < 4.0E-4 ? this.still + 1 : 0;
            if (this.still >= 3) {
               this.settle();
            }
         }
      }
   }

   private void thud(float var1) {
      BlockState var2 = this.level().getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.05, this.getZ()));
      if (!var2.isAir()) {
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), var2.getSoundType().getHitSound(), SoundSource.BLOCKS, var1, 0.7F);
      }
   }

   private void settle() {
      if (!this.resting) {
         this.setDeltaMovement(Vec3.ZERO);
         this.setOnGround(true);
         this.resting = true;
         this.since = this.tickCount;
         this.cell = MineField.add(this);
      }
   }

   private void loose() {
      if (this.resting) {
         this.resting = false;
         this.still = 0;
         MineField.remove(this, this.cell);
      }
   }

   private void rest() {
      int var1 = this.tickCount + this.getId();
      if (var1 % 10 == 0) {
         if (this.inBlock()) {
            this.loose();
            return;
         }

         if (!this.level().getBlockCollisions(this, this.getBoundingBox().move(0.0, -0.05, 0.0)).iterator().hasNext()) {
            this.loose();
            this.setDeltaMovement(Vec3.ZERO);
            this.setOnGround(false);
            return;
         }
      }

      if (var1 % 4 == 0 && this.live()) {
         if (!IvfFleet.hasWheels() && this.ivfVehicleOver()) {
            this.detonate();
         } else {
            this.checkCollisions();
         }
      }
   }

   private boolean inBlock() {
      return this.level().getBlockCollisions(this, this.getBoundingBox().deflate(0.02, 0.04, 0.02)).iterator().hasNext();
   }

   private boolean lift() {
      double var1 = this.getY();

      for (VoxelShape var4 : this.level().getBlockCollisions(this, this.getBoundingBox().deflate(0.02, 0.04, 0.02))) {
         if (!var4.isEmpty()) {
            var1 = Math.max(var1, var4.max(Axis.Y));
         }
      }

      AABB var5 = this.getBoundingBox().move(0.0, var1 + 0.001 - this.getY(), 0.0);
      if (var1 - this.getY() <= 1.01 && !this.level().getBlockCollisions(this, var5.deflate(0.02, 0.0, 0.02)).iterator().hasNext()) {
         this.setPos(this.getX(), var1 + 0.001, this.getZ());
         return true;
      } else {
         this.defuse();
         return false;
      }
   }

   public boolean live() {
      return this.resting && this.tickCount - this.since >= 10 && this.isArmed() && !this.isRemoved();
   }

   public void plantedBy(Player var1) {
      this.planter = var1;
      this.setArmed(false);
      this.setOnGround(true);
   }

   public void planted() {
      this.planter = null;
      this.setArmed(true);
      this.settle();
   }

   public boolean shouldBeSaved() {
      return this.planter == null && super.shouldBeSaved();
   }

   public void onRemovedFromWorld() {
      super.onRemovedFromWorld();
      this.loose();
   }

   public void lerpTo(double var1, double var3, double var5, float var7, float var8, int var9, boolean var10) {
      this.toX = var1;
      this.toY = var3;
      this.toZ = var5;
      this.toYaw = var7;
      this.steps = 3;
      if (++this.unheard > 2) {
         this.setPos(var1, var3, var5);
         this.setOldPosAndRot();
         this.steps = 0;
      }
   }

   private void follow() {
      this.unheard = 0;
      if (this.steps > 0) {
         double var1 = 1.0 / this.steps--;
         this.setPos(
            Mth.lerp(var1, this.getX(), this.toX), Mth.lerp(var1, this.getY(), this.toY), Mth.lerp(var1, this.getZ(), this.toZ)
         );
         this.setYRot(this.getYRot() + (float)var1 * Mth.wrapDegrees(this.toYaw - this.getYRot()));
      }
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> var1) {
      super.onSyncedDataUpdated(var1);
      if (IS_BURIED.equals(var1)) {
         this.refreshDimensions();
      }
   }

   public abstract double plateRadius();

   public abstract double plateHeight();

   public boolean steppedOn(Player var1, AABB var2) {
      return this.live() && this.shouldTrigger(var1) && var1.isPickable() && var2.intersects(this.getBoundingBox().inflate(0.02, 0.1, 0.02));
   }

   protected boolean ivfVehicleOver() {
      if (!IvfFleet.available()) {
         return false;
      } else {
         for (Entity var2 : this.level().getEntities(this, this.getBoundingBox().inflate(6.0, 3.0, 6.0), IvfFleet::isIvfVehicle)) {
            if (!IvfFleet.isDestroyed(var2)) {
               String var3 = IvfFleet.modelId(var2);
               double[] var4 = var3 == null ? null : IvfFleet.size(var3);
               Vec3 var5 = IvfFleet.worldPoint(var2, 0.0, 0.0, 0.0);
               Vec3 var6 = IvfFleet.worldPoint(var2, 0.0, 0.0, 1.0);
               Vec3 var7 = IvfFleet.worldPoint(var2, 1.0, 0.0, 0.0);
               if (var4 != null && var4.length >= 3 && var5 != null && var6 != null && var7 != null) {
                  Vec3 var8 = this.position().subtract(var5);
                  double var9 = var8.dot(var6.subtract(var5));
                  double var11 = var8.dot(var7.subtract(var5));
                  if (Math.abs(var11) <= var4[0] / 2.0 + 0.25 && Math.abs(var9) <= var4[2] / 2.0 + 0.25 && var8.y > -1.5 && var8.y < 1.0) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   protected void checkCollisions() {
      List var1 = this.level()
         .getEntities(
            this,
            this.getBoundingBox().inflate(0.2, 0.2, 0.2),
            var1x -> var1x instanceof LivingEntity && !(var1x instanceof Player) && var1x.isPickable() && !var1x.isPassenger() && this.shouldTrigger(var1x)
         );
      if (!var1.isEmpty() || this.mtsVehicleOver()) {
         this.detonate();
      }
   }

   protected boolean mtsVehicleOver() {
      return false;
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (!this.level().isClientSide) {
         if (this.detonating || this.planter != null) {
            return true;
         }

         Entity var3 = var1.getDirectEntity();
         Entity var4 = var1.getEntity();
         if (this.isArmed() && var3 != null && var3 != var4) {
            this.detonate();
            return true;
         }

         if (var4 instanceof Player && ((Player)var4).isCreative() && var1.is(DamageTypes.PLAYER_ATTACK)) {
            this.discard();
            return true;
         }

         if (this.isArmed()) {
            this.detonate();
            return true;
         }
      }

      return super.hurt(var1, var2);
   }

   protected boolean shouldTrigger(Entity var1) {
      return var1 instanceof LivingEntity;
   }

   public boolean isArmed() {
      return (Boolean)this.entityData.get(ARMED);
   }

   public void setArmed(boolean var1) {
      this.entityData.set(ARMED, var1);
   }

   protected boolean beginDetonation() {
      if (!this.level().isClientSide && !this.detonating && this.isAlive()) {
         this.detonating = true;
         this.setArmed(false);
         return true;
      } else {
         return false;
      }
   }

   public abstract void detonate();

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public boolean isPickable() {
      return this.planter == null;
   }

   @Override
   public void defuse() {
      if (!this.level().isClientSide) {
         this.discard();
         ItemEntity var1 = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), this.getDefusedItem());
         this.level().addFreshEntity(var1);
      }
   }

   @Override
   public boolean canBeDefused() {
      return this.onGround() && this.tickCount >= 20;
   }

   @Override
   public int getDefuseProgress() {
      return 60;
   }

   @Override
   public abstract ItemStack getDefusedItem();

   @Override
   public boolean isBuried() {
      return (Boolean)this.entityData.get(IS_BURIED);
   }

   @Override
   public void setBuried(boolean var1) {
      this.entityData.set(IS_BURIED, var1);
   }

   @NotNull
   public EntityDimensions getDimensions(@NotNull Pose var1) {
      return this.isBuried() ? super.getDimensions(var1).scale(0.3F) : super.getDimensions(var1);
   }
}
