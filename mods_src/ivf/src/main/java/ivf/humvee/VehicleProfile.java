package ivf.humvee;

import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.LedgeAssist;
import ivf.physics.vehicle.WheeledVehicle;
import java.util.List;

public final class VehicleProfile {
   public static final VehicleProfile HUMVEE = new VehicleProfile(
      "humvee",
      HumveePowertrain.HUMVEE,
      4,
      0.52734375,
      0.3538515,
      HumveeSpec.MAX_CENTER_STEERING,
      1.25,
      0.55,
      12.0,
      80.0,
      4500.0,
      20000.0,
      0.85,
      0.55,
      80.0,
      2.3275,
      HumveeSpec.LEDGE_ASSIST,
      List.of(HumveeSpec.FRONT_DIFFERENTIAL, HumveeSpec.REAR_DIFFERENTIAL),
      new double[]{70000.0, 50000.0}
   );
   public static final VehicleProfile M939 = new VehicleProfile(
      "m939",
      HumveePowertrain.M939,
      6,
      M939Spec.RADIUS,
      M939Spec.WIDTH,
      M939Spec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      6.5,
      100.0,
      8000.0,
      16000.0,
      0.85,
      0.55,
      80.0,
      3.43,
      M939Spec.LEDGE,
      List.of(M939Spec.DIFFERENTIAL, M939Spec.DIFFERENTIAL, M939Spec.DIFFERENTIAL),
      new double[]{100000.0, 40000.0, 40000.0}
   );
   public static final VehicleProfile TOYOTA = new VehicleProfile(
      "toyota",
      HumveePowertrain.TOYOTA,
      4,
      0.5,
      0.3125,
      ToyotaSpec.MAX_CENTER_STEERING,
      1.2,
      0.55,
      11.0,
      10.0,
      3000.0,
      5500.0,
      0.85,
      0.55,
      80.0,
      0.6431250000000001,
      HumveeSpec.LEDGE_ASSIST,
      List.of(ToyotaSpec.DIFFERENTIAL, ToyotaSpec.DIFFERENTIAL),
      new double[]{28000.0, 20000.0}
   );
   public static final VehicleProfile TIGR = new VehicleProfile(
      "tigr",
      HumveePowertrain.TIGR,
      4,
      0.6328125,
      0.4246218,
      TigrSpec.MAX_CENTER_STEERING,
      1.3,
      0.55,
      9.0,
      10.0,
      3500.0,
      12000.0,
      0.85,
      0.55,
      80.0,
      1.16375,
      TigrSpec.LEDGE,
      List.of(TigrSpec.DIFFERENTIAL, TigrSpec.DIFFERENTIAL),
      new double[]{45000.0, 38000.0}
   );
   public static final VehicleProfile MAXXPRO = new VehicleProfile(
      "maxxpro",
      HumveePowertrain.MAXXPRO,
      4,
      0.703125,
      0.471802,
      MaxxProSpec.MAX_CENTER_STEERING,
      1.7,
      0.5,
      6.5,
      74.0,
      9800.0,
      34300.0,
      0.85,
      0.55,
      80.0,
      4.41,
      MaxxProSpec.LEDGE,
      List.of(MaxxProSpec.DIFFERENTIAL, MaxxProSpec.DIFFERENTIAL),
      new double[]{135000.0, 116500.0}
   );
   public static final VehicleProfile VARTA = new VehicleProfile(
      "varta",
      HumveePowertrain.MAXXPRO,
      4,
      0.703125,
      0.471802,
      VartaSpec.MAX_CENTER_STEERING,
      1.7,
      0.5,
      6.5,
      75.0,
      10000.0,
      35000.0,
      0.85,
      0.55,
      80.0,
      3.3687500000000004,
      VartaSpec.LEDGE,
      List.of(VartaSpec.DIFFERENTIAL, VartaSpec.DIFFERENTIAL),
      new double[]{135000.0, 116500.0}
   );
   public static final VehicleProfile PITBIKE = new VehicleProfile(
      "pitbike",
      HumveePowertrain.PITBIKE,
      2,
      PitBikeSpec.RADIUS,
      PitBikeSpec.WIDTH,
      0.6,
      0.35,
      0.6,
      8.0,
      1.5,
      120.0,
      450.0,
      0.6,
      0.6,
      0.0,
      0.45937500000000003,
      PitBikeSpec.LEDGE,
      List.of(Differential.OPEN, Differential.OPEN),
      new double[]{0.0, 0.0}
   );
   public static final VehicleProfile SCOUT = new VehicleProfile(
      "scout",
      HumveePowertrain.SCOUT,
      4,
      ScoutSpec.RADIUS,
      ScoutSpec.WIDTH,
      ScoutSpec.MAX_CENTER_STEERING,
      1.3,
      0.55,
      10.0,
      10.0,
      8829.4173275 * ScoutSpec.RADIUS * 0.95,
      16053.48605 * ScoutSpec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.888125,
      new LedgeAssist.Spec(0.5 * ScoutSpec.RADIUS, 1.1, 2.5),
      List.of(ScoutSpec.DIFFERENTIAL, ScoutSpec.DIFFERENTIAL),
      new double[]{21000.0, 16000.0}
   );
   public static final VehicleProfile MERC230 = new VehicleProfile(
      "merc230",
      HumveePowertrain.MERC230,
      4,
      Merc230Spec.RADIUS,
      Merc230Spec.WIDTH,
      Merc230Spec.MAX_CENTER_STEERING,
      1.2,
      0.55,
      11.0,
      10.0,
      8829.4173275 * Merc230Spec.RADIUS * 0.95,
      16053.48605 * Merc230Spec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.520625,
      new LedgeAssist.Spec(0.5 * Merc230Spec.RADIUS, 1.1, 2.5),
      List.of(Merc230Spec.DIFFERENTIAL, Merc230Spec.DIFFERENTIAL),
      new double[]{19000.0, 14000.0},
      true
   );
   public static final VehicleProfile MUSTANG69 = new VehicleProfile(
      "fordmustang69",
      HumveePowertrain.MUSTANG69,
      4,
      MustangSpec.RADIUS,
      MustangSpec.WIDTH,
      MustangSpec.MAX_CENTER_STEERING,
      1.2,
      0.55,
      12.0,
      10.0,
      10895.18815 * MustangSpec.RADIUS * 0.95,
      19809.432999999997 * MustangSpec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.581875,
      new LedgeAssist.Spec(0.5 * MustangSpec.RADIUS, 1.1, 2.5),
      List.of(MustangSpec.DIFFERENTIAL, MustangSpec.DIFFERENTIAL),
      new double[]{28000.0, 18000.0},
      true
   );
   public static final VehicleProfile UAZ469 = new VehicleProfile(
      "uaz469",
      HumveePowertrain.UAZ469,
      4,
      Uaz469Spec.RADIUS,
      Uaz469Spec.WIDTH,
      Uaz469Spec.MAX_CENTER_STEERING,
      1.4,
      0.55,
      10.0,
      10.0,
      8306.23255 * Uaz469Spec.RADIUS * 0.95,
      15102.241 * Uaz469Spec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.888125,
      new LedgeAssist.Spec(0.5 * Uaz469Spec.RADIUS, 1.1, 2.5),
      List.of(Uaz469Spec.DIFFERENTIAL, Uaz469Spec.DIFFERENTIAL),
      new double[]{32000.0, 26000.0}
   );
   public static final VehicleProfile UAZ452 = new VehicleProfile(
      "uaz452",
      HumveePowertrain.UAZ452,
      4,
      Uaz452Spec.RADIUS,
      Uaz452Spec.WIDTH,
      Uaz452Spec.MAX_CENTER_STEERING,
      1.5,
      0.55,
      10.0,
      10.0,
      9034.3763125 * Uaz452Spec.RADIUS * 0.95,
      16426.13875 * Uaz452Spec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.9800000000000001,
      new LedgeAssist.Spec(0.5 * Uaz452Spec.RADIUS, 1.1, 2.5),
      List.of(Uaz452Spec.DIFFERENTIAL, Uaz452Spec.DIFFERENTIAL),
      new double[]{22000.0, 18000.0}
   );
   public static final VehicleProfile VAZ2107 = new VehicleProfile(
      "vaz2107",
      HumveePowertrain.VAZ2107,
      4,
      Vaz2107Spec.RADIUS,
      Vaz2107Spec.WIDTH,
      Vaz2107Spec.MAX_CENTER_STEERING,
      1.2,
      0.55,
      10.0,
      10.0,
      5555.467224999999 * Vaz2107Spec.RADIUS * 0.95,
      10100.8495 * Vaz2107Spec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.581875,
      new LedgeAssist.Spec(0.5 * Vaz2107Spec.RADIUS, 1.1, 2.5),
      List.of(Vaz2107Spec.DIFFERENTIAL, Vaz2107Spec.DIFFERENTIAL),
      new double[]{14000.0, 9500.0},
      true
   );
   public static final VehicleProfile PAZ3205 = new VehicleProfile(
      "paz3205",
      HumveePowertrain.PAZ3205,
      4,
      Paz3205Spec.RADIUS,
      Paz3205Spec.WIDTH,
      Paz3205Spec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      6.5,
      30.0,
      26051.365725 * Paz3205Spec.RADIUS * 0.75,
      47366.1195 * Paz3205Spec.RADIUS * 0.75,
      0.85,
      0.55,
      80.0,
      2.5725000000000002,
      new LedgeAssist.Spec(0.5 * Paz3205Spec.RADIUS, 1.1, 2.5),
      List.of(Paz3205Spec.DIFFERENTIAL, Paz3205Spec.DIFFERENTIAL),
      new double[]{80000.0, 70000.0},
      true
   );
   public static final VehicleProfile GAZELLE = new VehicleProfile(
      "gazelle",
      HumveePowertrain.GAZELLE,
      4,
      GazelleSpec.RADIUS,
      GazelleSpec.WIDTH,
      GazelleSpec.MAX_CENTER_STEERING,
      1.3,
      0.55,
      10.0,
      10.0,
      12944.777999999998 * GazelleSpec.RADIUS * 0.95,
      23535.96 * GazelleSpec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      1.1025,
      new LedgeAssist.Spec(0.5 * GazelleSpec.RADIUS, 1.1, 2.5),
      List.of(GazelleSpec.DIFFERENTIAL, GazelleSpec.DIFFERENTIAL),
      new double[]{24000.0, 16000.0},
      true
   );
   public static final VehicleProfile LANDCRUISER = new VehicleProfile(
      "landcruiser",
      HumveePowertrain.LANDCRUISER,
      4,
      LandCruiserSpec.RADIUS,
      LandCruiserSpec.WIDTH,
      LandCruiserSpec.MAX_CENTER_STEERING,
      1.2,
      0.55,
      10.0,
      10.0,
      12189.665949999999 * LandCruiserSpec.RADIUS * 0.95,
      22163.029 * LandCruiserSpec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.8268750000000001,
      new LedgeAssist.Spec(0.5 * LandCruiserSpec.RADIUS, 1.1, 2.5),
      List.of(LandCruiserSpec.DIFFERENTIAL, LandCruiserSpec.DIFFERENTIAL),
      new double[]{24000.0, 18000.0}
   );
   public static final VehicleProfile SUBURBAN = new VehicleProfile(
      "suburban",
      HumveePowertrain.SUBURBAN,
      4,
      SuburbanSpec.RADIUS,
      SuburbanSpec.WIDTH,
      SuburbanSpec.MAX_CENTER_STEERING,
      1.2,
      0.55,
      10.0,
      10.0,
      13214.460874999999 * SuburbanSpec.RADIUS * 0.95,
      24026.2925 * SuburbanSpec.RADIUS * 0.95,
      0.85,
      0.55,
      80.0,
      0.8575,
      new LedgeAssist.Spec(0.5 * SuburbanSpec.RADIUS, 1.1, 2.5),
      List.of(SuburbanSpec.DIFFERENTIAL, SuburbanSpec.DIFFERENTIAL),
      new double[]{26000.0, 16000.0}
   );
   public static final VehicleProfile QUAD = new VehicleProfile(
      "quad",
      HumveePowertrain.QUAD,
      4,
      QuadSpec.RADIUS,
      QuadSpec.WIDTH,
      QuadSpec.MAX_CENTER_STEERING,
      0.8,
      0.6,
      3.2,
      3.0,
      1887.7801250000002 * QuadSpec.RADIUS * 0.5,
      3432.3275 * QuadSpec.RADIUS * 0.5,
      0.8,
      0.5,
      80.0,
      0.6125,
      new LedgeAssist.Spec(0.5 * QuadSpec.RADIUS, 1.1, 2.5).asAgile(),
      List.of(QuadSpec.DIFFERENTIAL, QuadSpec.DIFFERENTIAL),
      new double[]{4400.0, 4000.0}
   );
   public static final VehicleProfile BRDM2 = new VehicleProfile(
      "brdm2",
      HumveePowertrain.BRDM2,
      4,
      0.664,
      0.468,
      Brdm2Spec.MAX_CENTER_STEERING,
      1.4,
      0.55,
      8.0,
      30.0,
      5000.0,
      18000.0,
      0.85,
      0.55,
      80.0,
      1.8375000000000001,
      Brdm2Spec.LEDGE,
      List.of(Brdm2Spec.DIFFERENTIAL, Brdm2Spec.DIFFERENTIAL),
      new double[]{40000.0, 35000.0}
   );
   public static final VehicleProfile URAL4320 = new VehicleProfile(
      "ural4320",
      HumveePowertrain.URAL4320,
      6,
      0.703125,
      0.471802,
      Ural4320Spec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      6.5,
      80.0,
      8000.0,
      19000.0,
      0.85,
      0.55,
      80.0,
      3.1850000000000005,
      Ural4320Spec.LEDGE,
      List.of(Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL),
      new double[]{90000.0, 40000.0, 40000.0}
   );
   public static final VehicleProfile URAL4320_S60 = new VehicleProfile(
      "ural4320_s60",
      HumveePowertrain.URAL4320,
      6,
      0.703125,
      0.471802,
      Ural4320Spec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      6.5,
      104.0,
      10400.0,
      24800.0,
      0.85,
      0.55,
      80.0,
      3.1850000000000005,
      Ural4320Spec.LEDGE,
      List.of(Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL),
      new double[]{90000.0, 40000.0, 40000.0}
   );
   public static final VehicleProfile BTR80UP = new VehicleProfile(
      "btr80",
      HumveePowertrain.BTR80UP,
      8,
      0.703125,
      0.471802,
      Btr80Spec.MAX_CENTER_STEERING,
      1.8,
      0.5,
      6.5,
      40.0,
      9000.0,
      32000.0,
      0.85,
      0.55,
      80.0,
      3.1850000000000005,
      Btr80Spec.LEDGE,
      List.of(Btr80Spec.DIFFERENTIAL, Btr80Spec.DIFFERENTIAL, Btr80Spec.DIFFERENTIAL, Btr80Spec.DIFFERENTIAL),
      new double[]{50000.0, 50000.0, 50000.0, 50000.0}
   );
   public static final VehicleProfile SPRUTB = new VehicleProfile(
      "sprutb",
      HumveePowertrain.SPRUTB,
      3,
      0.557,
      0.35,
      SprutbSpec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      3.0,
      30.0,
      5000.0,
      14000.0,
      0.9,
      0.6,
      80.0,
      2.1437500000000003,
      SprutbSpec.LEDGE,
      List.of(Differential.OPEN, SprutbSpec.DIFFERENTIAL),
      new double[]{0.0, 60000.0},
      true
   );
   public static final VehicleProfile KAMAZ4350 = new VehicleProfile(
      "kamaz4350",
      HumveePowertrain.KAMAZ4350,
      4,
      0.75,
      0.5,
      Kamaz4350Spec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      6.5,
      80.0,
      8300.0,
      20000.0,
      0.85,
      0.55,
      80.0,
      3.3075000000000006,
      Kamaz4350Spec.LEDGE,
      List.of(Kamaz4350Spec.DIFFERENTIAL, Kamaz4350Spec.DIFFERENTIAL),
      new double[]{90000.0, 80000.0}
   );
   public static final VehicleProfile SCORPION = new VehicleProfile(
      "scorpion",
      HumveePowertrain.SCORPION,
      4,
      0.625,
      0.46875,
      ScorpionSpec.MAX_CENTER_STEERING,
      1.35,
      0.55,
      9.0,
      11.0,
      4000.0,
      13600.0,
      0.85,
      0.55,
      80.0,
      1.3475000000000001,
      ScorpionSpec.LEDGE,
      List.of(ScorpionSpec.DIFFERENTIAL, ScorpionSpec.DIFFERENTIAL),
      new double[]{52000.0, 44000.0}
   );
   public static final VehicleProfile BM21 = new VehicleProfile(
      "bm21",
      HumveePowertrain.BM21,
      6,
      0.78125,
      0.525,
      Bm21Spec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      6.5,
      110.0,
      10400.0,
      26500.0,
      0.85,
      0.55,
      80.0,
      3.6750000000000003,
      Ural4320Spec.LEDGE,
      List.of(Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL),
      new double[]{112500.0, 50000.0, 50000.0}
   );
   public static final VehicleProfile HIMARS = new VehicleProfile(
      "himars",
      HumveePowertrain.HIMARS,
      6,
      0.7375,
      0.49375,
      HimarsSpec.MAX_CENTER_STEERING,
      1.6,
      0.6,
      6.5,
      130.0,
      12400.0,
      31500.0,
      0.85,
      0.55,
      80.0,
      3.98125,
      HimarsSpec.LEDGE,
      List.of(Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL, Ural4320Spec.DIFFERENTIAL),
      new double[]{140000.0, 60000.0, 60000.0}
   );
   public static final double REAR_DRIVE_TRACTION_LIMIT = 0.75;
   private final String id;
   private final HumveePowertrain.Profile powertrain;
   private final int wheelCount;
   private final double wheelRadius;
   private final double wheelWidth;
   private final double maxCenterSteering;
   private final double secondsToLock;
   private final double steeringAuthority;
   private final double steeringSpeedScale;
   private final double fixedBrake;
   private final double parkingBrake;
   private final double pedalBrake;
   private final double dampingRatio;
   private final double fastDampingRatio;
   private final double occupantMass;
   private final double dragCoefficient;
   private final LedgeAssist.Spec ledge;
   private final List<Differential> differentials;
   private final double[] antiRoll;
   private final boolean rearDrive;

