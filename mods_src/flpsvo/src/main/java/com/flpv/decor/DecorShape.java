package com.flpv.decor;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class DecorShape extends ArrayVoxelShape {
   private final List<DecorPiece> pieces;

   private DecorShape(DiscreteVoxelShape var1, double[] var2, double[] var3, double[] var4, List<DecorPiece> var5) {
      super(var1, var2, var3, var4);
      this.pieces = var5;
   }

   static VoxelShape of(List<AABB> var0, List<DecorPiece> var1) {
      if (var0.isEmpty()) {
         return Shapes.empty();
      } else {
         int var2 = var0.size();
         double[] var3 = new double[var2 * 2];
         double[] var4 = new double[var2 * 2];
         double[] var5 = new double[var2 * 2];

         for (int var6 = 0; var6 < var2; var6++) {
            AABB var7 = (AABB)var0.get(var6);
            var3[var6 * 2] = var7.minX;
            var3[var6 * 2 + 1] = var7.maxX;
            var4[var6 * 2] = var7.minY;
            var4[var6 * 2 + 1] = var7.maxY;
            var5[var6 * 2] = var7.minZ;
            var5[var6 * 2 + 1] = var7.maxZ;
         }

         var3 = Arrays.stream(var3).sorted().distinct().toArray();
         var4 = Arrays.stream(var4).sorted().distinct().toArray();
         var5 = Arrays.stream(var5).sorted().distinct().toArray();
         BitSetDiscreteVoxelShape var18 = new BitSetDiscreteVoxelShape(var3.length - 1, var4.length - 1, var5.length - 1);

         for (AABB var8 : var0) {
            int var9 = Arrays.binarySearch(var3, var8.maxX);
            int var10 = Arrays.binarySearch(var4, var8.maxY);
            int var11 = Arrays.binarySearch(var5, var8.maxZ);

            for (int var12 = Arrays.binarySearch(var3, var8.minX); var12 < var9; var12++) {
               for (int var13 = Arrays.binarySearch(var4, var8.minY); var13 < var10; var13++) {
                  for (int var14 = Arrays.binarySearch(var5, var8.minZ); var14 < var11; var14++) {
                     var18.fill(var12, var13, var14);
                  }
               }
            }
         }

         return new DecorShape(var18, var3, var4, var5, var1);
      }
   }

   public BlockHitResult clip(Vec3 var1, Vec3 var2, BlockPos var3) {
      DecorPiece.Hit var4 = nearest(this.pieces, var3, var1, var2);
      return var4 == null ? null : new BlockHitResult(var4.at(), var4.face(), var3, false);
   }

   static DecorPiece.Hit nearest(List<DecorPiece> var0, BlockPos var1, Vec3 var2, Vec3 var3) {
      DecorPiece.Hit var4 = null;

      for (int var5 = 0; var5 < var0.size(); var5++) {
         DecorPiece.Hit var6 = ((DecorPiece)var0.get(var5)).clip(var1, var2, var3);
         if (var6 != null && (var4 == null || var6.distance() < var4.distance())) {
            var4 = var6;
         }
      }

      return var4;
   }
}
