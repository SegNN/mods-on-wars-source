package ivf.aircraft.f16;

import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.frame.CanopyRule;
import ivf.aircraft.frame.Collimator;
import ivf.aircraft.frame.CrewStation;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.frame.Hulls;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class F16Definition implements AircraftDefinition {
   public static final String CANOPY = "canopy";
   public static final Vec3 CANOPY_PIVOT = new Vec3(0.0, 2.95, 4.9);
   public static final double CANOPY_OPEN = Math.toRadians(32.0);
   public static final double CANOPY_SECONDS = 6.0;
   public static final AnimatedObject CANOPY_HINGE = new AnimatedObject("canopy", "/fuselage", CANOPY_PIVOT, new Vec3(-1.0, 0.0, 0.0), CANOPY_OPEN, 6.0);
   private static final double[] CANOPY_POINTS = new double[]{
      -0.5839,
      3.1682,
      4.8695,
      -0.5822,
      2.9954,
      5.1773,
      -0.4704,
      2.8457,
      7.7843,
      -0.3453,
      2.8086,
      7.26,
      -0.3302,
      3.5704,
      6.4233,
      -0.236,
      3.6897,
      5.1391,
      -0.2097,
      3.7719,
      5.7423,
      -0.2093,
      2.9748,
      7.88,
      -0.2093,
      3.4587,
      7.1888,
      -0.2093,
      3.7457,
      6.4959,
      0.2093,
      3.7457,
      6.4959,
      0.236,
      3.6897,
      5.1391,
      0.3302,
      3.5704,
      6.4233,
      0.3453,
      2.8086,
      7.26,
      0.3466,
      3.0199,
      7.8011,
      0.4704,
      2.8457,
      7.7843,
      0.4978,
      3.2911,
      4.8695,
      0.5303,
      3.1307,
      4.8635,
      0.585,
      2.9973,
      5.209,
      0.6309,
      3.0294,
      5.2141
   };
   private static final Vec3 SEAT_CENTRE = new Vec3(0.0, 2.85, 6.25);
   private static final Vec3 SEAT_HALF = new Vec3(0.5, 0.45, 0.75);
   public static final CanopyRule.Spec CANOPY_RULE = new CanopyRule.Spec("canopy", 0, 13.88888888888889, 0.5, 30);
   public static final double SEAT_RECLINE = 30.0;
   public static final CrewStation PILOT = CrewStation.seat("pilot", "/fuselage", F16Points.SEAT).reclined(30.0).protection(3.0);
   public static final double SEATED_FEET = -0.67;
   public static final Vec3 EYE = F16Points.SEAT.add(new Vec3(0.0, 1.225, 0.17));
   public static final List<Vec3> HUD_GLASS = List.of(
      new Vec3(0.105, 3.565, 6.852), new Vec3(-0.105, 3.565, 6.852), new Vec3(-0.105, 3.386, 6.842), new Vec3(0.105, 3.386, 6.842)
   );
   public static final Vec3 SIGHT_EYE = EYE;
   public static final Vec3 SIGHT_DESIGN_EYE = EYE.add(new Vec3(0.0, 0.0, 0.2));
   public static final Collimator COLLIMATOR = new Collimator("/fuselage", HUD_GLASS, Vec3.Z, SIGHT_EYE, SIGHT_DESIGN_EYE, 5963630);
   private static final double[][] PYLON_BOXES = new double[][]{
      {5.559, 5.756, 2.299, 2.57, -2.091, 0.948},
      {4.688, 4.894, 1.87, 2.458, -1.588, 1.26},
      {3.628, 3.731, 1.829, 2.417, -0.989, 2.047},
      {2.163, 2.269, 1.881, 2.5, -1.183, 2.15},
      {-0.15, 0.15, 1.15, 1.35, -0.5, 1.5},
      {-2.269, -2.163, 1.881, 2.5, -1.183, 2.15},
      {-3.731, -3.628, 1.828, 2.417, -0.989, 2.047},
      {-4.894, -4.688, 1.87, 2.458, -1.588, 1.26},
      {-5.756, -5.559, 2.299, 2.57, -2.091, 0.948}
   };
   public static final F16Definition INSTANCE = new F16Definition();
   private final List<HitboxSpec> hitboxes;
   private final List<AircraftDefinition.Station> stations;

   private F16Definition() {
      ArrayList<HitboxSpec> out = new ArrayList<>();
      ArrayList<Vec3> points = new ArrayList<>();

      for (int i = 0; i < CANOPY_POINTS.length; i += 3) {
         points.add(new Vec3(CANOPY_POINTS[i], CANOPY_POINTS[i + 1], CANOPY_POINTS[i + 2]));
      }

      out.add(
         new HitboxSpec(
            "canopy", HitboxSpec.Kind.CANOPY, "/fuselage", List.of(new ShapeChild("canopy", Vec3.ZERO, Quat.IDENTITY, Hulls.convex(points))), "canopy", -1
         )
      );
      out.add(
         new HitboxSpec(
            "seat/0", HitboxSpec.Kind.SEAT, "/fuselage", List.of(new ShapeChild("seat/0", SEAT_CENTRE, Quat.IDENTITY, new ShapeSpec.Box(SEAT_HALF))), null, 0
         )
      );
      ArrayList<AircraftDefinition.Station> st = new ArrayList<>();

      for (int i = 0; i < F16Points.PYLONS.size(); i++) {
         double[] b = PYLON_BOXES[i];
         String carrier = (i == 4 ? F16Part.FUSELAGE : F16Part.forObject("pylon_" + (i + 1))).key();
         Vec3 centre = new Vec3((b[0] + b[1]) / 2.0, (b[2] + b[3]) / 2.0, (b[4] + b[5]) / 2.0);
         Vec3 half = new Vec3((b[1] - b[0]) / 2.0, (b[3] - b[2]) / 2.0, (b[5] - b[4]) / 2.0);
         out.add(
            new HitboxSpec(
               "station/" + i,
               HitboxSpec.Kind.STATION,
               carrier,
               List.of(new ShapeChild("station/" + i, centre, Quat.IDENTITY, new ShapeSpec.Box(half))),
               null,
               i
            )
         );
         st.add(new AircraftDefinition.Station(F16Points.PYLONS.get(i), carrier));
      }

      this.hitboxes = List.copyOf(out);
      this.stations = List.copyOf(st);
   }

   @Override
   public String id() {
      return "f16";
   }

   @Override
   public double airspeedScale() {
      return 4.0;
   }

   @Override
   public AircraftDefinition.Region classify(String bodyKey, String shapeId) {
      if (bodyKey.startsWith("/gear/")) {
         int end = bodyKey.indexOf(47, 6);
         return new AircraftDefinition.Region(end < 0 ? bodyKey.substring(1) : bodyKey.substring(1, end), HitboxSpec.Kind.GEAR);
      } else {
         int cut = shapeId.indexOf(47);
         String group = (cut < 0 ? shapeId : shapeId.substring(0, cut)).replace('-', '_');
         if (group.equals("canopy")) {
            return null;
         } else if (group.startsWith("flaperon_") || group.equals("rudder") || group.startsWith("lef_") || group.startsWith("speedbrake")) {
            return new AircraftDefinition.Region(group, HitboxSpec.Kind.CONTROL);
         } else if (!group.equals("engine") && !group.equals("nozzle")) {
            String body = bodyKey.startsWith("/") ? bodyKey.substring(1) : bodyKey;
            return new AircraftDefinition.Region(body, HitboxSpec.Kind.STRUCTURE);
         } else {
            return new AircraftDefinition.Region("engine", HitboxSpec.Kind.ENGINE);
         }
      }
   }

   @Override
   public List<HitboxSpec> hitboxes() {
      return this.hitboxes;
   }

   @Override
   public List<AnimatedObject> animatedObjects() {
      return List.of(CANOPY_HINGE);
   }

   @Override
   public CanopyRule.Spec canopy() {
      return CANOPY_RULE;
   }

   @Override
   public List<CrewStation> crew() {
      return List.of(PILOT);
   }

   @Override
   public Collimator collimator() {
      return COLLIMATOR;
   }

   @Override
   public String crashDamage() {
      return "ivf:f16_crash";
   }

   @Override
   public List<AircraftDefinition.Station> stations() {
      return this.stations;
   }
}
