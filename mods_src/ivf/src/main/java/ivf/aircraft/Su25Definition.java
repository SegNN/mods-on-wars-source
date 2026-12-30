package ivf.aircraft;

import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.escape.K36Ejection;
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
import java.util.Locale;

public final class Su25Definition implements AircraftDefinition {
   public static final String CANOPY = "kabina";
   public static final AnimatedObject CANOPY_HINGE = AnimatedObject.pack(
      "kabina", "/fuselage", new Vec3(-0.5928, 1.61494, 3.81472), new Vec3(-0.07593, -19.35793, 87.89348), 40
   );
   private static final double[] CANOPY_POINTS = new double[]{
      -0.6338,
      1.7925,
      3.1421,
      -0.5867,
      1.4588,
      4.3685,
      -0.5653,
      1.753,
      3.1421,
      -0.5043,
      1.9168,
      4.4839,
      -0.4405,
      1.4044,
      4.3313,
      -0.3175,
      2.346,
      3.6617,
      -0.3175,
      2.346,
      2.9697,
      -0.1994,
      2.226,
      4.687,
      -0.0807,
      2.4547,
      4.1415,
      0.0774,
      2.4547,
      4.1415,
      0.197,
      2.226,
      4.687,
      0.3151,
      2.346,
      2.9697,
      0.3151,
      2.346,
      3.6617,
      0.4447,
      1.5235,
      4.0079,
      0.5019,
      1.8902,
      4.548,
      0.5629,
      1.753,
      3.1421,
      0.5788,
      1.9997,
      3.382,
      0.5843,
      1.4588,
      4.3685,
      0.6314,
      1.6677,
      3.6617,
      0.6314,
      1.7925,
      3.1421
   };
   private static final Vec3 SEAT_CENTRE = new Vec3(0.0, 1.75, 3.75);
   private static final Vec3 SEAT_HALF = new Vec3(0.42, 0.4, 0.6);
   public static final CanopyRule.Spec CANOPY_RULE = new CanopyRule.Spec("kabina", 0, 13.88888888888889, 0.5, 30);
   public static final CrewStation PILOT = CrewStation.seat("pilot", "/fuselage", Su25Points.SEAT)
      .reclined(Math.toDegrees(K36Ejection.RAIL_TILT))
      .protection(2.0);
   public static final List<Vec3> SIGHT_GLASS = List.of(
      new Vec3(0.11359, 1.982849, 4.601347), new Vec3(-0.143408, 1.982849, 4.601347), new Vec3(-0.143408, 1.693891, 4.73), new Vec3(0.11359, 1.693891, 4.73)
   );
   public static final Vec3 SIGHT_EYE = new Vec3(0.0, SIGHT_GLASS.get(0).y() - 0.25 * (SIGHT_GLASS.get(0).y() - SIGHT_GLASS.get(3).y()), Su25Points.SEAT.z());
   public static final Vec3 SIGHT_DESIGN_EYE = SIGHT_EYE.add(new Vec3(0.0, 0.0, 0.2));
   public static final Collimator COLLIMATOR = new Collimator("/fuselage", SIGHT_GLASS, Vec3.Z, SIGHT_EYE, SIGHT_DESIGN_EYE, 5963630);
   public static final Su25Definition INSTANCE = new Su25Definition();
   private final List<HitboxSpec> hitboxes;
   private final List<AircraftDefinition.Station> stations;

   private Su25Definition() {
      ArrayList<HitboxSpec> out = new ArrayList<>();
      ArrayList<Vec3> points = new ArrayList<>();

      for (int i = 0; i < CANOPY_POINTS.length; i += 3) {
         points.add(new Vec3(CANOPY_POINTS[i], CANOPY_POINTS[i + 1], CANOPY_POINTS[i + 2]));
      }

      out.add(
         new HitboxSpec(
            "canopy", HitboxSpec.Kind.CANOPY, "/fuselage", List.of(new ShapeChild("canopy", Vec3.ZERO, Quat.IDENTITY, Hulls.convex(points))), "kabina", -1
         )
      );
      out.add(
         new HitboxSpec(
            "seat/0", HitboxSpec.Kind.SEAT, "/fuselage", List.of(new ShapeChild("seat/0", SEAT_CENTRE, Quat.IDENTITY, new ShapeSpec.Box(SEAT_HALF))), null, 0
         )
      );
      ArrayList<AircraftDefinition.Station> st = new ArrayList<>();

      for (int i = 0; i < Su25Geometry.PYLONS.size(); i++) {
         Su25Geometry.Pylon p = Su25Geometry.PYLONS.get(i);
         String carrier = key(p.part());
         out.add(
            new HitboxSpec(
               "station/" + i,
               HitboxSpec.Kind.STATION,
               carrier,
               List.of(
                  new ShapeChild(
                     "station/" + i, p.centre(), Quat.IDENTITY, new ShapeSpec.Box(new Vec3(p.thickness() / 2.0, p.height() / 2.0, p.length() / 2.0))
                  )
               ),
               null,
               i
            )
         );
         st.add(new AircraftDefinition.Station(Su25Points.PYLONS.get(i), carrier));
      }

      this.hitboxes = List.copyOf(out);
      this.stations = List.copyOf(st);
   }

   public static String key(Su25Part part) {
      return "/" + part.name().toLowerCase(Locale.ROOT);
   }

   @Override
   public String id() {
      return "su25";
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
      } else if (shapeId.equals("canopy")) {
         return null;
      } else {
         int cut = shapeId.indexOf(47);
         String group = cut < 0 ? shapeId : shapeId.substring(0, cut);
         if (group.startsWith("nacelle-")) {
            return new AircraftDefinition.Region(group, HitboxSpec.Kind.ENGINE);
         } else {
            return group.length() == 2 && group.charAt(0) == 'w' && Character.isDigit(group.charAt(1))
               ? new AircraftDefinition.Region(group, HitboxSpec.Kind.CONTROL)
               : new AircraftDefinition.Region(bodyKey.startsWith("/") ? bodyKey.substring(1) : bodyKey, HitboxSpec.Kind.STRUCTURE);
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
      return "ivf:su25_crash";
   }

   @Override
   public List<AircraftDefinition.Station> stations() {
      return this.stations;
   }
}
