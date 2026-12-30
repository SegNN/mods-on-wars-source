package com.flpv.client.view;

import com.flpv.FLPV;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class RideLevel {
   private static final float MOST = 8.0F;
   private static int told;

   private RideLevel() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void level(ComputeCameraAngles var0) {
      if (!(Math.abs(var0.getRoll()) <= 8.0F)) {
         Minecraft var1 = Minecraft.getInstance();
         Entity var2 = var1.player != null && var1.getCameraEntity() == var1.player && var1.options.getCameraType().isFirstPerson() ? var1.player.getVehicle() : null;
         if (var2 != null && var2.getClass().getName().startsWith("ivf.forge.vehicle.")) {
            float var3 = roll(var0.getCamera().getLookVector(), var0.getCamera().getUpVector());
            float var4 = Mth.wrapDegrees(var0.getRoll() - var3);
            if (!(Math.abs(var4) <= 8.0F)) {
               var0.setRoll(var3);
               if (told++ % 600 == 0) {
                  FLPV.LOGGER
                     .warn(
                        "The view in {} was turned by {} degrees by another mod, it is held level (its own {})",
                        new Object[]{var2.getType().toShortString(), Math.round(var4), Math.round(var3)}
                     );
               }
            }
         }
      }
   }

   static float roll(Vector3f var0, Vector3f var1) {
      double var2 = Math.atan2(-var0.x, var0.z);
      double var4 = Math.asin(Mth.clamp(-var0.y, -1.0F, 1.0F));
      double var6 = Math.sin(var2);
      double var8 = Math.cos(var2);
      return (float)Math.toDegrees(Math.atan2(-(var1.x * var8 + var1.z * var6), var1.y * Math.cos(var4) - (var1.x * var6 - var1.z * var8) * Math.sin(var4)));
   }
}
