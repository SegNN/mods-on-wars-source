package com.fpsvo.client.menu;

import com.fpsvo.FPSVO;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

public final class SvoLoadingSlides {
   private static final int COUNT = 8;
   private static final long PERIOD = Long.getLong("fpsvo.slides.period", 20000L);
   private static final long FADE = 1500L;
   private static final long FADE_IN = 600L;
   private static final long IDLE = 5000L;
   private static final int FIRST = Integer.getInteger("fpsvo.slides.first", 0);
   public static float testFadeHold = -1.0F;
   private static final String PATH = "/assets/fpsvo/textures/gui/loading/slide_%d.jpg";
   private static ExecutorService decoder;
   private static SvoLoadingSlides.Slide cur;
   private static SvoLoadingSlides.Slide next;
   private static CompletableFuture<NativeImage> pending;
   private static int pendingIndex = -1;
   private static int slot;
   private static long shownAt;
   private static long fadeAt = -1L;
   private static long lastDraw;
   private static boolean failed;
   private static boolean logged;

   private SvoLoadingSlides() {
   }

   public static boolean paint(GuiGraphics var0, int var1, int var2, float var3) {
      return paint(var0, var1, var2, var3, true);
   }

   public static boolean paint(GuiGraphics var0, int var1, int var2, float var3, boolean var4) {
      if (failed) {
         return false;
      } else {
         long var5 = Util.getMillis();

         try {
            if (cur != null && var5 - lastDraw > 5000L) {
               release();
            }

            lastDraw = var5;
            if (cur == null) {
               if (pendingIndex < 0) {
                  decode(FIRST > 0 ? (FIRST - 1) % 8 : (int)(Math.random() * 8.0));
               }

               SvoLoadingSlides.Slide var7 = take();
               if (var7 == null) {
                  return false;
               }

               cur = var7;
               shownAt = var5 + 600L;
               decode((cur.index + 1) % 8);
            }

            if (next == null && fadeAt < 0L) {
               next = take();
            }

            if (fadeAt < 0L && next != null && var5 - shownAt >= PERIOD) {
               fadeAt = var5;
            }

            if (testFadeHold >= 0.0F && fadeAt >= 0L) {
               fadeAt = var5 - (long)(testFadeHold * 1500.0F);
            }

            if (fadeAt >= 0L && var5 - fadeAt >= 1500L) {
               Minecraft.getInstance().getTextureManager().release(cur.id);
               cur = next;
               next = null;
               fadeAt = -1L;
               shownAt = var5;
               decode((cur.index + 1) % 8);
            }

            var0.flush();
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            float var9 = Math.min(1.0F, (float)(var5 - (shownAt - 600L)) / 600.0F);
            if (var9 < 1.0F && var4) {
               var0.fill(0, 0, var1, var2, (int)(255.0F * var3) << 24 | 789258);
               var0.flush();
            }

            blit(var0, cur, var1, var2, var3 * smooth(var9));
            if (fadeAt >= 0L && next != null) {
               blit(var0, next, var1, var2, var3 * smooth((float)(var5 - fadeAt) / 1500.0F));
            }

            var0.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.enableDepthTest();
            if (!logged) {
               logged = true;
               FPSVO.LOGGER.info("fpsvo: loading slideshow on, first slide {}", cur.index + 1);
            }

            return true;
         } catch (Throwable var8) {
            failed = true;
            FPSVO.LOGGER.warn("fpsvo: loading slideshow off for this session: {}", var8.toString());
            return false;
         }
      }
   }

   public static boolean covering() {
      return !failed && cur != null && Util.getMillis() >= shownAt;
   }

   public static String state() {
      long var0 = Util.getMillis();
      return (cur == null ? "none" : String.valueOf(cur.index + 1))
         + (fadeAt >= 0L && next != null ? String.format(Locale.ROOT, " -> %d %.2f", next.index + 1, (float)(var0 - fadeAt) / 1500.0F) : "");
   }

   public static void testAge(long var0) {
      shownAt -= var0;
   }

