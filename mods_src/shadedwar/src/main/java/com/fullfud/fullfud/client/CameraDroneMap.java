package com.fullfud.fullfud.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

@OnlyIn(Dist.CLIENT)
final class CameraDroneMap {
   static final int BLOCKS = 192;
   static final int TEXELS_PER_BLOCK = 2;
   static final int SIZE = 384;
   private static final int ROWS_PER_UPDATE = 8;
   private static final int UNKNOWN = -14539222;
   static final double SUN_X = 0.64;
   static final double SUN_Z = 0.77;
   static final double SUN_RISE = 1.28;
   private static final int SHADOW_REACH = 12;
   private static final RandomSource RANDOM = RandomSource.create(0L);
   private static final Map<TextureAtlasSprite, Integer> AVERAGES = new IdentityHashMap<>();
   private static DynamicTexture texture;
   private static ResourceLocation location;
   private static int originX;
   private static int originZ;
   private static int nextRow;
   private static final int[] colour = new int[36864];
   private static final float[] height = new float[36864];
   private static final int[] depth = new int[36864];
   private static final float[] light = new float[36864];

   private CameraDroneMap() {
   }

   static ResourceLocation update(ClientLevel level, double x, double z) {
      int wantX = (int)Math.floor(x) - 96;
      int wantZ = (int)Math.floor(z) - 96;
      if (texture == null) {
         texture = new DynamicTexture(384, 384, true);
         location = Minecraft.getInstance().getTextureManager().register("fullfud_camera_drone_map", texture);
         texture.setFilter(true, false);
         originX = wantX;
         originZ = wantZ;

         for (int bz = 0; bz < 192; bz++) {
            sampleRow(level, bz);
         }

         relight(0, 191);
         compose(0, 191);
      } else if (Math.abs(wantX - originX) <= 32 && Math.abs(wantZ - originZ) <= 32) {
         int first = nextRow;

         for (int i = 0; i < 8; i++) {
            sampleRow(level, nextRow);
            nextRow = (nextRow + 1) % 192;
         }

         int last = first + 8 - 1;
         relight(first - 12 - 1, last + 1);
         compose(first - 12 - 2, last + 2);
      } else {
         slide(level, wantX, wantZ);
         relight(0, 191);
         compose(0, 191);
      }

      texture.upload();
      return location;
   }

   static int originX() {
      return originX;
   }

   static int originZ() {
      return originZ;
   }

   private static void slide(ClientLevel level, int newX, int newZ) {
      int[] oldColour = (int[])colour.clone();
      float[] oldHeight = (float[])height.clone();
      int[] oldDepth = (int[])depth.clone();
      int dx = newX - originX;
      int dz = newZ - originZ;
      originX = newX;
      originZ = newZ;

      for (int bz = 0; bz < 192; bz++) {
         for (int bx = 0; bx < 192; bx++) {
            int ox = bx + dx;
            int oz = bz + dz;
            if (ox >= 0 && oz >= 0 && ox < 192 && oz < 192) {
               int from = oz * 192 + ox;
               int to = bz * 192 + bx;
               colour[to] = oldColour[from];
               height[to] = oldHeight[from];
               depth[to] = oldDepth[from];
            } else {
               sampleBlock(level, bx, bz);
            }
         }
      }
   }

   private static void sampleRow(ClientLevel level, int bz) {
      for (int bx = 0; bx < 192; bx++) {
         sampleBlock(level, bx, bz);
      }
   }

   private static void sampleBlock(ClientLevel level, int bx, int bz) {
      int i = bz * 192 + bx;
      int[] column = new int[2];
      colour[i] = columnColour(level, originX + bx, originZ + bz, column);
      if (column[0] != Integer.MIN_VALUE) {
         height[i] = column[0];
      }

      depth[i] = column[1];
   }

