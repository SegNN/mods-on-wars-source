package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.couple.FLPVCarry;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.economy.FLPVOreNodes;
import com.flpv.haul.FLPVHaul;
import com.flpv.ugon.FLPVUgonka;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVBusyGuard {
   private static boolean registered;

   private FLPVBusyGuard() {
   }

   public static boolean busy(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else if (var0.isPassenger()) {
         return true;
      } else {
         UUID var1 = var0.getUUID();
         if (FLPVCarry.busy(var1)) {
            return true;
         } else {
            try {
               if (FLPVHaul.carriedBy(var0) != null) {
                  return true;
               }

               if (FLPVHaul.hackActive(var1)) {
                  return true;
               }

               if (FLPVUgonka.pickActive(var1)) {
                  return true;
               }

               if (FLPVOreNodes.miningActive(var1)) {
                  return true;
               }

               if (FLPVFactoryPlant.machineActive(var1)) {
                  return true;
               }
            } catch (Throwable var3) {
            }

            return false;
         }
      }
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      if (!registered) {
         registered = true;
         register(
            "io.github.kosmx.emotes.api.events.server.ServerEmoteEvents",
            "io.github.kosmx.emotes.api.events.server.ServerEmoteEvents$EmoteVerifier",
            var0x -> {
               MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
               ServerPlayer var2 = var1 == null ? null : var1.getPlayerList().getPlayer(var0x);
               return busy(var2);
            }
         );
      }
   }

   public static boolean register(String var0, String var1, Predicate<UUID> var2) {
      try {
         Class var3 = Class.forName(var0);
         Class var4 = Class.forName(var1);
         Object var5 = var3.getField("EMOTE_VERIFICATION").get(null);
         Class var6 = Class.forName("dev.kosmx.playerAnim.core.impl.event.EventResult");
         Object var7 = var6.getField("FAIL").get(null);
         Object var8 = var6.getField("PASS").get(null);
         Object var9 = Proxy.newProxyInstance(var4.getClassLoader(), new Class[]{var4}, (var3x, var4x, var5x) -> {
            String var6x = var4x.getName();
            if ("verify".equals(var6x) && var5x != null && var5x.length == 2 && var5x[1] instanceof UUID var7x) {
               try {
                  return var2.test(var7x) ? var7 : var8;
               } catch (Throwable var9x) {
                  return var8;
               }
            } else if (!"equals".equals(var6x)) {
               if ("hashCode".equals(var6x)) {
                  return System.identityHashCode(var3x);
               } else {
                  return "toString".equals(var6x) ? "FLPVBusyGuard verifier" : var8;
               }
            } else {
               return var5x != null && var3x == var5x[0];
            }
         });
         var5.getClass().getMethod("register", Object.class).invoke(var5, var9);
         FLPV.LOGGER.info("Emotecraft: the emotes of busy players are refused ({})", var0.substring(var0.lastIndexOf(46) + 1));
         return true;
      } catch (ClassNotFoundException var10) {
         return false;
      } catch (Throwable var11) {
         FLPV.LOGGER.warn("Emotecraft: the verifier could not be registered: {}", var11.toString());
         return false;
      }
   }
}
