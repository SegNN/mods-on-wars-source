package com.flpv.client.gui.economy;

import java.util.HashMap;
import java.util.Map;

public final class PixelIcons {
   public static final String GEAR = "gear";
   public static final String SHAFT = "shaft";
   public static final String BEARING = "bearing";
   public static final String PISTON = "piston";
   public static final String BOARD = "board";
   public static final String CASING = "casing";
   public static final String THERMO = "thermo";
   public static final String SNOW = "snow";
   public static final String BOLT = "bolt";
   public static final String DROP = "drop";
   public static final String WINDOW = "window";
   public static final String WALL = "wall";
   public static final String BLAST = "blast";
   public static final String WRENCH = "wrench";
   public static final String CHECK = "check";
   public static final String CROSS = "cross";
   public static final String WARN = "warn";
   public static final String MACHINE = "machine";
   public static final String DOLLAR = "dollar";
   public static final String COIN = "coin";
   public static final String SKULL = "skull";
   public static final String CROSSHAIR = "crosshair";
   public static final String CLOCK = "clock";
   public static final String LOCK = "lock";
   public static final String UNLOCK = "unlock";
   public static final String USER = "user";
   public static final String SHIELD = "shield";
   public static final String GEM = "gem";
   public static final String BAG = "bag";
   public static final String PATCH = "patch";
   public static final String BRUSH = "brush";
   public static final String TANK = "tank";
   public static final String PLANE = "plane";
   public static final String GUN = "gun";
   public static final String TRUCK = "truck";
   public static final String LINK = "link";
   public static final String BULLET = "bullet";
   public static final String ORBIT = "orbit";
   public static final String TROPHY = "trophy";
   public static final String MEDIC = "medic";
   public static final String LOGS = "logs";
   private static final Map<String, String[]> CACHE = new HashMap<>();

   private PixelIcons() {
   }

   public static String[] of(String var0) {
      return CACHE.computeIfAbsent(var0, PixelIcons::build);
   }

