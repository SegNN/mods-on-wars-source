package ivf.aircraft.f16;

import ivf.aircraft.damage.Su25DamageModel;
import ivf.aircraft.frame.HitboxSpec;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

public final class F16DamageModel {
   public static final double WING = 90.0;
   public static final double TAIL = 120.0;
   public static final double STAB = 45.0;
   public static final double FIN = 50.0;
   public static final double ENGINE = 45.0;
   public static final double GEAR_JAM = 20.0;
   public static final double GEAR_COLLAPSE = 50.0;
   public static final double CONTROL = 20.0;
   public static final double LIGHT_STRUCTURE = 0.3;
   public static final double LIGHT_ENGINE = 0.8;
   public static final double WING_FUEL_SHARE = 0.14;
   public static final double PILOT_BLAST = Math.exp(-0.5);
   public static final List<String> LEGS = List.of("main_left", "main_right", "nose");
   public static final Vec3 ENGINE_BAY_MIN = new Vec3(-0.8, 1.7, -6.25);
   public static final Vec3 ENGINE_BAY_MAX = new Vec3(0.8, 3.15, -0.6);
   public static final Vec3 COCKPIT_MIN = new Vec3(-0.65, 2.0, 4.85);
   public static final Vec3 COCKPIT_MAX = new Vec3(0.65, 3.8, 7.9);
   private final Map<String, Double> damage = new LinkedHashMap<>();
   public static final int ENGINE_BIT = 0;
   public static final int JAM_BITS = 1;
   public static final int COLLAPSE_BITS = 4;
   public static final int SURFACE_BITS = 7;
   public static final int PART_BITS = 14;

