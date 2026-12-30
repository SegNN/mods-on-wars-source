package com.flpv.server;

import com.flpv.knock.FLPVKnockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSlowRegen {
   public static final int PERIOD_TICKS = 6000;
   public static final float AMOUNT = 1.0F;
   private static int ticks;

   private FLPVSlowRegen() {
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 6000 == 0) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
               heal(var3);
            }
         }
      }
   }

   public static boolean heal(ServerPlayer var0) {
      if (var0 == null || !var0.isAlive() || var0.isSpectator() || var0.isCreative()) {
         return false;
      } else if (FLPVKnockState.isKnocked(var0.getUUID())) {
         return false;
      } else if (var0.getHealth() >= var0.getMaxHealth()) {
         return false;
      } else {
         var0.heal(1.0F);
         return true;
      }
   }
}
