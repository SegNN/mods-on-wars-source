package com.flpv.supplier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FLPVSupplySpawner {
   private static final double HALF = 0.65;
   private static final double HEIGHT = 1.1;
   private static final String[] BUILT_WORDS = new String[]{
      "brick",
      "plank",
      "concrete",
      "polished",
      "smooth",
      "cut_",
      "glass",
      "wool",
      "bars",
      "trapdoor",
      "door",
      "stairs",
      "slab",
      "wall",
      "fence",
      "iron_block",
      "copper",
      "lantern",
      "chiseled",
      "terracotta",
      "purpur",
      "quartz",
      "prismarine",
      "nether_brick",
      "sandbag",
      "barrier",
      "metal",
      "steel",
      "panel",
      "tile",
      "roof",
      "shingle",
      "hay_block",
      "bookshelf",
      "crafting",
      "furnace"
   };
   private static final String[] NATURAL_WORDS = new String[]{
      "grass",
      "dirt",
      "podzol",
      "mycelium",
      "gravel",
      "sand",
      "clay",
      "snow",
      "ice",
      "water",
      "lava",
      "leaves",
      "log",
      "wood",
      "ore",
      "bedrock",
      "netherrack",
      "tuff",
      "calcite",
      "mud",
      "moss",
      "vine",
      "flower",
      "fern",
      "bush",
      "stone",
      "deepslate",
      "granite",
      "diorite",
      "andesite",
      "basalt",
      "dripstone",
      "coral",
      "kelp",
      "sea",
      "cactus",
      "bamboo",
      "sponge",
      "magma",
      "obsidian"
   };
   private static final TicketType<ChunkPos> SEARCH = TicketType.create("flpv_supply_search", Comparator.comparingLong(ChunkPos::toLong), 600);
   private static ChunkPos waiting;
   private static double[] waitingArea;
   private static long waitingSince;

   private FLPVSupplySpawner() {
   }

   public static boolean isBuilt(BlockState var0) {
      ResourceLocation var1 = BuiltInRegistries.BLOCK.getKey(var0.getBlock());
      if (!var1.getNamespace().equals("minecraft")) {
         return true;
      } else {
         String var2 = var1.getPath().toLowerCase(Locale.ROOT);

         for (String var6 : BUILT_WORDS) {
            if (var2.contains(var6)) {
               return !var2.contains("log") && !var2.contains("leaves");
            }
         }

         for (String var10 : NATURAL_WORDS) {
            if (var2.contains(var10)) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean boxFree(ServerLevel var0, double var1, double var3, double var5) {
      AABB var7 = new AABB(var1 - 0.65, var3 + 0.01, var5 - 0.65, var1 + 0.65, var3 + 1.1, var5 + 0.65);
      return var0.noCollision(var7) && var0.getFluidState(BlockPos.containing(var1, var3 + 0.2, var5)).isEmpty();
   }

   private static BlockState stateAt(ServerLevel var0, BlockPos var1) {
      return var0.isLoaded(var1) ? var0.getBlockState(var1) : Blocks.AIR.defaultBlockState();
   }

   private static boolean sturdyFloor(ServerLevel var0, int var1, int var2, int var3) {
      BlockPos var4 = new BlockPos(var1, var2 - 1, var3);
      BlockState var5 = stateAt(var0, var4);
      return !var5.isAir() && var5.isFaceSturdy(var0, var4, Direction.UP) && var5.getFluidState().isEmpty();
   }

   private static boolean enclosed(ServerLevel var0, int var1, int var2, int var3) {
      boolean var4 = false;

      for (int var5 = 2; var5 <= 10 && !var4; var5++) {
         BlockPos var6 = new BlockPos(var1, var2 + var5, var3);
         if (!stateAt(var0, var6).getCollisionShape(var0, var6).isEmpty()) {
            var4 = true;
         }
      }

      if (!var4) {
         return false;
      } else {
         int var10 = 0;

         for (Direction var7 : Plane.HORIZONTAL) {
            for (int var8 = 1; var8 <= 6; var8++) {
               BlockPos var9 = new BlockPos(var1 + var7.getStepX() * var8, var2 + 1, var3 + var7.getStepZ() * var8);
               if (!stateAt(var0, var9).getCollisionShape(var0, var9).isEmpty()) {
                  var10++;
                  break;
               }
            }
         }

         return var10 >= 3;
      }
   }

   public static FLPVSupplySpawner.Site tryChunk(ServerLevel var0, double[] var1, RandomSource var2, boolean var3) {
      int[] var4 = pickChunk(var1, var2);
      if (var4 == null) {
         return null;
      } else {
         var0.getChunk(var4[0], var4[1]);
         return searchChunk(var0, var4[0], var4[1], var1, var2, var3);
      }
   }

   private static int[] pickChunk(double[] var0, RandomSource var1) {
      double var2 = var0[0] + 8.0;
      double var4 = var0[2] - 8.0;
      double var6 = var0[1] + 8.0;
      double var8 = var0[3] - 8.0;
      return !(var4 <= var2) && !(var8 <= var6)
         ? new int[]{(int)Math.floor(var2 + var1.nextDouble() * (var4 - var2)) >> 4, (int)Math.floor(var6 + var1.nextDouble() * (var8 - var6)) >> 4}
         : null;
   }

   public static synchronized FLPVSupplySpawner.Site tryLoadedChunk(ServerLevel var0, double[] var1, RandomSource var2, boolean var3) {
      if (waiting != null) {
         if (var0.hasChunk(waiting.x, waiting.z)) {
            ChunkPos var6 = waiting;
            double[] var5 = waitingArea;
            waiting = null;
            return searchChunk(var0, var6.x, var6.z, var5, var2, var3);
         }

         if (System.currentTimeMillis() - waitingSince < 15000L) {
            return null;
         }

         waiting = null;
      }

      int[] var4 = pickChunk(var1, var2);
      if (var4 == null) {
         return null;
      } else if (var0.hasChunk(var4[0], var4[1])) {
         return searchChunk(var0, var4[0], var4[1], var1, var2, var3);
      } else {
         waiting = new ChunkPos(var4[0], var4[1]);
         waitingArea = (double[])var1.clone();
         waitingSince = System.currentTimeMillis();
         var0.getChunkSource().addRegionTicket(SEARCH, waiting, 0, waiting);
         return null;
      }
   }

   private static FLPVSupplySpawner.Site searchChunk(ServerLevel var0, int var1, int var2, double[] var3, RandomSource var4, boolean var5) {
      ArrayList var6 = new ArrayList();
      ArrayList var7 = new ArrayList();
      ArrayList var8 = new ArrayList();
      int var9 = var0.getMinBuildHeight();
      int var10 = var0.getMaxBuildHeight();

      for (int var11 = 0; var11 < 90; var11++) {
         int var12 = (var1 << 4) + var4.nextInt(16);
         int var13 = (var2 << 4) + var4.nextInt(16);
         if (!(var12 < var3[0] + 4.0) && !(var12 > var3[2] - 4.0) && !(var13 < var3[1] + 4.0) && !(var13 > var3[3] - 4.0)) {
            int var14 = var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var12, var13) - 1;
            if (var14 > var9 + 1 && var14 < var10 - 4) {
               BlockPos var15 = new BlockPos(var12, var14, var13);
               BlockState var16 = var0.getBlockState(var15);
               boolean var17 = isBuilt(var16);
               if (var17 && sturdyFloor(var0, var12, var14 + 1, var13) && boxFree(var0, var12 + 0.5, var14 + 1, var13 + 0.5) && var0.canSeeSky(var15.above())) {
                  var6.add(new FLPVSupplySpawner.Site(var12 + 0.5, var14 + 1, var13 + 0.5, false));
               }

               if (var17) {
                  for (int var18 = var14 - 2; var18 > Math.max(var9 + 2, var14 - 28); var18--) {
                     if (sturdyFloor(var0, var12, var18, var13) && boxFree(var0, var12 + 0.5, var18, var13 + 0.5) && enclosed(var0, var12, var18, var13)) {
                        var7.add(new FLPVSupplySpawner.Site(var12 + 0.5, var18, var13 + 0.5, true));
                        break;
                     }
                  }
               } else if (var5
                  && !var16.isAir()
                  && sturdyFloor(var0, var12, var14 + 1, var13)
                  && boxFree(var0, var12 + 0.5, var14 + 1, var13 + 0.5)
                  && var0.getFluidState(var15).isEmpty()
                  && var0.getBlockState(var15.above()).isAir()) {
                  var8.add(new FLPVSupplySpawner.Site(var12 + 0.5, var14 + 1, var13 + 0.5, false));
               }
            }
         }
      }

      ArrayList var19 = new ArrayList();
      var19.addAll(var6);
      var19.addAll(var7);
      if (var19.isEmpty() && var5) {
         var19.addAll(var8);
      }

      return var19.isEmpty() ? null : (FLPVSupplySpawner.Site)var19.get(var4.nextInt(var19.size()));
   }

   public record Site(double x, double y, double z, boolean inside) {
      public Vec3 pos() {
         return new Vec3(this.x, this.y, this.z);
      }
   }
}
