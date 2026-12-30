package ivf.physics.force;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class BoxAirDrag implements ForceGenerator {
   private final BodyHandle body;
   private final Vec3 airVelocity;
   private final double factor;
   private final List<BoxAirDrag.Patch> patches;

   public BoxAirDrag(BodyHandle body, Vec3 halfSize, Vec3 airVelocity, double airDensity, double faceCoefficient) {
      this.body = Objects.requireNonNull(body);
      this.airVelocity = Objects.requireNonNull(airVelocity);
      if (!(halfSize.x() <= 0.0)
         && !(halfSize.y() <= 0.0)
         && !(halfSize.z() <= 0.0)
         && Double.isFinite(airDensity)
         && !(airDensity <= 0.0)
         && Double.isFinite(faceCoefficient)
         && !(faceCoefficient <= 0.0)) {
         this.factor = 0.5 * airDensity * faceCoefficient;
         double[] h = new double[]{halfSize.x(), halfSize.y(), halfSize.z()};
         List<BoxAirDrag.Patch> list = new ArrayList<>();

         for (int axis = 0; axis < 3; axis++) {
            for (int side : new int[]{-1, 1}) {
               int a = (axis + 1) % 3;
               int b = (axis + 2) % 3;

               for (int u : new int[]{-1, 1}) {
                  for (int v : new int[]{-1, 1}) {
                     double[] p = new double[3];
                     double[] n = new double[3];
                     p[axis] = side * h[axis];
                     p[a] = u * h[a] * 0.5;
                     p[b] = v * h[b] * 0.5;
                     n[axis] = side;
                     list.add(new BoxAirDrag.Patch(new Vec3(p[0], p[1], p[2]), new Vec3(n[0], n[1], n[2]), h[a] * h[b]));
                  }
               }
            }
         }

         this.patches = List.copyOf(list);
      } else {
         throw new IllegalArgumentException("Air/box parameters");
      }
   }

   public BoxAirDrag.Wrench evaluate(BodyState state) {
      Vec3 force = Vec3.ZERO;
      Vec3 torque = Vec3.ZERO;

      for (BoxAirDrag.Patch patch : this.patches) {
         Vec3 point = state.worldPoint(patch.point());
         Vec3 normal = state.rotation().rotate(patch.normal());
         Vec3 relative = this.airVelocity.subtract(state.pointVelocity(point));
         double incoming = -relative.dot(normal);
         if (!(incoming <= 0.0)) {
            Vec3 contribution = normal.multiply(-this.factor * patch.area() * incoming * incoming);
            force = force.add(contribution);
            torque = torque.add(point.subtract(state.centerOfMass()).cross(contribution));
         }
      }

      return new BoxAirDrag.Wrench(force, torque);
   }

   @Override
   public void apply(PhysicsWorld world) {
      BoxAirDrag.Wrench wrench = this.evaluate(world.state(this.body));
      world.addForce(this.body, wrench.force());
      world.addTorque(this.body, wrench.torque());
   }

   private record Patch(Vec3 point, Vec3 normal, double area) {
   }

   public record Wrench(Vec3 force, Vec3 torque) {
   }
}
