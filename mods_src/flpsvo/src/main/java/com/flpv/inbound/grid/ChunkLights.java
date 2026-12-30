package com.flpv.inbound.grid;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.util.Palettes;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;

public final class ChunkLights {
   static final int FLAGS = 18;
   private static boolean revertLogged;

   private ChunkLights() {
   }

   static boolean needs(LevelChunkSection var0, boolean var1) {
      return !var0.hasOnlyAir() && Palettes.contains(var0.getStates(), var1x -> GridLights.needs(var1x, var1));
   }

   static boolean needs(LevelChunk var0, boolean var1) {
      for (LevelChunkSection var5 : var0.getSections()) {
         if (needs(var5, var1)) {
            return true;
         }
      }

      return false;
   }

   static void scan(LevelChunkSection var0, boolean var1, ChunkLights.Change var2) {
      for (int var3 = 0; var3 < 16; var3++) {
         for (int var4 = 0; var4 < 16; var4++) {
            for (int var5 = 0; var5 < 16; var5++) {
               BlockState var6 = GridLights.toward(var0.getBlockState(var5, var3, var4), var1);
               if (var6 != null) {
                  var2.accept(var5, var3, var4, var6);
               }
            }
         }
      }
   }

   public static int apply(ServerLevel var0, LevelChunk var1, boolean var2) {
      return apply(var0, var1, var2, Integer.MAX_VALUE).changed();
   }

   public static ChunkLights.Pass apply(ServerLevel var0, LevelChunk var1, boolean var2, int var3) {
      return apply(var0, var1, var2, var3, 0);
   }

   public static ChunkLights.Pass apply(ServerLevel var0, LevelChunk var1, boolean var2, int var3, int var4) {
      LevelChunkSection[] var5 = var1.getSections();
      int var6 = var1.getPos().getMinBlockX();
      int var7 = var1.getPos().getMinBlockZ();
      MutableBlockPos var8 = new MutableBlockPos();
      ArrayList<BlockPos> var9 = new ArrayList<>();
      int var10 = 0;
      int var11 = 0;
      int var12 = 0;
      boolean var13 = true;

      label55:
      for (int var14 = var4 >> 12; var14 < var5.length; var14++) {
         LevelChunkSection var15 = var5[var14];
         if (needs(var15, var2)) {
            int var16 = SectionPos.sectionToBlockCoord(var1.getSectionYFromSectionIndex(var14));

            for (int var17 = var14 == var4 >> 12 ? var4 & 4095 : 0; var17 < 4096; var17++) {
               int var18 = var17 & 15;
               int var19 = var17 >> 4 & 15;
               int var20 = var17 >> 8;
               BlockState var21 = GridLights.toward(var15.getBlockState(var18, var20, var19), var2);
               if (var21 != null) {
                  if (var10 >= var3) {
                     var13 = false;
                     var11 = var14 << 12 | var17;
                     break label55;
                  }

                  if (var0.setBlock(var8.set(var6 + var18, var16 + var20, var7 + var19), var21, 18)) {
                     var10++;
                     BlockState var22 = var15.getBlockState(var18, var20, var19);
                     if (var22 != var21) {
                        var12++;
                        if (!revertLogged) {
                           revertLogged = true;
                           Inbound.LOG
                              .warn(
                                 "Blackout: {} was set to {}, but holds {} — another mod changes the block; such lamps are skipped",
                                 new Object[]{var8, var21, var22}
                              );
                        }
                     } else if (!var2 && signal(var21)) {
                        var9.add(var8.immutable());
                     }
                  }
               }
            }
         }
      }

      for (BlockPos var24 : var9) {
         resignal(var0, var24);
      }

      return new ChunkLights.Pass(var10, var13, var11, var12);
   }

