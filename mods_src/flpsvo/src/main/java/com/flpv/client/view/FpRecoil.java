package com.flpv.client.view;

import com.tacz.guns.api.event.common.GunFireEvent;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FpRecoil {
   private static final float KICK_PITCH = 1.1F;
   private static final float KICK_ROLL = 0.55F;
   private static final double FADE = 26.0;
   private static double pitch;
   private static double roll;
   private static long last;

   private FpRecoil() {
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void shot(GunFireEvent var0) {
      if (var0.getLogicalSide() == LogicalSide.CLIENT) {
         Minecraft var1 = Minecraft.getInstance();
         if (var0.getShooter() == var1.player && !var1.player.isPassenger()) {
            ru.front.field.client.GunFeel.trigger(var1.player,var0.getGunItemStack());
            float var2 = FpView.kick();
            if (!(var2 <= 0.0F)) {
               decay();
               pitch = Math.min(pitch + 1.1F * var2, 3.0 * var2);
               roll = roll + ru.front.field.client.GunFeel.current().roll() * 0.42F * var2;
               roll = Math.max(-1.5 * var2, Math.min(1.5 * var2, roll));
            }
         }
      }
   }

   private static void decay() {
      long var0 = System.nanoTime();
      double var2 = Math.min(0.25, (var0 - last) / 1.0E9);
      last = var0;
      double var4 = Math.exp(-ru.front.field.client.GunFeel.current().decay() * var2);
      pitch *= var4;
      roll *= var4;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void view(ComputeCameraAngles var0) {
      if (pitch != 0.0 || roll != 0.0) {
         decay();
         if (Math.abs(pitch) < 0.01 && Math.abs(roll) < 0.01) {
            pitch = 0.0;
            roll = 0.0;
         } else {
            Minecraft var1 = Minecraft.getInstance();
            if (var1.player != null && var1.options.getCameraType().isFirstPerson()) {
               var0.setPitch(var0.getPitch() - (float)pitch);
               var0.setRoll(var0.getRoll() + (float)roll);
            }
         }
      }
   }
}
