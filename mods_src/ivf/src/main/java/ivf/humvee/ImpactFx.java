package ivf.humvee;

import java.util.Set;

public final class ImpactFx {
   public static final int VEHICLE_BIT = 4;
   public static final int KIND_MASK = 3;
   public static final int MASS_SHIFT = 3;
   public static final int MASS_MASK = 56;
   public static final int HULL_SHIFT = 6;
   public static final int HULL_MASK = 192;
   public static final int CODE_MASK = 255;
   public static final double RANGE = 48.0;
   public static final int MAX_PER_EVENT = 28;
   public static final int MAX_PER_TICK = 72;
   public static final double REFERENCE_MASS = 2400.0;
   public static final double MASS_UNIT = 150.0;

   private ImpactFx() {
   }

   public static int massClass(double kg) {
      return (int)Math.max(0L, Math.min(7L, Math.round(Math.log(Math.max(kg, 150.0) / 150.0) / Math.log(2.0))));
   }

   public static double massOf(int massClass) {
      return 150.0 * Math.pow(2.0, massClass & 7);
   }

   public static int massClassOf(int code) {
      return (code & 56) >> 3;
   }

   public static ImpactFx.Hull hullOf(int code) {
      return ImpactFx.Hull.values()[Math.min(ImpactFx.Hull.values().length - 1, (code & 192) >> 6)];
   }

   public static double felt(double strength, double kg) {
      return clamp(strength * Math.sqrt(Math.max(kg, 150.0) / 2400.0));
   }

   public static int delayTicks(double metres) {
      return (int)Math.round(Math.max(0.0, metres) / 343.0 * 20.0);
   }

   public static ImpactFx.Layer[] layers(
      ImpactWatch.Kind kind, ImpactFx.Hull hull, ImpactFx.Surface surface, boolean vehicle, double strength, double kg, double random
   ) {
      double felt = felt(strength, kg);
      float volume = volume(kind, felt);
      float mass = (float)Math.max(0.72, Math.min(1.45, Math.pow(hull.mass / Math.max(kg, 150.0), 0.12)));
      float spread = (float)(1.0 + (random - 0.5) * 0.14);
      float pitch = Math.max(0.5F, Math.min(2.0F, mass * spread));
      if (kind == ImpactWatch.Kind.SCRAPE) {
         float rate = (float)(0.82 + clamp(strength) * 0.55);
         return new ImpactFx.Layer[]{
            new ImpactFx.Layer(ImpactFx.Voice.SCRAPE, volume, Math.max(0.5F, Math.min(2.0F, rate * (1.0F + (mass - 1.0F) * 0.5F) * spread)))
         };
      } else {
         double speed = felt * (kind == ImpactWatch.Kind.LANDING ? 14.0 : 16.0);
         int tier = speed < 4.5 ? 0 : (speed < 7.5 ? 1 : 2);
         ImpactFx.Voice struck = vehicle
            ? (tier == 0 ? null : (hull == ImpactFx.Hull.ARMOUR ? ImpactFx.Voice.ARMOUR_PARTS : ImpactFx.Voice.PARTS))
            : rubble(surface);
         if (kind == ImpactWatch.Kind.LANDING) {
            ImpactFx.Voice body = switch (hull) {
               case CAR -> tier < 2 ? ImpactFx.Voice.CAR_BOTTOM : ImpactFx.Voice.CAR_HEAVY;
               case TRUCK -> tier < 2 ? ImpactFx.Voice.TRUCK_BOTTOM : ImpactFx.Voice.TRUCK_HEAVY;
               case ARMOUR -> ImpactFx.Voice.ARMOUR_BOTTOM;
            };

            ImpactFx.Layer damper = new ImpactFx.Layer(switch (hull) {
               case CAR -> ImpactFx.Voice.DAMPER_CAR;
               case TRUCK -> ImpactFx.Voice.DAMPER_TRUCK;
               case ARMOUR -> ImpactFx.Voice.DAMPER_ARMOUR;
            }, volume * 0.8F, pitch);
            ImpactFx.Layer hit = new ImpactFx.Layer(body, tier == 0 ? volume * 0.6F : volume, pitch);
            return struck != null && tier != 0
               ? new ImpactFx.Layer[]{hit, damper, new ImpactFx.Layer(struck, volume * 0.45F, spread)}
               : new ImpactFx.Layer[]{hit, damper};
         } else {
            ImpactFx.Voice body = switch (hull) {
               case CAR -> tier == 0 ? ImpactFx.Voice.CAR_LIGHT : (tier == 1 ? ImpactFx.Voice.CAR_SIDE : ImpactFx.Voice.CAR_HEAVY);
               case TRUCK -> tier == 0 ? ImpactFx.Voice.TRUCK_LIGHT : (tier == 1 ? ImpactFx.Voice.TRUCK_MEDIUM : ImpactFx.Voice.TRUCK_HEAVY);
               case ARMOUR -> tier == 0 ? ImpactFx.Voice.ARMOUR_LIGHT : ImpactFx.Voice.ARMOUR_HEAVY;
            };
            return struck == null
               ? new ImpactFx.Layer[]{new ImpactFx.Layer(body, volume, pitch)}
               : new ImpactFx.Layer[]{new ImpactFx.Layer(body, volume, pitch), new ImpactFx.Layer(struck, volume * 0.6F, spread)};
         }
      }
   }

