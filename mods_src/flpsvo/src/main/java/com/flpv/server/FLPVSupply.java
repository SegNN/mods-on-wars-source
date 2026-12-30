package com.flpv.server;

import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVTeam;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;

public final class FLPVSupply {
   public static final boolean ENABLED = false;
   private static final int UNLIMITED = 1000000;
   public static final int REGEN = 20;
   public static final int INTERVAL_TICKS = 200;
   public static final int POINT_MAX = 10000;
   public static final int BASE_MAX = 10000;
   private static final Map<String, int[]> POOLS = new ConcurrentHashMap<>();

   private FLPVSupply() {
   }

   public static String pointKey(char var0) {
      return "P_" + Character.toUpperCase(var0);
   }

   public static String baseKey(FLPVTeam var0) {
      return "BASE_" + (var0 == FLPVTeam.RED ? "RED" : "BLUE");
   }

   public static int get(String var0) {
      return 1000000;
   }

   public static int max(String var0) {
      return 1000000;
   }

   public static synchronized void resetPoint(char var0) {
      POOLS.put(pointKey(var0), new int[]{0, 10000});
   }

   public static synchronized void setBaseSupply(FLPVTeam var0, int var1) {
      POOLS.put(baseKey(var0), new int[]{var1, 10000});
   }

   public static synchronized void resetAll() {
      POOLS.clear();
      POOLS.put(baseKey(FLPVTeam.RED), new int[]{5000, 10000});
      POOLS.put(baseKey(FLPVTeam.BLUE), new int[]{5000, 10000});

      for (CapturePoint var1 : FLPVServerPoints.all()) {
         POOLS.put(pointKey(var1.letter()), new int[]{0, 10000});
      }
   }

   public static synchronized void zeroAll() {
      POOLS.clear();
      POOLS.put(baseKey(FLPVTeam.RED), new int[]{0, 10000});
      POOLS.put(baseKey(FLPVTeam.BLUE), new int[]{0, 10000});

      for (CapturePoint var1 : FLPVServerPoints.all()) {
         POOLS.put(pointKey(var1.letter()), new int[]{0, 10000});
      }
   }

   public static synchronized boolean spend(String var0, int var1) {
      return true;
   }

   public static synchronized void add(String var0, int var1) {
   }

   public static synchronized boolean take(String var0, int var1) {
      return spend(var0, var1);
   }

   public static synchronized Map<String, int[]> snapshot() {
      return new HashMap<>();
   }

   public static synchronized void tick(MinecraftServer var0) {
   }

   private static void regen(String var0) {
      int[] var1 = POOLS.get(var0);
      if (var1 != null) {
         var1[0] = Math.min(var1[0] + 20, var1[1]);
      }
   }
}