   public static ChunkLights.Pass applyInPlace(ServerLevel var0, LevelChunk var1, boolean var2, int var3, int var4, boolean var5, LongArrayList var6) {
      LevelChunkSection[] var7 = var1.getSections();
      int var8 = var1.getPos().getMinBlockX();
      int var9 = var1.getPos().getMinBlockZ();
      ThreadedLevelLightEngine var10 = var0.getChunkSource().getLightEngine();
      int var11 = 0;
      int var12 = 0;
      boolean var13 = true;

      label57:
      for (int var14 = var4 >> 12; var14 < var7.length; var14++) {
         LevelChunkSection var15 = var7[var14];
         if (needs(var15, var2)) {
            int var16 = SectionPos.sectionToBlockCoord(var1.getSectionYFromSectionIndex(var14));

            for (int var17 = var14 == var4 >> 12 ? var4 & 4095 : 0; var17 < 4096; var17++) {
               int var18 = var17 & 15;
               int var19 = var17 >> 4 & 15;
               int var20 = var17 >> 8;
               BlockState var21 = GridLights.toward(var15.getBlockState(var18, var20, var19), var2);
               if (var21 != null) {
                  if (var11 >= var3) {
                     var13 = false;
                     var12 = var14 << 12 | var17;
                     break label57;
                  }

                  BlockPos var22 = new BlockPos(var8 + var18, var16 + var20, var9 + var19);
                  if (GridLights.inPlace(var21)) {
                     var15.setBlockState(var18, var20, var19, var21);
                     var10.checkBlock(var22);
                     var0.getChunkSource().blockChanged(var22);
                  } else if (!var5 || !var0.setBlock(var22, var21, 18)) {
                     continue;
                  }

                  if (!var2 && signal(var21)) {
                     var6.add(var22.asLong());
                  }

                  var11++;
               }
            }
         }
      }

      if (var11 > 0) {
         var1.setUnsaved(true);
      }

      return new ChunkLights.Pass(var11, var13, var12, 0);
   }

   public static int applyToCopy(LevelChunkSection[] var0, boolean var1) {
      int var2 = 0;

      for (LevelChunkSection var6 : var0) {
         if (var6 != null && needs(var6, var1)) {
            for (int var7 = 0; var7 < 4096; var7++) {
               int var8 = var7 & 15;
               int var9 = var7 >> 4 & 15;
               int var10 = var7 >> 8;
               BlockState var11 = GridLights.toward(var6.getBlockState(var8, var10, var9), var1);
               if (var11 != null) {
                  var6.setBlockState(var8, var10, var9, var11, false);
                  var2++;
               }
            }
         }
      }

      return var2;
   }

   public static int[] litLamps(LevelChunkSection[] var0) {
      IntArrayList var1 = new IntArrayList();

      for (int var2 = 0; var2 < var0.length; var2++) {
         LevelChunkSection var3 = var0[var2];
         if (var3 != null && needs(var3, true)) {
            for (int var4 = 0; var4 < 4096; var4++) {
               if (GridLights.isLit(var3.getBlockState(var4 & 15, var4 >> 8, var4 >> 4 & 15))) {
                  var1.add(var2 << 12 | var4);
               }
            }
         }
      }

      return var1.toIntArray();
   }

   public static int darken(LevelChunkSection[] var0, int[] var1) {
      int var2 = 0;

      for (int var6 : var1) {
         LevelChunkSection var7 = var0[var6 >>> 12];
         int var8 = var6 & 15;
         int var9 = var6 >> 4 & 15;
         int var10 = var6 >> 8 & 15;
         BlockState var11 = GridLights.unlit(var7.getBlockState(var8, var10, var9));
         if (var11 != null) {
            var7.setBlockState(var8, var10, var9, var11, false);
            var2++;
         }
      }

      return var2;
   }

   public static void relight(ServerLevel var0, BlockPos var1, BlockState var2) {
      BlockState var3 = GridLights.lit(var2);
      if (var3 != null && var0.setBlock(var1, var3, 18) && signal(var3)) {
         resignal(var0, var1);
      }
   }

   static boolean signal(BlockState var0) {
      return var0.getBlock() instanceof RedstoneLampBlock;
   }

   static void resignal(ServerLevel var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      if (signal(var2)) {
         var2.neighborChanged(var0, var1, var2.getBlock(), var1, false);
      }
   }

   static boolean anyUnlit(LevelChunkSection[] var0) {
      for (LevelChunkSection var4 : var0) {
         if (var4 != null && !var4.hasOnlyAir() && Palettes.contains(var4.getStates(), GridLights::isUnlit)) {
            return true;
         }
      }

      return false;
   }

   static int apply(PalettedContainer<BlockState> var0, boolean var1) {
      if (!Palettes.contains(var0, var1x -> GridLights.needs(var1x, var1))) {
         return 0;
      } else {
         int var2 = 0;

         for (int var3 = 0; var3 < 16; var3++) {
            for (int var4 = 0; var4 < 16; var4++) {
               for (int var5 = 0; var5 < 16; var5++) {
                  BlockState var6 = GridLights.toward((BlockState)var0.get(var5, var3, var4), var1);
                  if (var6 != null) {
                     var0.set(var5, var3, var4, var6);
                     var2++;
                  }
               }
            }
         }

         return var2;
      }
   }

   @FunctionalInterface
   interface Change {
      void accept(int var1, int var2, int var3, BlockState var4);
   }

   public record Pass(int changed, boolean done, int next, int reverted) {
      public static final ChunkLights.Pass NONE = new ChunkLights.Pass(0, true, 0, 0);
   }
}
