package ivf.aircraft.heli;

import ivf.physics.math.Vec3;
import java.util.List;

public final class Ah1zSpec {
   private static final double D = Math.PI / 180.0;
   public static final double EMPTY_MASS = 5580.0;
   public static final double MAX_TAKEOFF_MASS = 8390.0;
   public static final double MISSION_MASS = 7300.0;
   public static final double INTERNAL_FUEL = 1220.0;
   public static final Airfoil AIRFOIL = new Airfoil(
      5.9, 0.0085, 0.38, new double[]{0.0, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8}, new double[]{1.6, 1.55, 1.45, 1.3, 1.15, 1.0, 0.85}, 0.84, 0.2, 0.7, 0.8
   );
   public static final RotorData ROTOR = rotor(rotor(0.0).naturalPhase(1.225));
   public static final TailRotorData TAIL = new TailRotorData(
      4,
      1.47,
      0.254,
      0.0,
      0.97,
      4.76382142587986,
      new Vec3(0.3, 1.95, -9.0),
      new Vec3(-1.0, 0.0, 0.0),
      -0.13962634015954636,
      0.4537856055185257,
      5.7,
      0.009,
      0.4,
      0.15,
      1.15,
      20.0,
      0.08
   );
   public static final TurboshaftData T700_401C = new TurboshaftData(
      "T700-GE-401C", 1239353.4000000001, 1342260.0, 1446658.0, 0.55, 0.65, 1.03, 0.15, 0.026, 0.4, 0.15, 0.25, 8.0, 0.0145, 0.0898, 207.0
   );
   public static final DrivetrainData DRIVETRAIN = new DrivetrainData(2500000.0, 1450000.0, 0.97, 45000.0, 10.0, 4.0, 0.01, 0.1, 10000.0);
   public static final FuselageData FUSELAGE = new FuselageData(new Vec3(0.0, -0.1, 0.4), new Vec3(9.5, 9.0, 1.85), 12.0, 14.0);
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
   private static final Vec3 FORWARD = new Vec3(0.0, 0.0, 1.0);
   private static final Vec3 RIGHT = new Vec3(-1.0, 0.0, 0.0);
   public static final List<LiftingSurface> SURFACES = List.of(
      new LiftingSurface("wing left", new Vec3(1.45, -0.25, 0.5), UP, FORWARD, 1.8, 4.0, 3.8, 0.12217304763960307, 1.2, 0.012, 0.8),
      new LiftingSurface("wing right", new Vec3(-1.45, -0.25, 0.5), UP, FORWARD, 1.8, 4.0, 3.8, 0.12217304763960307, 1.2, 0.012, 0.8),
      new LiftingSurface("stabiliser left", new Vec3(0.75, 0.1, -6.9), UP, FORWARD, 0.85, 3.0, 3.4, -Math.PI / 180.0, 1.0, 0.012, 0.8),
      new LiftingSurface("stabiliser right", new Vec3(-0.75, 0.1, -6.9), UP, FORWARD, 0.85, 3.0, 3.4, -Math.PI / 180.0, 1.0, 0.012, 0.8),
      new LiftingSurface("fin", new Vec3(0.0, 1.35, -8.6), RIGHT, FORWARD, 2.3, 1.5, 2.6, 0.06981317007977318, 1.0, 0.012, 0.85)
   );
   public static final HelicopterData AH1Z = new HelicopterData(
      "AH-1Z", ROTOR, TAIL, T700_401C, 2, DRIVETRAIN, FUSELAGE, SURFACES, 5580.0, 8390.0, new Vec3(24000.0, 21000.0, 5600.0), new Vec3(1.0, 1.3, 1.0), 4.0
   );

   private Ah1zSpec() {
   }

   private static RotorData rotor(double phase) {
      return new RotorData(
         4,
         7.315,
         0.533,
         1.6093000000000002,
         -Math.PI / 18,
         0.97,
         2100.0,
         8700.0,
         1.05,
         Math.PI * 10,
         false,
         new Vec3(0.0, 2.2, 0.1),
         0.06981317007977318,
         0.008726646259971648,
         Math.PI / 10,
         0.22689280275926285,
         0.13962634015954636,
         phase,
         1.12,
         AIRFOIL
      );
   }
}
