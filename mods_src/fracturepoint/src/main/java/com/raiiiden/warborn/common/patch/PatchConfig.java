package com.raiiiden.warborn.common.patch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.raiiiden.warborn.WARBORN;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class PatchConfig {
   private static final Logger LOGGER = LogManager.getLogger();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]{1,64}");
   private static final String BUNDLED_PATCHES_JSON = "data/fracturepoint/patches/patches.json";
   private static final String BUNDLED_TEXTURES_PREFIX = "data/fracturepoint/patches/";
   private static List<PatchData> patches = List.of();
   private static Map<String, PatchData> patchById = Map.of();
   private static Map<String, byte[]> textureBytes = Map.of();
   private static String configVersion = "";

   private PatchConfig() {
   }

   public static void load() {
      Path configDir = FMLPaths.CONFIGDIR.get().resolve("fracturepoint");
      Path configFile = configDir.resolve("patches.json");
      Path textureDir = configDir.resolve("patches");

      try {
         Files.createDirectories(configDir);
         Files.createDirectories(textureDir);
         ensureBundledAssets(textureDir);
         if (!Files.exists(configFile)) {
            createDefault(configFile, textureDir);
         } else {
            mergeBundledDefaults(configFile);
         }

         String json = Files.readString(configFile, StandardCharsets.UTF_8);
         configVersion = sha256Hex(json.getBytes(StandardCharsets.UTF_8)).substring(0, 16);
         JsonArray array = (JsonArray)GSON.fromJson(json, JsonArray.class);
         if (array == null) {
            throw new IOException("patches.json root must be a JSON array");
         }

         if (array.size() > 64) {
            throw new IOException("Too many patches (max 64)");
         }

         List<PatchData> loaded = new ArrayList<>();
         Map<String, byte[]> textures = new LinkedHashMap<>();
         Map<String, PatchData> byId = new LinkedHashMap<>();

         for (JsonElement element : array) {
            JsonObject obj = element.getAsJsonObject();
            String id = readString(obj, "id");
            if (!ID_PATTERN.matcher(id).matches()) {
               LOGGER.warn("[FracturePoint] Skipping patch with invalid id: {}", id);
            } else if (byId.containsKey(id)) {
               LOGGER.warn("[FracturePoint] Duplicate patch id skipped: {}", id);
            } else {
               String texture = readString(obj, "texture");
               String slot = obj.has("slot") ? obj.get("slot").getAsString() : "chest";
               if (!"head".equals(slot) && !"chest".equals(slot)) {
                  LOGGER.warn("[FracturePoint] Invalid slot for patch '{}', defaulting to chest", id);
                  slot = "chest";
               }

               String profile = obj.has("profile") ? obj.get("profile").getAsString() : null;
               Float offsetX = obj.has("offsetX") ? obj.get("offsetX").getAsFloat() : null;
               Float offsetY = obj.has("offsetY") ? obj.get("offsetY").getAsFloat() : null;
               Float offsetZ = obj.has("offsetZ") ? obj.get("offsetZ").getAsFloat() : null;
               Float scale = obj.has("scale") ? obj.get("scale").getAsFloat() : null;
               Float rotX = obj.has("rotX") ? obj.get("rotX").getAsFloat() : null;
               Float rotY = obj.has("rotY") ? obj.get("rotY").getAsFloat() : null;
               Float rotZ = obj.has("rotZ") ? obj.get("rotZ").getAsFloat() : null;
               PatchData base = PatchProfiles.merge(id, texture, slot, profile, offsetX, offsetY, offsetZ, scale, rotX, rotY, rotZ);
               Path pngFile = textureDir.resolve(texture);
               byte[] png = null;
               String hash = "";
               if (Files.exists(pngFile)) {
                  png = Files.readAllBytes(pngFile);
                  if (png.length > 262144) {
                     LOGGER.warn("[FracturePoint] Texture too large for patch '{}': {} bytes", id, png.length);
                     png = null;
                  } else {
                     hash = sha256Hex(png);
                  }
               } else {
                  LOGGER.warn("[FracturePoint] Texture not found for patch '{}': {}", id, pngFile);
               }

               PatchData patch = new PatchData(
                  base.id(),
                  base.texture(),
                  base.slot(),
                  base.profile(),
                  base.offsetX(),
                  base.offsetY(),
                  base.offsetZ(),
                  base.scale(),
                  base.rotX(),
                  base.rotY(),
                  base.rotZ(),
                  hash
               );
               loaded.add(patch);
               byId.put(id, patch);
               if (png != null) {
                  textures.put(id, png);
               }
            }
         }

         patches = Collections.unmodifiableList(loaded);
         patchById = Collections.unmodifiableMap(byId);
         textureBytes = Collections.unmodifiableMap(textures);
         LOGGER.info("[FracturePoint] Loaded {} patches ({} textures), configVersion={}", patches.size(), textureBytes.size(), configVersion);
      } catch (Exception var27) {
         LOGGER.error("[FracturePoint] Failed to load patches.json", var27);
         patches = List.of();
         patchById = Map.of();
         textureBytes = Map.of();
         configVersion = "error";
      }
   }

   private static void mergeBundledDefaults(Path configFile) throws IOException {
      JsonArray bundled = readBundledPatchArray();
      if (bundled != null && !bundled.isEmpty()) {
         JsonArray array = (JsonArray)GSON.fromJson(Files.readString(configFile, StandardCharsets.UTF_8), JsonArray.class);
         if (array == null) {
            array = new JsonArray();
         }

         int added = 0;
         boolean removed = removePatchId(array, "example_patch");

         for (JsonElement element : bundled) {
            JsonObject obj = element.getAsJsonObject();
            if (obj.has("id")) {
               String id = obj.get("id").getAsString();
               if (!containsPatchId(array, id)) {
                  array.add(obj.deepCopy());
                  added++;
               }
            }
         }

         if (added > 0 || removed) {
            Files.writeString(configFile, GSON.toJson(array), StandardCharsets.UTF_8);
            if (added > 0) {
               LOGGER.info("[FracturePoint] Merged {} bundled patch(es) into patches.json", added);
            }

            if (removed) {
               LOGGER.info("[FracturePoint] Removed deprecated patch 'example_patch' from patches.json");
            }
         }
      }
   }

   private static boolean removePatchId(JsonArray array, String id) {
      for (int i = array.size() - 1; i >= 0; i--) {
         JsonObject obj = array.get(i).getAsJsonObject();
         if (obj.has("id") && id.equals(obj.get("id").getAsString())) {
            array.remove(i);
            return true;
         }
      }

      return false;
   }

   private static boolean containsPatchId(JsonArray array, String id) {
      for (JsonElement element : array) {
         JsonObject obj = element.getAsJsonObject();
         if (obj.has("id") && id.equals(obj.get("id").getAsString())) {
            return true;
         }
      }

      return false;
   }

   private static void createDefault(Path configFile, Path textureDir) throws IOException {
      ensureBundledAssets(textureDir);
      JsonArray bundled = readBundledPatchArray();
      if (bundled != null && !bundled.isEmpty()) {
         Files.writeString(configFile, GSON.toJson(bundled), StandardCharsets.UTF_8);
      } else {
         JsonArray array = new JsonArray();
         JsonObject fallback = new JsonObject();
         fallback.addProperty("id", "polish_flag_patch");
         fallback.addProperty("texture", "polish_flag_patch.png");
         fallback.addProperty("slot", "chest");
         fallback.addProperty("profile", "default_chest");
         fallback.addProperty("offsetY", 0.16);
         fallback.addProperty("scale", 0.22);
         array.add(fallback);
         Files.writeString(configFile, GSON.toJson(array), StandardCharsets.UTF_8);
      }

      Path readme = textureDir.resolve("README.txt");
      if (!Files.exists(readme)) {
         Files.writeString(
            readme,
            "Place PNG patch textures here (max 256 KB each).\nReference filenames from config/fracturepoint/patches.json\nBundled patches ship with the mod jar — run /fracturepoint patch reload after edits.\n",
            StandardCharsets.UTF_8
         );
      }
   }

   private static void ensureBundledAssets(Path textureDir) throws IOException {
      JsonArray bundled = readBundledPatchArray();
      if (bundled != null) {
         for (JsonElement element : bundled) {
            JsonObject obj = element.getAsJsonObject();
            if (obj.has("texture")) {
               String texture = obj.get("texture").getAsString();
               copyBundledIfMissing("data/fracturepoint/patches/" + texture, textureDir.resolve(texture));
            }
         }
      }
   }

   private static JsonArray readBundledPatchArray() throws IOException {
      JsonArray var2;
      try (InputStream in = PatchConfig.class.getClassLoader().getResourceAsStream("data/fracturepoint/patches/patches.json")) {
         if (in == null) {
            return null;
         }

         String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
         var2 = (JsonArray)GSON.fromJson(json, JsonArray.class);
      }

      return var2;
   }

   private static void copyBundledIfMissing(String resourcePath, Path target) throws IOException {
      if (!Files.exists(target)) {
         try (InputStream in = PatchConfig.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
               LOGGER.warn("[FracturePoint] Bundled resource missing: {}", resourcePath);
               return;
            }

            Files.copy(in, target);
            LOGGER.info("[FracturePoint] Extracted bundled patch texture: {}", target.getFileName());
         }
      }
   }

   private static String readString(JsonObject obj, String key) {
      if (!obj.has(key)) {
         throw new IllegalArgumentException("Missing required field: " + key);
      } else {
         return obj.get(key).getAsString();
      }
   }

   public static String getConfigVersion() {
      return configVersion;
   }

   public static List<PatchData> getPatches() {
      return patches;
   }

   public static PatchData getPatchById(String patchId) {
      return patchById.get(patchId);
   }

   public static byte[] getTextureBytes(String patchId) {
      return textureBytes.get(patchId);
   }

   public static String sha256Hex(byte[] data) {
      try {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");
         return HexFormat.of().formatHex(digest.digest(data));
      } catch (Exception var2) {
         WARBORN.LOGGER.error("SHA-256 unavailable", var2);
         return Integer.toHexString(Arrays.hashCode(data));
      }
   }
}
