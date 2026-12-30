package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.client.render.ShaderDefaults;
import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.IndexType;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.blaze3d.vertex.VertexFormatElement.Type;
import com.mojang.blaze3d.vertex.VertexFormatElement.Usage;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.system.MemoryUtil;

public final class FxQuads {
   public static final VertexFormatElement EMIT = new VertexFormatElement(0, Type.UBYTE, Usage.GENERIC, 1);
   public static final VertexFormat FORMAT = new VertexFormat(
      ImmutableMap.<String, VertexFormatElement>builder()
         .put("Position", DefaultVertexFormat.ELEMENT_POSITION)
         .put("UV0", DefaultVertexFormat.ELEMENT_UV0)
         .put("Color", DefaultVertexFormat.ELEMENT_COLOR)
         .put("UV1", DefaultVertexFormat.ELEMENT_UV1)
         .put("UV2", DefaultVertexFormat.ELEMENT_UV2)
         .put("Normal", DefaultVertexFormat.ELEMENT_NORMAL)
         .put("Emit", EMIT)
         .build()
   );
   private static final int VERTEX = 36;
   private static final int QUAD = 144;
   public static final float SOFT = 0.5F;
   private long stage;
   private int capacity;
   private int n;
   private long write;
   private float[] keys = new float[0];
   private boolean[] emits = new boolean[0];
   private int glowFrom;
   private float glowReach;
   private final float[] glowBox = new float[6];
   private double glowTexel;
   private int corner;
   private boolean spotting;
   private final FxQuads.FarFirst sort = new FxQuads.FarFirst();
   private final BufferBuilder out = new BufferBuilder(36864);
   private Vector3f left = new Vector3f(1.0F, 0.0F, 0.0F);
   private Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
   private final double[] puff = new double[12];
   private byte nearest;
   private byte opacity;
   private byte emit;
   private short probe;
   private boolean glows;
   private FxQuads.Part part = FxQuads.Part.OTHER;
   private byte[] parts = new byte[0];
   private int[] drawn = new int[0];
   public static final float SHADE_MAX = 1.5F;
   public static final int SHADE_STEPS = 37;
   private final float[] corners = new float[12];
   private final double[] places = new double[25];
   private final float[] means = new float[7];
   static final int CUT_UNIT = 12;
   static final int RECT_UNIT = 15;
   private static final Vector4f SCREEN = new Vector4f();
   private static final float[] SCREEN_X = new float[4];
   private static final float[] SCREEN_Y = new float[4];

   public FxQuads.Part part(FxQuads.Part var1) {
      FxQuads.Part var2 = this.part;
      this.part = var1;
      return var2;
   }

   public void begin(Vector3f var1, Vector3f var2) {
      this.left = var1;
      this.up = var2;
      this.n = 0;
      this.nearest = this.opacity = this.emit = 0;
      this.probe = 0;
      this.part = FxQuads.Part.OTHER;
      this.glows = false;
      this.glowReach = -Float.MAX_VALUE;
      Arrays.fill(this.glowBox, 0, 3, Float.MAX_VALUE);
      Arrays.fill(this.glowBox, 3, 6, -Float.MAX_VALUE);
   }

   public void nearestTexels(boolean var1) {
      this.nearest = (byte)(var1 ? 127 : 0);
      this.opacity = 0;
   }

   public void modelTiles(boolean var1) {
      this.nearest = (byte)(var1 ? -127 : 0);
      this.opacity = 0;
   }

   public void sixWay(float var1) {
      this.sixWay(var1, 1.0F);
   }

   public void sixWay(float var1, float var2) {
      this.nearest = (byte)(var1 < 0.0F ? 0 : -13 - Math.round(Mth.clamp(var2 / 1.5F, 0.0F, 1.0F) * 37.0F));
      this.opacity = var1 < 0.0F ? 0 : (byte)Math.round(Mth.clamp(var1, 0.0F, 1.0F) * 127.0F);
   }

   public void fireballMix(float var1) {
      this.nearest = (byte)(var1 < 0.0F ? 0 : 80);
      this.opacity = var1 < 0.0F ? 0 : (byte)Math.round(Mth.clamp(var1, 0.0F, 1.0F) * 127.0F);
   }