   public static F16DamageModel.Component component(String id) {
      if (id == null) {
         return null;
      } else {
         switch (id) {
            case "wing_left":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 90.0, 90.0, F16Part.WING_LEFT, -1);
            case "wing_right":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 90.0, 90.0, F16Part.WING_RIGHT, -1);
            case "tail":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 120.0, 120.0, F16Part.TAIL, -1);
            case "stab_left":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 20.0, 45.0, F16Part.STAB_LEFT, control(id));
            case "stab_right":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 20.0, 45.0, F16Part.STAB_RIGHT, control(id));
            case "fin":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.STRUCTURE, 50.0, 50.0, F16Part.FIN, -1);
            case "engine":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.ENGINE, 45.0, 45.0, F16Part.TAIL, 0);
            case "canopy":
               return new F16DamageModel.Component(id, HitboxSpec.Kind.CANOPY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, F16Part.FUSELAGE, -1);
            default:
               if (id.startsWith("gear/")) {
                  int leg = LEGS.indexOf(id.substring(5));
                  return leg < 0 ? null : new F16DamageModel.Component(id, HitboxSpec.Kind.GEAR, 20.0, 50.0, null, leg);
               } else {
                  int k = control(id);
                  if (k >= 0) {
                     F16Geometry.Control c = F16Geometry.CONTROLS.get(k);
                     if (c.kind() != F16Geometry.Kind.STABILATOR) {
                        return new F16DamageModel.Component(id, HitboxSpec.Kind.CONTROL, 20.0, 20.0, c.part(), k);
                     }
                  }

                  return null;
               }
         }
      }
   }

   private static int control(String object) {
      List<F16Geometry.Control> controls = F16Geometry.CONTROLS;

      for (int k = 0; k < controls.size(); k++) {
         if (controls.get(k).object().equals(object)) {
            return k;
         }
      }

      return -1;
   }

   public static String id(F16Part part) {
      return part.name().toLowerCase(Locale.ROOT);
   }

   public static boolean inEngineBay(Vec3 p) {
      return inside(p, ENGINE_BAY_MIN, ENGINE_BAY_MAX);
   }

   public static boolean inCockpit(Vec3 p) {
      return inside(p, COCKPIT_MIN, COCKPIT_MAX);
   }

   private static boolean inside(Vec3 p, Vec3 lo, Vec3 hi) {
      return p.x() >= lo.x() && p.x() <= hi.x() && p.y() >= lo.y() && p.y() <= hi.y() && p.z() >= lo.z() && p.z() <= hi.z();
   }

   public static String route(String id, Vec3 local) {
      return local != null && ("fuselage".equals(id) || "tail".equals(id)) && inEngineBay(local) ? "engine" : id;
   }

   public static double effective(HitboxSpec.Kind kind, double points, boolean light) {
      if (points > 0.0 && Double.isFinite(points)) {
         return switch (kind) {
            case STRUCTURE -> light ? points * 0.3 : points;
            case ENGINE -> light ? points * 0.8 : points;
            default -> points;
         };
      } else {
         return 0.0;
      }
   }

   public double damage(String id) {
      return this.damage.getOrDefault(id, 0.0);
   }

   public double strength(F16Part part) {
      F16DamageModel.Component c = component(id(part));
      return c != null && c.structural() ? Math.max(0.0, 1.0 - this.damage(c.id()) / c.failure()) : 1.0;
   }

   public boolean tornOff(F16Part part) {
      F16DamageModel.Component c = component(id(part));
      return c != null && c.structural() && this.damage(c.id()) >= c.failure();
   }

   public boolean engineDestroyed() {
      return this.damage("engine") >= 45.0;
   }

   public boolean gearJammed(int leg) {
      return this.damage("gear/" + LEGS.get(leg)) >= 20.0;
   }

   public boolean gearCollapsed(int leg) {
      return this.damage("gear/" + LEGS.get(leg)) >= 50.0;
   }

   public boolean surfaceJammed(int control) {
      F16DamageModel.Component c = component(F16Geometry.CONTROLS.get(control).object());
      return c != null && this.damage(c.id()) >= c.jam();
   }

   public List<F16DamageModel.Effect> hit(String id, double points, double calibreMm) {
      F16DamageModel.Component c = component(id);
      return (List<F16DamageModel.Effect>)(c == null ? new ArrayList<>() : this.add(c, effective(c.kind(), points, Su25DamageModel.light(points, calibreMm))));
   }

   public List<F16DamageModel.Effect> hit(String id, double points) {
      return this.hit(id, points, Double.NaN);
   }

   public List<F16DamageModel.Effect> blast(String id, double points) {
      F16DamageModel.Component c = component(id);
      return (List<F16DamageModel.Effect>)(c == null ? new ArrayList<>() : this.add(c, points > 0.0 && Double.isFinite(points) ? points : 0.0));
   }

   private List<F16DamageModel.Effect> add(F16DamageModel.Component c, double add) {
      ArrayList<F16DamageModel.Effect> out = new ArrayList<>();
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
                  if (c.index() >= 0 && c.jam() < c.failure() && before < c.jam() && after >= c.jam()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.SURFACE_JAMMED, c));
                  }

                  if (c.structural() && after >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.TORN_OFF, c));
                  }
                  break;
               case ENGINE:
                  if (after >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.ENGINE_DESTROYED, c));
                  }
                  break;
               case GEAR:
                  if (before < c.jam() && after >= c.jam()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.GEAR_JAMMED, c));
                  }

                  if (after >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.GEAR_COLLAPSED, c));
                  }
                  break;
               case CONTROL:
                  if (after >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.SURFACE_JAMMED, c));
                  }
            }

            return out;
         }
      } else {
         return out;
      }
   }

   public List<F16DamageModel.Effect> standing() {
      ArrayList<F16DamageModel.Effect> out = new ArrayList<>();

      for (Entry<String, Double> e : this.damage.entrySet()) {
         F16DamageModel.Component c = component(e.getKey());
         if (c != null) {
            double d = e.getValue();
            switch (c.kind()) {
               case STRUCTURE:
                  if (c.index() >= 0 && d >= c.jam()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.SURFACE_JAMMED, c));
                  }

                  if (c.structural() && d >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.TORN_OFF, c));
                  }
                  break;
               case ENGINE:
                  if (d >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.ENGINE_DESTROYED, c));
                  }
                  break;
               case GEAR:
                  if (d >= c.jam()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.GEAR_JAMMED, c));
                  }

                  if (d >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.GEAR_COLLAPSED, c));
                  }
                  break;
               case CONTROL:
                  if (d >= c.failure()) {
                     out.add(new F16DamageModel.Effect(F16DamageModel.Type.SURFACE_JAMMED, c));
                  }
            }
         }
      }

      return out;
   }

   public List<F16Part> wounded() {
      ArrayList<F16Part> out = new ArrayList<>();

      for (F16Part part : F16Part.values()) {
         double s = this.strength(part);
         if (s < 1.0 && s > 0.0) {
            out.add(part);
         }
      }

      return out;
   }

   public int flags() {
      int f = 0;
      if (this.engineDestroyed()) {
         f |= 1;
      }

      for (int i = 0; i < 3; i++) {
         if (this.gearJammed(i)) {
            f |= 1 << 1 + i;
         }

         if (this.gearCollapsed(i)) {
            f |= 1 << 4 + i;
         }
      }

      for (int k = 0; k < F16Geometry.CONTROLS.size(); k++) {
         if (this.surfaceJammed(k)) {
            f |= 1 << 7 + k;
         }
      }

      for (F16Part part : F16Part.values()) {
         if (this.tornOff(part)) {
            f |= 1 << 14 + part.ordinal();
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
         F16DamageModel.Component c = component(e.getKey());
         double v = e.getValue() == null ? 0.0 : e.getValue();
         if (c != null && c.kind() != HitboxSpec.Kind.CANOPY && v > 0.0 && Double.isFinite(v)) {
            this.damage.put(e.getKey(), Math.min(c.failure(), v));
         }
      }
   }

   public record Component(String id, HitboxSpec.Kind kind, double jam, double failure, F16Part part, int index) {
      public boolean structural() {
         return this.kind == HitboxSpec.Kind.STRUCTURE && this.part != null && this.part != F16Part.FUSELAGE;
      }
   }

   public record Effect(F16DamageModel.Type type, F16DamageModel.Component component) {
      public int index() {
         return this.component.index();
      }

      public F16Part part() {
         return this.component.part();
      }
   }

   public static enum Type {
      TORN_OFF,
      ENGINE_DESTROYED,
      GEAR_JAMMED,
      GEAR_COLLAPSED,
      SURFACE_JAMMED;
   }
}
