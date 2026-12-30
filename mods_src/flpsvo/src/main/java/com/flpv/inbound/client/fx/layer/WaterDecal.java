package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.render.ScreenProjection;
import com.flpv.inbound.compat.HandleFailures;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public final class WaterDecal {
   public static final int RINGS = 4;
   public static final int SAMPLES = 64;
   public static final double SURFACE = 0.8888888888888888;
   public static final int SEA_LEVEL = 63;
   static final float PACK_DROP = 0.08F;
   static final float PACK_STEP = 0.05F;
   static final float PACK_JITTER = 0.06F;
   @Nullable
   static ShaderInstance shader;
   private static final double[][] RING = new double[4][4];
   private static final String[] RING_UNIFORMS = new String[]{"Ring0", "Ring1", "Ring2", "Ring3"};
   private static final ByteBuffer PIXELS = BufferUtils.createByteBuffer(1024);
   private static final Matrix4f INV_PROJ = new Matrix4f();
   private static final Matrix4f INV_VIEW = new Matrix4f();
   private static final Vector4f HAZE = new Vector4f();
   private static int count;
   private static int texture = -1;
   private static int lastCount;
   private static boolean wanted;
   private static boolean packChecked;
   @Nullable
   private static MethodHandle packInUse;

   private WaterDecal() {
   }

   public static double sampleAt(int var0, double var1) {
      double var3 = var0 / 63.0;
      return var1 * var3 * var3;
   }

   static void begin(@Nullable ClientLevel var0, Camera var1) {
      lastCount = count;
      count = 0;
      wanted = shader != null && var0 != null && var0.dimensionType().hasSkyLight() && !var0.dimensionType().hasCeiling() && var1.getFluidInCamera() == FogType.NONE;
   }

   public static boolean wanted() {
      return wanted && count < 4;
   }

   public static boolean ring(double var0, double var2, double var4, double var6, float[] var8, float[] var9) {
      return ring(var0, var2, var4, var6, var8, var9, false);
   }

   public static boolean ring(double var0, double var2, double var4, double var6, float[] var8, float[] var9, boolean var10) {
      if (!wanted()) {
         return false;
      } else {
         int var11 = count++;
         RING[var11][0] = var0;
         RING[var11][1] = var2;
         RING[var11][2] = var4;
         RING[var11][3] = Math.max(1.0, var6);

         for (int var12 = 0; var12 < 64; var12++) {
            int var13 = (var11 * 64 + var12) * 4;
            PIXELS.put(var13, (byte)Math.round(Math.max(0.0F, Math.min(1.0F, var8[var12])) * 255.0F));
            PIXELS.put(var13 + 1, (byte)Math.round(Math.max(0.0F, Math.min(1.0F, var9[var12])) * 255.0F));
            PIXELS.put(var13 + 2, (byte)(var10 ? 255 : 0));
            PIXELS.put(var13 + 3, (byte)-1);
         }

         return true;
      }
   }

   static boolean active() {
      return count > 0 && shader != null;
   }

   static void draw(RenderLevelStageEvent var0, FarView var1, int var2, FxFrame.Fog var3) {
      ShaderInstance var4 = shader;
      if (var4 != null && count != 0 && var2 >= 0) {
         upload();
         Camera var5 = var0.getCamera();
         Vec3 var6 = var5.getPosition();
         RenderSystem.setShader(() -> var4);
         RenderSystem.setShaderTexture(0, var2);
         RenderSystem.setShaderTexture(1, texture);
         var4.safeGetUniform("InvProj").set(INV_PROJ.set(var0.getProjectionMatrix()).invert());
         var4.safeGetUniform("InvView").set(INV_VIEW.set(ScreenProjection.worldView()).invert());
         var4.safeGetUniform("CamY").set((float)var6.y);
         double var7 = 62.888888888888886;
         var4.safeGetUniform("WaterParams").set((float)(0.8 * var1.world()), (float)(var7 - var6.y), count, var1.ambient());
         Vector4f var9 = var3.haze(var1.range(), HAZE);
         var4.safeGetUniform("Haze").set(var9.x, var9.y, var9.z, var9.w);
         var4.safeGetUniform("Pixel").set((float)var1.pixel());
         boolean var10 = shaderPack();
         var4.safeGetUniform("Pack").set(var10 ? 0.08F : 0.0F, var10 ? 0.05F : 0.0F, var10 ? 0.06F : 0.0F);

         for (int var11 = 0; var11 < 4; var11++) {
            double[] var12 = RING[var11];
            var4.safeGetUniform(RING_UNIFORMS[var11])
               .set((float)(var12[0] - var6.x), (float)(var12[1] - var6.z), (float)var12[2], (float)var12[3]);
         }

         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
         BufferBuilder var13 = Tesselator.getInstance().getBuilder();
         var13.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
         var13.vertex(-1.0, -1.0, 0.0).endVertex();
         var13.vertex(1.0, -1.0, 0.0).endVertex();
         var13.vertex(1.0, 1.0, 0.0).endVertex();
         var13.vertex(-1.0, 1.0, 0.0).endVertex();
         RenderedBuffer var14 = var13.end();
         if (var14 != null) {
            BufferUploader.drawWithShader(var14);
         }

         RenderSystem.enableDepthTest();
      }
   }

   private static boolean shaderPack() {
      if (!packChecked) {
         packChecked = true;
         packInUse = irisPackInUse();
      }

      if (packInUse == null) {
         return false;
      } else {
         try {
            return (boolean)packInUse.invokeExact();
         } catch (Exception | LinkageError var1) {
            packInUse = null;
            Inbound.LOG.warn("Iris: shader pack check failed, the water decal assumes no shader pack", var1);
            return false;
         } catch (Throwable var2) {
            throw HandleFailures.propagate(var2);
         }
      }
   }

   @Nullable
   private static MethodHandle irisPackInUse() {
      if (!ModList.get().isLoaded("iris")) {
         return null;
      } else {
         try {
            Class var0 = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object var1 = var0.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().findVirtual(var0, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(var1);
         } catch (ReflectiveOperationException | LinkageError var2) {
            Inbound.LOG.warn("Iris: no shader pack API, the water decal assumes no shader pack", var2);
            return null;
         }
      }
   }

   private static void upload() {
      boolean var0 = texture < 0;
      if (var0) {
         texture = GlStateManager._genTexture();
         GlStateManager._bindTexture(texture);
         GlStateManager._texParameter(3553, 10241, 9729);
         GlStateManager._texParameter(3553, 10240, 9729);
         GlStateManager._texParameter(3553, 10242, 33071);
         GlStateManager._texParameter(3553, 10243, 33071);
      }

      GlStateManager._bindTexture(texture);
      GlStateManager._pixelStore(3314, 0);
      GlStateManager._pixelStore(3316, 0);
      GlStateManager._pixelStore(3315, 0);
      GlStateManager._pixelStore(3317, 4);
      PIXELS.position(0);
      if (var0) {
         GL11.glTexImage2D(3553, 0, 32856, 64, 4, 0, 6408, 5121, PIXELS);
      } else {
         GL11.glTexSubImage2D(3553, 0, 0, 0, 64, 4, 6408, 5121, PIXELS);
      }
   }

   public static String describe() {
      return String.format(Locale.ROOT, "%d ring(s)%s", lastCount, shader == null ? " (no shader)" : "");
   }
}
