package com.flpv.schematic;

import com.flpv.FLPV;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

public final class FLPVDefaultBuildings {
   public static final String OIL_RIG = "oil_rig";
   public static final String MINE = "mine";
   public static final String FACTORY = "factory";

   private FLPVDefaultBuildings() {
   }

   private static BlockState axis(Block var0, Axis var1) {
      return (BlockState)var0.defaultBlockState().setValue(BlockStateProperties.AXIS, var1);
   }

   private static BlockState hanging(Block var0) {
      return (BlockState)var0.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
   }

   private static BlockState slab(Block var0) {
      return (BlockState)var0.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
   }

   private static int hash(int var0, int var1, int var2) {
      int var3 = var0 * 73856093 ^ var1 * 19349663 ^ var2 * 83492791;
      return (var3 ^ var3 >>> 13) & 2147483647;
   }

   public static FLPVSchematic oilRig() {
      FLPVDefaultBuildings.Canvas var0 = new FLPVDefaultBuildings.Canvas(13, 18, 13);
      var0.fill(0, 0, 0, 12, 0, 12, Blocks.POLISHED_ANDESITE);
      var0.walls(0, 0, 0, 12, 0, 12, Blocks.STONE_BRICKS);

      for (int[] var4 : new int[][]{{0, 0}, {12, 0}, {0, 12}, {12, 12}}) {
         var0.set(var4[0], 0, var4[1], Blocks.YELLOW_CONCRETE);
      }

      int[][] var7 = new int[][]{{4, 4}, {8, 4}, {4, 8}, {8, 8}};

      for (int[] var5 : var7) {
         var0.set(var5[0], 1, var5[1], Blocks.IRON_BLOCK);

         for (int var6 = 2; var6 <= 13; var6++) {
            var0.set(var5[0], var6, var5[1], Blocks.IRON_BARS);
         }
      }

      for (int var25 : new int[]{4, 8, 12}) {
         for (int var28 = 5; var28 <= 7; var28++) {
            var0.set(var28, var25, 4, Blocks.IRON_BARS);
            var0.set(var28, var25, 8, Blocks.IRON_BARS);
            var0.set(4, var25, var28, Blocks.IRON_BARS);
            var0.set(8, var25, var28, Blocks.IRON_BARS);
         }
      }

      var0.fill(4, 14, 4, 8, 14, 8, slab(Blocks.SMOOTH_STONE_SLAB));
      var0.set(6, 14, 6, Blocks.IRON_BLOCK);
      var0.set(6, 15, 6, Blocks.IRON_BLOCK);
      var0.set(6, 16, 6, Blocks.LIGHTNING_ROD);

      for (int[] var26 : var7) {
         var0.set(var26[0], 15, var26[1], Blocks.LANTERN);
      }

      var0.fill(5, 1, 5, 7, 1, 7, Blocks.POLISHED_BLACKSTONE);
      var0.set(6, 1, 6, Blocks.IRON_BLOCK);
      var0.set(6, 2, 6, Blocks.IRON_BLOCK);

      for (int var11 = 3; var11 <= 13; var11++) {
         var0.set(6, var11, 6, axis(Blocks.CHAIN, Axis.Y));
      }

      for (int var12 = 1; var12 <= 5; var12++) {
         var0.set(2, var12, 6, Blocks.IRON_BLOCK);
      }

      var0.fill(0, 6, 6, 3, 6, 6, Blocks.ORANGE_CONCRETE);

      for (int var13 = 3; var13 <= 5; var13++) {
         var0.set(0, var13, 6, axis(Blocks.CHAIN, Axis.Y));
      }

      var0.set(3, 5, 6, Blocks.BLACK_CONCRETE);
      var0.set(3, 4, 6, Blocks.BLACK_CONCRETE);
      var0.fill(1, 1, 3, 2, 1, 4, Blocks.RED_CONCRETE);
      var0.fill(9, 1, 1, 11, 5, 3, Blocks.WHITE_CONCRETE);
      var0.fill(9, 3, 1, 11, 3, 3, Blocks.RED_CONCRETE);
      var0.fill(9, 6, 1, 11, 6, 3, slab(Blocks.SMOOTH_STONE_SLAB));

      for (int var14 = 6; var14 <= 8; var14++) {
         var0.set(var14, 1, 2, axis(Blocks.CHAIN, Axis.X));
      }

      for (int var15 = 2; var15 <= 4; var15++) {
         var0.set(6, 1, var15, axis(Blocks.CHAIN, Axis.Z));
      }

      var0.set(10, 1, 6, Blocks.BARREL);
      var0.set(11, 1, 6, Blocks.BARREL);
      var0.set(10, 1, 7, Blocks.BARREL);

      for (int[] var27 : new int[][]{{1, 1}, {11, 11}, {1, 11}}) {
         var0.set(var27[0], 1, var27[1], Blocks.IRON_BARS);
         var0.set(var27[0], 2, var27[1], Blocks.IRON_BARS);
         var0.set(var27[0], 3, var27[1], Blocks.LANTERN);
      }

      return var0.done("oil_rig");
   }

