package com.fullfud.fullfud.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ExploredMapPainter {
   private static final int FOG = -15723496;
   private static final int HATCH = -15196894;
   private static final int SHADOW_REACH = 6;
   private final int size;
   private final int originX;
   private final int originZ;
   private final int blocksPerTexel;
   private final int perChunk;
   private final int chunks;
   private final boolean wide;
   private final int[] colour;
   private final short[] height;
   private final byte[] depth;
   private final int[] pixels;

   public ExploredMapPainter(int size, int originX, int originZ) {
      this(size, originX, originZ, false);
   }

   public ExploredMapPainter(int size, int originX, int originZ, boolean wide) {
      this.size = size;
      this.originX = originX;
      this.originZ = originZ;
      this.wide = wide;
      this.blocksPerTexel = wide ? 16 : 2;
      this.perChunk = wide ? 1 : 8;
      this.chunks = size / this.perChunk;
      this.colour = new int[size * size];
      this.height = new short[size * size];
      this.depth = new byte[size * size];
      this.pixels = new int[size * size];
   }

   public int originX() {
      return this.originX;
   }

   public int originZ() {
      return this.originZ;
   }

   public int[] paint(int since) {
      boolean fresh = since == Integer.MIN_VALUE;
      boolean[] changed = new boolean[this.chunks * this.chunks];
      int[] list = new int[fresh ? 0 : this.chunks * this.chunks];
      int[] count = new int[]{0};
      int firstX = this.originX >> 4;
      int firstZ = this.originZ >> 4;
      ExploredTerrain.forEachChunk(since, firstX, firstZ, firstX + this.chunks - 1, firstZ + this.chunks - 1, !this.wide, (chunkX, chunkZ, region, local) -> {
         int cxx = chunkX - firstX;
         int czx = chunkZ - firstZ;
         if (this.wide) {
            int i = czx * this.size + cxx;
            this.height[i] = (short)region.summaryHeight(local);
            this.depth[i] = (byte)region.summaryDepth(local);
            this.colour[i] = region.summaryColour(local);
         } else {
            if (!region.resident()) {
               return;
            }

            for (int tz = 0; tz < this.perChunk; tz++) {
               for (int tx = 0; tx < this.perChunk; tx++) {
                  int i = (czx * this.perChunk + tz) * this.size + cxx * this.perChunk + tx;
                  int k = tz * this.perChunk + tx;
                  this.height[i] = (short)region.height(local, k);
                  this.depth[i] = (byte)region.depth(local, k);
                  this.colour[i] = region.colour(local, k);
               }
            }
         }

         int c = czx * this.chunks + cxx;
         if (!fresh && !changed[c]) {
            changed[c] = true;
            list[count[0]++] = c;
         }
      });
      if (fresh) {
         for (int pz = 0; pz < this.size; pz++) {
            for (int px = 0; px < this.size; px++) {
               this.pixels[pz * this.size + px] = abgr(this.texel(px, pz));
            }
         }

         return new int[]{0, 0, this.size, this.size};
      } else if (count[0] == 0) {
         return null;
      } else {
         boolean[] repaint = new boolean[this.chunks * this.chunks];
         int x0 = this.chunks;
         int z0 = this.chunks;
         int x1 = -1;
         int z1 = -1;

         for (int n = 0; n < count[0]; n++) {
            int cx = list[n] % this.chunks;
            int cz = list[n] / this.chunks;

            for (int dz = -1; dz <= 1; dz++) {
               for (int dx = -1; dx <= 1; dx++) {
                  int x = cx + dx;
                  int z = cz + dz;
                  if (x >= 0 && z >= 0 && x < this.chunks && z < this.chunks && !repaint[z * this.chunks + x]) {
                     repaint[z * this.chunks + x] = true;
                     x0 = Math.min(x0, x);
                     z0 = Math.min(z0, z);
                     x1 = Math.max(x1, x);
                     z1 = Math.max(z1, z);

                     for (int pz = z * this.perChunk; pz < (z + 1) * this.perChunk; pz++) {
                        for (int px = x * this.perChunk; px < (x + 1) * this.perChunk; px++) {
                           this.pixels[pz * this.size + px] = abgr(this.texel(px, pz));
                        }
                     }
                  }
               }
            }
         }

         return new int[]{x0 * this.perChunk, z0 * this.perChunk, (x1 + 1) * this.perChunk, (z1 + 1) * this.perChunk};
      }
   }

   public void copyTo(NativeImage image, int[] rect) {
      for (int pz = rect[1]; pz < rect[3]; pz++) {
         int row = pz * this.size;

         for (int px = rect[0]; px < rect[2]; px++) {
            image.setPixelRGBA(px, pz, this.pixels[row + px]);
         }
      }
   }

   private float heightAt(int px, int pz, float fallback) {
      return px >= 0 && pz >= 0 && px < this.size && pz < this.size && this.colour[pz * this.size + px] != 0 ? this.height[pz * this.size + px] : fallback;
   }

   private double light(int px, int pz, float h) {
      double step = this.blocksPerTexel;
      float east = this.heightAt(px + 1, pz, h);
      float west = this.heightAt(px - 1, pz, h);
      float south = this.heightAt(px, pz + 1, h);
      float north = this.heightAt(px, pz - 1, h);
      double gx = (east - west) / (2.0 * step);
      double gz = (south - north) / (2.0 * step);
      double sun = (1.0 - gx * 0.64 - gz * 0.77) / Math.sqrt(gx * gx + 1.0 + gz * gz);
      double l = 0.45 + 0.55 * Mth.clamp(sun, 0.0, 1.3);

      for (int k = 1; k <= 6; k++) {
         int sx = px + (int)Math.round(k * 0.64);
         int sz = pz + (int)Math.round(k * 0.77);
         if (this.heightAt(sx, sz, h) - h > Math.hypot(sx - px, sz - pz) * step * 1.28) {
            l *= 0.62;
            break;
         }
      }

      double around = (east + west + south + north) / 4.0;
      return l * Mth.clamp(1.0 - (around - h) * 0.05, 0.78, 1.0);
   }

   private int texel(int px, int pz) {
      int i = pz * this.size + px;
      int c = this.colour[i];
      if (c == 0) {
         return (px + pz & 7) == 0 ? -15196894 : -15723496;
      } else {
         double r = c >> 16 & 0xFF;
         double g = c >> 8 & 0xFF;
         double b = c & 0xFF;
         int wx = (this.originX + px * this.blocksPerTexel) * 2;
         int wz = (this.originZ + pz * this.blocksPerTexel) * 2;
         int d = this.depth[i];
         double shade;
         if (d > 0) {
            double deep = Math.min(1.0, d / 10.0);
            r = Mth.lerp(deep, r * 1.05, r * 0.45);
            g = Mth.lerp(deep, g * 1.1, g * 0.6);
            b = Mth.lerp(deep, b * 1.05, b * 0.8);
            shade = 1.0 + (CameraDroneMap.smoothNoise(wx, wz, 5.0) - 0.5) * 0.06;
         } else {
            double grey = r * 0.3 + g * 0.59 + b * 0.11;
            r = Mth.lerp(0.18, r, grey);
            g = Mth.lerp(0.18, g, grey);
            b = Mth.lerp(0.18, b, grey);
            shade = this.light(px, pz, this.height[i])
               * (0.9 + CameraDroneMap.smoothNoise(wx, wz, 14.0) * 0.14 + (CameraDroneMap.hash(wx, wz) & 0xFF) / 255.0 * 0.05);
         }

         return 0xFF000000
            | Mth.clamp((int)Math.round(r * shade), 0, 255) << 16
            | Mth.clamp((int)Math.round(g * shade), 0, 255) << 8
            | Mth.clamp((int)Math.round(b * shade), 0, 255);
      }
   }

   private static int abgr(int argb) {
      return argb & -16711936 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF;
   }
}
