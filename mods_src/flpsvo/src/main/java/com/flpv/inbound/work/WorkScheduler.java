package com.flpv.inbound.work;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.compat.mc120.ServerTickEvent;
import com.flpv.inbound.grid.Blackouts;
import com.flpv.inbound.nuclear.NuclearStrikes;
import com.flpv.inbound.nuclear.world.NuclearWorld;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.strike.StrikeWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class WorkScheduler {
   static final long BUSY_MS = 2L;
   static final double IMPACT_SHARE_WHEN_SHARED = 0.6666666666666666;
   static final double GRID_SHARE = 0.13333333333333333;
   public static final double PREP_SHARE = 0.26666666666666666;
   private static final long[] OWN = new long[100];
   private static final int REPORT_TICKS = 600;
   private static final long[] WINDOW = new long[10];

   private WorkScheduler() {
   }

   public static long ownNanos(int var0) {
      return OWN[Math.floorMod(var0, OWN.length)];
   }

   public static WorkClock impactClock(MinecraftServer var0) {
      return ModAttachments.get(var0.overworld(), ModAttachments.IMPACT_CLOCK);
   }

   public static WorkClock newImpactClock() {
      return WorkClock.decaying(0.5);
   }

   public static void useImpactClock(MinecraftServer var0, WorkClock var1) {
      ModAttachments.set(var0.overworld(), ModAttachments.IMPACT_CLOCK, var1);
   }

   public static long totalNanos() {
      return ((Integer)InboundConfig.SERVER.workBudgetMs.get()).intValue() * 1000000L;
   }

   public static long gridCapNanos() {
      return (long)(totalNanos() * 0.13333333333333333);
   }

   public static long prepCapNanos() {
      return (long)(totalNanos() * 0.26666666666666666);
   }

   static long impactBudget(long var0, boolean var2) {
      return var2 ? (long)(var0 * 0.6666666666666666) : var0;
   }

   static long nuclearBudget(long var0, long var2, long var4) {
      return remaining(var0, var2 + var4, var0);
   }

   static long remaining(long var0, long var2, long var4) {
      return Math.min(var4, Math.max(0L, var0 - var2));
   }

   static long untilTick(long var0, long var2, long var4) {
      return Math.min(var0, Math.max(0L, var4 - var2));
   }

   public static void onServerTickPre(ServerTickEvent.Pre var0) {
      MinecraftServer var1 = var0.getServer();
      if (!impactWork(var1)) {
         timing(var1).reserve.clear();
      } else if (!impactClock(var1).isCounting()) {
         timing(var1).begin(var1);
      }
   }

   private static boolean impactWork(MinecraftServer var0) {
      for (ServerLevel var2 : var0.getAllLevels()) {
         if (ModAttachments.has(var2, ModAttachments.STRIKE_WORLD) && !StrikeWorld.get(var2).impacts().isEmpty()) {
            return true;
         }
      }

      return Blackouts.pending(var0) || NuclearStrikes.pending(var0);
   }

   public static void onLevelTickPre(LevelTickEvent.Pre var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         MinecraftServer var3 = var2.getServer();
         ImpactTiming var4 = timing(var3);
         if (var4.active) {
            var4.level(var2);
            if (!var4.earlyVisited) {
               var4.earlyVisited = true;
               WorkClock var5 = impactClock(var3);
               if (!var5.isCounting()) {
                  long var6 = impactBudget(totalNanos(), true);
                  long var8 = var4.reserve.earlyNanos(var6, Util.getNanos(), var3.getNextTickTime());
                  if (var8 > 0L) {
                     var5.start(var8, () -> true, 0L);
                     var4.earlyClock = var5;
                     var4.earlyBudget = var8;
                     workImpacts(levels(var3), var5);
                     var4.earlyUsed = var5.usedThisTickNanos();
                  }
               }
            }
         }
      }
   }

   private static ImpactTiming timing(MinecraftServer var0) {
      return ModAttachments.get(var0.overworld(), ModAttachments.IMPACT_TIMING);
   }

   private static List<ServerLevel> levels(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();
      var0.getAllLevels().forEach(var1::add);
      Collections.rotate(var1, -(var0.getTickCount() % var1.size()));
      return var1;
   }

   private static void workImpacts(List<ServerLevel> var0, WorkClock var1) {
      for (ServerLevel var3 : var0) {
         if (ModAttachments.has(var3, ModAttachments.STRIKE_WORLD)) {
            StrikeWorld.get(var3).workImpacts(var3, var1);
         }
      }
   }

   public static void onServerTick(ServerTickEvent.Post var0) {
      MinecraftServer var1 = var0.getServer();
      List<ServerLevel> var2 = levels(var1);
      long var3 = totalNanos();
      BooleanSupplier var5 = () -> true;
      WorkClock var6 = impactClock(var1);
      long var7 = 2000000L;
      ImpactTiming var9 = timing(var1);
      long var10 = impactBudget(var3, Blackouts.pending(var1) || NuclearStrikes.pending(var1));
      if (var9.active && var9.earlyClock == var6) {
         long var12 = remaining(var10, var6.usedThisTickNanos(), var10);
         var12 = untilTick(var12, Util.getNanos(), var1.getNextTickTime());
         var6.resume(var12, var5, 0L);
         if (var9.earlyUsed <= var9.earlyBudget && var6.usedThisTickNanos() < var10) {
            var6.allowLateStart();
         }
      } else {
         if (!var6.isCounting() && var5.getAsBoolean()) {
            var10 = untilTick(var10, Util.getNanos(), var1.getNextTickTime());
         }

         var6.start(var10, var5, var7);
      }

      workImpacts(var2, var6);

      for (ServerLevel var13 : var2) {
         if (ModAttachments.has(var13, ModAttachments.STRIKE_WORLD)) {
            StrikeWorld.get(var13).endImpactTick(var13);
         }
      }

      WorkClock var18 = NuclearWorld.clock(var1);
      long var19 = (long)(var3 * 0.13333333333333333);
      var18.start(nuclearBudget(var3, var6.usedThisTickNanos(), Blackouts.pending(var1) ? var19 : 0L), var5, var7);
      NuclearStrikes.work(var2, var18);
      WorkClock var15 = Blackouts.clock(var1);
      var15.start(remaining(var3, var6.usedThisTickNanos() + var18.usedThisTickNanos(), var19), var5, var7);
      Blackouts.work(var1, var2, var15);
      OWN[Math.floorMod(var1.getTickCount(), OWN.length)] = var6.usedThisTickNanos() + var18.usedThisTickNanos() + var15.usedThisTickNanos();
      report(var1, var6.usedThisTickNanos(), var18.usedThisTickNanos(), var15.usedThisTickNanos(), var9);
   }

   public static void onServerTickEnd(ServerTickEvent.Post var0) {
      ImpactTiming var1 = timing(var0.getServer());
      if (var1.active) {
         var1.finish(var0.getServer(), ownNanos(var0.getServer().getTickCount()));
      }
   }

   private static void report(MinecraftServer var0, long var1, long var3, long var5, ImpactTiming var7) {
      long var8 = (long)(var0.getAverageTickTime() * 1000000.0F);
      WINDOW[0]++;
      WINDOW[1] = WINDOW[1] + var8;
      WINDOW[2] = Math.max(WINDOW[2], var8);
      WINDOW[3] = WINDOW[3] + var1;
      WINDOW[4] = WINDOW[4] + var3;
      WINDOW[5] = WINDOW[5] + var5;
      long var12 = var7.active ? var7.earlyUsed : 0L;
      if (var7.active && var7.earlyClock != null) {
         WINDOW[6]++;
      }

      WINDOW[7] = WINDOW[7] + var12;
      WINDOW[8] = WINDOW[8] + Math.max(0L, var1 - var12);
      if (var7.active && var7.hasUnloadDebt()) {
         WINDOW[9]++;
      }

      if (WINDOW[0] >= 600L) {
         long var14 = WINDOW[0];
         if (WINDOW[3] + WINDOW[4] + WINDOW[5] > 0L) {
            Inbound.LOG
               .info(
                  "Mod work over 30 s: server tick avg {} ms (max {}), of which mod lanes avg — impacts {}, nuke {}, blackout {} ms; the rest (vanilla, other mods) {} ms; impact early window {}% of ticks, early avg {} ms, late avg {} ms; mandatory unload debt {}% of ticks",
                  new Object[]{
                     ms(WINDOW[1] / var14),
                     ms(WINDOW[2]),
                     ms(WINDOW[3] / var14),
                     ms(WINDOW[4] / var14),
                     ms(WINDOW[5] / var14),
                     ms(Math.max(0L, WINDOW[1] - WINDOW[3] - WINDOW[4] - WINDOW[5]) / var14),
                     percent(WINDOW[6], var14),
                     ms(WINDOW[7] / var14),
                     ms(WINDOW[8] / var14),
                     percent(WINDOW[9], var14)
                  }
               );
         }

         Arrays.fill(WINDOW, 0L);
      }
   }

   private static String ms(long var0) {
      return String.format(Locale.ROOT, "%.1f", var0 / 1000000.0);
   }

   private static String percent(long var0, long var2) {
      return String.format(Locale.ROOT, "%.1f", var0 * 100.0 / var2);
   }

   public static enum Lane {
      IMPACT,
      NUCLEAR,
      GRID;
   }
}
