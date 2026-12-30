package com.flpv.client.kpk;

import com.flpv.client.atmo.FLPVShaderPack;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class KpkCameraFeed {
   private static TextureTarget feed;
   private static long wantedAt;

   private KpkCameraFeed() {
   }

   public static void want() {
      wantedAt = System.currentTimeMillis();
   }

   public static boolean showing() {
      return System.currentTimeMillis() - wantedAt < 250L;
   }

   public static int texture() {
      return feed == null ? 0 : feed.getColorTextureId();
   }

   public static float aspect() {
      return feed != null && feed.height != 0 ? (float)feed.width / feed.height : 1.7777778F;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onStage(RenderLevelStageEvent var0) {
      if (showing()) {
         if (var0.getStage() == (FLPVShaderPack.running() ? Stage.AFTER_LEVEL : Stage.AFTER_WEATHER)) {
            RenderTarget var1 = Minecraft.getInstance().getMainRenderTarget();
            int var2 = Math.max(1, var1.width / 2);
            int var3 = Math.max(1, var1.height / 2);
            if (feed == null) {
               feed = new TextureTarget(var2, var3, false, Minecraft.ON_OSX);
               feed.setFilterMode(9729);
            } else if (feed.width != var2 || feed.height != var3) {
               feed.resize(var2, var3, Minecraft.ON_OSX);
            }

            GlStateManager._glBindFramebuffer(36008, var1.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, feed.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, var1.width, var1.height, 0, 0, feed.width, feed.height, 16384, 9729);
            feed.bindWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(16384, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);
            var1.bindWrite(false);
         }
      }
   }
}
