package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.strike.AreaLoader;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.Terrain;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class NuclearTickets {
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_nuclear", Comparator.naturalOrder());
   private static final TicketType<UUID> SCAR = TicketType.<UUID>create("inbound_nuclear_scar", Comparator.naturalOrder());
   private static final int RADIUS = 1;
   public static final int SABLE_REACH = 2;

   private NuclearTickets() {
   }

   public static boolean neighbourhoodLoaded(ServerLevel var0, ChunkPos var1) {
      return neighbourhoodLoaded(var0, var1, 1);
   }

   public static boolean neighbourhoodLoaded(ServerLevel var0, ChunkPos var1, int var2) {
      for (int var3 = -var2; var3 <= var2; var3++) {
         for (int var4 = -var2; var4 <= var2; var4++) {
            if (!Terrain.ready(var0, var1.x + var3, var1.z + var4)) {
               return false;
            }
         }
      }

      return true;
   }

   @Nullable
   public static LevelChunk inMemory(ServerLevel var0, long var1) {
      return Terrain.inMemory(var0, var1);
   }

   public static boolean aroundLoaded(Level var0, BlockPos var1) {
      for (int var2 = var1.getX() - 2 >> 4; var2 <= var1.getX() + 2 >> 4; var2++) {
         for (int var3 = var1.getZ() - 2 >> 4; var3 <= var1.getZ() + 2 >> 4; var3++) {
            if (!Terrain.ready(var0, var2, var3)) {
               return false;
            }
         }
      }

      return true;
   }

   public static void hold(ServerLevel var0, ChunkPos var1, boolean var2) {
      hold(var0, TYPE, var1, var2);
   }

   static void holdForScar(ServerLevel var0, ChunkPos var1, boolean var2, int var3) {
      hold(var0, SCAR, var1, var2, var3);
   }

   private static void hold(ServerLevel var0, TicketType<UUID> var1, ChunkPos var2, boolean var3) {
      hold(var0, var1, var2, var3, 1);
   }

   private static void hold(ServerLevel var0, TicketType<UUID> var1, ChunkPos var2, boolean var3, int var4) {
      AreaLoader.Area var5 = new AreaLoader.Area(var1, var2, var4, new UUID(0L, var2.toLong()));
      if (var3) {
         StrikeWorld.get(var0).areas().hold(var0, var5);
      } else {
         StrikeWorld.get(var0).areas().release(var0, var5);
      }
   }
}
