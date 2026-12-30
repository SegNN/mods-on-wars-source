package com.flpv.schematic;

import com.flpv.FLPV;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class FLPVSchematicLoader {
   public static final long MAX_VOLUME = 8000000L;

   private FLPVSchematicLoader() {
   }

   public static FLPVSchematic load(Path var0) throws IOException {
      String var1 = var0.getFileName().toString();
      String var2 = var1.toLowerCase(Locale.ROOT);
      String var3 = var1.contains(".") ? var1.substring(0, var1.lastIndexOf(46)) : var1;

      CompoundTag var4;
      try (InputStream var5 = Files.newInputStream(var0)) {
         var4 = NbtIo.readCompressed(var5);
      }

      if (var2.endsWith(".litematic")) {
         return fromLitematic(var3, var4);
      } else if (var2.endsWith(".nbt")) {
         return fromStructure(var3, var4);
      } else {
         throw new IOException("Unsupported schematic format: " + var1);
      }
   }

   public static FLPVSchematic fromLitematic(String var0, CompoundTag var1) throws IOException {
      if (!var1.contains("Regions", 10)) {
         throw new IOException("Not a litematic file: no Regions");
      } else {
         CompoundTag var2 = var1.getCompound("Regions");
         if (var2.isEmpty()) {
            throw new IOException("The schematic has no regions");
         } else {
            int var3 = Integer.MAX_VALUE;
            int var4 = Integer.MAX_VALUE;
            int var5 = Integer.MAX_VALUE;
            int var6 = Integer.MIN_VALUE;
            int var7 = Integer.MIN_VALUE;
            int var8 = Integer.MIN_VALUE;
            ArrayList<FLPVSchematicLoader.Region> var9 = new ArrayList<>();

            for (String var11 : var2.getAllKeys()) {
               CompoundTag var12 = var2.getCompound(var11);
               CompoundTag var13 = var12.getCompound("Position");
               CompoundTag var14 = var12.getCompound("Size");
               int var15 = var13.getInt("x");
               int var16 = var13.getInt("y");
               int var17 = var13.getInt("z");
               int var18 = var14.getInt("x");
               int var19 = var14.getInt("y");
               int var20 = var14.getInt("z");
               int var21 = Math.abs(var18);
               int var22 = Math.abs(var19);
               int var23 = Math.abs(var20);
               if (var21 != 0 && var22 != 0 && var23 != 0) {
                  int var24 = var15 + (var18 < 0 ? var18 + 1 : 0);
                  int var25 = var16 + (var19 < 0 ? var19 + 1 : 0);
                  int var26 = var17 + (var20 < 0 ? var20 + 1 : 0);
                  FLPVSchematicLoader.Region var27 = new FLPVSchematicLoader.Region(var12, var24, var25, var26, var21, var22, var23);
                  var9.add(var27);
                  var3 = Math.min(var3, var24);
                  var4 = Math.min(var4, var25);
                  var5 = Math.min(var5, var26);
                  var6 = Math.max(var6, var24 + var21 - 1);
                  var7 = Math.max(var7, var25 + var22 - 1);
                  var8 = Math.max(var8, var26 + var23 - 1);
               }
            }

            if (var9.isEmpty()) {
               throw new IOException("All regions are empty");
            } else {
               long var43 = (long)var6 - var3 + 1L;
               long var44 = (long)var7 - var4 + 1L;
               long var45 = (long)var8 - var5 + 1L;
               if (var43 * var44 * var45 > 8000000L) {
                  throw new IOException("The schematic is too large: " + var43 + "x" + var44 + "x" + var45);
               } else {
                  ArrayList<BlockState> var46 = new ArrayList<>();
                  HashMap<BlockState, Integer> var47 = new HashMap<>();
                  var46.add(Blocks.AIR.defaultBlockState());
                  var47.put(Blocks.AIR.defaultBlockState(), 0);
                  int[] var48 = new int[(int)(var43 * var44 * var45)];
                  HashMap<Long, CompoundTag> var49 = new HashMap<>();
                  int[] var50 = new int[]{0};

                  for (FLPVSchematicLoader.Region var52 : var9) {
                     ListTag var53 = var52.tag.getList("BlockStatePalette", 10);
                     long[] var54 = var52.tag.getLongArray("BlockStates");
                     int var55 = Math.max(2, 32 - Integer.numberOfLeadingZeros(var53.size() - 1));
                     long var56 = (long)var52.ax * var52.ay * var52.az;
                     if (var54.length < (var56 * var55 + 63L) / 64L) {
                        throw new IOException("BlockStates is shorter than the region volume");
                     }

                     int[] var28 = new int[var53.size()];

                     for (int var29 = 0; var29 < var28.length; var29++) {
                        BlockState var30 = readState(var53.getCompound(var29), var50);
                        Integer var31 = (Integer)var47.get(var30);
                        if (var31 == null) {
                           var31 = var46.size();
                           var46.add(var30);
                           var47.put(var30, var31);
                        }

                        var28[var29] = var31;
                     }

                     long var57 = (1L << var55) - 1L;
                     int var58 = var52.x - var3;
                     int var32 = var52.y - var4;
                     int var33 = var52.z - var5;

                     for (int var34 = 0; var34 < var52.ay; var34++) {
                        for (int var35 = 0; var35 < var52.az; var35++) {
                           for (int var36 = 0; var36 < var52.ax; var36++) {
                              long var37 = ((long)var34 * var52.az + var35) * var52.ax + var36;
                              int var39 = (int)readPacked(var54, var37, var55, var57);
                              if (var39 >= var28.length) {
                                 var39 = 0;
                              }

                              int var40 = var58 + var36;
                              int var41 = var32 + var34;
                              int var42 = var33 + var35;
                              var48[(int)((var41 * var45 + var42) * var43 + var40)] = var28[var39];
                           }
                        }
                     }

                     ListTag var59 = var52.tag.getList("TileEntities", 10);

                     for (int var60 = 0; var60 < var59.size(); var60++) {
                        CompoundTag var61 = var59.getCompound(var60);
                        if (var61.contains("x") && var61.contains("y") && var61.contains("z")) {
                           int var62 = var58 + var61.getInt("x");
                           int var38 = var32 + var61.getInt("y");
                           int var63 = var33 + var61.getInt("z");
                           if (var62 >= 0 && var38 >= 0 && var63 >= 0 && var62 < var43 && var38 < var44 && var63 < var45) {
                              var49.put(BlockPos.asLong(var62, var38, var63), var61.copy());
                           }
                        }
                     }
                  }

                  if (var50[0] > 0) {
                     FLPV.LOGGER.warn("[Schematic] {}: {} palette entries use unknown blocks and were replaced with air", var0, var50[0]);
                  }

                  return new FLPVSchematic(var0, (int)var43, (int)var44, (int)var45, var46.toArray(new BlockState[0]), var48, var49);
               }
            }
         }
      }
   }

   static long readPacked(long[] var0, long var1, int var3, long var4) {
      long var6 = var1 * var3;
      int var8 = (int)(var6 >>> 6);
      int var9 = (int)((var1 + 1L) * var3 - 1L >>> 6);
      int var10 = (int)(var6 & 63L);
      if (var8 == var9) {
         return var0[var8] >>> var10 & var4;
      } else {
         int var11 = 64 - var10;
         return (var0[var8] >>> var10 | var0[var9] << var11) & var4;
      }
   }

   public static FLPVSchematic fromStructure(String var0, CompoundTag var1) throws IOException {
      ListTag var2 = var1.getList("size", 3);
      if (var2.size() != 3) {
         throw new IOException("Not a structure file: no size");
      } else {
         int var3 = var2.getInt(0);
         int var4 = var2.getInt(1);
         int var5 = var2.getInt(2);
         if (var3 > 0 && var4 > 0 && var5 > 0 && (long)var3 * var4 * var5 <= 8000000L) {
            ListTag var6 = var1.contains("palette", 9) ? var1.getList("palette", 10) : var1.getList("palettes", 9).getList(0);
            int[] var7 = new int[]{0};
            BlockState[] var8 = new BlockState[var6.size() + 1];
            var8[0] = Blocks.AIR.defaultBlockState();

            for (int var9 = 0; var9 < var6.size(); var9++) {
               var8[var9 + 1] = readState(var6.getCompound(var9), var7);
            }

            int[] var18 = new int[var3 * var4 * var5];
            HashMap var10 = new HashMap();
            ListTag var11 = var1.getList("blocks", 10);

            for (int var12 = 0; var12 < var11.size(); var12++) {
               CompoundTag var13 = var11.getCompound(var12);
               ListTag var14 = var13.getList("pos", 3);
               int var15 = var14.getInt(0);
               int var16 = var14.getInt(1);
               int var17 = var14.getInt(2);
               if (var15 >= 0 && var16 >= 0 && var17 >= 0 && var15 < var3 && var16 < var4 && var17 < var5) {
                  var18[(var16 * var5 + var17) * var3 + var15] = var13.getInt("state") + 1;
                  if (var13.contains("nbt", 10)) {
                     var10.put(BlockPos.asLong(var15, var16, var17), var13.getCompound("nbt").copy());
                  }
               }
            }

            if (var7[0] > 0) {
               FLPV.LOGGER.warn("[Schematic] {}: {} palette entries use unknown blocks", var0, var7[0]);
            }

            return new FLPVSchematic(var0, var3, var4, var5, var8, var18, var10);
         } else {
            throw new IOException("Bad structure size");
         }
      }
   }

   private static BlockState readState(CompoundTag var0, int[] var1) {
      String var2 = var0.getString("Name");
      ResourceLocation var3 = ResourceLocation.tryParse(var2);
      if (var3 != null && BuiltInRegistries.BLOCK.containsKey(var3)) {
         return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), var0);
      } else {
         var1[0]++;
         return Blocks.AIR.defaultBlockState();
      }
   }

   private record Region(CompoundTag tag, int x, int y, int z, int ax, int ay, int az) {
   }
}