   public static FLPVSchematic mine() {
      FLPVDefaultBuildings.Canvas var0 = new FLPVDefaultBuildings.Canvas(13, 11, 13);
      var0.fill(0, 0, 0, 12, 0, 12, Blocks.COARSE_DIRT);
      var0.fill(5, 0, 0, 7, 0, 12, Blocks.GRAVEL);
      int[][] var1 = new int[][]{{1, 11, 4, 12}, {2, 10, 4, 12}, {3, 9, 5, 12}, {4, 8, 6, 12}, {5, 7, 7, 12}, {6, 6, 8, 12}};

      for (int var2 = 0; var2 < var1.length; var2++) {
         int var3 = var2 + 1;

         for (int var4 = var1[var2][2]; var4 <= var1[var2][3]; var4++) {
            for (int var5 = var1[var2][0]; var5 <= var1[var2][1]; var5++) {
               int var6 = hash(var5, var3, var4) % 10;
               Block var7 = var6 < 5
                  ? Blocks.STONE
                  : (var6 < 7 ? Blocks.COBBLESTONE : (var6 < 8 ? Blocks.ANDESITE : (var6 < 9 ? Blocks.COAL_ORE : Blocks.IRON_ORE)));
               var0.set(var5, var3, var4, var7);
            }
         }
      }

      var0.air(5, 1, 4, 7, 3, 9);

      for (int var8 = 1; var8 <= 4; var8++) {
         var0.set(4, var8, 3, Blocks.OAK_LOG);
         var0.set(8, var8, 3, Blocks.OAK_LOG);
      }

      var0.fill(4, 4, 3, 8, 4, 3, axis(Blocks.OAK_LOG, Axis.X));
      var0.set(4, 5, 3, Blocks.LANTERN);
      var0.set(8, 5, 3, Blocks.LANTERN);

      for (int var9 = 1; var9 <= 9; var9++) {
         var0.set(6, 1, var9, Blocks.RAIL);
      }

      var0.set(6, 3, 6, hanging(Blocks.LANTERN));
      var0.set(5, 1, 5, Blocks.BARREL);
      var0.set(7, 1, 7, Blocks.CHEST);
      int[][] var10 = new int[][]{{9, 0}, {11, 0}, {9, 2}, {11, 2}};

      for (int[] var21 : var10) {
         for (int var23 = 1; var23 <= 8; var23++) {
            var0.set(var21[0], var23, var21[1], Blocks.OAK_LOG);
         }
      }

      for (int var22 : new int[]{3, 6}) {
         for (int var24 = 9; var24 <= 11; var24++) {
            var0.set(var24, var22, 0, Blocks.OAK_FENCE);
            var0.set(var24, var22, 2, Blocks.OAK_FENCE);
            var0.set(9, var22, var24 - 9, Blocks.OAK_FENCE);
            var0.set(11, var22, var24 - 9, Blocks.OAK_FENCE);
         }
      }

      var0.fill(9, 9, 0, 11, 9, 2, Blocks.DARK_OAK_PLANKS);
      var0.set(10, 9, 1, Blocks.IRON_BLOCK);

      for (int var13 = 2; var13 <= 8; var13++) {
         var0.set(10, var13, 1, axis(Blocks.CHAIN, Axis.Y));
      }

      var0.set(10, 1, 1, Blocks.BARREL);

      for (int var14 = 1; var14 <= 3; var14++) {
         for (int var17 = 1; var17 <= 3; var17++) {
            int var20 = hash(var14, 1, var17) % 4;
            var0.set(var14, 1, var17, var20 == 0 ? Blocks.COAL_ORE : (var20 == 1 ? Blocks.IRON_ORE : (var20 == 2 ? Blocks.COPPER_ORE : Blocks.GOLD_ORE)));
         }
      }

      var0.set(2, 2, 2, Blocks.RAW_IRON_BLOCK);
      var0.set(1, 2, 2, Blocks.RAW_COPPER_BLOCK);
      var0.set(2, 2, 1, Blocks.RAW_GOLD_BLOCK);
      var0.set(0, 1, 5, Blocks.OAK_FENCE);
      var0.set(0, 2, 5, Blocks.LANTERN);
      return var0.done("mine");
   }

