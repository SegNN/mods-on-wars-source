package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.client.view.ArmaGunHands;
import com.flpv.client.view.FpGunMotion;
import com.flpv.client.view.FpView;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVViewModelOffset {
   static final int VERSION = 1;
   static final float DEFAULT_X = -0.015F;
   static final float DEFAULT_Y = -0.025F;
   static final float DEFAULT_Z = 0.045F;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static boolean loaded;
   private static boolean enabled = true;
   private static float x = -0.015F;
   private static float y = -0.025F;
   private static float z = 0.045F;

   private FLPVViewModelOffset() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("viewmodel.json");
   }

   private static void load() {
      loaded = true;
      Path var0 = file();

      try {
         if (Files.exists(var0)) {
            JsonObject var1 = (JsonObject)GSON.fromJson(Files.readString(var0, StandardCharsets.UTF_8), JsonObject.class);
            if (var1 != null && var1.has("version") && var1.get("version").getAsInt() >= 1) {
               enabled = !var1.has("enabled") || var1.get("enabled").getAsBoolean();
               x = var1.has("x") ? var1.get("x").getAsFloat() : -0.015F;
               y = var1.has("y") ? var1.get("y").getAsFloat() : -0.025F;
               z = var1.has("z") ? var1.get("z").getAsFloat() : 0.045F;
               return;
            }
         }

         JsonObject var3 = new JsonObject();
         var3.addProperty("version", 1);
         var3.addProperty("enabled", true);
         var3.addProperty("x", -0.015F);
         var3.addProperty("y", -0.025F);
         var3.addProperty("z", 0.045F);
         Files.createDirectories(var0.getParent());
         Files.writeString(var0, GSON.toJson(var3), StandardCharsets.UTF_8);
      } catch (Exception var2) {
         FLPV.LOGGER.warn("[FLPV] viewmodel.json not read, defaults used: {}", var2.toString());
      }
   }

   public static void apply(LocalPlayer var0, PoseStack var1, float var2) {
      if (!loaded) {
         load();
      }

      float var3 = FpView.smoothAim() ? FpGunMotion.aimNow() : IClientPlayerGunOperator.fromLocalPlayer(var0).getClientAimingProgress(var2);
      FpGunMotion.sway(var0, var1, var2, var3);
      ArmaGunHands.apply(var0, var1, var2, var3);
      if (enabled) {
         float var4 = 1.0F - var3 * var3 * (3.0F - 2.0F * var3);
         if (!(var4 <= 0.001F)) {
            var1.translate(-x * var4, -y * var4, z * var4);
         }
      }
   }
}