   public void glowShape(boolean var1) {
      this.nearest = (byte)(var1 ? 64 : 0);
      this.opacity = 0;
   }

   public void opacity(float var1) {
      this.opacity = (byte)Math.round(Mth.clamp(var1, 0.0F, 1.0F) * 127.0F);
   }

   public void seenBy(int var1) {
      this.probe = (short)Mth.clamp(var1, 0, 32767);
   }

   public void emission(float var1) {
      this.emit = (byte)(var1 > 0.0F && this.glowTexel > 0.0 ? 2 + FxBloom.code(var1) : 0);
   }

   public void glowTexel(double var1) {
      this.glowTexel = var1;
   }

   public boolean glows() {
      return this.glows;
   }

   float[] glowBox() {
      return this.glowBox;
   }

   public int size() {
      return this.n;
   }

   long address(int var1) {
      return this.stage + var1 * 144L;
   }

   public void quad(float var1) {
      if (this.n == this.capacity) {
         this.grow();
      }

      this.keys[this.n] = var1 > 0.0F ? var1 : 0.0F;
      this.emits[this.n] = false;
      this.parts[this.n] = (byte)this.part.ordinal();
      this.write = this.stage + this.n * 144L;
      this.n++;
      this.corner = 0;
   }

   public void vertex(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      int var12,
      float var13
   ) {
      long var14 = this.write;
      MemoryUtil.memPutFloat(var14, var1);
      MemoryUtil.memPutFloat(var14 + 4L, var2);
      MemoryUtil.memPutFloat(var14 + 8L, var3);
      MemoryUtil.memPutFloat(var14 + 12L, var4);
      MemoryUtil.memPutFloat(var14 + 16L, var5);
      MemoryUtil.memPutByte(var14 + 20L, unorm(var6));
      MemoryUtil.memPutByte(var14 + 21L, unorm(var7));
      MemoryUtil.memPutByte(var14 + 22L, unorm(var8));
      MemoryUtil.memPutByte(var14 + 23L, unorm(var9));
      MemoryUtil.memPutShort(var14 + 24L, this.probe > 0 ? (short)(-this.probe) : (short)Mth.clamp(Math.round(var10 * 16.0F), 0, 32767));
      MemoryUtil.memPutShort(var14 + 26L, (short)Mth.clamp(Math.round(var11 * 32767.0F), 1, 32767));
      MemoryUtil.memPutShort(var14 + 28L, (short)(var12 & 65535));
      MemoryUtil.memPutShort(var14 + 30L, (short)(var12 >>> 16 & 65535));
      MemoryUtil.memPutByte(var14 + 32L, (byte)Math.round(Mth.clamp(var13, 0.0F, 1.0F) * 127.0F));
      MemoryUtil.memPutByte(var14 + 33L, this.nearest);
      MemoryUtil.memPutByte(var14 + 34L, this.opacity);
      MemoryUtil.memPutByte(var14 + 35L, this.emit);
      if (this.emit != 0) {
         this.glows = true;
         this.emits[this.n - 1] = true;
         this.glowBox[0] = Math.min(this.glowBox[0], var1);
         this.glowBox[1] = Math.min(this.glowBox[1], var2);
         this.glowBox[2] = Math.min(this.glowBox[2], var3);
         this.glowBox[3] = Math.max(this.glowBox[3], var1);
         this.glowBox[4] = Math.max(this.glowBox[4], var2);
         this.glowBox[5] = Math.max(this.glowBox[5], var3);
      }

      this.write = var14 + 36L;
      if (++this.corner == 4 && this.emits[this.n - 1]) {
         this.reach(this.n - 1);
         if (!this.spotting) {
            this.spots(this.n - 1);
         }
      }
   }

