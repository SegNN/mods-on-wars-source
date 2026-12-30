package ivf.forge.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

final class SourceParticleSettings {
   private static final Map<JsonObject, SourceParticleSettings> CACHE = new IdentityHashMap<>();
   final String type;
   final String rendering;
   final double hitbox;
   final double scale;
   final double toScale;
   final double alpha;
   final double toAlpha;
   final double daytime;
   final double wind;
   final boolean scaleVelocity;
   final int delay;
   final boolean scaleMotion;
   final boolean stand;
   final double scatter;
   final boolean crumb;
   final int duration;
   final int durationRandom;
   final int movementDuration;
   final int scaleIn;
   final int scaleOut;
   final int alphaIn;
   final int alphaOut;
   final boolean collision;
   final boolean stops;
   final boolean bright;
   final boolean blended;
   final boolean randomTexture;
   final boolean randomColor;
   final boolean blockColor;
   final boolean surface;
   final boolean packFlare;
   final boolean packLit;
   final double size;
   final boolean casing;
   final boolean big;
   static final double BIG = 2.0;
   final Vec3 initial;
   final Vec3 spread;
   final Vec3 inherited;
   final Vec3 rotation;
   final Vec3 rotationRandom;
   final Vec3 movement;
   final Vec3 relative;
   final Vec3 terminal;
   final Vec3 spin;
   final Quat spinRotation;
   final List<String> textures;
   final ResourceLocation[] modelTextures;
   final int[] textureDelays;
   final int[] colorDelays;
   final int[] colors;
   final SourceParticleSettings.Child[] children;

   static SourceParticleSettings get(JsonObject d) {
      return CACHE.computeIfAbsent(d, SourceParticleSettings::new);
   }

   static void clear() {
      CACHE.clear();
      ParticleTextureOpacity.clear();
      SourceParticleGeometry.clear();
      SourceParticleModelBatch.clear();
   }

