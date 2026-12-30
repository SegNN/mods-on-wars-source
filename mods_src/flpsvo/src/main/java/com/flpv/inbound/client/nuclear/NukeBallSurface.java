package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.Inbound;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.Uniform;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.system.MemoryUtil;

public final class NukeBallSurface extends SimplePreparableReloadListener<NukeBallSurface.Data> {
   public static final NukeBallSurface INSTANCE = new NukeBallSurface();
   private static final ResourceLocation FILE = Inbound.id("textures/fx/nukeball.bin");
   public static final double P_MAX = 2.0;
   static final int UNIT = 15;
   private static volatile NukeBallSurface.Data data;
   private static int texture = -1;

   private NukeBallSurface() {
   }

   public static NukeBallSurface.Data parse(InputStream var0) throws IOException {
      ByteBuffer var1 = ByteBuffer.wrap(var0.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
      int var2 = var1.getInt();
      int var3 = var1.getInt();
      if (var2 >= 2 && var2 <= 1024 && var3 >= 2 && var3 <= 1024) {
         float[] var4 = new float[var3];

         for (int var5 = 0; var5 < var3; var5++) {
            var4[var5] = var1.getFloat();
         }

         short[] var6 = new short[var2 * var2 * var3];
         var1.asShortBuffer().get(var6);
         return new NukeBallSurface.Data(var2, var4, var6);
      } else {
         throw new IOException("bad header " + var2 + "×" + var3);
      }
   }

   public NukeBallSurface.Data prepare(ResourceManager var1, ProfilerFiller var2) {
      Optional var3 = var1.getResource(FILE);
      if (var3.isEmpty()) {
         Inbound.LOG.warn("{} not found: the nuclear fireball has no baked surface", FILE);
         return null;
      } else {
         try {
            NukeBallSurface.Data var5;
            try (InputStream var4 = ((Resource)var3.get()).open()) {
               var5 = parse(var4);
            }

            return var5;
         } catch (IOException | RuntimeException var9) {
            Inbound.LOG.warn("{} could not be read: the nuclear fireball has no baked surface", FILE, var9);
            return null;
         }
      }
   }

   public void apply(NukeBallSurface.Data var1, ResourceManager var2, ProfilerFiller var3) {
      if (var1 == null) {
         data = null;
      } else {
         if (texture < 0) {
            texture = GlStateManager._genTexture();
         }

         int var4 = GlStateManager._getActiveTexture();
         GlStateManager._activeTexture(33999);
         GL11.glBindTexture(32879, texture);
         GL11.glTexParameteri(32879, 10241, 9729);
         GL11.glTexParameteri(32879, 10240, 9729);
         GL11.glTexParameteri(32879, 10242, 33071);
         GL11.glTexParameteri(32879, 10243, 33071);
         GL11.glTexParameteri(32879, 32882, 33071);
         GlStateManager._pixelStore(3314, 0);
         GlStateManager._pixelStore(3315, 0);
         GlStateManager._pixelStore(3316, 0);
         GlStateManager._pixelStore(3317, 1);
         GL11.glPixelStorei(32878, 0);
         GL11.glPixelStorei(32877, 0);
         ByteBuffer var5 = MemoryUtil.memAlloc(var1.values.length * 2);

         try {
            var5.asShortBuffer().put(var1.values);
            GL12.glTexImage3D(32879, 0, 33322, var1.side, var1.side, var1.rises.length, 0, 6403, 5123, var5);
         } finally {
            MemoryUtil.memFree(var5);
         }

         GL11.glBindTexture(32879, 0);
         GlStateManager._activeTexture(var4);
         data = var1;
      }
   }

   public static boolean ready() {
      return data != null;
   }

   public static double frame(double var0) {
      NukeBallSurface.Data var2 = data;
      return var2 == null ? 0.0 : frame(var2.rises, var0);
   }

   public static double frame(float[] var0, double var1) {
      if (var1 <= var0[0]) {
         return 0.0;
      } else {
         for (int var3 = 0; var3 < var0.length - 1; var3++) {
            if (var1 <= var0[var3 + 1]) {
               return var3 + (var1 - var0[var3]) / Math.max((double)(var0[var3 + 1] - var0[var3]), 1.0E-9);
            }
         }

         return var0.length - 1;
      }
   }

   public static float[] rises() {
      NukeBallSurface.Data var0 = data;
      return var0 == null ? null : var0.rises;
   }

   public static int frames() {
      NukeBallSurface.Data var0 = data;
      return var0 == null ? 0 : var0.rises.length;
   }

   public static void bind(ShaderInstance var0) {
      int var1 = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33999);
      GL11.glBindTexture(32879, data != null ? texture : 0);
      GlStateManager._activeTexture(var1);
      Uniform.uploadInteger(Uniform.glGetUniformLocation(var0.getId(), "PallBall"), 15);
   }

   public static void unbind() {
      int var0 = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33999);
      GL11.glBindTexture(32879, 0);
      GlStateManager._activeTexture(var0);
   }

   public static double octU(double var0, double var2, double var4) {
      double var6 = Math.abs(var0) + Math.abs(var2) + Math.abs(var4);
      return var2 < 0.0 ? 0.5 * ((1.0 - Math.abs(var4 / var6)) * Math.signum(var0) + 1.0) : 0.5 * (var0 / var6 + 1.0);
   }

   public static double octV(double var0, double var2, double var4) {
      double var6 = Math.abs(var0) + Math.abs(var2) + Math.abs(var4);
      return var2 < 0.0 ? 0.5 * ((1.0 - Math.abs(var0 / var6)) * Math.signum(var4) + 1.0) : 0.5 * (var4 / var6 + 1.0);
   }

   public record Data(int side, float[] rises, short[] values) {
      public double at(int var1, int var2, int var3) {
         return (this.values[(var1 * this.side + var3) * this.side + var2] & '\uffff') / 65535.0 * 2.0;
      }
   }
}
