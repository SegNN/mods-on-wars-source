package com.flpv.breach;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;

final class ClientSuppressedGunshotSilencer {
   private static boolean loggedTacz;
   private static boolean loggedSuperb;

   private ClientSuppressedGunshotSilencer() {
   }

   static boolean shouldMute(SoundInstance var0) {
      if (var0 == null) {
         return false;
      } else {
         ResourceLocation var1 = var0.getLocation();
         String var2 = var1.getPath();
         if ("tacz".equals(var1.getNamespace()) && var2.contains("silence") && var2.contains("3p")) {
            if (!loggedTacz) {
               loggedTacz = true;
               FLPVBreach.LOGGER.info("Muted remote suppressed TaCZ gunshot sound {}", var1);
            }

            return true;
         } else if ("superbwarfare".equals(var1.getNamespace()) && (var2.contains("fire_3p_s") || var2.contains("_far_s") || var2.contains("_veryfar_s"))) {
            if (!loggedSuperb) {
               loggedSuperb = true;
               FLPVBreach.LOGGER.info("Muted remote suppressed Superb Warfare gunshot sound {}", var1);
            }

            return true;
         } else {
            return false;
         }
      }
   }
}
