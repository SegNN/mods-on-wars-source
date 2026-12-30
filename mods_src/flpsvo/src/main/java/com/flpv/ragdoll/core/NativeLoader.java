package com.flpv.ragdoll.core;

import com.flpv.FLPV;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class NativeLoader {
   private static final String LIB_BASE = "pjm_ragdoll_core";
   private static boolean loaded = false;
   private static boolean attempted = false;

   private NativeLoader() {
   }

   public static synchronized boolean isLoaded() {
      return loaded;
   }

   public static synchronized void load() {
      if (!attempted) {
         attempted = true;
         String var0 = platformDir();
         String var1 = libraryFileName();
         String var2 = System.getProperty("flpv.nativeDir");
         if (var2 != null) {
            Path var3 = Path.of(var2, var0, var1);
            if (Files.isRegularFile(var3)) {
               try {
                  System.load(var3.toAbsolutePath().toString());
                  loaded = true;
                  FLPV.LOGGER.info("PJM Ragdoll native loaded from override: {}", var3);
                  return;
               } catch (Throwable var10) {
                  FLPV.LOGGER.warn("Failed to load native from override: {}", var3, var10);
               }
            }
         }

         String var11 = "/natives/" + var0 + "/" + var1;

         try (InputStream var4 = openNativeResource(var11)) {
            if (var4 != null) {
               Path var5 = Files.createTempDirectory("flpv-native").resolve(var1);
               Files.copy(var4, var5, StandardCopyOption.REPLACE_EXISTING);
               var5.toFile().deleteOnExit();
               System.load(var5.toAbsolutePath().toString());
               loaded = true;
               FLPV.LOGGER.info("PJM Ragdoll native loaded: {}", var0);
            }
         } catch (Throwable var9) {
            FLPV.LOGGER.info("Native library not available ({}), using high-performance pure-Java XPBD physics engine.", var9.getMessage());
         }
      }
   }

   private static InputStream openNativeResource(String var0) {
      return NativeLoader.class.getResourceAsStream(var0);
   }

   private static String libraryFileName() {
      String var0 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (var0.contains("win")) {
         return "pjm_ragdoll_core.dll";
      } else {
         return !var0.contains("mac") && !var0.contains("darwin") ? "libpjm_ragdoll_core.so" : "libpjm_ragdoll_core.dylib";
      }
   }

   private static String platformDir() {
      String var0 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      String var1 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);

      String var2 = switch (var1) {
         case "amd64", "x86_64" -> "x86_64";
         case "aarch64", "arm64" -> "arm64";
         default -> var1;
      };
      if (var0.contains("win")) {
         return "windows-" + var2;
      } else if (var0.contains("mac") || var0.contains("darwin")) {
         return "macos-" + var2;
      } else {
         return var0.contains("linux") ? "linux-" + var2 : var0 + "-" + var2;
      }
   }
}