   private SourceParticleSettings(JsonObject d) {
      this.type = SourceParticleDefinitions.string(d, "type", "generic");
      this.rendering = SourceParticleDefinitions.string(d, "renderingOrientation", "player");
      this.surface = !d.has("model") && this.rendering.equals("fixed") && SourceParticleDefinitions.number(d, "distance", 0.0) > 0.0;
      this.hitbox = SourceParticleDefinitions.number(d, "hitboxSize", 0.2);
      this.scale = SourceParticleDefinitions.number(d, "scale", 0.0);
      this.toScale = SourceParticleDefinitions.number(d, "toScale", 0.0);
      this.alpha = SourceParticleDefinitions.number(d, "transparency", 0.0);
      this.toAlpha = SourceParticleDefinitions.number(d, "toTransparency", 0.0);
      this.daytime = SourceParticleDefinitions.number(d, "daytimeReductionFactor", 0.0);
      this.wind = SourceParticleDefinitions.number(d, "ivfWind", 0.0);
      this.scaleVelocity = SourceParticleDefinitions.bool(d, "ivfScaleVelocity");
      this.delay = SourceParticleDefinitions.integer(d, "ivfDelay", 0);
      this.scaleMotion = SourceParticleDefinitions.bool(d, "ivfScaleMotion");
      this.stand = SourceParticleDefinitions.bool(d, "ivfStand");
      this.crumb = SourceParticleDefinitions.bool(d, "ivfCrumb");
      this.scatter = SourceParticleDefinitions.number(d, "ivfScatter", 0.0);
      this.duration = SourceParticleDefinitions.integer(d, "duration", 0);
      this.durationRandom = SourceParticleDefinitions.integer(d, "durationRandomness", 0);
      this.movementDuration = SourceParticleDefinitions.integer(d, "movementDuration", 0);
      this.scaleIn = SourceParticleDefinitions.integer(d, "fadeInScaleTime", 0);
      this.scaleOut = SourceParticleDefinitions.integer(d, "fadeOutScaleTime", 0);
      this.alphaIn = SourceParticleDefinitions.integer(d, "fadeInTransparencyTime", 0);
      this.alphaOut = SourceParticleDefinitions.integer(d, "fadeOutTransparencyTime", 0);
      this.collision = !SourceParticleDefinitions.bool(d, "ignoreCollision");
      this.stops = SourceParticleDefinitions.bool(d, "stopsOnGround") || this.type.equals("break");
      this.bright = SourceParticleDefinitions.bool(d, "isBright") || this.type.equals("flame");
      this.blended = SourceParticleDefinitions.bool(d, "isBlended");
      this.randomTexture = SourceParticleDefinitions.bool(d, "randomTexture");
      this.randomColor = SourceParticleDefinitions.bool(d, "randomColor");
      this.blockColor = SourceParticleDefinitions.bool(d, "useBlockColor");
      this.initial = SourceParticleDefinitions.vector(d, "initialVelocity", null);
      this.spread = SourceParticleDefinitions.vector(d, "spreadRandomness", null);
      this.inherited = SourceParticleDefinitions.vector(d, "relativeInheritedVelocityFactor", null);
      this.rotation = SourceParticleDefinitions.vector(d, "rot", Vec3.ZERO);
      this.rotationRandom = SourceParticleDefinitions.vector(d, "rotationRandomness", Vec3.ZERO);
      this.movement = SourceParticleDefinitions.vector(d, "movementVelocity", null);
      this.relative = SourceParticleDefinitions.vector(d, "relativeMovementVelocity", null);
      this.terminal = SourceParticleDefinitions.vector(d, "terminalVelocity", null);
      this.spin = SourceParticleDefinitions.vector(d, "rotationVelocity", null);
      this.spinRotation = this.spin == null ? null : SourceParticleDefinitions.angles(this.spin);
      ArrayList<String> names = new ArrayList<>();
      if (d.has("texture")) {
         names.add(d.get("texture").getAsString());
      } else if (this.type.equals("smoke")) {
         for (int i = 0; i < 12; i++) {
            names.add("mts:textures/particles/big_smoke_" + i + ".png");
         }
      } else if (d.has("textureList")) {
         for (JsonElement t : d.getAsJsonArray("textureList")) {
            names.add(t.getAsString());
         }
      }

      this.textures = List.copyOf(names);
      this.modelTextures = d.has("model") ? this.textures.stream().map(ResourceLocation::new).toArray(ResourceLocation[]::new) : null;
      this.size = Math.max(this.scale, this.toScale);
      this.packFlare = this.bright && !d.has("model") && !this.textures.isEmpty() && this.textures.stream().anyMatch(SourceParticleSettings::flare);
      this.packLit = this.bright
         && !d.has("model")
         && !this.textures.isEmpty()
         && this.textures.stream().allMatch(t -> t.startsWith("mts:textures/particles/big_smoke_") || t.contains("/smokecluster"));
      String modelPath = d.has("model") ? d.get("model").getAsString().toLowerCase(Locale.ROOT) : "";
      this.casing = modelPath.contains("casing") || modelPath.contains("/shell") || modelPath.contains("link");
      boolean piece = this.movement != null && this.movement.y() <= -0.04 && this.duration >= 200;
      this.big = !piece
         && !d.has("model")
         && !this.surface
         && !this.stops
         && !this.type.equals("break")
         && !this.type.equals("bubble")
         && (this.terminal == null || this.terminal.y() >= 0.0);
      this.textureDelays = ints(d, "textureDelays");
      this.colorDelays = ints(d, "colorDelays");
      ArrayList<Integer> palette = new ArrayList<>();
      if (this.blockColor) {
         palette.add(16777215);
      } else if (d.has("color")) {
         palette.add(hex(d.get("color").getAsString()));
         if (d.has("toColor")) {
            palette.add(hex(d.get("toColor").getAsString()));
         }
      } else if (d.has("colorList")) {
         for (JsonElement c : d.getAsJsonArray("colorList")) {
            palette.add(hex(c.getAsString()));
         }
      } else {
         palette.add(16777215);
      }

      this.colors = palette.stream().mapToInt(Integer::intValue).toArray();
      ArrayList<SourceParticleSettings.Child> subs = new ArrayList<>();
      if (d.has("subParticles")) {
         for (JsonElement entry : d.getAsJsonArray("subParticles")) {
            JsonObject sub = entry.getAsJsonObject();
            JsonObject child = sub.getAsJsonObject("particle");
            subs.add(
               new SourceParticleSettings.Child(
                  SourceParticleDefinitions.integer(sub, "time", 0), SourceParticleDefinitions.bool(child, "spawnEveryTick"), child
               )
            );
         }
      }

      this.children = subs.toArray(SourceParticleSettings.Child[]::new);
   }

   private static int[] ints(JsonObject d, String key) {
      if (!d.has(key)) {
         return new int[0];
      } else {
         JsonArray a = d.getAsJsonArray(key);
         int[] values = new int[a.size()];

         for (int i = 0; i < values.length; i++) {
            values[i] = a.get(i).getAsInt();
         }

         return values;
      }
   }

   private static boolean flare(String texture) {
      return texture.contains("/bombflare")
         || texture.contains("/flash64")
         || texture.contains("/sparkcluster")
         || texture.contains("/sparkbullet")
         || texture.contains("/alt0_")
         || texture.contains("/bang");
   }

   private static int hex(String s) {
      return Integer.parseUnsignedInt(s.replace("#", ""), 16);
   }

   record Child(int time, boolean everyTick, JsonObject definition) {
   }
}
