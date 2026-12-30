package com.flpv.gunsmith;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import java.nio.file.Path;

public final class FLPVGunsmithConfig {
   public static final int VERSION = 2;
   private static FLPVGunsmithConfig.Data data;

   private FLPVGunsmithConfig() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("gunsmith.json");
   }

   public static synchronized FLPVGunsmithConfig.Data get() {
      if (data == null) {
         load();
      }

      return data;
   }

   public static synchronized void reload() {
      data = null;
      load();
   }

   public static synchronized void setForTests(FLPVGunsmithConfig.Data var0) {
      data = var0;
   }

   static void migrate(FLPVGunsmithConfig.Data var0) {
      FLPVGunsmithConfig.Data var1 = new FLPVGunsmithConfig.Data();
      if (var0.cooldownMs <= 0L) {
         var0.cooldownMs = var1.cooldownMs;
      }

      if (var0.maxNpcDistance <= 0.0) {
         var0.maxNpcDistance = var1.maxNpcDistance;
      }

      if (var0.checkTicks <= 0) {
         var0.checkTicks = var1.checkTicks;
      }

      if (var0.maxAttachments <= 0) {
         var0.maxAttachments = var1.maxAttachments;
      }

      if (var0.dummyAmmo <= 0) {
         var0.dummyAmmo = var1.dummyAmmo;
      }

      if (var0.cooldownMs == 1500L) {
         var0.cooldownMs = var1.cooldownMs;
      }
   }

   static void clamp(FLPVGunsmithConfig.Data var0) {
      var0.cooldownMs = Math.max(250L, Math.min(60000L, var0.cooldownMs));
      var0.maxNpcDistance = Math.max(2.0, Math.min(12.0, var0.maxNpcDistance));
      var0.checkTicks = Math.max(2, Math.min(20, var0.checkTicks));
      var0.maxAttachments = Math.max(0, Math.min(6, var0.maxAttachments));
      var0.dummyAmmo = Math.max(100, Math.min(100000, var0.dummyAmmo));
   }

   private static void load() {
      FLPVGunsmithConfig.Data var0 = null;

      try {
         var0 = FLPVJson.read(file(), FLPVGunsmithConfig.Data.class);
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("gunsmith.json could not be read, the defaults are used: {}", var2.toString());
      }

      boolean var1 = var0 == null || var0.version < 2;
      if (var0 == null) {
         var0 = new FLPVGunsmithConfig.Data();
      } else if (var0.version < 2) {
         migrate(var0);
      }

      clamp(var0);
      var0.version = 2;
      data = var0;
      if (var1) {
         FLPVJson.write(file(), var0, true);
      }
   }

   public static final class Data {
      public int version = 2;
      public long cooldownMs = 300L;
      public double maxNpcDistance = 6.0;
      public int checkTicks = 5;
      public boolean opsLimited = true;
      public int maxAttachments = 6;
      public int dummyAmmo = 9999;
   }
}
