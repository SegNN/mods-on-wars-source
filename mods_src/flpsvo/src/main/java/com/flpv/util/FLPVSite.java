package com.flpv.util;

public final class FLPVSite {
   public static final String HOST = "frontpole.ru";
   public static final String URL = "https://frontpole.ru";
   private static final String OLD = "https://frontpolemc.store";

   private FLPVSite() {
   }

   public static String fix(String var0) {
      return var0 != null && var0.startsWith("https://frontpolemc.store")
         ? "https://frontpole.ru" + var0.substring("https://frontpolemc.store".length())
         : var0;
   }
}