   private static float smooth(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static void blit(GuiGraphics var0, SvoLoadingSlides.Slide var1, int var2, int var3, float var4) {
      if (!(var4 <= 0.004F)) {
         float var5 = Math.max((float)var2 / var1.w, (float)var3 / var1.h);
         int var6 = Math.min(var1.w, Math.round(var2 / var5));
         int var7 = Math.min(var1.h, Math.round(var3 / var5));
         var0.setColor(1.0F, 1.0F, 1.0F, var4);
         var0.blit(var1.id, 0, 0, var2, var3, (var1.w - var6) / 2.0F, (var1.h - var7) / 2.0F, var6, var7, var1.w, var1.h);
      }
   }

   private static SvoLoadingSlides.Slide take() {
      if (pending != null && pending.isDone()) {
         NativeImage var0 = pending.getNow(null);
         int var1 = pendingIndex;
         pending = null;
         pendingIndex = -1;
         if (var0 == null) {
            failed = true;
            return null;
         } else {
            SvoLoadingSlides.Slide var2 = new SvoLoadingSlides.Slide(var1, slot ^= 1);
            var2.w = var0.getWidth();
            var2.h = var0.getHeight();
            var2.tex = new DynamicTexture(var0);
            var2.tex.setFilter(true, false);
            Minecraft.getInstance().getTextureManager().register(var2.id, var2.tex);
            var2.tex.setPixels(null);
            return var2;
         }
      } else {
         return null;
      }
   }

   private static void decode(int var0) {
      if (decoder == null) {
         decoder = Executors.newSingleThreadExecutor(var0x -> {
            Thread var1 = new Thread(var0x, "fpsvo-slides");
            var1.setDaemon(true);
            var1.setPriority(1);
            return var1;
         });
      }

      pendingIndex = var0;
      pending = CompletableFuture.supplyAsync(() -> read(var0), decoder);
   }

   private static NativeImage read(int var0) {
      try {
         NativeImage var14;
         try (InputStream var1 = SvoLoadingSlides.class.getResourceAsStream(String.format("/assets/fpsvo/textures/gui/loading/slide_%d.jpg", var0 + 1))) {
            if (var1 == null) {
               FPSVO.LOGGER.warn("fpsvo: loading slide {} missing", var0 + 1);
               return null;
            }

            ImageIO.setUseCache(false);
            BufferedImage var2 = ImageIO.read(var1);
            int var3 = var2.getWidth();
            int var4 = var2.getHeight();
            NativeImage var5 = new NativeImage(Format.RGBA, var3, var4, false);
            int[] var6 = new int[var3];

            for (int var7 = 0; var7 < var4; var7++) {
               var2.getRGB(0, var7, var3, 1, var6, 0, var3);

               for (int var8 = 0; var8 < var3; var8++) {
                  int var9 = var6[var8];
                  var5.setPixelRGBA(var8, var7, 0xFF000000 | (var9 & 0xFF) << 16 | var9 & 0xFF00 | var9 >> 16 & 0xFF);
               }
            }

            var14 = var5;
         }

         return var14;
      } catch (Throwable var12) {
         FPSVO.LOGGER.warn("fpsvo: loading slide {} not decoded: {}", var0 + 1, var12.toString());
         return null;
      }
   }

   private static void release() {
      TextureManager var0 = Minecraft.getInstance().getTextureManager();
      if (cur != null) {
         var0.release(cur.id);
      }

      if (next != null) {
         var0.release(next.id);
      }

      next = null;
      cur = null;
      fadeAt = -1L;
      if (pending != null) {
         CompletableFuture<NativeImage> var1 = pending;
         pending = null;
         pendingIndex = -1;
         var1.thenAccept(var0x -> {
            if (var0x != null) {
               var0x.close();
            }
         });
      }
   }

   public static void idleTick() {
      if ((cur != null || pending != null) && Util.getMillis() - lastDraw > 5000L) {
         release();
      }
   }

   private static final class Slide {
      final int index;
      final ResourceLocation id;
      DynamicTexture tex;
      int w;
      int h;

      Slide(int var1, int var2) {
         this.index = var1;
         this.id = new ResourceLocation("fpsvo", "loading/slide_dyn_" + var2);
      }
   }
}
