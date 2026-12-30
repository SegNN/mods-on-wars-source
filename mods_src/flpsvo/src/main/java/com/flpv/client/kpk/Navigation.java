package com.flpv.client.kpk;

import com.flpv.client.hud.PathMark;
import java.util.ArrayList;
import net.minecraft.network.FriendlyByteBuf;

public final class Navigation {
   public static final double ARRIVAL = 20.0;
   private static final double AT_NPC = 4.5;
   private static final double AT_POINT = 8.0;
   private static volatile Navigation.Target target;

   private Navigation() {
   }

   public static Navigation.Target target() {
      Navigation.Target var0 = target;
      if (var0 != null && System.currentTimeMillis() > var0.until()) {
         target = null;
         return null;
      } else if (var0 != null && !marked(var0)) {
         target = null;
         return null;
      } else {
         return var0;
      }
   }

   private static boolean marked(Navigation.Target var0) {
      for (MapMarkers.Marker var2 : MapMarkers.all()) {
         if (var0.label().equals(var2.label()) && Math.abs(var2.x() - var0.x()) < 1.0 && Math.abs(var2.z() - var0.z()) < 1.0) {
            return true;
         }
      }

      return false;
   }

   public static void set(String var0, double var1, double var3, int var5) {
      put(MapMarkers.Type.POINT, var0, var1, var3, var5, Double.NaN, 20.0);
   }

   static void go(String var0, double var1, double var3, double var5, boolean var7, boolean var8) {
      cancel();
      put(var7 ? MapMarkers.Type.VEHICLE : MapMarkers.Type.POINT, var0, var1, var5, 10800, var3, !var7 && (var3 == var3 || var8) ? (var8 ? 20.0 : 4.5) : 8.0);
   }

   static void cancel() {
      Navigation.Target var0 = target;
      target = null;
      if (var0 != null) {
         for (MapMarkers.Marker var2 : new ArrayList<>(MapMarkers.all())) {
            if (var0.label().equals(var2.label())) {
               MapMarkers.remove(var2);
            }
         }
      }
   }

   public static void setVehicle(String var0, double var1, double var3, int var5) {
      put(MapMarkers.Type.VEHICLE, var0, var1, var3, var5, Double.NaN, 8.0);
   }

   private static void put(MapMarkers.Type var0, String var1, double var2, double var4, int var6, double var7, double var9) {
      for (MapMarkers.Marker var12 : new ArrayList<>(MapMarkers.all())) {
         if (var1.equals(var12.label())) {
            MapMarkers.remove(var12);
         }
      }

      MapMarkers.add(var0, var2, var4, var1, Math.max(10, var6) * 1000L);
      target = new Navigation.Target(var1, var2, var4, System.currentTimeMillis() + Math.max(10, var6) * 1000L, var0 == MapMarkers.Type.VEHICLE, var7, var9);
   }

   public static void clear() {
      target = null;
   }

   public static String checkArrival(double var0, double var2, double var4) {
      String var6 = "";
      Navigation.Target var7 = target();
      if (var7 != null && Math.hypot(var7.x() - var0, var7.z() - var4) <= var7.near() && !(Math.abs(var7.y() - var2) > 6.0)) {
         var6 = var7.label();

         for (MapMarkers.Marker var9 : new ArrayList<>(MapMarkers.all())) {
            if (var7.label().equals(var9.label())) {
               MapMarkers.remove(var9);
            }
         }

         var7 = null;
         target = null;
      }

      for (MapMarkers.Marker var11 : new ArrayList<>(MapMarkers.all())) {
         if (var11.type() == MapMarkers.Type.VEHICLE
            && (var7 == null || !var7.label().equals(var11.label()))
            && Math.hypot(var11.x() - var0, var11.z() - var4) <= 20.0) {
            MapMarkers.remove(var11);
            if (var6.isEmpty()) {
               var6 = var11.label();
            }
         }
      }

      return var6;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         MapRoads.receive(var1);
      }

      if (var0 == 3) {
         NavPlaces.receive(var1);
      }

      if (var0 == 1) {
         String var2 = var1.readUtf(40);
         double var3 = var1.readDouble();
         double var5 = var1.readDouble();
         int var7 = var1.readInt();
         double var8 = var1.isReadable(8) ? var1.readDouble() : Double.NaN;
         if (!var2.startsWith("ЗАДАНИЕ: ") || PathMark.place() == null) {
            put(MapMarkers.Type.POINT, var2, var3, var5, var7, var8, var8 == var8 ? 4.5 : 20.0);
         }
      }
   }

   public record Target(String label, double x, double z, long until, boolean vehicle, double y, double near) {
   }
}
