package com.flpv.inbound.warhead;

import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.world.BlockResponse;
import com.flpv.inbound.registry.ModDataMaps;
import com.flpv.inbound.util.Terrain;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

final class SlabBreach {
   static final double STEP = 0.1;
   static final float BLAST_PROOF = 1200.0F;
   private static final float ROCK_HARDNESS = 2.0F;

   private SlabBreach() {
   }

   static SlabBreach.Cell cell(ServerLevel var0, BlockPos var1, BlockState var2, Explosion var3, ExplosionDamageCalculator var4) {
      if (!var2.isAir() && !(var2.getBlock() instanceof LiquidBlock) && !var2.getCollisionShape(var0, var1).isEmpty()) {
         return !(var2.getExplosionResistance(var0, var1, var3) >= 1200.0F)
               && BlockResponse.of(var2).kind() != BlockResponse.Kind.NONE
               && ModDataMaps.Penetrability.of(var2).breaching() != null
               && var4.shouldBlockExplode(var3, var0, var1, var2, 1.0F)
            ? SlabBreach.Cell.SOLID
            : SlabBreach.Cell.STOP;
      } else {
         return SlabBreach.Cell.VOID;
      }
   }

   static BreachModel.Material material(BlockState var0) {
      ModDataMaps.Penetrability var1 = ModDataMaps.Penetrability.find(var0);
      BreachModel.Material var2 = var1 != null ? var1.breaching() : null;
      if (var2 != null) {
         return var2;
      } else if (var0.is(BlockTags.MINEABLE_WITH_AXE)) {
         return BreachModel.Material.POOR;
      } else if (!var0.is(BlockTags.MINEABLE_WITH_SHOVEL) && !var0.is(BlockTags.MINEABLE_WITH_HOE)) {
         return var0.is(BlockTags.MINEABLE_WITH_PICKAXE) && var0.getBlock().defaultDestroyTime() <= 2.0F ? BreachModel.Material.ROCK : BreachModel.Material.REINFORCED;
      } else {
         return BreachModel.Material.EARTH;
      }
   }

   @Nullable
   static SlabBreach.Origin locate(
      ServerLevel var0, Vec3 var1, double var2, SlabBreach.Placement var4, @Nullable Vec3 var5, Explosion var6, ExplosionDamageCalculator var7
   ) {
      if (var4 != SlabBreach.Placement.NONE && var2 > 0.0) {
         double var8 = var4 == SlabBreach.Placement.BURIED ? 1.0 : 1.8;
         double[] var10 = new double[BreachModel.Material.values().length];

         for (BreachModel.Material var14 : BreachModel.Material.values()) {
            var10[var14.ordinal()] = var14.radius(var2, var8);
         }

         double var35 = BreachModel.chargeRadius(var2);
         BlockPos var36 = BlockPos.containing(var1);
         if (!Terrain.ready(var0, var36)) {
            return null;
         } else if (var4 == SlabBreach.Placement.BURIED) {
            return new SlabBreach.Origin(var1, (Vec3)null, var35 + 1.0, var10);
         } else {
            SlabBreach.Cell var37 = cell(var0, var36, var0.getBlockState(var36), var6, var7);
            if (var37 == SlabBreach.Cell.STOP) {
               return null;
            } else {
               double var15 = 0.0;
               double var17 = 0.0;
               double var19 = 0.0;
               double var21 = Double.MAX_VALUE;
               Direction var23 = var5 != null && var37 == SlabBreach.Cell.SOLID ? exitFace(var36, var1, var5.scale(-1.0)) : null;
               Direction var24 = null;
               double var25 = 0.0;

               for (Direction var30 : Direction.values()) {
                  BlockPos var31 = var36.relative(var30);
                  if (!Terrain.ready(var0, var31)) {
                     return null;
                  }

                  SlabBreach.Cell var32 = cell(var0, var31, var0.getBlockState(var31), var6, var7);
                  if (var37 == SlabBreach.Cell.SOLID ? var32 == SlabBreach.Cell.VOID : var32 == SlabBreach.Cell.SOLID) {
                     var15 += var30.getStepX();
                     var17 += var30.getStepY();
                     var19 += var30.getStepZ();
                  }

                  if (var37 == SlabBreach.Cell.VOID && var32 == SlabBreach.Cell.SOLID) {
                     var21 = Math.min(var21, faceDistance(var36, var1, var30));
                  }

                  if (var37 == SlabBreach.Cell.SOLID && var32 == SlabBreach.Cell.VOID && var5 != null) {
                     double var33 = var30 == var23
                        ? Double.MAX_VALUE
                        : -(var30.getStepX() * var5.x + var30.getStepY() * var5.y + var30.getStepZ() * var5.z);
                     if (var24 == null || var33 > var25) {
                        var24 = var30;
                        var25 = var33;
                     }
                  }
               }

               if (var24 != null) {
                  Vec3 var39 = new Vec3(var24.getStepX(), var24.getStepY(), var24.getStepZ());
                  return new SlabBreach.Origin(face(var0, var36, var1, var39), var39, var35 + 0.1, var10);
               } else {
                  Vec3 var38 = new Vec3(var15, var17, var19);
                  if (var37 == SlabBreach.Cell.VOID) {
                     return var21 > var35 + 1.0E-9
                        ? null
                        : new SlabBreach.Origin(var1, var38.lengthSqr() < 1.0E-9 ? null : var38.scale(-1.0).normalize(), var35 + 0.1, var10);
                  } else if (var38.lengthSqr() < 1.0E-9) {
                     return new SlabBreach.Origin(var1, (Vec3)null, var35 + 0.1, var10);
                  } else {
                     Vec3 var40 = var38.normalize();
                     return new SlabBreach.Origin(face(var0, var36, var1, var40), var40, var35 + 0.1, var10);
                  }
               }
            }
         }
      } else {
         return null;
      }
   }

