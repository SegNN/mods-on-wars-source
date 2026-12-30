package com.fpsvo.client.menu;

import com.flpv.client.gui.menu.FLPVTitleBaseScreen;
import com.fpsvo.FPSVO;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.Util;

final class SvoMenuTrack {
   private static double length = 296.64;
   private static byte[] loud = new byte[0];
   private static byte[] bass = new byte[0];
   private static float[] hitAt = new float[0];
   private static float[] hitBy = new float[0];
   private static float[] cuts = new float[0];
   private static boolean loaded;
   private static long own;
   static double testAt = -1.0;

   private SvoMenuTrack() {
   }

   private static void load() {
      if (!loaded) {
         loaded = true;
         own = Util.getMillis();

         try (InputStream var0 = SvoMenuTrack.class.getResourceAsStream("/assets/fpsvo/menu/track.txt")) {
            for (String var4 : new String(var0.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
               int var5 = var4.indexOf(32);
               if (var5 >= 0) {
                  String var6 = var4.substring(var5 + 1).trim();
                  String var7 = var4.substring(0, var5);
                  switch (var7) {
                     case "length":
                        length = Double.parseDouble(var6);
                        break;
                     case "loud10":
                        loud = row(var6);
                        break;
                     case "bass20":
                        bass = row(var6);
                        break;
                     case "hits":
                        String[] var15 = var6.split(" ");
                        hitAt = new float[var15.length];
                        hitBy = new float[var15.length];

                        for (int var16 = 0; var16 < var15.length; var16++) {
                           int var11 = var15[var16].indexOf(58);
                           hitAt[var16] = Float.parseFloat(var15[var16].substring(0, var11));
                           hitBy[var16] = Float.parseFloat(var15[var16].substring(var11 + 1));
                        }
                        break;
                     case "cuts":
                        String[] var9 = var6.split(" ");
                        cuts = new float[var9.length];

                        for (int var10 = 0; var10 < var9.length; var10++) {
                           cuts[var10] = Float.parseFloat(var9[var10]);
                        }
                  }
               }
            }
         } catch (Throwable var14) {
            FPSVO.LOGGER.warn("fpsvo: the data of the menu track is missing: {}", var14.toString());
         }
      }
   }

   private static byte[] row(String var0) {
      byte[] var1 = new byte[var0.length()];

      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = (byte)Character.digit(var0.charAt(var2), 36);
      }

      return var1;
   }

   static double now() {
      load();
      if (testAt >= 0.0) {
         return testAt;
      } else {
         double var0 = FLPVTitleBaseScreen.menuMusicSeconds();
         return (var0 >= 0.0 ? var0 : (Util.getMillis() - own) / 1000.0) % length;
      }
   }

   private static float at(byte[] var0, double var1, double var3) {
      if (var0.length == 0) {
         return 0.0F;
      } else {
         double var5 = Math.max(0.0, var1 * var3);
         int var7 = Math.min(var0.length - 1, (int)var5);
         int var8 = Math.min(var0.length - 1, var7 + 1);
         return (float)(var0[var7] + (var0[var8] - var0[var7]) * (var5 - (int)var5)) / 35.0F;
      }
   }

   static float loud(double var0) {
      return at(loud, var0, 10.0);
   }

   static float bass(double var0) {
      return at(bass, var0, 20.0);
   }

   static int stroke(double var0) {
      int var2 = 0;
      int var3 = hitAt.length;

      while (var2 < var3) {
         int var4 = var2 + var3 >>> 1;
         if (hitAt[var4] <= var0) {
            var2 = var4 + 1;
         } else {
            var3 = var4;
         }
      }

      return var2 - 1;
   }

   static float strength(int var0) {
      return var0 >= 0 && var0 < hitBy.length ? hitBy[var0] : 0.0F;
   }

   static float ring(double var0) {
      int var2 = stroke(var0);
      return var2 < 0 ? 0.0F : (float)(hitBy[var2] * Math.exp(-(var0 - hitAt[var2]) * 5.5));
   }

   static int scene(double var0) {
      int var2 = 0;

      while (var2 < cuts.length && cuts[var2] <= var0) {
         var2++;
      }

      return var2;
   }

   static float coming(double var0) {
      int var2 = scene(var0);
      if (var2 >= cuts.length) {
         return 0.0F;
      } else {
         double var3 = 1.5 - 1.15 * Math.min(1.0F, loud(cuts[var2]) * 1.25F);
         double var5 = (var0 - (cuts[var2] - var3)) / var3;
         var5 = Math.max(0.0, Math.min(1.0, var5));
         return (float)(var5 * var5 * (3.0 - 2.0 * var5));
      }
   }

   static float share(double var0) {
      int var2 = scene(var0);
      double var3 = var2 == 0 ? 0.0 : cuts[var2 - 1];
      double var5 = var2 >= cuts.length ? length : cuts[var2];
      return (float)Math.max(0.0, Math.min(1.0, (var0 - var3) / Math.max(0.1, var5 - var3)));
   }
}
