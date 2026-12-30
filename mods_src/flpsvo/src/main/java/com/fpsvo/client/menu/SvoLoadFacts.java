package com.fpsvo.client.menu;

import java.util.Locale;
import net.minecraft.client.multiplayer.ServerData;

public final class SvoLoadFacts {
   public static String title = "FRONTPOLE";
   public static String under = "";
   public static String name = "";
   public static String who = "";
   public static String day = "";
   public static String build = "";
   private static String serverOf;
   private static String server = "";

   private SvoLoadFacts() {
   }

   public static SvoLoadFacts.Side side() {
      SvoLastSeen.Data var0 = SvoLastSeen.get();
      if (var0.side.equals("ЧВК")) {
         return SvoLoadFacts.Side.PMC;
      } else {
         boolean var1 = var0.side.equals("НАТО");
         return var0.sso ? (var1 ? SvoLoadFacts.Side.SSO_NATO : SvoLoadFacts.Side.SSO_RF) : (var1 ? SvoLoadFacts.Side.NATO : SvoLoadFacts.Side.RF);
      }
   }

   public static void fill() {
      SvoMenuData.Config var0 = SvoMenuData.config();
      title = var0.title != null && !var0.title.isBlank() ? var0.title : "FRONTPOLE";
      under = var0.subtitle == null ? "" : var0.subtitle;
      name = SvoMenuData.accountName();
      who = SvoLastSeen.who();
      String var1 = SvoLastSeen.day();
      day = var1 == null ? "" : var1;
      build = SvoHomeScreen.build();
   }

   public static String server(String var0, ServerData var1) {
      if (var0 == null) {
         return "";
      } else if (var0.equals(serverOf)) {
         return server;
      } else {
         serverOf = var0;
         SvoMenuData.Config var2 = SvoMenuData.config();
         String var3 = var1 != null && var1.name != null ? var1.name.strip() : "";
         if (bare(var0).equals(bare(SvoMenuData.serverAddress()))) {
            var3 = var2.serverName != null && !var2.serverName.isBlank() && !var2.serverName.equalsIgnoreCase(var2.title) ? var2.serverName : "БЕСПЛАТКА";
         } else if (var3.equalsIgnoreCase(var0) || var3.matches("[\\w-]+(\\.[\\w-]+)+(:\\d+)?")) {
            var3 = "";
         }

         return server = var3.toUpperCase(Locale.ROOT);
      }
   }

   private static String bare(String var0) {
      String var1 = var0 == null ? "" : var0.strip().toLowerCase(Locale.ROOT);
      return var1.endsWith(":25565") ? var1.substring(0, var1.length() - 6) : var1;
   }

   public static enum Side {
      RF("РФ"),
      NATO("НАТО"),
      PMC("ЧВК"),
      SSO_RF("ССО"),
      SSO_NATO("ССО");

      public final String org;

      private Side(String var3) {
         this.org = var3;
      }
   }
}
