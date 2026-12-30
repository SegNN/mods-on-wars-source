package com.flpv.schematic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FLPVSchematicWriter {
   public static final int DATA_VERSION = 3465;

   private FLPVSchematicWriter() {
   }

   static long[] packBits(int[] var0, int var1) {
      long[] var2 = new long[(int)(((long)var0.length * var1 + 63L) / 64L)];
      long var3 = (1L << var1) - 1L;

      for (int var5 = 0; var5 < var0.length; var5++) {
         long var6 = (long)var5 * var1;
         int var8 = (int)(var6 >>> 6);
         int var9 = (int)((var5 + 1L) * var1 - 1L >>> 6);
         int var10 = (int)(var6 & 63L);
         long var11 = var0[var5] & var3;
         var2[var8] |= var11 << var10;
         if (var8 != var9) {
            var2[var9] |= var11 >>> 64 - var10;
         }
      }

      return var2;
   }

   private static CompoundTag xyz(int var0, int var1, int var2) {
      CompoundTag var3 = new CompoundTag();
      var3.putInt("x", var0);
      var3.putInt("y", var1);
      var3.putInt("z", var2);
      return var3;
   }

   public static CompoundTag toLitematic(FLPVSchematic var0, String var1, String var2, String var3) {
      int var4 = var0.paletteSize();
      int var5 = -1;

      for (int var6 = 0; var6 < var4; var6++) {
         if (var0.paletteState(var6) == Blocks.AIR.defaultBlockState()) {
            var5 = var6;
            break;
         }
      }

      int[] var18 = new int[var4];
      ListTag var7 = new ListTag();
      var7.add(NbtUtils.writeBlockState(Blocks.AIR.defaultBlockState()));
      int var8 = 1;

      for (int var9 = 0; var9 < var4; var9++) {
         if (var9 == var5) {
            var18[var9] = 0;
         } else {
            var18[var9] = var8++;
            var7.add(NbtUtils.writeBlockState(var0.paletteState(var9)));
         }
      }

      int var19 = Math.max(2, 32 - Integer.numberOfLeadingZeros(var7.size() - 1));
      int[] var10 = new int[var0.volume()];

      for (int var11 = 0; var11 < var10.length; var11++) {
         var10[var11] = var18[var0.paletteIndexAt(var11)];
      }

      ListTag var20 = new ListTag();

      for (Entry var13 : var0.blockEntities().entrySet()) {
         BlockPos var14 = BlockPos.of((Long)var13.getKey());
         CompoundTag var15 = ((CompoundTag)var13.getValue()).copy();
         var15.putInt("x", var14.getX());
         var15.putInt("y", var14.getY());
         var15.putInt("z", var14.getZ());
         var20.add(var15);
      }

      CompoundTag var21 = new CompoundTag();
      var21.put("Position", xyz(0, 0, 0));
      var21.put("Size", xyz(var0.sizeX, var0.sizeY, var0.sizeZ));
      var21.put("BlockStatePalette", var7);
      var21.put("BlockStates", new LongArrayTag(packBits(var10, var19)));
      var21.put("TileEntities", var20);
      var21.put("Entities", new ListTag());
      var21.put("PendingBlockTicks", new ListTag());
      var21.put("PendingFluidTicks", new ListTag());
      long var22 = System.currentTimeMillis();
      CompoundTag var23 = new CompoundTag();
      var23.putString("Name", var1);
      var23.putString("Author", var2 == null ? "" : var2);
      var23.putString("Description", var3 == null ? "" : var3);
      var23.putInt("RegionCount", 1);
      var23.putLong("TotalVolume", var0.volume());
      var23.putLong("TotalBlocks", var0.nonAirCount());
      var23.put("EnclosingSize", xyz(var0.sizeX, var0.sizeY, var0.sizeZ));
      var23.putLong("TimeCreated", var22);
      var23.putLong("TimeModified", var22);
      CompoundTag var16 = new CompoundTag();
      var16.put(var1.isEmpty() ? "Main" : var1, var21);
      CompoundTag var17 = new CompoundTag();
      var17.putInt("Version", 6);
      var17.putInt("SubVersion", 1);
      var17.putInt("MinecraftDataVersion", 3465);
      var17.put("Metadata", var23);
      var17.put("Regions", var16);
      return var17;
   }

   public static void write(FLPVSchematic var0, Path var1, String var2, String var3, String var4) throws IOException {
      Files.createDirectories(var1.getParent());
      NbtIo.writeCompressed(toLitematic(var0, var2, var3, var4), var1.toFile());
   }

   public static FLPVSchematic capture(ServerLevel var0, BlockPos var1, BlockPos var2, String var3) throws IOException {
      int var4 = Math.min(var1.getX(), var2.getX());
      int var5 = Math.min(var1.getY(), var2.getY());
      int var6 = Math.min(var1.getZ(), var2.getZ());
      int var7 = Math.max(var1.getX(), var2.getX());
      int var8 = Math.max(var1.getY(), var2.getY());
      int var9 = Math.max(var1.getZ(), var2.getZ());
      long var10 = (long)var7 - var4 + 1L;
      long var12 = (long)var8 - var5 + 1L;
      long var14 = (long)var9 - var6 + 1L;
      if (var10 * var12 * var14 > 8000000L) {
         throw new IOException("Область слишком большая: " + var10 + "x" + var12 + "x" + var14);
      } else {
         LinkedHashMap<BlockState, Integer> var16 = new LinkedHashMap<>();
         var16.put(Blocks.AIR.defaultBlockState(), 0);
         int[] var17 = new int[(int)(var10 * var12 * var14)];
         HashMap<Long, CompoundTag> var18 = new HashMap<>();
         MutableBlockPos var19 = new MutableBlockPos();

         for (int var20 = 0; var20 < var12; var20++) {
            for (int var21 = 0; var21 < var14; var21++) {
               for (int var22 = 0; var22 < var10; var22++) {
                  var19.set(var4 + var22, var5 + var20, var6 + var21);
                  BlockState var23 = var0.getBlockState(var19);
                  if (var23.isAir()) {
                     var23 = Blocks.AIR.defaultBlockState();
                  }

                  Integer var24 = (Integer)var16.get(var23);
                  if (var24 == null) {
                     var24 = var16.size();
                     var16.put(var23, var24);
                  }

                  var17[(int)((var20 * var14 + var21) * var10 + var22)] = var24;
                  if (!var23.isAir() && var23.hasBlockEntity()) {
                     BlockEntity var25 = var0.getBlockEntity(var19);
                     if (var25 != null) {
                        CompoundTag var26 = var25.saveWithFullMetadata();
                        var26.putInt("x", var22);
                        var26.putInt("y", var20);
                        var26.putInt("z", var21);
                        var18.put(BlockPos.asLong(var22, var20, var21), var26);
                     }
                  }
               }
            }
         }

         return new FLPVSchematic(var3, (int)var10, (int)var12, (int)var14, var16.keySet().toArray(new BlockState[0]), var17, var18);
      }
   }
}
