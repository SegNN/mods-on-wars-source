package com.flpv.inbound.client.replay;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.FlashbackReplay;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

public final class Replay {
   private static final int NO_MARKERS = 600;
   private static final Replay.Markers MARKERS = new Replay.Markers();
   private static final List<Replay.Pending> PENDING = new ArrayList<>();
   private static final Map<String, int[]> COUNTS = new LinkedHashMap<>();
   private static int waited;
   private static boolean warned;

   private Replay() {
   }

   public static void event(String var0, BooleanConsumer var1) {
      if (!active()) {
         var1.accept(true);
      } else {
         PENDING.add(new Replay.Pending(var0, var1));
      }
   }

   public static void marker(int var0, boolean var1, Runnable var2) {
      Replay.Markers.Verdict var3 = MARKERS.next(var0, var1);
      if (var3 == Replay.Markers.Verdict.SETTLED) {
         var2.run();
      }

      flush(var3 == Replay.Markers.Verdict.LIVE);
   }

   public static void tick() {
      if (!PENDING.isEmpty()) {
         if (!active()) {
            flush(true);
         } else if (MARKERS.count == 0L && ++waited > 600) {
            if (!warned) {
               warned = true;
               Inbound.LOG.warn("Flashback: no replay server markers for {} ticks — replay events play as live", 600);
            }

            flush(true);
         }
      }
   }

   public static void reset() {
      PENDING.clear();
      MARKERS.reset();
      waited = 0;
   }

   public static boolean active() {
      return FlashbackReplay.isReplay(Minecraft.getInstance().getSingleplayerServer());
   }

   public static long markers() {
      return MARKERS.count;
   }

   public static boolean steady() {
      return MARKERS.steady();
   }

   public static Map<String, int[]> counts() {
      LinkedHashMap var0 = new LinkedHashMap();
      COUNTS.forEach((var1, var2) -> var0.put(var1, (int[])var2.clone()));
      return var0;
   }

   private static void flush(boolean var0) {
      waited = 0;
      if (!PENDING.isEmpty()) {
         ArrayList<Replay.Pending> var1 = new ArrayList<>(PENDING);
         PENDING.clear();

         for (Replay.Pending var3 : var1) {
            COUNTS.computeIfAbsent(var3.kind, var0x -> new int[2])[var0 ? 0 : 1]++;
            var3.action.accept(var0);
         }
      }
   }

   static final class Markers {
      static final int STEP = 20;
      static final int SETTLE = 2;
      private int streak;
      private int place;
      long count;

      Replay.Markers.Verdict next(int var1, boolean var2) {
         int var3 = var1 - this.place;
         boolean var4 = this.count > 0L && !var2 && var3 >= 0 && var3 <= 20;
         this.streak = var4 ? Math.min(this.streak + 1, 3) : 0;
         this.place = var1;
         this.count++;
         return this.streak > 2 ? Replay.Markers.Verdict.LIVE : (this.streak == 1 ? Replay.Markers.Verdict.SETTLED : Replay.Markers.Verdict.PAST);
      }

      boolean steady() {
         return this.streak >= 2;
      }

      void reset() {
         this.streak = 0;
         this.count = 0L;
      }

      static enum Verdict {
         LIVE,
         PAST,
         SETTLED;
      }
   }

   private record Pending(String kind, BooleanConsumer action) {
   }
}