   private static String[] build(String var0) {
      PixelIcons.Grid var1 = new PixelIcons.Grid();
      switch (var0) {
         case "trophy":
            var1.rect(4, 1, 8, 5);
            var1.rect(5, 6, 6, 2);
            var1.rect(6, 8, 4, 1);
            var1.frame(1, 2, 4, 4);
            var1.frame(11, 2, 4, 4);
            var1.rect(7, 9, 2, 3);
            var1.rect(5, 12, 6, 1);
            var1.rect(4, 13, 8, 2);
            var1.clear(6, 2);
            var1.clear(6, 3);
            var1.clear(6, 4);
            break;
         case "gear":
            double var32 = 7.5;

            for (int var49 = 0; var49 < 16; var49++) {
               for (int var52 = 0; var52 < 16; var52++) {
                  double var53 = Math.hypot(var52 - var32, var49 - var32);
                  double var10 = Math.atan2(var49 - var32, var52 - var32);
                  boolean var12 = var53 <= 7.6 && var53 > 5.2 && Math.floorMod((int)Math.floor((var10 + Math.PI) / (Math.PI * 2) * 16.0), 2) == 0;
                  if (var53 <= 5.4 && var53 >= 2.4 || var12) {
                     var1.g[var49][var52] = true;
                  }
               }
            }
            break;
         case "shaft":
            var1.rect(2, 6, 12, 4);
            var1.rect(0, 3, 3, 10);
            var1.rect(13, 3, 3, 10);
            var1.clear(1, 3);
            var1.clear(1, 12);
            var1.clear(14, 3);
            var1.clear(14, 12);

            for (byte var31 = 5; var31 <= 11; var31 += 3) {
               var1.clear(var31, 7);
            }

            var1.rect(6, 4, 4, 2);
            var1.rect(6, 10, 4, 2);
            break;
         case "bearing":
            var1.ring(7.5, 7.5, 6.0, 7.8);
            var1.ring(7.5, 7.5, 2.4, 3.6);

            for (int var30 = 0; var30 < 6; var30++) {
               double var42 = (Math.PI * 2) * var30 / 6.0;
               var1.disc(7.5 + Math.cos(var42) * 4.9, 7.5 + Math.sin(var42) * 4.9, 0.9);
            }
            break;
         case "piston":
            var1.frame(3, 0, 10, 9);
            var1.rect(4, 3, 8, 4);
            var1.rect(7, 7, 2, 5);
            var1.disc(7.5, 13.0, 2.2);
            var1.clear(7, 13);
            var1.clear(8, 13);
            var1.clear(7, 12);
            var1.clear(8, 12);
            break;
         case "board":
            var1.frame(1, 1, 14, 14);
            var1.rect(5, 5, 6, 6);

            for (int var29 = 0; var29 < 3; var29++) {
               var1.rect(6 + var29 * 2, 3, 1, 2);
               var1.rect(6 + var29 * 2, 11, 1, 2);
               var1.rect(3, 6 + var29 * 2, 2, 1);
               var1.rect(11, 6 + var29 * 2, 2, 1);
            }
            break;
         case "casing":
            var1.frame(1, 3, 14, 11);
            var1.rect(1, 6, 14, 1);
            var1.rect(3, 9, 6, 1);
            var1.rect(3, 11, 6, 1);
            var1.rect(11, 9, 2, 3);
            break;
         case "thermo":
            var1.frame(6, 0, 4, 10);
            var1.disc(7.5, 12.0, 3.3);
            var1.rect(7, 4, 2, 7);
            var1.clear(7, 12);
            var1.clear(8, 12);
            break;
         case "snow":
            var1.line(7, 0, 8, 15);
            var1.line(1, 4, 14, 11);
            var1.line(1, 11, 14, 4);
            var1.line(8, 0, 7, 15);
            var1.line(1, 3, 14, 12);
            var1.line(1, 12, 14, 3);

            for (int[] var51 : new int[][]{{7, 2}, {8, 2}, {7, 13}, {8, 13}, {2, 5}, {13, 10}, {2, 10}, {13, 5}}) {
               var1.px(var51[0], var51[1]);
            }
            break;
         case "bolt":
            int[][] var27 = new int[][]{{9, 11}, {8, 10}, {7, 9}, {6, 9}, {5, 9}, {4, 12}, {7, 11}, {6, 10}, {5, 9}, {4, 8}, {3, 7}, {3, 6}, {2, 5}};
            int var40 = 1;

            for (int[] var9 : var27) {
               var1.rect(var9[0], var40, var9[1] - var9[0] + 1, 1);
               var40++;
            }
            break;
         case "drop":
            var1.disc(7.5, 10.0, 4.6);

            for (int var26 = 1; var26 < 7; var26++) {
               var1.rect(8 - (var26 + 1) / 2, var26, (var26 + 1) / 2 * 2, 1);
            }

            var1.clear(10, 9);
            var1.clear(10, 10);
            var1.clear(9, 8);
            break;
         case "window":
            var1.frame(1, 1, 14, 14);
            var1.rect(7, 1, 2, 14);
            var1.rect(1, 7, 14, 2);
            var1.px(3, 3);
            var1.px(4, 3);
            var1.px(3, 4);
            var1.px(11, 10);
            var1.px(12, 10);
            var1.px(11, 11);
            break;
         case "wall":
            for (int var25 = 0; var25 < 4; var25++) {
               int var39 = 1 + var25 * 4;
               var1.rect(0, var39, 16, 1);
               int var46 = var25 % 2 == 0 ? 0 : 4;

               for (int var7 = var46; var7 < 16; var7 += 8) {
                  var1.rect(var7, var39, 1, 4);
               }
            }

            var1.rect(0, 15, 16, 1);
            break;
         case "blast":
            var1.disc(7.5, 7.5, 3.2);
            int[] var24 = new int[]{7, 5, 7, 5, 7, 5, 7, 5, 6, 4, 6, 4};

            for (int var38 = 0; var38 < var24.length; var38++) {
               double var45 = (Math.PI * 2) * var38 / var24.length;
               var1.line(7, 7, (int)Math.round(7.5 + Math.cos(var45) * var24[var38]), (int)Math.round(7.5 + Math.sin(var45) * var24[var38]));
               var1.line(8, 8, (int)Math.round(7.5 + Math.cos(var45) * var24[var38]), (int)Math.round(7.5 + Math.sin(var45) * var24[var38]));
            }
            break;
         case "wrench":
            var1.thickLine(5, 10, 13, 2);
            var1.disc(4.0, 11.0, 3.4);
            var1.clear(3, 12);
            var1.clear(4, 12);
            var1.clear(3, 13);
            var1.rect(12, 1, 3, 3);
            var1.clear(14, 1);
            break;
         case "check":
            var1.thickLine(2, 8, 6, 12);
            var1.thickLine(6, 12, 13, 3);
            break;
         case "cross":
            var1.thickLine(2, 2, 12, 12);
            var1.thickLine(12, 2, 2, 12);
            break;
         case "warn":
            for (int var22 = 1; var22 < 14; var22++) {
               var1.rect(8 - (var22 + 1) / 2 - 0, var22, (var22 + 1) / 2 * 2, 1);
            }

            var1.rect(7, 4, 2, 5);
            var1.rect(7, 10, 2, 2);

            for (int var23 = 4; var23 < 9; var23++) {
               var1.clear(7, var23);
               var1.clear(8, var23);
            }

            var1.clear(7, 10);
            var1.clear(8, 10);
            var1.clear(7, 11);
            var1.clear(8, 11);
            break;
         case "machine":
            var1.frame(0, 4, 16, 10);
            var1.rect(2, 1, 5, 3);
            var1.rect(9, 6, 5, 4);
            var1.disc(4.5, 9.5, 2.2);
            var1.rect(11, 12, 3, 1);
            break;
         case "dollar":
            var1.ring(7.5, 7.5, 6.0, 7.8);
            var1.rect(7, 2, 2, 12);
            var1.rect(5, 4, 6, 1);
            var1.rect(5, 4, 1, 4);
            var1.rect(5, 7, 6, 2);
            var1.rect(10, 8, 1, 4);
            var1.rect(5, 11, 6, 1);
            var1.clear(7, 2);
            var1.clear(8, 2);
            var1.clear(7, 13);
            var1.clear(8, 13);
            break;
         case "coin":
            var1.ring(7.5, 7.5, 5.6, 7.8);
            var1.ring(7.5, 7.5, 2.4, 3.6);
            break;
         case "skull":
            var1.disc(7.5, 6.2, 6.0);
            var1.rect(4, 10, 8, 4);

            for (int var21 = 4; var21 < 10; var21++) {
               for (int var37 = 0; var37 < 16; var37++) {
                  if (Math.hypot(var37 - 5, var21 - 6.5) <= 1.7 || Math.hypot(var37 - 10, var21 - 6.5) <= 1.7) {
                     var1.clear(var37, var21);
                  }
               }
            }

            var1.clear(7, 9);
            var1.clear(8, 9);
            var1.clear(6, 12);
            var1.clear(9, 12);
            var1.clear(6, 13);
            var1.clear(9, 13);
            var1.clear(7, 13);
            var1.clear(8, 13);
            break;
         case "crosshair":
            var1.ring(7.5, 7.5, 4.6, 6.2);
            var1.rect(7, 0, 2, 5);
            var1.rect(7, 11, 2, 5);
            var1.rect(0, 7, 5, 2);
            var1.rect(11, 7, 5, 2);
            var1.rect(7, 7, 2, 2);
            break;
         case "clock":
            var1.ring(7.5, 7.5, 6.0, 7.8);
            var1.rect(7, 3, 2, 6);
            var1.rect(7, 7, 5, 2);
            break;
         case "lock":
            var1.rect(2, 7, 12, 8);
            var1.rect(4, 2, 2, 5);
            var1.rect(10, 2, 2, 5);
            var1.rect(6, 1, 4, 2);
            var1.clear(7, 10);
            var1.clear(8, 10);
            var1.clear(7, 11);
            var1.clear(8, 11);
            var1.clear(7, 12);
            var1.clear(8, 12);
            break;
         case "unlock":
            var1.rect(2, 7, 12, 8);
            var1.rect(10, 2, 2, 5);
            var1.rect(6, 1, 6, 2);
            var1.rect(6, 1, 2, 4);
            var1.clear(7, 10);
            var1.clear(8, 10);
            var1.clear(7, 11);
            var1.clear(8, 11);
            var1.clear(7, 12);
            var1.clear(8, 12);
            break;
         case "user":
            var1.disc(7.5, 4.6, 3.4);

            for (int var20 = 9; var20 < 16; var20++) {
               for (int var36 = 0; var36 < 16; var36++) {
                  double var44 = Math.pow((var36 - 7.5) / 6.8, 2.0) + Math.pow((var20 - 15.5) / 6.5, 2.0);
                  if (var44 <= 1.0) {
                     var1.g[var20][var36] = true;
                  }
               }
            }
            break;
         case "shield":
            for (int var18 = 0; var18 < 16; var18++) {
               int var34 = var18 < 9 ? 6 : Math.max(0, 6 - (var18 - 8));

               for (int var6 = 8 - var34; var6 < 8 + var34; var6++) {
                  var1.px(var6, var18);
               }
            }

            for (int var19 = 3; var19 < 11; var19++) {
               int var35 = var19 < 8 ? 3 : Math.max(0, 3 - (var19 - 7));

               for (int var43 = 8 - var35; var43 < 8 + var35; var43++) {
                  var1.clear(var43, var19);
               }
            }

            var1.rect(7, 4, 2, 5);
            break;
         case "gem":
            for (int var14 = 1; var14 <= 5; var14++) {
               var1.rect(5 - (var14 - 1), var14, 6 + (var14 - 1) * 2, 1);
            }

            for (int var15 = 6; var15 <= 14; var15++) {
               int var33 = (int)Math.ceil(1.0 + (var15 - 5) * 0.72);
               var1.rect(var33, var15, 16 - var33 * 2, 1);
            }

            for (int var16 = 2; var16 < 5; var16++) {
               var1.clear(6, var16);
               var1.clear(9, var16);
            }

            for (int var17 = 0; var17 < 16; var17++) {
               var1.clear(var17, 5);
            }

            var1.rect(2, 5, 12, 1);
            var1.clear(5, 5);
            var1.clear(10, 5);
            break;
         case "bag":
            var1.frame(3, 4, 10, 11);
            var1.ring(7.5, 2.5, 1.6, 2.7);
            var1.rect(3, 8, 10, 1);
            var1.rect(6, 7, 4, 3);
            var1.frame(5, 10, 6, 4);
            var1.rect(1, 9, 2, 5);
            var1.rect(13, 9, 2, 5);
            break;
         case "medic":
            var1.frame(1, 1, 14, 14);
            var1.rect(6, 4, 4, 8);
            var1.rect(4, 6, 8, 4);
            break;
         case "logs":
            var1.ring(7.5, 4.0, 2.4, 3.7);
            var1.ring(4.0, 11.0, 2.4, 3.7);
            var1.ring(11.0, 11.0, 2.4, 3.7);
            var1.rect(7, 4, 2, 1);
            var1.rect(4, 11, 1, 1);
            var1.rect(11, 11, 1, 1);
            break;
         case "patch":
            var1.frame(1, 1, 14, 14);
            var1.rect(4, 4, 8, 2);
            var1.rect(4, 7, 8, 2);
            var1.rect(4, 10, 8, 2);
            var1.clear(1, 1);
            var1.clear(14, 1);
            var1.clear(1, 14);
            var1.clear(14, 14);
            break;
         case "brush":
            var1.thickLine(5, 10, 13, 2);
            var1.disc(4.0, 11.5, 3.2);
            var1.clear(2, 14);
            var1.clear(3, 14);
            break;
         case "tank":
            var1.rect(3, 4, 7, 3);
            var1.rect(10, 5, 6, 1);
            var1.rect(1, 7, 14, 3);
            var1.rect(0, 10, 16, 3);
            var1.clear(0, 10);
            var1.clear(15, 10);
            var1.clear(0, 12);
            var1.clear(15, 12);

            for (byte var13 = 2; var13 < 15; var13 += 3) {
               var1.clear(var13, 11);
            }
            break;
         case "plane":
            var1.rect(7, 0, 2, 14);
            var1.rect(6, 1, 4, 3);
            var1.rect(1, 7, 14, 2);
            var1.rect(3, 6, 10, 1);
            var1.rect(5, 12, 6, 2);
            break;
         case "gun":
            var1.rect(0, 6, 3, 2);
            var1.rect(2, 5, 9, 4);
            var1.rect(11, 4, 4, 6);
            var1.rect(6, 9, 3, 6);
            var1.rect(3, 9, 2, 4);
            break;
         case "truck":
            var1.rect(0, 4, 9, 8);
            var1.rect(9, 6, 6, 6);
            var1.clear(11, 7);
            var1.clear(12, 7);
            var1.clear(13, 7);
            var1.disc(4.0, 13.0, 2.2);
            var1.disc(12.0, 13.0, 2.2);
            var1.clear(4, 13);
            var1.clear(12, 13);
            break;
         case "link":
            var1.frame(0, 5, 9, 6);
            var1.frame(7, 5, 9, 6);
            var1.rect(7, 7, 2, 2);
            break;
         case "bullet":
            var1.rect(7, 0, 2, 1);
            var1.rect(6, 1, 4, 1);
            var1.rect(5, 2, 6, 4);
            var1.rect(4, 6, 8, 1);
            var1.rect(4, 7, 8, 7);
            var1.clear(4, 10);
            var1.clear(5, 10);
            var1.clear(6, 10);
            var1.clear(7, 10);
            var1.clear(8, 10);
            var1.clear(9, 10);
            var1.clear(10, 10);
            var1.clear(11, 10);
            var1.rect(4, 14, 8, 1);
            var1.clear(7, 14);
            var1.clear(8, 14);
            break;
         case "orbit":
            var1.ring(7.5, 8.5, 4.6, 6.4);

            for (int var4 = 0; var4 < 8; var4++) {
               for (int var5 = 9; var5 < 16; var5++) {
                  var1.clear(var5, var4);
               }
            }

            var1.disc(12.5, 3.5, 2.2);
            break;
         default:
            var1.frame(2, 2, 12, 12);
      }

      return var1.rows();
   }

