package com.flpv.client.atmo;

import com.flpv.FLPV;
import com.flpv.client.PerfModsOptions;
import com.flpv.client.setup.GraphicsSetup;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVShaderPack {
   public static final String PACK = "FP-Photon.zip";
   private static final String RESOURCE = "/flpv_shaderpack/photon.zip";
   private static final String OPTIONS_RESOURCE = "/flpv_shaderpack/photon_options.txt";
   static final int BUNDLE_VERSION = 11;
   private static String lastError = "";
   private static boolean packLooked;
   private static Method currentPack;
   private static boolean shadowLooked;
   private static Method shadowPass;
   public static boolean shadowLess = !"false".equals(System.getProperty("flpv.shadowLess"));
   private static boolean irisLooked;
   private static Object irisInstance;
   private static Method irisInUse;

   private FLPVShaderPack() {
   }

   public static boolean oculusLoaded() {
      try {
         return ModList.get() != null && ModList.get().isLoaded("oculus");
      } catch (Throwable var1) {
         return false;
      }
   }

   private static boolean skippedByTests() {
      return Boolean.getBoolean("flpv.smoke") && !Boolean.getBoolean("flpv.smoke.pack");
   }

   private static Class<?> iris() throws ClassNotFoundException {
      return Class.forName("net.irisshaders.iris.Iris");
   }

   private static Object call(Class<?> var0, Object var1, String var2, Class<?>[] var3, Object... var4) throws Exception {
      try {
         Method var5 = var0.getMethod(var2, var3);
         return var5.invoke(var1, var4);
      } catch (InvocationTargetException var8) {
         throw (Exception)(var8.getCause() instanceof Exception var6 ? var6 : var8);
      }
   }

   private static Path packsDirectory() {
      try {
         if (call(iris(), null, "getShaderpacksDirectory", new Class[0]) instanceof Path var1) {
            return var1;
         }
      } catch (Throwable var2) {
      }

      return FMLPaths.GAMEDIR.get().resolve("shaderpacks");
   }

   static boolean install() {
      try {
         Path var0 = packsDirectory();
         Files.createDirectories(var0);
         Path var1 = var0.resolve("FP-Photon.zip");
         Path var2 = var0.resolve("FP-Photon.zip.txt");
         boolean var3 = FLPVShaders.bundleVersion() != 11;
         if (var3 || !Files.isRegularFile(var1)) {
            try {
               label122: {
                  boolean var14;
                  try (InputStream var4 = FLPVShaderPack.class.getResourceAsStream("/flpv_shaderpack/photon.zip")) {
                     if (var4 != null) {
                        Path var5 = var0.resolve("FP-Photon.zip.tmp");
                        Files.copy(var4, var5, StandardCopyOption.REPLACE_EXISTING);
                        Files.move(var5, var1, StandardCopyOption.REPLACE_EXISTING);
                        break label122;
                     }

                     lastError = "the pack is not in the jar";
                     var14 = false;
                  }

                  return var14;
               }
            } catch (IOException var11) {
               if (!Files.isRegularFile(var1)) {
                  throw var11;
               }

               FLPV.LOGGER.info("The shader pack of the mod is in use, the old copy stays for now: {}", var11.toString());
               return true;
            }
         }

         if (var3 || !Files.isRegularFile(var2)) {
            try (InputStream var13 = FLPVShaderPack.class.getResourceAsStream("/flpv_shaderpack/photon_options.txt")) {
               if (var13 != null) {
                  Files.copy(var13, var2, StandardCopyOption.REPLACE_EXISTING);
               }
            }

            GraphicsSetup.overlay(var2);
         }

         if (var3) {
            FLPVShaders.setBundleVersion(11);
         }

         // The pack is loaded before the first world has an active shadow pipeline.
         if (GraphicsSetup.migrateEntityShadows(var2) && on()) reread();
         System.setProperty("flpv.photon.version", Integer.toString(11));
         return Files.isRegularFile(var1);
      } catch (Throwable var12) {
         lastError = var12.toString();
         FLPV.LOGGER.warn("The shader pack of the mod could not be put into the shaderpacks folder: {}", var12.toString());
         return false;
      }
   }

   public static void startup() {
      if (!skippedByTests() && oculusLoaded()) {
         try {
            if (FLPVShaders.bundleVersion() != 11 && Files.isRegularFile(packsDirectory().resolve("FP-Photon.zip"))) {
               install();
            }

            if (FLPVShaders.photon()) {
               if (install() && (!ours() || !configEnabled() || !loaded())) {
                  select(true);
               }
            } else if (ours()) {
               select(false);
            }
         } catch (Throwable var1) {
            lastError = var1.toString();
            FLPV.LOGGER.warn("The shader pack of the mod could not be switched on: {}", var1.toString());
         }
      }
   }

   private static boolean configEnabled() {
      try {
         Object var0 = call(iris(), null, "getIrisConfig", new Class[0]);
         return (Boolean)call(var0.getClass(), var0, "areShadersEnabled", new Class[0]);
      } catch (Throwable var1) {
         return false;
      }
   }

   public static boolean loaded() {
      try {
         if (!packLooked) {
            packLooked = true;
            currentPack = iris().getMethod("getCurrentPack");
         }

         return currentPack != null && ((Optional)currentPack.invoke(null)).isPresent();
      } catch (Throwable var1) {
         return false;
      }
   }

   public static boolean on() {
      return loaded() && ours() && configEnabled();
   }

   private static boolean ours() {
      try {
         Object var0 = call(iris(), null, "getIrisConfig", new Class[0]);
         Optional var1 = (Optional)call(var0.getClass(), var0, "getShaderPackName", new Class[0]);
         return var1.isPresent() && "FP-Photon.zip".equals(var1.get());
      } catch (Throwable var2) {
         return false;
      }
   }

   public static boolean select(boolean var0) {
      if (oculusLoaded() && !skippedByTests()) {
         try {
            Class var1 = iris();
            Object var2 = call(var1, null, "getIrisConfig", new Class[0]);
            Class var3 = var2.getClass();
            boolean var4 = (Boolean)call(var3, var2, "areShadersEnabled", new Class[0]);
            boolean var5 = ours();
            boolean var6 = running();
            if (var0) {
               if (var5 && var4 && loaded()) {
                  return true;
               }

               if (!install()) {
                  return false;
               }

               call(var3, var2, "setShaderPackName", new Class[]{String.class}, "FP-Photon.zip");
               call(var3, var2, "setShadersEnabled", new Class[]{boolean.class}, true);
            } else {
               if (!var4 && !var6) {
                  return true;
               }

               if (!var5) {
                  return true;
               }

               call(var3, var2, "setShadersEnabled", new Class[]{boolean.class}, false);
            }

            call(var3, var2, "save", new Class[0]);
            call(var1, null, "reload", new Class[0]);
            PerfModsOptions.afterShaderReload();
            lastError = "";
            return true;
         } catch (Throwable var7) {
            lastError = var7.toString();
            FLPV.LOGGER.warn("Oculus did not take the shader pack of the mod: {}", var7.toString());
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean running() {
      try {
         if (!irisLooked) {
            irisLooked = true;
            Class var0 = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            irisInstance = var0.getMethod("getInstance").invoke(null);
            irisInUse = var0.getMethod("isShaderPackInUse");
         }

         return irisInUse != null && (Boolean)irisInUse.invoke(irisInstance);
      } catch (Throwable var1) {
         return false;
      }
   }

   public static boolean shadows() {
      if (!running()) {
         return false;
      } else {
         try {
            if (!shadowLooked) {
               shadowLooked = true;
               shadowPass = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("isRenderingShadowPass");
            }

            return shadowPass != null && (Boolean)shadowPass.invoke(irisInstance);
         } catch (Throwable var1) {
            shadowPass = null;
            return false;
         }
      }
   }

   public static boolean thinShadows() {
      return shadowLess && shadows();
   }

   public static Path optionsFile() {
      return packsDirectory().resolve("FP-Photon.zip.txt");
   }

   public static void reload() {
      if (ourPackRunning()) {
         reread();
      }
   }

   public static void reread() {
      if (loaded()) {
         try {
            call(iris(), null, "reload", new Class[0]);
            PerfModsOptions.afterShaderReload();
         } catch (Throwable var1) {
            lastError = var1.toString();
            FLPV.LOGGER.warn("Oculus did not reload the shader pack: {}", var1.toString());
         }
      }
   }

   public static boolean ourPackRunning() {
      return running() && ours();
   }

   public static boolean available() {
      return oculusLoaded() && !skippedByTests();
   }

   public static String info() {
      return "oculus=" + oculusLoaded() + " ours=" + ours() + " running=" + running() + (lastError.isEmpty() ? "" : " error=" + lastError);
   }
}
