package com.flpv.inbound.client;

import com.flpv.inbound.Inbound;
import net.minecraft.client.multiplayer.ClientLevel;

final class LssVoxyWatch {
   private LssVoxyWatch() {
   }

   static void subscribe() {
      try {
         LssApiBridge.register((var0, var1x, var2, var3, var4) -> VoxyIngest.overwritten((ClientLevel)var0, var2, var3));
      } catch (ReflectiveOperationException | LinkageError var1) {
         Inbound.LOG.warn("LOD Server Support: its API differs ({}) — a far chunk it overwrites in Voxy stays as on the server's disk", var1.toString());
      }
   }
}
