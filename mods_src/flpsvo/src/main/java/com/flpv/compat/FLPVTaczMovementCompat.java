package com.flpv.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import ru.liko.tacz_mechanics.movement.PlayerState;
import ru.liko.tacz_mechanics.movement.client.MovementClientHandler;

public final class FLPVTaczMovementCompat {
   private static long forwardHoldStartTime = 0L;
   private static long leanCooldownUntil = 0L;

   private FLPVTaczMovementCompat() {
   }

   public static void handleMovementInput(Input var0) {
      if (var0 != null) {
         try {
            PlayerState var1 = MovementClientHandler.getClientState();
            if (var1 == null) {
               return;
            }

            long var2 = System.currentTimeMillis();
            if (var2 < leanCooldownUntil) {
               if (var1.getProbe() != 0) {
                  var1.resetProbe();
               }

               return;
            }

            boolean var4 = var1.getProbe() != 0 || Math.abs(var1.getProbeOffset()) > 0.05F;
            if (!var4) {
               forwardHoldStartTime = 0L;
               return;
            }

            boolean var5 = var0.up || var0.forwardImpulse > 0.0F || Minecraft.getInstance().options.keyUp.isDown();
            boolean var6 = var0.down || var0.forwardImpulse < 0.0F || Minecraft.getInstance().options.keyDown.isDown();
            if (var6 || var0.down || var0.forwardImpulse < 0.0F) {
               var0.down = false;
               if (var0.forwardImpulse < 0.0F) {
                  var0.forwardImpulse = 0.0F;
               }
            }

            if (var5) {
               if (forwardHoldStartTime == 0L) {
                  forwardHoldStartTime = var2;
               }

               if (var2 - forwardHoldStartTime >= 1000L) {
                  var1.resetProbe();
                  leanCooldownUntil = var2 + 1000L;
                  forwardHoldStartTime = 0L;
               } else {
                  var0.up = false;
                  if (var0.forwardImpulse > 0.0F) {
                     var0.forwardImpulse = 0.0F;
                  }
               }
            } else {
               forwardHoldStartTime = 0L;
            }
         } catch (Throwable var7) {
         }
      }
   }

   public static void blockLean() {
      try {
         PlayerState var0 = MovementClientHandler.getClientState();
         if (var0 != null && (var0.getProbe() != 0 || Math.abs(var0.getProbeOffset()) > 0.0F)) {
            var0.resetProbe();
         }
      } catch (Throwable var1) {
      }
   }

   public static void onClientTick() {
      try {
         long var0 = System.currentTimeMillis();
         if (var0 < leanCooldownUntil) {
            PlayerState var2 = MovementClientHandler.getClientState();
            if (var2 != null && var2.getProbe() != 0) {
               var2.resetProbe();
            }
         }
      } catch (Throwable var3) {
      }
   }
}
