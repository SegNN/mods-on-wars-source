package com.flpv.inbound.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

public final class SableTerrain {
   private static final Logger LOG = LogUtils.getLogger();
   private static final double NEAR = 64.0;
   private static Boolean present;
   private static boolean broken;

   private SableTerrain() {
   }

   public static boolean present() {
      if (present == null) {
         present = ModList.get() != null && ModList.get().isLoaded("sable");
      }

      return present && !broken;
   }

   public static boolean watched(ServerLevel var0, LevelChunk var1) {
      if (!present()) {
         return false;
      } else {
         ChunkPos var2 = var1.getPos();
         Vec3 var3 = new Vec3(var2.getMiddleBlockX(), (var0.getMinBuildHeight() + var0.getMaxBuildHeight()) / 2.0, var2.getMiddleBlockZ());
         return !SubLevels.near(var0, var3, 72.0 + (var0.getMaxBuildHeight() - var0.getMinBuildHeight()) / 2.0).isEmpty();
      }
   }

   public static void changed(ServerLevel var0, LevelChunk var1, int var2, int var3, int var4, BlockState var5, BlockState var6) {
      if (!broken && var5 != var6) {
         try {
            SableTerrain.Hook.changed(var0, var1, var2, var3, var4, var5, var6);
         } catch (RuntimeException | LinkageError var8) {
            broken = true;
            LOG.error("Sable: ruin changes are no longer reported to aircraft physics", var8);
         }
      }
   }

   private static final class Hook {
      static void changed(ServerLevel var0, LevelChunk var1, int var2, int var3, int var4, BlockState var5, BlockState var6) {
      }
   }
}