   private void reach(int var1) {
      long var2 = this.stage + var1 * 144L;
      float var4 = 0.0F;
      float var5 = 0.0F;
      float var6 = 0.0F;

      for (int var7 = 0; var7 < 4; var7++) {
         long var8 = var2 + var7 * 36L;
         var4 += MemoryUtil.memGetFloat(var8) / 4.0F;
         var5 += MemoryUtil.memGetFloat(var8 + 4L) / 4.0F;
         var6 += MemoryUtil.memGetFloat(var8 + 8L) / 4.0F;
      }

      float var14 = 0.0F;

      for (int var15 = 0; var15 < 4; var15++) {
         long var9 = var2 + var15 * 36L;
         float var11 = MemoryUtil.memGetFloat(var9) - var4;
         float var12 = MemoryUtil.memGetFloat(var9 + 4L) - var5;
         float var13 = MemoryUtil.memGetFloat(var9 + 8L) - var6;
         var14 = Math.max(var14, (float)Math.sqrt(var11 * var11 + var12 * var12 + var13 * var13));
      }

      float var16 = Math.max((MemoryUtil.memGetShort(var2 + 26L) & '\uffff') / 32767.0F, 1.0E-4F);
      this.glowReach = Math.max(this.glowReach, this.keys[var1] + var14 / var16);
   }

   private void spots(int var1) {
      long var2 = this.stage + var1 * 144L;

      for (int var4 = 0; var4 < 4; var4++) {
         long var5 = var2 + var4 * 36L;
         this.corners[3 * var4] = MemoryUtil.memGetFloat(var5);
         this.corners[3 * var4 + 1] = MemoryUtil.memGetFloat(var5 + 4L);
         this.corners[3 * var4 + 2] = MemoryUtil.memGetFloat(var5 + 8L);
      }

      int var57 = FxBloom.spots(this.corners, this.glowTexel, this.places);
      if (var57 != 0) {
         float var58 = Float.MAX_VALUE;
         float var6 = Float.MAX_VALUE;
         float var7 = -Float.MAX_VALUE;
         float var8 = -Float.MAX_VALUE;
         float var9 = 0.0F;
         float var10 = 0.0F;
         float var11 = 0.0F;
         float var12 = 0.0F;
         float var13 = 0.0F;
         double var14 = 0.0;

         for (int var16 = 0; var16 < 4; var16++) {
            long var17 = var2 + var16 * 36L;
            float var19 = MemoryUtil.memGetFloat(var17 + 12L);
            float var20 = MemoryUtil.memGetFloat(var17 + 16L);
            var58 = Math.min(var58, var19);
            var7 = Math.max(var7, var19);
            var6 = Math.min(var6, var20);
            var8 = Math.max(var8, var20);
            var9 += (MemoryUtil.memGetByte(var17 + 20L) & 255) / 1020.0F;
            var10 += (MemoryUtil.memGetByte(var17 + 21L) & 255) / 1020.0F;
            var11 += (MemoryUtil.memGetByte(var17 + 22L) & 255) / 1020.0F;
            var12 += (MemoryUtil.memGetByte(var17 + 23L) & 255) / 1020.0F;
            var13 += (MemoryUtil.memGetShort(var17 + 26L) & '\uffff') / 131068.0F;
            var14 += FxBloom.gain((MemoryUtil.memGetByte(var17 + 35L) & 255) - 2) / 4.0;
         }

         if (FxAtlas.means(var58, var6, var7, var8, this.means)) {
            boolean var59 = (MemoryUtil.memGetByte(var2 + 33L) & 255) > 69 && var12 > 0.004F;
            double[] var60 = new double[3];
            double var18;
            if (var59) {
               var60[0] = Math.pow(Math.min(1.0F, var9 / var12), 2.2) * var12 * this.means[0];
               var60[1] = Math.pow(Math.min(1.0F, var10 / var12), 2.2) * var12 * this.means[1];
               var60[2] = Math.pow(Math.min(1.0F, var11 / var12), 2.2) * var12 * this.means[2];
               var18 = var12 * this.means[6];
            } else {
               var60[0] = Math.pow(var9, 2.2) * this.means[3];
               var60[1] = Math.pow(var10, 2.2) * this.means[4];
               var60[2] = Math.pow(var11, 2.2) * this.means[5];
               var18 = 0.0;
            }

            double var61 = this.places[3 * var57];
            double var22 = FxBloom.SPOT_COVER * Math.pow(6.0 * this.glowTexel, 2.0);
            double var24 = var61 / var57 / var22;
            double var26 = var60[0] * var14 * var24;
            double var28 = var60[1] * var14 * var24;
            double var30 = var60[2] * var14 * var24;
            double var32 = Math.min(1.0, var18 * var24);
            double var34 = Math.max(var26, Math.max(var28, var30));
            if (!(var34 <= 0.0) || !(var32 <= 0.0)) {
               int var36 = FxBloom.magnitude(var34) & 65535 | FxBloom.magnitude(var32) << 16;
               float var37 = var34 > 0.0 ? (float)(var26 / var34) : 0.0F;
               float var38 = var34 > 0.0 ? (float)(var28 / var34) : 0.0F;
               float var39 = var34 > 0.0 ? (float)(var30 / var34) : 0.0F;
               float var40 = Math.max(0, MemoryUtil.memGetShort(var2 + 24L)) / 16.0F;
               float var41 = (MemoryUtil.memGetByte(var2 + 32L) & 255) / 127.0F;
               float var42 = this.keys[var1];

               for (int var43 = 0; var43 < 4; var43++) {
                  MemoryUtil.memPutByte(var2 + var43 * 36L + 35L, (byte)1);
               }

               byte var62 = this.nearest;
               byte var44 = this.opacity;
               byte var45 = this.emit;
               short var46 = this.probe;
               this.spotting = true;
               this.nearest = 64;
               this.opacity = 0;
               this.probe = 0;
               this.emit = -126;
               FxAtlas.Sprite var47 = FxAtlas.glow();

               for (int var48 = 0; var48 < var57; var48++) {
                  double var49 = this.places[3 * var48];
                  double var51 = this.places[3 * var48 + 1];
                  double var53 = this.places[3 * var48 + 2];
                  double var55 = 3.0 * this.glowTexel * Math.sqrt(var49 * var49 + var51 * var51 + var53 * var53);
                  this.billboard(
                     (float)var49, (float)var51, (float)var53, var42, (float)var55, 0.0F, var47, var37, var38, var39, 1.0F, var40, var13, var36, var41
                  );
               }

               this.nearest = var62;
               this.opacity = var44;
               this.emit = var45;
               this.probe = var46;
               this.spotting = false;
            }
         }
      }
   }

