package com.flpv.client.screenshot;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;

public class NativeScreenshot {
   public static final String EXPECTED_DLL_HASH = "44f224e9ba6bea4de6aff11f0239f4ea99471286cc95b7cfe155408d04978d78";
   private static boolean loaded = false;

   public static boolean isLoaded() {
      return loaded;
   }

   public static native byte[] captureScreen(long var0, String var2);

   public static String getJarHash() {
      try {
         File var0 = new File(NativeScreenshot.class.getProtectionDomain().getCodeSource().getLocation().toURI());
         return var0.isFile() ? getFileSHA256(var0) : getStringSHA256("DEV_ENVIRONMENT_JAR_HASH");
      } catch (Exception var1) {
         var1.printStackTrace();
         return getStringSHA256("ERROR_CALCULATING_JAR_HASH");
      }
   }

   private static String getStringSHA256(String var0) {
      try {
         MessageDigest var1 = MessageDigest.getInstance("SHA-256");
         byte[] var2 = var1.digest(var0.getBytes(StandardCharsets.UTF_8));
         StringBuilder var3 = new StringBuilder();

         for (byte var7 : var2) {
            String var8 = Integer.toHexString(255 & var7);
            if (var8.length() == 1) {
               var3.append('0');
            }

            var3.append(var8);
         }

         return var3.toString();
      } catch (Exception var9) {
         return "0000000000000000000000000000000000000000000000000000000000000000";
      }
   }

   private static String getFileSHA256(File var0) throws Exception {
      MessageDigest var1 = MessageDigest.getInstance("SHA-256");
      byte[] var2 = new byte[8192];

      int var3;
      try (InputStream var4 = Files.newInputStream(var0.toPath())) {
         while ((var3 = var4.read(var2)) != -1) {
            var1.update(var2, 0, var3);
         }
      }

      byte[] var13 = var1.digest();
      StringBuilder var5 = new StringBuilder();

      for (byte var9 : var13) {
         String var10 = Integer.toHexString(255 & var9);
         if (var10.length() == 1) {
            var5.append('0');
         }

         var5.append(var10);
      }

      return var5.toString();
   }

   static {
      try {
         File var0 = File.createTempFile("screenshot", ".dll");
         var0.deleteOnExit();

         try (InputStream var1 = NativeScreenshot.class.getResourceAsStream("/assets/flpv/natives/screenshot.dll")) {
            if (var1 == null) {
               throw new RuntimeException("screenshot.dll not found in resources");
            }

            Files.copy(var1, var0.toPath(), StandardCopyOption.REPLACE_EXISTING);
         }

         String var7 = getFileSHA256(var0);
         if (!var7.equalsIgnoreCase("44f224e9ba6bea4de6aff11f0239f4ea99471286cc95b7cfe155408d04978d78")) {
            throw new SecurityException(
               "screenshot.dll integrity check failed! Expected: 44f224e9ba6bea4de6aff11f0239f4ea99471286cc95b7cfe155408d04978d78, Got: " + var7
            );
         }

         System.load(var0.getAbsolutePath());
         loaded = true;
      } catch (Throwable var6) {
         System.err.println("[ScreenshotMod] Failed to load screenshot.dll native library:");
         var6.printStackTrace();
      }
   }
}
