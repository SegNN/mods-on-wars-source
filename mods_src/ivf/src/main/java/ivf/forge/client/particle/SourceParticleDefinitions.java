package ivf.forge.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class SourceParticleDefinitions {
   static Map<String, List<JsonObject>> profiles = Map.of();
   static List<String> sprites = List.of();
   static Map<String, Integer> spriteIndex = Map.of();
   private static final Map<JsonObject, JsonObject> NO_OFFSET = new IdentityHashMap<>();
   private static final List<String> CLUSTERS = List.of(
      "mtsofficialpack:textures/bullets/smokecluster0_translucent.png",
      "mtsofficialpack:textures/bullets/smokecluster1_translucent.png",
      "mtsofficialpack:textures/bullets/smokecluster2_translucent.png",
      "mtsofficialpack:textures/bullets/smokecluster3_translucent.png",
      "mtsofficialpack:textures/bullets/smokecluster4_translucent.png"
   );

   static JsonObject withoutOffset(JsonObject d) {
      return NO_OFFSET.computeIfAbsent(d, key -> {
         JsonObject copy = key.deepCopy();
         JsonArray zero = new JsonArray();
         zero.add(0);
         zero.add(0);
         zero.add(0);
         copy.add("pos", zero);
         return copy;
      });
   }

   static void reload(ResourceManager resources) {
      SourceParticleSettings.clear();
      NO_OFFSET.clear();

      try {
         JsonObject document = read(resources, "ivf:effects/source_particles.json").getAsJsonObject().getAsJsonObject("profiles");
         HashMap<String, List<JsonObject>> imported = new HashMap<>();
         document.entrySet().forEach(ex -> {
            ArrayList<JsonObject> list = new ArrayList<>();

            for (JsonElement value : ((JsonElement)ex.getValue()).getAsJsonArray()) {
               JsonObject d = value.getAsJsonObject();
               legacy(d);
               list.add(d);
            }

            imported.put((String)ex.getKey(), List.copyOf(list));
         });
         ArrayList<String> textures = new ArrayList<>();
         HashMap<String, Integer> indices = new HashMap<>();

         for (JsonElement value : read(resources, "ivf:effects/source_sprite_index.json").getAsJsonArray()) {
            indices.put(value.getAsString(), textures.size());
            textures.add(value.getAsString());
         }

         for (String name : List.of("ivf:effects/weapon_fx_particles.json", "ivf:effects/weapon_fx.json", "ivf:effects/blast_fx.json")) {
            read(resources, name).getAsJsonObject().getAsJsonObject("profiles").entrySet().forEach(ex -> {
               ArrayList<JsonObject> list = new ArrayList<>();

               for (JsonElement value : ((JsonElement)ex.getValue()).getAsJsonArray()) {
                  JsonObject d = value.getAsJsonObject();
                  legacy(d);
                  softened(d, indices);
                  if (drawable(d, indices)) {
                     list.add(d);
                  }
               }

               imported.put((String)ex.getKey(), List.copyOf(list));
            });
         }

         profiles = Map.copyOf(imported);
         sprites = List.copyOf(textures);
         spriteIndex = Map.copyOf(indices);
      } catch (RuntimeException | IOException var7) {
         throw new IllegalStateException("Cannot load original QMP/OCP/IV particle definitions", var7);
      }
   }

   private static JsonElement read(ResourceManager r, String name) throws IOException {
      JsonElement var3;
      try (InputStreamReader input = new InputStreamReader(r.getResourceOrThrow(new ResourceLocation(name)).open(), StandardCharsets.UTF_8)) {
         var3 = JsonParser.parseReader(input);
      }

      return var3;
   }

   private static boolean drawable(JsonObject d, Map<String, Integer> indices) {
      if (integer(d, "quantity", 0) <= 0) {
         return false;
      } else if (d.has("model") || string(d, "type", "generic").equals("break") || string(d, "type", "generic").equals("smoke")) {
         return true;
      } else if (d.has("texture")) {
         return indices.containsKey(d.get("texture").getAsString());
      } else {
         if (d.has("textureList")) {
            for (JsonElement t : d.getAsJsonArray("textureList")) {
               if (indices.containsKey(t.getAsString())) {
                  return true;
               }
            }
         }

         return !d.has("textureList");
      }
   }

   private static void softened(JsonObject d, Map<String, Integer> indices) {
      if (d.has("textureList") && !(Math.max(number(d, "scale", 1.0), number(d, "toScale", 0.0)) < 12.0) && CLUSTERS.stream().allMatch(indices::containsKey)) {
         for (JsonElement t : d.getAsJsonArray("textureList")) {
            if (!t.getAsString().startsWith("mts:textures/particles/big_smoke_")) {
               return;
            }
         }

         JsonArray list = new JsonArray();
         CLUSTERS.forEach(list::add);
         d.add("textureList", list);
         d.addProperty("randomTexture", true);
      }
   }

   private static void legacy(JsonObject d) {
      if (!d.has("renderingOrientation")) {
         d.addProperty("renderingOrientation", bool(d, "axisAligned") ? "fixed" : "player");
      }

      if (!d.has("spawningOrientation")) {
         d.addProperty("spawningOrientation", "entity");
      }

      if (number(d, "hitboxSize", 0.0) == 0.0) {
         double h = string(d, "type", "generic").equals("break") ? 0.1 : 0.2;
         d.addProperty("hitboxSize", h);
         d.addProperty("scale", number(d, "scale", 0.0) * h);
         d.addProperty("toScale", number(d, "toScale", 0.0) * h);
      }

      if (number(d, "fadeTransparencyTime", 0.0) != 0.0) {
         d.add("fadeOutTransparencyTime", d.get("fadeTransparencyTime"));
      }

      if (number(d, "fadeScaleTime", 0.0) != 0.0) {
         d.add("fadeOutScaleTime", d.get("fadeScaleTime"));
      }

      if (d.has("subParticles")) {
         for (JsonElement child : d.getAsJsonArray("subParticles")) {
            legacy(child.getAsJsonObject().getAsJsonObject("particle"));
         }
      }
   }

   static List<JsonObject> profile(String name) {
      return profiles.getOrDefault(name, List.of());
   }

   static double number(JsonObject d, String key, double fallback) {
      return d.has(key) ? d.get(key).getAsDouble() : fallback;
   }

   static int integer(JsonObject d, String key, int fallback) {
      return (int)number(d, key, fallback);
   }

   static String string(JsonObject d, String key, String fallback) {
      return d.has(key) ? d.get(key).getAsString() : fallback;
   }

   static boolean bool(JsonObject d, String key) {
      return d.has(key) && d.get(key).getAsBoolean();
   }

   static Vec3 vector(JsonObject d, String key, Vec3 fallback) {
      if (!d.has(key)) {
         return fallback;
      } else {
         JsonArray a = d.getAsJsonArray(key);
         return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
      }
   }

   static Quat angles(Vec3 degrees) {
      return Quat.axisAngle(Vec3.Y, Math.toRadians(degrees.y()))
         .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(degrees.x())))
         .multiply(Quat.axisAngle(Vec3.Z, Math.toRadians(degrees.z())));
   }

   static Quat facing(Vec3 direction) {
      return facing(direction.x(), direction.y(), direction.z());
   }

   static Quat facing(double x, double y, double z) {
      if (x * x + y * y + z * z < 1.0E-16) {
         return Quat.IDENTITY;
      } else {
         double yaw = Math.atan2(x, z);
         double pitch = -Math.atan2(y, Math.hypot(x, z));
         double sy = Math.sin(yaw / 2.0);
         double sx = Math.sin(pitch / 2.0);
         return new Quat(0.0 * sy, sy, 0.0 * sy, Math.cos(yaw / 2.0)).multiply(new Quat(sx, 0.0 * sx, 0.0 * sx, Math.cos(pitch / 2.0)));
      }
   }

   static boolean active(JsonObject d, ToDoubleFunction<String> vars) {
      if (!d.has("activeAnimations")) {
         return true;
      } else {
         boolean inhibit = false;

         for (JsonElement entry : d.getAsJsonArray("activeAnimations")) {
            JsonObject a = entry.getAsJsonObject();
            String kind = string(a, "animationType", "");
            double value = variable(string(a, "variable", ""), vars) + number(a, "offset", 0.0);
            boolean inside = value >= number(a, "clampMin", 0.0) && value <= number(a, "clampMax", 0.0);
            if (kind.equals("activator") && inhibit && inside) {
               inhibit = false;
            } else if (!inhibit && kind.equals("inhibitor") && inside) {
               inhibit = true;
            } else if (!inhibit && kind.equals("visibility") && !inside) {
               return false;
            }
         }

         return true;
      }
   }

   static double variable(String name, ToDoubleFunction<String> vars) {
      return name.startsWith("!") ? (vars.applyAsDouble(name.substring(1)) == 0.0 ? 1 : 0) : vars.applyAsDouble(name);
   }
}