   private static Vec3 face(ServerLevel var0, BlockPos var1, Vec3 var2, Vec3 var3) {
      Vec3 var4 = exit(var1, var2, var3);
      VoxelShape var5 = var0.getBlockState(var1).getCollisionShape(var0, var1);
      if (var5.isEmpty()) {
         return var4;
      } else if (Math.abs(var3.x) > 0.999) {
         return new Vec3(var1.getX() + (var3.x > 0.0 ? var5.max(Axis.X) : var5.min(Axis.X)), var4.y, var4.z);
      } else if (Math.abs(var3.y) > 0.999) {
         return new Vec3(var4.x, var1.getY() + (var3.y > 0.0 ? var5.max(Axis.Y) : var5.min(Axis.Y)), var4.z);
      } else {
         return Math.abs(var3.z) > 0.999
            ? new Vec3(var4.x, var4.y, var1.getZ() + (var3.z > 0.0 ? var5.max(Axis.Z) : var5.min(Axis.Z)))
            : var4;
      }
   }

   private static double faceDistance(BlockPos var0, Vec3 var1, Direction var2) {
      return switch (var2) {
         case DOWN -> var1.y - var0.getY();
         case UP -> var0.getY() + 1 - var1.y;
         case NORTH -> var1.z - var0.getZ();
         case SOUTH -> var0.getZ() + 1 - var1.z;
         case WEST -> var1.x - var0.getX();
         case EAST -> var0.getX() + 1 - var1.x;
         default -> throw new IncompatibleClassChangeError();
      };
   }

   static boolean covered(ServerLevel var0, BlockPos var1) {
      int var2 = Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, var1.getX(), var1.getZ());
      MutableBlockPos var3 = new MutableBlockPos(var1.getX(), var1.getY(), var1.getZ());

