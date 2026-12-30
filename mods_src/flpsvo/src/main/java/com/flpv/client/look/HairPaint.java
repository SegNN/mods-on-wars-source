package com.flpv.client.look;

import java.util.Arrays;

public final class HairPaint {
   static final int W = 128;
   static final int ROW = 96;
   public static final float FULL = 1.25F;
   private static final int DARK = 2760987;
   private static final String[][] FACES = new String[][]{
      {",,L,,L,,", ".gD..Dg.", ".wI..Iw.", ".b....b."},
      {"........", ".ss..ss.", ".wI..Iw.", ".b.mm.b."},
      {".L....L.", ".wD..Dw.", "..I..I..", ".b....b."},
      {",,L,,L,,", ".wI..Iw.", ".b....b.", "...mm..."}
   };
   public static final int FACE_COUNT = FACES.length;
   private static volatile int[] paint = new int[0];
   private static volatile int[][][] bows = new int[0][][];
   static final int HAIR = 1;
   static final int BEARD = 2;
   static final int EYES = 1;
   static final int CLOTH = 2;
   static final int CLOSED = 4;
   static final int STRAP = 8;
   static final int MASK = 16;
   static final int HAT = 32;
   static final int VEST = 64;
   static final int PACK = 128;
   static final int NAPE = 256;
   static final int RAISED = 7;
   static final int TUCKED = 22;

   private HairPaint() {
   }

   static void load(int[] var0) {
      paint = var0;
   }

   static void loadBows(int[] var0, int var1) {
      int var2 = var1 / 64;
      int var3 = var2 == 0 ? 0 : var0.length / var1 / 48;
      int[][][] var4 = new int[var3][var2][];
      int[] var5 = new int[6144];

      for (int var6 = 0; var6 < var3; var6++) {
         for (int var7 = 0; var7 < var2; var7++) {
            int var8 = 0;

            for (int var9 = 0; var9 < 48; var9++) {
               for (int var10 = 0; var10 < 64; var10++) {
                  int var11 = var0[(var6 * 48 + var9) * var1 + var7 * 64 + var10];
                  if (var11 >>> 24 >= 250) {
                     var5[var8++] = var9 * 64 + var10;
                     var5[var8++] = var11;
                  }
               }
            }

            var4[var6][var7] = Arrays.copyOf(var5, var8);
         }
      }

      bows = var4;
   }

   static void bow(int[] var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      int[][][] var7 = bows;
      if (var2 >= 0 && var2 < var7.length && var3 >= 0 && var3 < var7[var2].length) {
         int var8 = var1 / 64;
         var4 = lift(var4);
         int[] var9 = var7[var2][var3];

         for (byte var10 = 0; var10 < var9.length; var10 += 2) {
            int var11 = var9[var10] % 64;
            int var12 = var9[var10] / 64;
            int var13 = var9[var10 + 1];
            int var14 = var13 >>> 24;
            if (var12 >= 32 && (var6 & 192) != 0) {
               var12 -= 16;
            }

            if (!pressed(var6, var11, var12)) {
               float var15 = (var13 & 0xFF) / 200.0F;
               int var16 = var14 == 254 ? var13 & 16777215 : (var14 == 253 ? abgr(var4, var15, 0.0F) : abgr(var5, var15, 0.0F));

               for (int var17 = 0; var17 < var8; var17++) {
                  for (int var18 = 0; var18 < var8; var18++) {
                     var0[(var12 * var8 + var17) * var1 + var11 * var8 + var18] = 0xFF000000 | var16;
                  }
               }
            }
         }
      }
   }

