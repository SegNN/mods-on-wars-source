package ivf.aircraft.mi8;

import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.heli.Airfoil;
import ivf.aircraft.heli.DrivetrainData;
import ivf.aircraft.heli.FuselageData;
import ivf.aircraft.heli.HelicopterData;
import ivf.aircraft.heli.LiftingSurface;
import ivf.aircraft.heli.RotorData;
import ivf.aircraft.heli.TailRotorData;
import ivf.aircraft.heli.TurboshaftData;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Vec3;
import java.util.List;

public final class Mi8Spec {
   private static final double D = Math.PI / 180.0;
   private static final double S = 1.2165335838421794;
   public static final double EMPTY_MASS = 7055.0;
   public static final double MAX_TAKEOFF_MASS = 13000.0;
   public static final double NORMAL_TAKEOFF_MASS = 11100.0;
   public static final Vec3 EMPTY_CENTRE = emptyCentre();
   public static final Airfoil AIRFOIL = new Airfoil(
      5.7, 0.0095, 0.4, new double[]{0.0, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8}, new double[]{1.45, 1.4, 1.3, 1.15, 1.0, 0.88, 0.75}, 0.76, 0.2, 0.7, 0.8
   );
   public static final RotorData ROTOR = rotor(rotor(0.0).naturalPhase(1.225));
   public static final TailRotorData TAIL = new TailRotorData(
      3,
      1.954,
      0.26,
      0.0,
      0.97,
      5.854166666666667,
      arm(Mi8Points.TAIL_ROTOR_HUB),
      new Vec3(1.0, 0.0, 0.0),
      -0.12217304763960307,
      0.3665191429188092,
      5.7,
      0.009,
      0.4,
      0.15,
      1.15,
      40.0,
      0.1
   );
   public static final double FLAT_RATED_TO = 2500.0;
   public static final TurboshaftData TV3_117VM = new TurboshaftData(
      "TV3-117VM",
      1250000.0,
      1471000.0,
      1618000.0,
      0.55,
      0.7,
      1.03,
      0.15,
      0.018,
      0.5,
      0.12,
      0.2,
      10.0,
      0.02,
      0.108,
      295.0,
      Atmosphere.pressure(2500.0) / 101325.0 / Math.sqrt(Atmosphere.temperature(2500.0) / 288.15)
   );
   public static final DrivetrainData DRIVETRAIN = new DrivetrainData(2800000.0, 1618000.0, 0.97, 60000.0, 10.0, 4.0, 0.01, 0.1, 30000.0);
   public static final double DATUM_PITCH = 0.06981317007977318;
   public static final double STABILISER = 0.03490658503988659;
   public static final FuselageData FUSELAGE = new FuselageData(new Vec3(0.0, -0.2, 0.5), new Vec3(32.0, 38.0, 3.2), 45.0, 50.0, 0.06981317007977318);
   private static final Vec3 UP = new Vec3(0.0, Math.cos(0.06981317007977318), -Math.sin(0.06981317007977318));
   private static final Vec3 FORWARD = new Vec3(0.0, Math.sin(0.06981317007977318), Math.cos(0.06981317007977318));
   private static final Vec3 LEFT = new Vec3(1.0, 0.0, 0.0);
   public static final List<LiftingSurface> SURFACES = List.of(
      new LiftingSurface("stabiliser left", arm(new Vec3(1.1, 2.8, -13.8)), UP, FORWARD, 1.0, 3.0, 3.4, 0.03490658503988659, 1.0, 0.012, 0.8),
      new LiftingSurface("stabiliser right", arm(new Vec3(-1.1, 2.8, -13.8)), UP, FORWARD, 1.0, 3.0, 3.4, 0.03490658503988659, 1.0, 0.012, 0.8),
      new LiftingSurface("fin", arm(new Vec3(0.15, 3.8, -16.0)), LEFT, FORWARD, 2.2, 1.5, 2.6, 0.0, 1.0, 0.012, 0.85)
   );
   public static final HelicopterData MI8 = new HelicopterData(
      "Mi-8AMT", ROTOR, TAIL, TV3_117VM, 2, DRIVETRAIN, FUSELAGE, SURFACES, 7055.0, 13000.0, new Vec3(95000.0, 88000.0, 13500.0), new Vec3(1.4, 1.6, 1.0), 1.0
   );

   private Mi8Spec() {
   }

   private static Vec3 emptyCentre() {
      double m = 0.0;
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      for (Mi8MassModel.BodyParts b : Mi8MassModel.bodies().values()) {
         MassProperties p = b.mass();
         m += p.mass();
         x += p.mass() * p.center().x();
         y += p.mass() * p.center().y();
         z += p.mass() * p.center().z();
      }

      return new Vec3(x / m, y / m, z / m);
   }

   static Vec3 arm(Vec3 model) {
      return model.subtract(EMPTY_CENTRE).multiply(0.8220077220077221);
   }

   private static RotorData rotor(double phase) {
      return new RotorData(
         5,
         10.645,
         0.52,
         2.02255,
         -0.08726646259971647,
         0.97,
         5070.0,
         26500.0,
         1.02,
         20.106192982974676,
         true,
         arm(Mi8Points.ROTOR_HUB),
         0.008726646259971648,
         Math.PI / 180.0,
         0.24434609527920614,
         0.12217304763960307,
         0.10471975511965978,
         phase,
         1.15,
         AIRFOIL
      );
   }
}
