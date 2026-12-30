package com.flpv.server;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVLoginShield {
   private static final long MS = 10000L;
   private static final Map<UUID, Long> UNTIL = new ConcurrentHashMap<>();

   private FLPVLoginShield() {
   }

   static void begin(ServerPlayer var0) {
      if (!var0.isCreative()) {
         UNTIL.put(var0.getUUID(), System.currentTimeMillis() + 10000L);
      }
   }

   public static boolean active(UUID var0) {
      if (var0 != null && !UNTIL.isEmpty()) {
         Long var1 = UNTIL.get(var0);
         return var1 != null && System.currentTimeMillis() < var1;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent var0) {
      if (!UNTIL.isEmpty() && !var0.getEntity().level().isClientSide) {
         DamageSource var1 = var0.getSource();
         if (!var1.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (active(var0.getEntity().getUUID()) || active(FLPVVehicleTeamFire.attackerId(var1))) {
               var0.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && !UNTIL.isEmpty() && var0.player instanceof ServerPlayer var1) {
         Long var5 = UNTIL.get(var1.getUUID());
         if (var5 != null) {
            long var3 = var5 - System.currentTimeMillis();
            if (var3 > 0L) {
               if (var1.tickCount % 10 == 0) {
                  var1.displayClientMessage(
                     Component.literal("§eЗащита после входа: " + (var3 + 999L) / 1000L + " с. §7Вас не ранить, но и вы не можете стрелять и бить."), true
                  );
               }
            } else {
               UNTIL.remove(var1.getUUID());
               var1.displayClientMessage(Component.literal("§7Защита после входа закончилась."), true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UNTIL.remove(var0.getEntity().getUUID());
   }
}