   static int columnColour(ClientLevel level, int wx, int wz, int[] column) {
      column[0] = Integer.MIN_VALUE;
      column[1] = 0;
      if (!level.hasChunk(wx >> 4, wz >> 4)) {
         return 0;
      } else {
         int top = level.getHeight(Types.MOTION_BLOCKING, wx, wz) - 1;
         column[0] = top;
         BlockPos pos = new BlockPos(wx, top, wz);
         BlockState state = level.getBlockState(pos);
         if (state.isAir()) {
            return 0;
         } else {
            Minecraft minecraft = Minecraft.getInstance();
            FluidState fluid = state.getFluidState();
            if (!fluid.isEmpty() && state.getBlock() instanceof LiquidBlock) {
               IClientFluidTypeExtensions fluidType = IClientFluidTypeExtensions.of(fluid);
               TextureAtlasSprite sprite = (TextureAtlasSprite)minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(fluidType.getStillTexture(fluid, level, pos));
               column[1] = Math.max(1, top - (level.getHeight(Types.OCEAN_FLOOR, wx, wz) - 1));
               return multiply(average(sprite), fluidType.getTintColor(fluid, level, pos));
            } else {
               BakedModel model = minecraft.getBlockRenderer().getBlockModel(state);
               List<BakedQuad> quads = model.getQuads(state, Direction.UP, RANDOM);
               if (quads.isEmpty()) {
                  quads = model.getQuads(state, null, RANDOM);
               }

               TextureAtlasSprite sprite = quads.isEmpty() ? model.getParticleIcon() : quads.get(0).getSprite();
               int argb = average(sprite);
               if (!quads.isEmpty() && quads.get(0).isTinted()) {
                  argb = multiply(argb, 0xFF000000 | minecraft.getBlockColors().getColor(state, level, pos, quads.get(0).getTintIndex()));
               }

               return argb;
            }
         }
      }
   }

   private static void relight(int fromRow, int toRow) {
      for (int bz = Math.max(0, fromRow); bz <= Math.min(191, toRow); bz++) {
         for (int bx = 0; bx < 192; bx++) {
            float h = height[bz * 192 + bx];
            double gx = (heightAt(bx + 1, bz, h) - heightAt(bx - 1, bz, h)) * 0.5;
            double gz = (heightAt(bx, bz + 1, h) - heightAt(bx, bz - 1, h)) * 0.5;
            double sun = (1.0 - gx * 0.64 - gz * 0.77) / Math.sqrt(gx * gx + 1.0 + gz * gz);
            double l = 0.45 + 0.55 * Mth.clamp(sun, 0.0, 1.3);

            for (int k = 1; k <= 12; k++) {
               int sx = bx + (int)Math.round(k * 0.64);
               int sz = bz + (int)Math.round(k * 0.77);
               if (heightAt(sx, sz, h) - h > Math.hypot(sx - bx, sz - bz) * 1.28) {
                  l *= 0.62;
                  break;
               }
            }

            double around = (heightAt(bx + 2, bz, h) + heightAt(bx - 2, bz, h) + heightAt(bx, bz + 2, h) + heightAt(bx, bz - 2, h)) / 4.0;
            l *= Mth.clamp(1.0 - (around - h) * 0.05, 0.78, 1.0);
            light[bz * 192 + bx] = (float)l;
         }
      }
   }

   private static float heightAt(int bx, int bz, float fallback) {
      return bx >= 0 && bz >= 0 && bx < 192 && bz < 192 && colour[bz * 192 + bx] != 0 ? height[bz * 192 + bx] : fallback;
   }

   private static void compose(int fromRow, int toRow) {
      NativeImage image = texture.getPixels();
      if (image != null) {
         for (int bz = Math.max(0, fromRow); bz <= Math.min(191, toRow); bz++) {
            for (int bx = 0; bx < 192; bx++) {
               for (int ty = 0; ty < 2; ty++) {
                  for (int tx = 0; tx < 2; tx++) {
                     image.setPixelRGBA(bx * 2 + tx, bz * 2 + ty, texel(bx, bz, tx, ty));
                  }
               }
            }
         }
      }
   }