   public void billboard(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      FxAtlas.Sprite var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      int var14,
      float var15
   ) {
      this.billboard(var1, var2, var3, var4, var5, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, var15);
   }

   public void billboard(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      FxAtlas.Sprite var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      int var15,
      float var16
   ) {
      float var17 = Mth.cos(var7);
      float var18 = Mth.sin(var7);
      float var19 = (this.left.x * var17 + this.up.x * var18) * var5;
      float var20 = (this.left.y * var17 + this.up.y * var18) * var5;
      float var21 = (this.left.z * var17 + this.up.z * var18) * var5;
      float var22 = (-this.left.x * var18 + this.up.x * var17) * var6;
      float var23 = (-this.left.y * var18 + this.up.y * var17) * var6;
      float var24 = (-this.left.z * var18 + this.up.z * var17) * var6;
      this.quad(var4);
      this.vertex(var1 - var19 - var22, var2 - var20 - var23, var3 - var21 - var24, var8.u1(), var8.v1(), var9, var10, var11, var12, var13, var14, var15, var16);
      this.vertex(var1 - var19 + var22, var2 - var20 + var23, var3 - var21 + var24, var8.u1(), var8.v0(), var9, var10, var11, var12, var13, var14, var15, var16);
      this.vertex(var1 + var19 + var22, var2 + var20 + var23, var3 + var21 + var24, var8.u0(), var8.v0(), var9, var10, var11, var12, var13, var14, var15, var16);
      this.vertex(var1 + var19 - var22, var2 + var20 - var23, var3 + var21 - var24, var8.u0(), var8.v1(), var9, var10, var11, var12, var13, var14, var15, var16);
   }

