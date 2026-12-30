package com.flpv.client.kpk;

import net.minecraft.network.FriendlyByteBuf;

public final class KpkWeedDealer {
   static final int COLOR = -6561443;
   private static KpkWeedDealer.State state;

   private KpkWeedDealer() {
   }

   public static KpkWeedDealer.State state() {
      KpkWeedDealer.State var0 = state;
      if (var0 != null && System.currentTimeMillis() >= var0.until()) {
         var0 = null;
         state = null;
      }

      return var0;
   }

   public static void receive(FriendlyByteBuf var0) {
      if (!var0.readBoolean()) {
         state = null;
      } else {
         String var1 = var0.readUtf(8);
         double var2 = var0.readDouble();
         double var4 = var0.readDouble();
         double var6 = var0.readDouble();
         double var8 = var0.readDouble();
         long var10 = var0.readLong();
         state = new KpkWeedDealer.State(var1, var2, var4, var6, var8, System.currentTimeMillis() + var10);
      }
   }

   static String left(KpkWeedDealer.State var0) {
      long var1 = Math.max(0L, (var0.until() - System.currentTimeMillis()) / 60000L);
      return var1 / 60L + ":" + String.format("%02d", var1 % 60L);
   }

   public record State(String code, double minX, double minZ, double maxX, double maxZ, long until) {
   }
}
