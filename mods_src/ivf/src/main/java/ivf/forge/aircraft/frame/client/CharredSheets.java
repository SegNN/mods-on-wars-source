package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.NativeImage.Format;
import ivf.aircraft.damage.Charring;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class CharredSheets {
   private static final Logger LOG = LoggerFactory.getLogger(CharredSheets.class);
   private static final long KEPT = 20000L;
   private static final Map<String, CharredSheets.Sheet[]> SHEETS = new HashMap<>();
   private static long generation = Long.MIN_VALUE;
   private static long swept;
   static int version;

   private CharredSheets() {
   }

   static CharredSheets.Sheet of(String texture, int level) {
      if (level <= 0) {
         return null;
      } else {
         CharredSheets.Sheet[] steps = SHEETS.computeIfAbsent(texture, k -> new CharredSheets.Sheet[9]);
         ask(steps, texture, level);
         if (level < 8) {
            ask(steps, texture, level + 1);
         }

         for (int l = level; l > 0; l--) {
            if (steps[l] != null && steps[l].ready()) {
               steps[l].used = Util.getMillis();
               return steps[l];
            }
         }

         return null;
      }
   }

   private static void ask(CharredSheets.Sheet[] steps, String texture, int level) {
      if (steps[level] != null) {
         steps[level].used = Util.getMillis();
      } else {
         CharredSheets.Sheet sheet = steps[level] = new CharredSheets.Sheet(texture, level);
         sheet.used = Util.getMillis();
         sheet.pending = CompletableFuture.supplyAsync(() -> charred(texture, level), Util.backgroundExecutor());
      }
   }

   static void poll(long resources) {
      TextureManager textures = Minecraft.getInstance().getTextureManager();
      if (generation != resources) {
         for (CharredSheets.Sheet[] steps : SHEETS.values()) {
            for (CharredSheets.Sheet s : steps) {
               if (s != null) {
                  drop(s, textures);
               }
            }
         }

         SHEETS.clear();
         generation = resources;
         version++;
      }

      long now = Util.getMillis();
      boolean sweep = now - swept > 2000L;
      if (sweep) {
         swept = now;
      }

      boolean uploaded = false;

      for (CharredSheets.Sheet[] steps : SHEETS.values()) {
         for (int l = 1; l < steps.length; l++) {
            CharredSheets.Sheet sx = steps[l];
            if (sx != null) {
               if (!uploaded && sx.pending != null && sx.pending.isDone()) {
                  NativeImage image = null;

                  try {
                     image = sx.pending.join();
                  } catch (RuntimeException var14) {
                     LOG.warn("IVF could not char {}: {}", sx.source, var14.toString());
                  }

                  sx.pending = null;
                  if (image == null) {
                     sx.failed = true;
                     continue;
                  }

                  ResourceLocation source = new ResourceLocation(sx.source);
                  ResourceLocation location = new ResourceLocation("ivf", "charred/" + l + "/" + source.getNamespace() + "/" + source.getPath());
                  textures.register(location, new CharredSheets.Uploaded(image));
                  sx.location = location.toString();
                  version++;
                  uploaded = true;
               }

               if (sweep && !sx.failed && sx.pending == null && now - sx.used > 20000L) {
                  drop(sx, textures);
                  steps[l] = null;
               }
            }
         }
      }
   }

   private static void drop(CharredSheets.Sheet s, TextureManager textures) {
      s.gone = true;
      if (s.pending != null) {
         s.pending.thenAccept(image -> {
            if (image != null) {
               image.close();
            }
         });
      }

      if (s.location != null) {
         textures.release(new ResourceLocation(s.location));
      }
   }

   private static NativeImage charred(String texture, int level) {
      Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation(texture));
      if (resource.isEmpty()) {
         return null;
      } else {
         NativeImage image;
         try (InputStream in = resource.get().open()) {
            image = NativeImage.read(Format.RGBA, in);
         } catch (IOException var10) {
            throw new UncheckedIOException(var10);
         }

         int width = image.getWidth();
         int height = image.getHeight();

         for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
               image.setPixelRGBA(x, y, Charring.pixel(image.getPixelRGBA(x, y), x, y, width, level));
            }
         }

         return image;
      }
   }

   static final class Sheet {
      final String source;
      final int level;
      String location;
      long used;
      boolean gone;
      boolean failed;
      private CompletableFuture<NativeImage> pending;

      private Sheet(String source, int level) {
         this.source = source;
         this.level = level;
      }

      boolean ready() {
         return this.location != null && !this.gone;
      }
   }

   private static final class Uploaded extends AbstractTexture {
      private NativeImage image;

      Uploaded(NativeImage image) {
         this.image = image;
      }

      public void load(ResourceManager manager) {
         NativeImage pixels = this.image;
         if (pixels != null) {
            this.image = null;
            TextureUtil.prepareImage(this.getId(), 0, pixels.getWidth(), pixels.getHeight());
            pixels.upload(0, 0, 0, true);
         }
      }
   }
}
