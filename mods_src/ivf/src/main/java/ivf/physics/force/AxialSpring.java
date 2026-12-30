package ivf.physics.force;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;

public record AxialSpring(BodyHandle bodyA, BodyHandle bodyB, Vec3 anchorA, Vec3 anchorB, Vec3 axisA, double restOffset, double stiffness, double damping)
   implements ForceGenerator {
   public AxialSpring(BodyHandle bodyA, BodyHandle bodyB, Vec3 anchorA, Vec3 anchorB, Vec3 axisA, double restOffset, double stiffness, double damping) {
      if (bodyA != null
         && bodyB != null
         && !bodyA.equals(bodyB)
         && anchorA != null
         && anchorB != null
         && axisA != null
         && Double.isFinite(restOffset)
         && Double.isFinite(stiffness)
         && !(stiffness <= 0.0)
         && Double.isFinite(damping)
         && !(damping < 0.0)) {
         axisA = axisA.normalized();
         this.bodyA = bodyA;
         this.bodyB = bodyB;
         this.anchorA = anchorA;
         this.anchorB = anchorB;
         this.axisA = axisA;
         this.restOffset = restOffset;
         this.stiffness = stiffness;
         this.damping = damping;
      } else {
         throw new IllegalArgumentException("Spring definition");
      }
   }

   @Override
   public void apply(PhysicsWorld world) {
      BodyState a = world.state(this.bodyA);
      BodyState b = world.state(this.bodyB);
      Vec3 pa = a.worldPoint(this.anchorA);
      Vec3 pb = b.worldPoint(this.anchorB);
      Vec3 d = pb.subtract(pa);
      Vec3 axis = a.rotation().rotate(this.axisA);
      double displacement = d.dot(axis) - this.restOffset;
      double rate = b.pointVelocity(pb).subtract(a.pointVelocity(pa)).dot(axis) + d.dot(a.angularVelocity().cross(axis));
      double magnitude = -this.stiffness * displacement - this.damping * rate;
      Vec3 force = axis.multiply(magnitude);
      world.addForceAtPoint(this.bodyB, force, pb);
      world.addForceAtPoint(this.bodyA, force.multiply(-1.0), pa);
      world.addTorque(this.bodyA, axis.cross(d).multiply(magnitude));
   }

   public double potentialEnergy(PhysicsWorld world) {
      BodyState a = world.state(this.bodyA);
      BodyState b = world.state(this.bodyB);
      double x = b.worldPoint(this.anchorB).subtract(a.worldPoint(this.anchorA)).dot(a.rotation().rotate(this.axisA)) - this.restOffset;
      return 0.5 * this.stiffness * x * x;
   }
}