   static HairPaint.Head bare(int[] var0, byte[] var1, int var2, int[] var3, byte[] var4, boolean var5, int var6) {
      int var7 = var2 * var2 / 4;
      int var8 = var2 / 64;
      int[] var9 = Arrays.copyOf(var0, var7);
      byte[] var10 = Arrays.copyOf(var1, var7);
      double[] var11 = new double[4];
      double[] var12 = new double[4];
      double[] var13 = new double[4];

      for (int var14 = 0; var14 < var7; var14++) {
         if (var10[var14] == 1 && var9[var14] >>> 24 != 0) {
            add(var11, var9[var14]);
         }
      }

      boolean var23 = var11[3] > 0.0;
      if (!var23) {
         for (int var15 = var7 / 2; var15 < var7; var15++) {
            if (var15 % var2 < var2 / 2 && var10[var15] == 0 && var9[var15] >>> 24 != 0) {
               add(var11, var9[var15]);
            }
         }
      }

      boolean[] var24 = new boolean[var7];

      for (int var16 = 0; var16 < var2 / 4; var16++) {
         for (int var17 = 0; var17 < var2; var17++) {
            int var18 = var16 * var2 + var17;
            int var19 = var17 / var8;
            int var20 = var16 / var8;
            if (var9[var18] >>> 24 != 0) {
               if (var19 >= 32) {
                  if ((var6 & 1) != 0) {
                     if (var5 ? var10[var18] == 2 : var10[var18] != 0 || var20 >= 8) {
                        var9[var18] = 0;
                     }

                     if (var9[var18] == 0) {
                        var10[var18] = 0;
                     }
                  }
               } else {
                  if (var20 >= 11 && var20 < 12 && (var19 == 9 || var19 == 10 || var19 == 13 || var19 == 14)) {
                     add(var13, var9[var18]);
                  }

                  boolean var21 = var10[var18] == 4;
                  if ((var21 || var10[var18] == 2 && ((isHair(var1, var2, var8, var19, var20 - 8) ? 1 : (isBeard(var19, var20 - 8) ? 2 : 0)) & var6) != 0)
                     && (!var21 || (var6 & 1) != 0)) {
                     var24[var18] = true;
                     if (!var21) {
                        add(var12, var9[var18]);
                     }
                  }
               }
            }
         }
      }

      if ((var6 & 1) != 0 && var12[3] > 20 * var8) {
         for (int var25 = var2 / 8; var25 < var2 / 4; var25++) {
            for (int var27 = 0; var27 < var2 / 2; var27++) {
               int var29 = var25 * var2 + var27;
               if (!var24[var29] && var10[var29] == 1 && (var27 / var8 < 8 || var27 / var8 >= 16) && far(var9[var29], var12) < far(var9[var29], var11) * 0.6) {
                  var24[var29] = true;
               }
            }
         }
      }

      float var26 = var11[3] == 0.0 ? 120.0F : (float)((0.299 * var11[0] + 0.587 * var11[1] + 0.114 * var11[2]) / var11[3]);
      float[] var28 = new float[6];
      int[] var30 = new int[6];
      if (var3 != null) {
         for (int var31 = 0; var31 < var7; var31++) {
            int var34 = side(var31 % var2 / var8, var31 / var2 / var8);
            if (var34 >= 0 && var10[var31] == 1 && !var24[var31] && var4[var31] == 1) {
               var28[var34] += LookRecolor.luma(var9[var31]) / Math.max(8.0F, LookRecolor.luma(var3[var31]));
               var28[5] += LookRecolor.luma(var9[var31]) / Math.max(8.0F, LookRecolor.luma(var3[var31]));
               var30[var34]++;
               var30[5]++;
            }
         }
      }

      for (int var32 = 0; var32 < var7; var32++) {
         if (var24[var32]) {
            float var35 = 1.0F;
            if (var30[5] > 0) {
               int var36 = var32;
               int var22 = side(var32 % var2 / var8, var32 / var2 / var8);
               if (var4[var32] != 1) {
                  var36 = var32 / var2 * var2 + var2 / 8 + var2 / 16;
               }

               if (var22 < 0 || var30[var22] < 24 * var8) {
                  var22 = 5;
               }

               if (var4[var36] == 1) {
                  var35 = LookRecolor.luma(var3[var36]) * var28[var22] / var30[var22] / var26;
               }
            }

            var9[var32] = 0xFF000000 | byteOf(var11, 2, var35) << 16 | byteOf(var11, 1, var35) << 8 | byteOf(var11, 0, var35);
            var10[var32] = (byte)(var23 ? 1 : 0);
         }
      }

      int var33 = 2760987;
      if (var12[3] > 20 * var8) {
         var33 = rgb(var12);
      } else if (var13[3] > 0.0 && (0.299 * var13[0] + 0.587 * var13[1] + 0.114 * var13[2]) / var13[3] < var26 * 0.75F) {
         var33 = rgb(var13);
      }

      return new HairPaint.Head(var9, var10, var33);
   }

   private static int side(int var0, int var1) {
      return var1 >= 8 ? (var0 < 32 ? var0 / 8 : -1) : (var0 >= 8 && var0 < 16 ? 4 : -1);
   }

   private static double far(int var0, double[] var1) {
      double var2 = (var0 & 0xFF) - var1[0] / var1[3];
      double var4 = (var0 >> 8 & 0xFF) - var1[1] / var1[3];
      double var6 = (var0 >> 16 & 0xFF) - var1[2] / var1[3];
      return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
   }

   private static boolean isHair(byte[] var0, int var1, int var2, int var3, int var4) {
      if (var4 < 0) {
         return var3 < 16 || var3 >= 24 || var4 < -4 || var0[15 * var2 * var1 + (var3 - 8) * var2] != 2;
      } else if (var3 >= 24) {
         return true;
      } else if (var3 >= 8 && var3 < 16) {
         if (var4 <= 2) {
            return true;
         } else {
            int var5 = var3 - 8;
            return var5 != 0 && var5 != 7
               ? var4 == 3 && var0[(10 * var2 + var2 - 1) * var1 + var3 * var2] == 2
               : var4 == 3 || var0[15 * var2 * var1 + var3 * var2] != 2;
         }
      } else {
         return var4 <= 3 || (var3 < 8 ? 7 - var3 : var3 - 16) >= 4 || var0[15 * var2 * var1 + (var3 < 8 ? 8 : 15) * var2] != 2;
      }
   }