   private VehicleProfile(
      String id,
      HumveePowertrain.Profile powertrain,
      int wheelCount,
      double wheelRadius,
      double wheelWidth,
      double maxCenterSteering,
      double secondsToLock,
      double steeringAuthority,
      double steeringSpeedScale,
      double fixedBrake,
      double parkingBrake,
      double pedalBrake,
      double dampingRatio,
      double fastDampingRatio,
      double occupantMass,
      double dragCoefficient,
      LedgeAssist.Spec ledge,
      List<Differential> differentials,
      double[] antiRoll
   ) {
      this(
         id,
         powertrain,
         wheelCount,
         wheelRadius,
         wheelWidth,
         maxCenterSteering,
         secondsToLock,
         steeringAuthority,
         steeringSpeedScale,
         fixedBrake,
         parkingBrake,
         pedalBrake,
         dampingRatio,
         fastDampingRatio,
         occupantMass,
         dragCoefficient,
         ledge,
         differentials,
         antiRoll,
         false
      );
   }

   private VehicleProfile(
      String id,
      HumveePowertrain.Profile powertrain,
      int wheelCount,
      double wheelRadius,
      double wheelWidth,
      double maxCenterSteering,
      double secondsToLock,
      double steeringAuthority,
      double steeringSpeedScale,
      double fixedBrake,
      double parkingBrake,
      double pedalBrake,
      double dampingRatio,
      double fastDampingRatio,
      double occupantMass,
      double dragCoefficient,
      LedgeAssist.Spec ledge,
      List<Differential> differentials,
      double[] antiRoll,
      boolean rearDrive
   ) {
      this.rearDrive = rearDrive;
      this.id = id;
      this.powertrain = powertrain;
      this.wheelCount = wheelCount;
      this.wheelRadius = wheelRadius;
      this.wheelWidth = wheelWidth;
      this.maxCenterSteering = maxCenterSteering;
      this.secondsToLock = secondsToLock;
      this.steeringAuthority = steeringAuthority;
      this.steeringSpeedScale = steeringSpeedScale;
      this.fixedBrake = fixedBrake;
      this.parkingBrake = parkingBrake;
      this.pedalBrake = pedalBrake;
      this.dampingRatio = dampingRatio;
      this.fastDampingRatio = fastDampingRatio;
      this.occupantMass = occupantMass;
      this.dragCoefficient = dragCoefficient;
      this.ledge = ledge;
      this.differentials = List.copyOf(differentials);
      this.antiRoll = (double[])antiRoll.clone();
   }

