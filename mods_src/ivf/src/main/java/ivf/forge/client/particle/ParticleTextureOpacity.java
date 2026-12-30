package ivf.forge.client.particle;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

final class ParticleTextureOpacity {
   private static final Map<ResourceLocation, Boolean> CACHE = new HashMap<>();

   private ParticleTextureOpacity() {
   }

   static void clear() {
      CACHE.clear();
   }

   static boolean binary(ResourceLocation texture) {
      return CACHE.computeIfAbsent(texture, t -> {
         try {
            Boolean var12;
            try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(t).open()) {
               NativeImage image;
               label108: {
                  image = NativeImage.read(in);

                  Boolean var6;
                  try {
                     int y = 0;

                     label80:
                     while (true) {
                        if (y >= image.getHeight()) {
                           var12 = true;
                           break label108;
                        }

                        for (int x = 0; x < image.getWidth(); x++) {
                           int a = image.getPixelRGBA(x, y) >>> 24;
                           if (a != 0 && a != 255) {
                              var6 = false;
                              break label80;
                           }
                        }

                        y++;
                     }
                  } catch (Throwable var9) {
                     if (image != null) {
                        try {
                           image.close();
                        } catch (Throwable var8) {
                           var9.addSuppressed(var8);
                        }
                     }

                     throw var9;
                  }

                  if (image != null) {
                     image.close();
                  }

                  return var6;
               }

               if (image != null) {
                  image.close();
               }
            }

            return var12;
         } catch (RuntimeException | IOException var11) {
            return false;
         }
      });
   }
}