   private static boolean isBeard(int var0, int var1) {
      return var1 < 0 || var0 < 8 || var0 >= 16 || var0 == 8 || var0 == 15 || var1 >= 5;
   }

   static void lay(int[] var0, int var1, int var2, int var3) {
      lay(var0, var1, var2, var3, false, 0);
   }

   static void lay(int[] var0, int var1, int var2, int var3, boolean var4, int var5) {
      int[] var6 = paint;
      if (var2 >= 0 && var6.length >= (var2 + 1) * 96 * 128) {
         int var7 = 128 / var1;
         int var8 = var1 / 64;
         boolean var9 = var4 && (var5 & 22) != 0;
         int var10 = var9 ? var1 / 4 : ((var5 & 192) != 0 ? var1 / 2 : var1 * 3 / 4);
         var3 = lift(var3);
         float var11 = (var3 >> 16 & 0xFF) * 1.25F / 255.0F;
         float var12 = (var3 >> 8 & 0xFF) * 1.25F / 255.0F;
         float var13 = (var3 & 0xFF) * 1.25F / 255.0F;

         for (int var14 = 0; var14 < var10; var14++) {
            for (int var15 = 0; var15 < (var9 ? var1 / 2 : var1); var15++) {
               if (!pressed(var5, var15 / var8, var14 / var8)) {
                  float var16 = 0.0F;
                  float var17 = 0.0F;

                  for (int var18 = 0; var18 < var7; var18++) {
                     for (int var19 = 0; var19 < var7; var19++) {
                        int var20 = var6[(var2 * 96 + var14 * var7 + var18) * 128 + var15 * var7 + var19];
                        int var21 = var20 >>> 24;
                        var16 += (var20 & 0xFF) * var21;
                        var17 += var21;
                     }
                  }

                  if (!(var17 <= 0.0F)) {
                     var16 /= var17;
                     var17 /= 255.0F * var7 * var7;
                     int var25 = var14 * var1 + var15;
                     int var26 = var0[var25];
                     var0[var25] = 0xFF000000
                        | mix(var26 >> 16 & 0xFF, var13 * var16, var17) << 16
                        | mix(var26 >> 8 & 0xFF, var12 * var16, var17) << 8
                        | mix(var26 & 0xFF, var11 * var16, var17);
                  }
               }
            }
         }
      }
   }

   static void girl(int[] var0, int var1, int var2) {
      int var3 = var1 / 64;

      for (int var4 = 0; var4 < var1 / 4; var4++) {
         for (int var5 = 0; var5 < var1; var5++) {
            int var6 = var5 / var3;
            int var7 = var4 / var3;
            boolean var8 = var7 >= 8 ? var6 < 32 : var6 >= 8 && var6 < 24;
            float var9 = !var8 ? 0.0F : (var7 < 8 ? (var6 < 16 ? 1.0F : 0.88F) : (var7 != 15 || var6 >= 8 && var6 < 16 ? 1.0F : 0.92F));
            var0[var4 * var1 + var5] = var8 ? 0xFF000000 | abgr(var2, var9, 0.0F) : 0;
         }
      }
   }

