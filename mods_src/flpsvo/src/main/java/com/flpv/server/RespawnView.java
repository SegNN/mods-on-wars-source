package com.flpv.server;

import com.flpv.FLPV;
import io.netty.channel.ChannelOutboundBuffer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;

public final class RespawnView {
   private static final TicketType<ChunkPos> VIEW = TicketType.create("flpv_respawn_view", Comparator.comparingLong(ChunkPos::toLong), 200);
   private static final int STEP_TICKS = 10;
   private static final int REFRESH_TICKS = 60;
   private static final int FIRST_RING = 2;
   private static final Map<UUID, long[]> WAITING = new HashMap<>();
   private static final int[] LOOKS = new int[]{0, 20, 100, 300};
   private static final Map<UUID, long[]> BACK = new HashMap<>();

   private RespawnView() {
   }

   public static void tick(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      if (FLPVServerEvents.RESPAWN_COOLDOWN_ENDS.containsKey(var1) && var0.isSpectator() && var0.isAlive()) {
         BACK.remove(var1);
         ChunkPos var2 = var0.chunkPosition();
         long var3 = var0.server.getTickCount();
         long[] var5 = WAITING.get(var1);
         if (var5 != null && var5[0] == var2.toLong()) {
            int var6 = var0.server.getPlayerList().getViewDistance() + 2;
            boolean var7 = var5[1] < var6;
            if (var3 - var5[2] < (var7 ? 10 : 60)) {
               return;
            }

            if (var7) {
               var5[1]++;
            }

            var5[2] = var3;
         } else {
            var5 = new long[]{var2.toLong(), 2L, var3};
            WAITING.put(var1, var5);
         }

         if (!var0.serverLevel().getGameRules().getBoolean(GameRules.RULE_SPECTATORSGENERATECHUNKS)) {
            var0.serverLevel().getChunkSource().addRegionTicket(VIEW, var2, (int)var5[1], var2);
         }
      } else {
         if (!WAITING.isEmpty() && WAITING.remove(var1) != null && var0.isAlive() && !var0.isSpectator()) {
            BACK.put(var1, new long[2 + LOOKS.length * 2]);
         }

         if (!BACK.isEmpty()) {
            look(var0, var1);
         }
      }
   }

   private static void look(ServerPlayer var0, UUID var1) {
      long[] var2 = BACK.get(var1);
      if (var2 != null) {
         long var3 = var0.server.getTickCount();
         if (var2[1] == 0L) {
            var2[0] = var3;
         }

         int var5 = (int)var2[1];
         if (var3 - var2[0] >= LOOKS[var5]) {
            int var6 = var0.server.getPlayerList().getViewDistance();
            int var7 = 0;
            int var8 = 0;
            ChunkPos var9 = var0.chunkPosition();

            for (int var10 = var9.x - var6 - 1; var10 <= var9.x + var6 + 1; var10++) {
               for (int var11 = var9.z - var6 - 1; var11 <= var9.z + var6 + 1; var11++) {
                  if (ChunkMap.isChunkInRange(var10, var11, var9.x, var9.z, var6)) {
                     var7++;
                     if (var0.serverLevel().getChunkSource().getChunkNow(var10, var11) == null) {
                        var8++;
                     }
                  }
               }
            }

            var2[2 + var5 * 2] = var8;
            var2[3 + var5 * 2] = waits(var0) >> 10;
            if (++var2[1] >= LOOKS.length) {
               BACK.remove(var1);
               StringBuilder var12 = new StringBuilder();

               for (int var13 = 0; var13 < LOOKS.length; var13++) {
                  var12.append(var13 == 0 ? "" : ", ")
                     .append(LOOKS[var13] / 20)
                     .append(" s: ")
                     .append(var2[2 + var13 * 2])
                     .append(" / ")
                     .append(var2[3 + var13 * 2])
                     .append(" KB");
               }

               FLPV.LOGGER
                  .info(
                     "[FP-VIEW] {} came back after a death: of {} chunks of the view not here / waiting in the net: {}; ping {} ms",
                     new Object[]{var0.getGameProfile().getName(), var7, var12, var0.latency}
                  );
            }
         }
      }
   }

   private static long waits(ServerPlayer var0) {
      try {
         ChannelOutboundBuffer var1 = var0.connection.connection.channel().unsafe().outboundBuffer();
         return var1 == null ? 0L : var1.totalPendingWriteBytes();
      } catch (Throwable var2) {
         return 0L;
      }
   }

   public static void forget(UUID var0) {
      WAITING.remove(var0);
      BACK.remove(var0);
   }
}
