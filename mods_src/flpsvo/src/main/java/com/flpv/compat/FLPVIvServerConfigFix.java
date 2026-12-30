package com.flpv.compat;

import com.flpv.FLPV;
import java.lang.reflect.Field;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVIvServerConfigFix {
   private FLPVIvServerConfigFix() {
   }

   @SubscribeEvent
   public static void onAboutToStart(ServerAboutToStartEvent var0) {
      ensure();
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      ensure();
   }

   public static boolean ensure() {
      try {
         Class var0 = Class.forName("minecrafttransportsimulator.systems.ConfigSystem");
         Field var1 = var0.getField("client");
         if (var1.get(null) != null) {
            return false;
         } else {
            Class var2 = Class.forName("minecrafttransportsimulator.jsondefs.JSONConfigClient");
            var1.set(null, var2.getDeclaredConstructor().newInstance());
            FLPV.LOGGER
               .info("[FLPV] Immersive Vehicles had no client config on the server: a default one was created (keeps other mods from crashing the server).");
            return true;
         }
      } catch (NoSuchFieldException | ClassNotFoundException var3) {
         return false;
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("[FLPV] Could not prepare the Immersive Vehicles client config on the server", var4);
         return false;
      }
   }
}
