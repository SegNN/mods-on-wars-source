package com.flpv.haul;

import com.flpv.apps.FLPVJson;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.org.FLPVOrgs;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVCrateEarnings {
   public static final long WINDOW_MS = 3600000L;
   private static FLPVCrateEarnings.State state;
   private static long clockShift;

   private FLPVCrateEarnings() {
   }

   private static long now() {
      return System.currentTimeMillis() + clockShift;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("crate_earnings.json");
   }

   private static synchronized FLPVCrateEarnings.State state() {
      if (state == null) {
         FLPVCrateEarnings.State var0 = FLPVJson.read(file(), FLPVCrateEarnings.State.class);
         state = var0 == null ? new FLPVCrateEarnings.State() : var0;
         if (state.windows == null) {
            state.windows = new HashMap<>();
         }

         long var1 = now();
         state.windows.values().removeIf(var2 -> var2 == null || var2.length < 2 || var1 - var2[0] >= 3600000L || var2[0] > var1 + 3600000L);
      }

      return state;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), state(), true);
   }

   public static double crateMultiplier(ServerPlayer var0) {
      return var0 == null ? 1.0 : Math.max(1.0, FLPVOrgs.crateMultiplier(var0.getUUID()));
   }

   public static boolean unlimited() {
      return FLPVHaul.config().crateHourlyCap <= 0;
   }

   public static long cap(ServerPlayer var0) {
      return unlimited()
         ? 2305843009213693951L
         : Math.max(
            1L,
            Math.round(
               FLPVHaul.config().crateHourlyCap * crateMultiplier(var0) * FLPVHaul.config().crateRewardFactor * FLPVJobIncome.factor() * earnValueFactor()
            )
         );
   }

   public static double earnValueFactor() {
      FLPVHaul.Config var0 = FLPVHaul.config();
      double var1 = var0.deliverDollars[0];
      double var3 = (double)(var0.deliverMaterials[0] + var0.deliverFactionMaterials[0]) * materialValue();
      return var1 + var3 <= 0.0 ? 1.0 : (var1 * FLPVJobIncome.earnMoney() + var3 * FLPVJobIncome.earnMats()) / (var1 + var3);
   }

   public static int materialValue() {
      return Math.max(1, FLPVHaul.config().materialDollars);
   }

   public static long valueOf(long var0, long var2, long var4) {
      return var0 + (var2 + var4) * materialValue();
   }

   public static synchronized long used(UUID var0) {
      long[] var1 = state().windows.get(var0.toString());
      return var1 != null && now() - var1[0] < 3600000L ? var1[1] : 0L;
   }

   public static synchronized long endsAt(UUID var0) {
      long[] var1 = state().windows.get(var0.toString());
      return var1 != null && now() - var1[0] < 3600000L ? var1[0] + 3600000L : 0L;
   }

   public static synchronized int minutesLeft(UUID var0) {
      long var1 = endsAt(var0);
      return var1 == 0L ? 0 : (int)Math.max(1L, (var1 - now() + 59999L) / 60000L);
   }

   public static long room(ServerPlayer var0) {
      return Math.max(0L, cap(var0) - used(var0.getUUID()));
   }

   public static synchronized void add(UUID var0, long var1) {
      if (var1 > 0L) {
         long var3 = now();
         long[] var5 = state().windows.get(var0.toString());
         if (var5 != null && var3 - var5[0] < 3600000L) {
            var5[1] += var1;
         } else {
            state().windows.put(var0.toString(), new long[]{var3, var1});
         }

         save();
      }
   }

   public static long[] fit(long var0, long var2, long var4, long var6) {
      long var8 = valueOf(var0, var2, var4);
      if (var8 <= var6) {
         return new long[]{var0, var2, var4};
      } else if (var6 <= 0L) {
         return new long[]{0L, 0L, 0L};
      } else {
         long var10 = var2 * var6 / var8;
         long var12 = var4 * var6 / var8;
         long var14 = var6 - (var10 + var12) * materialValue();
         long var16 = Math.min(var0, Math.max(0L, var14));
         return new long[]{var16, var10, var12};
      }
   }

   public static synchronized List<Object[]> active() {
      ArrayList var0 = new ArrayList();
      long var1 = now();

      for (Entry var4 : state().windows.entrySet()) {
         if (var1 - ((long[])var4.getValue())[0] < 3600000L) {
            try {
               var0.add(new Object[]{UUID.fromString((String)var4.getKey()), ((long[])var4.getValue())[1]});
            } catch (IllegalArgumentException var6) {
            }
         }
      }

      return var0;
   }

   public static synchronized boolean reset(UUID var0) {
      boolean var1 = state().windows.remove(var0.toString()) != null;
      if (var1) {
         save();
      }

      return var1;
   }

   public static synchronized void resetForTests() {
      state = new FLPVCrateEarnings.State();
      clockShift = 0L;
      FLPVJson.write(file(), state, true);
      FLPVHaul.config().crateRewardFactor = 1.0;
   }

   public static synchronized void advanceForTests(long var0) {
      clockShift += var0;
   }

   public static synchronized void reloadForTests() {
      FLPVJson.flushForTests();
      state = null;
   }

   private static final class State {
      int version = 1;
      Map<String, long[]> windows = new HashMap<>();
   }
}
