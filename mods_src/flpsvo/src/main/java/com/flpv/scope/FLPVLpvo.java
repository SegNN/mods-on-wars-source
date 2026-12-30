package com.flpv.scope;

import com.flpv.FLPV;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVLpvo {
   static final int VERSION = 1;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static volatile Map<String, FLPVLpvo.Setting> local;
   private static volatile Map<String, FLPVLpvo.Setting> remote;
   private static volatile boolean wheel = true;

   private FLPVLpvo() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("lpvo.json");
   }

   private static Map<String, FLPVLpvo.Setting> defaults() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("tacz:scope_lpvo_1_6", new FLPVLpvo.Setting(1.0F, 6.0F, 3.0F));
      return var0;
   }

   public static synchronized void reload() {
      Map var0 = defaults();
      Path var1 = file();

      try {
         if (Files.exists(var1)) {
            JsonObject var2 = (JsonObject)GSON.fromJson(Files.readString(var1, StandardCharsets.UTF_8), JsonObject.class);
            if (var2 != null && var2.has("version") && var2.get("version").getAsInt() >= 1) {
               wheel = !var2.has("wheel") || var2.get("wheel").getAsBoolean();
               var0.clear();
               if (var2.has("scopes") && var2.get("scopes").isJsonObject()) {
                  for (Entry var4 : var2.getAsJsonObject("scopes").entrySet()) {
                     if (((JsonElement)var4.getValue()).isJsonObject()) {
                        JsonObject var5 = ((JsonElement)var4.getValue()).getAsJsonObject();
                        var0.put((String)var4.getKey(), new FLPVLpvo.Setting(num(var5, "min", 1.0F), num(var5, "max", 6.0F), num(var5, "clicks", 3.0F)));
                     }
                  }
               }

               local = Collections.unmodifiableMap(var0);
               return;
            }
         }

         local = Collections.unmodifiableMap(var0);
         save();
      } catch (Throwable var6) {
         FLPV.LOGGER.warn("lpvo.json could not be read, defaults are used", var6);
         local = Collections.unmodifiableMap(var0);
      }
   }

   private static float num(JsonObject var0, String var1, float var2) {
      return var0.has(var1) ? var0.get(var1).getAsFloat() : var2;
   }

   public static synchronized void save() {
      try {
         JsonObject var0 = new JsonObject();
         var0.addProperty("version", 1);
         var0.addProperty("wheel", wheel);
         JsonObject var1 = new JsonObject();

         for (Entry var3 : snapshot().entrySet()) {
            JsonObject var4 = new JsonObject();
            var4.addProperty("min", ((FLPVLpvo.Setting)var3.getValue()).min());
            var4.addProperty("max", ((FLPVLpvo.Setting)var3.getValue()).max());
            var4.addProperty("clicks", ((FLPVLpvo.Setting)var3.getValue()).clicks());
            var1.add((String)var3.getKey(), var4);
         }

         var0.add("scopes", var1);
         Path var6 = file();
         Files.createDirectories(var6.getParent());
         Files.writeString(var6, GSON.toJson(var0), StandardCharsets.UTF_8);
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("lpvo.json could not be written", var5);
      }
   }

   public static Map<String, FLPVLpvo.Setting> snapshot() {
      Map var0 = local;
      if (var0 == null) {
         reload();
         var0 = local;
      }

      return var0;
   }

   public static synchronized void put(String var0, FLPVLpvo.Setting var1) {
      LinkedHashMap var2 = new LinkedHashMap<>(snapshot());
      var2.put(var0, var1);
      local = Collections.unmodifiableMap(var2);
      save();
   }

   public static synchronized boolean remove(String var0) {
      LinkedHashMap var1 = new LinkedHashMap<>(snapshot());
      boolean var2 = var1.remove(var0) != null;
      local = Collections.unmodifiableMap(var1);
      if (var2) {
         save();
      }

      return var2;
   }

   public static void setRemote(Map<String, FLPVLpvo.Setting> var0) {
      remote = var0 == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(var0));
   }

   public static FLPVLpvo.Setting get(String var0) {
      Map var1 = remote;
      return (FLPVLpvo.Setting)(var1 != null ? var1 : snapshot()).get(var0);
   }

   public static boolean wheelEnabled() {
      snapshot();
      return wheel;
   }

   public record Setting(float min, float max, float clicks) {
      public Setting(float min, float max, float clicks) {
         min = Math.max(0.5F, Math.min(min, 50.0F));
         max = Math.max(min, Math.min(max, 50.0F));
         clicks = Math.max(1.0F, Math.min(clicks, 20.0F));
         this.min = min;
         this.max = max;
         this.clicks = clicks;
      }
   }
}
