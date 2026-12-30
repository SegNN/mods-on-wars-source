package com.flpv.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class WakeUp {
   public static final float LENGTH = 5.6F;
   private static final float[][] LIDS = new float[][]{{0.0F, 0.012F}, {0.5F, 0.02F}, {2.2F, 0.2F}, {2.6F, 0.13F}, {4.6F, 1.75F}};
   private static final float[] BEATS = new float[]{0.05F, 0.75F, 1.5F, 2.35F, 3.3F, 4.4F};
   private static long started;
   private static int beats;

   private WakeUp() {
   }

   public static void start() {
      started = Util.getMillis();
      beats = 0;
   }

   public static float age() {
      if (started == 0L) {
         return -1.0F;
      } else {
         float var0 = (float)(Util.getMillis() - started) / 1000.0F;
         if (var0 < 5.6F) {
            return var0;
         } else {
            started = 0L;
            WakeBlur.free();
            return -1.0F;
         }
      }
   }

   public static float ease(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static float open(float var0) {
      for (int var1 = 1; var1 < LIDS.length; var1++) {
         if (var0 < LIDS[var1][0]) {
            return Mth.lerp(ease((var0 - LIDS[var1 - 1][0]) / (LIDS[var1][0] - LIDS[var1 - 1][0])), LIDS[var1 - 1][1], LIDS[var1][1]);
         }
      }

      return 2.0F;
   }

   public static void lids(GuiGraphics var0, float var1, float var2, float var3) {
      if (!(var3 >= 1.75F)) {
         if (var3 <= 0.004F) {
            var0.fill(0, 0, (int)Math.ceil(var1), (int)Math.ceil(var2), -16449022);
         } else {
            byte var4 = 64;
            int var5 = -16449022;
            int var6 = -1340471804;
            int var7 = 1705476;
            float var8 = var2 * (0.05F + 0.09F * Math.min(1.0F, var3 * 2.0F));
            float var9 = 0.0F;
            float var10 = 0.0F;
            float var11 = 0.0F;

            for (int var12 = 0; var12 <= var4; var12++) {
               float var13 = var1 * var12 / var4;
               float var14 = var12 * 2.0F / var4 - 1.0F;
               float var15 = var2 * 0.66F * var3 * (1.0F - 0.5F * var14 * var14);
               float var16 = var2 * (0.53F + 0.05F * var14 * var14);
               float var17 = var16 - var15 * 1.05F;
               float var18 = var16 + var15 * 0.95F;
               if (var12 > 0) {
                  band(var0, var9, var13, Math.min(0.0F, var10 - var8), var10 - var8, Math.min(0.0F, var17 - var8), var17 - var8, var5, var5);
                  band(var0, var9, var13, var10 - var8, var10, var17 - var8, var17, var5, var6);
                  band(var0, var9, var13, var10, Math.min(var11, var10 + var8), var17, Math.min(var18, var17 + var8), var6, var7);
                  band(var0, var9, var13, Math.max(var10, var11 - var8), var11, Math.max(var17, var18 - var8), var18, var7, var6);
                  band(var0, var9, var13, var11, var11 + var8, var18, var18 + var8, var6, var5);
                  band(var0, var9, var13, var11 + var8, Math.max(var2, var11 + var8), var18 + var8, Math.max(var2, var18 + var8), var5, var5);
               }

               var9 = var13;
               var10 = var17;
               var11 = var18;
            }
         }
      }
   }

   private static void band(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      Matrix4f var9 = var0.pose().last().pose();
      VertexConsumer var10 = var0.bufferSource().getBuffer(RenderType.gui());
      var10.vertex(var9, var1, var3, 0.0F).color(var7).endVertex();
      var10.vertex(var9, var1, var4, 0.0F).color(var8).endVertex();
      var10.vertex(var9, var2, var6, 0.0F).color(var8).endVertex();
      var10.vertex(var9, var2, var5, 0.0F).color(var7).endVertex();
   }

   private static void draw(GuiGraphics var0) {
      float var1 = age();
      if (!(var1 < 0.0F)) {
         Minecraft var2;
         for (var2 = Minecraft.getInstance(); beats < BEATS.length && var1 >= BEATS[beats]; beats++) {
            heart(0.85F - 0.11F * beats, 0.92F + 0.02F * beats);
         }

         int var3 = var2.getWindow().getGuiScaledWidth();
         int var4 = var2.getWindow().getGuiScaledHeight();
         var0.pose().pushPose();
         var0.pose().translate(0.0F, 0.0F, 900.0F);
         var0.flush();
         WakeBlur.draw(var2.getWindow().getWidth() * 0.0156F * (1.0F - ease((var1 - 0.8F) / 3.6F)));
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         float var5 = 0.62F * (1.0F - ease((var1 - 0.6F) / 3.6F));
         if (var5 > 0.004F) {
            var0.fill(0, 0, var3, var4, Math.round(var5 * 255.0F) << 24 | 15328468);
         }

         lids(var0, var3, var4, open(var1));
         float var6 = 1.0F - ease(var1 / 0.7F);

         for (int var7 = 0; var6 > 0.02F && var7 < 80; var7++) {
            float var8 = var7 / 40.0F - 1.0F;
            float var9 = (var7 + 1) / 40.0F - 1.0F;
            float var10 = var4 * (0.53F + 0.05F * var8 * var8);
            float var11 = var4 * (0.53F + 0.05F * var9 * var9);
            float var12 = var4 * 0.0028F;
            int var13 = Math.round(var6 * 255.0F) << 24 | 16770770;
            band(var0, var3 * var7 / 80.0F, var3 * (var7 + 1) / 80.0F, var10 - var12, var10 + var12, var11 - var12, var11 + var12, var13, var13);
         }

         var0.flush();
         var0.pose().popPose();
      }
   }

   public static void under(GuiGraphics var0) {
      float var1 = started == 0L ? -1.0F : age();
      Minecraft var2 = Minecraft.getInstance();
      if (!(var1 < 0.0F) && var2.screen == null) {
         if (var2.options.hideGui) {
            draw(var0);
         } else if (var1 < 0.5F) {
            lids(var0, var2.getWindow().getGuiScaledWidth(), var2.getWindow().getGuiScaledHeight(), open(var1));
         }
      }
   }

   public static void heart(float var0, float var1) {
      Minecraft.getInstance()
         .getSoundManager()
         .play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "blastfx.heartbeat")), var1, var0));
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onGui(Post var0) {
      if (started != 0L && Minecraft.getInstance().screen == null) {
         draw(var0.getGuiGraphics());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onScreen(net.minecraftforge.client.event.ScreenEvent.Render.Post var0) {
      if (started != 0L && !(var0.getScreen() instanceof FLPVAuthScreen)) {
         draw(var0.getGuiGraphics());
      }
   }

   @SubscribeEvent
   public static void onCamera(ComputeCameraAngles var0) {
      float var1 = started == 0L ? -1.0F : age();
      if (!(var1 < 0.0F) && Minecraft.getInstance().screen == null) {
         float var2 = 1.0F - ease((var1 - 1.6F) / 2.8F);
         float var3 = (float)Math.sin(var1 * 2.1F) * (1.0F - ease((var1 - 3.2F) / 2.4F));
         var0.setPitch(Mth.lerp(var2, var0.getPitch(), -62.0F) + var3 * 1.6F);
         var0.setRoll(var0.getRoll() + var2 * 13.0F + var3 * 3.2F);
         var0.setYaw(var0.getYaw() + (float)Math.sin(var1 * 1.3F) * 2.4F * var2);
      }
   }
}
