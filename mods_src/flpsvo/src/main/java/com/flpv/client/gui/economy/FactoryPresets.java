package com.flpv.client.gui.economy;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVTeam;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.loading.FMLPaths;

final class FactoryPresets {
   static final int MAX = 6;
   static final int LINES = 24;
   static final int NAME = 18;
   private static final int VERSION = 1;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static Map<String, List<FactoryPresets.Preset>> sides;
   private static long asked;
   private static long written;

   private FactoryPresets() {
   }

   static String side() {
      Minecraft var0 = Minecraft.getInstance();
      OrgTags.Tag var1 = var0.player == null ? null : OrgTags.of(var0.player.getUUID());
      if (var1 != null && var1.pmc()) {
         return "pmc";
      } else {
         String var2 = FLPVClientData.team() == FLPVTeam.RED ? "red" : "blue";
         return var1 == null ? var2 : "sso_" + var2;
      }
   }

   static List<FactoryPresets.Preset> of(String var0) {
      if (sides == null) {
         sides = read();
      }

      return sides.computeIfAbsent(var0, var0x -> new ArrayList<>());
   }

   static String freeName(List<FactoryPresets.Preset> var0) {
      int var1 = 1;

      while (true) {
         String var2 = "Набор " + var1;
         if (var0.stream().noneMatch(var1x -> var1x.name.equalsIgnoreCase(var2))) {
            return var2;
         }

         var1++;
      }
   }

   static String cleanName(String var0) {
      String var1 = var0 == null ? "" : var0.replaceAll("[\\p{Cntrl}§]", "").trim();
      return var1.length() > 18 ? var1.substring(0, 18).trim() : var1;
   }

   static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("factory_presets.json");
   }

   static void forget() {
      sides = null;
   }

   private static Map<String, List<FactoryPresets.Preset>> read() {
      Path var0 = file();
      LinkedHashMap var1 = new LinkedHashMap();
      if (!Files.isRegularFile(var0)) {
         return var1;
      } else {
         try {
            JsonObject var2 = JsonParser.parseString(Files.readString(var0, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("sides");

            for (Entry var4 : var2.entrySet()) {
               ArrayList var5 = new ArrayList();

               for (JsonElement var7 : ((JsonElement)var4.getValue()).getAsJsonArray()) {
                  JsonObject var8 = var7.getAsJsonObject();
                  String var9 = cleanName(var8.get("name").getAsString());
                  FactoryPresets.Preset var10 = new FactoryPresets.Preset(var9.isEmpty() ? freeName(var5) : var9);

                  for (JsonElement var12 : var8.getAsJsonArray("lines")) {
                     JsonObject var13 = var12.getAsJsonObject();
                     String var14 = var13.get("id").getAsString();
                     int var15 = var13.get("qty").getAsInt();
                     if (!var14.isBlank() && var14.length() <= 160 && var15 > 0 && var10.lines.size() < 24) {
                        var10.put(var14, var15, var13.has("title") ? var13.get("title").getAsString() : "");
                     }
                  }

                  if (!var10.lines.isEmpty() && var5.size() < 6) {
                     var5.add(var10);
                  }
               }

               var1.put((String)var4.getKey(), var5);
            }

            return var1;
         } catch (RuntimeException | IOException var17) {
            Path var3 = var0.resolveSibling(var0.getFileName() + ".bad");
            FLPV.LOGGER.warn("[FLPV] {} cannot be read, it is kept as {}: {}", new Object[]{var0.getFileName(), var3.getFileName(), var17.toString()});

            try {
               Files.move(var0, var3, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException var16) {
               FLPV.LOGGER.warn("[FLPV] {} not renamed: {}", var0.getFileName(), var16.toString());
            }

            return new LinkedHashMap<>();
         }
      }
   }

   static void save() {
      if (sides != null) {
         JsonObject var0 = new JsonObject();
         sides.forEach((var1x, var2x) -> {
            JsonArray var3x = new JsonArray();

            for (FactoryPresets.Preset var5 : var2x) {
               JsonObject var6 = new JsonObject();
               var6.addProperty("name", var5.name);
               JsonArray var7 = new JsonArray();
               var5.lines.forEach((var2xx, var3xx) -> {
                  JsonObject var4 = new JsonObject();
                  var4.addProperty("id", var2xx);
                  var4.addProperty("qty", var3xx);
                  if (var5.titles.containsKey(var2xx)) {
                     var4.addProperty("title", var5.titles.get(var2xx));
                  }

                  var7.add(var4);
               });
               var6.add("lines", var7);
               var3x.add(var6);
            }

            if (!var2x.isEmpty()) {
               var0.add(var1x, var3x);
            }
         });
         JsonObject var1 = new JsonObject();
         var1.addProperty("version", 1);
         var1.add("sides", var0);
         String var2 = GSON.toJson(var1);
         long var3 = ++asked;
         Util.ioPool().execute(() -> write(var3, var2));
      }
   }

   private static synchronized void write(long var0, String var2) {
      if (var0 > written) {
         written = var0;
         Path var3 = file();
         Path var4 = var3.resolveSibling(var3.getFileName() + ".tmp");

         try {
            Files.createDirectories(var3.getParent());

            try (FileChannel var5 = FileChannel.open(var4, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
               ByteBuffer var6 = ByteBuffer.wrap(var2.getBytes(StandardCharsets.UTF_8));

               while (var6.hasRemaining()) {
                  var5.write(var6);
               }

               var5.force(true);
            }

            try {
               Files.move(var4, var3, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException var9) {
               Files.move(var4, var3, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (RuntimeException | IOException var11) {
            FLPV.LOGGER.warn("[FLPV] {} not saved: {}", var3.getFileName(), var11.toString());
         }
      }
   }

   static final class Preset {
      String name;
      final Map<String, Integer> lines = new LinkedHashMap<>();
      private final Map<String, String> titles = new HashMap<>();

      Preset(String var1) {
         this.name = var1;
      }

      void put(String var1, int var2, String var3) {
         this.lines.put(var1, var2);
         if (var3 != null && !var3.isBlank()) {
            this.titles.put(var1, var3);
         }
      }

      void clear() {
         this.lines.clear();
         this.titles.clear();
      }

      String title(String var1) {
         return this.titles.getOrDefault(var1, var1);
      }
   }
}
