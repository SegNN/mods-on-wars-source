package com.flpv.convoy.bot;

import com.flpv.ivf.IvfFleet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class ConvoyLineOfFire {
   private static final double PAD = 0.2;
   private static final double[] NONE = new double[0];
   private static final Map<UUID, double[]> HULLS = new HashMap<>();
   private static final int MAX_DOORS = 3;

   private ConvoyLineOfFire() {
   }

   private static double[] hull(Entity var0) {
      if (!(var0 instanceof ItemEntity) && !(var0 instanceof Projectile) && !(var0 instanceof ExperienceOrb)) {
         double[] var1 = HULLS.get(var0.getUUID());
         if (var1 == null) {
            if (HULLS.size() > 512) {
               HULLS.clear();
            }

            var1 = NONE;
            if (!(var0 instanceof ConvoyBotEntity) && !(var0 instanceof Player) && IvfFleet.isIvfVehicle(var0)) {
               String var2 = IvfFleet.modelId(var0);
               var1 = var2.isEmpty() ? new double[]{3.0, 3.0, 6.0} : IvfFleet.size(var2);
            }

            HULLS.put(var0.getUUID(), var1);
         }

         return var1 == NONE ? null : var1;
      } else {
         return null;
      }
   }

   public static boolean blocksClear(Level var0, Entity var1, Vec3 var2, Vec3 var3) {
      if (!chunksLoaded(var0, var2, var3)) {
         return false;
      } else {
         Vec3 var4 = var2;

         for (int var5 = 0; var5 <= 3; var5++) {
            BlockHitResult var6 = var0.clip(new ClipContext(var4, var3, Block.COLLIDER, Fluid.NONE, var1));
            if (var6.getType() == Type.MISS) {
               return true;
            }

            if (!passable(var0.getBlockState(var6.getBlockPos()))) {
               return false;
            }

            Vec3 var7 = var3.subtract(var6.getLocation());
            double var8 = var7.length();
            if (var8 < 0.3) {
               return true;
            }

            var4 = var6.getLocation().add(var7.scale(0.25 / var8));
         }

         return false;
      }
   }

   static boolean chunksLoaded(Level var0, Vec3 var1, Vec3 var2) {
      double var3 = var1.distanceTo(var2);
      int var5 = Math.max(1, (int)Math.ceil(var3 / 6.0));

      for (int var6 = 0; var6 <= var5; var6++) {
         double var7 = (double)var6 / var5;
         int var9 = (int)Math.floor(var1.x + (var2.x - var1.x) * var7) >> 4;
         int var10 = (int)Math.floor(var1.z + (var2.z - var1.z) * var7) >> 4;
         if (var0.getChunkSource().getChunkNow(var9, var10) == null) {
            return false;
         }
      }

      return true;
   }

   private static boolean passable(BlockState var0) {
      return var0.getBlock() instanceof DoorBlock
         || var0.getBlock() instanceof TrapDoorBlock
         || var0.getBlock() instanceof FenceGateBlock
         || var0.is(BlockTags.DOORS)
         || var0.is(BlockTags.TRAPDOORS)
         || var0.is(BlockTags.FENCE_GATES);
   }

   public static boolean vehicleBetween(Level var0, LivingEntity var1, LivingEntity var2) {
      Vec3 var3 = var1.getEyePosition();
      Vec3 var4 = var2.getEyePosition();
      AABB var5 = new AABB(var3, var4).inflate(5.0);
      Entity var6 = var1.getRootVehicle();
      Entity var7 = var2.getRootVehicle();
      List var8 = var0.getEntities((Entity)null, var5, var4x -> var4x != var1 && var4x != var2 && var4x != var6 && var4x != var7 && !var4x.isRemoved());

      for (int var9 = 0; var9 < var8.size(); var9++) {
         Entity var10 = (Entity)var8.get(var9);
         double[] var11 = hull(var10);
         if (var11 != null && crosses(var10, var11, var3, var4)) {
            return true;
         }
      }

      return false;
   }

   public static boolean vehicleOnRay(Level var0, Vec3 var1, Vec3 var2, Entity var3, Entity var4) {
      AABB var5 = new AABB(var1, var2).inflate(5.0);
      List var6 = var0.getEntities((Entity)null, var5, var2x -> var2x != var3 && var2x != var4 && !var2x.isRemoved() && !(var2x instanceof LivingEntity));

      for (int var7 = 0; var7 < var6.size(); var7++) {
         Entity var8 = (Entity)var6.get(var7);
         double[] var9 = hull(var8);
         if (var9 != null && crosses(var8, var9, var1, var2)) {
            return true;
         }
      }

      return false;
   }

   public static List<ConvoyLineOfFire.Hull> hullsNear(Level var0, AABB var1) {
      List var2 = var0.getEntities((Entity)null, var1, var0x -> !var0x.isRemoved() && !(var0x instanceof Mob) && !(var0x instanceof Player));
      ArrayList var3 = new ArrayList(var2.size());

      for (int var4 = 0; var4 < var2.size(); var4++) {
         Entity var5 = (Entity)var2.get(var4);
         double[] var6 = hull(var5);
         if (var6 != null) {
            var3.add(new ConvoyLineOfFire.Hull(var5, var6));
         }
      }

      return var3;
   }

   public static double hullDistance(ConvoyLineOfFire.Hull var0, double var1, double var3, double var5) {
      Entity var7 = var0.vehicle();
      double[] var8 = var0.size();
      if (!(var3 > var7.getY() + var8[1] + 0.5) && !(var3 + 1.8 < var7.getY() - 0.5)) {
         float var9 = IvfFleet.headingYawFast(var7);
         double var10 = Math.toRadians(Float.isNaN(var9) ? var7.getYRot() : var9);
         double var12 = var1 - var7.getX();
         double var14 = var5 - var7.getZ();
         double var16 = Math.abs(var12 * Math.cos(var10) + var14 * Math.sin(var10));
         double var18 = Math.abs(-var12 * Math.sin(var10) + var14 * Math.cos(var10));
         return Math.hypot(Math.max(0.0, var16 - var8[0] * 0.5), Math.max(0.0, var18 - var8[2] * 0.5));
      } else {
         return Double.MAX_VALUE;
      }
   }

   public static double clearance(List<ConvoyLineOfFire.Hull> var0, double var1, double var3, double var5) {
      double var7 = Double.MAX_VALUE;

      for (int var9 = 0; var9 < var0.size(); var9++) {
         var7 = Math.min(var7, hullDistance((ConvoyLineOfFire.Hull)var0.get(var9), var1, var3, var5));
      }

      return var7;
   }

   public static boolean rayBlocked(List<ConvoyLineOfFire.Hull> var0, Vec3 var1, Vec3 var2, Entity var3) {
      for (int var4 = 0; var4 < var0.size(); var4++) {
         ConvoyLineOfFire.Hull var5 = (ConvoyLineOfFire.Hull)var0.get(var4);
         if (var5.vehicle() != var3 && crosses(var5.vehicle(), var5.size(), var1, var2)) {
            return true;
         }
      }

      return false;
   }

   static boolean crosses(Entity var0, double[] var1, Vec3 var2, Vec3 var3) {
      float var4 = IvfFleet.headingYawFast(var0);
      double var5 = Math.toRadians(Float.isNaN(var4) ? var0.getYRot() : var4);
      double var7 = Math.cos(var5);
      double var9 = Math.sin(var5);
      double var11 = var1[0] * 0.5 + 0.2;
      double var13 = var1[2] * 0.5 + 0.2;
      double var15 = var0.getY() - 0.2;
      double var17 = var0.getY() + var1[1] + 0.2;
      double var19 = var2.x - var0.getX();
      double var21 = var2.z - var0.getZ();
      double var23 = var3.x - var0.getX();
      double var25 = var3.z - var0.getZ();
      double[] var27 = new double[]{var19 * var7 + var21 * var9, var2.y, -var19 * var9 + var21 * var7};
      double[] var28 = new double[]{var23 * var7 + var25 * var9, var3.y, -var23 * var9 + var25 * var7};
      double[] var29 = new double[]{-var11, var15, -var13};
      double[] var30 = new double[]{var11, var17, var13};
      double var31 = 0.0;
      double var33 = 1.0;

      for (int var35 = 0; var35 < 3; var35++) {
         double var36 = var28[var35] - var27[var35];
         if (Math.abs(var36) < 1.0E-9) {
            if (var27[var35] < var29[var35] || var27[var35] > var30[var35]) {
               return false;
            }
         } else {
            double var38 = (var29[var35] - var27[var35]) / var36;
            double var40 = (var30[var35] - var27[var35]) / var36;
            if (var38 > var40) {
               double var42 = var38;
               var38 = var40;
               var40 = var42;
            }

            var31 = Math.max(var31, var38);
            var33 = Math.min(var33, var40);
            if (var31 > var33) {
               return false;
            }
         }
      }

      return true;
   }

   public record Hull(Entity vehicle, double[] size) {
   }
}
