package com.flpv.client.screens;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.SimpleReloadInstance;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class FPLoadingBrand {
   private static Field forgeReload;
   private static Field forgeOut;
   private static Field reload;
   private static Field finish;
   private static Field fadeIn;
   private static Field fadeOut;
   private static Field inStart;
   private static Field waiting;
   private static Field listeners;
   private static Object owner;
   private static float eased;
   private static long lookedAt;
   private static String detail = "";
   private static String doing = "";
   private static long doingAt;
   private static final String[][] STAGES = new String[][]{
      {"language.", "ЧИТАЕМ ТЕКСТЫ"},
      {"sounds.", "ЧИТАЕМ ЗВУКИ"},
      {"gui.font", "ЧИТАЕМ ШРИФТЫ"},
      {"client.renderer.GameRenderer", "СОБИРАЕМ ШЕЙДЕРЫ"},
      {"client.renderer.LevelRenderer", "СОБИРАЕМ ШЕЙДЕРЫ"},
      {"com.tacz.", "ГОТОВИМ ОРУЖИЕ"},
      {"geckolib", "ГОТОВИМ АНИМАЦИИ"},
      {"ivf.", "ГОТОВИМ ТЕХНИКУ"},
      {"com.flpv.", "ГОТОВИМ СНАРЯЖЕНИЕ"},
      {"com.fpsvo.", "ГОТОВИМ СНАРЯЖЕНИЕ"},
      {"client.particle.", "ГОТОВИМ СНЕГ И ДЫМ"},
      {"TextureManager", "ЧИТАЕМ ТЕКСТУРЫ"},
      {"client.resources.model.", "СОБИРАЕМ МОДЕЛИ"}
   };
   private static final Map<Class<?>, Integer> STAGE_OF = new HashMap<>();

   private FPLoadingBrand() {
   }

   public static void afterForge(LoadingOverlay var0, GuiGraphics var1) {
      if (FPLoading.works()) {
         try {
            if (forgeReload == null) {
               Field var2 = var0.getClass().getDeclaredField("reload");
               Field var3 = var0.getClass().getDeclaredField("fadeOutStart");
               var2.setAccessible(true);
               var3.setAccessible(true);
               forgeOut = var3;
               forgeReload = var2;
            }

            long var7 = forgeOut.getLong(var0);
            long var4 = Util.getMillis() - var7;
            draw(var0, (ReloadInstance)forgeReload.get(var0), var1, var7 > -1L, "ЗАГРУЗКА ИГРЫ", false);
            if (var7 > -1L && eased > 0.995F && var4 > 500L && var4 < 1900L) {
               forgeOut.setLong(var0, Util.getMillis() - 2100L);
            }
         } catch (Throwable var6) {
            FPLoading.fail("the first start", var6);
         }
      }
   }

   public static boolean instead(LoadingOverlay var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (!FPLoading.works()) {
         return false;
      } else {
         try {
            if (reload == null) {
               finish = field("f_96165_");
               fadeIn = field("f_96166_");
               fadeOut = field("f_96168_");
               inStart = field("f_96169_");
               reload = field("f_96164_");
            }

            Minecraft var5 = Minecraft.getInstance();
            long var6 = Util.getMillis();
            boolean var8 = fadeIn.getBoolean(var0);
            if (var8 && inStart.getLong(var0) == -1L) {
               inStart.setLong(var0, var6);
            }

            ReloadInstance var9 = (ReloadInstance)reload.get(var0);
            long var10 = fadeOut.getLong(var0);
            if (var5.screen != null && FPLoading.covers() < 1.0F) {
               var5.screen.render(var1, var2, var3, var4);
            }

            draw(var0, var9, var1, var10 > -1L, "ОБНОВЛЯЕМ РЕСУРСЫ", var5.screen == null && var5.level == null);
            if (var10 > -1L) {
               if (eased > 0.995F && var6 - var10 > 300L) {
                  var5.setOverlay(null);
               }
            } else if (var9.isDone() && (!var8 || var6 - inStart.getLong(var0) >= 1000L)) {
               fadeOut.setLong(var0, Util.getMillis());
               Consumer var12 = (Consumer)finish.get(var0);

               try {
                  var9.checkExceptions();
                  var12.accept(Optional.empty());
               } catch (Throwable var14) {
                  var12.accept(Optional.of(var14));
               }

               if (var5.screen != null) {
                  var5.screen.init(var5, var1.guiWidth(), var1.guiHeight());
               }
            }

            return true;
         } catch (Throwable var15) {
            FPLoading.fail("a reload of the resources", var15);
            return false;
         }
      }
   }

   private static Field field(String var0) {
      return ObfuscationReflectionHelper.findField(LoadingOverlay.class, var0);
   }

   private static void draw(Object var0, ReloadInstance var1, GuiGraphics var2, boolean var3, String var4, boolean var5) {
      if (owner != var0) {
         owner = var0;
         eased = 0.0F;
         doingAt = 0L;
         lookedAt = 0L;
         doing = "";
         detail = "";
      }

      long var6 = Util.getMillis();
      float var8 = var3 ? 1.0F : FPLoadArt.clamp(var1.getActualProgress());
      float var9 = FPLoading.lately();
      eased = eased + Math.max(0.0F, var8 - eased) * (1.0F - (float)Math.exp(-var9 * (var3 ? 8.0F : 3.0F)));
      if (var3) {
         eased = Math.min(1.0F, eased + var9 * 0.4F);
      }

      if (var6 - lookedAt > 200L) {
         lookedAt = var6;
         look(var1, var3, var6);
      }

      FPLoading.say(FPLoadView.Kind.START, var4, "", detail).percent = Math.round(eased * 100.0F);
      FPLoading.paint(var2, 0.1F + 0.8F * eased, 1.0F, var5);
   }

   private static void look(ReloadInstance var0, boolean var1, long var2) {
      if (var1) {
         detail = "ГОТОВО";
      } else if (var0 instanceof SimpleReloadInstance) {
         try {
            if (waiting == null) {
               listeners = ObfuscationReflectionHelper.findField(SimpleReloadInstance.class, "f_10802_");
               waiting = ObfuscationReflectionHelper.findField(SimpleReloadInstance.class, "f_10801_");
            }

            Set var4 = (Set)waiting.get(var0);
            int var5 = listeners.getInt(var0);
            int var6 = STAGES.length;

            for (Object var8 : var4) {
               var6 = Math.min(var6, STAGE_OF.computeIfAbsent(var8.getClass(), FPLoadingBrand::stage));
            }

            String var10 = var4.isEmpty() ? "РАССТАВЛЯЕМ ВСЁ ПО МЕСТАМ" : (var6 < STAGES.length ? STAGES[var6][1] : "ЧИТАЕМ ФАЙЛЫ");
            if (doing.isEmpty() || !var10.equals(doing) && var2 - doingAt > 700L) {
               doing = var10;
               doingAt = var2;
            }

            detail = var4.isEmpty() ? doing : doing + " · " + (var5 - var4.size()) + " ИЗ " + var5;
         } catch (Throwable var9) {
            detail = "";
            lookedAt = Long.MAX_VALUE;
         }
      }
   }

   private static int stage(Class<?> var0) {
      String var1 = var0.getName();

      for (int var2 = 0; var2 < STAGES.length; var2++) {
         if (var1.contains(STAGES[var2][0])) {
            return var2;
         }
      }

      return STAGES.length;
   }
}
