package com.fpsvo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

public final class SvoConfig {
   public static final int VERSION = 6;
   public static volatile SvoConfig.Data C = new SvoConfig.Data();

   private SvoConfig() {
   }

   private static int hex(String var0, int var1) {
      try {
         return Integer.parseInt(var0.replace("#", "").trim(), 16) & 16777215;
      } catch (Throwable var3) {
         return var1;
      }
   }

   public static void load() {
      Path var0 = FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("winter.json");
      Gson var1 = new GsonBuilder().setPrettyPrinting().create();

      try {
         SvoConfig.Data var2 = null;
         if (Files.exists(var0)) {
            var2 = (SvoConfig.Data)var1.fromJson(Files.readString(var0, StandardCharsets.UTF_8), SvoConfig.Data.class);
         }

         if (var2 == null || var2.version < 6) {
            if (var2 == null) {
               var2 = new SvoConfig.Data();
            }

            if (var2.version < 2 && Math.abs(var2.grassTint - 0.55F) < 0.001F) {
               var2.grassTint = 1.0F;
            }

            if (var2.version < 4) {
               var2.freezeWater = true;
               if (Math.abs(var2.voxyClearFog - 1100.0F) < 0.5F) {
                  var2.voxyClearFog = 850.0F;
               }
            }

            if (var2.version < 5 && (Math.abs(var2.voxyClearFog - 850.0F) < 0.5F || Math.abs(var2.voxyClearFog - 1100.0F) < 0.5F)) {
               var2.voxyClearFog = 650.0F;
            }

            if (var2.version < 6 && var2.maxChangesPerTick == 200) {
               var2.maxChangesPerTick = 40;
            }

            var2.version = 6;
            Files.createDirectories(var0.getParent());
            Files.writeString(var0, var1.toJson(var2), StandardCharsets.UTF_8);
         }

         var2.temperature = Math.min(0.1F, var2.temperature);
         var2.maxLayers = Math.max(1, Math.min(8, var2.maxLayers));
         var2.radiusChunks = Math.max(1, Math.min(12, var2.radiusChunks));
         var2.maxFrost = Math.max(0.0F, Math.min(1.0F, var2.maxFrost));
         if (var2.maxMinutes < var2.minMinutes) {
            var2.maxMinutes = var2.minMinutes;
         }

         var2.stormMinMinutes = Math.max(1, var2.stormMinMinutes);
         if (var2.stormMaxMinutes < var2.stormMinMinutes) {
            var2.stormMaxMinutes = var2.stormMinMinutes;
         }

         var2.grassOverlayRgb = hex(var2.grassOverlay, 7307663);
         var2.foliageOverlayRgb = hex(var2.foliageOverlay, 6259871);
         var2.waterRgb = hex(var2.waterColor, 3034216);
         C = var2;
      } catch (Throwable var3) {
         FPSVO.LOGGER.warn("fpsvo: config/fpsvo/winter.json could not be read, defaults are used: {}", var3.toString());
      }
   }

   public static final class Data {
      public int version = 6;
      public boolean winter = true;
      public float temperature = -0.5F;
      public boolean freezeWater = true;
      public float grassTint = 1.0F;
      public String grassOverlay = "6F818F";
      public String foliageOverlay = "5F849F";
      public float colorSaturation = 0.62F;
      public float colorDarkness = 0.86F;
      public String waterColor = "2E4C68";
      public float waterMix = 0.55F;
      public float clearHaze = 1.0F;
      public float voxyClearFog = 650.0F;
      public transient int grassOverlayRgb;
      public transient int foliageOverlayRgb;
      public transient int waterRgb;
      public boolean autoWeather = true;
      public int minMinutes = 6;
      public int maxMinutes = 18;
      public float weightClear = 25.0F;
      public float weightFlurry = 30.0F;
      public float weightSnow = 30.0F;
      public float weightBlizzard = 15.0F;
      public float stormChance = 15.0F;
      public int stormMinMinutes = 4;
      public int stormMaxMinutes = 10;
      public boolean stormAnnounce = true;
      public boolean accumulate = true;
      public boolean buryPlants = true;
      public int radiusChunks = 6;
      public float columnsPerTick = 10.0F;
      public int maxChangesPerTick = 40;
      public int maxLayers = 6;
      public boolean cold = true;
      public float maxFrost = 0.25F;
      public boolean freezeDamage = false;
      public float flakes = 1.0F;
      public boolean breath = true;
      public boolean windSound = true;
   }
}