   private static ImpactFx.Voice rubble(ImpactFx.Surface surface) {
      return switch (surface) {
         case NONE -> null;
         case CONCRETE -> ImpactFx.Voice.CONCRETE;
         case STONE -> ImpactFx.Voice.STONE;
         case WOOD -> ImpactFx.Voice.WOOD;
         case DIRT -> ImpactFx.Voice.DIRT;
      };
   }

   public static ImpactFx.Tier tier(double strength) {
      return strength < 0.3 ? ImpactFx.Tier.LIGHT : (strength < 0.6 ? ImpactFx.Tier.MEDIUM : ImpactFx.Tier.HEAVY);
   }

   public static float volume(ImpactWatch.Kind kind, double strength) {
      double s = clamp(strength);

      return switch (kind) {
         case HIT -> (float)(0.55 + s * 1.95);
         case LANDING -> (float)(0.45 + s * 1.55);
         case SCRAPE -> (float)(0.25 + s * 0.6);
      };
   }

   public static float pitch(ImpactWatch.Kind kind, double strength, double random) {
      double s = clamp(strength);

      double base = switch (kind) {
         case HIT -> 1.15 - s * 0.45;
         case LANDING -> 1.0 - s * 0.4;
         case SCRAPE -> 0.9 + s * 0.35;
      };
      return (float)Math.max(0.5, Math.min(2.0, base + (random - 0.5) * 0.2));
   }

   public static int debris(ImpactWatch.Kind kind, double strength) {
      double s = clamp(strength);

      return switch (kind) {
         case HIT -> 2 + (int)Math.round(s * 10.0);
         case LANDING -> s >= 0.25 ? 1 + (int)Math.round(s * 5.0) : 0;
         case SCRAPE -> s >= 0.4 ? 1 : 0;
      };
   }

   public static int sparks(ImpactWatch.Kind kind, double strength) {
      double s = clamp(strength);

      return switch (kind) {
         case HIT -> 3 + (int)Math.round(s * 12.0);
         case LANDING -> s >= 0.55 ? 3 + (int)Math.round(s * 4.0) : 0;
         case SCRAPE -> 1 + (int)Math.round(s * 3.0);
      };
   }

   public static boolean flash(ImpactWatch.Kind kind, double strength) {
      return kind == ImpactWatch.Kind.HIT && strength >= 0.45;
   }

   public static double density(int quality) {
      return quality <= 0 ? 1.0 : (quality == 1 ? 0.45 : 0.12);
   }

   public static double clamp(double v) {
      return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
   }

   public static int quantize(double strength) {
      return (int)Math.round(clamp(strength) * 255.0);
   }

   public static double dequantize(int code) {
      return Math.max(0, Math.min(255, code)) / 255.0;
   }

   public static int heading(double x, double z) {
      double a = Math.atan2(x, z);
      return (int)Math.round((a < 0.0 ? a + (Math.PI * 2) : a) / (Math.PI * 2) * 256.0) & 0xFF;
   }

