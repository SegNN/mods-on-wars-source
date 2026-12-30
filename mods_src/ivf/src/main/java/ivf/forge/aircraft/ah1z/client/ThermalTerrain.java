package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.ah1z.Ah1zTss;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class ThermalTerrain {
   static final int SIZE = 128;
   static final int CELL = 4;
   private static final int SAMPLES_PER_TICK = 1536;
   private static final int REFRESH_PER_TICK = 256;
   private static DynamicTexture texture;
   private static ClientLevel level;
   private static final long[] held = new long[16384];
   private static int[] order;
   private static int centerX;
   private static int centerZ;
   private static int refresh;
   private static int ticks;
   private static boolean dirty;

   private ThermalTerrain() {
   }

   static int texture() {
      ensure();
      return texture.getId();
   }

   static int x() {
      return centerX - 64;
   }

   static int z() {
      return centerZ - 64;
   }

   private static void ensure() {
      if (texture == null) {
         texture = new DynamicTexture(new NativeImage(128, 128, true));
         Arrays.fill(held, Long.MIN_VALUE);
      }

      if (order == null) {
         Integer[] offsets = new Integer[16384];

         for (int i = 0; i < offsets.length; i++) {
            offsets[i] = i;
         }

         Arrays.sort(offsets, Comparator.comparingInt(ix -> {
            int dx = ix % 128 - 64;
            int dz = ix / 128 - 64;
            return dx * dx + dz * dz;
         }));
         order = new int[offsets.length];

         for (int i = 0; i < order.length; i++) {
            order[i] = offsets[i];
         }
      }
   }

   private static long key(int cx, int cz) {
      return (long)cx << 32 | cz & 4294967295L;
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         level = null;
      } else if (Ah1zTssClient.viewing() && !Ah1zTssClient.sensorFailed() && Ah1zTssClient.image() != Ah1zTss.Image.TV && !mc.isPaused()) {
         ensure();
         NativeImage pixels = texture.getPixels();
         if (level != mc.level) {
            level = mc.level;
            Arrays.fill(held, Long.MIN_VALUE);
            pixels.fillRect(0, 0, 128, 128, 0);
            dirty = true;
         }

         Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
         centerX = Math.floorDiv((int)Math.floor(camera.x), 4);
         centerZ = Math.floorDiv((int)Math.floor(camera.z), 4);
         double solar = Math.max(0.0, Math.sin(level.getDayTime() % 24000L * 2.617993877991494E-4));
         boolean rain = level.isRaining();
         int budget = 1536;

         for (int offset : order) {
            int cx = centerX + offset % 128 - 64;
            int cz = centerZ + offset / 128 - 64;
            int sx = Math.floorMod(cx, 128);
            int sz = Math.floorMod(cz, 128);
            int slot = sz * 128 + sx;
            long want = key(cx, cz);
            if (held[slot] != want) {
               if (budget > 0 && sample(pixels, sx, sz, cx, cz, solar, rain)) {
                  held[slot] = want;
                  budget--;
                  dirty = true;
               } else if (held[slot] != Long.MIN_VALUE) {
                  held[slot] = Long.MIN_VALUE;
                  pixels.setPixelRGBA(sx, sz, 0);
                  dirty = true;
               }
            }
         }

         for (int n = 0; n < 256; n++) {
            int offsetx = order[refresh];
            refresh = (refresh + 1) % order.length;
            int cx = centerX + offsetx % 128 - 64;
            int cz = centerZ + offsetx / 128 - 64;
            int sx = Math.floorMod(cx, 128);
            int sz = Math.floorMod(cz, 128);
            if (held[sz * 128 + sx] == key(cx, cz) && sample(pixels, sx, sz, cx, cz, solar, rain)) {
               dirty = true;
            }
         }

         if (dirty && ++ticks % 2 == 0) {
            texture.upload();
            dirty = false;
         }
      }
   }

   private static boolean sample(NativeImage pixels, int sx, int sz, int cx, int cz, double solar, boolean rain) {
      int wx = cx * 4 + 2;
      int wz = cz * 4 + 2;
      if (!level.hasChunk(wx >> 4, wz >> 4)) {
         return false;
      } else {
         int y = level.getHeight(Types.MOTION_BLOCKING, wx, wz) - 1;
         BlockState top = level.getBlockState(new BlockPos(wx, y, wz));
         double heat = heat(top, solar, rain);
         double ground = heat;
         if (top.is(BlockTags.LEAVES)) {
            int g = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
            BlockState under = level.getBlockState(new BlockPos(wx, g, wz));
            ground = under.is(BlockTags.LOGS) ? 0.32 + 0.02 * solar : heat(under, 0.0, rain);
         }

         int value = code(heat);
         int below = Math.max(1, code(ground));
         int height = Math.max(0, Math.min(65535, y + 1 + 1024));
         pixels.setPixelRGBA(sx, sz, below << 24 | (height >> 8 & 0xFF) << 16 | (height & 0xFF) << 8 | value);
         return true;
      }
   }

   private static int code(double heat) {
      return (int)(Math.max(0.05, Math.min(0.98, heat)) * 255.0);
   }

   private static double heat(BlockState block, double solar, boolean rain) {
      double heat = 0.36 + 0.055 * solar;
      if (block.getFluidState().is(FluidTags.WATER)) {
         return 0.265 + 0.015 * solar;
      } else if (block.getFluidState().is(FluidTags.LAVA)) {
         return 0.95;
      } else {
         if (block.is(Blocks.SNOW)
            || block.is(Blocks.SNOW_BLOCK)
            || block.is(Blocks.ICE)
            || block.is(Blocks.PACKED_ICE)
            || block.is(Blocks.BLUE_ICE)) {
            heat = 0.14 + 0.015 * solar;
         } else if (block.is(BlockTags.LEAVES)) {
            heat = 0.285 + 0.025 * solar;
         } else if (block.is(Blocks.GRASS_BLOCK) || block.is(Blocks.MOSS_BLOCK) || block.is(Blocks.GRASS) || block.is(Blocks.TALL_GRASS)) {
            heat = 0.32 + 0.055 * solar;
         } else if (block.is(BlockTags.SAND) || block.is(BlockTags.DIRT)) {
            heat = 0.365 + 0.095 * solar;
         } else if (block.is(BlockTags.LOGS) || block.is(BlockTags.PLANKS)) {
            heat = 0.34 + 0.055 * solar;
         } else if (block.is(Blocks.IRON_BLOCK)
            || block.is(Blocks.COPPER_BLOCK)
            || block.is(Blocks.GOLD_BLOCK)
            || block.is(Blocks.ANVIL)
            || block.is(Blocks.IRON_BARS)) {
            heat = 0.3 + 0.04 * solar;
         } else if (block.is(Blocks.GLASS) || block.is(Blocks.GLASS_PANE)) {
            heat = 0.245 + 0.02 * solar;
         } else if (block.is(BlockTags.BASE_STONE_OVERWORLD)
            || block.is(BlockTags.STONE_BRICKS)
            || block.is(Blocks.COBBLESTONE)
            || block.is(Blocks.STONE)) {
            heat = 0.405 + 0.08 * solar;
         }

         return rain ? heat - 0.025 : heat;
      }
   }
}
