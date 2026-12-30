package com.flpv.inbound.nuclear.radiation;

import com.flpv.inbound.nuclear.model.PromptRadiationModel;
import com.flpv.inbound.util.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Shielding {
   private static final double PROMPT_RANGE = 64.0;
   private static final double SKY_SHARE = 0.3;
   private static final double SKY_RANGE = 32.0;
   private static final int AZIMUTHS = 8;
   private static final double[] RINGS = new double[]{1.0, 2.0, 4.0, 8.0, 16.0};
   private static final double[] EDGES = new double[]{0.0, 1.5, 3.0, 6.0, 12.0};
   private static final double BODY_M = 1.0;
   private static final double AIR_RANGE_M = 100.0;
   private static final double MASS_LIMIT = 9600.0;

   private Shielding() {
   }

   public static double prompt(Level var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = var2.subtract(var1);
      double var4 = var3.length();
      Vec3 var6 = var4 > 64.0 ? var1.add(var3.scale(64.0 / var4)) : var2;
      double var7 = PromptRadiationModel.transmission(mass(var0, var1, var6), 320.0);
      double var9 = Math.hypot(var3.x, var3.z);
      Vec3 var11 = var9 < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(var3.x / var9, 1.0, var3.z / var9).normalize();
      double var12 = 0.5
         * (
            PromptRadiationModel.transmission(mass(var0, var1, var1.add(0.0, 32.0, 0.0)), 320.0)
               + PromptRadiationModel.transmission(mass(var0, var1, var1.add(var11.scale(32.0))), 320.0)
         );
      return 0.7 * var7 + 0.3 * var12;
   }

   public static double fallout(Level var0, Vec3 var1) {
      double var2 = Math.log1p(Mth.square(100.0));
      double var4 = 0.0;

      for (int var6 = 0; var6 < RINGS.length; var6++) {
         double var7 = Math.log1p(Mth.square(EDGES[var6] / 1.0));
         double var9 = var6 + 1 < EDGES.length ? Math.log1p(Mth.square(EDGES[var6 + 1] / 1.0)) : var2;
         double var11 = Math.max(0.0, var9 - var7) / var2 / 8.0;

         for (int var13 = 0; var13 < 8; var13++) {
            double var14 = (var13 + 0.5 * (var6 & 1)) * Math.PI * 2.0 / 8.0;
            int var16 = Mth.floor(var1.x + Math.cos(var14) * RINGS[var6]);
            int var17 = Mth.floor(var1.z + Math.sin(var14) * RINGS[var6]);
            double var18 = 1.0;
            if (Terrain.ready(var0, var16 >> 4, var17 >> 4)) {
               double var20 = Terrain.height(var0, Types.MOTION_BLOCKING, var16, var17);
               Vec3 var22 = new Vec3(var1.x + Math.cos(var14) * RINGS[var6], var20 + 0.05, var1.z + Math.sin(var14) * RINGS[var6]);
               var18 = PromptRadiationModel.transmission(mass(var0, var1, var22), 130.0);
            }

            var4 += var11 * var18;
         }
      }

      return var4;
   }

   public static double mass(Level var0, Vec3 var1, Vec3 var2) {
      double var3 = var2.x - var1.x;
      double var5 = var2.y - var1.y;
      double var7 = var2.z - var1.z;
      double var9 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7);
      if (var9 < 1.0E-9) {
         return 0.0;
      } else {
         int var11 = Mth.floor(var1.x);
         int var12 = Mth.floor(var1.y);
         int var13 = Mth.floor(var1.z);
         int var14 = var3 > 0.0 ? 1 : -1;
         int var15 = var5 > 0.0 ? 1 : -1;
         int var16 = var7 > 0.0 ? 1 : -1;
         double var17 = var3 == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / var3);
         double var19 = var5 == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / var5);
         double var21 = var7 == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / var7);
         double var23 = var3 == 0.0 ? Double.POSITIVE_INFINITY : (var3 > 0.0 ? var11 + 1 - var1.x : var1.x - var11) * var17;
         double var25 = var5 == 0.0 ? Double.POSITIVE_INFINITY : (var5 > 0.0 ? var12 + 1 - var1.y : var1.y - var12) * var19;
         double var27 = var7 == 0.0 ? Double.POSITIVE_INFINITY : (var7 > 0.0 ? var13 + 1 - var1.z : var1.z - var13) * var21;
         MutableBlockPos var29 = new MutableBlockPos();
         int var30 = Integer.MIN_VALUE;
         int var31 = Integer.MIN_VALUE;
         double var32 = 0.0;
         double var34 = 0.0;

         while (var32 < 1.0 && var34 < 9600.0) {
            double var36 = Math.min(1.0, Math.min(var23, Math.min(var25, var27)));
            if (var11 >> 4 != var30 || var13 >> 4 != var31) {
               var30 = var11 >> 4;
               var31 = var13 >> 4;
               if (!Terrain.ready(var0, var30, var31)) {
                  break;
               }
            }

            if (var12 >= var0.getMinBuildHeight() && var12 < var0.getMaxBuildHeight()) {
               var34 += density(var0, var29.set(var11, var12, var13)) * (var36 - var32) * var9;
            }

            var32 = var36;
            if (var23 <= var25 && var23 <= var27) {
               var11 += var14;
               var23 += var17;
            } else if (var25 <= var27) {
               var12 += var15;
               var25 += var19;
            } else {
               var13 += var16;
               var27 += var21;
            }
         }

         return var34;
      }
   }

   static double density(Level var0, BlockPos var1) {
      return density(var0, var1, var0.getBlockState(var1));
   }

   public static double density(LevelReader var0, BlockPos var1, BlockState var2) {
      if (var2.isAir()) {
         return 0.0;
      } else {
         FluidState var3 = var2.getFluidState();
         double var4 = var3.isEmpty() ? 0.0 : (var3.is(FluidTags.LAVA) ? 2600.0 : 1000.0);
         VoxelShape var6 = var2.getCollisionShape(var0, var1);
         if (var6.isEmpty()) {
            return var4;
         } else {
            double var7 = var2.isCollisionShapeFullBlock(var0, var1) ? 1.0 : volume(var6);
            return material(var0, var1, var2) * var7 + var4 * (1.0 - var7);
         }
      }
   }

   public static boolean window(LevelReader var0, BlockPos var1, BlockState var2) {
      return !var2.is(BlockTags.LEAVES)
         && !var2.is(BlockTags.ICE)
         && !var2.is(BlockTags.SNOW)
         && var2.getSoundType(var0, var1, (Entity)null) == SoundType.GLASS;
   }

   public static double material(LevelReader var0, BlockPos var1, BlockState var2) {
      if (var2.is(BlockTags.LEAVES)) {
         return 50.0;
      } else if (var2.is(BlockTags.ICE)) {
         return 900.0;
      } else if (var2.is(BlockTags.SNOW)) {
         return 300.0;
      } else if (window(var0, var1, var2)) {
         return 25.0;
      } else {
         SoundType var3 = var2.getSoundType(var0, var1, (Entity)null);
         if (var3 == SoundType.WOOL) {
            return 150.0;
         } else if (var3 == SoundType.WOOD
            || var3 == SoundType.NETHER_WOOD
            || var3 == SoundType.CHERRY_WOOD
            || var3 == SoundType.BAMBOO_WOOD
            || var3 == SoundType.STEM
            || var3 == SoundType.BAMBOO) {
            return 600.0;
         } else if (var3 != SoundType.GRAVEL
            && var3 != SoundType.SAND
            && var3 != SoundType.GRASS
            && var3 != SoundType.ROOTED_DIRT
            && var3 != SoundType.MUD
            && var3 != SoundType.SOUL_SAND
            && var3 != SoundType.SOUL_SOIL
            && var3 != SoundType.MOSS) {
            return var3 != SoundType.METAL
                  && var3 != SoundType.ANVIL
                  && var3 != SoundType.NETHERITE_BLOCK
                  && var3 != SoundType.COPPER
                  && var3 != SoundType.CHAIN
                  && var3 != SoundType.LANTERN
                  && var3 != SoundType.METAL
               ? 2300.0
               : 7800.0;
         } else {
            return 1600.0;
         }
      }
   }

   private static double volume(VoxelShape var0) {
      double var1 = 0.0;

      for (AABB var4 : var0.toAabbs()) {
         var1 += Math.max(0.0, Math.min(var4.maxX, 1.0) - Math.max(var4.minX, 0.0))
            * Math.max(0.0, Math.min(var4.maxY, 1.0) - Math.max(var4.minY, 0.0))
            * Math.max(0.0, Math.min(var4.maxZ, 1.0) - Math.max(var4.minZ, 0.0));
      }

      return Math.min(1.0, var1);
   }
}
