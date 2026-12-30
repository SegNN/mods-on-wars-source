package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.far.Sight;
import com.flpv.inbound.client.fx.Flash;
import com.flpv.inbound.client.render.ScreenProjection;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearWarhead;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.nuclear.model.EyeInjury;
import com.flpv.inbound.nuclear.model.FireballModel;
import com.flpv.inbound.nuclear.model.ThermalModel;
import com.flpv.inbound.nuclear.radiation.FlashEyes;
import com.flpv.inbound.nuclear.radiation.RetinaScars;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class NukeFlash {
   @Nullable
   private static ClientNuclear.Active current;
   private static float strength;
   private static double peak = 1.0;
   private static int afterLeft;
   private static int afterTotal;
   private static float afterX;
   private static float afterY;
   private static float afterSize;
   private static int flashBlindTicks;
   private static final int BLIND_HOLD = 40;
   private static final int BLIND_FADE = 16;
   private static float flashBlindStrength;
   private static long ticks;
   private static long endTick;
   private static final double VEIL_X = 100.0;
   private static final double GAIN_MAX = 16.0;
   private static final double SETTLED = 1.004;
   private static final double SKY_GLARE = 0.6;
   private static final double WORLD_FLASH = 0.05;
   private static final double SCATTERED = 0.15;
   private static final float VEIL = 0.9F;
   private static final float AFTERGLOW_S = 2.0F;
   private static final float DAY_GREY = 0.45F;
   private static double veilStart;
   private static double veilSeconds;
   private static float veilStrength;
   private static float veilDark;
   private static List<RetinaScars.Scar> scars = List.of();

   private NukeFlash() {
   }

   static void detonation(ClientNuclear.Active var0) {
      Detonation var1 = var0.d;
      Minecraft var2 = Minecraft.getInstance();
      LocalPlayer var3 = var2.player;
      if (var3 != null && var2.level != null) {
         Vec3 var4 = var3.getEyePosition();
         boolean var5 = NuclearWarhead.sees(var2.level, var1, var3);
         double var6 = var1.fluence(var4);
         double var8 = var1.metres(var4.distanceTo(var1.burst()));
         double var10 = Math.min(1.0, var6 / 2.0 + 0.6 * ThermalModel.transmittance(var8, var1.visibility()));
         lightUpWorld(var2.level, var1, var10);
         Vec3 var12 = var3.getViewVector(1.0F);
         double var13 = Math.toDegrees(Math.acos(Mth.clamp(var12.dot(var1.burst().subtract(var4).normalize()), -1.0, 1.0)));
         boolean var15 = var5 && var13 < 60.0;
         double var16 = var10 * (var15 ? 1.0 : (var5 ? 0.45 : 0.3));
         var16 *= InboundConfig.CLIENT.flash.get();
         boolean var18 = Detonation.underOpenSky(var2.level, var4);
         if (eyes(var3) && !var3.isSleeping()) {
            dazzle(var2.level, var1, var4, var5 ? var6 : (var18 ? var6 * 0.15 : 0.0));
         }

         if (Flash.calm()) {
            var16 = Math.min(var16, 0.4F);
         }

         if (!var3.isSleeping() && (var15 || var18 && var10 >= 0.05)) {
            double var19 = var15 ? Math.max(0.92, var10) : Math.min(0.94, var10 * 2.0);
            float var21 = (float)(var19 * (Double)InboundConfig.CLIENT.flash.get());
            if (Flash.calm()) {
               var21 = Math.min(var21, 0.4F);
            }

            if (var21 > 0.0F && var21 >= flashBlindStrength * blindFade(flashBlindTicks)) {
               flashBlindTicks = 56;
               flashBlindStrength = var21;
            }
         }

         if (!(var16 <= strength) || current == null) {
            current = var0;
            strength = (float)var16;
            peak = 1.0 + flashOnCamera(var2.level, var1, var8) * (var15 ? 1.0 : (var5 ? 0.45 : 0.3));
            endTick = ticks + (long)Math.ceil((FireballModel.secondMaximumSeconds(var1.yieldKt()) * var1.scale() + NukeExposure.settled(peak, 1.004)) * 20.0);
            float[] var23 = var15 && var6 >= 0.05 ? retina(var2, var3, var1.burst(), Math.max(var1.fireballRadius(), 30.0) * 2.2) : null;
            if (var23 != null) {
               afterTotal = afterLeft = (int)(20.0 * Mth.clamp(5.0 + var6 * 2.5, 5.0, 30.0));
               afterX = var23[0];
               afterY = var23[1];
               afterSize = var23[2];
            }
         }
      }
   }

   static double flashOnCamera(ClientLevel var0, Detonation var1, double var2) {
      double var4 = FireballModel.maxRadius(var1.yieldKt(), var1.surface());
      double var6 = BlackBody.luminance(7700.0) * var4 * var4 / Math.max(var2 * var2, var4 * var4) * ThermalModel.transmittance(var2, var1.visibility());
      return Sight.adapted(var6, FarView.ambient(var0, 0.0F));
   }

   private static void dazzle(ClientLevel var0, Detonation var1, Vec3 var2, double var3) {
      double var5 = FlashEyes.darkness(var0, var2);
      double var7 = EyeInjury.dazzleSeconds(var3, var1.yieldKt(), var5);
      float var9 = ((Double)InboundConfig.CLIENT.flash.get()).floatValue();
      if (Flash.calm()) {
         var9 = Math.min(var9, 0.4F);
      }

      if (!(var7 <= 0.0) && !(var9 <= 0.0F)) {
         double var10 = ticks + FireballModel.secondMaximumSeconds(var1.yieldKt()) * 20.0 * var1.scale();
         if (!(var10 + var7 * 20.0 <= veilStart + veilSeconds * 20.0)) {
            veilStart = var10;
            veilSeconds = var7;
            veilStrength = var9 * (float)Math.min(1.0, var7 / 10.0);
            veilDark = (float)var5;
         }
      }
   }

   @Nullable
   private static float[] retina(Minecraft var0, LocalPlayer var1, Vec3 var2, double var3) {
      Vec3 var5 = var1.getViewVector(1.0F);
      Vec3 var6 = var2.subtract(var1.getEyePosition());
      double var7 = var6.dot(var5);
      if (var7 <= 0.001) {
         return null;
      } else {
         double var9 = Math.toRadians(var1.getYRot());
         Vec3 var11 = new Vec3(-Math.cos(var9), 0.0, -Math.sin(var9));
         Vec3 var12 = var11.cross(var5);
         double var13;
         double var15;
         if (var0.getCameraEntity() == var1 && var0.options.getCameraType().isFirstPerson()) {
            var13 = ScreenProjection.horizontalScale();
            var15 = ScreenProjection.verticalScale();
         } else {
            var15 = 0.5 / Math.tan(Math.toRadians(((Integer)var0.options.fov().get()).intValue()) / 2.0);
            var13 = var15 * var0.getWindow().getHeight() / Math.max(1, var0.getWindow().getWidth());
         }

         return new float[]{
            (float)(0.5 + var6.dot(var11) / var7 * var13), (float)(0.5 - var6.dot(var12) / var7 * var15), (float)(var3 / var7 * var15)
         };
      }
   }

   private static void lightUpWorld(ClientLevel var0, Detonation var1, double var2) {
      if (!(var2 < 0.05) && !((Double)InboundConfig.CLIENT.flash.get() <= 0.0) && !Flash.calm()) {
         int var4 = (int)(20.0 * (1.5 + 1.5 * var2) * Math.cbrt(var1.yieldKt() / 15.0));
         var0.setSkyFlashTime(Math.max(var0.getSkyFlashTime(), var4));
      }
   }

   static void tick() {
      ticks++;
      if (flashBlindTicks > 0) {
         flashBlindTicks--;
      }

      if (afterLeft > 0) {
         afterLeft--;
      }

      if (current != null && ticks > endTick && afterLeft <= 0) {
         current = null;
         strength = 0.0F;
      }
   }

   private static boolean eyes(@Nullable LocalPlayer var0) {
      return var0 != null && !var0.isCreative() && !var0.isSpectator();
   }

   public static void respawned() {
      afterLeft = 0;
      veilSeconds = 0.0;
      flashBlindTicks = 0;
   }

   static void reset() {
      flashBlindTicks = 0;
      current = null;
      strength = 0.0F;
      afterLeft = 0;
      veilSeconds = 0.0;
   }

   public static void scars(RetinaScars var0) {
      scars = var0.scars();
   }

   public static float whiteness(float var0) {
      ClientNuclear.Active var1 = current;
      return var1 != null && !(strength <= 0.0F) ? (float)(strength * (1.0 - 1.0 / overexposure(var1, var0))) : 0.0F;
   }

   static double overexposure(ClientNuclear.Active var0, float var1) {
      if (var0 == current && !(strength <= 0.0F)) {
         double var2 = (var0.seconds(var1) - FireballModel.secondMaximumSeconds(var0.d.yieldKt())) * var0.d.scale();
         return NukeExposure.overexposure(peak, var2);
      } else {
         return 1.0;
      }
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      var0.flush();
      float[] var2 = (float[])RenderSystem.getShaderColor().clone();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.defaultBlendFunc();
      float var3 = var1.getGameTimeDeltaPartialTick(false);
      int var4 = var0.guiWidth();
      int var5 = var0.guiHeight();
      NukeDust.render(var0);
      overexposed(var0, var3, var4, var5);
      if (eyes(Minecraft.getInstance().player)) {
         if (!scars.isEmpty()) {
            scars(var0, var4, var5);
         }

         veil(var0, var3, var4, var5);
      }

      if (afterLeft > 0 && current != null) {
         afterimage(var0, var3, var4, var5);
      }

      if (flashBlindTicks > 0) {
         float var6 = Math.max(0.0F, flashBlindTicks - var3);
         int var7 = (int)(255.0F * flashBlindStrength * blindFade(var6));
         if (var7 > 0) {
            var0.fill(0, 0, var4, var5, var7 << 24 | 16777215);
         }
      }

      var0.flush();
      RenderSystem.setShaderColor(var2[0], var2[1], var2[2], var2[3]);
   }

   private static float blindFade(float var0) {
      float var1 = Mth.clamp(var0 / 16.0F, 0.0F, 1.0F);
      return var1 * var1;
   }

   private static void overexposed(GuiGraphics var0, float var1, int var2, int var3) {
      ClientNuclear.Active var4 = current;
      if (var4 != null && !(strength <= 0.0F)) {
         double var5 = overexposure(var4, var1);
         if (!(var5 < 1.004)) {
            double var7 = 1.0 + strength * (Math.min(Math.pow(var5, 0.45454545454545453), 16.0) - 1.0);
            if (Flash.calm()) {
               var7 = Math.min(var7, 1.4F);
            }

            var0.flush();
            if (var7 > 1.002) {
               int var9 = Math.max(1, (int)Math.ceil(Math.log(var7) / Math.log(2.0) - 1.0E-9));
               float var10 = (float)(Math.pow(var7, 1.0 / var9) - 1.0);
               Matrix4f var11 = var0.pose().last().pose();
               RenderSystem.enableBlend();
               RenderSystem.blendFuncSeparate(SourceFactor.DST_COLOR, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE);
               RenderSystem.setShader(GameRenderer::getPositionColorShader);

               for (int var12 = 0; var12 < var9; var12++) {
                  BufferBuilder var13 = Tesselator.getInstance().getBuilder();
                  var13.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                  var13.vertex(var11, 0.0F, 0.0F, 0.0F).color(var10, var10, var10, 1.0F).endVertex();
                  var13.vertex(var11, 0.0F, var3, 0.0F).color(var10, var10, var10, 1.0F).endVertex();
                  var13.vertex(var11, var2, var3, 0.0F).color(var10, var10, var10, 1.0F).endVertex();
                  var13.vertex(var11, var2, 0.0F, 0.0F).color(var10, var10, var10, 1.0F).endVertex();
                  BufferUploader.drawWithShader(var13.end());
               }

               RenderSystem.defaultBlendFunc();
               RenderSystem.disableBlend();
            }

            float var14 = (float)(strength * Math.min(1.0, var5 / 100.0));
            if (var14 > 0.004F) {
               int var15 = Math.min(255, (int)(var14 * 255.0F));
               int var16 = var4.seconds(var1) < FireballModel.firstMinimumSeconds(var4.d.yieldKt()) * 4.0 ? 15660287 : 16775400;
               var0.fill(0, 0, var2, var3, var15 << 24 | var16);
            }
         }
      }
   }

   private static void afterimage(GuiGraphics var0, float var1, int var2, int var3) {
      var0.flush();
      float var4 = Mth.clamp(afterSize * var3, 14.0F, 400.0F);
      float var5 = (afterLeft - var1) / afterTotal;
      float var6 = Mth.clamp(var5 * 1.3F, 0.0F, 0.6F) * Math.min(1.0F, strength * 1.5F);
      if (!(var6 <= 0.01F)) {
         ShaderInstance var7 = NukeRenderer.flare;
         if (var7 != null) {
            float var8 = afterX * var2;
            float var9 = afterY * var3;
            RenderSystem.setShader(() -> var7);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
            BufferBuilder var10 = Tesselator.getInstance().getBuilder();
            var10.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            Matrix4f var11 = var0.pose().last().pose();
            spot(var10, var11, var8, var9, var4, 0.55F, 0.24F, 0.08F, var6);
            spot(var10, var11, var8, var9, var4 / 3.0F, 0.6F, 0.4F, 0.2F, var6 * 0.5F);
            BufferUploader.drawWithShader(var10.end());
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
         }
      }
   }

   private static void veil(GuiGraphics var0, float var1, int var2, int var3) {
      if (!(veilSeconds <= 0.0)) {
         double var4 = ((float)ticks + var1 - veilStart) / 20.0;
         if (!(var4 < 0.0) && !(var4 >= veilSeconds)) {
            double var6 = 1.0 - var4 / veilSeconds;
            float var8 = (float)(0.9F * var6 * var6 * veilStrength);
            if (!(var8 <= 0.004F)) {
               var0.fill(0, 0, var2, var3, Math.min(255, (int)(var8 * 255.0F)) << 24 | 16777215);
            }
         }
      }
   }

   private static void scars(GuiGraphics var0, int var1, int var2) {
      Minecraft var3 = Minecraft.getInstance();
      double var4 = 0.5 / Math.tan(Math.toRadians(((Integer)var3.options.fov().get()).intValue()) / 2.0);
      double var6 = var4 * var2 / Math.max(1, var1);
      Matrix4f var8 = var0.pose().last().pose();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var9 = Tesselator.getInstance().getBuilder();
      var9.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      boolean var10 = false;

      for (RetinaScars.Scar var12 : scars) {
         float var13 = (float)((0.5 + var12.x() * var6) * var1);
         float var14 = (float)((0.5 - var12.y() * var4) * var2);
         float var15 = (float)Math.max(2.0, var12.r() * var4 * var2);
         double var16 = Math.toDegrees(Math.atan(Math.hypot(var12.x(), var12.y())));
         float var18 = (float)(0.85 / (1.0 + Math.pow(var16 / 14.0, 2.0)));
         var10 |= disc(var9, var8, var13, var14, var15, var18, var1, var2);
      }

      if (var10) {
         BufferUploader.drawWithShader(var9.end());
      } else {
         var9.end();
      }

      RenderSystem.disableBlend();
   }

   private static boolean disc(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      float var8 = var4 * 1.5F;
      if (!(var2 + var8 < 0.0F) && !(var3 + var8 < 0.0F) && !(var2 - var8 > var6) && !(var3 - var8 > var7)) {
         byte var9 = 32;

         for (int var10 = 0; var10 < var9; var10++) {
            double var11 = (Math.PI * 2) * var10 / var9;
            double var13 = (Math.PI * 2) * (var10 + 1) / var9;
            float var15 = (float)Math.cos(var11);
            float var16 = (float)Math.sin(var11);
            float var17 = (float)Math.cos(var13);
            float var18 = (float)Math.sin(var13);
            var0.vertex(var1, var2, var3, 0.0F).color(0.05F, 0.05F, 0.05F, var5).endVertex();
            var0.vertex(var1, var2 + var17 * var4, var3 + var18 * var4, 0.0F).color(0.05F, 0.05F, 0.05F, var5).endVertex();
            var0.vertex(var1, var2 + var15 * var4, var3 + var16 * var4, 0.0F).color(0.05F, 0.05F, 0.05F, var5).endVertex();
            var0.vertex(var1, var2 + var15 * var4, var3 + var16 * var4, 0.0F).color(0.05F, 0.05F, 0.05F, var5).endVertex();
            var0.vertex(var1, var2 + var17 * var4, var3 + var18 * var4, 0.0F).color(0.05F, 0.05F, 0.05F, var5).endVertex();
            var0.vertex(var1, var2 + var17 * var8, var3 + var18 * var8, 0.0F).color(0.05F, 0.05F, 0.05F, 0.0F).endVertex();
            var0.vertex(var1, var2 + var15 * var4, var3 + var16 * var4, 0.0F).color(0.05F, 0.05F, 0.05F, var5).endVertex();
            var0.vertex(var1, var2 + var17 * var8, var3 + var18 * var8, 0.0F).color(0.05F, 0.05F, 0.05F, 0.0F).endVertex();
            var0.vertex(var1, var2 + var15 * var8, var3 + var16 * var8, 0.0F).color(0.05F, 0.05F, 0.05F, 0.0F).endVertex();
         }

         return true;
      } else {
         return false;
      }
   }

   private static void spot(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      var0.vertex(var1, var2 - var4, var3 - var4, 0.0F).uv(0.0F, 0.0F).color(var5, var6, var7, var8).endVertex();
      var0.vertex(var1, var2 - var4, var3 + var4, 0.0F).uv(0.0F, 1.0F).color(var5, var6, var7, var8).endVertex();
      var0.vertex(var1, var2 + var4, var3 + var4, 0.0F).uv(1.0F, 1.0F).color(var5, var6, var7, var8).endVertex();
      var0.vertex(var1, var2 + var4, var3 - var4, 0.0F).uv(1.0F, 0.0F).color(var5, var6, var7, var8).endVertex();
   }
}
