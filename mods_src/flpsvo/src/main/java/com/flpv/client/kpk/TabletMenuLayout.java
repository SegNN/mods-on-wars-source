package com.flpv.client.kpk;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;

public final class TabletMenuLayout {
   public static final int WIDTH = 1152;
   public static final int HEIGHT = 640;
   public static final int ICON_SIZE = 76;
   public static final int ICON_TOP = 25;
   public static final int CAPTION_TOP = 108;
   public static final int FIRST_CENTER = 76;
   public static final int PITCH = 124;
   public static final int ROW_CAP = 9;
   public static final int ROW_PITCH = 124;
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");

   private TabletMenuLayout() {
   }

   public static int centerX(MenuSection var0) {
      int var1 = TabletAccess.indexOf(var0);
      return var1 < 0 ? -10000 : 76 + var1 % 9 * 124;
   }

   public static int rowOf(MenuSection var0) {
      int var1 = TabletAccess.indexOf(var0);
      return var1 < 0 ? 0 : var1 / 9;
   }

   public static int iconTopRef(MenuSection var0) {
      return 25 + rowOf(var0) * 124;
   }

   public static float scale() {
      return Math.min(0.6944444F, 0.825F);
   }

   public static float offsetX() {
      return (800.0F - 1152.0F * scale()) / 2.0F;
   }

   public static double desktopX(double var0) {
      return offsetX() + var0 * scale();
   }

   public static double desktopY(double var0) {
      return var0 * scale();
   }

   public static double referenceX(double var0) {
      return (var0 - offsetX()) / scale();
   }

   public static double referenceY(double var0) {
      return var0 / scale();
   }

   public static float clockTop() {
      return 528.0F / scale() / 2.0F - 30.0F;
   }

   public static TabletMenuLayout.ImageCrop wallpaperCrop() {
      return wallpaperCrop(800.0F, 528.0F);
   }

   public static TabletMenuLayout.ImageCrop wallpaperCrop(float var0, float var1) {
      float var2 = Math.max(var0 / 1920.0F, var1 / 1080.0F);
      int var3 = Math.round(var0 / var2);
      int var4 = Math.round(var1 / var2);
      return new TabletMenuLayout.ImageCrop((1920 - var3) / 2.0F, (1080 - var4) / 2.0F, var3, var4);
   }

   public static MenuSection sectionAt(double var0, double var2) {
      double var4 = referenceX(var0);
      double var6 = referenceY(var2);
      List var8 = TabletAccess.visibleSections();
      int var9 = Math.max(1, (var8.size() + 9 - 1) / 9);
      int var10 = -1;

      for (int var11 = 0; var11 < var9; var11++) {
         if (var6 >= 25 + var11 * 124 && var6 < 130 + var11 * 124) {
            var10 = var11;
         }
      }

      if (var10 < 0) {
         return null;
      } else {
         int var13 = (int)Math.floor((var4 - 14.0) / 124.0);
         int var12 = var10 * 9 + var13;
         return var13 >= 0 && var13 < 9 && var12 < var8.size() ? (MenuSection)var8.get(var12) : null;
      }
   }

   public static String clockText(long var0) {
      ZonedDateTime var2 = ZonedDateTime.now(MOSCOW);
      return String.format(Locale.ROOT, "ВРЕМЯ %02d:%02d", var2.getHour(), var2.getMinute());
   }

   public record ImageCrop(float u, float v, int width, int height) {
   }
}
