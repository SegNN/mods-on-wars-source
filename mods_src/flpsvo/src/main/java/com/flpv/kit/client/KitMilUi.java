package com.flpv.kit.client;

public final class KitMilUi {
   public static final KitMilUi.Tone TONE_PANEL = new KitMilUi.Tone(-12962771, -233171180, -14212322, -15527665);
   public static final KitMilUi.Tone TONE_TRACK = new KitMilUi.Tone(-12962771, -15856373, -15396080, -16119545);
   public static final KitMilUi.Tone TONE_KEY = new KitMilUi.Tone(-12304843, -13883358, -13028308, -14475237);
   public static final String[] ICON_CROSS = new String[]{"#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"};
   public static final String[] ICON_PAGE_L = new String[]{"..#", ".#.", "#..", ".#.", "..#"};
   public static final String[] ICON_PAGE_R = new String[]{"#..", ".#.", "..#", ".#.", "#.."};
   public static final String[] ICON_CHECK = new String[]{"......#", ".....##", "#...##.", "##.##..", ".###...", "..#...."};
   public static final String[] ICON_LOCK = new String[]{".###.", "#...#", "#...#", "#####", "##.##", "#####"};
   public static final String[] ICON_MINUS = new String[]{"#####"};
   public static final String[] ICON_PLUS = new String[]{"..#..", "..#..", "#####", "..#..", "..#.."};
   public static final String[] ICON_RING = new String[]{".###.", "#...#", "#.#.#", "#...#", ".###."};
   public static final String[] ICON_HELMET = new String[]{
      "....#####....", "..##+++++##..", ".#++##==##-#.", ".#+###==###-.", "#+#########-#", "#=#########=#", "##-.......-##", "##.........##", ".#.........#."
   };
   public static final String[] ICON_GLASSES = new String[]{"##############", "#+----##+----#", "#-----##-----#", "#----#..#----#", ".####....####."};
   public static final String[] ICON_VEST = new String[]{
      ".##......##.", ".#+......#+.", ".#+......#+.", ".##########.", ".#++++++++#.", ".#=##=##=-#.", "############", "#+#+##+##+-#", "############"
   };
   public static final String[] ICON_RIG = new String[]{
      ".##..##.", ".#+..#+.", ".#+..#+.", "########", "#++++++#", "#------#", "########", "#=#==#=#", "########"
   };
   public static final String[] ICON_GLOVE = new String[]{
      "...#+#+#+#.", "...#+#+#+#.", "...#+#+#+#.", ".#.#######.", "#+#=======#", "#+##-=-=-=#", ".##########", "..########.", "...======..", "...######.."
   };

   private KitMilUi() {
   }

   public static void icon(KitPixelCanvas var0, String[] var1, float var2, float var3, float var4, int var5) {
      float var6 = Math.round(var2);
      float var7 = Math.round(var3);

      for (int var8 = 0; var8 < var1.length; var8++) {
         String var9 = var1[var8];
         int var10 = 0;
         char var11 = '.';

         for (int var12 = 0; var12 <= var9.length(); var12++) {
            char var13 = var12 < var9.length() ? var9.charAt(var12) : 46;
            if (var13 != var11) {
               if (var11 != '.') {
                  var0.rect(var6 + var10 * var4, var7 + var8 * var4, (var12 - var10) * var4, var4, tone(var5, var11));
               }

               var11 = "#+-=".indexOf(var13) >= 0 ? var13 : 46;
               var10 = var12;
            }
         }
      }
   }

   private static int tone(int var0, char var1) {
      float var2 = switch (var1) {
         case '-' -> 0.62F;
         case '=' -> 0.32F;
         default -> 1.0F;
      };
      float var3 = var1 == '+' ? 0.45F : 0.0F;
      int var4 = Math.round((var0 >> 16 & 0xFF) * var2 + (255.0F - (var0 >> 16 & 0xFF) * var2) * var3);
      int var5 = Math.round((var0 >> 8 & 0xFF) * var2 + (255.0F - (var0 >> 8 & 0xFF) * var2) * var3);
      int var6 = Math.round((var0 & 0xFF) * var2 + (255.0F - (var0 & 0xFF) * var2) * var3);
      return var0 & 0xFF000000 | var4 << 16 | var5 << 8 | var6;
   }

   public static float iconW(String[] var0) {
      return var0[0].length();
   }

   public static float iconH(String[] var0) {
      return var0.length;
   }

   public static KitMilUi.Tone toneOf(int var0) {
      int var1 = -16777216;
      return new KitMilUi.Tone(
         KitPixelCanvas.mix(var0, var1, 0.72F),
         KitPixelCanvas.mix(var0, var1, 0.38F),
         KitPixelCanvas.mix(var0, -1, 0.1F),
         KitPixelCanvas.mix(var0, var1, 0.55F)
      );
   }

   public static void plate(KitPixelCanvas var0, float var1, float var2, float var3, float var4, int var5, KitMilUi.Tone var6) {
      int var7 = Math.round(var3);
      int var8 = Math.round(var4);
      int var9 = Math.max(0, Math.min(var5, (Math.min(var7, var8) - 1) / 2));
      int var10 = 0;
      int var11 = -1;
      int var12 = 0;

      for (int var13 = 0; var13 <= var8; var13++) {
         boolean var14 = var13 == 0 || var13 == var8 - 1;
         int var15 = var13 < var9 ? var9 - var13 : (var13 >= var8 - var9 ? var9 - (var8 - 1 - var13) : 0);
         int var16 = var13 == 1 ? var6.light() : (var13 == var8 - 2 ? var6.shade() : var6.fill());
         int var17 = var13 >= var8 ? -2 : var15 << 1 | (var14 ? 1 : 0);
         if (var13 >= var8 || var17 != var11 || var16 != var12) {
            if (var11 >= 0) {
               int var18 = var11 >> 1;
               int var19 = var13 - var10;
               if ((var11 & 1) != 0) {
                  var0.rect(var1 + var18, var2 + var10, var7 - 2 * var18, var19, var6.edge());
               } else {
                  var0.rect(var1 + var18, var2 + var10, 1.0F, var19, var6.edge());
                  var0.rect(var1 + var7 - var18 - 1.0F, var2 + var10, 1.0F, var19, var6.edge());
                  var0.rect(var1 + var18 + 1.0F, var2 + var10, var7 - 2 * var18 - 2, var19, var12);
               }
            }

            var10 = var13;
            var11 = var17;
            var12 = var16;
         }
      }
   }

   public static void tile(KitPixelCanvas var0, float var1, float var2, int var3, int var4, String[] var5, int var6) {
      plate(var0, var1, var2, var3, var3, 1, toneOf(var4));
      icon(var0, var5, var1 + (var3 - iconW(var5) * var6) / 2.0F, var2 + (var3 - iconH(var5) * var6) / 2.0F, var6, -1052689);
   }

   public static float keyCap(KitPixelCanvas var0, float var1, float var2, float var3, String var4, float var5, int var6) {
      float var7 = Math.round(var0.textWidth(var4, var5) + 6.0F);
      plate(var0, var1, var2, var7, var3, 1, TONE_KEY);
      var0.text(var4, var1, var2, var7, var3, KitPixelCanvas.Align.CENTER, var5, var6);
      return var7;
   }

   public record Tone(int edge, int fill, int light, int shade) {
   }
}
