package ivf.physics.force;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;
import java.util.Objects;

public record AxleTorque(BodyHandle chassis, BodyHandle wheel, Vec3 localAxis, double torque) implements ForceGenerator {
   public AxleTorque(BodyHandle chassis, BodyHandle wheel, Vec3 localAxis, double torque) {
      Objects.requireNonNull(chassis);
      Objects.requireNonNull(wheel);
      if (!chassis.equals(wheel) && Double.isFinite(torque)) {
         localAxis = Objects.requireNonNull(localAxis).normalized();
         this.chassis = chassis;
         this.wheel = wheel;
         this.localAxis = localAxis;
         this.torque = torque;
      } else {
         throw new IllegalArgumentException("Axle torque");
      }
   }

   @Override
   public void apply(PhysicsWorld world) {
      if (world.definition(this.chassis).dynamic() && world.definition(this.wheel).dynamic()) {
         Vec3 moment = world.state(this.chassis).rotation().rotate(this.localAxis).multiply(this.torque);
         world.addTorque(this.wheel, moment);
         world.addTorque(this.chassis, moment.multiply(-1.0));
      } else {
         throw new IllegalArgumentException("Drive requires two dynamic bodies");
      }
   }
}
