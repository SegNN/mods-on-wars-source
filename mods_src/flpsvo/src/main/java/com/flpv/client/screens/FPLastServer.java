package com.flpv.client.screens;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class FPLastServer {
   private static volatile ServerData data;
   private static volatile String address;

   private FPLastServer() {
   }

   public static void remember(ServerAddress var0, ServerData var1) {
      String var2 = var1 != null && var1.ip != null && !var1.ip.isBlank()
         ? var1.ip
         : (var0 == null ? null : (var0.getPort() == 25565 ? var0.getHost() : var0.getHost() + ":" + var0.getPort()));
      if (var2 != null) {
         address = var2;
         data = var1 != null ? var1 : new ServerData(var2, var2, false);
      }
   }

   public static ServerData data() {
      return data;
   }

   public static String address() {
      return address;
   }

   public static String label() {
      ServerData var0 = data;
      if (var0 == null) {
         return null;
      } else {
         return var0.name != null && !var0.name.isBlank() && !var0.name.equals(var0.ip) ? var0.name : var0.ip;
      }
   }
}
