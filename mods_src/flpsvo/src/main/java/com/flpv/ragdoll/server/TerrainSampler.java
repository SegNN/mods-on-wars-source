package com.flpv.ragdoll.server;

import com.flpv.ivf.IvfFleet;
import com.flpv.ragdoll.entity.RagdollEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TerrainSampler {
   public static final int WINDOW_RADIUS = 4;
   public static final double REBUILD_DISTANCE = 1.5;
   public static final int NEVER_SKIP_RADIUS = 2;

   private TerrainSampler() {
   }

   public static boolean needsRebuild(Vec3 var0, Vec3 var1) {
      return var0 == null ? true : var0.distanceToSqr(var1) >= 2.25;
   }

   public static float[] sample(Level var0, Vec3 var1, Vec3 var2, Entity var3) {
      ArrayList var4 = new ArrayList(512);
      BlockPos var5 = BlockPos.containing(var1.x, var1.y, var1.z);
      MutableBlockPos var6 = new MutableBlockPos();
      byte var7 = 9;
      boolean[][][] var8 = new boolean[var7][var7][var7];

      for (int var9 = -4; var9 <= 4; var9++) {
         for (int var10 = -4; var10 <= 4; var10++) {
            for (int var11 = -4; var11 <= 4; var11++) {
               var6.set(var5.getX() + var9, var5.getY() + var10, var5.getZ() + var11);
               if (var0.isLoaded(var6)) {
                  BlockState var12 = var0.getBlockState(var6);
                  if (!var12.isAir()) {
                     if (var12.isCollisionShapeFullBlock(var0, var6)) {
                        var8[var10 + 4][var11 + 4][var9 + 4] = true;
                     } else if (Math.abs(var9) <= 2 && Math.abs(var10) <= 2 && Math.abs(var11) <= 2 || !isFullyEnclosed(var0, var6)) {
                        for (AABB var14 : var12.getCollisionShape(var0, var6).toAabbs()) {
                           appendBounds(
                              var4,
                              new AABB(
                                 var6.getX() + var14.minX,
                                 var6.getY() + var14.minY,
                                 var6.getZ() + var14.minZ,
                                 var6.getX() + var14.maxX,
                                 var6.getY() + var14.maxY,
                                 var6.getZ() + var14.maxZ
                              ),
                              var2
                           );
                        }
                     }
                  }
               }
            }
         }
      }

      appendMergedFullBlocks(var4, var8, var5, var2);
      AABB var15 = new AABB(var1, var1).inflate(5.0);

      for (Entity var18 : var0.getEntities(var3, var15, TerrainSampler::solidEntity)) {
         if (!(var3 instanceof RagdollEntity var20 && within(var20, var18.getBoundingBox()))) {
            appendBounds(var4, var18.getBoundingBox(), var2);
         }
      }

      float[] var17 = new float[var4.size()];

      for (int var19 = 0; var19 < var17.length; var19++) {
         var17[var19] = (Float)var4.get(var19);
      }

      return var17;
   }

   private static boolean within(RagdollEntity var0, AABB var1) {
      AABB var2 = new AABB(var1.minX + 0.3, var1.minY - 1.0, var1.minZ + 0.3, var1.maxX - 0.3, var1.maxY - 0.35, var1.maxZ - 0.3);

      for (int var3 = 0; var3 < var0.pose().boneCount(); var3++) {
         if (var2.contains(var0.pose().bonePos(var3))) {
            return true;
         }
      }

      return false;
   }

   public static boolean solidEntity(Entity var0) {
      if (var0 instanceof RagdollEntity || var0 instanceof Player || !var0.isAlive()) {
         return false;
      } else if (var0 instanceof ItemEntity || var0 instanceof Projectile || var0 instanceof ExperienceOrb || var0 instanceof HangingEntity) {
         return false;
      } else if (IvfFleet.isIvfVehicle(var0)) {
         return true;
      } else {
         AABB var1 = var0.getBoundingBox();
         return var0.canBeCollidedWith() || var1.getXsize() > 1.2 && var1.getYsize() > 0.8;
      }
   }

   private static void appendMergedFullBlocks(List<Float> var0, boolean[][][] var1, BlockPos var2, Vec3 var3) {
      byte var4 = 9;

      for (int var5 = 0; var5 < var4; var5++) {
         boolean[][] var6 = new boolean[var4][var4];

         for (int var7 = 0; var7 < var4; var7++) {
            for (int var8 = 0; var8 < var4; var8++) {
               if (var1[var5][var7][var8] && !var6[var7][var8]) {
                  int var9 = 1;

                  while (var8 + var9 < var4 && var1[var5][var7][var8 + var9] && !var6[var7][var8 + var9]) {
                     var9++;
                  }

                  int var10;
                  label72:
                  for (var10 = 1; var7 + var10 < var4; var10++) {
                     for (int var11 = var8; var11 < var8 + var9; var11++) {
                        if (!var1[var5][var7 + var10][var11] || var6[var7 + var10][var11]) {
                           break label72;
                        }
                     }
                  }

                  for (int var14 = var7; var14 < var7 + var10; var14++) {
                     for (int var12 = var8; var12 < var8 + var9; var12++) {
                        var6[var14][var12] = true;
                     }
                  }

                  int var15 = var2.getX() + var8 - 4;
                  int var16 = var2.getY() + var5 - 4;
                  int var13 = var2.getZ() + var7 - 4;
                  appendBounds(var0, new AABB(var15, var16, var13, var15 + var9, var16 + 1, var13 + var10), var3);
               }
            }
         }
      }
   }

   private static void appendBounds(List<Float> var0, AABB var1, Vec3 var2) {
      var0.add((float)(var1.minX - var2.x));
      var0.add((float)(var1.minY - var2.y));
      var0.add((float)(var1.minZ - var2.z));
      var0.add((float)(var1.maxX - var2.x));
      var0.add((float)(var1.maxY - var2.y));
      var0.add((float)(var1.maxZ - var2.z));
   }

   private static boolean isFullyEnclosed(Level var0, BlockPos var1) {
      MutableBlockPos var2 = new MutableBlockPos();

      for (Direction var6 : Direction.values()) {
         var2.setWithOffset(var1, var6);
         if (!var0.isLoaded(var2)) {
            return false;
         }

         if (!var0.getBlockState(var2).isCollisionShapeFullBlock(var0, var2)) {
            return false;
         }
      }

      return true;
   }
}
