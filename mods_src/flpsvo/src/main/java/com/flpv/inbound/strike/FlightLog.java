package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import org.slf4j.event.Level;

public final class FlightLog {
   private final Map<FlightLog.Key, FlightLog.Group> groups = new LinkedHashMap<>();
   private final int[] totals = new int[FlightLog.Event.values().length];

   public void note(String var1, FlightLog.Event var2, BlockPos var3, boolean var4, int var5) {
      this.note(var1, var2, var3, var4, var5, "");
   }

   public void note(String var1, FlightLog.Event var2, BlockPos var3, boolean var4, int var5, String var6) {
      this.groups.computeIfAbsent(new FlightLog.Key(var1, var2, var4, var6), var0 -> new FlightLog.Group()).add(var3, var5);
      this.totals[var2.ordinal()]++;
   }

   public int total(FlightLog.Event var1) {
      return this.totals[var1.ordinal()];
   }

   List<FlightLog.Line> drain() {
      ArrayList var1 = new ArrayList(this.groups.size());
      this.groups
         .forEach(
            (var1x, var2) -> {
               var1.add(
                  new FlightLog.Line(
                     var1x.event.level,
                     String.format(
                        Locale.ROOT, "Projectiles: %d × %s %s %s%s", var2.count, var1x.weapon, var1x.event.text, var2.where(), switch (var1x.event) {
                           case LOST_GONE, LOST_OUT_OF_REACH -> ", endurance ≤ " + var2.seconds + " s";
                           case EXPIRED, EXPIRED_VIRTUAL -> var1x.targetLost ? " (lost)" : "";
                           case CRASHED -> var1x.detail.isEmpty() ? "" : ", " + var1x.detail;
                           case SHOT_DOWN -> ", damage " + var1x.detail;
                           case REMOVED -> ", by: " + var1x.detail;
                           case INTERCEPTED -> ", " + var1x.detail;
                        }
                     )
                  )
               );
            }
         );
      this.groups.clear();
      return var1;
   }

   void flush() {
      if (!this.groups.isEmpty()) {
         for (FlightLog.Line var2 : this.drain()) {
            Inbound.LOG.atLevel(var2.level()).log(var2.text());
         }
      }
   }

   public static enum Event {
      LOST_GONE(Level.INFO, "lost the target (gone), heading to its last position"),
      LOST_OUT_OF_REACH(Level.INFO, "lost the target (beyond pursuit range), heading to its last position"),
      EXPIRED(Level.INFO, "ran out of endurance and self-destructed, target"),
      EXPIRED_VIRTUAL(Level.WARN, "ran out of endurance off-world and were removed, target"),
      CRASHED(Level.WARN, "crashed before fuze arming at"),
      SHOT_DOWN(Level.WARN, "shot down before fuze arming at"),
      REMOVED(Level.WARN, "removed externally at"),
      INTERCEPTED(Level.INFO, "shot down by a SAM at");

      private final Level level;
      private final String text;

      private Event(Level var3, String var4) {
         this.level = var3;
         this.text = var4;
      }
   }

   private static final class Group {
      int count;
      int seconds;
      int minX = Integer.MAX_VALUE;
      int minY = Integer.MAX_VALUE;
      int minZ = Integer.MAX_VALUE;
      int maxX = Integer.MIN_VALUE;
      int maxY = Integer.MIN_VALUE;
      int maxZ = Integer.MIN_VALUE;

      void add(BlockPos var1, int var2) {
         this.count++;
         this.seconds = Math.max(this.seconds, var2);
         this.minX = Math.min(this.minX, var1.getX());
         this.minY = Math.min(this.minY, var1.getY());
         this.minZ = Math.min(this.minZ, var1.getZ());
         this.maxX = Math.max(this.maxX, var1.getX());
         this.maxY = Math.max(this.maxY, var1.getY());
         this.maxZ = Math.max(this.maxZ, var1.getZ());
      }

      String where() {
         int var1 = (Math.max(this.maxX - this.minX, this.maxZ - this.minZ) + 1) / 2;
         String var2 = Math.floorDiv(this.minX + this.maxX, 2) + " " + Math.floorDiv(this.minY + this.maxY, 2) + " " + Math.floorDiv(this.minZ + this.maxZ, 2);
         return var1 == 0 ? var2 : var2 + " (±" + var1 + ")";
      }
   }

   private record Key(String weapon, FlightLog.Event event, boolean targetLost, String detail) {
   }

   record Line(Level level, String text) {
   }
}