   public void flat(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      FxAtlas.Sprite var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      int var14,
      float var15
   ) {
      float var16 = this.left.x;
      float var17 = this.left.z;
      float var18 = Mth.sqrt(var16 * var16 + var17 * var17);
      if (var18 < 1.0E-6F) {
         var16 = 1.0F;
         var17 = 0.0F;
      } else {
         var16 /= var18;
         var17 /= var18;
      }

      float var19 = var16 * var5;
      float var20 = var17 * var5;
      float var21 = -var17 * var6;
      float var22 = var16 * var6;
      this.quad(var4);
      this.vertex(var1 - var19 - var21, var2, var3 - var20 - var22, var7.u1(), var7.v1(), var8, var9, var10, var11, var12, var13, var14, var15);
      this.vertex(var1 - var19 + var21, var2, var3 - var20 + var22, var7.u1(), var7.v0(), var8, var9, var10, var11, var12, var13, var14, var15);
      this.vertex(var1 + var19 + var21, var2, var3 + var20 + var22, var7.u0(), var7.v0(), var8, var9, var10, var11, var12, var13, var14, var15);
      this.vertex(var1 + var19 - var21, var2, var3 + var20 - var22, var7.u0(), var7.v1(), var8, var9, var10, var11, var12, var13, var14, var15);
   }

   public void facePosition(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      FxAtlas.Sprite var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      int var14,
      float var15
   ) {
      PuffGeometry.face(var1, var2, var3, var5, var6, this.puff);
      if (this.nearest <= -13 && this.nearest >= -50) {
         var14 = PuffGeometry.faceLight(var1, var2, var3, var7.u1() < var7.u0());
      }

      this.puff(var4, var7, var8, var9, var10, var11, var12, var13, var14, var15);
   }

   public void flat(
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      double var7,
      FxAtlas.Sprite var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      int var16,
      float var17
   ) {
      PuffGeometry.flat(var1, var2, var3, var5, var6, var7, this.puff);
      if (this.nearest <= -13 && this.nearest >= -50) {
         var16 = PuffGeometry.flatLight(var7, var9.u1() < var9.u0());
      }

      this.puff(var4, var9, var10, var11, var12, var13, var14, var15, var16, var17);
   }

   private void puff(float var1, FxAtlas.Sprite var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, float var10) {
      this.quad(var1);

      for (int var11 = 0; var11 < 4; var11++) {
         this.vertex(
            (float)this.puff[3 * var11],
            (float)this.puff[3 * var11 + 1],
            (float)this.puff[3 * var11 + 2],
            var11 < 2 ? var2.u1() : var2.u0(),
            var11 != 0 && var11 != 3 ? var2.v0() : var2.v1(),
            var3,
            var4,
            var5,
            var6,
            var7,
            var8,
            var9,
            var10
         );
      }
   }

   boolean prepare() {
      this.glowFrom = this.n;
      if (this.n == 0) {
         return false;
      } else {
         int[] var1 = this.sort.sort(this.keys, this.n);
         this.drawn = var1;
         this.glowFrom = this.glowStart(var1);
         this.out.begin(Mode.QUADS, FORMAT);

         for (int var2 = 0; var2 < this.n; var2++) {
            this.out.putBulkData(MemoryUtil.memByteBuffer(this.stage + var1[var2] * 144L, 144));
         }

         RenderedBuffer var4 = this.out.endOrDiscardIfEmpty();
         if (var4 == null) {
            this.glowFrom = this.n;
            return false;
         } else {
            VertexBuffer var3 = FORMAT.getImmediateDrawVertexBuffer();
            var3.bind();
            var3.upload(var4);
            return true;
         }
      }
   }

   void drawRange(ShaderInstance var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      this.drawRange(var1, var2, var3, var4, var5, var6, var7, -1, 0);
   }

   void drawRange(ShaderInstance var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, int var9) {
      if (var3 > var2) {
         this.passBegin(var1, var4, var5, var6, var7, var8, var9);
         IndexType var10 = RenderSystem.getSequentialBuffer(Mode.QUADS).type();
         GL11.glDrawElements(4, (var3 - var2) * 6, var10.asGLType, var2 * 6L * var10.bytes);
         this.passEnd(var1, var8, var7);
      }
   }

