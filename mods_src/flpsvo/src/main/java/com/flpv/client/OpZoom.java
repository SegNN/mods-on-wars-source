package com.flpv.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class OpZoom {
   public static final KeyMapping KEY = new KeyMapping("key.flpv.op_zoom", KeyConflictContext.IN_GAME, Type.KEYSYM, 76, "key.categories.flpv");
   private static final float START = 3.0F;
   private static final float MIN = 1.5F;
   private static final float MAX = 50.0F;
   private static float level = 3.0F;
   private static float shown = 1.0F;
   private static long frameAt;

   private OpZoom() {
   }

   public static boolean allowed() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player != null && (var0.hasSingleplayerServer() || var0.player.hasPermissions(2));
   }

   private static boolean held() {
      return KEY.isDown() && Minecraft.getInstance().screen == null && allowed();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov var0) {
      if (var0.usedConfiguredFov()) {
         boolean var1 = held();
         if (!var1 && shown <= 1.001F) {
            shown = 1.0F;
            level = 3.0F;
            frameAt = 0L;
         } else {
            long var2 = System.nanoTime();
            float var4 = frameAt == 0L ? 0.016F : Math.min(0.1F, (float)(var2 - frameAt) / 1.0E9F);
            frameAt = var2;
            shown = shown + ((var1 ? level : 1.0F) - shown) * (1.0F - (float)Math.exp(-var4 * 18.0F));
            var0.setFOV(var0.getFOV() / shown);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void wheel(MouseScrollingEvent var0) {
      if (held() && var0.getScrollDelta() != 0.0) {
         level = Mth.clamp(level * (var0.getScrollDelta() > 0.0 ? 1.15F : 0.86956525F), 1.5F, 50.0F);
         var0.setCanceled(true);
      }
   }

   public static double turnScale() {
      return shown > 1.001F ? 1.0 / shown : 1.0;
   }

   public static float shown() {
      return shown;
   }
}
