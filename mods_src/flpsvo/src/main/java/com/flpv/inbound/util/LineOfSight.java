package com.flpv.inbound.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class LineOfSight {
   public static final int UNKNOWN = Integer.MIN_VALUE;

   private LineOfSight() {
   }

   public static boolean clear(Vec3 var0, Vec3 var1, LineOfSight.Columns var2) {
      double var3 = var1.y - var0.y;
      return GridWalk.walk(var0.x, var0.z, var1.x, var1.z, 1.0, (var4, var5, var6, var8) -> {
         int var10 = var2.top(var4, var5);
         return var10 == Integer.MIN_VALUE || Math.min(var0.y + var3 * var6, var0.y + var3 * var8) >= var10;
      }) >= 1.0;
   }

   public static boolean clear(ServerLevel var0, Vec3 var1, Vec3 var2) {
      return clear(var1, var2, new LineOfSight.ReadyColumns(var0));
   }

   @FunctionalInterface
   public interface Columns {
      int top(int var1, int var2);
   }

   private static final class ReadyColumns implements LineOfSight.Columns {
      private final ServerLevel level;
      private int cx = Integer.MIN_VALUE;
      private int cz;
      private LevelChunk chunk;

      ReadyColumns(ServerLevel var1) {
         this.level = var1;
      }

      @Override
      public int top(int var1, int var2) {
         if (var1 >> 4 != this.cx || var2 >> 4 != this.cz) {
            this.cx = var1 >> 4;
            this.cz = var2 >> 4;
            this.chunk = this.level.getChunkSource().getChunkNow(this.cx, this.cz);
         }

         return this.chunk == null ? Integer.MIN_VALUE : this.chunk.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var1 & 15, var2 & 15) + 1;
      }
   }
}
