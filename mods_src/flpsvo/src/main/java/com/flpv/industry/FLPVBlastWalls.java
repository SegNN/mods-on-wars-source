package com.flpv.industry;

import com.flpv.FLPV;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class FLPVBlastWalls {
   public static final float NOTHING = 0.05F;
   private static final double STEP = 0.25;
   private static Field radiusField;
   private static boolean radiusMissing;
   public static final float LAUNCHER_DAMAGE = 26.0F;
   public static final double LAUNCHER_KILLS = 1.25;
   public static final double LAUNCHER_REACH = 3.6;

   private FLPVBlastWalls() {
   }

   public static float through(ServerLevel var0, Vec3 var1, Vec3 var2) {
      if (var0 != null && var1 != null && var2 != null) {
         Vec3 var3 = var2.subtract(var1);
         double var4 = var3.length();
         if (var4 < 0.001) {
            return 1.0F;
         } else {
            int var6 = (int)Math.min(512.0, Math.ceil(var4 / 0.25));
            BlockPos var7 = null;
            BlockPos var8 = BlockPos.containing(var2);
            float var9 = 1.0F;
            MutableBlockPos var10 = new MutableBlockPos();

            for (int var11 = 1; var11 < var6; var11++) {
               double var12 = (double)var11 / var6;
               var10.set(
                  Mth.floor(var1.x + var3.x * var12),
                  Mth.floor(var1.y + var3.y * var12),
                  Mth.floor(var1.z + var3.z * var12)
               );
               if (!var10.equals(var7) && !var10.equals(var8)) {
                  var7 = var10.immutable();
                  var9 *= pass(var0, var7);
                  if (var9 < 0.05F) {
                     return 0.0F;
                  }
               }
            }

            return var9;
         }
      } else {
         return 1.0F;
      }
   }

   static float pass(ServerLevel var0, BlockPos var1) {
      LevelChunk var2 = var0.getChunkSource().getChunkNow(var1.getX() >> 4, var1.getZ() >> 4);
      if (var2 == null) {
         return 1.0F;
      } else {
         BlockState var3 = var2.getBlockState(var1);
         if (var3.isAir() || var3.getCollisionShape(var0, var1).isEmpty()) {
            return 1.0F;
         } else if (!var3.canOcclude()) {
            return 0.85F;
         } else {
            float var4 = var3.getBlock().getExplosionResistance();
            return Mth.clamp(0.7F - var4 * 0.025F, 0.12F, 0.7F);
         }
      }
   }

   public static float radius(Explosion var0) {
      if (var0 != null && !radiusMissing) {
         try {
            if (radiusField == null) {
               radiusField = ObfuscationReflectionHelper.findField(Explosion.class, "f_46017_");
            }

            return radiusField.getFloat(var0);
         } catch (Throwable var2) {
            radiusMissing = true;
            FLPV.LOGGER.warn("FrontPole: the radius of an explosion cannot be read ({}): blasts behind walls keep the vanilla rule", var2.toString());
            return -1.0F;
         }
      } else {
         return -1.0F;
      }
   }

   public static float launcherDamage(double var0, double var2) {
      double var4 = var0 * 1.25;
      double var6 = var0 * 3.6;
      return (float)(26.0 * Mth.clamp((var6 - var2) / (var6 - var4), 0.0, 1.0));
   }

   public static int launcher(ServerLevel var0, Explosion var1, Entity var2, List<Entity> var3) {
      float var4 = radius(var1);
      if (!(var4 <= 0.0F) && var3 != null) {
         Vec3 var5 = var1.getPosition();
         Vec3 var6 = var2.getDeltaMovement();
         Vec3 var7 = var6.lengthSqr() < 1.0E-6 ? var5.add(0.0, 0.15, 0.0) : var5.subtract(var6.normalize().scale(0.15));
         double var8 = var4 * 3.6;
         double var10 = var4 * 2.0;
         int var12 = 0;

         for (LivingEntity var14 : var0.getEntitiesOfClass(
            LivingEntity.class,
            new AABB(var7, var7).inflate(var8),
            var0x -> var0x.isAlive() && !var0x.isSpectator() && !var0x.ignoreExplosion() && var0x.getVehicle() == null
         )) {
            Vec3 var15 = var14.getBoundingBox().getCenter();
            double var16 = var15.distanceTo(var7);
            float var18 = var16 >= var8 ? 0.0F : Explosion.getSeenPercent(var7, var14);
            if (!(var18 <= 0.0F)) {
               double var19 = Math.max(0.0, 1.0 - Math.sqrt(var14.distanceToSqr(var5)) / var10) * Math.max(var18, through(var0, var7, var15));
               float var21 = var19 <= 0.0 ? 0.0F : (int)((var19 * var19 + var19) / 2.0 * 7.0 * var10 + 1.0);
               var3.remove(var14);
               if (var14.hurt(var1.getDamageSource(), Math.max(var21, launcherDamage(var4, var16) * var18))) {
                  var12++;
                  Vec3 var22 = var15.subtract(var7);
                  if (var22.lengthSqr() > 1.0E-4) {
                     var14.setDeltaMovement(var14.getDeltaMovement().add(var22.normalize().scale((1.0 - var16 / var8) * var18 * 0.5)));
                  }
               }
            }
         }

         return var12;
      } else {
         return 0;
      }
   }

   public static int rocket(ServerLevel var0, Explosion var1, List<Entity> var2) {
      float var3 = radius(var1);
      if (!(var3 <= 0.0F) && var2 != null && !var2.isEmpty()) {
         Vec3 var4 = var1.getPosition();
         double var5 = var3 * 2.0;
         ArrayList var7 = new ArrayList();
         ArrayList var8 = new ArrayList();
         Iterator var9 = var2.iterator();

         while (var9.hasNext()) {
            Entity var10 = (Entity)var9.next();
            if (var10 instanceof LivingEntity && !var10.ignoreExplosion() && !var10.isSpectator()) {
               double var11 = Math.sqrt(var10.distanceToSqr(var4)) / var5;
               if (!(var11 > 1.0)) {
                  float var13 = Explosion.getSeenPercent(var4, var10);
                  if (!(var13 >= 0.999F)) {
                     float var14 = through(var0, var4, var10.getBoundingBox().getCenter());
                     if (!(var14 <= var13 + 0.01F)) {
                        var9.remove();
                        var7.add(var10);
                        var8.add(var14);
                     }
                  }
               }
            }
         }

         for (int var16 = 0; var16 < var7.size(); var16++) {
            Entity var17 = (Entity)var7.get(var16);
            double var18 = Math.sqrt(var17.distanceToSqr(var4)) / var5;
            double var19 = (1.0 - var18) * ((Float)var8.get(var16)).floatValue();
            var17.hurt(var1.getDamageSource(), (int)((var19 * var19 + var19) / 2.0 * 7.0 * var5 + 1.0));
            Vec3 var15 = var17.position().subtract(var4);
            if (var15.lengthSqr() > 1.0E-4) {
               var17.setDeltaMovement(var17.getDeltaMovement().add(var15.normalize().scale(var19 * 0.5)));
            }
         }

         return var7.size();
      } else {
         return 0;
      }
   }
}
