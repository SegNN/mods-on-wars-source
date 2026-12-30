package ivf.aircraft.gear;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.Su25Points;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassElement;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.List;

public final class StandInAirframe implements AirframeMounts {
   public static final double EMPTY = 9500.0;
   public static final double NORMAL_TAKEOFF = 14600.0;
   public static final double MAX_TAKEOFF = 17600.0;
   public static final double MAX_LANDING = 13300.0;
   public static final Vec3 CENTER_OF_MASS = new Vec3(0.0, 1.194, -0.643);
   private static final double SPAN = 14.36;
   private static final double LENGTH = 15.33;
   private final PhysicsWorld world;
   private final BodyHandle body;
   private final List<BodyHandle> bodies;

   private StandInAirframe(PhysicsWorld world, BodyHandle body) {
      this.world = world;
      this.body = body;
      this.bodies = List.of(body);
   }

   public static StandInAirframe spawn(PhysicsWorld world, String id, double mass, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega) {
      double own = mass - Su25Gear.mass();
      if (!(own > 1000.0)) {
         throw new IllegalArgumentException("Stand-in mass");
      } else {
         double roll = mass * Math.pow(1.795, 2.0);
         double pitch = mass * Math.pow(2.9127, 2.0);
         double yaw = Math.min(mass * Math.pow(3.4885749999999995, 2.0), 0.97 * (roll + pitch));
         List<ShapeChild> shapes = List.of(
            new ShapeChild("fuselage", new Vec3(0.0, 1.0, -0.4), Quat.IDENTITY, new ShapeSpec.Box(new Vec3(0.9, 1.0, 9.6))),
            new ShapeChild("wing", new Vec3(0.0, 1.5, -1.4), Quat.IDENTITY, new ShapeSpec.Box(new Vec3(9.1, 0.18, 1.9))),
            new ShapeChild("fin", new Vec3(0.0, 3.3, -8.0), Quat.IDENTITY, new ShapeSpec.Box(new Vec3(0.1, 1.2, 0.9)))
         );
         List<MassElement> elements = List.of(
            new MassElement("fuselage", own - 2.0, CENTER_OF_MASS, Quat.IDENTITY, Mat3.diagonal(pitch, yaw, roll)),
            new MassElement("wing", 1.0, new Vec3(0.0, 1.5, -1.4), Quat.IDENTITY, Mat3.diagonal(0.01, 0.01, 0.01)),
            new MassElement("fin", 1.0, new Vec3(0.0, 3.3, -8.0), Quat.IDENTITY, Mat3.diagonal(0.01, 0.01, 0.01))
         );
         BodyHandle body = world.addBody(new BodyDefinition(id, shapes, MassProperties.from(elements), origin, rotation, velocity, omega, 0.6, 0.0));
         return new StandInAirframe(world, body);
      }
   }

   public BodyHandle body() {
      return this.body;
   }

   @Override
   public PhysicsWorld world() {
      return this.world;
   }

   @Override
   public BodyHandle carrier(Vec3 vehiclePoint) {
      return this.body;
   }

   @Override
   public Vec3 toWorld(Vec3 vehiclePoint) {
      return this.world.state(this.body).worldPoint(vehiclePoint);
   }

   @Override
   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   public static Quat groundAttitude(double heading) {
      Vec3 main = Su25Gear.MAIN_LEFT.wheel();
      Vec3 nose = Su25Points.NOSE_WHEEL;
      double drop = main.y() - Su25Gear.MAIN_LEFT.wheelRadius() - (nose.y() - Su25Gear.NOSE.wheelRadius());
      double pitch = Math.atan2(drop, nose.z() - main.z());
      return Quat.axisAngle(Vec3.Y, heading).multiply(Quat.axisAngle(Vec3.X, -pitch));
   }

   public static double groundHeight() {
      Quat q = groundAttitude(0.0);
      Vec3 main = Su25Gear.MAIN_LEFT.wheel();
      return -q.rotate(main).y() + Su25Gear.MAIN_LEFT.wheelRadius();
   }
}
