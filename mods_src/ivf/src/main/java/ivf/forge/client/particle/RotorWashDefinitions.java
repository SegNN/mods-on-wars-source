package ivf.forge.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class RotorWashDefinitions {
   private static final String[] GREENS = new String[]{"ffffff", "e8f0c8", "cfe0a0", "f4f8dc"};
   private static final String[] FRAMES = new String[]{
      "mts:textures/particles/big_smoke_2.png",
      "mts:textures/particles/big_smoke_3.png",
      "mts:textures/particles/big_smoke_4.png",
      "mts:textures/particles/big_smoke_5.png",
      "mts:textures/particles/big_smoke_6.png"
   };
   private static final List<String> DROPPED = List.of(
      "activeAnimations",
      "spawningAnimations",
      "pos",
      "spawnEveryTick",
      "stopsOnGround",
      "terminalVelocity",
      "relativeInheritedVelocityFactor",
      "rotationRandomness",
      "rotationVelocity",
      "subParticles",
      "distance",
      "fadeTransparencyTime",
      "color",
      "toColor",
      "colorList",
      "randomColor"
   );
   private static final Map<RotorWashDefinitions.Kind, JsonObject> MADE = new EnumMap<>(RotorWashDefinitions.Kind.class);

   private static RotorWashDefinitions.Spec spec(RotorWashDefinitions.Kind kind) {
      return switch (kind) {
         case DIRT -> new RotorWashDefinitions.Spec(46, 14, 1.5, 5.2, 0.8, 0.05, 2.2, "7b6042", "a38c6c");
         case GRASS_DUST -> new RotorWashDefinitions.Spec(46, 14, 1.5, 5.2, 0.74, 0.05, 2.2, "6a6843", "98966b");
         case SAND -> new RotorWashDefinitions.Spec(48, 14, 1.5, 5.4, 0.8, 0.05, 2.2, "d6c188", "f0e4b2");
         case SNOW -> new RotorWashDefinitions.Spec(50, 14, 1.5, 5.6, 0.85, 0.06, 2.4, "ffffff", "dde8f3");
         case STONE -> new RotorWashDefinitions.Spec(42, 12, 1.3, 4.2, 0.55, 0.04, 2.0, "9a9995", "bdbcb8");
         case GRAVEL -> new RotorWashDefinitions.Spec(42, 12, 1.3, 4.2, 0.65, 0.04, 2.0, "85827e", "a7a49f");
         case SPRAY -> new RotorWashDefinitions.Spec(38, 12, 1.2, 4.8, 0.65, 0.05, 2.6, "f6faff", "c6dbef");
         default -> throw new IllegalArgumentException(kind.name());
      };
   }

   private static RotorWashDefinitions.Piece piece(RotorWashDefinitions.Kind kind) {
      return switch (kind) {
         case CLOD -> new RotorWashDefinitions.Piece("maxpro_wheel", "ground/dirt0.png", 34, 12, 1.2, 0.9, 1.0, 2.2, 1.8, 0.012);
         case LEAF -> new RotorWashDefinitions.Piece("ammo_127x108mm_ap", "leaves0.png", 52, 16, 0.45, 0.45, 1.0, 1.8, 1.8, 0.006, GREENS);
         case CUTTINGS -> new RotorWashDefinitions.Piece("sov_ammo_40mm_grenade", "leafcluster0.png", 44, 14, 1.7, 2.3, 0.95, 1.6, 1.2, 0.006, GREENS);
         case GRAINS -> new RotorWashDefinitions.Piece("maxpro_wheel", "ground/sandsmall0.png", 36, 10, 2.0, 1.5, 1.0, 2.2, 1.6, 0.01);
         case FLAKES -> new RotorWashDefinitions.Piece("maxpro_wheel", "ground/snow0_translucent.png", 40, 12, 1.8, 1.4, 1.0, 2.2, 1.6, 0.008);
         case PEBBLES -> new RotorWashDefinitions.Piece("ammo_127x108mm_ap", "gravel0.png", 30, 10, 1.0, 0.9, 1.0, 2.4, 1.8, 0.02);
         case DROPS -> new RotorWashDefinitions.Piece("maxpro_wheel", "splash_3.png", 22, 6, 2.2, 0.5, 1.0, 2.6, 1.6, 0.03);
         default -> throw new IllegalArgumentException(kind.name());
      };
   }

   static void clear() {
      MADE.clear();
   }

   private RotorWashDefinitions() {
   }

   static JsonObject get(RotorWashDefinitions.Kind kind) {
      return MADE.computeIfAbsent(kind, RotorWashDefinitions::make);
   }

   private static JsonObject make(RotorWashDefinitions.Kind kind) {
      if (kind.ordinal() >= RotorWashDefinitions.Kind.CLOD.ordinal()) {
         return made(kind, piece(kind));
      } else {
         JsonObject d = new JsonObject();
         d.addProperty("spawningOrientation", "world");
         d.addProperty("renderingOrientation", "player");
         d.addProperty("quantity", 1);
         RotorWashDefinitions.Spec s = spec(kind);
         d.addProperty("type", "generic");
         d.addProperty("ignoreCollision", true);
         d.addProperty("duration", s.life);
         d.addProperty("durationRandomness", s.spread);
         d.addProperty("transparency", s.alpha);
         d.addProperty("toTransparency", s.toAlpha);
         d.addProperty("fadeInTransparencyTime", 4);
         d.addProperty("fadeOutTransparencyTime", Math.max(12, s.life / 2));
         d.addProperty("scale", s.scale);
         d.addProperty("toScale", s.toScale);
         d.addProperty("fadeInScaleTime", 5);
         d.addProperty("hitboxSize", s.toScale / 2.0);
         d.addProperty("randomTexture", true);
         JsonArray frames = new JsonArray();

         for (String f : FRAMES) {
            frames.add(f);
         }

         d.add("textureList", frames);
         d.addProperty("color", s.color);
         d.addProperty("toColor", s.toColor);
         d.add("initialVelocity", vector(0.0, s.rise, 0.0));
         d.add("spreadRandomness", vector(0.6, 0.5, 0.6));
         d.addProperty("movementDuration", 14);
         d.add("relativeInheritedVelocityFactor", vector(1.0, 1.0, 1.0));
         return d;
      }
   }

   private static JsonObject pack(String profile, String sprite) {
      for (JsonObject d : SourceParticleDefinitions.profile(profile)) {
         if (d.has("textureList") && d.getAsJsonArray("textureList").toString().contains(sprite)) {
            return d.deepCopy();
         }
      }

      throw new IllegalStateException("The pack's " + profile + " has no particle with " + sprite);
   }

   private static JsonObject made(RotorWashDefinitions.Kind kind, RotorWashDefinitions.Piece p) {
      JsonObject d = pack(p.profile, p.sprite);

      for (String key : DROPPED) {
         d.remove(key);
      }

      d.addProperty("spawningOrientation", "world");
      d.addProperty("renderingOrientation", "player");
      d.addProperty("quantity", 1);
      d.addProperty("ignoreCollision", true);
      d.addProperty("duration", p.life);
      d.addProperty("durationRandomness", p.spread);
      d.addProperty("movementDuration", p.life);
      d.addProperty("transparency", p.alpha);
      d.addProperty("fadeInTransparencyTime", 3);
      d.addProperty("fadeOutTransparencyTime", Math.min(16, p.life / 2));
      d.addProperty("scale", p.scale);
      d.addProperty("toScale", p.toScale);
      d.addProperty("hitboxSize", Math.max(p.scale, p.toScale) / 2.0);
      d.add("initialVelocity", vector(0.0, p.rise, 0.0));
      d.add("spreadRandomness", vector(p.scatter, p.scatter * 0.8, p.scatter));
      d.add("movementVelocity", vector(0.0, -p.fall, 0.0));
      d.add("relativeInheritedVelocityFactor", vector(1.0, 1.0, 1.0));
      if (p.colors.length > 0) {
         JsonArray colors = new JsonArray();

         for (String c : p.colors) {
            colors.add(c);
         }

         d.add("colorList", colors);
         d.addProperty("randomColor", true);
      }

      return d;
   }

   private static JsonArray vector(double x, double y, double z) {
      JsonArray a = new JsonArray();
      a.add(x);
      a.add(y);
      a.add(z);
      return a;
   }

   public static enum Kind {
      DIRT,
      GRASS_DUST,
      SAND,
      SNOW,
      STONE,
      GRAVEL,
      SPRAY,
      CLOD,
      LEAF,
      CUTTINGS,
      GRAINS,
      FLAKES,
      PEBBLES,
      DROPS;
   }

   private record Piece(
      String profile,
      String sprite,
      int life,
      int spread,
      double scale,
      double toScale,
      double alpha,
      double rise,
      double scatter,
      double fall,
      String... colors
   ) {
   }

   private record Spec(int life, int spread, double scale, double toScale, double alpha, double toAlpha, double rise, String color, String toColor) {
   }
}
