package ivf.aircraft.damage;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import ivf.physics.world.ContactEvent;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AirframeContacts implements AutoCloseable {
   private final PhysicsWorld world;
   private final List<BodyHandle> bodies;
   private final Map<String, Integer> index = new HashMap<>();
   private final StructuralIntegrity[] integrity;
   private final boolean[] skid;
   private final double[] cooldown;
   private final double[] impactPeak;
   private final List<AirframeContacts.Scrape> scrapes = new ArrayList<>();
   private final Map<String, AirframeContacts.Impact> impacts = new HashMap<>();
   private double shock;
   private double loadFactor = 1.0;
   private double lastMass;
   private Vec3 velocity;
   private boolean closed;
   private long lastStep = Long.MIN_VALUE;
   private boolean wasHeld;

   public AirframeContacts(PhysicsWorld world, List<BodyHandle> bodies, StructuralIntegrity[] integrity, boolean[] skid) {
      this.world = world;
      this.bodies = List.copyOf(bodies);
      this.integrity = integrity;
      this.skid = (boolean[])skid.clone();
      this.cooldown = new double[bodies.size()];
      this.impactPeak = new double[bodies.size()];

      for (int n = 0; n < bodies.size(); n++) {
         this.index.put(bodies.get(n).id(), n);
      }

      world.captureContacts(bodies, true);
   }

   public void step(boolean[] broken) {
      double dt = this.world.config().fixedStep();
      this.shock = Math.max(0.0, this.shock - dt);

      for (int n = 0; n < this.cooldown.length; n++) {
         this.cooldown[n] = Math.max(0.0, this.cooldown[n] - dt);
      }

      boolean contact = false;
      ContactEvent[] impact = new ContactEvent[this.bodies.size()];
      boolean[] sliding = new boolean[this.bodies.size()];

      for (ContactEvent c : this.world.contacts()) {
         Integer a = this.index.get(c.bodyA());
         Integer b = this.index.get(c.bodyB());
         if (a == null || b == null) {
            Integer n = a != null ? a : b;
            if (n != null && !broken[n]) {
               BodyHandle h = this.bodies.get(n);
               if (this.world.containsBody(h.id()) && !this.world.frozen(h)) {
                  contact = true;
                  double slide = c.slidingSpeed();
                  if (impact[n] == null || impactEnergy(impact[n]) < impactEnergy(c)) {
                     impact[n] = c;
                  }

                  if (slide > 0.4 && !sliding[n]) {
                     sliding[n] = true;
                     this.integrity[n].scrape(dt, slide);
                     if (this.scrapes.size() < 48) {
                        Vec3 normal = a != null ? c.normal().multiply(-1.0) : c.normal();
                        BodyState s = this.world.state(h);
                        Vec3 point = this.surface(h, a != null ? c.elementA() : c.elementB(), s, normal.multiply(-1.0));
                        Vec3 v = a != null ? c.relativeVelocity() : c.relativeVelocity().multiply(-1.0);
                        this.scrapes.add(new AirframeContacts.Scrape(point, normal, v, slide));
                     }
                  }
               }
            }
         }
      }

      for (int n = 0; n < impact.length; n++) {
         if (impact[n] != null && impact[n].closingSpeed() > 1.0) {
            ContactEvent hit = impact[n];
            BodyHandle body = this.bodies.get(n);
            double mass = this.world.aggregateMass(body).mass();
            double speed = hit.closingSpeed();
            if (this.cooldown[n] <= 0.0) {
               this.impactPeak[n] = 0.0;
               this.cooldown[n] = 0.25;
            }

            double severity = StructuralIntegrity.impactSeverity(speed, hit.reducedMass(), mass, this.skid[n] ? 3.2 : 3.5);
            this.integrity[n].impact(severity, this.impactPeak[n]);
            this.impactPeak[n] = Math.max(this.impactPeak[n], severity);
            double equivalent = speed * Math.sqrt(Math.max(0.0, Math.min(1.0, hit.reducedMass() / mass)));
            AirframeContacts.Impact old = this.impacts.get(body.id());
            if (old == null || old.equivalentSpeed() < equivalent) {
               this.impacts.put(body.id(), new AirframeContacts.Impact(body.id(), speed, equivalent));
            }
         }
      }

      if (contact) {
         this.shock = 0.4;
      }

      double massx = 0.0;
      Vec3 v = Vec3.ZERO;

      for (int nx = 0; nx < this.bodies.size(); nx++) {
         if (!broken[nx] && this.world.containsBody(this.bodies.get(nx).id())) {
            double m = this.world.aggregateMass(this.bodies.get(nx)).mass();
            massx += m;
            v = v.add(this.world.state(this.bodies.get(nx)).linearVelocity().multiply(m));
         }
      }

      boolean follows = this.world.stepIndex() == this.lastStep + 1L && !this.wasHeld;
      this.lastStep = this.world.stepIndex();
      this.wasHeld = this.world.frozen(this.bodies.get(0));
      if (!follows) {
         this.velocity = null;
      }

      if (massx > 0.0) {
         v = v.multiply(1.0 / massx);
         if (this.velocity != null
            && Math.abs(massx - this.lastMass) < Math.max(5.0, massx * 0.005)
            && !contact
            && this.shock <= 0.0
            && !this.world.frozen(this.bodies.get(0))) {
            Vec3 specific = v.subtract(this.velocity).multiply(1.0 / dt).subtract(this.world.config().gravity());
            double g = specific.dot(this.world.state(this.bodies.get(0)).rotation().rotate(Vec3.Y)) / 9.80665;
            this.loadFactor = this.loadFactor + (g - this.loadFactor) * -Math.expm1(-dt / 0.18);
         } else {
            this.loadFactor = 1.0;
         }

         this.velocity = v;
         this.lastMass = massx;
      }
   }

   private static double impactEnergy(ContactEvent c) {
      double speed = c.closingSpeed();
      return speed > 1.0 ? c.reducedMass() * speed * speed : 0.0;
   }

   private Vec3 surface(BodyHandle h, String element, BodyState state, Vec3 direction) {
      for (ShapeChild child : this.world.definition(h).shapes()) {
         if (child.elementId().equals(element)) {
            Vec3 d = child.rotation().conjugate().rotate(state.rotation().conjugate().rotate(direction));
            Vec3 local;
            if (child.shape() instanceof ConvexPolyhedron hull) {
               double max = -Double.MAX_VALUE;
               Vec3 sum = Vec3.ZERO;
               int count = 0;

               for (Vec3 p : hull.vertices()) {
                  max = Math.max(max, p.dot(d));
               }

               for (Vec3 p : hull.vertices()) {
                  if (p.dot(d) >= max - 0.025) {
                     sum = sum.add(p);
                     count++;
                  }
               }

               local = sum.multiply(1.0 / count);
            } else if (child.shape() instanceof ShapeSpec.Box box) {
               Vec3 e = box.halfExtents();
               local = new Vec3(d.x() * e.x(), d.y() * e.y(), d.z() * e.z());
            } else {
               local = d.multiply(child.shape().radiusBound());
            }

            return state.worldPoint(child.position().add(child.rotation().rotate(local))).subtract(direction.multiply(0.1));
         }
      }

      return state.centerOfMass();
   }

   public boolean contactShock() {
      return this.shock > 0.0;
   }

   public double gRatio(double positiveLimit, double negativeLimit) {
      return this.loadFactor >= 0.0 ? this.loadFactor / positiveLimit : -this.loadFactor / negativeLimit;
   }

   public List<AirframeContacts.Scrape> drainScrapes() {
      List<AirframeContacts.Scrape> out = List.copyOf(this.scrapes);
      this.scrapes.clear();
      return out;
   }

   public List<AirframeContacts.Impact> drainImpacts() {
      List<AirframeContacts.Impact> out = List.copyOf(this.impacts.values());
      this.impacts.clear();
      return out;
   }

   public double[] save() {
      double[] out = new double[this.integrity.length * 3];

      for (int n = 0; n < this.integrity.length; n++) {
         System.arraycopy(this.integrity[n].save(), 0, out, n * 3, 3);
      }

      return out;
   }

   public void restore(double[] state) {
      if (state.length == this.integrity.length * 3) {
         for (int n = 0; n < this.integrity.length; n++) {
            this.integrity[n].restore(state[n * 3], state[n * 3 + 1], state[n * 3 + 2]);
         }
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.world.captureContacts(this.bodies, false);
         this.closed = true;
      }
   }

   public record Impact(String body, double normalSpeed, double equivalentSpeed) {
   }

   public record Scrape(Vec3 point, Vec3 normal, Vec3 velocity, double speed) {
   }
}
