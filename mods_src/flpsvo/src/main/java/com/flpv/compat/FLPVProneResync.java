package com.flpv.compat;

import com.flpv.FLPV;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVProneResync {
   private static final long EVERY = 2000000000L;
   private static long last;
   private static Method state;
   private static Method broadcast;
   private static boolean looked;
   private static boolean missing;

   private FLPVProneResync() {
   }

   private static boolean lookUp() {
      if (looked) {
         return !missing;
      } else {
         looked = true;

         try {
            Class var0 = Class.forName("com.locknar.taczammocheck.prone.ProneServer");
            Class var1 = Class.forName("com.locknar.taczammocheck.prone.ProneNetwork");
            Class var2 = Class.forName("com.locknar.taczammocheck.prone.ProneServer$State");
            state = var0.getMethod("state", Player.class);
            broadcast = var1.getMethod("broadcast", ServerPlayer.class, var2);
         } catch (Throwable var3) {
            missing = true;
            FLPV.LOGGER.info("FrontPunch: the prone of locknar_doorkick is not there, no re-send of the lying pose ({})", var3.toString());
         }

         return !missing;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer() != null) {
         long var1 = System.nanoTime();
         if (var1 - last >= 2000000000L && !missing && lookUp()) {
            last = var1;

            try {
               for (ServerPlayer var4 : var0.getServer().getPlayerList().getPlayers()) {
                  Object var5 = state.invoke(null, var4);
                  if (var5 != null) {
                     broadcast.invoke(null, var4, var5);
                  }
               }
            } catch (Throwable var6) {
               missing = true;
               FLPV.LOGGER.warn("FrontPunch: the re-send of the lying pose failed, switched off: {}", var6.toString());
            }
         }
      }
   }
}
