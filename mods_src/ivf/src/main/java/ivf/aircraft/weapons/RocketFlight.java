package ivf.aircraft.weapons;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class RocketFlight {
   private final Rocket spec;
   private Vec3 position;
   private Vec3 velocity;
   private Vec3 body;
   public static final double WEATHERVANE = 3.0E-5;
   private double time;
   public static final double STEP = 0.0125;

   public RocketFlight(Rocket spec, Vec3 position, Vec3 axis, Vec3 carrier) {
      this.spec = spec;
      this.position = position;
      this.body = axis.normalized();
      this.velocity = carrier.add(this.body.multiply(spec.launchSpeed()));
   }

   public Rocket spec() {
      return this.spec;
   }

   public Vec3 position() {
      return this.position;
   }

   public Vec3 velocity() {
      return this.velocity;
   }

   public double time() {
      return this.time;
   }

   public boolean burning() {
      return this.time < this.spec.burn();
   }

   public boolean armed() {
      return this.time >= this.spec.armTime();
   }

   public boolean expired() {
      return this.time >= this.spec.lifetime();
   }

   public Vec3 step(double dt, Vec3 aim) {
      return this.step(dt, aim, this.spec.turnRate() * dt);
   }

   public Vec3 step(double dt, Vec3 aim, double maxTurn) {
      double speed = this.velocity.length();
      Vec3 v = this.velocity;
      if (this.time < this.spec.burn()) {
         double push = this.spec.boost() * Math.min(dt, this.spec.burn() - this.time);
         if (!this.spec.guided()) {
            v = v.add(this.body.multiply(push));
         } else if (speed > 1.0E-6) {
            v = v.add(v.multiply(push / speed));
         }
      }

      double s = v.length();
      v = v.add(v.multiply(-this.spec.drag() * s * dt)).add(new Vec3(0.0, -9.80665 * dt, 0.0));
      if (!this.spec.guided()) {
         this.body = weathervane(this.body, v, 3.0E-5 * s * s * dt);
      }

      if (aim != null && this.spec.guided()) {
         v = Homing.turn(v, aim.subtract(this.position), Math.min(maxTurn, this.spec.turn(s, dt)));
      }

      this.velocity = v;
      this.position = this.position.add(v.multiply(dt));
      this.time += dt;
      return this.position;
   }

   private static Vec3 weathervane(Vec3 body, Vec3 v, double turn) {
      double s = v.length();
      if (s < 1.0E-9) {
         return body;
      } else {
         Vec3 to = v.multiply(1.0 / s);
         double c = Math.max(-1.0, Math.min(1.0, body.dot(to)));
         double angle = Math.acos(c);
         if (angle < 1.0E-9 || turn <= 0.0) {
            return body;
         } else if (turn >= angle) {
            return to;
         } else {
            double sin = Math.sin(angle);
            return body.multiply(Math.sin(angle - turn) / sin).add(to.multiply(Math.sin(turn) / sin)).normalized();
         }
      }
   }

   public static RocketFlight.Impact predict(Rocket spec, Vec3 position, Vec3 axis, Vec3 carrier, Terrain ground, double sample) {
      RocketFlight flight = new RocketFlight(spec, position, axis, carrier);
      ArrayList<Vec3> path = new ArrayList<>();
      double next = 0.0;

      while (!flight.expired()) {
         if (flight.time() >= next) {
            path.add(flight.position());
            next += sample;
         }

         Vec3 from = flight.position();
         Vec3 to = flight.step(0.0125, null);
         double g = ground.height(to.x(), to.z());
         if (Double.isNaN(g)) {
            return new RocketFlight.Impact(null, flight.time(), path);
         }

         if (to.y() <= g) {
            double g0 = ground.height(from.x(), from.z());
            double above = from.y() - (Double.isNaN(g0) ? g : g0);
            double below = g - to.y();
            double f = Math.max(0.0, Math.min(1.0, above / Math.max(1.0E-9, above + below)));
            Vec3 hit = from.lerp(to, f);
            hit = new Vec3(hit.x(), g, hit.z());
            path.add(hit);
            return new RocketFlight.Impact(hit, flight.time() - 0.0125 * (1.0 - f), path);
         }
      }

      return new RocketFlight.Impact(null, flight.time(), path);
   }

   public record Impact(Vec3 point, double time, List<Vec3> path) {
   }
}
