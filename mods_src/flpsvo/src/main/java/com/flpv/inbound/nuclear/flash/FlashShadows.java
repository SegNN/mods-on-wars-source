package com.flpv.inbound.nuclear.flash;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.WorldNoise;
import com.flpv.inbound.nuclear.world.ThermalShadow;
import com.flpv.inbound.nuclear.world.WorkClock;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FlashShadows {
   static final int REACH = 12;
   static final int MAX_BODIES = 256;
   static final double PENUMBRA = 0.35;
   private static final Direction[] DIRECTIONS = Direction.values();
   private final Detonation d;
   private final WorldNoise noise;
   private final List<FlashShadows.Body> bodies;
   private int next;
   private int faces;
   private long nanos;
   private final Long2ObjectOpenHashMap<IntArrayList> pendingFaces = new Long2ObjectOpenHashMap();
   private final Long2ObjectOpenHashMap<LongArrayList> pendingMasks = new Long2ObjectOpenHashMap();
   private static final double[][] HUMAN = new double[][]{
      {-4.0, 0.0, -2.0, 0.0, 12.0, 2.0},
      {0.0, 0.0, -2.0, 4.0, 12.0, 2.0},
      {-4.0, 12.0, -2.0, 4.0, 24.0, 2.0},
      {-8.0, 12.0, -2.0, -4.0, 24.0, 2.0},
      {4.0, 12.0, -2.0, 8.0, 24.0, 2.0},
      {-4.0, 24.0, -4.0, 4.0, 32.0, 4.0}
   };

   private FlashShadows(ServerLevel var1, Detonation var2, List<FlashShadows.Body> var3) {
      this.d = var2;
      this.noise = new WorldNoise(var1.getSeed(), var2.scale());
      this.bodies = var3;
   }

   public Detonation detonation() {
      return this.d;
   }

   @Nullable
   public static FlashShadows of(ServerLevel var0, Detonation var1) {
      double var2 = reach(var1);
      if (var2 <= 0.0) {
         return null;
      } else {
         Vec3 var4 = var1.burst();
         List<Entity> var5 = var0.getEntitiesOfClass(
            Entity.class,
            AABB.ofSize(var4, var2 * 2.0, var2 * 2.0, var2 * 2.0),
            var3 -> (var3 instanceof LivingEntity || var3 instanceof Boat || var3 instanceof AbstractMinecart)
               && var3.isAlive()
               && !var3.isSpectator()
               && var3.getBbHeight() >= 0.3
               && var3.getBbWidth() >= 0.3
               && var3.distanceToSqr(var4) <= var2 * var2
         );
         if (var5.isEmpty()) {
            return null;
         } else {
            var5.sort(Comparator.comparingDouble(var1x -> var1x.distanceToSqr(var4)));
            ArrayList var6 = new ArrayList(Math.min(var5.size(), 256));

            for (Entity var8 : var5) {
               if (var6.size() >= 256) {
                  break;
               }

               float var9;
               if (var8 instanceof LivingEntity var10) {
                  var9 = var10.yBodyRot;
               } else {
                  var9 = var8.getYRot();
               }

               double var11 = var8.getBbWidth();
               double var13 = var8.getBbHeight();
               FlashShadows.Shape var15 = !(var8 instanceof Boat) && !(var8 instanceof AbstractMinecart)
                  ? (var13 >= 1.4 && var13 >= 2.5 * var11 ? FlashShadows.Shape.HUMAN : FlashShadows.Shape.BLOB)
                  : FlashShadows.Shape.BOX;
               var6.add(new FlashShadows.Body(var8.getX(), var8.getY(), var8.getZ(), var11, var13, var9, var15));
            }

            return new FlashShadows(var0, var1, var6);
         }
      }
   }

   static double reach(Detonation var0) {
      double var1 = 0.0;
      double var3 = Math.max(1.0, var0.ruinRadius());
      if (!FlashChar.possible(var0.fluence(var0.burst().add(1.0, 0.0, 0.0)), 1)) {
         return 0.0;
      } else {
         for (int var5 = 0; var5 < 40; var5++) {
            double var6 = (var1 + var3) / 2.0;
            if (FlashChar.possible(var0.fluence(var0.burst().add(var6, 0.0, 0.0)), 1)) {
               var1 = var6;
            } else {
               var3 = var6;
            }
         }

         return var1;
      }
   }

   static Vec3[] sources(Vec3 var0, Vec3 var1, double var2) {
      Vec3 var4 = var1.cross(Math.abs(var1.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
      Vec3 var5 = var1.cross(var4).normalize();
      Vec3[] var6 = new Vec3[3];

      for (int var7 = 0; var7 < 3; var7++) {
         double var8 = (Math.PI / 2) + var7 * 2 * Math.PI / 3.0;
         var6[var7] = var0.add(var4.scale(var2 * Math.cos(var8))).add(var5.scale(var2 * Math.sin(var8)));
      }

      return var6;
   }

   public boolean work(ServerLevel var1, WorkClock var2) {
      while (this.next < this.bodies.size() && var2.canStart()) {
         long var3 = var2.begin();

         try {
            this.cast(var1, this.bodies.get(this.next++));
         } finally {
            this.nanos = this.nanos + var2.end(var3);
         }
      }

      this.flush(var1);
      if (this.next < this.bodies.size()) {
         return false;
      } else {
         Inbound.LOG
            .info(
               "Nuclear detonation #{}: flash shadows — {} faces behind {} bodies, {} ms",
               new Object[]{this.d.id(), this.faces, this.bodies.size(), this.nanos / 1000000L}
            );
         return true;
      }
   }

   private void cast(ServerLevel var1, FlashShadows.Body var2) {
      Vec3 var3 = var2.centre();
      double var4 = this.d.fluence(var3);
      if (FlashChar.possible(var4, 1)
         && (ThermalShadow.visible(var1, this.d.burst(), var3) || ThermalShadow.visible(var1, this.d.burst(), var3.add(0.0, var2.height / 2.0, 0.0)))) {
         Vec3 var6 = var3.subtract(this.d.burst()).normalize();
         double var7 = 0.35 * this.d.fireballRadius();
         Vec3[] var9 = sources(this.d.burst(), var6, var7);
         LinkedHashSet<FlashShadows.FaceAt> var10 = new LinkedHashSet<>();

         for (int var11 = 0; var11 < 3; var11++) {
            for (int var12 = 0; var12 < 3; var12++) {
               for (int var13 = 0; var13 < 3; var13++) {
                  Vec3 var14 = new Vec3(
                     var2.x + (var11 - 1) * var2.width * 0.45, var2.y + var2.height * (0.05 + 0.45 * var12), var2.z + (var13 - 1) * var2.width * 0.45
                  );
                  FlashShadows.FaceAt var15 = march(var1, var14, var6);
                  if (var15 != null) {
                     for (int var16 = -1; var16 <= 1; var16++) {
                        for (int var17 = -1; var17 <= 1; var17++) {
                           var10.add(new FlashShadows.FaceAt(inPlane(var15.pos, var15.face, var16, var17), var15.face));
                        }
                     }
                  }
               }
            }
         }

         MutableBlockPos var30 = new MutableBlockPos();

         for (FlashShadows.FaceAt var32 : var10) {
            Direction var33 = var32.face;
            BlockPos var34 = var32.pos;
            LevelChunk var35 = var1.getChunkSource().getChunkNow(var34.getX() >> 4, var34.getZ() >> 4);
            if (var35 != null) {
               BlockState var36 = var35.getBlockState(var34);
               int var18 = FlashChar.material(var36);
               if (var18 != 0) {
                  var30.setWithOffset(var34, var33);
                  if (open(var1, var30) != null) {
                     int var19 = this.level(var1, var34, var33, var18);
                     if (var19 != 0) {
                        long[] var20 = mask(var2, var34, var33, this.d.burst(), var9, var7);
                        if (var20 != null) {
                           int var21 = FlashChar.mark(
                              FlashChar.key(var34.getX() & 15, var34.getY(), var34.getZ() & 15, var33), var19, FlashChar.hash(var36.getBlock())
                           );
                           long var22 = ChunkPos.asLong(var34.getX() >> 4, var34.getZ() >> 4);
                           ((IntArrayList)this.pendingFaces.computeIfAbsent(var22, var0 -> new IntArrayList())).add(var21);
                           LongArrayList var24 = (LongArrayList)this.pendingMasks.computeIfAbsent(var22, var0 -> new LongArrayList());

                           for (long var28 : var20) {
                              var24.add(var28);
                           }

                           this.faces++;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private int level(ServerLevel var1, BlockPos var2, Direction var3, int var4) {
      double var5 = FlashChar.incidence(this.d.burst(), var2.getX(), var2.getY(), var2.getZ(), var3);
      if (var5 <= 0.0) {
         return 0;
      } else {
         Vec3 var7 = FlashChar.front(var2.getX(), var2.getY(), var2.getZ(), var3);
         double var8 = this.d.fluence(var7) * var5;
         if (FlashChar.possible(var8, var4) && ThermalShadow.visible(var1, this.d.burst(), var7)) {
            double var10 = FlashChar.saturated(var8, var4) ? 0.0 : FlashChar.chance(this.noise, var2.getX(), var2.getY(), var2.getZ(), var3);
            return FlashChar.level(var8, var4, var10);
         } else {
            return 0;
         }
      }
   }

   @Nullable
   static long[] mask(FlashShadows.Body var0, BlockPos var1, Direction var2, Vec3 var3, Vec3[] var4, double var5) {
      long[] var7 = new long[8];
      boolean var8 = false;
      Vec3 var9 = var0.centre();
      double var10 = var0.radius();
      int[] var12 = axes(var2);
      double[] var13 = new double[3];

      for (int var14 = 0; var14 < 16; var14++) {
         for (int var15 = 0; var15 < 16; var15++) {
            cell(var1, var2, var12, var15, var14, var13);
            double var16 = var3.x - var13[0];
            double var18 = var3.y - var13[1];
            double var20 = var3.z - var13[2];
            double var22 = Math.sqrt(var16 * var16 + var18 * var18 + var20 * var20);
            double var24 = var9.x - var13[0];
            double var26 = var9.y - var13[1];
            double var28 = var9.z - var13[2];
            double var30 = (var24 * var16 + var26 * var18 + var28 * var20) / var22;
            if (!(var30 <= 0.0)) {
               double var32 = var24 * var24 + var26 * var26 + var28 * var28 - var30 * var30;
               double var34 = var10 + var5 * var30 / var22 + 0.1;
               if (!(var32 > var34 * var34)) {
                  int var36 = 0;

                  for (Vec3 var40 : var4) {
                     if (blocks(var0, var13, var40)) {
                        var36++;
                     }
                  }

                  if (var36 != 0) {
                     int var41 = 2 * (var14 * 16 + var15);
                     var7[var41 >> 6] = var7[var41 >> 6] | (long)var36 << (var41 & 63);
                     var8 = true;
                  }
               }
            }
         }
      }

      return var8 ? var7 : null;
   }

   public static int[] axes(Direction var0) {
      return switch (var0.getAxis()) {
         case X -> new int[]{2, 1};
         case Y -> new int[]{0, 2};
         case Z -> new int[]{0, 1};
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static void cell(BlockPos var0, Direction var1, int[] var2, int var3, int var4, double[] var5) {
      var5[0] = var0.getX();
      var5[1] = var0.getY();
      var5[2] = var0.getZ();
      int var6 = var1.getAxis().ordinal();
      var5[var6] += var1.getAxisDirection() == AxisDirection.POSITIVE ? 1.02 : -0.02;
      var5[var2[0]] = var5[var2[0]] + (var3 + 0.5) / 16.0;
      var5[var2[1]] = var5[var2[1]] + (var4 + 0.5) / 16.0;
   }

   static boolean blocks(FlashShadows.Body var0, double[] var1, Vec3 var2) {
      double var3 = Math.toRadians(var0.yaw);
      double var5 = -Math.sin(var3);
      double var7 = Math.cos(var3);
      double var9 = Math.cos(var3);
      double var11 = Math.sin(var3);
      double var13 = var1[0] - var0.x;
      double var15 = var1[1] - var0.y;
      double var17 = var1[2] - var0.z;
      double var19 = var2.x - var1[0];
      double var21 = var2.y - var1[1];
      double var23 = var2.z - var1[2];
      double var25 = var13 * var9 + var17 * var11;
      double var27 = var13 * var5 + var17 * var7;
      double var29 = var19 * var9 + var23 * var11;
      double var31 = var19 * var5 + var23 * var7;

      return switch (var0.shape) {
         case HUMAN -> human(var0.height, var25, var15, var27, var29, var21, var31);
         case BLOB -> ellipsoid(var0.width / 2.0, var0.height / 2.0, var25, var15 - var0.height / 2.0, var27, var29, var21, var31);
         case BOX -> box(-var0.width / 2.0, 0.0, -var0.width / 2.0, var0.width / 2.0, var0.height, var0.width / 2.0, var25, var15, var27, var29, var21, var31);
      };
   }

   private static boolean human(double var0, double var2, double var4, double var6, double var8, double var10, double var12) {
      double var14 = var0 / 32.0;

      for (double[] var19 : HUMAN) {
         if (box(
            var19[0] * var14, var19[1] * var14, var19[2] * var14, var19[3] * var14, var19[4] * var14, var19[5] * var14, var2, var4, var6, var8, var10, var12
         )) {
            return true;
         }
      }

      return false;
   }

   private static boolean box(
      double var0,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20,
      double var22
   ) {
      double var24 = 1.0E-6;
      double var26 = 1.0;
      double[] var28 = new double[]{var12, var14, var16};
      double[] var29 = new double[]{var18, var20, var22};
      double[] var30 = new double[]{var0, var2, var4};
      double[] var31 = new double[]{var6, var8, var10};

      for (int var32 = 0; var32 < 3; var32++) {
         if (Math.abs(var29[var32]) < 1.0E-12) {
            if (var28[var32] < var30[var32] || var28[var32] > var31[var32]) {
               return false;
            }
         } else {
            double var33 = (var30[var32] - var28[var32]) / var29[var32];
            double var35 = (var31[var32] - var28[var32]) / var29[var32];
            if (var33 > var35) {
               double var37 = var33;
               var33 = var35;
               var35 = var37;
            }

            var24 = Math.max(var24, var33);
            var26 = Math.min(var26, var35);
            if (var24 > var26) {
               return false;
            }
         }
      }

      return true;
   }

   private static boolean ellipsoid(double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14) {
      var4 /= var0;
      var8 /= var0;
      var10 /= var0;
      var14 /= var0;
      var6 /= var2;
      var12 /= var2;
      double var16 = var10 * var10 + var12 * var12 + var14 * var14;
      double var18 = 2.0 * (var4 * var10 + var6 * var12 + var8 * var14);
      double var20 = var4 * var4 + var6 * var6 + var8 * var8 - 1.0;
      double var22 = var18 * var18 - 4.0 * var16 * var20;
      if (var22 < 0.0) {
         return false;
      } else {
         double var24 = Math.sqrt(var22);
         double var26 = (-var18 - var24) / (2.0 * var16);
         double var28 = (-var18 + var24) / (2.0 * var16);
         return var28 > 1.0E-6 && var26 < 1.0;
      }
   }

   @Nullable
   private static FlashShadows.FaceAt march(ServerLevel var0, Vec3 var1, Vec3 var2) {
      int var3 = Mth.floor(var1.x);
      int var4 = Mth.floor(var1.y);
      int var5 = Mth.floor(var1.z);
      int var6 = var2.x > 0.0 ? 1 : -1;
      int var7 = var2.y > 0.0 ? 1 : -1;
      int var8 = var2.z > 0.0 ? 1 : -1;
      double var9 = Math.abs(1.0 / var2.x);
      double var11 = Math.abs(1.0 / var2.y);
      double var13 = Math.abs(1.0 / var2.z);
      double var15 = (var6 > 0 ? var3 + 1 - var1.x : var1.x - var3) * var9;
      double var17 = (var7 > 0 ? var4 + 1 - var1.y : var1.y - var4) * var11;
      double var19 = (var8 > 0 ? var5 + 1 - var1.z : var1.z - var5) * var13;
      MutableBlockPos var21 = new MutableBlockPos();
      Direction var22 = null;

      for (int var23 = 0; var23 < 36; var23++) {
         if (var22 != null) {
            if (var4 < var0.getMinBuildHeight() || var4 >= var0.getMaxBuildHeight()) {
               return null;
            }

            LevelChunk var24 = var0.getChunkSource().getChunkNow(var3 >> 4, var5 >> 4);
            if (var24 == null) {
               return null;
            }

            BlockState var25 = var24.getBlockState(var21.set(var3, var4, var5));
            if (full(var25)) {
               return new FlashShadows.FaceAt(var21.immutable(), var22);
            }
         }

         double var26;
         if (var15 <= var17 && var15 <= var19) {
            var26 = var15;
            var3 += var6;
            var15 += var9;
            var22 = var6 > 0 ? Direction.WEST : Direction.EAST;
         } else if (var17 <= var19) {
            var26 = var17;
            var4 += var7;
            var17 += var11;
            var22 = var7 > 0 ? Direction.DOWN : Direction.UP;
         } else {
            var26 = var19;
            var5 += var8;
            var19 += var13;
            var22 = var8 > 0 ? Direction.NORTH : Direction.SOUTH;
         }

         if (var26 > 12.0) {
            return null;
         }
      }

      return null;
   }

   private static boolean full(BlockState var0) {
      return !var0.isAir() && var0.getFluidState().isEmpty() && Block.isShapeFullBlock(var0.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
   }

   @Nullable
   private static BlockState open(ServerLevel var0, BlockPos var1) {
      if (var1.getY() >= var0.getMinBuildHeight() && var1.getY() < var0.getMaxBuildHeight()) {
         LevelChunk var2 = var0.getChunkSource().getChunkNow(var1.getX() >> 4, var1.getZ() >> 4);
         if (var2 == null) {
            return null;
         } else {
            BlockState var3 = var2.getBlockState(var1);
            return full(var3) ? null : var3;
         }
      } else {
         return Blocks.AIR.defaultBlockState();
      }
   }

   private static BlockPos inPlane(BlockPos var0, Direction var1, int var2, int var3) {
      int[] var4 = axes(var1);
      int[] var5 = new int[3];
      var5[var4[0]] = var2;
      var5[var4[1]] = var3;
      return var0.offset(var5[0], var5[1], var5[2]);
   }

   private void flush(ServerLevel var1) {
      ObjectIterator var2 = this.pendingFaces.long2ObjectEntrySet().iterator();

      while (var2.hasNext()) {
         Entry var3 = (Entry)var2.next();
         long var4 = var3.getLongKey();
         LevelChunk var6 = var1.getChunkSource().getChunkNow(ChunkPos.getX(var4), ChunkPos.getZ(var4));
         if (var6 != null) {
            FlashSync.shadows(var1, var6, this.d, ((IntArrayList)var3.getValue()).toIntArray(), ((LongArrayList)this.pendingMasks.get(var4)).toLongArray());
         }
      }

      this.pendingFaces.clear();
      this.pendingMasks.clear();
   }

   record Body(double x, double y, double z, double width, double height, float yaw, FlashShadows.Shape shape) {
      Vec3 centre() {
         return new Vec3(this.x, this.y + this.height / 2.0, this.z);
      }

      double radius() {
         return Math.sqrt(this.width * this.width / 2.0 + this.height * this.height / 4.0);
      }
   }

   record FaceAt(BlockPos pos, Direction face) {
   }

   static enum Shape {
      HUMAN,
      BLOB,
      BOX;
   }
}
