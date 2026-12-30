package com.flpv.explosives.entity;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.GrenadeBalance;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVTeams;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

public class ShrapnelEntity extends ThrowableItemProjectile {
   private static final float ENTITY_DAMAGE_SCALE = 0.6F;
   private static final float ENTITY_MAX_DAMAGE = 8.0F;
   private static final float MTS_DAMAGE_SCALE = 0.08F;
   private static final float MTS_MIN_DAMAGE = 0.1F;
   private static final float MTS_MAX_DAMAGE = 1.25F;
   private float damage = 5.0F;
   private float maxDamage = 8.0F;
   private double maxRange = 50.0;
   private Vec3 startPos;

   public ShrapnelEntity(EntityType<? extends ThrowableItemProjectile> var1, Level var2) {
      super(var1, var2);
   }

   public ShrapnelEntity(EntityType<? extends ThrowableItemProjectile> var1, double var2, double var4, double var6, Level var8) {
      super(var1, var2, var4, var6, var8);
      this.startPos = new Vec3(var2, var4, var6);
   }

   public ShrapnelEntity(EntityType<? extends ThrowableItemProjectile> var1, LivingEntity var2, Level var3) {
      super(var1, var2, var3);
   }

   public void setDamage(float var1) {
      this.damage = var1;
   }

   public void setMaxDamage(float var1) {
      this.maxDamage = var1;
   }

   public void setMaxRange(double var1) {
      this.maxRange = var1;
   }

   public void setStartPos(Vec3 var1) {
      this.startPos = var1;
   }

   private float calculateDamage() {
      if (this.startPos == null) {
         return Math.min(this.damage * 0.6F * GrenadeBalance.config().shrapnelScale, this.maxDamage);
      } else {
         double var1 = this.position().distanceTo(this.startPos);
         double var3 = Math.max(0.1, 1.0 - var1 / this.maxRange);
         return Math.min((float)(this.damage * var3 * 0.6F * GrenadeBalance.config().shrapnelScale), this.maxDamage);
      }
   }

   protected Item getDefaultItem() {
      return Items.IRON_NUGGET;
   }

   private boolean struckVehicle() {
      Vec3 var1 = this.position();
      Vec3 var2 = this.getDeltaMovement();
      Entity var3 = null;
      double var4 = 2.0;
      DamageSource var6 = this.damageSources().thrown(this, this.getOwner());
      float var7 = this.calculateDamage();

      for (Entity var9 : IvfFleet.hullsNear(this, this.getBoundingBox().expandTowards(var2))) {
         double var10 = IvfFleet.fragment(var9, var6, var7, var1, var2, false);
         if (var10 >= 0.0 && var10 < var4) {
            var4 = var10;
            var3 = var9;
         }
      }

      if (var3 == null) {
         return false;
      } else {
         BlockHitResult var12 = this.level().clip(new ClipContext(var1, var1.add(var2), Block.COLLIDER, Fluid.NONE, this));
         if (var12.getType() != Type.MISS && var12.getLocation().distanceToSqr(var1) < var2.lengthSqr() * var4 * var4) {
            return false;
         } else {
            IvfFleet.fragment(var3, var6, var7, var1, var2, true);
            this.setPos(var1.add(var2.scale(var4)));
            if (this.random.nextFloat() < 0.3F) {
               this.level()
                  .playSound(
                     (Player)null,
                     this.getX(),
                     this.getY(),
                     this.getZ(),
                     (SoundEvent)Explosives.SHRAPNEL_HIT.get(),
                     SoundSource.NEUTRAL,
                     0.35F + this.random.nextFloat() * 0.25F,
                     0.85F + this.random.nextFloat() * 0.3F
                  );
            }

            this.discard();
            return true;
         }
      }
   }

   public void tick() {
      if (this.level().isClientSide || !this.struckVehicle()) {
         Vec3 var1 = this.position();
         super.tick();
         if (!this.level().isClientSide
            && !this.isRemoved()
            && this.position().distanceToSqr(var1) > 1.0E-7
            && MtsProjectileCompat.attackMultipartShrapnel(this, var1, this.position(), this.calculateMtsDamage())) {
            this.spawnHitEffects();
            this.discard();
         } else {
            if (this.tickCount > 60) {
               this.discard();
            }

            Vec3 var2 = this.getDeltaMovement();
            this.setDeltaMovement(var2.x * 0.992, var2.y * 0.992, var2.z * 0.992);
         }
      }
   }

