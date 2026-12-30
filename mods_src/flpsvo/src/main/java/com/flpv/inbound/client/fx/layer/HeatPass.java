package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.fx.plume.Flame;
import com.flpv.inbound.client.fx.plume.FlameModel;
import com.flpv.inbound.client.fx.smoke.FirePlume;
import com.flpv.inbound.client.render.ShaderDefaults;
import com.flpv.inbound.nuclear.model.ShockOptics;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class HeatPass {
   public static final double N0 = 2.77E-4;
   public static final double TURBULENCE = 0.4;
   public static final double JET_TURBULENCE = 0.2;
   public static final double EDDY = 0.2;
   public static final double ACUITY = 2.9E-4;
   public static final double PUPIL = 0.004;
   public static final double EYE_S = 0.05;
   public static final double KOLMOGOROV = 5.82;
   public static final double SWIRL = 0.3;
   public static final double HAZE_CYCLE = 2.0;
   public static final double COOL = 20.0;
   public static final double SHIFT_MIN = 0.05;
   static final double SEEN = 0.005;
   static final int SHADOW_CELLS = 160;
   static final double WEBER = 0.02;
   @Nullable
   static ShaderInstance shader;
   static final double NOWHERE = 1.0E9;
   public static final double CONE_FLAT = 1.0E-6;
   private static final HeatPass.Frame FRAME = new HeatPass.Frame();
   private static double lastAtEye;
   private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
   private static final Matrix4f INVERSE = new Matrix4f();
   static final double CYCLE_SEEDS = 97.0;
   private static final Vector3f FORWARD = new Vector3f();
   private static final Vector3f OPEN_SKY = new Vector3f();
   private static final Vector4f FACE_SHADE = new Vector4f();
   private static final int[] VIEWPORT = new int[4];
   private static int copy = -1;
   private static int copyW;
   private static int copyH;
   private static final long BORN = System.nanoTime();
   private static final HeatArea AREA = new HeatArea();
   private static final int[] RECT = new int[4];
   @Nullable
   static ShaderInstance shadowShader;
   private static int shadowTex = -1;
   private static int shadowFbo = -1;
   private static int shadowW;
   private static int shadowH;
   private static boolean shadowFailed;
   private static final Matrix4f EXPOSED = new Matrix4f();
   private static final Vector4f EXPOSED_COLUMN = new Vector4f();

   public static double ballGain(double var0, double var2, double var4, double var6) {
      return var2 / Math.max(var0, var2) * Math.exp(-var4) * Math.max(var6, 0.0);
   }

   public static double dn(double var0, double var2) {
      double var4 = 288.15 / var0;
      return 2.77E-4 * var2 * var4 * (1.0 - var4);
   }

   public static double resolve(double var0) {
      return Math.min(2.9E-4, var0);
   }

   public static double aperture(double var0, double var2) {
      return Math.max(0.004, var2 * var0);
   }

   public static double hazeAngle(double var0, double var2, double var4, double var6) {
      double var8 = var6 < var4 ? Math.pow(var4 / var6, 0.16666666666666666) : var4 / var6;
      return var0 * Math.sqrt(5.82 * var2 / var4) * var8;
   }

   public static double hazeSeen(double var0, double var2) {
      double var4 = var0 / Math.max(var2, 1.0E-6);
      return var4 < 0.05 ? Math.sqrt(var4 / 0.05) : 1.0;
   }

   public static double hazeShift(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = resolve(var8);
      return hazeAngle(var0, var2, var4, aperture(var6, var12)) * hazeSeen(var4, var10) / var12;
   }

   public static double[] coneSpan(double var0, double var2, double var4, double var6, double var8) {
      double var10 = var2 * var2 - var0 * var4;
      if (var0 > 1.0E-6) {
         if (var10 <= 0.0) {
            return new double[]{1.0, 0.0};
         } else {
            double var18 = Math.sqrt(var10);
            return new double[]{Math.max(var6, (var2 - var18) / var0), Math.min(var8, (var2 + var18) / var0)};
         }
      } else if (var0 < -1.0E-6) {
         if (var10 <= 0.0) {
            return new double[]{var6, var8};
         } else {
            double var12 = Math.sqrt(var10);
            double var14 = (var2 + var12) / var0;
            double var16 = (var2 - var12) / var0;
            return var6 < var14 ? new double[]{var6, Math.min(var8, var14)} : new double[]{Math.max(var6, var16), var8};
         }
      } else if (var2 > 1.0E-12) {
         return new double[]{Math.max(var6, var4 / (2.0 * var2)), var8};
      } else if (var2 < -1.0E-12) {
         return new double[]{var6, Math.min(var8, var4 / (2.0 * var2))};
      } else {
         return var4 < 0.0 ? new double[]{var6, var8} : new double[]{1.0, 0.0};
      }
   }

   static double[] rgb(int var0, double var1) {
      double var3 = FlameModel.linear(var0 >> 16 & 0xFF);
      double var5 = FlameModel.linear(var0 >> 8 & 0xFF);
      double var7 = FlameModel.linear(var0 & 0xFF);
      double var9 = 0.2126 * var3 + 0.7152 * var5 + 0.0722 * var7;
      double var11 = var9 > 0.0 ? var1 / var9 : 0.0;
      return new double[]{var3 * var11, var5 * var11, var7 * var11};
   }

   public static double segment(
      double var0,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20,
      double var22
   ) {
      double[] var24 = above(var0, var2, var4, var6, var8, var10, var12, var14, var16, var18, var20);
      if (var24[1] <= var24[0]) {
         return 0.0;
      } else {
         double var25 = var16 * var0 + var18 * var2 + var20 * var4;
         double var27 = var16 * var6 + var18 * var8 + var20 * var10;
         double var29 = var0 * var6 + var2 * var8 + var4 * var10;
         double var31 = Math.max(var0 * var0 + var2 * var2 + var4 * var4 - var29 * var29, 0.0) + var22;
         double var33 = var25 - var29 * var27;
         double var35 = var24[0] + var29;
         double var37 = var24[1] + var29;
         double var39 = 1.0 / (var35 * var35 + var31);
         double var41 = 1.0 / (var37 * var37 + var31);
         double var43 = Math.sqrt(var39);
         double var45 = Math.sqrt(var41);
         double var47 = var35 * var37 > 0.0
            ? (var37 - var35) * (var37 + var35) * var39 * var41 / (var37 * var45 + var35 * var43)
            : (var37 * var45 - var35 * var43) / var31;
         double var49 = (var35 - var37) * (var35 + var37) * var39 * var41 / (var43 + var45);
         return Math.max(var33 * var47 - var27 * var49, 0.0);
      }
   }

   public static double[] above(
      double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16, double var18, double var20
   ) {
      double var22 = var16 * var0 + var18 * var2 + var20 * var4;
      double var24 = var16 * var6 + var18 * var8 + var20 * var10;
      if (Math.abs(var24) > 1.0E-6) {
         double var26 = -var22 / var24;
         if (var24 > 0.0) {
            var12 = Math.max(var12, var26);
         } else {
            var14 = Math.min(var14, var26);
         }
      } else if (var22 <= 0.0) {
         var14 = var12;
      }

      return new double[]{var12, var14};
   }

   public static boolean blocked(double var0, double var2, double var4, double var6, double var8, double var10, int[] var12, HeatPass.Cells var13) {
      double[] var14 = new double[]{var0, var2, var4};
      double[] var15 = new double[]{var6 - var0, var8 - var2, var10 - var4};
      double var16 = 0.0;
      double var18 = 1.0;

      for (int var20 = 0; var20 < 3; var20++) {
         if (Math.abs(var15[var20]) < 1.0E-6) {
            if (var14[var20] < 0.0 || var14[var20] >= var12[var20]) {
               return false;
            }
         } else {
            double var21 = -var14[var20] / var15[var20];
            double var23 = (var12[var20] - var14[var20]) / var15[var20];
            var16 = Math.max(var16, Math.min(var21, var23));
            var18 = Math.min(var18, Math.max(var21, var23));
         }
      }

      if (var18 <= var16) {
         return false;
      } else {
         int[] var30 = new int[3];
         int[] var31 = new int[3];
         double[] var22 = new double[3];
         double[] var32 = new double[]{1.0E9, 1.0E9, 1.0E9};

         for (int var24 = 0; var24 < 3; var24++) {
            var30[var24] = Math.max(0, Math.min(var12[var24] - 1, (int)Math.floor(var14[var24] + var15[var24] * var16)));
            var31[var24] = (int)Math.signum(var15[var24]);
            var22[var24] = 1.0 / Math.max(Math.abs(var15[var24]), 1.0E-9);
            if (var15[var24] > 0.0) {
               var32[var24] = (var30[var24] + 1 - var14[var24]) * var22[var24];
            } else if (var15[var24] < 0.0) {
               var32[var24] = (var14[var24] - var30[var24]) * var22[var24];
            }
         }

         boolean var33 = var16 <= 0.0;

         for (int var25 = 0; var25 < 160; var25++) {
            if (!var33 && var13.solid(var30[0], var30[1], var30[2])) {
               return true;
            }

            var33 = false;
            double var26 = Math.min(var32[0], Math.min(var32[1], var32[2]));
            if (var26 >= var18) {
               break;
            }

            boolean var28 = false;

            for (int var29 = 0; var29 < 3; var29++) {
               if (!(var32[var29] > var26)) {
                  var30[var29] += var31[var29];
                  var32[var29] += var22[var29];
                  var28 |= var30[var29] < 0 || var30[var29] >= var12[var29];
               }
            }

            if (var28) {
               break;
            }
         }

         return false;
      }
   }

   public static double ballSeen(double var0, double var2, double var4, double var6, double var8, double var10, double var12, int[] var14, HeatPass.Cells var15) {
      double var16 = var6 - var0;
      double var18 = var8 - var2;
      double var20 = var10 - var4;
      double var22 = Math.sqrt(var16 * var16 + var18 * var18 + var20 * var20);
      double var24 = 1.0 - var12 / Math.max(var22, var12);
      boolean var26 = !blocked(var0, var2, var4, var0 + var16 * var24, var2 + var18 * var24, var4 + var20 * var24, var14, var15);
      var16 /= Math.max(var22, 0.001);
      var18 /= Math.max(var22, 0.001);
      var20 /= Math.max(var22, 0.001);
      double var27 = -var16 * var18;
      double var29 = 1.0 - var18 * var18;
      double var31 = -var20 * var18;
      if (var27 * var27 + var29 * var29 + var31 * var31 < 1.0E-4) {
         var27 = 1.0 - var16 * var16;
         var29 = -var18 * var16;
         var31 = -var20 * var16;
      }

      double var33 = Math.sqrt(0.5) * var12 / Math.sqrt(var27 * var27 + var29 * var29 + var31 * var31);
      double var35 = var26 ? -1.0 : 1.0;
      double var37 = var6 + var35 * var27 * var33 - var0;
      double var39 = var8 + var35 * var29 * var33 - var2;
      double var41 = var10 + var35 * var31 * var33 - var4;
      boolean var43 = !blocked(var0, var2, var4, var0 + var37 * var24, var2 + var39 * var24, var4 + var41 * var24, var14, var15);
      return var26 ? 0.75 + (var43 ? 0.25 : 0.0) : (var43 ? 0.25 : 0.0);
   }

   public static double atEye() {
      return lastAtEye;
   }

   public static void forget() {
      lastAtEye = 0.0;
      FRAME.atEye = 0.0;
   }

   private HeatPass() {
   }

   public static HeatPass.Frame begin(ClientLevel var0, double var1, double var3) {
      HeatPass.Frame var5 = FRAME;
      var5.begin();
      var5.exposure = var1;
      var5.pixel = var3;
      int var6 = Minecraft.getInstance().gameRenderer.lightTexture().lightPixels.getPixelRGBA(0, 15);
      OPEN_SKY.set((var6 & 0xFF) / 255.0F, (var6 >> 8 & 0xFF) / 255.0F, (var6 >> 16 & 0xFF) / 255.0F);
      FACE_SHADE.set(
         var0.getShade(Direction.UP, true), var0.getShade(Direction.DOWN, true), var0.getShade(Direction.NORTH, true), var0.getShade(Direction.EAST, true)
      );
      var5.open = 0.2126 * linear(OPEN_SKY.x) + 0.7152 * linear(OPEN_SKY.y) + 0.0722 * linear(OPEN_SKY.z);
      return var5;
   }

   private static double linear(double var0) {
      return Math.pow(var0, 2.2);
   }

   static void solids(HeatPass.Frame var0, ClientLevel var1, Vec3 var2) {
      if (var0.lit() && shader != null) {
         Vector4f var3 = new Vector4f();

         for (int var4 = 0; var4 < 4; var4++) {
            if (var0.lights.getColumn(var4, var3).w > 0.0F) {
               Solids.near(var2.x + var3.x, var2.y + var3.y, var2.z + var3.z, var3.w);
            }

            if (var0.jets.getColumn(var4, var3).w > 0.0F) {
               double var5 = Math.min(8.0F, var0.jetSize.getColumn(var4, new Vector4f()).x);
               var0.jets.getColumn(var4, var3);
               Solids.near(var2.x + var3.x, var2.y + var3.y, var2.z + var3.z, var5);
            }
         }

         Solids.update(var1, var2);
      }
   }

   static boolean needed(HeatPass.Frame var0, Matrix4fc var1, Matrix4fc var2) {
      if (shader != null && (var0.lit() || var0.hotAny() || var0.frontAny())) {
         float var3 = Math.min(Math.min(FACE_SHADE.x, FACE_SHADE.y), Math.min(FACE_SHADE.z, FACE_SHADE.w));
         double var4 = HeatArea.visible(OPEN_SKY.x, OPEN_SKY.y, OPEN_SKY.z, Math.max(var3, 0.05F));
         return AREA.of(var0, var1, var2, var0.adapted(), var4).count > 0;
      } else {
         return false;
      }
   }

   static HeatArea area() {
      return AREA;
   }

   static boolean draw(HeatPass.Frame var0, int var1, Matrix4f var2, Matrix4f var3, Vector4f var4, double var5) {
      ShaderInstance var7 = shader;
      HeatArea var8 = AREA;
      int var9 = !var0.hotAny() && !var0.frontAny() ? 0 : 32;
      if (var7 != null && var1 >= 0 && var8.count != 0 && copyFrame(var8, var9)) {
         VIEW_PROJECTION.set(var3).mul(var2);
         VIEW_PROJECTION.invert(INVERSE);
         var2.positiveZ(FORWARD).negate();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         boolean var10 = var0.lit() && seen(var0, var1, var5);
         RenderSystem.setShaderTexture(0, copy);
         RenderSystem.setShaderTexture(1, var1);
         RenderSystem.setShaderTexture(2, var10 ? shadowTex : copy);
         common(var7, var0, var5);
         var7.safeGetUniform("HeatShadow").set(var10 ? 1.0F : 0.0F, 0.0F, 0.0F, 0.0F);
         var7.safeGetUniform("Haze").set(var4.x, var4.y, var4.z, var4.w);
         var7.safeGetUniform("HeatHot").set(var0.hot);
         var7.safeGetUniform("HeatShape").set(var0.shape);
         var7.safeGetUniform("HeatAxis").set(var0.axis);
         var7.safeGetUniform("HeatGas").set(var0.gas);
         double var11 = (System.nanoTime() - BORN) / 1.0E9 / 2.0;
         double var13 = var11 + 0.5;
         var7.safeGetUniform("HeatClock")
            .set(
               (float)(var11 - Math.floor(var11)),
               (float)(Math.floor(var11) % 97.0),
               (float)(var13 - Math.floor(var13)),
               (float)(Math.floor(var13) % 97.0 + 0.5)
            );
         var7.safeGetUniform("HeatFront").set(var0.front);
         var7.safeGetUniform("HeatFrontShape").set(var0.frontShape.x, var0.frontShape.y, var0.frontShape.z, var0.frontShape.w);
         var7.safeGetUniform("HeatFrontChemical").set(var0.frontNuke[0] ? 0.0F : 1.0F, var0.frontNuke[1] ? 0.0F : 1.0F);
         var7.safeGetUniform("HeatFrame").set(var0.frontAny() ? 1.0F : 0.0F, (float)var5, var0.lit() ? 1.0F : 0.0F, var0.hotAny() ? 1.0F : 0.0F);
         var7.safeGetUniform("HeatReach").set(var8.whole ? 1.0E9F : 32.0F);
         boolean var15 = quads(var7, var8, 0, var8.count, copyW, copyH, 0);
         RenderSystem.enableDepthTest();
         return var15;
      } else {
         return false;
      }
   }

   private static void common(ShaderInstance var0, HeatPass.Frame var1, double var2) {
      var0.safeGetUniform("InvViewProj").set(INVERSE);
      var0.safeGetUniform("PallForward").set(FORWARD.x, FORWARD.y, FORWARD.z);
      var0.safeGetUniform("PallOpenSky").set(OPEN_SKY.x, OPEN_SKY.y, OPEN_SKY.z);
      var0.safeGetUniform("PallFaceShade").set(FACE_SHADE.x, FACE_SHADE.y, FACE_SHADE.z, FACE_SHADE.w);
      var0.safeGetUniform("HeatLights").set(var1.lights);
      double var4 = var1.adapted();
      var0.safeGetUniform("HeatLightColor").set(exposed(var1.lightColor, var4));
      Solids.bind(var0);
      var0.safeGetUniform("HeatJet").set(var1.jets);
      var0.safeGetUniform("HeatJetAxis").set(var1.jetAxis);
      var0.safeGetUniform("HeatJetSize").set(var1.jetSize);
      var0.safeGetUniform("HeatJetCore").set(exposed(var1.jetCore, var4));
      var0.safeGetUniform("HeatJetFlame").set(exposed(var1.jetFlame, var4));
      var0.safeGetUniform("HeatJetTail").set(exposed(var1.jetTail, var4));
      var0.safeGetUniform("HeatFrame").set(0.0F, (float)var2, var1.lit() ? 1.0F : 0.0F, 0.0F);
   }

   private static boolean quads(ShaderInstance var0, HeatArea var1, int var2, int var3, int var4, int var5, int var6) {
      if (var3 <= var2) {
         Solids.unbind();
         return false;
      } else {
         BufferBuilder var7 = Tesselator.getInstance().getBuilder();
         var7.begin(Mode.QUADS, DefaultVertexFormat.POSITION);

         for (int var8 = var2; var8 < var3; var8++) {
            var1.pixels(var8, var4, var5, var6, RECT);
            float var9 = 2.0F * RECT[0] / var4 - 1.0F;
            float var10 = 2.0F * RECT[1] / var5 - 1.0F;
            float var11 = 2.0F * RECT[2] / var4 - 1.0F;
            float var12 = 2.0F * RECT[3] / var5 - 1.0F;
            var7.vertex(var9, var10, 0.0).endVertex();
            var7.vertex(var11, var10, 0.0).endVertex();
            var7.vertex(var11, var12, 0.0).endVertex();
            var7.vertex(var9, var12, 0.0).endVertex();
         }

         RenderedBuffer var13 = var7.end();
         if (var13 == null) {
            Solids.unbind();
            return false;
         } else {
            ShaderDefaults.apply(var0, Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
            ShaderDefaults.bind(var0);
            BufferUploader.draw(var13);
            var0.clear();
            Solids.unbind();
            return true;
         }
      }
   }

   private static boolean seen(HeatPass.Frame var0, int var1, double var2) {
      ShaderInstance var4 = shadowShader;
      if (var4 != null && !shadowFailed) {
         int var5 = Math.max(1, (copyW + 1) / 2);
         int var6 = Math.max(1, (copyH + 1) / 2);
         int var7 = GlStateManager._getInteger(36006);
         if (var5 != shadowW || var6 != shadowH || shadowTex < 0) {
            if (shadowTex < 0) {
               shadowTex = GlStateManager._genTexture();
            }

            if (shadowFbo < 0) {
               shadowFbo = GlStateManager.glGenFramebuffers();
            }

            GlStateManager._bindTexture(shadowTex);
            GlStateManager._texParameter(3553, 10241, 9728);
            GlStateManager._texParameter(3553, 10240, 9728);
            GlStateManager._texParameter(3553, 10242, 33071);
            GlStateManager._texParameter(3553, 10243, 33071);
            GlStateManager._texImage2D(3553, 0, 34842, var5, var6, 0, 6408, 5126, (IntBuffer)null);
            GlStateManager._glBindFramebuffer(36009, shadowFbo);
            GlStateManager._glFramebufferTexture2D(36009, 36064, 3553, shadowTex, 0);
            boolean var8 = GL30.glCheckFramebufferStatus(36009) == 36053;
            GlStateManager._glBindFramebuffer(36009, var7);
            if (!var8) {
               Inbound.LOG.error("Heat pass: shadow target {}×{} not created, fire light without shadows", var5, var6);
               shadowFailed = true;
               return false;
            }

            shadowW = var5;
            shadowH = var6;
         }

         GlStateManager._glBindFramebuffer(36009, shadowFbo);
         GlStateManager._viewport(0, 0, var5, var6);
         RenderSystem.setShaderTexture(1, var1);
         common(var4, var0, var2);
         boolean var9 = quads(var4, AREA, 0, AREA.lit, var5, var6, 2);
         GlStateManager._glBindFramebuffer(36009, var7);
         GlStateManager._viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
         return var9;
      } else {
         return false;
      }
   }

   private static Matrix4f exposed(Matrix4f var0, double var1) {
      EXPOSED.set(var0);
      Vector4f var3 = EXPOSED_COLUMN;

      for (int var4 = 0; var4 < 4; var4++) {
         EXPOSED.getColumn(var4, var3);
         EXPOSED.setColumn(var4, var3.set((float)(var3.x * var1), (float)(var3.y * var1), (float)(var3.z * var1), var3.w));
      }

      return EXPOSED;
   }

   private static boolean copyFrame(HeatArea var0, int var1) {
      GL11.glGetIntegerv(2978, VIEWPORT);
      int var2 = VIEWPORT[0] + VIEWPORT[2];
      int var3 = VIEWPORT[1] + VIEWPORT[3];
      if (var2 > 0 && var3 > 0) {
         if (copy < 0) {
            copy = GlStateManager._genTexture();
            GlStateManager._bindTexture(copy);
            GlStateManager._texParameter(3553, 10241, 9729);
            GlStateManager._texParameter(3553, 10240, 9729);
            GlStateManager._texParameter(3553, 10242, 33071);
            GlStateManager._texParameter(3553, 10243, 33071);
         }

         GlStateManager._bindTexture(copy);
         if (var2 != copyW || var3 != copyH) {
            GlStateManager._texImage2D(3553, 0, 32856, var2, var3, 0, 6408, 5121, (IntBuffer)null);
            copyW = var2;
            copyH = var3;
         }

         for (int var4 = 0; var4 < var0.count; var4++) {
            var0.pixels(var4, var2, var3, var1, RECT);
            int var5 = RECT[2] - RECT[0];
            int var6 = RECT[3] - RECT[1];
            if (var5 > 0 && var6 > 0) {
               GL11.glCopyTexSubImage2D(3553, 0, RECT[0], RECT[1], RECT[0], RECT[1], var5, var6);
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static String describe() {
      HeatPass.Frame var0 = FRAME;
      int var1 = 0;
      int var2 = 0;
      int var3 = 0;
      int var4 = 0;
      Vector4f var5 = new Vector4f();

      for (int var6 = 0; var6 < 4; var6++) {
         if (var0.lights.getColumn(var6, var5).w > 0.0F) {
            var1++;
         }

         if (var0.hot.getColumn(var6, var5).w > 0.0F) {
            var2++;
         }

         if (var6 < 2 && var0.front.getColumn(var6, var5).w > 0.0F) {
            var3++;
         }

         if (var0.jetWeight[var6] > 0.0) {
            var4++;
         }
      }

      StringBuilder var10 = new StringBuilder(
         String.format(Locale.ROOT, "heat lights %d hot %d front %d jets %d, area %s", var1, var2, var3, var4, AREA.describe())
      );

      for (int var7 = 0; var7 < 2; var7++) {
         var0.front.getColumn(var7, var5);
         if (!(var5.w <= 0.0F)) {
            Vector4f var8 = var0.front.getColumn(2 + var7, new Vector4f());
            var10.append(
               String.format(
                  Locale.ROOT,
                  " {R %.0f L %.1f dn %.2e..%.2e most %.1f px}",
                  var5.w,
                  var7 == 0 ? var0.frontShape.x : var0.frontShape.z,
                  var8.x,
                  var8.w,
                  var0.frontWeight[var7]
               )
            );
         }
      }

      for (int var11 = 0; var11 < 4; var11++) {
         var0.hot.getColumn(var11, var5);
         if (!(var5.w <= 0.0F)) {
            Vector4f var12 = var0.shape.getColumn(var11, new Vector4f());
            Vector4f var9 = var0.gas.getColumn(var11, new Vector4f());
            var10.append(String.format(Locale.ROOT, " [r %.1f h %.0f dT %.0f px %.2f]", var5.w, var12.x, var9.x, var0.hotShift[var11]));
         }
      }

      return var10.toString();
   }

   public interface Cells {
      boolean solid(int var1, int var2, int var3);
   }

   public static final class Frame {
      final Matrix4f lights = new Matrix4f().zero();
      final Matrix4f lightColor = new Matrix4f().zero();
      final Matrix4f hot = new Matrix4f().zero();
      final Matrix4f shape = new Matrix4f().zero();
      final Matrix4f front = new Matrix4f().zero();
      final Matrix4f axis = new Matrix4f().zero();
      final Matrix4f gas = new Matrix4f().zero();
      final Vector4f frontShape = new Vector4f();
      final Matrix4f jets = new Matrix4f().zero();
      final Matrix4f jetAxis = new Matrix4f().zero();
      final Matrix4f jetSize = new Matrix4f().zero();
      final Matrix4f jetCore = new Matrix4f().zero();
      final Matrix4f jetFlame = new Matrix4f().zero();
      final Matrix4f jetTail = new Matrix4f().zero();
      private final double[] lightWeight = new double[4];
      private final double[] hotWeight = new double[4];
      private final double[] frontWeight = new double[2];
      private final double[] jetWeight = new double[4];
      final double[] hotShift = new double[4];
      private final boolean[] frontNuke = new boolean[2];
      private final Vector4f column = new Vector4f();
      public double exposure = 1.0;
      public double open = 1.0;
      public double pixel = 0.001;
      double atEye;

      double adapted() {
         return this.exposure;
      }

      void begin() {
         this.atEye = 0.0;
         this.lights.zero();
         this.lightColor.zero();
         this.hot.zero();
         this.shape.zero();
         this.axis.zero();
         this.gas.zero();
         this.front.zero();
         this.frontShape.zero();
         this.jets.zero();
         this.jetAxis.zero();
         this.jetSize.zero();
         this.jetCore.zero();
         this.jetFlame.zero();
         this.jetTail.zero();
         Arrays.fill(this.lightWeight, 0.0);
         Arrays.fill(this.hotWeight, 0.0);
         Arrays.fill(this.hotShift, 0.0);
         Arrays.fill(this.frontWeight, 0.0);
         Arrays.fill(this.frontNuke, false);
         Arrays.fill(this.jetWeight, 0.0);
      }

      public void done() {
         HeatPass.lastAtEye = this.atEye;
      }

      public void eye(double var1) {
         this.atEye = this.atEye + Math.max(0.0, var1);
      }

      public double atEye() {
         return this.atEye;
      }

      boolean lit() {
         return this.lights.m03() > 0.0F
            || this.lights.m13() > 0.0F
            || this.lights.m23() > 0.0F
            || this.lights.m33() > 0.0F
            || this.jetWeight[0] > 0.0
            || this.jetWeight[1] > 0.0
            || this.jetWeight[2] > 0.0
            || this.jetWeight[3] > 0.0;
      }

      boolean hotAny() {
         return this.hot.m03() > 0.0F || this.hot.m13() > 0.0F || this.hot.m23() > 0.0F || this.hot.m33() > 0.0F;
      }

      boolean frontAny() {
         return this.front.m03() > 0.0F || this.front.m13() > 0.0F;
      }

      boolean nuke(int var1) {
         return this.frontNuke[var1];
      }

      public void light(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17) {
         this.light(var1, var3, var5, var7, var9, var11, var13, var15, var17, true);
      }

      public void light(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17, boolean var19) {
         double var20 = 0.2126 * var9 + 0.7152 * var11 + 0.0722 * var13;
         if (!(var7 <= 0.0) && !(var20 <= 0.0)) {
            double var22 = var20 * var7 * var7 / Math.max(var1 * var1 + var3 * var3 + var5 * var5, var7 * var7);
            if (var19) {
               this.atEye += var22;
            }

            if (!(var20 * this.exposure * var7 * var7 / Math.max(var17 * var17, var7 * var7) < 0.005 * Math.max(this.open, 1.0E-4))) {
               int var24 = 0;

               for (int var25 = 1; var25 < 4; var25++) {
                  if (this.lightWeight[var25] < this.lightWeight[var24]) {
                     var24 = var25;
                  }
               }

               if (!(var22 <= this.lightWeight[var24])) {
                  this.lightWeight[var24] = var22;
                  this.lights.setColumn(var24, this.column.set((float)var1, (float)var3, (float)var5, (float)var7));
                  this.lightColor.setColumn(var24, this.column.set((float)var9, (float)var11, (float)var13, (float)var15));
               }
            }
         }
      }

      public void hot(double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
         this.hot(var1, var3, var5, var7, var9, var11, var13, 0.2 * var9);
      }

      public void hot(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15) {
         if (!(var9 <= 0.0) && !(var7 <= 0.0) && !(var11 < 308.15)) {
            this.tube(var1, var3, var5, 0.0, 1.0, 0.0, var7, var9, 0.0, Math.max(0.05, var15), var13, var11 - 288.15, 1.0E9, 1.0E9, 0.4);
         }
      }

      public void exhaust(double var1, double var3, double var5, double var7, double var9, double var11, Flame var13, double var14, double var16, double var18) {
         double var20 = var13.core();
         double var22 = Math.max(var13.flame(), var20);
         double var24 = var13.flameTemperature() - 288.15;
         if (!(var20 <= 0.0) && !(var13.width() <= 0.0) && !(var13.speed() <= 0.0) && !(var24 < 20.0)) {
            double var26 = Math.min(Math.min(var14, var22 * var24 / 20.0), var18 + var13.gasReach(var16));
            double var28 = var13.middle();
            if (var26 > 0.0) {
               this.tube(
                  var1 - var7 * var28,
                  var3 - var9 * var28,
                  var5 - var11 * var28,
                  var7,
                  var9,
                  var11,
                  var26,
                  var13.width(),
                  var13.width() / var20,
                  0.2 * var13.width(),
                  var13.speed(),
                  var24,
                  var22,
                  var20,
                  0.2
               );
            }
         }
      }

      private void tube(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         double var17,
         double var19,
         double var21,
         double var23,
         double var25,
         double var27,
         double var29
      ) {
         double var31 = var23 > 288.15 && var25 < var13 ? Math.min(var13, var25 * var23 / 288.15) : 0.0;
         double var33 = var23 * Math.min(1.0, var25 / Math.max(var31, 0.001));
         double var35 = var15 + var17 * var31;
         double var37 = HeatPass.dn(288.15 + var33, var29);
         double var39 = var19 * var35 / var15;
         double var41 = var21 * Math.min(1.0, var27 / Math.max(var31, 0.001));
         double var43 = var1 + var7 * 0.5 * var13;
         double var45 = var3 + var9 * 0.5 * var13;
         double var47 = var5 + var11 * 0.5 * var13;
         double var49 = Math.sqrt(var43 * var43 + var45 * var45 + var47 * var47);
         double var51 = Math.max(2.0 * var35, Math.min(var13, 4.0 * var35));
         double var53 = Math.max(1.0, var49 - 0.5 * var13 - var35);
         double var55 = HeatPass.hazeShift(var37, var51, var39, var53, this.pixel, var41);
         if (!(var55 < 0.05)) {
            double var57 = var55 * var35 * Math.max(var35, var13) / Math.max(var49 * var49, var35 * var35);
            int var59 = 0;

            for (int var60 = 1; var60 < 4; var60++) {
               if (this.hotWeight[var60] < this.hotWeight[var59]) {
                  var59 = var60;
               }
            }

            if (!(var57 <= this.hotWeight[var59])) {
               this.hotWeight[var59] = var57;
               this.hotShift[var59] = var55;
               this.hot.setColumn(var59, this.column.set((float)var1, (float)var3, (float)var5, (float)var15));
               this.axis.setColumn(var59, this.column.set((float)var7, (float)var9, (float)var11, (float)var17));
               this.shape.setColumn(var59, this.column.set((float)var13, (float)var19, (float)Math.max(0.1, var21), (float)(2.77E-4 * var29)));
               this.gas.setColumn(var59, this.column.set((float)var23, (float)var25, (float)var27, 0.0F));
            }
         }
      }

      public void plume(double var1, double var3, double var5, FirePlume var7, double var8) {
         this.plumes(var1, var3, var5, var7, var8, 0.0);
      }

      public void plumes(double var1, double var3, double var5, FirePlume var7, double var8, double var10) {
         if (!(var8 <= 0.0)) {
            double var12 = var7.flameHeight();
            double var14 = 400.0;

            for (int var16 = 0; var16 < 30; var16++) {
               double var17 = 0.5 * (var12 + var14);
               if (var7.excess(var17) > 20.0) {
                  var12 = var17;
               } else {
                  var14 = var17;
               }
            }

            double var19 = Math.max(2.0 * var7.size, 0.12 * var12);
            this.hot(var1, var3, var5, var12, Math.max(var19, var10), 288.15 + var7.excess(0.5 * var12) * var8, var7.axisSpeed(0.5 * var12), 0.2 * var19);
         }
      }

      public void front(double var1, double var3, double var5, double var7, double var9, double var11, double[] var13) {
         this.front(var1, var3, var5, var7, var9, var11, var13, true);
      }

      public void chemicalFront(double var1, double var3, double var5, double var7, double var9, double var11, double[] var13) {
         this.front(var1, var3, var5, var7, var9, var11, var13, false);
      }

      private double rank(int var1) {
         return this.frontWeight[var1] + (this.frontNuke[var1] ? 1.0E9 : 0.0);
      }

      private void front(double var1, double var3, double var5, double var7, double var9, double var11, double[] var13, boolean var14) {
         double var15 = 0.0;

         for (double var20 : var13) {
            var15 = Math.max(var15, var20);
         }

         if (!(var7 <= 0.0) && !(var9 <= 0.0) && !(var15 <= 0.0)) {
            double var22 = Math.abs(Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5) - var7);
            double var23 = ShockOptics.most(var7, var15, var22, this.pixel) / this.pixel;
            if (!var14) {
               var23 *= 24.0;
            }

            if (!(var23 < 0.05) || !(var15 < 1.0E-6)) {
               var23 = Math.max(var23, 0.05);
               int var21 = this.rank(1) < this.rank(0) ? 1 : 0;
               if (!(var23 + (var14 ? 1.0E9 : 0.0) <= this.rank(var21))) {
                  this.frontWeight[var21] = var23;
                  this.frontNuke[var21] = var14;
                  this.front.setColumn(var21, this.column.set((float)var1, (float)var3, (float)var5, (float)var7));
                  this.front.setColumn(2 + var21, this.column.set((float)var13[0], (float)var13[1], (float)var13[2], (float)var13[3]));
                  if (var21 == 0) {
                     this.frontShape.set((float)var9, (float)var11, this.frontShape.z, this.frontShape.w);
                  } else {
                     this.frontShape.set(this.frontShape.x, this.frontShape.y, (float)var9, (float)var11);
                  }
               }
            }
         }
      }

      public void jet(double var1, double var3, double var5, double var7, double var9, double var11, Flame var13, double var14, double var16, double var18) {
         double var20 = var13.lightRadius();
         double var22 = var13.brightness();
         double var24 = var13.middle();
         double var26 = var13.core();
         double var28 = Math.max(var13.flame(), var26);
         double var30 = var13.tailEnd();
         double var32 = Math.min(var18, var30);
         if (!(var20 <= 0.0)
            && !(var22 <= 0.0)
            && var32 > 0.0
            && !(var22 * this.exposure * var20 * var20 / Math.max(var16 * var16, var20 * var20) < 0.005 * Math.max(this.open, 1.0E-4))) {
            double var34 = var22 * var20 * var20 / Math.max(var1 * var1 + var3 * var3 + var5 * var5, var20 * var20);
            int var36 = 0;

            for (int var37 = 1; var37 < 4; var37++) {
               if (this.jetWeight[var37] < this.jetWeight[var36]) {
                  var36 = var37;
               }
            }

            if (!(var34 <= this.jetWeight[var36])) {
               this.jetWeight[var36] = var34;
               double[] var38 = var13.partAreas();
               this.jets
                  .setColumn(
                     var36,
                     this.column
                        .set(
                           (float)(var1 - var7 * var24),
                           (float)(var3 - var9 * var24),
                           (float)(var5 - var11 * var24),
                           (float)Math.max(0.001, Math.min(var26, var32))
                        )
                  );
               this.jetAxis.setColumn(var36, this.column.set((float)var7, (float)var9, (float)var11, (float)Math.min(var28, var32)));
               this.jetSize
                  .setColumn(var36, this.column.set((float)var32, (float)var13.width(), (float)(var13.width() / Math.max(var26, 1.0E-6)), (float)var14));
               this.part(this.jetCore, var36, var13.coreColor(), var13.coreLuminance(), var38[0], var26);
               this.part(this.jetFlame, var36, var13.flameColor(), var13.flameLuminance(), var38[1], var28);
               this.part(this.jetTail, var36, var13.tailColor(), var13.tailLuminance(), var38[2], var30 - var28);
            }
         }
      }

      private void part(Matrix4f var1, int var2, int var3, double var4, double var6, double var8) {
         if (!(var8 <= 1.0E-6) && !(var6 <= 0.0) && !(var4 <= 0.0)) {
            double[] var10 = HeatPass.rgb(var3, var4 * var6 / (var8 * Math.PI));
            var1.setColumn(var2, this.column.set((float)var10[0], (float)var10[1], (float)var10[2], 0.0F));
         } else {
            var1.setColumn(var2, this.column.set(0.0F, 0.0F, 0.0F, 0.0F));
         }
      }
   }
}