   void passBegin(ShaderInstance var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      VertexBuffer var8 = FORMAT.getImmediateDrawVertexBuffer();
      var8.bind();
      ShaderDefaults.apply(var1, Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
      boolean var9 = var2 >= 0;
      if (var9) {
         var1.setSampler("Sampler1", var2);
      }

      var1.safeGetUniform("FxGlowPass").set(0.0F, var9 ? 2.0F : 1.0F);
      var1.safeGetUniform("FxHalf").set(var9 ? 1.0F : 0.0F);
      var1.safeGetUniform("FxHalfSplit").set(var3, 0.0F, var5, 0.0F);
      var1.safeGetUniform("FxHalfClip").set(var6 >= 0 ? 1.0F : 0.0F, var7, 0.0F, 0.0F);
      ShaderDefaults.bind(var1);
      if (var6 >= 0) {
         int var10 = GlStateManager._getActiveTexture();
         GlStateManager._activeTexture(33999);
         GL11.glBindTexture(3553, var6);
         GlStateManager._activeTexture(var10);
         Uniform.uploadInteger(Uniform.glGetUniformLocation(var1.getId(), "HalfRect"), 15);

         for (int var11 = 0; var11 < 4; var11++) {
            GL11.glEnable(12288 + var11);
         }
      }

      if (var3 > 0) {
         int var12 = GlStateManager._getActiveTexture();
         GlStateManager._activeTexture(33996);
         GL11.glBindTexture(3553, var4);
         GlStateManager._activeTexture(var12);
         Uniform.uploadInteger(Uniform.glGetUniformLocation(var1.getId(), "HalfCut"), 12);
      }
   }

   void passEnd(ShaderInstance var1, int var2, int var3) {
      var1.clear();
      if (var2 >= 0) {
         for (int var4 = 0; var4 < 4; var4++) {
            GL11.glDisable(12288 + var4);
         }
      }

      var1.safeGetUniform("FxGlowPass").set(0.0F, 1.0F);
      var1.safeGetUniform("FxHalf").set(0.0F);
      var1.safeGetUniform("FxHalfSplit").set(0.0F, 0.0F, var3, 0.0F);
      var1.safeGetUniform("FxHalfClip").set(0.0F, 0.0F, 0.0F, 0.0F);
   }

   int[][] partRuns() {
      return runs(this.parts, this.drawn, this.n);
   }

   static void multiDraw(int[] var0) {
      int var1 = var0.length / 2;
      if (var1 != 0) {
         IndexType var2 = RenderSystem.getSequentialBuffer(Mode.QUADS).type();
         IntBuffer var3 = MemoryUtil.memAllocInt(var1);
         PointerBuffer var4 = MemoryUtil.memAllocPointer(var1);

         try {
            for (int var5 = 0; var5 < var1; var5++) {
               var3.put(var0[2 * var5 + 1] * 6);
               var4.put(var0[2 * var5] * 6L * var2.bytes);
            }

            GL14.glMultiDrawElements(4, var3.flip(), var2.asGLType, (PointerBuffer)var4.flip());
         } finally {
            MemoryUtil.memFree(var3);
            MemoryUtil.memFree(var4);
         }
      }
   }

   void screen(Matrix4fc var1, int var2, int var3, int var4, double var5, boolean[] var7, int[] var8) {
      int var9 = (var2 + var4 - 1) / var4 - 1;
      int var10 = (var3 + var4 - 1) / var4 - 1;
      Vector4f var11 = SCREEN;
      float[] var12 = SCREEN_X;
      float[] var13 = SCREEN_Y;

      for (int var14 = 0; var14 < this.n; var14++) {
         int var15 = this.drawn[var14];
         long var16 = this.stage + var15 * 144L;
         boolean var18 = false;
         float var19 = Float.MAX_VALUE;
         float var20 = Float.MAX_VALUE;
         float var21 = -Float.MAX_VALUE;
         float var22 = -Float.MAX_VALUE;

         for (int var23 = 0; var23 < 4; var23++) {
            long var24 = var16 + var23 * 36L;
            var1.transform(var11.set(MemoryUtil.memGetFloat(var24), MemoryUtil.memGetFloat(var24 + 4L), MemoryUtil.memGetFloat(var24 + 8L), 1.0F));
            if (!(var11.w > 1.0E-5F)) {
               var18 = true;
            } else {
               var12[var23] = (var11.x / var11.w + 1.0F) * 0.5F * var2;
               var13[var23] = (var11.y / var11.w + 1.0F) * 0.5F * var3;
               var19 = Math.min(var19, var12[var23]);
               var20 = Math.min(var20, var13[var23]);
               var21 = Math.max(var21, var12[var23]);
               var22 = Math.max(var22, var13[var23]);
            }
         }

         int var26 = 4 * var14;
         if (var18) {
            var8[var26] = 0;
            var8[var26 + 1] = 0;
            var8[var26 + 2] = var9;
            var8[var26 + 3] = var10;
         } else {
            var8[var26] = Math.max(0, (int)Math.floor(var19 / var4));
            var8[var26 + 1] = Math.max(0, (int)Math.floor(var20 / var4));
            var8[var26 + 2] = Math.min(var9, (int)Math.floor(var21 / var4));
            var8[var26 + 3] = Math.min(var10, (int)Math.floor(var22 / var4));
            if (var21 < 0.0F || var22 < 0.0F || var19 >= var2 || var20 >= var3) {
               var8[var26] = var9 + 1;
            }
         }

         byte var27 = this.parts[var15];
         boolean var25 = var27 == FxQuads.Part.CLUBS.ordinal() || var27 == FxQuads.Part.VEIL.ordinal() || var27 == FxQuads.Part.GLARE.ordinal();
         if (var25 && !var18) {
            var25 = Math.min(Math.hypot(var12[1] - var12[0], var13[1] - var13[0]), Math.hypot(var12[2] - var12[1], var13[2] - var13[1])) >= var5;
         }

         var7[var14] = var25;
      }
   }

   private int glowStart(int[] var1) {
      for (int var2 = 0; var2 < this.n; var2++) {
         if (this.keys[var1[var2]] <= this.glowReach) {
            return var2;
         }
      }

      return this.n;
   }

   int glowStart() {
      return this.glowStart(this.sort.sort(this.keys, this.n));
   }

   boolean drawGlow(ShaderInstance var1) {
      if (this.glowFrom >= this.n) {
         return false;
      } else {
         VertexBuffer var2 = FORMAT.getImmediateDrawVertexBuffer();
         var2.bind();
         ShaderDefaults.apply(var1, Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
         ShaderDefaults.bind(var1);
         IndexType var3 = RenderSystem.getSequentialBuffer(Mode.QUADS).type();
         GL11.glDrawElements(4, (this.n - this.glowFrom) * 6, var3.asGLType, this.glowFrom * 6L * var3.bytes);
         var1.clear();
         return true;
      }
   }

   void drawParts(ShaderInstance var1, LayerTimes.PartClock var2) {
      if (!HalfPass.drawParts(this, var1, var2)) {
         int[][] var3 = runs(this.parts, this.drawn, this.n);
         VertexBuffer var4 = FORMAT.getImmediateDrawVertexBuffer();
         var4.bind();
         ShaderDefaults.apply(var1, Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
         ShaderDefaults.bind(var1);
         IndexType var5 = RenderSystem.getSequentialBuffer(Mode.QUADS).type();
         var2.start();

         for (int var6 = 0; var6 < var3.length; var6++) {
            int[] var7 = var3[var6];
            int var8 = var7.length / 2;
            int var9 = 0;
            IntBuffer var10 = var8 > 0 ? MemoryUtil.memAllocInt(var8) : null;
            PointerBuffer var11 = var8 > 0 ? MemoryUtil.memAllocPointer(var8) : null;

            try {
               for (int var12 = 0; var12 < var8; var12++) {
                  var10.put(var7[2 * var12 + 1] * 6);
                  var11.put(var7[2 * var12] * 6L * var5.bytes);
                  var9 += var7[2 * var12 + 1];
               }

               var2.begin(var6);
               if (var8 > 0) {
                  GL14.glMultiDrawElements(4, var10.flip(), var5.asGLType, (PointerBuffer)var11.flip());
               }

               var2.end(var6, var9, var8);
            } finally {
               if (var10 != null) {
                  MemoryUtil.memFree(var10);
               }

               if (var11 != null) {
                  MemoryUtil.memFree(var11);
               }
            }
         }

         var1.clear();
      }
   }

   static int[][] runs(byte[] var0, int[] var1, int var2) {
      int[] var3 = new int[FxQuads.Part.values().length];

      for (int var4 = 0; var4 < var2; var4++) {
         if (var4 == 0 || var0[var1[var4 - 1]] != var0[var1[var4]]) {
            var3[var0[var1[var4]]]++;
         }
      }

      int[][] var12 = new int[var3.length][];

      for (int var5 = 0; var5 < var3.length; var5++) {
         var12[var5] = new int[2 * var3[var5]];
      }

      int[] var13 = new int[var3.length];
      int var9 = 0;

      while (var9 < var2) {
         byte var10 = var0[var1[var9]];
         int var6 = var9;

         while (var9 < var2 && var0[var1[var9]] == var10) {
            var9++;
         }

         int[] var7 = var12[var10];
         int var11 = var13[var10];
         int var8 = var13[var10];
         var13[var10] = var11 + 1;
         var7[var8] = var6;
         var7 = var12[var10];
         var11 = var13[var10];
         var8 = var13[var10];
         var13[var10] = var11 + 1;
         var7[var8] = var9 - var6;
      }

      return var12;
   }

   public float key(int var1) {
      return this.keys[var1];
   }

   int sortedIndex(int var1) {
      return this.drawn[var1];
   }

   public FxQuads.Part partOf(int var1) {
      return FxQuads.Part.values()[this.parts[var1]];
   }

   private void grow() {
      int var1 = Math.max(1024, this.capacity * 2);
      long var2 = this.stage == 0L ? MemoryUtil.nmemAlloc(var1 * 144L) : MemoryUtil.nmemRealloc(this.stage, var1 * 144L);
      if (var2 == 0L) {
         throw new OutOfMemoryError("Effects layer: out of memory for " + var1 + " quads");
      } else {
         this.stage = var2;
         this.capacity = var1;
         this.keys = Arrays.copyOf(this.keys, var1);
         this.emits = Arrays.copyOf(this.emits, var1);
         this.parts = Arrays.copyOf(this.parts, var1);
      }
   }

   private static byte unorm(float var0) {
      return (byte)(Mth.clamp(var0, 0.0F, 1.0F) * 255.0F + 0.5F);
   }

   static final class FarFirst {
      private static final int RADIX = 11;
      private static final int BUCKETS = 2048;
      private final int[] counts = new int[2048];
      private int[] order = new int[0];
      private int[] spare = new int[0];
      private int[] bits = new int[0];
      private int[] spareBits = new int[0];

      int[] sort(float[] var1, int var2) {
         if (this.order.length < var2) {
            int var3 = Math.max(var2, this.order.length * 2);
            this.order = new int[var3];
            this.spare = new int[var3];
            this.bits = new int[var3];
            this.spareBits = new int[var3];
         }

         int[] var12 = this.order;
         int[] var4 = this.spare;
         int[] var5 = this.bits;
         int[] var6 = this.spareBits;

         for (int var7 = 0; var7 < var2; var7++) {
            var12[var7] = var7;
            var5[var7] = ~Float.floatToRawIntBits(var1[var7]);
         }

         for (byte var13 = 0; var13 < 32; var13 += 11) {
            Arrays.fill(this.counts, 0);

            for (int var8 = 0; var8 < var2; var8++) {
               this.counts[var5[var8] >>> var13 & 2047]++;
            }

            int var14 = 0;

            for (int var9 = 0; var14 < 2048; var14++) {
               int var10 = this.counts[var14];
               this.counts[var14] = var9;
               var9 += var10;
            }

            for (int var15 = 0; var15 < var2; var15++) {
               int var18 = var5[var15] >>> var13 & 2047;
               int var19 = this.counts[var5[var15] >>> var13 & 2047];
               this.counts[var18] = this.counts[var5[var15] >>> var13 & 2047] + 1;
               var4[var19] = var12[var15];
               var6[var19] = var5[var15];
            }

            int[] var16 = var12;
            var12 = var4;
            var4 = var16;
            int[] var17 = var5;
            var5 = var6;
            var6 = var17;
         }

         this.order = var12;
         this.spare = var4;
         this.bits = var5;
         this.spareBits = var6;
         return var12;
      }
   }

   public static enum Part {
      CLUBS,
      VEIL,
      RIBBONS,
      FIRE,
      GLARE,
      PARTICLES,
      DEBRIS,
      OTHER;

      final String label = this.name().toLowerCase(Locale.ROOT);
   }
}
