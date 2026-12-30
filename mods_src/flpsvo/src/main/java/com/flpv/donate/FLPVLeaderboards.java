package com.flpv.donate;

import com.flpv.apps.FLPVPlayerIds;
import com.flpv.leaderboard.FLPVGifts;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVUserDataManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.ToLongFunction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVLeaderboards {
   public static final int TOP = 25;
   private static final long CACHE_MS = 20000L;
   public static final String[] BOARDS = new String[]{"online", "dollars", "coins"};
   private static List<FLPVLeaderboards.Row> cache = List.of();
   private static long builtAt;

   private FLPVLeaderboards() {
   }

   private static ToLongFunction<FLPVLeaderboards.Row> metric(int var0) {
      return switch (var0) {
         case 0 -> FLPVLeaderboards.Row::playSeconds;
         case 1 -> FLPVLeaderboards.Row::dollars;
         default -> FLPVLeaderboards.Row::coins;
      };
   }

   static List<FLPVLeaderboards.Row> table(MinecraftServer var0, long var1) {
      synchronized (FLPVLeaderboards.class) {
         if (var1 - builtAt < 20000L && !cache.isEmpty()) {
            return cache;
         }
      }

      ArrayList var14 = new ArrayList();

      for (Entry var5 : FLPVUserDataManager.knownPlayers().entrySet()) {
         FLPVUserDataManager.UserData var6 = FLPVUserDataManager.cachedUserData((String)var5.getValue());
         if (var6 != null) {
            ServerPlayer var7 = var0 == null ? null : var0.getPlayerList().getPlayer((UUID)var5.getKey());
            String var8 = var7 != null ? var7.getGameProfile().getName() : FLPVPlayerIds.nameOf((UUID)var5.getKey());
            if (var8 == null || var8.isBlank()) {
               var8 = (String)var5.getValue();
            }

            long var9 = var6.playtimeSeconds;
            if (var7 != null) {
               var9 += FLPVServerEvents.PLAYTIME_TICKS.getOrDefault(var5.getKey(), 0) / 20;
            }

            var14.add(new FLPVLeaderboards.Row((UUID)var5.getKey(), var8, var7 != null, var9, FLPVGifts.own((UUID)var5.getKey(), var6.dollars), var6.coins));
         }
      }

      synchronized (FLPVLeaderboards.class) {
         cache = var14;
         builtAt = var1;
         return var14;
      }
   }

   public static List<FLPVLeaderboards.Row> top(List<FLPVLeaderboards.Row> var0, int var1, int var2) {
      ToLongFunction<FLPVLeaderboards.Row> var3 = metric(var1);
      ArrayList<FLPVLeaderboards.Row> var4 = new ArrayList<>();

      for (FLPVLeaderboards.Row var6 : var0) {
         if (var3.applyAsLong(var6) > 0L) {
            var4.add(var6);
         }
      }

      var4.sort(Comparator.comparingLong(var3).reversed().thenComparing(FLPVLeaderboards.Row::name, String.CASE_INSENSITIVE_ORDER));
      return var4.size() <= var2 ? var4 : new ArrayList<>(var4.subList(0, var2));
   }

   public static int place(List<FLPVLeaderboards.Row> var0, int var1, UUID var2) {
      ToLongFunction<FLPVLeaderboards.Row> var3 = metric(var1);
      FLPVLeaderboards.Row var4 = null;

      for (FLPVLeaderboards.Row var6 : var0) {
         if (var6.id().equals(var2)) {
            var4 = var6;
         }
      }

      if (var4 != null && var3.applyAsLong(var4) > 0L) {
         int var12 = 0;

         for (FLPVLeaderboards.Row var7 : var0) {
            long var8 = var3.applyAsLong(var7);
            long var10 = var3.applyAsLong(var4);
            if (var8 > var10 || var8 == var10 && var7.name().compareToIgnoreCase(var4.name()) < 0) {
               var12++;
            }
         }

         return var12 + 1;
      } else {
         return 0;
      }
   }

   public static void write(ServerPlayer var0, FriendlyByteBuf var1, long var2) {
      List<FLPVLeaderboards.Row> var4 = table(var0.getServer(), var2);
      var1.writeVarInt(var4.size());

      for (int var5 = 0; var5 < BOARDS.length; var5++) {
         List<FLPVLeaderboards.Row> var6 = top(var4, var5, 25);
         ToLongFunction<FLPVLeaderboards.Row> var7 = metric(var5);
         var1.writeVarInt(var6.size());

         for (FLPVLeaderboards.Row var9 : var6) {
            var1.writeUtf(var9.name(), 32);
            var1.writeBoolean(var9.online());
            var1.writeLong(var7.applyAsLong(var9));
         }

         var1.writeVarInt(place(var4, var5, var0.getUUID()));
      }

      for (int var10 = 0; var10 < BOARDS.length; var10++) {
         long var11 = 0L;

         for (FLPVLeaderboards.Row var13 : var4) {
            if (var13.id().equals(var0.getUUID())) {
               var11 = metric(var10).applyAsLong(var13);
            }
         }

         var1.writeLong(var11);
      }
   }

   public static void resetForTests() {
      synchronized (FLPVLeaderboards.class) {
         cache = List.of();
         builtAt = 0L;
      }
   }

   public record Row(UUID id, String name, boolean online, long playSeconds, long dollars, long coins) {
   }
}