   protected void onHitEntity(EntityHitResult var1) {
      Entity var2 = var1.getEntity();
      if (this.isMtsVehicle(var2)) {
         Vec3 var3 = this.position();
         Vec3 var4 = var3.add(this.getDeltaMovement());
         if (MtsProjectileCompat.attackMultipartShrapnel(this, var3, var4, this.calculateMtsDamage())) {
            this.spawnHitEffects();
            this.discard();
         }
      } else if (this.isProtectedVehicle(var2)) {
         this.discard();
      } else {
         Entity var14 = this.getOwner();
         if (var2 instanceof ServerPlayer var15) {
            boolean var5 = var15 == var14;
            boolean var6 = false;
            if (var14 instanceof ServerPlayer var7) {
               FLPVTeam var8 = FLPVTeams.teamOf(var15);
               FLPVTeam var9 = FLPVTeams.teamOf(var7);
               if (var8.isPlayable() && var8 == var9) {
                  var6 = true;
               }
            }

            if (var5 || var6) {
               double var16 = var15.getX();
               double var17 = var15.getZ();
               boolean var11 = false;

               for (MapBase var13 : FLPVBases.all()) {
                  if (var16 >= var13.minX() && var16 <= var13.maxX() && var17 >= var13.minZ() && var17 <= var13.maxZ()) {
                     var11 = true;
                     break;
                  }
               }

               if (var11) {
                  this.discard();
                  return;
               }
            }
         }

         if (MtsProjectileCompat.isExplosionShieldedByVehicle(this.startPos != null ? this.startPos : this.position(), var2)) {
            this.discard();
            return;
         }

         super.onHitEntity(var1);
         var2.invulnerableTime = 0;
         var2.hurt(this.damageSources().thrown(this, (Entity)null), this.calculateDamage());
         this.spawnHitEffects();
         this.discard();
      }
   }

   protected void onHitBlock(BlockHitResult var1) {
      super.onHitBlock(var1);
      if (this.level() instanceof ServerLevel var3) {
         BlockPos var4 = var1.getBlockPos();
         BlockState var5 = var3.getBlockState(var4);
         if (var5.is(Blocks.GLASS) || var5.is(Blocks.GLASS_PANES)) {
            var3.levelEvent(2001, var4, net.minecraft.world.level.block.Block.getId(var5));
            var3.destroyBlock(var4, false, this);
         }

         if (this.tickCount > 3 && var3.random.nextFloat() < 0.02F) {
            float var6 = 0.15F + var3.random.nextFloat() * 0.15F;
            float var7 = 0.85F + var3.random.nextFloat() * 0.3F;
            var3.playSound(
               (Player)null, this.getX(), this.getY(), this.getZ(), (SoundEvent)Explosives.SHRAPNEL_HIT.get(), SoundSource.NEUTRAL, var6, var7
            );
         }
      }

      this.discard();
   }

   protected boolean canHitEntity(Entity var1) {
      Entity var2 = var1.getRootVehicle();
      return !this.isMtsVehicle(var1) && !IvfFleet.hasHull(var2) && super.canHitEntity(var1);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   private float calculateMtsDamage() {
      return Mth.clamp(this.calculateDamage() * 0.08F, 0.1F, 1.25F);
   }

   private void spawnHitEffects() {
      if (this.level() instanceof ServerLevel var2 && this.tickCount > 3 && var2.random.nextFloat() < 0.02F) {
         float var3 = 0.15F + var2.random.nextFloat() * 0.15F;
         float var4 = 0.85F + var2.random.nextFloat() * 0.3F;
         var2.playSound(
            (Player)null, this.getX(), this.getY(), this.getZ(), (SoundEvent)Explosives.SHRAPNEL_HIT.get(), SoundSource.NEUTRAL, var3, var4
         );
      }
   }

   private boolean isMtsVehicle(Entity var1) {
      ResourceLocation var2 = var1 != null ? ForgeRegistries.ENTITY_TYPES.getKey(var1.getType()) : null;
      return var2 != null && var2.getNamespace().equals("mts") && var2.getPath().startsWith("builder_");
   }

   private boolean isProtectedVehicle(Entity var1) {
      if (var1 == null) {
         return false;
      } else {
         try {
            for (Class var2 = var1.getClass(); var2 != null && var2 != Object.class; var2 = var2.getSuperclass()) {
               String var3 = var2.getName().toLowerCase(Locale.ROOT);
               if (var3.contains("superbwarfare") && var3.contains("vehicle")) {
                  return true;
               }
            }
         } catch (Exception var4) {
         }

         return false;
      }
   }
}
