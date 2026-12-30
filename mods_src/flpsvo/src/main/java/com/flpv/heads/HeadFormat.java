package com.flpv.heads;

import java.security.MessageDigest;
import java.util.regex.Pattern;

public final class HeadFormat {
   public static final int WIDTH = 64;
   public static final int HEIGHT = 16;
   public static final int BYTES = 4096;
   public static final Pattern NICK = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
   private static final int[][] FACES = new int[][]{{8, 0}, {16, 0}, {0, 8}, {8, 8}, {16, 8}, {24, 8}};
   private static final boolean[] MASK = new boolean[1024];

   private HeadFormat() {
   }

   public static boolean validNick(String var0) {
      return var0 != null && NICK.matcher(var0).matches();
   }

   public static boolean inFace(int var0, int var1) {
      return var0 >= 0 && var0 < 64 && var1 >= 0 && var1 < 16 && MASK[var1 * 64 + var0];
   }

   public static String sha1(byte[] var0) {
      try {
         byte[] var1 = MessageDigest.getInstance("SHA-1").digest(var0);
         StringBuilder var2 = new StringBuilder(40);

         for (byte var6 : var1) {
            var2.append(Character.forDigit(var6 >> 4 & 15, 16)).append(Character.forDigit(var6 & 15, 16));
         }

         return var2.toString();
      } catch (Exception var7) {
         throw new IllegalStateException(var7);
      }
   }

   public static boolean validHash(String var0) {
      if (var0 != null && var0.length() == 40) {
         for (int var1 = 0; var1 < 40; var1++) {
            char var2 = var0.charAt(var1);
            if ((var2 < '0' || var2 > '9') && (var2 < 'a' || var2 > 'f')) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static byte[] hashToBytes(String var0) {
      byte[] var1 = new byte[20];

      for (int var2 = 0; var2 < 20; var2++) {
         var1[var2] = (byte)(Character.digit(var0.charAt(var2 * 2), 16) << 4 | Character.digit(var0.charAt(var2 * 2 + 1), 16));
      }

      return var1;
   }

   public static String hashFromBytes(byte[] var0) {
      StringBuilder var1 = new StringBuilder(40);

      for (byte var5 : var0) {
         var1.append(Character.forDigit(var5 >> 4 & 15, 16)).append(Character.forDigit(var5 & 15, 16));
      }

      return var1.toString();
   }

   public static HeadFormat.Checked check(byte[] var0, String var1) {
      if (var0 != null && var0.length == 4096) {
         if (var1 != null && !var1.equals(sha1(var0))) {
            return new HeadFormat.Checked(null, "sha1 does not match the hash");
         } else {
            byte[] var2 = (byte[])var0.clone();

            for (int var3 = 0; var3 < 16; var3++) {
               for (int var4 = 0; var4 < 64; var4++) {
                  int var5 = (var3 * 64 + var4) * 4;
                  if (!MASK[var3 * 64 + var4]) {
                     var2[var5] = var2[var5 + 1] = var2[var5 + 2] = var2[var5 + 3] = 0;
                  } else if (var4 < 32) {
                     if ((var2[var5 + 3] & 255) != 255) {
                        return new HeadFormat.Checked(null, "the skin layer is not opaque at " + var4 + "," + var3);
                     }
                  } else if ((var2[var5 + 3] & 255) == 0) {
                     var2[var5] = var2[var5 + 1] = var2[var5 + 2] = 0;
                  }
               }
            }

            return new HeadFormat.Checked(var2, null);
         }
      } else {
         return new HeadFormat.Checked(null, "length " + (var0 == null ? "null" : var0.length) + " is not 4096");
      }
   }

   public static boolean clientOk(byte[] var0) {
      if (var0 != null && var0.length == 4096) {
         for (int var1 = 0; var1 < 16; var1++) {
            for (int var2 = 0; var2 < 32; var2++) {
               if (MASK[var1 * 64 + var2] && (var0[(var1 * 64 + var2) * 4 + 3] & 255) != 255) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static {
      for (int var0 = 0; var0 < 2; var0++) {
         for (int[] var4 : FACES) {
            for (int var5 = 0; var5 < 8; var5++) {
               for (int var6 = 0; var6 < 8; var6++) {
                  MASK[(var4[1] + var5) * 64 + var0 * 32 + var4[0] + var6] = true;
               }
            }
         }
      }
   }

   public record Checked(byte[] pixels, String error) {
      public boolean ok() {
         return this.error == null;
      }
   }
}