   public static double headingX(int code) {
      return Math.sin((code & 0xFF) / 256.0 * 2.0 * Math.PI);
   }

   public static double headingZ(int code) {
      return Math.cos((code & 0xFF) / 256.0 * 2.0 * Math.PI);
   }

   public static int packPosition(double v) {
      return (int)Math.round(v * 16.0);
   }

   public static double unpackPosition(int v) {
      return v / 16.0;
   }

   public static final class Budget {
      private long tick = Long.MIN_VALUE;
      private int spent;

      public int take(long now, int wanted) {
         if (now != this.tick) {
            this.tick = now;
            this.spent = 0;
         }

         int granted = Math.max(0, Math.min(Math.min(wanted, 28), 72 - this.spent));
         this.spent += granted;
         return granted;
      }
   }

   public static final class Gate {
      public static final int MERGE_TICKS = 4;
      public static final double MERGE_RADIUS = 4.0;
      private static final int SIZE = 24;
      private final int[] entity = new int[24];
      private final int[] kind = new int[24];
      private final long[] tick = new long[24];
      private final double[] x = new double[24];
      private final double[] y = new double[24];
      private final double[] z = new double[24];
      private int next;
      private int count;

      public static int cooldown(ImpactWatch.Kind kind) {
         return switch (kind) {
            case HIT -> 6;
            case LANDING -> 10;
            case SCRAPE -> 3;
         };
      }

      public boolean accept(int vehicle, ImpactWatch.Kind k, long now, double px, double py, double pz) {
         for (int n = 0; n < this.count; n++) {
            long age = now - this.tick[n];
            if (age >= 0L && age <= 40L) {
               if (this.entity[n] == vehicle && this.kind[n] == k.ordinal() && age < cooldown(k)) {
                  return false;
               }

               if (this.entity[n] != vehicle && k != ImpactWatch.Kind.SCRAPE && this.kind[n] != ImpactWatch.Kind.SCRAPE.ordinal() && age < 4L) {
                  double dx = this.x[n] - px;
                  double dy = this.y[n] - py;
                  double dz = this.z[n] - pz;
                  if (dx * dx + dy * dy + dz * dz < 16.0) {
                     return false;
                  }
               }
            }
         }

         this.entity[this.next] = vehicle;
         this.kind[this.next] = k.ordinal();
         this.tick[this.next] = now;
         this.x[this.next] = px;
         this.y[this.next] = py;
         this.z[this.next] = pz;
         this.next = (this.next + 1) % 24;
         this.count = Math.min(24, this.count + 1);
         return true;
      }
   }

   public static enum Hull {
      CAR(2400.0),
      TRUCK(9600.0),
      ARMOUR(12000.0);

      public final double mass;
      private static final Set<String> TRUCKS = Set.of("m939", "ural4320", "ural4320_s60", "kamaz4350", "bm21", "himars", "paz3205", "maxxpro", "varta");
      private static final Set<String> CARRIERS = Set.of("brdm2", "btr80");

      private Hull(double mass) {
         this.mass = mass;
      }

      public static ImpactFx.Hull ofFamily(String family) {
         return TRUCKS.contains(family) ? TRUCK : (CARRIERS.contains(family) ? ARMOUR : CAR);
      }
   }

   public record Layer(ImpactFx.Voice voice, float volume, float pitch) {
   }

   public static enum Surface {
      NONE,
      CONCRETE,
      STONE,
      WOOD,
      DIRT;
   }

   public static enum Tier {
      LIGHT,
      MEDIUM,
      HEAVY;
   }

   public static enum Voice {
      CAR_LIGHT,
      CAR_SIDE,
      CAR_HEAVY,
      CAR_BOTTOM,
      TRUCK_LIGHT,
      TRUCK_MEDIUM,
      TRUCK_HEAVY,
      TRUCK_BOTTOM,
      ARMOUR_LIGHT,
      ARMOUR_HEAVY,
      ARMOUR_BOTTOM,
      PARTS,
      ARMOUR_PARTS,
      CONCRETE,
      STONE,
      WOOD,
      DIRT,
      DAMPER_CAR,
      DAMPER_TRUCK,
      DAMPER_ARMOUR,
      SCRAPE;
   }
}
