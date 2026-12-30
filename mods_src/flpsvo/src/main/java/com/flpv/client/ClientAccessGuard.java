package com.flpv.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;

public final class ClientAccessGuard {
   private ClientAccessGuard() {
   }

   public static boolean isBlocked(Screen var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.getClass().getName();
         return var1.endsWith("ModListScreen")
            ? true
            : !FLPVSettingsHide.allowed() && (var0 instanceof PackSelectionScreen || var1.endsWith("ShaderPackScreen"));
      }
   }
}
