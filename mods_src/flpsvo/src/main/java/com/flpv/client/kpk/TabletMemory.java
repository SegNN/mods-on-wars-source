package com.flpv.client.kpk;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class TabletMemory {
   static final long KEEP_MS = 30000L;
   private static Object connection;
   private static MenuSection section;
   private static boolean unlocked;
   private static long closedAt;

   private TabletMemory() {
   }

   static void save(MenuSection var0, boolean var1) {
      ClientPacketListener var2 = Minecraft.getInstance().getConnection();
      if (var2 == null) {
         reset();
      } else {
         connection = var2;
         section = var0;
         unlocked = var1 || var0 != null;
         closedAt = System.currentTimeMillis();
      }
   }

   private static boolean valid() {
      ClientPacketListener var0 = Minecraft.getInstance().getConnection();
      return var0 != null && var0 == connection;
   }

   private static boolean fresh() {
      return valid() && section != null && System.currentTimeMillis() - closedAt <= 30000L;
   }

   static MenuSection section() {
      return fresh() ? section : null;
   }

   static boolean unlocked() {
      return fresh() && unlocked;
   }

   public static void reset() {
      connection = null;
      section = null;
      unlocked = false;
   }
}