      for (int var4 = var1.getY() + 1; var4 < var2; var4++) {
         BlockState var5 = var0.getBlockState(var3.setY(var4));
         if (!var5.is(BlockTags.LEAVES) && !var5.getCollisionShape(var0, var3).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   static Vec3 exit(BlockPos var0, Vec3 var1, Vec3 var2) {
      double var3 = Double.MAX_VALUE;
      var3 = Math.min(var3, axisExit(var1.x, var2.x, var0.getX()));
      var3 = Math.min(var3, axisExit(var1.y, var2.y, var0.getY()));
      var3 = Math.min(var3, axisExit(var1.z, var2.z, var0.getZ()));
      return var3 == Double.MAX_VALUE ? var1 : var1.add(var2.scale(var3));
   }

   @Nullable
   static Direction exitFace(BlockPos var0, Vec3 var1, Vec3 var2) {
      double var3 = axisExit(var1.x, var2.x, var0.getX());
      double var5 = axisExit(var1.y, var2.y, var0.getY());
      double var7 = axisExit(var1.z, var2.z, var0.getZ());
      double var9 = Math.min(var3, Math.min(var5, var7));
      if (var9 == Double.MAX_VALUE) {
         return null;
      } else if (var9 == var3) {
         return var2.x > 0.0 ? Direction.EAST : Direction.WEST;
      } else if (var9 == var5) {
         return var2.y > 0.0 ? Direction.UP : Direction.DOWN;
      } else {
         return var2.z > 0.0 ? Direction.SOUTH : Direction.NORTH;
      }
   }

   private static double axisExit(double var0, double var2, int var4) {
      if (var2 > 1.0E-9) {
         return (var4 + 1 - var0) / var2;
      } else {
         return var2 < -1.0E-9 ? (var4 - var0) / var2 : Double.MAX_VALUE;
      }
   }

   static double march(
      ServerLevel var0,
      SlabBreach.Origin var1,
      double var2,
      double var4,
      double var6,
      Explosion var8,
      ExplosionDamageCalculator var9,
      LongArrayList var10,
      boolean[] var11
   ) {
      return march(var0, var1, var2, var4, var6, var8, var9, var10, var11, (double[])null);
   }

   static double march(
      ServerLevel var0,
      SlabBreach.Origin var1,
      double var2,
      double var4,
      double var6,
      Explosion var8,
      ExplosionDamageCalculator var9,
      LongArrayList var10,
      boolean[] var11,
      @Nullable double[] var12
   ) {
      var10.clear();
      if (var12 != null) {
         var12[0] = var12[1] = 0.0;
      }

      double var13 = 0.0;
      double var15 = 0.0;
      Vec3 var17 = new Vec3(var2, var4, var6).normalize();
      BlockPos var18 = BlockPos.containing(var1.at());
      Vec3 var19 = var1.at().subtract(Vec3.atLowerCornerOf(var18));
      double var20 = var1.reach();

      while (var15 <= var20) {
         Vec3 var22 = var19.add(var17.scale(var15));
         BlockPos var23 = BlockPos.containing(var22.add(var17.scale(1.0E-7)));
         BlockPos var24 = var18.offset(var23);
         if (!var0.isInWorldBounds(var24) || !Terrain.ready(var0, var24)) {
            return -1.0;
         }

         double var25 = Math.min(
            axisExit(var22.x, var17.x, var23.getX()),
            Math.min(axisExit(var22.y, var17.y, var23.getY()), axisExit(var22.z, var17.z, var23.getZ()))
         );
         if (var25 <= 1.0E-7) {
            var15 += 1.0E-7;
         } else {
            BlockState var27 = var0.getBlockState(var24);
            SlabBreach.Cell var28 = cell(var0, var24, var27, var8, var9);
            if (var28 == SlabBreach.Cell.STOP) {
               return -1.0;
            }

            double var29 = var28 == SlabBreach.Cell.SOLID ? MaterialPath.inside(var27.getCollisionShape(var0, var24), var23, var22, var17, var25) : 0.0;
            if (var29 > 1.0E-9) {
               var10.add(var24.asLong());
               double var31 = var1.radius()[material(var27).ordinal()];
               if (!(var31 > 0.0)) {
                  return -1.0;
               }

               var13 += var29 * ModDataMaps.Penetrability.of(var27).thickness() / var31;
               if (var12 != null) {
                  var12[0] = var13;
                  var12[1] += var29;
               }

               if (var13 > 1.000000001) {
                  return -1.0;
               }
            } else {
               if (!var10.isEmpty()) {
                  if (!covered(var0, var24)) {
                     return -1.0;
                  }

                  var11[0] = var27.getBlock() instanceof LiquidBlock;
                  return var15;
               }

               if (var15 + var25 > var1.tolerance()) {
                  return -1.0;
               }
            }

            var15 += var25;
         }
      }

      return -1.0;
   }

   static Optional<S2C.Blast.Support> support(ServerLevel var0, Vec3 var1, double var2, @Nullable Vec3 var4, Explosion var5, ExplosionDamageCalculator var6) {
      SlabBreach.Origin var7 = locate(var0, var1, var2, SlabBreach.Placement.SURFACE, var4, var5, var6);
      if (var7 == null) {
         return Optional.empty();
      } else {
         Vec3 var8 = var7.open() != null ? var7.open().scale(-1.0) : (var4 != null && var4.lengthSqr() > 1.0E-9 ? var4.normalize() : S2C.Blast.DOWN);
         LongArrayList var9 = new LongArrayList();
         double[] var10 = new double[2];
         double var11 = march(var0, var7, var8.x, var8.y, var8.z, var5, var6, var9, new boolean[1], var10);
         boolean var13 = !var9.isEmpty() && material(var0.getBlockState(BlockPos.of(var9.getLong(0)))) == BreachModel.Material.EARTH;
         float var14 = (float)var1.subtract(var7.at()).dot(var8);
         return !(var11 < 0.0) && !(var10[0] <= 0.0)
            ? Optional.of(new S2C.Blast.Support(var13, (float)var10[1], (float)(var10[1] / var10[0]), var8, var14))
            : Optional.of(new S2C.Blast.Support(var13, 0.0F, 0.0F, var8, var14));
      }
   }

   static enum Cell {
      VOID,
      STOP,
      SOLID;
   }

   record Origin(Vec3 at, @Nullable Vec3 open, double tolerance, double[] radius) {
      double reach() {
         double var1 = 0.0;

         for (double var6 : this.radius) {
            var1 = Math.max(var1, var6);
         }

         return var1 + this.tolerance + 1.0;
      }

      boolean inward(double var1, double var3, double var5) {
         return this.open == null || var1 * this.open.x + var3 * this.open.y + var5 * this.open.z < 0.0;
      }
   }

   static enum Placement {
      NONE,
      SURFACE,
      BURIED;
   }
}
