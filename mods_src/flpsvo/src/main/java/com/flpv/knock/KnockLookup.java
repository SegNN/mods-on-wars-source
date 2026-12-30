package com.flpv.knock;

import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;

public final class KnockLookup {
   private static volatile Method clientKnocked;
   private static volatile boolean clientMissing;

   private KnockLookup() {
   }

   public static boolean knocked(Player var0) {
      UUID var1 = var0.getUUID();
      if (!var0.level().isClientSide()) {
         return FLPVKnockState.isKnocked(var1);
      } else {
         Method var2 = clientKnocked;
         if (var2 == null) {
            if (clientMissing) {
               return false;
            }

            try {
               var2 = Class.forName("com.flpv.client.FLPVClientData").getMethod("isKnocked", UUID.class);
               clientKnocked = var2;
            } catch (Throwable var5) {
               clientMissing = true;
               return false;
            }
         }

         try {
            return (Boolean)var2.invoke(null, var1);
         } catch (Throwable var4) {
            return false;
         }
      }
   }
}
