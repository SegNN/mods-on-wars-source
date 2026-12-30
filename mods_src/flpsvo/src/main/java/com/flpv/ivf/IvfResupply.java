package com.flpv.ivf;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class IvfResupply {
   public static final long COOLDOWN_MS = 15000L;
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
   public static boolean lastServed;

   private IvfResupply() {
   }

   public static boolean serve(ServerPlayer var0) {
      lastServed = false;
      Entity var1 = IvfFleet.ridden(var0);
      if (var1 == null) {
         return false;
      } else if (IvfFleet.isDestroyed(var1)) {
         var0.sendSystemMessage(Component.literal("§cТехника уничтожена и не подлежит обслуживанию."));
         return true;
      } else {
         long var2 = System.currentTimeMillis();
         Long var4 = LAST.get(var1.getUUID());
         if (var4 != null && var2 - var4 < 15000L) {
            var0.sendSystemMessage(Component.literal("§eТехника только что обслужена, подождите несколько секунд."));
            return true;
         } else {
            LAST.put(var1.getUUID(), var2);
            IvfFleet.resupply(var1);
            lastServed = true;
            var0.sendSystemMessage(Component.literal("§a[Боепитание] Топливо и боезапас техники пополнены."));
            return true;
         }
      }
   }

   public static void resetForTests() {
      LAST.clear();
   }
}
