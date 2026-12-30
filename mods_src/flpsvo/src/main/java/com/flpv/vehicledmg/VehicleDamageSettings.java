package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.vehicledmg.model.VehicleDamageConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLEnvironment;

public final class VehicleDamageSettings {
   private static VehicleDamageConfig config;
   private static Boolean forced;

   private VehicleDamageSettings() {
   }

   public static Path path() {
      return FLPVJson.dir().resolve("vehicle_damage.json");
   }

   public static synchronized VehicleDamageConfig get() {
      if (config == null) {
         load();
      }

      return config;
   }

   public static boolean enabled() {
      return forced != null ? forced : get().enabled;
   }

   public static synchronized void load() {
      VehicleDamageConfig var0 = null;
      if (FMLEnvironment.dist.isClient()) {
         var0 = new VehicleDamageConfig();
         var0.normalize();
         config = var0;
         VehicleProfiles.clearCaches();
      } else {
         try {
            Path var1 = path();
            var0 = FLPVJson.read(var1, VehicleDamageConfig.class);
            if (var0 == null) {
               var0 = new VehicleDamageConfig();
               var0.normalize();
               FLPVJson.write(var1, var0, true);
               FLPV.LOGGER.info("[VehicleDamage] wrote the default config {}", var1);
            } else {
               var0.normalize();
            }
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("[VehicleDamage] cannot read the config, using the defaults", var2);
            var0 = new VehicleDamageConfig();
            var0.normalize();
         }

         config = var0;
         VehicleProfiles.clearCaches();
      }
   }

   public static synchronized void save() {
      if (config != null) {
         FLPVJson.write(path(), config, true);
      }
   }

   public static synchronized void setForTests(VehicleDamageConfig var0) {
      var0.normalize();
      config = var0;
      VehicleProfiles.clearCaches();
   }

   public static synchronized void forceEnabled(Boolean var0) {
      forced = var0;
   }

   public static boolean exists() {
      return Files.exists(path());
   }
}
