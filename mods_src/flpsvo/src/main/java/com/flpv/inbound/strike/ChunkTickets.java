package com.flpv.inbound.strike;

import java.util.Comparator;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class ChunkTickets {
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_projectile", Comparator.naturalOrder());
   private static final int DISTANCE = 2;

   private ChunkTickets() {
   }

   public static void hold(ServerLevel var0, UUID var1, long var2, boolean var4) {
      AreaLoader.Area var5 = new AreaLoader.Area(TYPE, new ChunkPos(var2), 2, var1);
      if (var4) {
         StrikeWorld.get(var0).areas().hold(var0, var5);
      } else {
         StrikeWorld.get(var0).areas().release(var0, var5);
      }
   }

   public static int held(ServerLevel var0, UUID var1) {
      return StrikeWorld.get(var0).areas().count(TYPE, var1);
   }

   public static boolean holds(ServerLevel var0, UUID var1, long var2) {
      return StrikeWorld.get(var0).areas().holds(new AreaLoader.Area(TYPE, new ChunkPos(var2), 2, var1));
   }
}
