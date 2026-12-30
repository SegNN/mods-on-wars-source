package com.flpv.client.ui;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.font.FontRenderContext;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class UiFont {
   private static final Path FILE = Path.of("config", "flpv", "ui_font.txt");
   private static Boolean wanted;
   private static volatile boolean probed;
   private static Font vec;
   private static float factor = 1.0F;
   private static volatile int generation;
   private static int depth;
   private static int capsDepth;

   private UiFont() {
   }

   public static void enter() {
      depth++;
   }

   public static void enterCaps() {
      depth++;
      capsDepth++;
   }

   public static void exitCaps() {
      if (capsDepth > 0) {
         capsDepth--;
      }

      exit();
   }

   public static boolean capsVector() {
      return capsDepth > 0;
   }

   public static void exit() {
      if (depth > 0) {
         depth--;
      }
   }

   public static boolean here() {
      return depth > 0 && vector();
   }

   public static boolean vector() {
      if (wanted == null) {
         try {
            wanted = !Files.exists(FILE) || !Files.readString(FILE).trim().equals("vector=false");
         } catch (Exception var1) {
            wanted = true;
         }
      }

      return wanted && base() != null;
   }

   public static boolean wanted() {
      vector();
      return wanted;
   }

   public static boolean available() {
      return base() != null;
   }

   public static void set(boolean var0) {
      wanted = var0;
      generation++;

      try {
         Files.createDirectories(FILE.getParent());
         Files.writeString(FILE, "vector=" + var0);
      } catch (Exception var2) {
      }
   }

   public static int generation() {
      return generation;
   }

   public static Font base() {
      return probed ? vec : probe();
   }

   private static synchronized Font probe() {
      if (probed) {
         return vec;
      } else {
         Font var19;
         try {
            boolean var0 = false;

            for (String var4 : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
               if ("Bahnschrift".equalsIgnoreCase(var4)) {
                  var0 = true;
               }
            }

            if (var0) {
               var19 = new Font("Bahnschrift", 1, 1);
               FontRenderContext var21 = new FontRenderContext(null, true, true);
               double var22 = var19.deriveFont(100.0F).createGlyphVector(var21, "Н").getVisualBounds().getHeight();
               double var5 = 96.0;

               try (InputStream var7 = UiFont.class.getResourceAsStream("/assets/flpv/font/minecraft_ten_two.ttf")) {
                  if (var7 != null) {
                     Font var8 = Font.createFont(0, var7).deriveFont(100.0F);
                     var5 = var8.createGlyphVector(var21, "Н").getVisualBounds().getHeight();
                  }
               }

               factor = var22 > 1.0 ? (float)(var5 / var22) : 1.0F;
               vec = var19;
               return vec;
            }

            var19 = null;
         } catch (Throwable var17) {
            vec = null;
            return vec;
         } finally {
            probed = true;
         }

         return var19;
      }
   }

   public static Font sized(float var0) {
      return base().deriveFont(var0 * factor);
   }

   public static char instead(char var0) {
      return switch (var0) {
         case '←' -> '‹';
         case '→' -> '›';
         case '−' -> '–';
         case '≈' -> '~';
         case '✕', '✖' -> '×';
         default -> '\u0000';
      };
   }

   public static String signs(String var0) {
      for (int var1 = 0; var1 < var0.length(); var1++) {
         if (instead(var0.charAt(var1)) != 0) {
            StringBuilder var2 = new StringBuilder(var0);

            for (int var3 = var1; var3 < var0.length(); var3++) {
               if (instead(var0.charAt(var3)) != 0) {
                  var2.setCharAt(var3, instead(var0.charAt(var3)));
               }
            }

            return var2.toString();
         }
      }

      return var0;
   }

   public static float factor() {
      base();
      return factor;
   }
}
