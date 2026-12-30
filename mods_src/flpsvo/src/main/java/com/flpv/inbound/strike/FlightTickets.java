package com.flpv.inbound.strike;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class FlightTickets {
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_flight", Comparator.naturalOrder());
   public static final int DISTANCE = 4;
   public static final int LOITER_DISTANCE = 6;
   public static final int APPROACH_DISTANCE = 3;
   private static final double APPROACH_STEP = 32.0;
   public static final int APPROACH_LIMIT = 32;
   private static final UUID APPROACH_KEY = UUID.nameUUIDFromBytes("inbound:approach".getBytes(StandardCharsets.UTF_8));

   private FlightTickets() {
   }

   public static List<ChunkPos> approach(List<Vec3> var0, double var1) {
      if (var0.size() < 2) {
         return List.of();
      } else {
         ChunkPos var3 = new ChunkPos(BlockPos.containing((Position)var0.get(0)));
         LinkedHashSet var4 = new LinkedHashSet();
         double var5 = 32.0;
         double var7 = 0.0;

         for (int var9 = 1; var9 < var0.size() && var5 <= var1; var9++) {
            Vec3 var10 = (Vec3)var0.get(var9 - 1);
            Vec3 var11 = (Vec3)var0.get(var9);
            double var12 = var11.x - var10.x;
            double var14 = var11.z - var10.z;

            double var16;
            for (var16 = Math.sqrt(var12 * var12 + var14 * var14); var5 <= var1 && var5 <= var7 + var16; var5 += 32.0) {
               double var18 = (var5 - var7) / var16;
               ChunkPos var20 = new ChunkPos(BlockPos.containing(var10.x + var12 * var18, var10.y, var10.z + var14 * var18));
               if (!var20.equals(var3)) {
                  var4.add(var20);
               }
            }

            var7 += var16;
         }

         return List.copyOf(var4);
      }
   }

   public static boolean watched(ServerLevel var0, Vec3 var1, double var2) {
      double var4 = var0.getServer().getPlayerList().getViewDistance() * 16.0 + var2;

      for (ServerPlayer var7 : var0.players()) {
         double var8 = var7.getX() - var1.x;
         double var10 = var7.getZ() - var1.z;
         if (var8 * var8 + var10 * var10 <= var4 * var4) {
            return true;
         }
      }

      return false;
   }

   public static boolean holdApproach(ServerLevel var0, List<ChunkPos> var1, UUID var2) {
      StrikeWorld var3 = StrikeWorld.get(var0);
      Map<ChunkPos, Set<UUID>> var4 = var3.approach();
      long var5 = var1.stream().filter(var1x -> !var4.containsKey(var1x)).count();
      if (var4.size() + var5 > 32L) {
         return false;
      } else {
         for (ChunkPos var8 : var1) {
            Set<UUID> var9 = var4.computeIfAbsent(var8, var0x -> new HashSet<>());
            if (var9.isEmpty()) {
               var3.areas().hold(var0, approachArea(var8));
            }

            var9.add(var2);
         }

         return true;
      }
   }

   public static void releaseApproach(ServerLevel var0, List<ChunkPos> var1, UUID var2) {
      StrikeWorld var3 = StrikeWorld.get(var0);
      Map var4 = var3.approach();

      for (ChunkPos var6 : var1) {
         Set var7 = (Set)var4.get(var6);
         if (var7 != null && var7.remove(var2) && var7.isEmpty()) {
            var4.remove(var6);
            var3.areas().release(var0, approachArea(var6));
         }
      }
   }

   public static int approachAreas(ServerLevel var0) {
      return StrikeWorld.get(var0).areas().count(TYPE, APPROACH_KEY);
   }

   private static AreaLoader.Area approachArea(ChunkPos var0) {
      return new AreaLoader.Area(TYPE, var0, 3, APPROACH_KEY);
   }

   public static int ticking(ServerLevel var0, UUID var1) {
      return StrikeWorld.get(var0).areas().count(TYPE, var1, true);
   }

   public static int held(ServerLevel var0, UUID var1) {
      StrikeWorld var2 = StrikeWorld.get(var0);
      int var3 = (int)var2.approach().values().stream().filter(var1x -> var1x.contains(var1)).count();
      return var2.areas().count(TYPE, var1) + var3;
   }

   public static void hold(ServerLevel var0, ChunkPos var1, int var2, UUID var3, boolean var4) {
      hold(var0, var1, var2, var3, true, var4);
   }

   public static void hold(ServerLevel var0, ChunkPos var1, int var2, UUID var3, boolean var4, boolean var5) {
      AreaLoader.Area var6 = new AreaLoader.Area(TYPE, var1, var2, var3, var4);
      if (var5) {
         StrikeWorld.get(var0).areas().hold(var0, var6);
      } else {
         StrikeWorld.get(var0).areas().release(var0, var6);
      }
   }
}
