package com.flpv.client.kpk;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public final class KpkWeedRoute {
   static final int COLOR = -6561443;
   static final int DONE = -9735552;
   private static volatile List<KpkWeedRoute.Point> points = List.of();

   private KpkWeedRoute() {
   }

   public static List<KpkWeedRoute.Point> points() {
      return points;
   }

   public static void receive(FriendlyByteBuf var0) {
      int var1 = Math.min(64, var0.readVarInt());
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(new KpkWeedRoute.Point(var3, var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readBoolean()));
      }

      points = List.copyOf(var2);
   }

   public static void clear() {
      points = List.of();
   }

   static KpkWeedRoute.Point nearest(double var0, double var2) {
      KpkWeedRoute.Point var4 = null;
      double var5 = Double.MAX_VALUE;

      for (KpkWeedRoute.Point var8 : points) {
         if (!var8.done()) {
            double var9 = (var8.x() - var0) * (var8.x() - var0) + (var8.z() - var2) * (var8.z() - var2);
            if (var9 < var5) {
               var5 = var9;
               var4 = var8;
            }
         }
      }

      return var4;
   }

   static String label(KpkWeedRoute.Point var0) {
      return "Закладка " + (var0.index() + 1);
   }

   public record Point(int index, double x, double y, double z, boolean done) {
   }
}
