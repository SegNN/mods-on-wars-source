package com.flpv.client.ui;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.NativeImage.InternalGlFormat;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.MemoryUtil;

final class FontPages {
   private static final boolean ON = !"false".equals(System.getProperty("flpv.fontPages"));
   private static final int LISTED = 160;
   private static final int SHELF = 25165824;
   private static final ArrayDeque<FontPages.Waiting> WAITING = new ArrayDeque<>();
   private static int shelved;
   private static final LinkedHashSet<String> USED = new LinkedHashSet<>();
   private static volatile List<String> known = List.of();
   private static final AtomicBoolean SAVING = new AtomicBoolean();
   private static final AtomicBoolean WARMED = new AtomicBoolean();
   private static final ScheduledThreadPoolExecutor WORKERS = new ScheduledThreadPoolExecutor(2, var0 -> {
      Thread var1 = new Thread(var0, "FLPV font pages");
      var1.setDaemon(true);
      var1.setPriority(3);
      return var1;
   });

   private FontPages() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("font_pages.txt");
   }

   static void warm() {
      if (ON && WARMED.compareAndSet(false, true)) {
         WORKERS.execute(() -> {
            try {
               UiFont.vector();
               if (!Files.isRegularFile(file())) {
                  return;
               }

               List<String> var0 = Files.readAllLines(file());
               known = var0;

               for (String var2 : var0) {
                  synchronized (WAITING) {
                     if (shelved > 18874368) {
                        return;
                     }
                  }

                  try {
                     int var10 = var2.indexOf(32);
                     int var4 = Integer.parseInt(var2.substring(var10 + 1).trim());
                     FLPVFont var5 = FLPVFont.listed(var2.substring(0, var10));
                     if (var5 != null && !var5.shownPages.contains(var4) && var4 >= 0 && var4 <= 65280 && (var4 & 0xFF) == 0) {
                        FutureTask var6 = new FutureTask<>(() -> var5.paint(var4));
                        if (var5.ahead.putIfAbsent(var4, var6) == null) {
                           draw(var5, var4, var6);
                        }
                     }
                  } catch (RuntimeException var7) {
                  }
               }
            } catch (Throwable var9) {
               FLPV.LOGGER.warn("[FLPV] font pages beforehand: {}", var9.toString());
            }
         });
      }
   }

   static FLPVFont.Art take(FLPVFont var0, int var1) {
      var0.shownPages.add(var1);
      if (ON) {
         note(var0, var1);
         int var2 = var1 == 0 ? 1024 : (var1 == 1024 ? 0 : -1);
         if (var2 >= 0 && !var0.shownPages.contains(var2) && !var0.ahead.containsKey(var2)) {
            FutureTask var3 = new FutureTask<>(() -> var0.paint(var2));
            var0.ahead.put(var2, var3);
            WORKERS.execute(() -> draw(var0, var2, var3));
         }

         FutureTask var9 = var0.ahead.remove(var1);
         if (var9 != null) {
            try {
               var9.run();
               FLPVFont.Art var4 = (FLPVFont.Art)var9.get();
               synchronized (WAITING) {
                  if (WAITING.removeIf(var1x -> var1x.task == var9)) {
                     shelved = shelved - var4.cover.length;
                  }
               }

               return var4;
            } catch (Exception var8) {
               FLPV.LOGGER.warn("[FLPV] font page {}: {}", var1, var8.toString());
            }
         }
      }

      return var0.paint(var1);
   }

   private static void draw(FLPVFont var0, int var1, FutureTask<FLPVFont.Art> var2) {
      var2.run();

      int var3;
      try {
         var3 = ((FLPVFont.Art)var2.get()).cover.length;
      } catch (Exception var7) {
         var0.ahead.remove(var1, var2);
         return;
      }

      synchronized (WAITING) {
         if (var0.ahead.get(var1) == var2) {
            WAITING.add(new FontPages.Waiting(var0, var1, var2, var3));
            shelved += var3;

            while (shelved > 25165824 && WAITING.size() > 1) {
               FontPages.Waiting var5 = WAITING.poll();
               shelved = shelved - var5.bytes;
               var5.font.ahead.remove(var5.from, var5.task);
            }
         }
      }
   }

   private static void note(FLPVFont var0, int var1) {
      String var2 = var0.listName();
      if (var2 != null) {
         synchronized (USED) {
            if (!USED.add(var2 + " " + var1)) {
               return;
            }
         }

         if (SAVING.compareAndSet(false, true)) {
            WORKERS.schedule(FontPages::save, 20L, TimeUnit.SECONDS);
         }
      }
   }

   private static void save() {
      SAVING.set(false);

      try {
         LinkedHashSet var0;
         synchronized (USED) {
            var0 = new LinkedHashSet<>(USED);
         }

         var0.addAll(known);
         List<String> var6 = new ArrayList<>(var0);
         if (var6.size() > 160) {
            var6 = var6.subList(0, 160);
         }

         Path var2 = file();
         Path var3 = var2.resolveSibling("font_pages.tmp");
         Files.createDirectories(var2.getParent());
         Files.write(var3, var6);
         Files.move(var3, var2, StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception var5) {
         FLPV.LOGGER.warn("[FLPV] font pages list: {}", var5.toString());
      }
   }

   static AbstractTexture texture(FLPVFont.Art var0) {
      GLCapabilities var1 = GL.getCapabilities();
      boolean var2 = var1.OpenGL33 || var1.GL_ARB_texture_swizzle;
      int var3 = var0.cover.length;
      FontPages.Cover var4 = new FontPages.Cover();
      ByteBuffer var5 = MemoryUtil.memAlloc(var2 ? var3 : var3 * 4);

      try {
         if (var2) {
            var5.put(var0.cover);
         } else {
            for (byte var9 : var0.cover) {
               var5.put((byte)-1).put((byte)-1).put((byte)-1).put(var9);
            }
         }

         var5.flip();
         TextureUtil.prepareImage(var2 ? InternalGlFormat.RED : InternalGlFormat.RGBA, var4.getId(), var0.width, var0.height);
         GlStateManager._pixelStore(3314, 0);
         GlStateManager._pixelStore(3316, 0);
         GlStateManager._pixelStore(3315, 0);
         GlStateManager._pixelStore(3317, 1);
         GL11.glTexSubImage2D(3553, 0, 0, 0, var0.width, var0.height, var2 ? 6403 : 6408, 5121, var5);
         GlStateManager._pixelStore(3317, 4);
         if (var2) {
            GL11.glTexParameteriv(3553, 36422, new int[]{1, 1, 1, 6403});
         }

         var4.setFilter(false, false);
      } finally {
         MemoryUtil.memFree(var5);
      }

      return var4;
   }

   static {
      WORKERS.setKeepAliveTime(20L, TimeUnit.SECONDS);
      WORKERS.allowCoreThreadTimeOut(true);
   }

   private static final class Cover extends AbstractTexture {
      public void load(ResourceManager var1) {
      }
   }

   private record Waiting(FLPVFont font, int from, FutureTask<FLPVFont.Art> task, int bytes) {
   }
}
