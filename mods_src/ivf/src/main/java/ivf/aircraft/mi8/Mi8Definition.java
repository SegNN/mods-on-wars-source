package ivf.aircraft.mi8;

import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.frame.CanopyRule;
import ivf.aircraft.frame.CrewStation;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.frame.Hulls;
import ivf.aircraft.helictl.HelicopterLimits;
import ivf.aircraft.helictl.HelicopterSpec;
import ivf.aircraft.stores.StoreType;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class Mi8Definition implements AircraftDefinition, HelicopterSpec {
   public static final String ROTOR = "vint";
   public static final String TAIL_ROTOR = "vint2";
   public static final String STICK_RIGHT = "lever";
   public static final String STICK_LEFT = "lever2";
   public static final CrewStation COMMANDER = CrewStation.seat("commander", "/fuselage", Mi8Points.SEAT_LEFT).reclined(8.0);
   public static final CrewStation COPILOT = CrewStation.seat("copilot", "/fuselage", Mi8Points.SEAT_RIGHT).reclined(8.0);
   public static final CrewStation ENGINEER = CrewStation.seat("engineer", "/fuselage", Mi8Points.SEAT_ENGINEER);
   public static final int COMMANDER_STATION = 0;
   public static final int COPILOT_STATION = 1;
   public static final int ENGINEER_STATION = 2;
   public static final int TROOPS = 3;
   public static final HelicopterLimits LIMITS = new HelicopterLimits(92.0, 106.0, 100.0, 115.0, 880.0, 940.0, 210.0, 5.0, 15.0, 20.0, 1500.0);
   public static final Quat TAIL_ROTOR_DISC = Quat.axisAngle(Vec3.Z, -Math.PI / 2);
   private static final Vec3 SEAT_HALF = new Vec3(0.3, 0.5, 0.3);
   public static final String DOOR_LEFT = "door";
   public static final String DOOR_RIGHT = "door2";
   public static final String CLAMSHELL_LEFT = "zaddoor";
   public static final String CLAMSHELL_RIGHT = "zaddoor2";
   public static final AnimatedObject DOOR_LEFT_RAIL = AnimatedObject.sliding("door", "/fuselage", new Vec3(0.17, 0.0, -1.55), 1.5);
   public static final AnimatedObject DOOR_RIGHT_RAIL = AnimatedObject.sliding("door2", "/fuselage", new Vec3(-0.17, 0.0, -1.55), 1.5);
   public static final AnimatedObject CLAMSHELL_LEFT_HINGE = new AnimatedObject(
      "zaddoor", "/fuselage", new Vec3(1.55, 1.6, -3.45), new Vec3(0.0, -1.0, 0.0), Math.toRadians(100.0), 3.5
   );
   public static final AnimatedObject CLAMSHELL_RIGHT_HINGE = new AnimatedObject(
      "zaddoor2", "/fuselage", new Vec3(-1.55, 1.6, -3.45), new Vec3(0.0, 1.0, 0.0), Math.toRadians(100.0), 3.5
   );
   public static final double DOOR_FLIGHT_SPEED = 41.666666666666664;
   public static final double CLAMSHELL_TAXI_SPEED = 2.7777777777777777;
   public static final CanopyRule.Spec DOOR_LEFT_RULE = new CanopyRule.Spec("door", 2, 41.666666666666664, 0.5, 40, true, true, false);
   public static final CanopyRule.Spec DOOR_RIGHT_RULE = new CanopyRule.Spec("door2", -1, 41.666666666666664, 0.5, 0, true, false, false);
   public static final CanopyRule.Spec CLAMSHELL_LEFT_RULE = new CanopyRule.Spec("zaddoor", -1, 2.7777777777777777, 0.5, 0, false, false, false);
   public static final CanopyRule.Spec CLAMSHELL_RIGHT_RULE = new CanopyRule.Spec("zaddoor2", -1, 2.7777777777777777, 0.5, 0, false, false, false);
   public static final Mi8Definition INSTANCE = new Mi8Definition(Mi8Variant.AMT);
   public static final Mi8Definition AMTSH = new Mi8Definition(Mi8Variant.AMTSH);
   private final List<HitboxSpec> hitboxes;
   private final List<CrewStation> crew;
   private final List<AircraftDefinition.Station> stations;
   private final Mi8Variant variant;

   public static Mi8Definition of(Mi8Variant variant) {
      return variant == Mi8Variant.AMTSH ? AMTSH : INSTANCE;
   }

   private Mi8Definition(Mi8Variant variant) {
      this.variant = variant;
      ArrayList<CrewStation> seats = new ArrayList<>(List.of(COMMANDER, COPILOT, ENGINEER));

      for (int i = 0; i < Mi8Points.TROOP_SEATS.size(); i++) {
         Vec3 p = Mi8Points.TROOP_SEATS.get(i);
         Vec3 facing = p.x() > 0.0 ? new Vec3(-1.0, 0.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
         seats.add(new CrewStation("troop" + (i + 1), "/fuselage", p, Vec3.Y, facing, 0.0, 0.0, Double.NaN));
      }

      this.crew = List.copyOf(seats);
      ArrayList<HitboxSpec> out = new ArrayList<>();
      String F = "/fuselage";

      for (int i = 0; i < this.crew.size(); i++) {
         out.add(
            new HitboxSpec(
               "seat/" + i,
               HitboxSpec.Kind.SEAT,
               F,
               List.of(new ShapeChild("seat/" + i, this.crew.get(i).seat().add(new Vec3(0.0, 0.45, 0.0)), Quat.IDENTITY, new ShapeSpec.Box(SEAT_HALF))),
               null,
               i
            )
         );
      }

      out.add(box("canopy/door", F, new Vec3(1.36, 1.16, 1.18), new Vec3(1.64, 2.92, 2.78), "door"));
      out.add(box("canopy/door2", F, new Vec3(-1.64, 1.16, 1.18), new Vec3(-1.36, 2.92, 2.78), "door2"));
      out.add(box("canopy/clamshell_left", F, new Vec3(0.0, 0.65, -6.38), new Vec3(1.55, 2.6, -3.6), "zaddoor"));
      out.add(box("canopy/clamshell_right", F, new Vec3(-1.55, 0.65, -6.38), new Vec3(0.0, 2.6, -3.6), "zaddoor2"));
      double band = 0.9664999999999999;
      Vec3 disc = new Vec3(Mi8Geometry.ROTOR_HUB.x(), 5.0655, Mi8Geometry.ROTOR_HUB.z());
      out.add(
         new HitboxSpec(
            "rotor",
            HitboxSpec.Kind.ROTOR,
            F,
            List.of(
               new ShapeChild("rotor/disc", disc, Quat.IDENTITY, new ShapeSpec.Cylinder(12.95, band)),
               new ShapeChild("rotor/hub", Vec3.ZERO, Quat.IDENTITY, Hulls.convex(Mi8Geometry.points(Mi8Geometry.HUB)))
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
            List.of(new ShapeChild("tail_rotor", Mi8Points.TAIL_ROTOR_HUB, TAIL_ROTOR_DISC, new ShapeSpec.Cylinder(2.374, 0.08))),
            null,
            -1
         )
      );
      ArrayList<AircraftDefinition.Station> st = new ArrayList<>();

      for (int i = 0; i < variant.stations(); i++) {
         Vec3 p = variant.pylons().get(i);
         st.add(new AircraftDefinition.Station(p, F));
         out.add(
            new HitboxSpec(
               "station/" + i,
               HitboxSpec.Kind.STATION,
               F,
               List.of(new ShapeChild("station/" + i, p.add(new Vec3(0.0, 0.28, 0.0)), Quat.IDENTITY, new ShapeSpec.Box(Mi8Points.HOLDER_HALF))),
               null,
               i
            )
         );
      }

      this.stations = List.copyOf(st);
      this.hitboxes = List.copyOf(out);
   }

   public Mi8Variant variant() {
      return this.variant;
   }

   @Override
   public List<AircraftDefinition.Station> stations() {
      return this.stations;
   }

   @Override
   public HitboxSpec storeHitbox(int station, StoreType type, int rounds, double fuel) {
      return this.storeHitbox(station, type.length(), type.diameter(), Mi8Stores.centre(type, rounds, fuel));
   }

   private static HitboxSpec box(String id, String carrier, Vec3 min, Vec3 max, String animated) {
      return new HitboxSpec(
         id,
         HitboxSpec.Kind.CANOPY,
         carrier,
         List.of(new ShapeChild(id, min.add(max).multiply(0.5), Quat.IDENTITY, new ShapeSpec.Box(max.subtract(min).multiply(0.5)))),
         animated,
         -1
      );
   }

   @Override
   public List<AnimatedObject> animatedObjects() {
      return List.of(DOOR_LEFT_RAIL, DOOR_RIGHT_RAIL, CLAMSHELL_LEFT_HINGE, CLAMSHELL_RIGHT_HINGE);
   }

   @Override
   public List<CanopyRule.Spec> canopies() {
      return List.of(DOOR_LEFT_RULE, DOOR_RIGHT_RULE, CLAMSHELL_LEFT_RULE, CLAMSHELL_RIGHT_RULE);
   }

   @Override
   public String id() {
      return "mi8";
   }

   @Override
   public AircraftDefinition.ControlScheme controlScheme() {
      return AircraftDefinition.ControlScheme.HELICOPTER;
   }

   @Override
   public int engineCount() {
      return Mi8Spec.MI8.engines();
   }

   @Override
   public int pilotStation() {
      return 0;
   }

   @Override
   public HelicopterLimits limits() {
      return LIMITS;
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
      if (group.startsWith("engine-")) {
         return new AircraftDefinition.Region(group, HitboxSpec.Kind.ENGINE);
      } else {
         return !group.startsWith("gear-") && !group.startsWith("wheel-")
            ? new AircraftDefinition.Region(group, HitboxSpec.Kind.STRUCTURE)
            : new AircraftDefinition.Region(group, HitboxSpec.Kind.GEAR);
      }
   }

   @Override
   public List<HitboxSpec> hitboxes() {
      return this.hitboxes;
   }

   @Override
   public List<CrewStation> crew() {
      return this.crew;
   }

   @Override
   public String crashDamage() {
      return "ivf:mi8_crash";
   }
}