   static void face(int[] var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      String[] var7 = FACES[var2 >= 0 && var2 < FACES.length ? var2 : 0];
      int var8 = var1 / 64;
      int var9 = var7[1].indexOf(73) < 0 ? 2 : 1;
      boolean var10 = (var6 & 7) != 0;
      boolean var11 = (var6 & 1) != 0;
      if (var10) {
         for (int var12 = 11 * var8; var12 < 14 * var8; var12++) {
            for (int var13 = 9 * var8; var13 < 15 * var8; var13++) {
               var0[var12 * var1 + var13] = 0xFF000000 | abgr(var3, 1.0F, 0.0F);
            }
         }
      }

      for (int var20 = 0; var20 < 4; var20++) {
         for (int var21 = 0; var21 < 8; var21++) {
            if (!var11 || var20 <= 0 || var20 >= var9) {
               int var14 = var10 && (!var11 || var20 <= var9) ? (var11 && var20 == var9 ? 12 : 10 + var20) : 12 + var20;
               char var15 = var7[var20].charAt(var21);

               int var16 = switch (var15) {
                  case ',' -> abgr(var3, 0.92F, 0.0F);
                  case 'D' -> abgr(var4, 0.62F, 0.0F);
                  case 'I' -> abgr(var4, 1.1F, 12.0F);
                  case 'L' -> abgr(var5, 0.42F, 10.0F);
                  case 'b' -> blend(var3, 15498364, 0.3F);
                  case 'g' -> 13946064;
                  case 'm' -> blend(var3, 12736084, 0.34F);
                  case 's' -> blend(abgrToRgb(abgr(var3, 0.74F, 0.0F)), 11034702, 0.22F);
                  case 'w' -> 16184310;
                  default -> -1;
               };
               if (var16 >= 0) {
                  for (int var17 = 0; var17 < var8; var17++) {
                     for (int var18 = 0; var18 < var8; var18++) {
                        int var19 = (var14 * var8 + var17) * var1 + (8 + var21) * var8 + var18;
                        if (var15 != 'b' && var15 != 'm' && var15 != ',' || (var0[var19] & 16777215) == abgr(var3, 1.0F, 0.0F)) {
                           var0[var19] = 0xFF000000 | var16;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int abgr(int var0, float var1, float var2) {
      return clamp((var0 & 0xFF) * var1 + var2) << 16 | clamp((var0 >> 8 & 0xFF) * var1 + var2) << 8 | clamp((var0 >> 16 & 0xFF) * var1 + var2);
   }

   private static int abgrToRgb(int var0) {
      return (var0 & 0xFF) << 16 | var0 & 0xFF00 | var0 >> 16 & 0xFF;
   }

   private static int blend(int var0, int var1, float var2) {
      int var3 = clamp((var0 >> 16 & 0xFF) * (1.0F - var2) + (var1 >> 16 & 0xFF) * var2);
      int var4 = clamp((var0 >> 8 & 0xFF) * (1.0F - var2) + (var1 >> 8 & 0xFF) * var2);
      return clamp((var0 & 0xFF) * (1.0F - var2) + (var1 & 0xFF) * var2) << 16 | var4 << 8 | var3;
   }

   private static int clamp(float var0) {
      return Math.max(0, Math.min(255, Math.round(var0)));
   }

   static void trim(int[] var0, int var1, int var2) {
      if ((var2 & -193) != 0) {
         int var3 = var1 / 64;

         for (int var4 = 0; var4 < var1 / 4; var4++) {
            for (int var5 = var1 / 2; var5 < var1; var5++) {
               if (under(var2, var5 / var3 - 32, var4 / var3)) {
                  var0[var4 * var1 + var5] = 0;
               }
            }
         }
      }
   }

   private static boolean pressed(int var0, int var1, int var2) {
      return var2 >= 23 && ((var0 & 64) != 0 || (var0 & 128) != 0 && (var1 < 20 || var1 >= 28));
   }

   private static boolean under(int var0, int var1, int var2) {
      if ((var0 & 4) != 0) {
         return true;
      } else if (var2 < 8) {
         return (var0 & (var1 < 16 ? 32 : 18)) != 0;
      } else {
         boolean var3 = var1 >= 8 && var1 < 16;
         return (var0 & 32) != 0 && var2 < 11
            || (var0 & 2) != 0 && var2 >= (var3 ? 11 : 13)
            || (var0 & 1) != 0 && var3 && var2 >= 11 && var2 < 14
            || (var0 & 8) != 0 && (var2 == 11 || var2 == 12)
            || (var0 & 16) != 0 && (var3 || var2 == 11 || var2 < 11 && (var1 == 27 || var1 == 28))
            || (var0 & 256) != 0 && var1 > 24 && var1 < 31 && (var2 == 12 || var2 == 13);
      }
   }

   public static int lift(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      int var4 = Math.max(0, Math.round((78.0F - (0.299F * var1 + 0.587F * var2 + 0.114F * var3)) * 0.28F));
      return var1 + var4 << 16 | var2 + var4 << 8 | var3 + var4;
   }

   private static int mix(int var0, float var1, float var2) {
      return Math.max(0, Math.min(255, Math.round(var0 + (Math.min(255.0F, var1) - var0) * var2)));
   }

   private static void add(double[] var0, int var1) {
      var0[0] += var1 & 0xFF;
      var0[1] += var1 >> 8 & 0xFF;
      var0[2] += var1 >> 16 & 0xFF;
      var0[3]++;
   }

   private static int byteOf(double[] var0, int var1, float var2) {
      return var0[3] == 0.0 ? 120 : Math.max(0, Math.min(255, (int)Math.round(var0[var1] / var0[3] * var2)));
   }

   private static int rgb(double[] var0) {
      return byteOf(var0, 0, 1.0F) << 16 | byteOf(var0, 1, 1.0F) << 8 | byteOf(var0, 2, 1.0F);
   }

   public record Head(int[] skin, byte[] codes, int hair) {
   }
}
