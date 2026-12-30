package ivf.aircraft.ah1z;

import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.frame.CanopyRule;
import ivf.aircraft.frame.CrewStation;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.frame.Hulls;
import ivf.aircraft.heli.Ah1zSpec;
import ivf.aircraft.helictl.HelicopterLimits;
import ivf.aircraft.helictl.HelicopterSpec;
import ivf.aircraft.stores.StoreType;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class Ah1zDefinition implements AircraftDefinition, HelicopterSpec {
   public static final String DOOR_FRONT = "hatch1";
   public static final String DOOR_REAR = "hatch2";
   public static final String STICK_FRONT = "richag1";
   public static final String STICK_REAR = "richag";
   public static final String TAIL_ROTOR = "vint";
   public static final String ROTOR = "base_vint";
   public static final AnimatedObject DOOR_FRONT_HINGE = AnimatedObject.pack(
      "hatch1", "/fuselage", Ah1zGeometry.HATCH_FRONT_PIVOT, Ah1zGeometry.HATCH_FRONT_AXIS, 40
   );
   public static final AnimatedObject DOOR_REAR_HINGE = AnimatedObject.pack(
      "hatch2", "/fuselage", Ah1zGeometry.HATCH_REAR_PIVOT, Ah1zGeometry.HATCH_REAR_AXIS, 40
   );
   public static final CrewStation PILOT = CrewStation.seat("pilot", "/fuselage", Ah1zPoints.SEAT_REAR).reclined(15.0);
   public static final CrewStation GUNNER = CrewStation.seat("gunner", "/fuselage", Ah1zPoints.SEAT_FRONT).reclined(5.0);
   public static final int PILOT_STATION = 0;
   public static final int GUNNER_STATION = 1;
   public static final double DOOR_TAXI_SPEED = 4.166666666666667;
   public static final CanopyRule.Spec DOOR_REAR_RULE = new CanopyRule.Spec("hatch2", 0, 4.166666666666667, 0.5, 30);
   public static final CanopyRule.Spec DOOR_FRONT_RULE = new CanopyRule.Spec("hatch1", 1, 4.166666666666667, 0.5, 30);
   private static final Vec3 SEAT_HALF = new Vec3(0.42, 0.5, 0.5);
   public static final Vec3 SEAT_BOX_FRONT = Ah1zPoints.SEAT_FRONT.add(new Vec3(0.05, 0.45, 0.1));
   public static final Vec3 SEAT_BOX_REAR = Ah1zPoints.SEAT_REAR.add(new Vec3(-0.05, 0.45, 0.15));
   public static final Quat TAIL_ROTOR_DISC = Quat.axisAngle(Vec3.Z, -Math.PI / 2);
   public static final Ah1zDefinition INSTANCE = new Ah1zDefinition();
   private final List<HitboxSpec> hitboxes;
   private final List<AircraftDefinition.Station> stations;

   public static Ah1zDefinition.StoreBox storeBox(StoreType type) {
      if (type == Ah1zStores.HELLFIRE_X4) {
         return new Ah1zDefinition.StoreBox(new Vec3(0.22, 0.42, 0.85), new Vec3(0.0, -0.34, 0.02));
      } else if (type == Ah1zStores.HELLFIRE_X2) {
         return new Ah1zDefinition.StoreBox(new Vec3(0.12, 0.24, 0.85), new Vec3(0.0, -0.14, 0.02));
      } else {
         return type == Ah1zStores.AIM9
            ? new Ah1zDefinition.StoreBox(new Vec3(0.07, 0.12, 1.44), new Vec3(-0.14, -0.02, 0.31))
            : new Ah1zDefinition.StoreBox(new Vec3(type.diameter() / 2.0, type.diameter() / 2.0, type.length() / 2.0), type.hang());
      }
   }

   private Ah1zDefinition() {
      ArrayList<HitboxSpec> out = new ArrayList<>();
      String F = "/fuselage";
      out.add(hull("canopy/front", HitboxSpec.Kind.CANOPY, F, Ah1zGeometry.HATCH_FRONT, "hatch1"));
      out.add(hull("canopy/rear", HitboxSpec.Kind.CANOPY, F, Ah1zGeometry.HATCH_REAR, "hatch2"));
      out.add(hull("glazing/front", HitboxSpec.Kind.STRUCTURE, F, Ah1zGeometry.GLAZING_FRONT, null));
      out.add(hull("glazing/rear", HitboxSpec.Kind.STRUCTURE, F, Ah1zGeometry.GLAZING_REAR, null));
      out.add(
         new HitboxSpec(
            "seat/0", HitboxSpec.Kind.SEAT, F, List.of(new ShapeChild("seat/0", SEAT_BOX_REAR, Quat.IDENTITY, new ShapeSpec.Box(SEAT_HALF))), null, 0
         )
      );
      out.add(
         new HitboxSpec(
            "seat/1", HitboxSpec.Kind.SEAT, F, List.of(new ShapeChild("seat/1", SEAT_BOX_FRONT, Quat.IDENTITY, new ShapeSpec.Box(SEAT_HALF))), null, 1
         )
      );
      out.add(hull("turret", HitboxSpec.Kind.STRUCTURE, F, Ah1zGeometry.TURRET, null));
      out.add(
         new HitboxSpec(
            "sensor",
            HitboxSpec.Kind.STRUCTURE,
            F,
            List.of(new ShapeChild("sensor", Ah1zTss.SENSOR, Quat.IDENTITY, new ShapeSpec.Box(new Vec3(0.245, 0.245, 0.245)))),
            null,
            -1
         )
      );
      double band = 0.13202999999999987;
      Vec3 disc = new Vec3(Ah1zGeometry.ROTOR_HUB.x(), 5.143000000000001, Ah1zGeometry.ROTOR_HUB.z());
      out.add(
         new HitboxSpec(
            "rotor",
            HitboxSpec.Kind.ROTOR,
            F,
            List.of(
               new ShapeChild("rotor/disc", disc, Quat.IDENTITY, new ShapeSpec.Cylinder(9.38956, band)),
               new ShapeChild("rotor/hub", Vec3.ZERO, Quat.IDENTITY, Hulls.convex(Ah1zGeometry.points(Ah1zGeometry.HUB)))
            ),
            null,
            -1
         )
      );
      out.add(
         new HitboxSpec(
            "tail_rotor",
            HitboxSpec.Kind.ROTOR,
            "/tail_boom",
            List.of(new ShapeChild("tail_rotor", Ah1zPoints.TAIL_ROTOR_HUB, TAIL_ROTOR_DISC, new ShapeSpec.Cylinder(1.96963, 0.06))),
            null,
            -1
         )
      );
      ArrayList<AircraftDefinition.Station> st = new ArrayList<>();

      for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
         Vec3 p = Ah1zPoints.PYLONS.get(i);
         String carrier = p.x() > 0.0 ? "/wing_left" : "/wing_right";
         Vec3 box = Ah1zPoints.tipStation(i) ? new Vec3(0.05, 0.08, 0.6) : new Vec3(0.12, 0.1, 0.4);
         Vec3 centre = Ah1zPoints.tipStation(i) ? p : p.add(new Vec3(0.0, 0.1, 0.0));
         out.add(
            new HitboxSpec(
               "station/" + i,
               HitboxSpec.Kind.STATION,
               carrier,
               List.of(new ShapeChild("station/" + i, centre, Ah1zLoadout.rotation(i), new ShapeSpec.Box(box))),
               null,
               i
            )
         );
         st.add(new AircraftDefinition.Station(p, carrier));
      }

      this.hitboxes = List.copyOf(out);
      this.stations = List.copyOf(st);
   }

   private static HitboxSpec hull(String id, HitboxSpec.Kind kind, String carrier, double[] points, String animated) {
      return new HitboxSpec(id, kind, carrier, List.of(new ShapeChild(id, Vec3.ZERO, Quat.IDENTITY, Hulls.convex(Ah1zGeometry.points(points)))), animated, -1);
   }

   @Override
   public String id() {
      return "ah1z";
   }

   @Override
   public AircraftDefinition.ControlScheme controlScheme() {
      return AircraftDefinition.ControlScheme.HELICOPTER;
   }

   @Override
   public boolean helmetDisplay() {
      return true;
   }

   @Override
   public int engineCount() {
      return Ah1zSpec.AH1Z.engines();
   }

   @Override
   public int pilotStation() {
      return 0;
   }

   @Override
   public HelicopterLimits limits() {
      return HelicopterLimits.AH1Z;
   }

   @Override
   public HelicopterSpec.Units units() {
      return HelicopterSpec.Units.METRIC;
   }

   @Override
   public double airspeedScale() {
      return 1.0;
   }

   @Override
   public AircraftDefinition.Region classify(String bodyKey, String shapeId) {
      int cut = shapeId.indexOf(47);
      String group = cut < 0 ? shapeId : shapeId.substring(0, cut);
      if (group.equals("canopy")) {
         return null;
      } else if (group.startsWith("nacelle-")) {
         return new AircraftDefinition.Region(group, HitboxSpec.Kind.ENGINE);
      } else {
         return group.startsWith("skid-")
            ? new AircraftDefinition.Region(group, HitboxSpec.Kind.GEAR)
            : new AircraftDefinition.Region(group, HitboxSpec.Kind.STRUCTURE);
      }
   }

   @Override
   public List<HitboxSpec> hitboxes() {
      return this.hitboxes;
   }

   @Override
   public List<AnimatedObject> animatedObjects() {
      return List.of(DOOR_FRONT_HINGE, DOOR_REAR_HINGE);
   }

   @Override
   public CanopyRule.Spec canopy() {
      return null;
   }

   @Override
   public List<CanopyRule.Spec> canopies() {
      return List.of(DOOR_REAR_RULE, DOOR_FRONT_RULE);
   }

   @Override
   public List<CrewStation> crew() {
      return List.of(PILOT, GUNNER);
   }

   @Override
   public String crashDamage() {
      return "ivf:ah1z_crash";
   }

   @Override
   public List<AircraftDefinition.Station> stations() {
      return this.stations;
   }

   @Override
   public HitboxSpec storeHitbox(int station, StoreType type, int rounds, double fuel) {
      AircraftDefinition.Station s = this.stations.get(station);
      Ah1zDefinition.StoreBox box = storeBox(type);
      Quat q = Ah1zLoadout.rotation(station);
      return new HitboxSpec(
         "store/" + station,
         HitboxSpec.Kind.STORE,
         s.carrier(),
         List.of(new ShapeChild("store/" + station, s.point().add(q.rotate(box.centre())), q, new ShapeSpec.Box(box.half()))),
         null,
         station
      );
   }

   public record StoreBox(Vec3 half, Vec3 centre) {
   }
}
