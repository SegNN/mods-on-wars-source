package com.flpv.client.atmo;

import com.flpv.FLPV;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVShaders {
   public static final int OFF = 0;
   public static final int LOW = 1;
   public static final int MEDIUM = 2;
   public static final int HIGH = 3;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static FLPVShaders.File state;
   private static Boolean forcedEnabled;
   private static float forcedNightDim = -1.0F;
   private static float forcedIndoorFloor = -1.0F;
   private static float forcedLampLift = -1.0F;

   private FLPVShaders() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("shaders.json");
   }

   private static synchronized FLPVShaders.File state() {
      if (state == null) {
         FLPVShaders.File var0 = null;
         boolean var1 = false;

         try {
            Path var2 = file();
            if (Files.isRegularFile(var2)) {
               var0 = (FLPVShaders.File)GSON.fromJson(Files.readString(var2, StandardCharsets.UTF_8), FLPVShaders.File.class);
            }
         } catch (Exception var3) {
            FLPV.LOGGER.warn("The shader settings could not be read, the defaults are used: {}", var3.toString());
         }

         if (var0 == null) {
            var0 = new FLPVShaders.File();
            var0.version = 3;
            state = var0;
         } else {
            state = var0;
         }

         if (state.version < 2) {
            if (Math.abs(state.nightDim - 0.33F) < 5.0E-4F) {
               state.nightDim = 0.165F;
            }

            state.version = 2;
            var1 = true;
         }

         if (state.version < 3) {
            if (state.quality == 2) {
               state.quality = 1;
            }

            state.version = 3;
            var1 = true;
         }

         state.quality = Math.max(0, Math.min(3, state.quality));
         state.nightDim = Math.max(0.0F, Math.min(0.6F, state.nightDim));
         state.lampLift = Math.max(0.0F, Math.min(0.6F, state.lampLift));
         state.indoorFloor = Math.max(0.0F, Math.min(0.2F, state.indoorFloor));
         if (var1) {
            save();
         }
      }

      return state;
   }

   private static synchronized void save() {
      try {
         Path var0 = file();
         Files.createDirectories(var0.getParent());
         Files.writeString(var0, GSON.toJson(state()), StandardCharsets.UTF_8);
      } catch (Exception var1) {
         FLPV.LOGGER.warn("The shader settings could not be saved: {}", var1.toString());
      }
   }

   public static boolean enabled() {
      return forcedEnabled != null ? forcedEnabled : state().enabled;
   }

   public static float nightDim() {
      return forcedNightDim >= 0.0F ? forcedNightDim : state().nightDim;
   }

   public static void forceNightDimForTests(float var0) {
      forcedNightDim = var0;
   }

   public static float indoorFloor() {
      return forcedIndoorFloor >= 0.0F ? forcedIndoorFloor : state().indoorFloor;
   }

   public static void forceIndoorFloorForTests(float var0) {
      forcedIndoorFloor = var0;
   }

   public static float lampLift() {
      return forcedLampLift >= 0.0F ? forcedLampLift : state().lampLift;
   }

   public static void forceLampLiftForTests(float var0) {
      forcedLampLift = var0;
   }

   public static int quality() {
      return state().quality;
   }

   public static synchronized void setEnabled(boolean var0) {
      state().enabled = var0;
      save();
   }

   public static boolean photon() {
      return state().photon;
   }

   public static synchronized void toggle() {
      boolean var0 = !FLPVShaderPack.on();
      state().photon = var0;
      save();
      FLPVShaderPack.select(var0);
   }

   public static synchronized void setPhoton(boolean var0) {
      state().photon = var0;
      save();
      FLPVShaderPack.select(var0);
   }

   static synchronized int bundleVersion() {
      return state().bundleVersion;
   }

   static synchronized void setBundleVersion(int var0) {
      state().bundleVersion = var0;
      save();
   }

   public static boolean packMode() {
      return enabled() && FLPVShaderPack.running();
   }

   public static synchronized void cycleQuality() {
      state().quality = (state().quality + 1) % 4;
      save();
   }

   public static String qualityName() {
      return switch (quality()) {
         case 0 -> "ВЫКЛ";
         case 1 -> "НИЗКОЕ";
         default -> "СРЕДНЕЕ";
         case 3 -> "ВЫСОКОЕ";
      };
   }

   public static synchronized void reloadForTests() {
      state = null;
   }

   public static void forceForTests(Boolean var0) {
      forcedEnabled = var0;
   }

   private static final class File {
      boolean enabled = true;
      boolean photon = false;
      int quality = 1;
      float nightDim = 0.165F;
      float indoorFloor = 0.07F;
      int version;
      float lampLift = 0.2F;
      int bundleVersion;
   }
}