   private static int texel(int bx, int bz, int tx, int ty) {
      if (colour[bz * 192 + bx] == 0) {
         return abgr(-14539222);
      } else {
         double fx = bx + (tx + 0.5) / 2.0 - 0.5;
         double fz = bz + (ty + 0.5) / 2.0 - 0.5;
         int x0 = (int)Math.floor(fx);
         int z0 = (int)Math.floor(fz);
         double ax = fx - x0;
         double az = fz - z0;
         double r = 0.0;
         double g = 0.0;
         double b = 0.0;
         double l = 0.0;
         double weight = 0.0;

         for (int j = 0; j <= 1; j++) {
            for (int i = 0; i <= 1; i++) {
               int x = Mth.clamp(x0 + i, 0, 191);
               int z = Mth.clamp(z0 + j, 0, 191);
               int c = colour[z * 192 + x];
               if (c != 0) {
                  double w = (i == 0 ? 1.0 - ax : ax) * (j == 0 ? 1.0 - az : az);
                  r += (c >> 16 & 0xFF) * w;
                  g += (c >> 8 & 0xFF) * w;
                  b += (c & 0xFF) * w;
                  l += light[z * 192 + x] * w;
                  weight += w;
               }
            }
         }

         r /= weight;
         g /= weight;
         b /= weight;
         l /= weight;
         int wx = (originX + bx) * 2 + tx;
         int wz = (originZ + bz) * 2 + ty;
         int d = depth[bz * 192 + bx];
         double shade;
         if (d > 0) {
            double deep = Math.min(1.0, d / 10.0);
            r = Mth.lerp(deep, r * 1.05, r * 0.45);
            g = Mth.lerp(deep, g * 1.1, g * 0.6);
            b = Mth.lerp(deep, b * 1.05, b * 0.8);
            shade = 1.0 + (smoothNoise(wx, wz, 5.0) - 0.5) * 0.06;
         } else {
            double grey = r * 0.3 + g * 0.59 + b * 0.11;
            r = Mth.lerp(0.18, r, grey);
            g = Mth.lerp(0.18, g, grey);
            b = Mth.lerp(0.18, b, grey);
            shade = l * (0.9 + smoothNoise(wx, wz, 14.0) * 0.14 + (hash(wx, wz) & 0xFF) / 255.0 * 0.05);
         }

         return abgr(
            0xFF000000
               | Mth.clamp((int)Math.round(r * shade), 0, 255) << 16
               | Mth.clamp((int)Math.round(g * shade), 0, 255) << 8
               | Mth.clamp((int)Math.round(b * shade), 0, 255)
         );
      }
   }

   static double smoothNoise(int x, int z, double cell) {
      double fx = x / cell;
      double fz = z / cell;
      int x0 = (int)Math.floor(fx);
      int z0 = (int)Math.floor(fz);
      double ax = smooth(fx - x0);
      double az = smooth(fz - z0);
      double top = Mth.lerp(ax, unit(x0, z0), unit(x0 + 1, z0));
      double bottom = Mth.lerp(ax, unit(x0, z0 + 1), unit(x0 + 1, z0 + 1));
      return Mth.lerp(az, top, bottom);
   }

   private static double smooth(double t) {
      return t * t * (3.0 - 2.0 * t);
   }

   private static double unit(int x, int z) {
      return (hash(x, z) & 65535) / 65535.0;
   }

   static int hash(int x, int z) {
      int h = x * 668265261 ^ z * 374761393;
      h ^= h >>> 15;
      h *= -2048144789;
      return h ^ h >>> 13;
   }

   private static int multiply(int argb, int tint) {
      return 0xFF000000
         | (argb >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255 << 16
         | (argb >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255 << 8
         | (argb & 0xFF) * (tint & 0xFF) / 255;
   }

   private static int abgr(int argb) {
      return 0xFF000000 | (argb & 0xFF) << 16 | argb & 0xFF00 | argb >> 16 & 0xFF;
   }

   private static int average(TextureAtlasSprite sprite) {
      if (AVERAGES.size() > 4096) {
         AVERAGES.clear();
      }

      return AVERAGES.computeIfAbsent(sprite, s -> {
         NativeImage source = s.contents().getOriginalImage();
         int w = s.contents().width();
         int h = s.contents().height();
         long r = 0L;
         long g = 0L;
         long b = 0L;
         long n = 0L;

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               int abgr = source.getPixelRGBA(x, y);
               if (abgr >>> 24 >= 128) {
                  r += abgr & 0xFF;
                  g += abgr >> 8 & 0xFF;
                  b += abgr >> 16 & 0xFF;
                  n++;
               }
            }
         }

         return n == 0L ? -8355712 : 0xFF000000 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
      });
   }
}
