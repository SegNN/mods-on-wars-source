package com.flpv.kpz;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCuffLadder {
   public static final int GRACE_TICKS = 12;
   public static final int CUFF_SLOWNESS_MIN_AMPLIFIER = 10;
   public static final double CLIMB_SPEED = 0.2;
   private static final Map<UUID, Integer> LAST_ON_LADDER = new ConcurrentHashMap<>();

   private FLPVCuffLadder() {
   }

   public static boolean climbing(ServerPlayer var0) {
      if (var0 != null && var0.server != null) {
         int var1 = var0.server.getTickCount();
         if (var0.onClimbable()) {
            LAST_ON_LADDER.put(var0.getUUID(), var1);
            return true;
         } else {
            Integer var2 = LAST_ON_LADDER.get(var0.getUUID());
            if (var2 == null) {
               return false;
            } else if (var1 - var2 <= 12 && var1 >= var2) {
               return true;
            } else {
               LAST_ON_LADDER.remove(var0.getUUID());
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean release(ServerPlayer var0) {
      MobEffectInstance var1 = var0.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
      if (var1 != null && var1.getAmplifier() >= 10) {
         var0.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
         return true;
      } else {
         return false;
      }
   }

   public static boolean escortClimb(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && var0.onClimbable()) {
         if (var1.getY() <= var0.getY() + 0.6) {
            return false;
         } else {
            double var2 = var1.getX() - var0.getX();
            double var4 = var1.getZ() - var0.getZ();
            double var6 = Math.hypot(var2, var4);
            double var8 = var6 < 0.001 ? 0.0 : Math.min(0.08, var6 * 0.25) / var6;
            var0.setDeltaMovement(var2 * var8, 0.2, var4 * var8);
            var0.hurtMarked = true;
            return true;
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         UUID var3 = var1.getUUID();
         if (FLPVKpz.isCuffed(var3) && !FLPVKpz.isJailed(var3)) {
            if (climbing(var1)) {
               release(var1);
            }
         } else {
            LAST_ON_LADDER.remove(var3);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      LAST_ON_LADDER.remove(var0.getEntity().getUUID());
   }

   public static void resetForTests() {
      LAST_ON_LADDER.clear();
   }
}