   public String id() {
      return this.id;
   }

   public SteeringLock lock() {
      String var1 = this.id;

      return switch (var1) {
         case "humvee" -> HumveeSpec.LOCK;
         case "m939" -> M939Spec.LOCK;
         case "toyota" -> ToyotaSpec.LOCK;
         case "tigr" -> TigrSpec.LOCK;
         case "maxxpro" -> MaxxProSpec.LOCK;
         case "scout" -> ScoutSpec.LOCK;
         case "merc230" -> Merc230Spec.LOCK;
         case "fordmustang69" -> MustangSpec.LOCK;
         case "quad" -> QuadSpec.LOCK;
         case "brdm2" -> Brdm2Spec.LOCK;
         case "ural4320", "ural4320_s60" -> Ural4320Spec.LOCK;
         case "btr80" -> Btr80Spec.LOCK;
         case "uaz469" -> Uaz469Spec.LOCK;
         case "uaz452" -> Uaz452Spec.LOCK;
         case "vaz2107" -> Vaz2107Spec.LOCK;
         case "paz3205" -> Paz3205Spec.LOCK;
         case "gazelle" -> GazelleSpec.LOCK;
         case "landcruiser" -> LandCruiserSpec.LOCK;
         case "suburban" -> SuburbanSpec.LOCK;
         case "varta" -> VartaSpec.LOCK;
         case "sprutb" -> SprutbSpec.LOCK;
         case "kamaz4350" -> Kamaz4350Spec.LOCK;
         case "scorpion" -> ScorpionSpec.LOCK;
         case "bm21" -> Bm21Spec.LOCK;
         case "himars" -> HimarsSpec.LOCK;
         default -> null;
      };
   }

