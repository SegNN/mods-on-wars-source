package ivf.aircraft.damage;

import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.frame.HitboxSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

public final class Su25DamageModel {
   public static final double WING = 160.0;
   public static final double TAIL = 220.0;
   public static final double STAB = 80.0;
   public static final double FIN = 90.0;
   public static final double ENGINE = 70.0;
   public static final double GEAR_JAM = 25.0;
   public static final double GEAR_COLLAPSE = 70.0;
   public static final double CONTROL = 25.0;
   public static final double STATION = 50.0;
   public static final double STORE = 25.0;
   public static final double LIGHT = 15.0;
   public static final double HEAVY_CALIBRE = 12.0;
   public static final double LIGHT_STRUCTURE = 0.3;
   public static final double LIGHT_ENGINE = 0.6;
   public static final List<String> LEGS = List.of("main_left", "main_right", "nose");
   private final Map<String, Double> damage = new LinkedHashMap<>();
   public static final double BLAST_CAP = 2.0;
   public static final int ENGINE_BITS = 0;
   public static final int JAM_BITS = 2;
   public static final int COLLAPSE_BITS = 5;
   public static final int SURFACE_BITS = 8;
   public static final int PART_BITS = 15;

   public static Su25DamageModel.Component component(String id) {
      if (id == null) {
         return null;
      } else {
         switch (id) {
            case "wing_left":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 160.0, 160.0, Su25Part.WING_LEFT, -1);
            case "wing_right":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 160.0, 160.0, Su25Part.WING_RIGHT, -1);
            case "tail":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 220.0, 220.0, Su25Part.TAIL, -1);
            case "stab_left":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 80.0, 80.0, Su25Part.STAB_LEFT, -1);
            case "stab_right":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 80.0, 80.0, Su25Part.STAB_RIGHT, -1);
            case "fin":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 90.0, 90.0, Su25Part.FIN, -1);
            case "nacelle-left":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.ENGINE, 70.0, 70.0, Su25Part.FUSELAGE, 0);
            case "nacelle-right":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.ENGINE, 70.0, 70.0, Su25Part.FUSELAGE, 1);
            case "canopy":
               return new Su25DamageModel.Component(id, HitboxSpec.Kind.CANOPY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Su25Part.FUSELAGE, -1);
            default:
               if (id.startsWith("gear/")) {
                  int leg = LEGS.indexOf(id.substring(5));
                  return leg < 0 ? null : new Su25DamageModel.Component(id, HitboxSpec.Kind.GEAR, 25.0, 70.0, null, leg);
               } else {
                  List<Su25Geometry.Control> controls = Su25Geometry.CONTROLS;

                  for (int k = 0; k < controls.size(); k++) {
                     if (controls.get(k).object().equals(id)) {
                        return new Su25DamageModel.Component(id, HitboxSpec.Kind.CONTROL, 25.0, 25.0, controls.get(k).part(), k);
                     }
                  }

                  int station = station(id, "station/");
                  if (station >= 0) {
                     return new Su25DamageModel.Component(id, HitboxSpec.Kind.STATION, 50.0, 50.0, null, station);
                  } else {
                     station = station(id, "store/");
                     return station >= 0 ? new Su25DamageModel.Component(id, HitboxSpec.Kind.STORE, 25.0, 25.0, null, station) : null;
                  }
               }
         }
      }
   }

   private static int station(String id, String prefix) {
      if (!id.startsWith(prefix)) {
         return -1;
      } else {
         try {
            int i = Integer.parseInt(id.substring(prefix.length()));
            return i >= 0 && i < 10 ? i : -1;
         } catch (NumberFormatException var3) {
            return -1;
         }
      }
   }

   public static String id(Su25Part part) {
      return part.name().toLowerCase(Locale.ROOT);
   }

   public static boolean light(double points, double calibreMm) {
      return points < 15.0 && !(calibreMm >= 12.0);
   }

   public static double effective(HitboxSpec.Kind kind, double points) {
      return effective(kind, points, points < 15.0);
   }

   public static double effective(HitboxSpec.Kind kind, double points, boolean light) {
      if (points > 0.0 && Double.isFinite(points)) {
         return switch (kind) {
            case STRUCTURE -> light ? points * 0.3 : points;
            case ENGINE -> light ? points * 0.6 : points;
            default -> points;
         };
      } else {
         return 0.0;
      }
   }

   public static double blastShare(double centreDistance, double regionDistance) {
      return Double.isFinite(centreDistance) && Double.isFinite(regionDistance)
         ? Math.min(2.0, (1.0 + centreDistance * centreDistance) / (1.0 + regionDistance * regionDistance))
         : 0.0;
   }

   public double damage(String id) {
      return this.damage.getOrDefault(id, 0.0);
   }

   public double strength(Su25Part part) {
      Su25DamageModel.Component c = component(id(part));
      return c != null && c.structural() ? Math.max(0.0, 1.0 - this.damage(c.id()) / c.failure()) : 1.0;
   }

   public boolean tornOff(Su25Part part) {
      Su25DamageModel.Component c = component(id(part));
      return c != null && c.structural() && this.damage(c.id()) >= c.failure();
   }

   public boolean engineDestroyed(int engine) {
      return this.damage(engine == 0 ? "nacelle-left" : "nacelle-right") >= 70.0;
   }

   public boolean gearJammed(int leg) {
      return this.damage("gear/" + LEGS.get(leg)) >= 25.0;
   }

   public boolean gearCollapsed(int leg) {
      return this.damage("gear/" + LEGS.get(leg)) >= 70.0;
   }

   public boolean surfaceJammed(int control) {
      return this.damage(Su25Geometry.CONTROLS.get(control).object()) >= 25.0;
   }

   public List<Su25DamageModel.Effect> hit(String id, double points) {
      return this.hit(id, points, Double.NaN);
   }

   public List<Su25DamageModel.Effect> hit(String id, double points, double calibreMm) {
      Su25DamageModel.Component c = component(id);
      return (List<Su25DamageModel.Effect>)(c == null ? new ArrayList<>() : this.add(c, effective(c.kind(), points, light(points, calibreMm))));
   }

   public List<Su25DamageModel.Effect> hit(String id, double points, boolean blast) {
      Su25DamageModel.Component c = component(id);
      return (List<Su25DamageModel.Effect>)(c == null
         ? new ArrayList<>()
         : this.add(c, blast ? (points > 0.0 && Double.isFinite(points) ? points : 0.0) : effective(c.kind(), points)));
   }

   private List<Su25DamageModel.Effect> add(Su25DamageModel.Component c, double add) {
      ArrayList<Su25DamageModel.Effect> out = new ArrayList<>();
      String id = c.id();
      if (c.kind() != HitboxSpec.Kind.CANOPY && add > 0.0) {
         double before = this.damage(id);
         if (before >= c.failure()) {
            return out;
         } else {
            double after = Math.min(c.failure(), before + add);
            this.damage.put(id, after);
            switch (c.kind()) {
               case STRUCTURE:
                  if (c.structural() && after >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.TORN_OFF, c));
                  }
                  break;
               case ENGINE:
                  if (after >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.ENGINE_DESTROYED, c));
                  }
                  break;
               case GEAR:
                  if (before < c.jam() && after >= c.jam()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.GEAR_JAMMED, c));
                  }

                  if (after >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.GEAR_COLLAPSED, c));
                  }
                  break;
               case CONTROL:
                  if (after >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.SURFACE_JAMMED, c));
                  }
                  break;
               case STATION:
                  if (after >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.STORE_FALLS, c));
                     this.damage.remove("store/" + c.index());
                  }
                  break;
               case STORE:
                  if (after >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.STORE_DESTROYED, c));
                     this.damage.remove(id);
                  }
            }

            return out;
         }
      } else {
         return out;
      }
   }

   public void storeChanged(int station) {
      this.damage.remove("store/" + station);
   }

   public List<Su25DamageModel.Effect> standing() {
      ArrayList<Su25DamageModel.Effect> out = new ArrayList<>();

      for (Entry<String, Double> e : this.damage.entrySet()) {
         Su25DamageModel.Component c = component(e.getKey());
         if (c != null) {
            double d = e.getValue();
            switch (c.kind()) {
               case STRUCTURE:
                  if (c.structural() && d >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.TORN_OFF, c));
                  }
                  break;
               case ENGINE:
                  if (d >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.ENGINE_DESTROYED, c));
                  }
                  break;
               case GEAR:
                  if (d >= c.jam()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.GEAR_JAMMED, c));
                  }

                  if (d >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.GEAR_COLLAPSED, c));
                  }
                  break;
               case CONTROL:
                  if (d >= c.failure()) {
                     out.add(new Su25DamageModel.Effect(Su25DamageModel.Type.SURFACE_JAMMED, c));
                  }
            }
         }
      }

      return out;
   }

   public List<Su25Part> wounded() {
      ArrayList<Su25Part> out = new ArrayList<>();

      for (Su25Part part : Su25Part.values()) {
         double s = this.strength(part);
         if (s < 1.0 && s > 0.0) {
            out.add(part);
         }
      }

      return out;
   }

   public int flags() {
      int f = 0;

      for (int i = 0; i < 2; i++) {
         if (this.engineDestroyed(i)) {
            f |= 1 << 0 + i;
         }
      }

      for (int ix = 0; ix < 3; ix++) {
         if (this.gearJammed(ix)) {
            f |= 1 << 2 + ix;
         }

         if (this.gearCollapsed(ix)) {
            f |= 1 << 5 + ix;
         }
      }

      for (int k = 0; k < Su25Geometry.CONTROLS.size(); k++) {
         if (this.surfaceJammed(k)) {
            f |= 1 << 8 + k;
         }
      }

      for (Su25Part part : Su25Part.values()) {
         if (this.tornOff(part)) {
            f |= 1 << 15 + part.ordinal();
         }
      }

      return f;
   }

   public Map<String, Double> save() {
      return Map.copyOf(this.damage);
   }

   public void load(Map<String, Double> saved) {
      this.damage.clear();

      for (Entry<String, Double> e : saved.entrySet()) {
         Su25DamageModel.Component c = component(e.getKey());
         double v = e.getValue() == null ? 0.0 : e.getValue();
         if (c != null && c.kind() != HitboxSpec.Kind.CANOPY && v > 0.0 && Double.isFinite(v)) {
            this.damage.put(e.getKey(), Math.min(c.failure(), v));
         }
      }
   }

   public record Component(String id, HitboxSpec.Kind kind, double jam, double failure, Su25Part part, int index) {
      public boolean structural() {
         return this.kind == HitboxSpec.Kind.STRUCTURE && this.part != null && this.part != Su25Part.FUSELAGE;
      }
   }

   public record Effect(Su25DamageModel.Type type, Su25DamageModel.Component component) {
      public int index() {
         return this.component.index();
      }

      public Su25Part part() {
         return this.component.part();
      }
   }

   public static enum Type {
      TORN_OFF,
      ENGINE_DESTROYED,
      GEAR_JAMMED,
      GEAR_COLLAPSED,
      SURFACE_JAMMED,
      STORE_DESTROYED,
      STORE_FALLS;
   }
}
