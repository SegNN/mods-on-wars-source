package com.flpv.apps;

import com.flpv.server.FLPVIgnore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVBubbles {
   public static final String APP = "bub";
   public static final int C_TYPING = 1;
   public static final int S_TYPING = 1;
   public static final int S_SAID = 2;
   private static final double RANGE = 48.0;
   private static final int MAX_TEXT = 80;

   private FLPVBubbles() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         broadcastTyping(var0, var2.readBoolean());
      }
   }

   private static void broadcastTyping(ServerPlayer var0, boolean var1) {
      for (ServerPlayer var3 : var0.serverLevel().players()) {
         if (var3 == var0 || !(var3.distanceToSqr(var0) > 2304.0) && !FLPVIgnore.hides(var3.getUUID(), var0.getUUID())) {
            FLPVApps.send(var3, "bub", 1, var2 -> {
               var2.writeVarInt(var0.getId());
               var2.writeBoolean(var1);
            });
         }
      }
   }

   public static void said(ServerPlayer var0, String var1) {
      String var2 = clean(var1);
      if (var0 != null && !var2.isEmpty()) {
         for (ServerPlayer var4 : var0.serverLevel().players()) {
            if (var4 == var0 || !(var4.distanceToSqr(var0) > 2304.0) && !FLPVIgnore.hides(var4.getUUID(), var0.getUUID())) {
               FLPVApps.send(var4, "bub", 2, var2x -> {
                  var2x.writeVarInt(var0.getId());
                  var2x.writeUtf(var2, 88);
               });
            }
         }

         broadcastTyping(var0, false);
      }
   }

   static String clean(String var0) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var1 = new StringBuilder();

         for (char var5 : var0.toCharArray()) {
            if (var5 != 167 && var5 >= ' ' && var5 != 127) {
               var1.append(var5);
            }
         }

         String var6 = var1.toString().trim().replaceAll("\\s+", " ");
         if (var6.length() > 80) {
            var6 = var6.substring(0, 79) + "…";
         }

         return var6;
      }
   }
}
