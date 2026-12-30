package com.flpv.client;

import com.flpv.FLPV;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

public final class FLPVDefaultServers {
   private static final String[][] DEFAULTS = new String[][]{
      {"FrontPole — МСК прокси", "playru.frontpole.ru"}, {"FrontPole — аникаст (международный)", "play.frontpole.ru"}
   };

   private FLPVDefaultServers() {
   }

   public static void ensure() {
      try {
         Minecraft var0 = Minecraft.getInstance();
         if (var0 == null) {
            return;
         }

         ServerList var1 = new ServerList(var0);
         var1.load();
         boolean var2 = false;

         for (int var3 = DEFAULTS.length - 1; var3 >= 0; var3--) {
            if (!contains(var1, DEFAULTS[var3][1])) {
               var1.add(new ServerData(DEFAULTS[var3][0], DEFAULTS[var3][1], false), false);

               for (int var4 = var1.size() - 1; var4 > 0; var4--) {
                  var1.swap(var4, var4 - 1);
               }

               var2 = true;
            }
         }

         if (var2) {
            var1.save();
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("FLPV: the default server list was not written", var5);
      }
   }

   private static boolean contains(ServerList var0, String var1) {
      for (int var2 = 0; var2 < var0.size(); var2++) {
         ServerData var3 = var0.get(var2);
         if (var3 != null && var3.ip != null && stripDefaultPort(var3.ip.trim().toLowerCase(Locale.ROOT)).equals(var1)) {
            return true;
         }
      }

      return false;
   }

   private static String stripDefaultPort(String var0) {
      return var0.endsWith(":25565") ? var0.substring(0, var0.length() - 6) : var0;
   }
}
