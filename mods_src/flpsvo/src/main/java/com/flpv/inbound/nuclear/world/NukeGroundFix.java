package com.flpv.inbound.nuclear.world;

import com.flpv.FLPV;
import com.flpv.inbound.registry.ModBlocks;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class NukeGroundFix {
   private static final int CHUNKS_PER_TICK = 2;
   @Nullable
   private static NukeGroundFix.Job job;

   private NukeGroundFix() {
   }

   public static boolean start(ServerLevel var0, BlockPos var1, int var2, Consumer<Component> var3) {
      if (job != null) {
         return false;
      } else {
         job = new NukeGroundFix.Job(var0, var1, var2, var3);
         return true;
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      NukeGroundFix.Job var1 = job;
      if (var0.phase == Phase.END && var1 != null) {
         if (!(var0.getServer().getAverageTickTime() > 40.0F) || var0.getServer().getTickCount() % 20 == 0) {
            int var2 = var1.side * var1.side;

            for (int var3 = 0; var3 < 2 && var1.index < var2; var1.index++) {
               int var4 = var1.minCx + var1.index % var1.side;
               int var5 = var1.minCz + var1.index / var1.side;
               double var6 = Math.max(var4 * 16, Math.min(var1.cx, var4 * 16 + 15)) - var1.cx;
               double var8 = Math.max(var5 * 16, Math.min(var1.cz, var5 * 16 + 15)) - var1.cz;
               if (!(var6 * var6 + var8 * var8 > (double)var1.radius * var1.radius)) {
                  try {
                     var1.columns = var1.columns + fixChunk(var1, var1.level.getChunk(var4, var5));
                  } catch (Throwable var11) {
                     FLPV.LOGGER.warn("[FPSVO] nukefix: chunk {} {} skipped: {}", new Object[]{var4, var5, var11.toString()});
                  }
               }

               var3++;
            }

            if (var1.index >= var2) {
               job = null;
               int var12 = var1.columns;
               var1.report.accept(Component.literal("Земля после ядерки восстановлена: " + var12 + " клеток. Обнови карту: /fp map render"));
               FLPV.LOGGER.info("[FPSVO] nukefix done at {} {} r {}: {} columns", new Object[]{var1.cx, var1.cz, var1.radius, var12});
            }
         }
      }
   }

   private static int fixChunk(NukeGroundFix.Job var0, LevelChunk var1) {
      ServerLevel var2 = var0.level;
      int var3 = 0;
      MutableBlockPos var4 = new MutableBlockPos();
      int var5 = var1.getPos().getMinBlockX();
      int var6 = var1.getPos().getMinBlockZ();

      for (int var7 = 0; var7 < 16; var7++) {
         for (int var8 = 0; var8 < 16; var8++) {
            int var9 = var5 + var7;
            int var10 = var6 + var8;
            double var11 = var9 - var0.cx;
            double var13 = var10 - var0.cz;
            if (!(var11 * var11 + var13 * var13 > (double)var0.radius * var0.radius)) {
               int var15 = var1.getHeight(Types.WORLD_SURFACE, var7, var8);
               boolean var16 = false;

               for (int var17 = var15; var17 >= var15 - 4 && var17 > var2.getMinBuildHeight(); var17--) {
                  var4.set(var9, var17, var10);
                  BlockState var18 = var1.getBlockState(var4);
                  if (!var18.is(Blocks.DEAD_BUSH) && !var18.is(Blocks.FIRE) && !var18.is(Blocks.SOUL_FIRE)) {
                     if (!var18.isAir() && !var18.is(Blocks.SNOW)) {
                        if (var18.is(Blocks.COARSE_DIRT)
                           || var18.is(Blocks.PODZOL)
                           || var18.is(Blocks.ROOTED_DIRT)
                           || var18.is(Blocks.MYCELIUM)
                           || var18.is((Block)ModBlocks.TRINITITE.get())) {
                           boolean var19 = var2.getBlockState(var4.above()).is(Blocks.SNOW) || var2.getBlockState(var4.above()).is(Blocks.SNOW_BLOCK);
                           var2.setBlock(var4, (BlockState)Blocks.GRASS_BLOCK.defaultBlockState().setValue(SnowyDirtBlock.SNOWY, var19), 2);
                           var16 = true;
                        }
                        break;
                     }
                  } else {
                     var2.setBlock(var4, Blocks.AIR.defaultBlockState(), 2);
                     var16 = true;
                  }
               }

               if (var16) {
                  var3++;
               }
            }
         }
      }

      return var3;
   }

   private static final class Job {
      final ServerLevel level;
      final int cx;
      final int cz;
      final int radius;
      final int minCx;
      final int minCz;
      final int side;
      final Consumer<Component> report;
      int index;
      int columns;

      Job(ServerLevel var1, BlockPos var2, int var3, Consumer<Component> var4) {
         this.level = var1;
         this.cx = var2.getX();
         this.cz = var2.getZ();
         this.radius = var3;
         this.minCx = this.cx - var3 >> 4;
         this.minCz = this.cz - var3 >> 4;
         this.side = (this.cx + var3 >> 4) - this.minCx + 1;
         this.report = var4;
      }
   }
}