   private static final class Grid {
      final boolean[][] g = new boolean[16][16];

      void px(int var1, int var2) {
         if (var1 >= 0 && var1 < 16 && var2 >= 0 && var2 < 16) {
            this.g[var2][var1] = true;
         }
      }

      void clear(int var1, int var2) {
         if (var1 >= 0 && var1 < 16 && var2 >= 0 && var2 < 16) {
            this.g[var2][var1] = false;
         }
      }

      void rect(int var1, int var2, int var3, int var4) {
         for (int var5 = var2; var5 < var2 + var4; var5++) {
            for (int var6 = var1; var6 < var1 + var3; var6++) {
               this.px(var6, var5);
            }
         }
      }

      void frame(int var1, int var2, int var3, int var4) {
         this.rect(var1, var2, var3, 1);
         this.rect(var1, var2 + var4 - 1, var3, 1);
         this.rect(var1, var2, 1, var4);
         this.rect(var1 + var3 - 1, var2, 1, var4);
      }

      void disc(double var1, double var3, double var5) {
         for (int var7 = 0; var7 < 16; var7++) {
            for (int var8 = 0; var8 < 16; var8++) {
               if (Math.hypot(var8 - var1, var7 - var3) <= var5) {
                  this.g[var7][var8] = true;
               }
            }
         }
      }

