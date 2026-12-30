package com.flpv.client.kpk;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class MapMarkers {
   static final long LIFETIME_MS = 180000L;
   private static final long FADE_MS = 5000L;
   private static final int LIMIT = 64;
   private static List<MapMarkers.Marker> markers;

   private MapMarkers() {
   }

   static List<MapMarkers.Marker> all() {
      if (markers == null) {
         markers = read();
      }

      long var0 = System.currentTimeMillis();
      if (markers.removeIf(var2 -> var0 - var2.createdAt() >= var2.lifeMs())) {
         write();
      }

      return markers;
   }

   static boolean add(MapMarkers.Type var0, double var1, double var3) {
      return add(var0, var1, var3, "");
   }

   static boolean add(MapMarkers.Type var0, double var1, double var3, String var5) {
      return add(var0, var1, var3, var5, 180000L);
   }

   static boolean add(MapMarkers.Type var0, double var1, double var3, String var5, long var6) {
      if (all().size() >= 64) {
         return false;
      } else {
         all().add(new MapMarkers.Marker(var0, var1, var3, System.currentTimeMillis(), var5 == null ? "" : var5, Math.max(10000L, var6)));
         write();
         return true;
      }
   }

   static void reset() throws IOException {
      markers = null;
      Files.deleteIfExists(file());
   }

   static void remove(MapMarkers.Marker var0) {
      if (all().remove(var0)) {
         write();
      }
   }

   private static Path file() {
      return MapStore.directory().resolve("markers.json");
   }

   private static List<MapMarkers.Marker> read() {
      ArrayList var0 = new ArrayList();
      if (!Files.isRegularFile(file())) {
         return var0;
      } else {
         try (BufferedReader var1 = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
            for (JsonElement var3 : JsonParser.parseReader(var1).getAsJsonArray()) {
               JsonObject var4 = var3.getAsJsonObject();
               String var5 = var4.get("type").getAsString();
               MapMarkers.Type var6 = var5.equalsIgnoreCase("danger")
                  ? MapMarkers.Type.DANGER
                  : (var5.equalsIgnoreCase("vehicle") ? MapMarkers.Type.VEHICLE : MapMarkers.Type.POINT);
               long var7 = var4.has("t") ? var4.get("t").getAsLong() : System.currentTimeMillis();
               var0.add(
                  new MapMarkers.Marker(
                     var6,
                     var4.get("x").getAsDouble(),
                     var4.get("z").getAsDouble(),
                     var7,
                     var4.has("l") ? var4.get("l").getAsString() : "",
                     var4.has("life") ? var4.get("life").getAsLong() : 180000L
                  )
               );
            }
         } catch (RuntimeException | IOException var11) {
            LogUtils.getLogger().warn("KPK ignores unreadable {}", file(), var11);
         }

         return var0;
      }
   }

   private static void write() {
      JsonArray var0 = new JsonArray();

      for (MapMarkers.Marker var2 : markers) {
         JsonObject var3 = new JsonObject();
         var3.addProperty("type", var2.type().name().toLowerCase());
         var3.addProperty("x", Math.round(var2.x()));
         var3.addProperty("z", Math.round(var2.z()));
         var3.addProperty("t", var2.createdAt());
         if (!var2.label().isEmpty()) {
            var3.addProperty("l", var2.label());
         }

         if (var2.lifeMs() != 180000L) {
            var3.addProperty("life", var2.lifeMs());
         }

         var0.add(var3);
      }

      try {
         Files.createDirectories(file().getParent());

         try (BufferedWriter var7 = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            var7.write(var0.toString());
         }
      } catch (IOException var6) {
         LogUtils.getLogger().warn("KPK cannot save {}", file(), var6);
      }
   }

   record Marker(MapMarkers.Type type, double x, double z, long createdAt, String label, long lifeMs) {
      Marker(MapMarkers.Type var1, double var2, double var4, long var6) {
         this(var1, var2, var4, var6, "", 180000L);
      }

      Marker(MapMarkers.Type var1, double var2, double var4, long var6, String var8) {
         this(var1, var2, var4, var6, var8, 180000L);
      }

      boolean own() {
         return this.label.isEmpty() && this.lifeMs == 180000L;
      }

      float alpha(long var1) {
         long var3 = this.lifeMs - (var1 - this.createdAt);
         return var3 >= 5000L ? 1.0F : Math.max(0.0F, (float)var3 / 5000.0F);
      }
   }

   static enum Type {
      POINT,
      DANGER,
      VEHICLE;
   }
}
