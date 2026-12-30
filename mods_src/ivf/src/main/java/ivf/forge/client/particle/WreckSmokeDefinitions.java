package ivf.forge.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;

public final class WreckSmokeDefinitions {
   private static final String[] FRAMES = new String[]{
      "mts:textures/particles/big_smoke_2.png",
      "mts:textures/particles/big_smoke_3.png",
      "mts:textures/particles/big_smoke_4.png",
      "mts:textures/particles/big_smoke_5.png",
      "mts:textures/particles/big_smoke_6.png"
   };
   private static final Map<Long, JsonObject> MADE = new HashMap<>();
   private static final double[] SPEED = new double[]{0.125, 0.2, 0.3};

   private static WreckSmokeDefinitions.Spec spec(WreckSmokeDefinitions.Puff puff) {
      return switch (puff) {
         case BLAZE -> new WreckSmokeDefinitions.Spec(460, 60, 6.0, 40.0, 0.95, 0.45, 8, 100, 10, 4.8, 0.45, -3.0E-4, true, 1.0, "292725", "56524e");
         case BASE -> new WreckSmokeDefinitions.Spec(200, 40, 3.0, 16.0, 0.9, 0.3, 6, 60, 8, 1.8, 1.2, -1.0E-4, true, 1.0, "272523", "524e4a");
         case ENGINE -> new WreckSmokeDefinitions.Spec(300, 40, 3.5, 20.0, 0.85, 0.3, 8, 90, 10, 3.6, 0.4, -4.0E-4, true, 1.0, "292725", "5a5652");
         case TRAIL -> new WreckSmokeDefinitions.Spec(150, 20, 2.4, 14.0, 0.85, 0.2, 3, 60, 4, 0.8, 0.6, 6.0E-4, false, 1.0, "2b2927", "605c57");
         case SMOULDER_0 -> new WreckSmokeDefinitions.Spec(360, 50, 4.0, 22.0, 0.65, 0.15, 8, 110, 10, 2.8, 0.4, -3.0E-4, true, 1.0, "2f2d2b", "625e59");
         case SMOULDER_1 -> new WreckSmokeDefinitions.Spec(360, 50, 3.5, 18.0, 0.5, 0.12, 8, 110, 10, 2.4, 0.4, -3.0E-4, true, 1.0, "34312c", "68635d");
         case SMOULDER_2 -> new WreckSmokeDefinitions.Spec(360, 50, 3.0, 15.0, 0.35, 0.1, 8, 110, 10, 2.0, 0.4, -3.0E-4, true, 1.0, "393633", "6e6963");
         case BILLOW -> new WreckSmokeDefinitions.Spec(320, 60, 6.0, 40.0, 0.9, 0.3, 4, 120, 6, 7.0, 3.0, -0.004, true, 1.0, "252321", "4e4a46");
         case OIL_1 -> new WreckSmokeDefinitions.Spec(420, 60, 5.0, 30.0, 0.92, 0.35, 8, 120, 10, 2.6, 0.5, -2.0E-4, true, 2.0, "211f1d", "4a4642");
         case OIL_2 -> new WreckSmokeDefinitions.Spec(480, 60, 5.0, 34.0, 0.94, 0.38, 8, 130, 10, 3.0, 0.6, -2.0E-4, true, 2.0, "1f1d1d", "484440");
         case OIL_3 -> new WreckSmokeDefinitions.Spec(560, 70, 7.0, 46.0, 0.95, 0.4, 8, 140, 10, 3.4, 0.7, -2.0E-4, true, 2.0, "1d1b1a", "46423e");
         case OIL_4 -> new WreckSmokeDefinitions.Spec(640, 80, 9.0, 60.0, 0.96, 0.42, 8, 150, 10, 3.8, 0.8, -2.0E-4, true, 2.0, "1b1918", "44403c");
         case OIL_WEAK -> new WreckSmokeDefinitions.Spec(300, 50, 4.0, 20.0, 0.75, 0.18, 6, 100, 8, 2.2, 0.4, -2.0E-4, true, 1.6, "2b2927", "5e5a55");
      };
   }