   public static FLPVSchematic factory() {
      FLPVDefaultBuildings.Canvas var0 = new FLPVDefaultBuildings.Canvas(15, 12, 13);
      var0.fill(0, 0, 0, 14, 0, 12, Blocks.SMOOTH_STONE);
      var0.fill(0, 0, 0, 14, 0, 1, Blocks.POLISHED_ANDESITE);

      for (byte var1 = 0; var1 <= 14; var1 += 2) {
         var0.set(var1, 0, 0, Blocks.YELLOW_CONCRETE);
      }

      var0.walls(0, 1, 2, 14, 2, 12, Blocks.STONE_BRICKS);
      var0.walls(0, 3, 2, 14, 6, 12, Blocks.LIGHT_GRAY_CONCRETE);

      for (int var6 = 1; var6 <= 13; var6++) {
         if (var6 % 4 == 1 || var6 % 4 == 2) {
            var0.set(var6, 4, 2, Blocks.GRAY_STAINED_GLASS);
            var0.set(var6, 5, 2, Blocks.GRAY_STAINED_GLASS);
            var0.set(var6, 4, 12, Blocks.GRAY_STAINED_GLASS);
            var0.set(var6, 5, 12, Blocks.GRAY_STAINED_GLASS);
         }
      }

      for (int var7 = 3; var7 <= 11; var7++) {
         if (var7 % 4 == 3 || var7 % 4 == 0) {
            for (int var2 = 4; var2 <= 5; var2++) {
               var0.set(0, var2, var7, Blocks.GRAY_STAINED_GLASS);
               var0.set(14, var2, var7, Blocks.GRAY_STAINED_GLASS);
            }
         }
      }

      var0.fill(0, 7, 2, 14, 7, 12, Blocks.SMOOTH_STONE);
      var0.walls(0, 8, 2, 14, 8, 12, Blocks.POLISHED_ANDESITE);
      var0.fill(1, 8, 3, 13, 8, 11, Blocks.AIR);
      var0.air(6, 1, 2, 8, 4, 2);

      for (int var8 = 1; var8 <= 4; var8++) {
         var0.set(5, var8, 2, Blocks.YELLOW_CONCRETE);
         var0.set(9, var8, 2, Blocks.YELLOW_CONCRETE);
      }

      for (int var9 = 5; var9 <= 9; var9++) {
         var0.set(var9, 5, 2, var9 % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE);
      }

      for (int[] var4 : new int[][]{{2, 10}, {4, 10}}) {
         for (int var5 = 8; var5 <= 10; var5++) {
            var0.set(var4[0], var5, var4[1], Blocks.BRICKS);
         }

         var0.set(var4[0], 11, var4[1], Blocks.CAMPFIRE);
      }

      for (int var11 = 2; var11 <= 5; var11++) {
         var0.set(var11, 1, 4, Blocks.BLAST_FURNACE);
      }

      var0.set(7, 1, 4, Blocks.ANVIL);
      var0.set(8, 1, 4, Blocks.GRINDSTONE);
      var0.set(9, 1, 4, Blocks.SMITHING_TABLE);
      var0.set(10, 1, 4, Blocks.CRAFTING_TABLE);
      var0.fill(2, 1, 7, 12, 1, 7, Blocks.POLISHED_BLACKSTONE_SLAB);

      for (byte var12 = 3; var12 <= 11; var12 += 4) {
         var0.set(var12, 2, 7, Blocks.IRON_BLOCK);
      }

      for (int var13 = 11; var13 <= 13; var13++) {
         for (int var16 = 9; var16 <= 11; var16++) {
            var0.set(var13, 1, var16, (var13 + var16) % 2 == 0 ? Blocks.BARREL : Blocks.CHEST);
         }
      }

      var0.set(12, 2, 10, Blocks.BARREL);

      for (int[] var19 : new int[][]{{4, 5}, {10, 5}, {4, 9}, {10, 9}}) {
         var0.set(var19[0], 6, var19[1], hanging(Blocks.LANTERN));
      }

      return var0.done("factory");
   }

