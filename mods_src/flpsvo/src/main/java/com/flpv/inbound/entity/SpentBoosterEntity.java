package com.flpv.inbound.entity;

import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SpentBoosterEntity extends Entity {
   private static final EntityDataAccessor<Byte> DATA_WEAPON = SynchedEntityData.defineId(SpentBoosterEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Long> DATA_BORN_AT = SynchedEntityData.defineId(SpentBoosterEntity.class, EntityDataSerializers.LONG);
   private static final EntityDataAccessor<Long> DATA_REMOVE_AT = SynchedEntityData.defineId(SpentBoosterEntity.class, EntityDataSerializers.LONG);
   private int landedAt = -1;
   public final float spin;

   public SpentBoosterEntity(EntityType<? extends SpentBoosterEntity> var1, Level var2) {
      super(var1, var2);
      this.spin = (var2.random.nextFloat() * 0.6F + 0.7F) * (var2.random.nextBoolean() ? 18.0F : -18.0F);
      if (!var2.isClientSide) {
         this.setLifetime(0, 400L);
      }
   }

   public static void spawn(ServerLevel var0, StrikeProjectile var1, double var2) {
      SpentBoosterEntity var4 = new SpentBoosterEntity((EntityType<? extends SpentBoosterEntity>)ModEntities.SPENT_BOOSTER.get(), var0);
      Vec3 var5 = Local.at(var1.position(), var1.getYRot(), var1.getXRot(), 0.0, -0.5, -var2 * 0.8);
      Vec3 var6 = var1.getDeltaMovement().scale(0.55).add((var0.random.nextDouble() - 0.5) * 0.2, -0.15, (var0.random.nextDouble() - 0.5) * 0.2);
      var4.moveTo(var5.x, var5.y, var5.z, var1.getYRot(), var1.getXRot());
      var4.setDeltaMovement(var6);
      var4.entityData.set(DATA_WEAPON, (byte)var1.weapon().id());
      var0.addFreshEntity(var4);
   }

   public WeaponType weapon() {
      return WeaponType.byId((Byte)this.entityData.get(DATA_WEAPON));
   }

   public int age() {
      return (int)Math.min(2147483647L, Math.max(0L, this.level().getGameTime() - (Long)this.entityData.get(DATA_BORN_AT)));
   }

   public float visibility(float var1) {
      return BoosterLifetime.visibility((float)this.remainingTicks() - var1);
   }

   public long remainingTicks() {
      return (Long)this.entityData.get(DATA_REMOVE_AT) - this.level().getGameTime();
   }

   private void setLifetime(int var1, long var2) {
      this.entityData.set(DATA_BORN_AT, this.level().getGameTime() - var1);
      this.entityData.set(DATA_REMOVE_AT, this.level().getGameTime() + var2);
   }

   public boolean landed() {
      return this.onGround();
   }

   public void tick() {
      super.tick();
      Vec3 var1 = this.getDeltaMovement();
      if (!this.onGround()) {
         var1 = var1.scale(0.985).add(0.0, -0.06, 0.0);
      } else {
         var1 = var1.multiply(0.5, 0.0, 0.5).add(0.0, -0.06, 0.0);
      }

      this.setDeltaMovement(var1);
      this.move(MoverType.SELF, var1);
      if (!this.level().isClientSide) {
         if (this.onGround() && this.landedAt < 0) {
            this.landedAt = this.age();
            this.entityData.set(DATA_REMOVE_AT, Math.min((Long)this.entityData.get(DATA_REMOVE_AT), this.level().getGameTime() + 100L));
            this.level().playSound((Player)null, BlockPos.containing(this.position()), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.2F, 0.5F);
         }

         if (this.getY() < this.level().getMinBuildHeight() - 32) {
            this.entityData.set(DATA_REMOVE_AT, Math.min((Long)this.entityData.get(DATA_REMOVE_AT), this.level().getGameTime() + 40L + 20L));
         }

         if (this.remainingTicks() <= 0L) {
            this.discard();
         }
      }
   }

   public boolean shouldRenderAtSqrDistance(double var1) {
      return var1 < 262144.0;
   }

   public void defineSynchedData() {
      this.entityData.define(DATA_WEAPON, (byte)0);
      this.entityData.define(DATA_BORN_AT, 0L);
      this.entityData.define(DATA_REMOVE_AT, 0L);
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      int var2 = var1.getInt("age");
      this.landedAt = var1.contains("landedAt") ? var1.getInt("landedAt") : -1;
      long var3 = var1.contains("remaining") ? var1.getLong("remaining") : 400 - var2;
      this.setLifetime(var2, var3);
      this.entityData.set(DATA_WEAPON, var1.getByte("weapon"));
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      var1.putInt("age", this.age());
      var1.putInt("landedAt", this.landedAt);
      var1.putLong("remaining", this.remainingTicks());
      var1.putByte("weapon", (Byte)this.entityData.get(DATA_WEAPON));
   }
}
