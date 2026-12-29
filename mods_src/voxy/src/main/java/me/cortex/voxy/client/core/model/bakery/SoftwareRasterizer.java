package me.cortex.voxy.client.core.model.bakery;

import java.util.Arrays;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class SoftwareRasterizer {
   public static final int TARGET_SIZE = 16;
   private final Vector4f scratch = new Vector4f();
   private final Vector3f scratch1 = new Vector3f();
   private final Vector3f scratch2 = new Vector3f();
   private final Vector3f scratch3 = new Vector3f();
   private final Vector3f scratch4 = new Vector3f();
   private final Vector3f qmuv1 = new Vector3f();
   private final Vector3f qmuv2 = new Vector3f();
   private final Vector3f qmuv3 = new Vector3f();
   private final Vector3f qmuv4 = new Vector3f();
   private final Vector3f scratchR1 = new Vector3f();
   private final Vector3f scratchR2 = new Vector3f();
   private final Vector3f scratchR3 = new Vector3f();
   private final Vector3f a1 = new Vector3f();
   private final Vector3f a2 = new Vector3f();
   private final Vector3f a3 = new Vector3f();
   private static final long DEPTH_MASK = -1099511627776L;
   private static final long CLEAR_VALUE = -1099511627776L;
   private final long[] framebuffer = new long[256];
   private boolean cullBackFace;
   private boolean doTheBlending;
   private int samplerWidth;
   private int samplerHeight;
   private int[] samplerTexture;

   public void setFaceCull(boolean isBackFaceCulling) {
      this.cullBackFace = isBackFaceCulling;
   }

   public void setBlending(boolean blending) {
      this.doTheBlending = blending;
   }

   public void setSamplerTexture(int[] texture, int width, int height) {
      if (texture.length != width * height) {
         throw new IllegalArgumentException();
      } else {
         this.samplerTexture = texture;
         this.samplerWidth = width;
         this.samplerHeight = height;
      }
   }

   private int sampleTexture(float u, float v) {
      int pu = Math.max(0, Math.min(Math.round(u * (float)this.samplerWidth - 0.5F), this.samplerWidth - 1));
      int pv = Math.max(0, Math.min(Math.round(v * (float)this.samplerHeight - 0.5F), this.samplerHeight - 1));
      return this.samplerTexture[this.samplerWidth * pv + pu];
   }

   public void clear() {
      Arrays.fill(this.framebuffer, -1099511627776L);
   }

   public void raster(Matrix4f mvp, ReuseVertexConsumer vertices) {
      if (!vertices.isEmpty()) {
         int qc = vertices.quadCount();

         for (int i = 0; i < qc; i++) {
            this.rasterQuad(mvp, vertices.getAddress() + 96L * (long)i);
         }
      }
   }

   private void rasterQuad(Matrix4f transform, long addr) {
      this.loadTransformPos(transform, addr, 0, this.scratch1, this.qmuv1);
      this.loadTransformPos(transform, addr, 1, this.scratch2, this.qmuv2);
      this.loadTransformPos(transform, addr, 2, this.scratch3, this.qmuv3);
      this.loadTransformPos(transform, addr, 3, this.scratch4, this.qmuv4);
      this.scratchR1.set(this.scratch1);
      this.scratchR2.set(this.scratch2);
      this.scratchR3.set(this.scratch3);
      this.a1.set(this.qmuv1);
      this.a2.set(this.qmuv2);
      this.a3.set(this.qmuv3);
      this.rasterTriangle();
      this.scratchR1.set(this.scratch3);
      this.scratchR2.set(this.scratch4);
      this.scratchR3.set(this.scratch1);
      this.a1.set(this.qmuv3);
      this.a2.set(this.qmuv4);
      this.a3.set(this.qmuv1);
      this.rasterTriangle();
   }

   private void rasterTriangle() {
      Vector3f v1 = this.scratchR1;
      Vector3f v2 = this.scratchR2;
      Vector3f v3 = this.scratchR3;
      float area = edge(v1, v2, v3);
      if (area < 0.0F != this.cullBackFace) {
         if (!((double)Math.abs(area) < 0.001)) {
            int minX = Math.max((int)Math.floor((double)Math.min(Math.min(v1.x, v2.x), v3.x)), 0);
            int maxX = Math.min((int)Math.ceil((double)Math.max(Math.max(v1.x, v2.x), v3.x)), 15);
            int minY = Math.max((int)Math.floor((double)Math.min(Math.min(v1.y, v2.y), v3.y)), 0);
            int maxY = Math.min((int)Math.ceil((double)Math.max(Math.max(v1.y, v2.y), v3.y)), 15);
            float invArea = 1.0F / area;

            for (int py = minY; py <= maxY; py++) {
               for (int px = minX; px <= maxX; px++) {
                  float cx = (float)px + 0.5F;
                  float cy = (float)py + 0.5F;
                  float w1 = edge(v2, v3, cx, cy) * invArea;
                  float w2 = edge(v3, v1, cx, cy) * invArea;
                  float w3 = 1.0F - w1 - w2;
                  if (w1 >= 0.0F && w2 >= 0.0F && w3 >= 0.0F) {
                     this.rasterPixel(px + py * 16, w1, w2, w3);
                  }
               }
            }
         }
      }
   }

   private void rasterPixel(int index, float b1, float b2, float b3) {
      float z = Math.fma(b1, this.scratchR1.z, Math.fma(b2, this.scratchR2.z, b3 * this.scratchR3.z));
      z = Math.fma(z, 0.5F, 0.5F);
      if (z < 0.0F && -1.0E-6F <= z) {
         z = 0.0F;
      }

      if (!(z < 0.0F) && !(z > 1.0F)) {
         int meta = Float.floatToRawIntBits(this.a1.x);
         float u = Math.fma(b1, this.a1.y, Math.fma(b2, this.a2.y, b3 * this.a3.y));
         float v = Math.fma(b1, this.a1.z, Math.fma(b2, this.a2.z, b3 * this.a3.z));
         int colour = this.sampleTexture(u, v);
         int ALPHA_CUTOFF_THRESHOLD = 0;
         if ((meta & 1) == 0 || colour >>> 24 > 0) {
            this.framebuffer[index] = this.framebuffer[index] + 4294967296L;
            long depthVal = (long)((double)z * 1.6777215E7) << 40;
            if (depthVal == -1099511627776L) {
               depthVal--;
            }

            if (Long.compareUnsigned(this.framebuffer[index], depthVal) > 0) {
               this.framebuffer[index] = this.framebuffer[index] & 1099511627775L;
               this.framebuffer[index] = this.framebuffer[index] | depthVal;
               this.framebuffer[index] = this.framebuffer[index] & -549755813889L;
               this.framebuffer[index] = this.framebuffer[index] | (long)(meta & 4) << 37;
               this.framebuffer[index] = this.framebuffer[index] & ~Integer.toUnsignedLong(-1);
               if (this.doTheBlending) {
               }

               this.framebuffer[index] = this.framebuffer[index] | Integer.toUnsignedLong(colour);
            }
         }
      }
   }

   private static float edge(Vector3f a, Vector3f b, Vector3f c) {
      return (c.x - a.x) * (b.y - a.y) - (c.y - a.y) * (b.x - a.x);
   }

   private static float edge(Vector3f a, Vector3f b, float cx, float cy) {
      return (cx - a.x) * (b.y - a.y) - (cy - a.y) * (b.x - a.x);
   }

   private void loadTransformPos(Matrix4f transform, long addr, int vert, Vector3f out, Vector3f otherAttributesOut) {
      this.scratch.setFromAddress(addr + (long)(vert * 24));
      otherAttributesOut.setFromAddress(addr + (long)(vert * 24) + 12L);
      this.scratch.w = 1.0F;
      Vector4f vec = transform.transformProject(this.scratch);
      if (Math.abs(this.scratch.w - 1.0F) > 1.0E-6F) {
         throw new IllegalStateException();
      } else {
         out.set(maintainPrecision(Math.fma(vec.x, 0.5F, 0.5F) * 16.0F), maintainPrecision(Math.fma(vec.y, 0.5F, 0.5F) * 16.0F), vec.z);
      }
   }

   private static float maintainPrecision(float x) {
      return x;
   }

   public long[] getRawFramebuffer() {
      return this.framebuffer;
   }
}
