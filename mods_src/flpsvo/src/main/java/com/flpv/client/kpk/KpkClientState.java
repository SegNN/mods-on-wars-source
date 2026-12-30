package com.flpv.client.kpk;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class KpkClientState {
   private static final Map<Integer, KpkClientState.Use> USES = new ConcurrentHashMap<>();

   private KpkClientState() {
   }

   public static void set(int var0, boolean var1) {
      long var2 = System.nanoTime();
      Entity var4 = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(var0);
      boolean var5 = var4 != null && var4.tickCount > 20;
      boolean var6 = isOpen(var0);
      if (var1) {
         USES.compute(
            var0,
            (var3, var4x) -> (KpkClientState.Use)(var4x != null && var4x.away == 0L ? var4x : new KpkClientState.Use(var5 ? var2 : var2 - 10000000000L, 0L))
         );
         if (var5 && !var6 && var4 != Minecraft.getInstance().player) {
            TabletSounds.other(var4, true);
         }
      } else {
         USES.computeIfPresent(var0, (var3, var4x) -> !var5 ? null : (var4x.away == 0L ? new KpkClientState.Use(var4x.since, var2) : var4x));
         if (var5 && var6 && var4 != Minecraft.getInstance().player) {
            TabletSounds.other(var4, false);
         }

         Minecraft var7 = Minecraft.getInstance();
         if (var7.player != null && var7.player.getId() == var0 && var7.screen instanceof TabletScreen var8) {
            var8.onClose();
         }
      }
   }

   public static boolean isOpen(int var0) {
      KpkClientState.Use var1 = USES.get(var0);
      return var1 != null && var1.away == 0L;
   }

   static TabletBody body(Entity var0, float var1) {
      KpkClientState.Use var2 = USES.isEmpty() ? null : USES.get(var0.getId());
      if (var2 == null) {
         return null;
      } else {
         long var3 = System.nanoTime();
         float var5 = var2.away == 0L ? -1.0F : (float)(var3 - var2.away) / 1.0E9F;
         if (var5 > 0.46F) {
            USES.remove(var0.getId(), var2);
            return null;
         } else {
            return TabletBody.at(var0.getId(), (float)((var2.away == 0L ? var3 : var2.away) - var2.since) / 1.0E9F, var5, var1);
         }
      }
   }

   static boolean none() {
      return USES.isEmpty();
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      USES.clear();
   }

   private record Use(long since, long away) {
   }
}