   private static FLPVSchematic byName(String var0) {
      return switch (var0) {
         case "oil_rig" -> oilRig();
         case "mine" -> mine();
         case "factory" -> factory();
         default -> null;
      };
   }

   public static String[] ids() {
      return new String[]{"oil_rig", "mine", "factory"};
   }

   private static String title(String var0) {
      return switch (var0) {
         case "oil_rig" -> "Нефтевышка";
         case "mine" -> "Шахта";
         default -> "Завод";
      };
   }

   public static List<String> writeMissing(Path var0) throws IOException {
      Files.createDirectories(var0);
      ArrayList var1 = new ArrayList();

      for (String var5 : ids()) {
         if (!Files.exists(var0.resolve(var5 + ".litematic")) && !Files.exists(var0.resolve(var5 + ".nbt"))) {
            FLPVSchematic var6 = byName(var5);
            FLPVSchematicWriter.write(var6, var0.resolve(var5 + ".litematic"), title(var5), "FLPV", "Заготовка: замените своим .litematic с тем же именем");
            var1.add(var5);
         }
      }

      if (!var1.isEmpty()) {
         FLPV.LOGGER.info("[Schematic] wrote the default buildings {} to {}", var1, var0);
      }

      return var1;
   }

   private static final class Canvas {
      final int sx;
      final int sy;
      final int sz;
      final Map<BlockState, Integer> palette = new LinkedHashMap<>();
      final int[] blocks;

      Canvas(int var1, int var2, int var3) {
         this.sx = var1;
         this.sy = var2;
         this.sz = var3;
         this.blocks = new int[var1 * var2 * var3];
         this.palette.put(Blocks.AIR.defaultBlockState(), 0);
      }

      void set(int var1, int var2, int var3, BlockState var4) {
         if (var1 >= 0 && var2 >= 0 && var3 >= 0 && var1 < this.sx && var2 < this.sy && var3 < this.sz) {
            Integer var5 = this.palette.get(var4);
            if (var5 == null) {
               var5 = this.palette.size();
               this.palette.put(var4, var5);
            }

            this.blocks[(var2 * this.sz + var3) * this.sx + var1] = var5;
         }
      }

      void set(int var1, int var2, int var3, Block var4) {
         this.set(var1, var2, var3, var4.defaultBlockState());
      }

      void fill(int var1, int var2, int var3, int var4, int var5, int var6, BlockState var7) {
         for (int var8 = var2; var8 <= var5; var8++) {
            for (int var9 = var3; var9 <= var6; var9++) {
               for (int var10 = var1; var10 <= var4; var10++) {
                  this.set(var10, var8, var9, var7);
               }
            }
         }
      }

      void fill(int var1, int var2, int var3, int var4, int var5, int var6, Block var7) {
         this.fill(var1, var2, var3, var4, var5, var6, var7.defaultBlockState());
      }

      void air(int var1, int var2, int var3, int var4, int var5, int var6) {
         this.fill(var1, var2, var3, var4, var5, var6, Blocks.AIR);
      }

      void walls(int var1, int var2, int var3, int var4, int var5, int var6, Block var7) {
         for (int var8 = var2; var8 <= var5; var8++) {
            for (int var9 = var3; var9 <= var6; var9++) {
               for (int var10 = var1; var10 <= var4; var10++) {
                  if (var10 == var1 || var10 == var4 || var9 == var3 || var9 == var6) {
                     this.set(var10, var8, var9, var7);
                  }
               }
            }
         }
      }

      FLPVSchematic done(String var1) {
         return new FLPVSchematic(var1, this.sx, this.sy, this.sz, this.palette.keySet().toArray(new BlockState[0]), this.blocks, null);
      }
   }
}