   public boolean rearDrive() {
      return this.rearDrive;
   }

   public int drivenWheels() {
      return this.rearDrive ? 2 : this.wheelCount;
   }

   public HumveePowertrain.Profile powertrain() {
      return this.powertrain;
   }

   public int wheelCount() {
      return this.wheelCount;
   }

   public double wheelRadius() {
      return this.wheelRadius;
   }

   public double wheelWidth() {
      return this.wheelWidth;
   }

   public double maxCenterSteering() {
      return this.maxCenterSteering;
   }

   public double secondsToLock() {
      return this.secondsToLock;
   }

   public double steeringAuthority(double speed, double axleLimit) {
      return Math.min(axleLimit, Math.max(this.steeringAuthority, axleLimit) / (1.0 + Math.pow(Math.abs(speed) / this.steeringSpeedScale, 2.0)));
   }

   public double fixedBrake() {
      return this.fixedBrake;
   }

   public double parkingBrake() {
      return this.parkingBrake;
   }

   public double pedalBrake() {
      return this.pedalBrake;
   }

   public double dampingRatio() {
      return this.dampingRatio;
   }

   public double fastDampingRatio() {
      return this.fastDampingRatio;
   }

   public double occupantMass() {
      return this.occupantMass;
   }

   public double dragCoefficient() {
      return this.dragCoefficient;
   }

   public LedgeAssist.Spec ledge() {
      return this.ledge;
   }

   public void configureDriveline(WheeledVehicle car) {
      if (this.differentials.size() == 2) {
         car.setDifferentials(this.differentials.get(0), this.differentials.get(1));
      } else {
         car.setDifferentials(this.differentials);
      }

      if (this.antiRoll.length == 2) {
         car.setAntiRollBars(this.antiRoll[0], this.antiRoll[1]);
      } else {
         car.setAntiRollBarsPerAxle(this.antiRoll);
      }

      if (this.rearDrive) {
         double[] shares = new double[car.axleCount()];
         shares[shares.length - 1] = 1.0;
         car.setAxleDriveShares(shares);
         car.setTractionLimit(0.75);
      }
   }
}
