package com.flpv.bulletholes;

import com.flpv.FLPV;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

public final class BulletHoleConfig {
   static final int VERSION = 1;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static BulletHoleConfig instance;
   public int version = 1;
   public boolean enabled = true;
   public int maxDecals = 300;
   public int lifetimeTicks = 3600;
   public int fadeoutTicks = 200;
   public float depthBump = 0.012F;
   public float positionJitter = 0.025F;
   public float baseScale = 0.3F;
   public float scaleDamageMultiplier = 0.008F;
   public int normalTintR = 210;
   public int normalTintG = 205;
   public int normalTintB = 200;
   public int tintRandomRange = 46;
   public boolean explosionDecals = true;
   public boolean shrapnelDecals = true;
   public float explosionScale = 2.0F;
   public float shrapnelMinSpacing = 0.3F;
   public int maxExplosionRays = 20;
   public float shrapnelRayLength = 11.0F;
   public int renderDistance = 64;

   private BulletHoleConfig() {
   }

   public static synchronized BulletHoleConfig get() {
      if (instance == null) {
         instance = load();
      }

      return instance;
   }

   private static BulletHoleConfig load() {
      Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("bulletholes.json");

      try {
         if (Files.exists(var0)) {
            BulletHoleConfig var1 = (BulletHoleConfig)GSON.fromJson(Files.readString(var0, StandardCharsets.UTF_8), BulletHoleConfig.class);
            if (var1 != null && var1.version >= 1) {
               var1.sanitize();
               return var1;
            }
         }

         BulletHoleConfig var3 = new BulletHoleConfig();
         Files.createDirectories(var0.getParent());
         Files.writeString(var0, GSON.toJson(var3), StandardCharsets.UTF_8);
         return var3;
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("bulletholes.json could not be read, defaults are used", var2);
         return new BulletHoleConfig();
      }
   }

   private void sanitize() {
      this.maxDecals = Math.max(1, Math.min(2000, this.maxDecals));
      this.lifetimeTicks = Math.max(20, this.lifetimeTicks);
      this.fadeoutTicks = Math.max(1, Math.min(this.fadeoutTicks, this.lifetimeTicks));
      this.tintRandomRange = Math.max(1, this.tintRandomRange);
      this.maxExplosionRays = Math.max(1, this.maxExplosionRays);
      this.renderDistance = Math.max(8, Math.min(256, this.renderDistance));
   }
}
