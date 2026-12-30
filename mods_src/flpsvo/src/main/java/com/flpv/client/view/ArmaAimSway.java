package com.flpv.client.view;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ArmaAimSway {
   private static final double BASE = 0.05;
   private static double fatigue;
   private static double lastYaw;
   private static double lastPitch;
   private static double breathing;
   private static long lastNanos;

   private ArmaAimSway() {
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         ArmaGunHands.frame++;
         Minecraft var1 = Minecraft.getInstance();
         LocalPlayer var2 = var1.player;
         long var3 = System.nanoTime();
         double var5 = lastNanos == 0L ? 0.0 : Math.min(0.1, (var3 - lastNanos) / 1.0E9);
         lastNanos = var3;
         if (var2 != null && !var1.isPaused()) {
            fatigue = var2.isSprinting() ? Math.min(1.0, fatigue + var5 / 3.0) : Math.max(0.0, fatigue - var5 / 6.0);
            float var7 = 0.0F;
            float var8 = 1.0F;
            if (!var2.isPassenger() && IGun.mainhandHoldGun(var2)) {
               IClientPlayerGunOperator var9 = IClientPlayerGunOperator.fromLocalPlayer(var2);
               if (var9 != null) {
                  var7 = var9.getClientAimingProgress(var0.renderTickTime);
               }

               if (var7 > 0.0F && var2.getMainHandItem().getItem() instanceof IGun var10) {
                  var8 = Math.max(1.0F, var10.getAimingZoom(var2.getMainHandItem()));
               }
            }

            double var17 = var3 / 1.0E9;
            double var18 = 0.05 * var7 * (!var2.isVisuallyCrawling() && !var2.isSwimming() ? (var2.isCrouching() ? 0.6 : 1.0) : 0.35) * (1.0 + 1.5 * fatigue) / Math.sqrt(var8);
            breathing = (breathing + var5 * Math.PI / 2.0 * (1.0 + 0.8 * fatigue)) % (Math.PI * 2);
            double var13 = var18 * (0.55 * Math.sin(var17 * 0.83) + 0.25 * Math.sin(var17 * 1.1 + 1.3) + 0.25 * Math.sin(breathing + 0.5));
            double var15 = var18 * (0.9 * Math.sin(breathing) + 0.3 * Math.sin(var17 * 1.37 + 2.2));
            if (var7 > 0.0F || lastYaw != 0.0 || lastPitch != 0.0) {
               var2.turn((var13 - lastYaw) / 0.15, (var15 - lastPitch) / 0.15);
            }

            lastYaw = var13;
            lastPitch = var15;
         }
      }
   }
}