   static void clear() {
      MADE.clear();
   }

   private WreckSmokeDefinitions() {
   }

   static int wind(long day) {
      long h = (day + 1L) * -7046029254386353131L;
      h ^= h >>> 29;
      h *= -4658895280553007687L;
      h ^= h >>> 32;
      return (int)Math.floorMod(h, 24L);
   }

   static double windX(int wind) {
      return Math.sin(Math.toRadians(wind % 8 * 45)) * SPEED[wind / 8 % 3];
   }

   static double windZ(int wind) {
      return Math.cos(Math.toRadians(wind % 8 * 45)) * SPEED[wind / 8 % 3];
   }

   static JsonObject get(WreckSmokeDefinitions.Puff puff, int wind) {
      return MADE.computeIfAbsent(puff.ordinal() * 32L + (spec(puff).windy ? wind : 0), key -> make(puff, wind));
   }

   private static JsonObject make(WreckSmokeDefinitions.Puff puff, int wind) {
      WreckSmokeDefinitions.Spec s = spec(puff);
      JsonObject d = new JsonObject();
      d.addProperty("type", "generic");
      d.addProperty("ignoreCollision", true);
      d.addProperty("spawningOrientation", "world");
      d.addProperty("renderingOrientation", "player");
      d.addProperty("quantity", 1);
      d.addProperty("duration", s.life);
      d.addProperty("durationRandomness", s.lifeSpread);
      d.addProperty("transparency", s.alpha);
      d.addProperty("toTransparency", s.toAlpha);
      d.addProperty("fadeInTransparencyTime", s.alphaIn);
      d.addProperty("fadeOutTransparencyTime", s.alphaOut);
      d.addProperty("scale", s.scale);
      d.addProperty("toScale", s.toScale);
      d.addProperty("fadeInScaleTime", s.scaleIn);
      d.addProperty("hitboxSize", s.toScale / 2.0);
      d.addProperty("randomTexture", true);
      JsonArray frames = new JsonArray();

      for (String f : FRAMES) {
         frames.add(f);
      }

      d.add("textureList", frames);
      d.addProperty("color", s.color);
      d.addProperty("toColor", s.toColor);
      double wx = 0.0;
      double wz = 0.0;
      if (s.windy) {
         double angle = Math.toRadians(wind % 8 * 45);
         double speed = SPEED[wind / 8 % 3] * s.lean;
         wx = Math.sin(angle) * speed;
         wz = Math.cos(angle) * speed;
      }

      d.add("initialVelocity", vector(wx * 10.0 / 3.0, s.rise, wz * 10.0 / 3.0));
      d.add("spreadRandomness", vector(s.lateral, s.rise * 0.15, s.lateral));
      d.add("movementVelocity", vector(wx * 2.0 / 3.0 / s.life, s.lift, wz * 2.0 / 3.0 / s.life));
      return d;
   }

   private static JsonArray vector(double x, double y, double z) {
      JsonArray a = new JsonArray();
      a.add(x);
      a.add(y);
      a.add(z);
      return a;
   }

   public static enum Puff {
      TRAIL,
      ENGINE,
      BLAZE,
      BASE,
      SMOULDER_0,
      SMOULDER_1,
      SMOULDER_2,
      BILLOW,
      OIL_1,
      OIL_2,
      OIL_3,
      OIL_4,
      OIL_WEAK;
   }

   private record Spec(
      int life,
      int lifeSpread,
      double scale,
      double toScale,
      double alpha,
      double toAlpha,
      int alphaIn,
      int alphaOut,
      int scaleIn,
      double rise,
      double lateral,
      double lift,
      boolean windy,
      double lean,
      String color,
      String toColor
   ) {
   }
}