      void ring(double var1, double var3, double var5, double var7) {
         for (int var9 = 0; var9 < 16; var9++) {
            for (int var10 = 0; var10 < 16; var10++) {
               double var11 = Math.hypot(var10 - var1, var9 - var3);
               if (var11 >= var5 && var11 <= var7) {
                  this.g[var9][var10] = true;
               }
            }
         }
      }

      void line(int var1, int var2, int var3, int var4) {
         int var5 = Math.max(Math.abs(var3 - var1), Math.abs(var4 - var2));

         for (int var6 = 0; var6 <= var5; var6++) {
            double var7 = var5 == 0 ? 0.0 : (double)var6 / var5;
            this.px((int)Math.round(var1 + (var3 - var1) * var7), (int)Math.round(var2 + (var4 - var2) * var7));
         }
      }

      void thickLine(int var1, int var2, int var3, int var4) {
         this.line(var1, var2, var3, var4);
         this.line(var1 + 1, var2, var3 + 1, var4);
         this.line(var1, var2 + 1, var3, var4 + 1);
      }

      String[] rows() {
         String[] var1 = new String[16];

         for (int var2 = 0; var2 < 16; var2++) {
            StringBuilder var3 = new StringBuilder();

            for (int var4 = 0; var4 < 16; var4++) {
               var3.append((char)(this.g[var2][var4] ? '#' : '.'));
            }

            var1[var2] = var3.toString();
         }

         return var1;
      }
   }
}
