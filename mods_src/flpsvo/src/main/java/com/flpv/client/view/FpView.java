package com.flpv.client.view;

import com.flpv.FLPV;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FpView {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static boolean loaded;
   private static boolean body = true;
   private static boolean lens = true;
   private static boolean smoothAim = true;
   private static boolean runSway = true;
   private static float distortion = 0.1F;
   private static float recoil = 1.4F;
   private static float recoilYaw = 1.2F;
   private static float kick = 1.0F;
   private static Boolean BODYCAM_WEAPONS;

   private FpView() {
   }

   private static void load() {
      loaded = true;
      Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("firstperson.json");

      try {
         if (Files.exists(var0)) {
            JsonObject var1 = (JsonObject)GSON.fromJson(Files.readString(var0, StandardCharsets.UTF_8), JsonObject.class);
            if (var1 != null) {
               if (var1.has("body")) {
                  body = var1.get("body").getAsBoolean();
               }

               if (var1.has("lens")) {
                  lens = var1.get("lens").getAsBoolean();
               }

               if (var1.has("smoothAim")) {
                  smoothAim = var1.get("smoothAim").getAsBoolean();
               }

               if (var1.has("runSway")) {
                  runSway = var1.get("runSway").getAsBoolean();
               }

               if (var1.has("distortion")) {
                  distortion = Math.max(0.0F, Math.min(0.4F, var1.get("distortion").getAsFloat()));
               }

               if (var1.has("recoil")) {
                  recoil = Math.max(0.0F, Math.min(3.0F, var1.get("recoil").getAsFloat()));
               }

               if (var1.has("recoilYaw")) {
                  recoilYaw = Math.max(0.0F, Math.min(3.0F, var1.get("recoilYaw").getAsFloat()));
               }

               if (var1.has("kick")) {
                  kick = Math.max(0.0F, Math.min(3.0F, var1.get("kick").getAsFloat()));
               }

               return;
            }
         }

         JsonObject var3 = new JsonObject();
         var3.addProperty("version", 1);
         var3.addProperty("body", body);
         var3.addProperty("lens", lens);
         var3.addProperty("distortion", distortion);
         var3.addProperty("smoothAim", smoothAim);
         var3.addProperty("runSway", runSway);
         var3.addProperty("recoil", recoil);
         var3.addProperty("recoilYaw", recoilYaw);
         var3.addProperty("kick", kick);
         Files.createDirectories(var0.getParent());
         Files.writeString(var0, GSON.toJson(var3), StandardCharsets.UTF_8);
      } catch (Exception var2) {
         FLPV.LOGGER.warn("[FLPV] firstperson.json not read, defaults used: {}", var2.toString());
      }
   }

   public static float recoil() {
      if (!loaded) {
         load();
      }

      return recoil * ru.front.field.client.GunFeel.current().pitch();
   }

   public static float recoilYaw() {
      if (!loaded) {
         load();
      }

      return recoilYaw * ru.front.field.client.GunFeel.current().yaw();
   }

   public static float kick() {
      if (!loaded) {
         load();
      }

      return kick * ru.front.field.client.GunFeel.current().kick();
   }

   public static boolean body() {
      if (!loaded) {
         load();
      }

      return body && !ModList.get().isLoaded("firstperson") && !ModList.get().isLoaded("firstpersonmod");
   }

   public static boolean lens() {
      if (!loaded) {
         load();
      }

      return false;
   }

   public static boolean smoothAim() {
      if (!loaded) {
         load();
      }

      if (BODYCAM_WEAPONS == null) {
         BODYCAM_WEAPONS = ModList.get().isLoaded("bodycam_weapon_dynamics");
      }

      return smoothAim && !BODYCAM_WEAPONS;
   }

   public static boolean runSway() {
      if (!loaded) {
         load();
      }

      return runSway;
   }

   public static float distortion() {
      return distortion;
   }
}
