package com.flpv.client.gui.rp.paper;

import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.fpsvo.client.intro.IntroUi;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class PaperUi {
   public static final int DW = 640;
   public static final int DH = 360;
   public static final int PAPER_HI = -1186350;
   public static final int PAPER_LO = -1844798;
   public static final int LINE = -4609140;
   public static final int INK = -13949925;
   public static final int INK2 = -9148337;
   public static final int INK3 = -5793154;
   public static final int BLUE = -13676657;
   public static final int RED = -5951446;
   public static final int GREEN = -12617163;
   public static final int PEN = -14404257;
   public static final int DARK = -14017518;
   public static final int SAND = -2307672;
   public static final int SAND_HI = -990520;
   public static final int BG = -15856630;
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yy");
   public static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd.MM");
   public static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd.MM HH:mm");
   public static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("dd.MM.yyyy");

   private PaperUi() {
   }

   public static FLPVPixelCanvas canvas(GuiGraphics var0) {
      Window var1 = Minecraft.getInstance().getWindow();
      float var2 = Math.max(1.0F, Math.min(var1.getWidth() / 640.0F, var1.getHeight() / 360.0F));
      return FLPVPixelCanvas.anchored(
         var0, Math.round((var1.getWidth() - 640.0F * var2) / 2.0F), Math.round((var1.getHeight() - 360.0F * var2) / 2.0F), 640, 360, var2
      );
   }

   public static float part(long var0, long var2, long var4) {
      return Mth.clamp((float)(System.currentTimeMillis() - var0 - var2) / (float)var4, 0.0F, 1.0F);
   }

   public static float ease(float var0) {
      float var1 = 1.0F - Mth.clamp(var0, 0.0F, 1.0F);
      return 1.0F - var1 * var1 * var1;
   }

   public static float smooth(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   public static float back(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F) - 1.0F;
      return 1.0F + 2.4F * var0 * var0 * var0 + 1.4F * var0 * var0;
   }

   public static void sound(SoundEvent var0, float var1, float var2) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(var0, var1, var2));
   }

   public static void page() {
      sound(SoundEvents.BOOK_PAGE_TURN, 0.9F + (float)Math.random() * 0.2F, 0.7F);
   }

   public static void stampSound() {
      sound(SoundEvents.ANVIL_PLACE, 1.9F, 0.18F);
      sound(SoundEvents.WOOD_PLACE, 0.6F, 0.6F);
   }

   public static String date(DateTimeFormatter var0, long var1) {
      return var1 <= 0L ? "—" : var0.format(Instant.ofEpochMilli(var1).atZone(MSK));
   }

   public static String played(long var0) {
      return var0 >= 3600L ? var0 / 3600L + " ч " + var0 % 3600L / 60L + " мин" : var0 / 60L + " мин";
   }

   public static void push(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5) {
      float var6 = var0.originX + var1 * var0.k;
      float var7 = var0.originY + var2 * var0.k;
      PoseStack var8 = var0.pose();
      var8.pushPose();
      var8.translate(var6, var7, 0.0F);
      if (var5 != 0.0F) {
         var8.mulPose(Axis.ZP.rotationDegrees(var5));
      }

      var8.scale(var3, var4, 1.0F);
      var8.translate(-var6, -var7, 0.0F);
   }

   public static void shift(FLPVPixelCanvas var0, float var1, float var2) {
      var0.pose().pushPose();
      var0.pose().translate(var1 * var0.k, var2 * var0.k, 0.0F);
   }

   public static void pop(FLPVPixelCanvas var0) {
      var0.pose().popPose();
   }

   public static int a(int var0, float var1) {
      return Mth.clamp(Math.round(var1 * 255.0F), 0, 255) << 24 | var0 & 16777215;
   }

   public static int thin(FLPVPixelCanvas var0) {
      return Math.max(1, Math.round(var0.k * 0.5F));
   }

   public static void box(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8) {
      int var9 = var0.originX + Math.round(var1 * var0.k);
      int var10 = var0.originY + Math.round(var2 * var0.k);
      IntroUi.boxPx(
         var0.graphics(),
         var9,
         var10,
         var0.originX + Math.round((var1 + var3) * var0.k) - var9,
         var0.originY + Math.round((var2 + var4) * var0.k) - var10,
         Math.round(var5 * var0.k),
         var6,
         FLPVPixelCanvas.withAlpha(var7, var0.alpha),
         FLPVPixelCanvas.withAlpha(var8, var0.alpha)
      );
   }

   public static void quad(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5, int var6, int var7, int var8) {
      var0.graphics().flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f var9 = var0.pose().last().pose();
      float var10 = var0.originX + var1 * var0.k;
      float var11 = var0.originY + var2 * var0.k;
      float var12 = var10 + var3 * var0.k;
      float var13 = var11 + var4 * var0.k;
      BufferBuilder var14 = Tesselator.getInstance().getBuilder();
      var14.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      put(var14, var9, var10, var11, FLPVPixelCanvas.withAlpha(var5, var0.alpha));
      put(var14, var9, var10, var13, FLPVPixelCanvas.withAlpha(var8, var0.alpha));
      put(var14, var9, var12, var13, FLPVPixelCanvas.withAlpha(var7, var0.alpha));
      put(var14, var9, var12, var11, FLPVPixelCanvas.withAlpha(var6, var0.alpha));
      BufferUploader.drawWithShader(var14.end());
   }

   private static void put(BufferBuilder var0, Matrix4f var1, float var2, float var3, int var4) {
      var0.vertex(var1, var2, var3, 0.0F).color(var4 >> 16 & 0xFF, var4 >> 8 & 0xFF, var4 & 0xFF, var4 >>> 24).endVertex();
   }

   public static void shadow(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, float var6) {
      for (int var7 = 6; var7 >= 1; var7--) {
         box(var0, var1 - var7 * 1.5F, var2 - var7 * 1.5F + 3.0F, var3 + var7 * 3.0F, var4 + var7 * 3.0F, var5 + var7 * 1.5F, 0, 0, a(0, var6 * 0.09F));
      }
   }

   public static void sheet(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5) {
      quad(var0, var1, var2, var3, var4, -1186350, -1186350, -1844798, -1844798);
      if (var5 != 0) {
         float var6 = 26.0F;
         int var7 = a(4864032, 0.55F);
         int var8 = a(4864032, 0.0F);
         if (var5 < 0) {
            quad(var0, var1, var2, var6, var4, var7, var8, var8, var7);
         } else {
            quad(var0, var1 + var3 - var6, var2, var6, var4, var8, var7, var7, var8);
         }

         int var9 = a(4864032, 0.1F);
         if (var5 < 0) {
            quad(var0, var1 + var3 - 8.0F, var2, 8.0F, var4, var8, var9, var9, var8);
         } else {
            quad(var0, var1, var2, 8.0F, var4, var9, var8, var8, var9);
         }
      }
   }

   public static float fit(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      float var4 = var0.textWidth(var1, var2);
      return var4 <= var3 ? var2 : Math.max(var2 * 0.5F, var2 * var3 / var4);
   }

   public static void line(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, FLPVPixelCanvas.Align var6, float var7, int var8) {
      float var9 = var7;
      if (var0.textWidth(var1, var7) > var4) {
         var9 = Math.max(var7 * 0.8F, var7 * var4 / var0.textWidth(var1, var7));
      }

      String var10 = var1;

      while (var10.length() > 1 && var0.textWidth(var10, var9) > var4 + 0.5F) {
         var10 = var10.substring(0, var10.length() - 1);
      }

      if (!var10.equals(var1) && var10.length() > 2) {
         var10 = var10.substring(0, var10.length() - 1).stripTrailing() + "…";
      }

      var0.text(var10, var2, var3, var4, var5, var6, var9, var8);
   }

   public static List<String> wrap(FLPVPixelCanvas var0, String var1, float var2, float var3, int var4) {
      ArrayList var5 = new ArrayList();
      StringBuilder var6 = new StringBuilder();

      for (String var10 : var1.split(" ")) {
         String var11 = var6.isEmpty() ? var10 : var6 + " " + var10;
         if (!var6.isEmpty() && var0.textWidth(var11, var2) > var3) {
            var5.add(var6.toString());
            var6 = new StringBuilder(var10);
         } else {
            var6 = new StringBuilder(var11);
         }
      }

      if (!var6.isEmpty()) {
         var5.add(var6.toString());
      }

      if (var5.size() > var4) {
         String var12 = (String)var5.get(var4 - 1);
         var5 = new ArrayList(var5.subList(0, var4));
         var5.set(var4 - 1, var12 + "…");
      }

      return var5;
   }

   public static float text(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      if (var1 != null && !var1.isBlank()) {
         for (String var10 : wrap(var0, var1, var5, var4, var7)) {
            var0.text(var10, var2, var3, var6, var5, var8);
            var3 += var6;
         }

         return var3;
      } else {
         return var3;
      }
   }

   public static void field(FLPVPixelCanvas var0, String var1, String var2, float var3, float var4, float var5, float var6) {
      var0.text(var1, var3, var4, 9.0F, 6.0F, -9148337);
      var0.hLine(var3, var4 + 19.5F, var5, -4609140);
      if (!(var6 <= 0.0F)) {
         float var7 = var0.alpha;
         var0.alpha = var7 * var6;
         line(
            var0,
            var2 != null && !var2.isBlank() ? var2 : "—",
            var3 + (1.0F - var6) * -4.0F,
            var4 + 8.0F,
            var5,
            11.0F,
            FLPVPixelCanvas.Align.LEFT,
            8.0F,
            -13949925
         );
         var0.alpha = var7;
      }
   }

   public static String sentence(String var0) {
      if (var0 != null && !var0.isBlank()) {
         String var1 = var0.trim();
         if (var1.equals(var1.toUpperCase(Locale.ROOT)) && var1.length() >= 4) {
            var1 = var1.toLowerCase(Locale.ROOT);
            return Character.toUpperCase(var1.charAt(0)) + var1.substring(1);
         } else {
            return var1;
         }
      } else {
         return "";
      }
   }

   public static void signature(FLPVPixelCanvas var0, List<int[]> var1, float var2, float var3, float var4, float var5, float var6, int var7, float var8) {
      if (!var1.isEmpty() && !(var8 <= 0.0F)) {
         float var9 = Math.min(var4 / 256.0F, var5 / 96.0F);
         int var10 = 999;
         int var11 = 999;
         int var12 = 0;
         int var13 = 0;
         int var14 = 0;

         for (int[] var16 : var1) {
            for (int var17 = 0; var17 < var16.length / 2; var17++) {
               var10 = Math.min(var10, var16[var17 * 2]);
               var12 = Math.max(var12, var16[var17 * 2]);
               var11 = Math.min(var11, var16[var17 * 2 + 1]);
               var13 = Math.max(var13, var16[var17 * 2 + 1]);
               var14++;
            }
         }

         var9 = Math.min(var9 * 2.0F, Math.min(var4 / Math.max(20, var12 - var10), var5 / Math.max(12, var13 - var11)));
         float var24 = var2 + (var4 - (var12 - var10) * var9) / 2.0F - var10 * var9;
         float var25 = var3 + (var5 - (var13 - var11) * var9) / 2.0F - var11 * var9;
         float var26 = var14 * var8;
         int var18 = var7;

         for (int[] var20 : var1) {
            int var21 = var20.length / 2;

            for (int var22 = 1; var22 < var21; var22++) {
               if (--var26 < 0.0F) {
                  return;
               }

               var0.line(
                  var24 + var20[var22 * 2 - 2] * var9,
                  var25 + var20[var22 * 2 - 1] * var9,
                  var24 + var20[var22 * 2] * var9,
                  var25 + var20[var22 * 2 + 1] * var9,
                  var6,
                  var18
               );
            }

            var26--;
         }
      }
   }

   public static List<int[]> flourish(String var0) {
      Random var1 = new Random((var0 == null ? "" : var0).hashCode() * 31L + 7L);
      byte var2 = 34;
      int[] var3 = new int[var2 * 2];
      float var4 = 0.55F + var1.nextFloat() * 0.35F;
      float var5 = 24 + var1.nextInt(12);

      for (int var6 = 0; var6 < var2; var6++) {
         float var7 = (float)var6 / (var2 - 1);
         var3[var6 * 2] = Mth.clamp(Math.round(16.0F + var7 * 220.0F + Mth.sin(var6 * var4 * 2.0F) * 9.0F), 0, 255);
         var3[var6 * 2 + 1] = Mth.clamp(
            Math.round(50.0F + Mth.sin(var6 * var4 + var1.nextFloat() * 0.4F) * var5 * (1.0F - 0.65F * var7) * (var6 == 0 ? 0.4F : 1.0F)), 2, 93
         );
      }

      ArrayList var8 = new ArrayList();
      var8.add(var3);
      return var8;
   }

   public static float slam(float var0) {
      if (var0 >= 1.0F) {
         return 1.0F;
      } else {
         float var1 = Mth.clamp(var0 / 0.6F, 0.0F, 1.0F);
         return var0 < 0.6F ? 1.0F + 1.6F * (1.0F - var1 * var1) : 1.0F - 0.06F * Mth.sin((var0 - 0.6F) / 0.4F * (float) Math.PI);
      }
   }

   public static void word(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, int var6, float var7) {
      if (!(var7 <= 0.0F)) {
         float var8 = slam(var7);
         float var9 = var0.alpha;
         var0.alpha = var9 * 0.85F * Mth.clamp(var7 * 2.2F, 0.0F, 1.0F);
         push(var0, var2, var3, var8, var8, var5);
         float var10 = var0.textWidth(var1, var4) + var4 * 1.5F;
         float var11 = var4 * 1.75F;
         box(var0, var2 - var10 / 2.0F, var3 - var11 / 2.0F, var10, var11, 1.6F, Math.max(1, Math.round(var0.k * 0.75F)), var6, 0);
         var0.text(var1, var2 - var10 / 2.0F, var3 - var11 / 2.0F, var10, var11, FLPVPixelCanvas.Align.CENTER, var4, var6);
         pop(var0);
         var0.alpha = var9;
      }
   }

   public static void seal(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5, String var6, String var7, float var8) {
      if (!(var8 <= 0.0F)) {
         float var9 = slam(var8);
         float var10 = var0.alpha;
         var0.alpha = var10 * 0.78F * Mth.clamp(var8 * 2.2F, 0.0F, 1.0F);
         push(var0, var1, var2, var9, var9, var4);
         var0.ring(var1, var2, var3 - var3 * 0.05F, var3, FLPVPixelCanvas.withAlpha(var5, var0.alpha));
         var0.ring(var1, var2, var3 * 0.6F, var3 * 0.63F, FLPVPixelCanvas.withAlpha(var5, var0.alpha));
         arcText(var0, var6, var1, var2, var3 * 0.785F, var3 * 0.225F, -90.0F, true, var5);
         arcText(var0, var7, var1, var2, var3 * 0.785F, var3 * 0.225F, 90.0F, false, var5);
         star(var0, var1, var2, var3 * 0.43F, var5);
         pop(var0);
         var0.alpha = var10;
      }
   }

   private static void arcText(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, float var6, boolean var7, int var8) {
      if (var1 != null && !var1.isEmpty()) {
         float var9 = 0.0F;
         float var10 = 0.0F;
         float var11 = (float)(Math.PI * var4 * (var7 ? 1.12F : 0.72F));

         for (int var12 = 0; var12 < 4; var12++) {
            var9 = var5 * 0.16F;
            var10 = 0.0F;

            for (int var13 = 0; var13 < var1.length(); var13++) {
               var10 += var0.textWidth(var1.substring(var13, var13 + 1), var5) + var9;
            }

            if (var12 == 3 || !(var10 > var11)) {
               break;
            }

            var5 *= var11 / var10 * 0.98F;
         }

         float var19 = -var10 / 2.0F;

         for (int var20 = 0; var20 < var1.length(); var20++) {
            String var14 = var1.substring(var20, var20 + 1);
            float var15 = var0.textWidth(var14, var5);
            float var16 = var6 + (float)Math.toDegrees((var19 + var15 / 2.0F) / var4) * (var7 ? 1.0F : -1.0F);
            float var17 = var2 + Mth.cos(var16 * (float) (Math.PI / 180.0)) * var4;
            float var18 = var3 + Mth.sin(var16 * (float) (Math.PI / 180.0)) * var4;
            push(var0, var17, var18, 1.0F, 1.0F, var7 ? var16 + 90.0F : var16 - 90.0F);
            var0.text(var14, var17 - var5, var18 - var5, var5 * 2.0F, var5 * 2.0F, FLPVPixelCanvas.Align.CENTER, var5, var8);
            pop(var0);
            var19 += var15 + var9;
         }
      }
   }

   private static void star(FLPVPixelCanvas var0, float var1, float var2, float var3, int var4) {
      var0.graphics().flush();
      int var5 = FLPVPixelCanvas.withAlpha(var4, var0.alpha);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f var6 = var0.pose().last().pose();
      BufferBuilder var7 = Tesselator.getInstance().getBuilder();
      var7.begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
      float var8 = var0.originX + var1 * var0.k;
      float var9 = var0.originY + var2 * var0.k;
      put(var7, var6, var8, var9, var5);

      for (int var10 = 10; var10 >= 0; var10--) {
         double var11 = (-Math.PI / 2) + var10 * Math.PI / 5.0;
         float var13 = (var10 % 2 == 0 ? var3 : var3 * 0.4F) * var0.k;
         put(var7, var6, var8 + (float)Math.cos(var11) * var13, var9 + (float)Math.sin(var11) * var13, var5);
      }

      BufferUploader.drawWithShader(var7.end());
   }

   public static void tick(FLPVPixelCanvas var0, float var1, float var2, float var3, int var4, float var5) {
      if (!(var5 <= 0.0F)) {
         float var6 = var1 + var3 * 0.18F;
         float var7 = var2 + var3 * 0.55F;
         float var8 = var1 + var3 * 0.42F;
         float var9 = var2 + var3 * 0.8F;
         float var10 = var1 + var3 * 0.86F;
         float var11 = var2 + var3 * 0.18F;
         float var12 = var3 * 0.13F;
         float var13 = Math.min(1.0F, var5 / 0.35F);
         float var14 = Mth.clamp((var5 - 0.35F) / 0.65F, 0.0F, 1.0F);
         var0.line(var6, var7, var6 + (var8 - var6) * var13, var7 + (var9 - var7) * var13, var12, var4);
         if (var14 > 0.0F) {
            var0.line(var8, var9, var8 + (var10 - var8) * var14, var9 + (var11 - var9) * var14, var12, var4);
         }
      }
   }

   public static void dashed(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5) {
      float var6 = thin(var0) / var0.k;

      for (float var7 = 0.0F; var7 < var3; var7 += 5.0F) {
         var0.rect(var1 + var7, var2, Math.min(3.0F, var3 - var7), var6, var5);
         var0.rect(var1 + var7, var2 + var4 - var6, Math.min(3.0F, var3 - var7), var6, var5);
      }

      for (float var8 = 0.0F; var8 < var4; var8 += 5.0F) {
         var0.rect(var1, var2 + var8, var6, Math.min(3.0F, var4 - var8), var5);
         var0.rect(var1 + var3 - var6, var2 + var8, var6, Math.min(3.0F, var4 - var8), var5);
      }
   }

   public static void button(FLPVPixelCanvas var0, Object var1, String var2, float var3, float var4, float var5, float var6, boolean var7, int var8, int var9) {
      float var10 = IntroUi.hover(var1, var7);
      box(var0, var3, var4, var5, var6, 2.0F, 0, 0, IntroUi.mix(var8, IntroUi.mix(var8, -1, 0.22F), var10));
      line(var0, var2, var3 + 4.0F, var4, var5 - 8.0F, var6, FLPVPixelCanvas.Align.CENTER, 7.4F, var9);
   }

   public static void hint(FLPVPixelCanvas var0, float var1, float var2, String var3, String var4) {
      float var5 = var0.textWidth(var3, 6.4F) + 8.0F;
      float var6 = var0.textWidth(var4, 6.4F);
      float var7 = var1 - (var5 + 5.0F + var6) / 2.0F;
      box(var0, var7, var2, var5, 12.0F, 2.0F, thin(var0), -10858944, -535884790);
      var0.text(var3, var7, var2, var5, 12.0F, FLPVPixelCanvas.Align.CENTER, 6.4F, -923173);
      var0.text(var4, var7 + var5 + 5.0F, var2, 12.0F, 6.4F, -5003631);
   }

   public static String[] check() {
      return FLPVMilUi.ICON_CHECK;
   }
}
