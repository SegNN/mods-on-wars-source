package com.flpv.client.hud;

import net.minecraft.client.Minecraft;

public final class FLPVTab {
   private static boolean forced;

   private FLPVTab() {
   }

   public static boolean open() {
      if (forced) {
         return true;
      } else {
         Minecraft var0 = Minecraft.getInstance();
         return var0 != null && var0.options != null && var0.options.keyPlayerList.isDown();
      }
   }

   public static void forceForTests(boolean var0) {
      forced = var0;
   }
}
