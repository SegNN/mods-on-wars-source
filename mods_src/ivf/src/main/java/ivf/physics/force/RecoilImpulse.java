package ivf.physics.force;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class RecoilImpulse implements AutoCloseable, PhysicsWorld.SliceHook {
   private final PhysicsWorld world;
   private final List<RecoilImpulse.Pulse> pulses = new ArrayList<>();
   private boolean closed;

   public RecoilImpulse(PhysicsWorld world) {
      this.world = world;
      world.addSliceHook(this);
   }

   public void fire(BodyHandle body, Vec3 worldPoint, Vec3 direction, double impulse, double duration) {
      if (this.closed) {
         throw new IllegalStateException("Closed recoil mount");
      } else if (!Double.isFinite(impulse) || impulse < 0.0 || !Double.isFinite(duration) || duration <= 0.0 || duration > 1.0 || direction.length() < 0.5) {
         throw new IllegalArgumentException("Recoil pulse");
      } else if (impulse != 0.0 && !this.world.frozen(body)) {
         if (this.pulses.size() >= 32) {
            this.pulses.remove(0);
         }

         BodyState state = this.world.state(body);
         Quat inverse = state.rotation().conjugate();
         this.pulses
            .add(
               new RecoilImpulse.Pulse(body, inverse.rotate(worldPoint.subtract(state.position())), inverse.rotate(direction.normalized()), impulse, duration)
            );
         this.world.activate(List.of(body));
      }
   }

   private static double integral(double t, double duration) {
      return 0.5 * (1.0 - Math.cos(Math.PI * Math.min(1.0, t / duration)));
   }

   @Override
   public void beforeUpdate(PhysicsWorld w, double dt) {
      if (!this.pulses.isEmpty()) {
         Iterator<RecoilImpulse.Pulse> iterator = this.pulses.iterator();

         while (iterator.hasNext()) {
            RecoilImpulse.Pulse pulse = iterator.next();
            if (w.frozen(pulse.body)) {
               iterator.remove();
            } else {
               double end = Math.min(pulse.duration, pulse.elapsed + dt);
               double amount = pulse.impulse * (integral(end, pulse.duration) - integral(pulse.elapsed, pulse.duration));
               BodyState state = w.state(pulse.body);
               w.impulseInSlice(pulse.body, state.rotation().rotate(pulse.direction).multiply(-amount), state.worldPoint(pulse.point));
               pulse.elapsed = end;
               if (end >= pulse.duration) {
                  iterator.remove();
               }
            }
         }
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.world.removeSliceHook(this);
         this.pulses.clear();
      }
   }

   private static final class Pulse {
      final BodyHandle body;
      final Vec3 point;
      final Vec3 direction;
      final double impulse;
      final double duration;
      double elapsed;

      Pulse(BodyHandle body, Vec3 point, Vec3 direction, double impulse, double duration) {
         this.body = body;
         this.point = point;
         this.direction = direction;
         this.impulse = impulse;
         this.duration = duration;
      }
   }
}
