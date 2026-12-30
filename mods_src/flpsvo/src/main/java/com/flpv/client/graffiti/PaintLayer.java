package com.flpv.client.graffiti;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class PaintLayer {
   private static int counter;
   public final PaintMesh mesh;
   public final NativeImage image;
   public final DynamicTexture texture;
   public final ResourceLocation location;
   public final RenderType renderType;
   public final boolean[] painted;
   public boolean dirty;
   private boolean closed;
   private int dirtyMinX = Integer.MAX_VALUE;
   private int dirtyMinY = Integer.MAX_VALUE;
   private int dirtyMaxX = -1;
   private int dirtyMaxY = -1;
   private boolean dirtyAll = true;

   private void touch(int var1, int var2) {
      if (var1 < this.dirtyMinX) {
         this.dirtyMinX = var1;
      }

      if (var2 < this.dirtyMinY) {
         this.dirtyMinY = var2;
      }

      if (var1 > this.dirtyMaxX) {
         this.dirtyMaxX = var1;
      }

      if (var2 > this.dirtyMaxY) {
         this.dirtyMaxY = var2;
      }

      this.dirty = true;
   }

   public PaintLayer(PaintMesh var1, byte[] var2) {
      this.mesh = var1;
      NativeImage var3 = null;
      if (var2 != null && var2.length > 0) {
         try {
            NativeImage var4 = NativeImage.read(Format.RGBA, new ByteArrayInputStream(var2));
            if (var4.getWidth() == var1.width && var4.getHeight() == var1.height) {
               var3 = var4;
            } else {
               FLPV.LOGGER
                  .warn(
                     "Paint: the saved drawing is {}x{}, the model wants {}x{}: dropped",
                     new Object[]{var4.getWidth(), var4.getHeight(), var1.width, var1.height}
                  );
               var4.close();
            }
         } catch (Exception var13) {
            FLPV.LOGGER.warn("Paint: cannot read a saved drawing", var13);
         }
      }

      boolean var14 = var3 != null;
      if (var3 == null) {
         var3 = new NativeImage(Format.RGBA, var1.width, var1.height, true);
         var3.fillRect(0, 0, var1.width, var1.height, 0);
      }

      this.image = var3;
      this.painted = new boolean[var1.charts.length];
      if (var14) {
         int[] var5 = var3.getPixelsRGBA();
         int var6 = var1.width;

         for (int var7 = 0; var7 < this.painted.length; var7++) {
            PaintMesh.Chart var8 = var1.charts[var7];
            boolean var9 = false;

            for (int var10 = 0; var10 < var8.ph && !var9; var10++) {
               int var11 = (var8.py + var10) * var6 + var8.px;

               for (int var12 = 0; var12 < var8.pw; var12++) {
                  if (var5[var11 + var12] >>> 24 != 0) {
                     var9 = true;
                     break;
                  }
               }
            }

            this.painted[var7] = var9;
         }
      }

      this.texture = new DynamicTexture(var3);
      this.location = new ResourceLocation("flpv", "paint/" + ++counter);
      Minecraft.getInstance().getTextureManager().register(this.location, this.texture);
      this.renderType = PaintRenderTypes.paint(this.location);
      this.dirty = true;
   }

   public void close() {
      if (!this.closed) {
         this.closed = true;

         try {
            Minecraft.getInstance().getTextureManager().release(this.location);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("Paint: cannot release a texture", var2);
         }
      }
   }

   public void upload() {
      if (this.dirty && !this.closed) {
         this.dirty = false;
         if (!this.dirtyAll && this.dirtyMaxX >= 0) {
            int var1 = Math.max(0, this.dirtyMinX);
            int var2 = Math.max(0, this.dirtyMinY);
            int var3 = Math.min(this.mesh.width, this.dirtyMaxX + 1) - var1;
            int var4 = Math.min(this.mesh.height, this.dirtyMaxY + 1) - var2;
            if (var3 > 0 && var4 > 0) {
               this.texture.bind();
               this.image.upload(0, var1, var2, var1, var2, var3, var4, false, false, false, false);
            }
         } else {
            this.dirtyAll = false;
            this.texture.upload();
         }

         this.dirtyMinX = Integer.MAX_VALUE;
         this.dirtyMinY = Integer.MAX_VALUE;
         this.dirtyMaxX = -1;
         this.dirtyMaxY = -1;
      }
   }

   public boolean hasPaint() {
      for (boolean var4 : this.painted) {
         if (var4) {
            return true;
         }
      }

      return false;
   }

   public byte[] exportPng() {
      try {
         return this.image.asByteArray();
      } catch (Exception var2) {
         FLPV.LOGGER.warn("Paint: cannot encode the drawing", var2);
         return new byte[0];
      }
   }

   public void clear() {
      this.image.fillRect(0, 0, this.mesh.width, this.mesh.height, 0);
      Arrays.fill(this.painted, false);
      this.dirtyAll = true;
      this.dirty = true;
   }

   static int over(int var0, int var1) {
      int var2 = var1 >>> 24 & 0xFF;
      if (var2 == 0) {
         return var0;
      } else {
         int var3 = var0 >>> 24 & 0xFF;
         if (var2 != 255 && var3 != 0) {
            float var4 = var2 / 255.0F;
            float var5 = var3 / 255.0F;
            float var6 = var4 + var5 * (1.0F - var4);
            float var7 = ((var1 & 0xFF) * var4 + (var0 & 0xFF) * var5 * (1.0F - var4)) / var6;
            float var8 = ((var1 >> 8 & 0xFF) * var4 + (var0 >> 8 & 0xFF) * var5 * (1.0F - var4)) / var6;
            float var9 = ((var1 >> 16 & 0xFF) * var4 + (var0 >> 16 & 0xFF) * var5 * (1.0F - var4)) / var6;
            return Math.round(var6 * 255.0F) << 24 | Math.round(var9) << 16 | Math.round(var8) << 8 | Math.round(var7);
         } else {
            return var1;
         }
      }
   }

   private static double coverage(
      PaintLayer.Shape var0,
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
      Random var11
   ) {
      double var12 = Math.sqrt(var1 * var1 + var2 * var2 + var3 * var3);
      double var14 = var1 * var4 + var2 * var5 + var3 * var6;
      double var16 = var1 * var7 + var2 * var8 + var3 * var9;

      return switch (var0) {
         case ROUND -> var12 <= var10 ? 1.0 : 0.0;
         case SOFT -> var12 >= var10 ? 0.0 : Math.pow(1.0 - var12 / var10, 1.4);
         case SQUARE -> Math.abs(var14) <= var10 && Math.abs(var16) <= var10 ? 1.0 : 0.0;
         case DIAMOND -> Math.abs(var14) + Math.abs(var16) <= var10 ? 1.0 : 0.0;
         case SPRAY -> var12 <= var10 && var11.nextDouble() < 0.3 * (1.25 - var12 / var10) ? 1.0 : 0.0;
         case FLAT -> Math.abs(var14) <= var10 && Math.abs(var16) <= Math.max(var10 / 3.0, 0.0) ? 1.0 : 0.0;
      };
   }

   public void stampGroup(
      PaintLayer.Stroke var1, int var2, float[] var3, float[] var4, int var5, float[] var6, float[] var7, float[] var8, PaintLayer.Brush var9
   ) {
      float var10 = this.mesh.texel;
      float var11 = Math.max(var9.radius(), var10 * 0.75F);

      for (int var15 : this.mesh.groupCharts[var2]) {
         PaintMesh.Chart var16 = this.mesh.charts[var15];
         float var17 = var3[0] - var16.cx;
         float var18 = var3[1] - var16.cy;
         float var19 = var3[2] - var16.cz;
         float var20 = var16.radius + var11;
         if (!(var17 * var17 + var18 * var18 + var19 * var19 > var20 * var20)
            && var16.nx * var6[0] + var16.ny * var6[1] + var16.nz * var6[2] > 0.0F == var5 > 0
            && !(var16.nx * var4[0] + var16.ny * var4[1] + var16.nz * var4[2] < 0.25F)) {
            float var21 = var3[0] - var16.ox;
            float var22 = var3[1] - var16.oy;
            float var23 = var3[2] - var16.oz;
            float var24 = var21 * var16.nx + var22 * var16.ny + var23 * var16.nz;
            if (!(Math.abs(var24) > var11)) {
               float var25 = var21 * var16.ux + var22 * var16.uy + var23 * var16.uz;
               float var26 = var21 * var16.vx + var22 * var16.vy + var23 * var16.vz;
               float var27 = (float)Math.sqrt(var11 * var11 - var24 * var24);
               int var28 = Math.max(0, (int)Math.floor((var25 - var27 - var16.minA) / var10) + 1);
               int var29 = Math.min(var16.pw - 1, (int)Math.floor((var25 + var27 - var16.minA) / var10) + 1);
               int var30 = Math.max(0, (int)Math.floor((var26 - var27 - var16.minB) / var10) + 1);
               int var31 = Math.min(var16.ph - 1, (int)Math.floor((var26 + var27 - var16.minB) / var10) + 1);

               for (int var32 = var30; var32 <= var31; var32++) {
                  float var33 = var16.minB + (var32 - 1 + 0.5F) * var10;

                  for (int var34 = var28; var34 <= var29; var34++) {
                     float var35 = var16.minA + (var34 - 1 + 0.5F) * var10;
                     float var36 = var16.ox + var16.ux * var35 + var16.vx * var33 - var3[0];
                     float var37 = var16.oy + var16.uy * var35 + var16.vy * var33 - var3[1];
                     float var38 = var16.oz + var16.uz * var35 + var16.vz * var33 - var3[2];
                     double var39 = coverage(var9.shape(), var36, var37, var38, var7[0], var7[1], var7[2], var8[0], var8[1], var8[2], var11, var1.random);
                     if (!(var39 <= 0.0)) {
                        int var41 = var16.px + var34;
                        int var42 = var16.py + var32;
                        if (var41 >= 0 && var42 >= 0 && var41 < this.mesh.width && var42 < this.mesh.height) {
                           int var43 = var42 * this.mesh.width + var41;
                           int[] var44 = var1.touched.get(var43);
                           if (var44 == null) {
                              var44 = new int[]{this.image.getPixelRGBA(var41, var42), 0};
                              var1.touched.put(var43, var44);
                           }

                           int var45 = Math.max(var44[1], (int)Math.round(var39 * 255.0));
                           var44[1] = var45;
                           float var46 = var45 / 255.0F * var9.opacity();
                           int var47;
                           if (var9.erase()) {
                              int var48 = var44[0] >>> 24 & 0xFF;
                              int var49 = Math.max(0, Math.round(var48 * (1.0F - var46)));
                              var47 = var49 == 0 ? 0 : var49 << 24 | var44[0] & 16777215;
                           } else {
                              int var50 = Math.max(1, Math.round(255.0F * var46));
                              var47 = over(var44[0], var50 << 24 | var9.abgr() & 16777215);
                           }

                           this.image.setPixelRGBA(var41, var42, var47);
                           if ((var47 >>> 24 & 0xFF) != 0) {
                              this.painted[var15] = true;
                           }

                           this.touch(var41, var42);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void revert(PaintLayer.Stroke var1) {
      for (Entry var3 : var1.touched.entrySet()) {
         int var4 = (Integer)var3.getKey() % this.mesh.width;
         int var5 = (Integer)var3.getKey() / this.mesh.width;
         this.image.setPixelRGBA(var4, var5, ((int[])var3.getValue())[0]);
         this.touch(var4, var5);
      }
   }

   public record Brush(PaintLayer.Shape shape, float radius, int abgr, float opacity, boolean erase) {
   }

   public static enum Shape {
      ROUND,
      SOFT,
      SQUARE,
      DIAMOND,
      SPRAY,
      FLAT;
   }

   public static final class Stroke {
      final Map<Integer, int[]> touched = new HashMap<>();
      final Random random = new Random(17L);

      public boolean isEmpty() {
         return this.touched.isEmpty();
      }
   }
}
