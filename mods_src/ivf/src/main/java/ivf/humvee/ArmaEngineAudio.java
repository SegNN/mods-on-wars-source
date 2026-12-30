package ivf.humvee;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ArmaEngineAudio {
   private static final ArmaEngineAudio.Profile M998 = p("m998", 7, 1.0, false);
   private static final ArmaEngineAudio.Profile M939 = p("m939", 6, 1.0, true);
   private static final ArmaEngineAudio.Profile URAL = p("ural", 5, 1.0, true);
   private static final ArmaEngineAudio.Profile BTR70 = p("btr70", 6, 1.0, true);
   private static final ArmaEngineAudio.Profile BRDM2 = p("brdm2", 6, 1.0, true);
   private static final ArmaEngineAudio.Profile LAV25 = p("lav25", 6, 1.0, true);
   private static final ArmaEngineAudio.Profile UAZ469 = p("uaz469", 7, 1.0, false);
   private static final ArmaEngineAudio.Profile UAZ452 = p("uaz452", 7, 1.0, false);
   private static final ArmaEngineAudio.Profile V2101 = p("v2101", 7, 1.0, false);
   private static final ArmaEngineAudio.Profile S105 = p("s105", 7, 1.0, false);
   private static final ArmaEngineAudio.Profile S1203 = p("s1203", 7, 1.0, false);
   private static final ArmaEngineAudio.Profile M151 = p("m151", 7, 1.0, false);
   private static final ArmaEngineAudio.Profile T601 = p("t601", 7, 1.0, false);
   private static final Map<String, ArmaEngineAudio.Profile> FAMILY = Map.ofEntries(
      Map.entry("humvee", M998),
      Map.entry("tigr", withPitch(M998, 0.93)),
      Map.entry("scorpion", withPitch(M998, 0.9)),
      Map.entry("maxxpro", withPitch(M998, 0.88)),
      Map.entry("m939", M939),
      Map.entry("himars", M939),
      Map.entry("paz3205", withPitch(M939, 1.05)),
      Map.entry("ural4320", URAL),
      Map.entry("ural4320_s60", URAL),
      Map.entry("kamaz4350", URAL),
      Map.entry("bm21", withPitch(URAL, 1.08)),
      Map.entry("varta", withPitch(URAL, 1.04)),
      Map.entry("btr80", BTR70),
      Map.entry("brdm2", BRDM2),
      Map.entry("uaz469", UAZ469),
      Map.entry("uaz452", UAZ452),
      Map.entry("vaz2107", V2101),
      Map.entry("fordmustang69", withPitch(V2101, 0.86)),
      Map.entry("merc230", withPitch(S105, 0.95)),
      Map.entry("gazelle", S1203),
      Map.entry("toyota", M151),
      Map.entry("landcruiser", withPitch(M151, 0.94)),
      Map.entry("suburban", withPitch(M151, 0.88)),
      Map.entry("scout", M151),
      Map.entry("quad", withPitch(T601, 1.08)),
      Map.entry("bmp2", withPitch(BTR70, 0.9)),
      Map.entry("bmd4", withPitch(BTR70, 0.94)),
      Map.entry("bradley", withPitch(LAV25, 0.95)),
      Map.entry("cv90", withPitch(LAV25, 0.97)),
      Map.entry("leclerc", withPitch(LAV25, 0.86)),
      Map.entry("t72", withPitch(URAL, 0.8)),
      Map.entry("t64", withPitch(URAL, 0.82)),
      Map.entry("t84", withPitch(URAL, 0.84)),
      Map.entry("leopard", withPitch(M939, 0.8))
   );

   private static ArmaEngineAudio.Profile p(String id, int loops, double pitch, boolean air) {
      return new ArmaEngineAudio.Profile(id, loops, pitch, air);
   }

   private static ArmaEngineAudio.Profile withPitch(ArmaEngineAudio.Profile p, double pitch) {
      return new ArmaEngineAudio.Profile(p.id(), p.loops(), pitch, p.airBrakes());
   }

   public static ArmaEngineAudio.Profile of(String modelId) {
      if (modelId == null) {
         return null;
      } else {
         int colon = modelId.indexOf(58);
         return FAMILY.get(colon < 0 ? modelId : modelId.substring(0, colon));
      }
   }

   public static List<String> events() {
      ArrayList<String> out = new ArrayList<>();

      for (ArmaEngineAudio.Profile p : List.of(M998, M939, URAL, BTR70, BRDM2, LAV25, UAZ469, UAZ452, V2101, S105, S1203, M151, T601)) {
         for (int i = 0; i < p.loops(); i++) {
            out.add(p.sound("rpm" + i));
         }

         for (String s : List.of("start", "stop", "door_open", "door_close", "gear")) {
            out.add(p.sound(s));
         }
      }

      out.add("arma.brake");
      out.add("arma.air");
      return out;
   }

   private ArmaEngineAudio() {
   }

   public record Layer(String sound, int index, int count, double idle, double max, double pitchFactor) implements EngineLayer {
      private double t(double rpm) {
         return Math.max(0.0, Math.min(1.0, (rpm - this.idle) / Math.max(1.0, this.max - this.idle))) * (this.count - 1);
      }

      @Override
      public double gain(double rpm) {
         double d = Math.abs(this.t(rpm) - this.index);
         if (d >= 1.0) {
            return 0.0;
         } else {
            return (this.index != 0 || !(this.t(rpm) <= 0.0)) && (this.index != this.count - 1 || !(this.t(rpm) >= this.count - 1))
               ? Math.cos((Math.PI / 2) * d)
               : 1.0;
         }
      }

      @Override
      public float pitch(double rpm) {
         return (float)Math.max(0.5, Math.min(2.0, this.pitchFactor * (1.0 + 0.32 * Math.max(-0.5, Math.min(0.5, this.t(rpm) - this.index)))));
      }

      @Override
      public double loudness(double rpm) {
         return 0.75 + 0.25 * Math.max(0.0, Math.min(1.0, (rpm - this.idle) / Math.max(1.0, this.max - this.idle)));
      }
   }

   public record Profile(String id, int loops, double pitch, boolean airBrakes) {
      public String sound(String part) {
         return "arma." + this.id + "." + part;
      }

      public List<ArmaEngineAudio.Layer> layers(double idle, double max) {
         ArrayList<ArmaEngineAudio.Layer> out = new ArrayList<>(this.loops);

         for (int i = 0; i < this.loops; i++) {
            out.add(new ArmaEngineAudio.Layer(this.sound("rpm" + i), i, this.loops, idle, max, this.pitch));
         }

         return out;
      }
   }
}
