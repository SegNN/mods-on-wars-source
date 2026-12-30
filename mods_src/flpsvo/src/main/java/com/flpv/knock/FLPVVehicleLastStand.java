package com.flpv.knock;

import com.flpv.FLPV;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public final class FLPVVehicleLastStand {
   public static final long WINDOW_MS = 30000L;
   private static final Map<UUID, Long> WOUNDED = new ConcurrentHashMap<>();

   private FLPVVehicleLastStand() {
   }

   public static boolean inVehicle(Player var0) {
      if (var0 == null) {
         return false;
      } else {
         Entity var1 = var0.getVehicle();
         return var1 != null && !(var1 instanceof Player);
      }
   }

   public static boolean onHurt(LivingHurtEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.isSpectator() && !var1.isCreative()) {
         FLPVFriendlyFire.capAlly(var1, var0);
         if (inVehicle(var1) && !FLPVKnockState.isKnocked(var1.getUUID())) {
            float var3 = var1.getHealth() + var1.getAbsorptionAmount();
            if (var0.getAmount() < var3) {
               return true;
            } else {
               if (spareRider(var1)) {
                  var0.setAmount(Math.max(0.0F, var3 - 1.0F));
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean spareRider(ServerPlayer var0) {
      if (var0 != null && inVehicle(var0) && !var0.isSpectator() && !var0.isCreative()) {
         long var1 = System.currentTimeMillis();
         Long var3 = WOUNDED.get(var0.getUUID());
         if (var3 != null && var1 - var3 < 30000L) {
            return false;
         } else {
            WOUNDED.put(var0.getUUID(), var1);
            var0.displayClientMessage(Component.literal("§c§lТЯЖЕЛО РАНЕН §7— ещё одно попадание, и вы погибнете"), true);
            FLPV.LOGGER.info("[FLPV] {} is badly wounded in a vehicle (no knockdown in a seat)", var0.getGameProfile().getName());
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean noKnockdown(ServerPlayer var0) {
      return inVehicle(var0);
   }

   public static void forget(UUID var0) {
      if (var0 != null) {
         WOUNDED.remove(var0);
      }
   }
}
