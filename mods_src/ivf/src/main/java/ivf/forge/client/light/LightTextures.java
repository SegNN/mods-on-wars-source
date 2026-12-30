package ivf.forge.client.light;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

final class LightTextures {
   static final ResourceLocation LENS = new ResourceLocation("ivf", "dynamic/headlight_lens");
   static final ResourceLocation HALO = new ResourceLocation("ivf", "dynamic/headlight_halo");
   private static final ResourceLocation GARLAND = new ResourceLocation("ivf", "dynamic/garland_glow");
   private static final ResourceLocation GARLAND_PACK = new ResourceLocation("ivf", "dynamic/garland_glow_pack");
   private static boolean made;

   static ResourceLocation garland() {
      ensure();
      return GARLAND;
   }

   static ResourceLocation garlandPack() {
      ensure();
      return GARLAND_PACK;
   }

   private LightTextures() {
   }

   static void invalidate() {
      made = false;
   }

   static void ensure() {
      if (!made) {
         made = true;
         TextureManager textures = Minecraft.getInstance().getTextureManager();
         textures.register(LENS, texture(32, LightTextures::lens));
         textures.register(HALO, texture(128, LightTextures::halo));
         textures.register(GARLAND, texture(64, LightTextures::spot));
         textures.register(GARLAND_PACK, texture(64, (u, v) -> (float)Math.pow(spot(u, v), 2.2), true));
      }
   }

   private static float spot(float u, float v) {
      float r = (float)Math.sqrt(u * u + v * v);
      return r >= 1.0F ? 0.0F : (float)Math.exp(-r * r * 4.2) * (1.0F - smooth(0.6F, 1.0F, r));
   }

   private static DynamicTexture texture(int size, LightTextures.Shade shade) {
      return texture(size, shade, false);
   }

   private static DynamicTexture texture(int size, LightTextures.Shade shade, boolean white) {
      NativeImage image = new NativeImage(Format.RGBA, size, size, false);

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            float u = (x + 0.5F) / size * 2.0F - 1.0F;
            float v = (y + 0.5F) / size * 2.0F - 1.0F;
            int a = Math.round(Math.max(0.0F, Math.min(1.0F, shade.alpha(u, v))) * 255.0F);
            image.setPixelRGBA(x, y, white ? a << 24 | 16777215 : a << 24 | a << 16 | a << 8 | a);
         }
      }

      DynamicTexture texture = new DynamicTexture(image);
      texture.setFilter(true, false);
      return texture;
   }

   private static float lens(float u, float v) {
      float edge = Math.max(Math.abs(u), Math.abs(v));
      float rim = 1.0F - smooth(0.78F, 1.0F, edge);
      float r = (float)Math.sqrt(u * u + v * v);
      return rim * (0.82F + 0.18F * (1.0F - Math.min(1.0F, r)));
   }

   private static float halo(float u, float v) {
      float r = (float)Math.sqrt(u * u + v * v);
      if (r >= 1.0F) {
         return 0.0F;
      } else {
         float core = (float)Math.exp(-r * r * 90.0F);
         float glow = (float)Math.exp(-r * 5.5F) * 0.55F;
         float streak = (float)Math.exp(-v * v * 900.0F) * (1.0F - Math.abs(u)) * 0.35F;
         float fade = 1.0F - smooth(0.75F, 1.0F, r);
         return (core + glow + streak) * fade;
      }
   }

   private static float smooth(float a, float b, float x) {
      float t = Math.max(0.0F, Math.min(1.0F, (x - a) / (b - a)));
      return t * t * (3.0F - 2.0F * t);
   }

   @FunctionalInterface
   private interface Shade {
      float alpha(float var1, float var2);
   }
}
