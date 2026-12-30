package com.flpv.inbound.nuclear.world;

import com.sun.management.GarbageCollectionNotificationInfo;
import com.sun.management.GcInfo;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.lang.management.MemoryUsage;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.management.Notification;
import javax.management.NotificationEmitter;
import javax.management.NotificationFilter;
import javax.management.openmbean.CompositeData;

final class HeapWatch {
   private static final HeapWatch INSTANCE = new HeapWatch();
   static final double LIMIT = 0.75;
   static final Set<String> MAJOR = Set.of("G1 Old Generation", "PS MarkSweep", "MarkSweepCompact", "ZGC Major Cycles", "ZGC Cycles", "Shenandoah Cycles");
   private final Set<String> oldPools = new HashSet<>();
   private final long limit = (long)(Runtime.getRuntime().maxMemory() * 0.75);
   private volatile long live = -1L;
   private volatile long measured;

   private HeapWatch() {
      for (MemoryPoolMXBean var2 : ManagementFactory.getMemoryPoolMXBeans()) {
         if (var2.getType() == MemoryType.HEAP && var2.isUsageThresholdSupported()) {
            this.oldPools.add(var2.getName());
         }
      }

      if (!this.oldPools.isEmpty()) {
         for (GarbageCollectorMXBean var5 : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (var5 instanceof NotificationEmitter var3 && collects(var5)) {
               var3.addNotificationListener(this::onGc, (NotificationFilter)null, null);
            }
         }
      }
   }

   static HeapWatch get() {
      return INSTANCE;
   }

   private static boolean collects(GarbageCollectorMXBean var0) {
      String var1 = var0.getName();
      return !var1.contains("Concurrent") && !var1.endsWith("Pauses");
   }

   private void onGc(Notification var1, Object var2) {
      if ("com.sun.management.gc.notification".equals(var1.getType())) {
         GarbageCollectionNotificationInfo var3 = GarbageCollectionNotificationInfo.from((CompositeData)var1.getUserData());
         GcInfo var4 = var3.getGcInfo();
         long var5 = reading(var3.getGcName(), var4.getMemoryUsageBeforeGc(), var4.getMemoryUsageAfterGc(), this.oldPools, this.limit);
         if (var5 >= 0L) {
            this.live = var5;
            this.measured++;
         }
      }
   }

   static long reading(String var0, Map<String, MemoryUsage> var1, Map<String, MemoryUsage> var2, Set<String> var3, long var4) {
      long var6 = 0L;
      boolean var8 = false;

      for (String var10 : var3) {
         MemoryUsage var11 = (MemoryUsage)var1.get(var10);
         MemoryUsage var12 = (MemoryUsage)var2.get(var10);
         if (var11 == null || var12 == null) {
            return -1L;
         }

         var6 += var12.getUsed();
         var8 |= var12.getUsed() < var11.getUsed();
      }

      return !var8 && !MAJOR.contains(var0) && var6 <= var4 ? -1L : var6;
   }

   boolean available() {
      return !this.oldPools.isEmpty();
   }

   long limit() {
      return this.limit;
   }

   long measured() {
      if (this.available()) {
         return this.measured;
      } else {
         long var1 = 0L;

         for (GarbageCollectorMXBean var4 : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (collects(var4)) {
               var1 += Math.max(0L, var4.getCollectionCount());
            }
         }

         return var1;
      }
   }

   long live() {
      return this.available() ? this.live : fallbackLive();
   }

   private static long fallbackLive() {
      long var0 = 0L;
      boolean var2 = false;

      for (MemoryPoolMXBean var4 : ManagementFactory.getMemoryPoolMXBeans()) {
         if (var4.getType() == MemoryType.HEAP) {
            MemoryUsage var5 = var4.getCollectionUsage();
            if (var5 != null) {
               var0 += var5.getUsed();
               var2 = true;
            }
         }
      }

      if (var2) {
         return var0;
      } else {
         Runtime var6 = Runtime.getRuntime();
         return var6.totalMemory() - var6.freeMemory();
      }
   }

   static int strikes(int var0, long var1, long var3) {
      return var1 > var3 ? var0 + 1 : 0;
   }

   static final class Tracker {
      private long lastMeasured;
      private int strikes;

      boolean tight() {
         HeapWatch var1 = HeapWatch.get();
         long var2 = var1.measured();
         if (var2 != this.lastMeasured) {
            this.lastMeasured = var2;
            this.strikes = HeapWatch.strikes(this.strikes, var1.live(), var1.limit());
         }

         return this.strikes >= 2;
      }
   }
}
