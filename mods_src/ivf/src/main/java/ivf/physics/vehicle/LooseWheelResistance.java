package ivf.physics.vehicle;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Vec3;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;
import java.util.List;

public final class LooseWheelResistance implements ForceGenerator, AutoCloseable {
   private static final double ROLLING_COEFFICIENT = 0.03;
   private final PhysicsWorld world;
   private final BodyHandle wheel;
   private final double radius;
   private final double width;
   private final PhysicsWorld.GroundProbe probe;
   private final List<BodyHandle> ignored;
   private long stamp = -1L;
   private PhysicsWorld.GroundHit ground;
   private boolean closed;

   public LooseWheelResistance(PhysicsWorld world, BodyHandle wheel, double radius, double width) {
      if (radius > 0.0 && width > 0.0) {
         this.world = world;
         this.wheel = wheel;
         this.radius = radius;
         this.width = width;
         this.ignored = List.of(wheel);
         this.probe = world.groundProbe();
         world.addGenerator(this);
      } else {
         throw new IllegalArgumentException("Wheel dimensions");
      }
   }

   @Override
   public void apply(PhysicsWorld w) {
      if (!this.closed && !w.sleeping(this.wheel)) {
         BodyState state = w.state(this.wheel);
         MassProperties mass = w.definition(this.wheel).mass();
         Vec3 axle = state.rotation().rotate(Vec3.X);
         Vec3 velocity = state.linearVelocity();
         double speed = velocity.length();
         if (speed > 0.01) {
            double face = Math.abs(axle.dot(velocity.multiply(1.0 / speed)));
            double area = Math.PI * this.radius * this.radius * face + 2.0 * this.radius * this.width * (1.0 - face);
            w.addForce(this.wheel, velocity.multiply(-0.55125 * area * speed));
         }

         Vec3 omegaLocal = state.rotation().conjugate().rotate(state.angularVelocity());
         if (omegaLocal.length() > 0.001) {
            w.addTorque(this.wheel, state.rotation().rotate(mass.inertia().multiply(omegaLocal)).multiply(-0.02));
         }

         double gravity = w.config().gravity().length();
         if (!(gravity < 1.0E-6)) {
            Vec3 up = w.config().gravity().multiply(-1.0 / gravity);
            if (this.stamp != w.stepIndex()) {
               this.ground = this.probe.cast(state.centerOfMass(), up.multiply(-1.0), this.radius + this.width / 2.0 + 0.08, this.ignored);
               this.stamp = w.stepIndex();
            }

            if (this.ground != null && !(this.ground.normal().dot(up) < 0.3)) {
               double axial = Math.abs(axle.dot(this.ground.normal()));
               double reach = (this.radius * Math.sqrt(Math.max(0.0, 1.0 - axial * axial)) + this.width / 2.0 * axial) / this.ground.normal().dot(up);
               if (!(this.ground.distance() > reach + 0.025)) {
                  double spin = state.angularVelocity().dot(axle);
                  if (!(Math.abs(spin) < 1.0E-5)) {
                     double load = mass.mass() * gravity * this.ground.normal().dot(up);
                     double torque = Math.min(0.03 * load * this.radius, mass.inertia().xx() * Math.abs(spin) / w.config().fixedStep());
                     w.addTorque(this.wheel, axle.multiply(-Math.copySign(torque, spin)));
                  }
               }
            }
         }
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.world.removeGenerator(this);
         this.probe.close();
         this.closed = true;
      }
   }
}
