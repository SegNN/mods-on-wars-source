package com.flpv.org;

import java.util.Arrays;
import java.util.Base64;

public final class OrgFlag {
   public static final int W = 24;
   public static final int H = 16;
   public static final int COLORS = 32;
   public static final int SIZE = 384;
   public static final int[] PALETTE = new int[]{
      -15921904,
      -12959929,
      -8748404,
      -3946032,
      -657931,
      -10733023,
      -8774104,
      -3134670,
      -1542366,
      -674000,
      -401333,
      -14791381,
      -13660346,
      -7550133,
      -10786005,
      -14710134,
      -15456181,
      -13804632,
      -11552769,
      -13842768,
      -9748576,
      -6591489,
      -4049521,
      -684107,
      -3827093,
      -1649240,
      -11920870,
      -7700657,
      -6270934,
      -10851457,
      -3827174,
      -6286817
   };

   private OrgFlag() {
   }

   public static boolean valid(byte[] var0) {
      if (var0 != null && var0.length == 384) {
         for (byte var4 : var0) {
            if (var4 < 0 || var4 >= 32) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static byte[] blank() {
      byte[] var0 = new byte[384];
      Arrays.fill(var0, (byte)1);
      return var0;
   }

   public static String encode(byte[] var0) {
      return var0 != null && var0.length != 0 ? Base64.getEncoder().encodeToString(var0) : "";
   }

   public static byte[] decode(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            byte[] var1 = Base64.getDecoder().decode(var0);
            return valid(var1) ? var1 : new byte[0];
         } catch (IllegalArgumentException var2) {
            return new byte[0];
         }
      } else {
         return new byte[0];
      }
   }

   public static int color(byte var0) {
      return PALETTE[Math.max(0, Math.min(31, var0))];
   }
}
