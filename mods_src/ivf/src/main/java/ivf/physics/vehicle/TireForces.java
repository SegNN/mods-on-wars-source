package ivf.physics.vehicle;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

final class TireForces implements PhysicsWorld.SliceHook, AutoCloseable {
   private static final double REACH = 0.12;
   private static final double CONTACT_TOLERANCE = 0.045;
   private static final double MINIMUM_SPEED = 0.05;
   private static final int SWEEPS = 6;
   private final PhysicsWorld world;
   private final BodyHandle chassis;
   private final List<WheeledVehicle.Wheel> wheels;
   private final Set<BodyHandle> ignored = new LinkedHashSet<>();
   private final PhysicsWorld.GroundProbe probe;
   private final ToDoubleFunction<WheeledVehicle.Wheel> brake;
   private boolean closed;
   private double dampingScale = 1.0;
   private final TireForces.Contact[] contacts;
   private final int[] active;
   private final double[] appliedFriction;
   private long hullStamp = -1L;
   private double hullMass;
   private Mat3 hullInverseInertia;
   private Vec3 hullCom;
   private final Set<Integer> disabled = new HashSet<>();
   private final Set<WheeledVehicle.Wheel> punctured = Collections.newSetFromMap(new IdentityHashMap<>());
   private static final boolean POSED_SKIP = !"false".equals(System.getProperty("ivf.posedSkip"));
   private static final long NEVER = Long.MIN_VALUE;
   private long quietSince = Long.MIN_VALUE;

   void dampingScale(double scale) {
      this.dampingScale = scale;

      for (TireForces.Contact contact : this.contacts) {
         contact.stamp = -1L;
      }
   }

   TireForces(
      PhysicsWorld world, BodyHandle chassis, List<WheeledVehicle.Wheel> wheels, Collection<BodyHandle> assembly, ToDoubleFunction<WheeledVehicle.Wheel> brake
   ) {
      this.world = world;
      this.chassis = chassis;
      this.wheels = List.copyOf(wheels);
      this.ignored.addAll(assembly);
      this.brake = brake;
      this.probe = world.groundProbe();
      this.contacts = new TireForces.Contact[this.wheels.size()];

      for (int i = 0; i < this.contacts.length; i++) {
         this.contacts[i] = new TireForces.Contact();
      }

      this.active = new int[this.wheels.size()];
      this.appliedFriction = new double[this.wheels.size()];
      Arrays.fill(this.appliedFriction, Double.NaN);
      world.addSliceHook(this);
   }

   void ignore(Collection<BodyHandle> more) {
      this.ignored.addAll(more);
   }

   void puncture(int index) {
      if (this.punctured.add(this.wheels.get(index))) {
         this.contacts[index].stamp = -1L;
      }
   }

   void disable(int index) {
      this.disabled.add(index);
      this.contacts[index].usable = false;
      this.world.setBodyFriction(this.wheels.get(index).body(), 0.8);
   }

   double gripTorque(int index) {
      if (this.wheels.get(index).definition().tire() == null) {
         return -1.0;
      } else {
         TireForces.Contact c = this.contacts[index];
         return c.usable ? c.muLoad * c.radius : 0.0;
      }
   }

   static double load(WheeledVehicle.Wheel wheel, BodyState chassis, BodyState body, double wheelMass, double gravity) {
      return load(wheel, chassis, body, wheelMass, gravity, 1.0);
   }

   static double load(WheeledVehicle.Wheel wheel, BodyState chassis, BodyState body, double wheelMass, double gravity, double dampingScale) {
      WheelMount mount = wheel.definition();
      Vec3 up = chassis.rotation().rotate(Vec3.Y);
      Vec3 hub = chassis.worldPoint(mount.hub());
      double travel = body.position().subtract(hub).dot(up);
      double rate = body.linearVelocity().subtract(chassis.pointVelocity(hub)).dot(up);
      double spring = mount.springRate() * (travel - mount.restOffset()) + mount.damping() * dampingScale * rate;
      return Math.max(0.0, spring + wheelMass * gravity);
   }

   @Override
   public void beforeUpdate(PhysicsWorld w, double dt) {
      if (!this.closed && (this.quietSince == Long.MIN_VALUE || !w.allQuietSince((int)this.quietSince))) {
         int wakes = w.wakes();
         if (POSED_SKIP && w.frozen(this.chassis)) {
            this.quietSince = wakes;
         } else {
            this.quietSince = Long.MIN_VALUE;
            boolean awake = false;
            BodyState chassisState = null;
            double gravity = w.config().gravity().length();
            long step = w.stepIndex();
            int count = 0;

            for (int i = 0; i < this.wheels.size(); i++) {
               if (!this.disabled.contains(i)) {
                  WheeledVehicle.Wheel wheel = this.wheels.get(i);
                  TireSpec tire = wheel.definition().tire();
                  if (tire != null && (!w.sleeping(wheel.body()) || !w.sleeping(this.chassis))) {
                     awake = true;
                     if (chassisState == null) {
                        chassisState = w.state(this.chassis);
                     }

                     BodyState body = w.state(wheel.body());
                     TireForces.Contact c = this.contacts[i];
                     if (c.stamp != step) {
                        this.geometry(w, wheel, chassisState, body, gravity, c);
                        c.stamp = step;
                     }

                     if (c.usable && this.slice(w, dt, wheel, tire, chassisState, body, c)) {
                        double stick = TireSpec.stickShare(c.groundSpeed);
                        double wanted = tire.speedFriction() + (tire.bodyFriction() - tire.speedFriction()) * stick;
                        if (this.punctured.contains(wheel)) {
                           wanted *= 0.35;
                        }

                        if (Double.isNaN(this.appliedFriction[i])
                           || Math.abs(this.appliedFriction[i] - wanted) > 0.02
                           || wanted == 0.0 != (this.appliedFriction[i] == 0.0)) {
                           w.setBodyFriction(wheel.body(), wanted);
                           this.appliedFriction[i] = wanted;
                        }

                        c.share = 1.0 - stick;
                        if (c.share > 0.001) {
                           this.active[count++] = i;
                        }
                     }
                  }
               }
            }

            if (!awake) {
               this.quietSince = wakes;
            }

            if (count > 0) {
               this.solveAndApply(w, dt, chassisState, count);
            }
         }
      }
   }

   private void geometry(PhysicsWorld w, WheeledVehicle.Wheel wheel, BodyState chassisState, BodyState body, double gravity, TireForces.Contact c) {
      c.usable = false;
      WheelMount mount = wheel.definition();
      double radius = mount.radius();
      Vec3 up = chassisState.rotation().rotate(Vec3.Y);
      Vec3 look = up.multiply(-1.0);
      if (mount.crownRadius() > 0.0) {
         Vec3 fall = w.config().gravity().normalized();
         Vec3 spin = body.rotation().rotate(Vec3.X);
         Vec3 inPlane = fall.subtract(spin.multiply(fall.dot(spin)));
         if (inPlane.length() > 1.0E-6) {
            look = inPlane.normalized();
         }
      }

      c.hit = this.probe.cast(body.position(), look, radius + 0.12, this.ignored);
      PhysicsWorld.GroundHit hit = c.hit;
      if (hit != null && !(hit.distance() > radius + 0.045)) {
         Vec3 normal = hit.normal();
         if (!(normal.dot(up) < 0.2)) {
            Vec3 axle = body.rotation().rotate(Vec3.X);
            Vec3 lateral = axle.subtract(normal.multiply(axle.dot(normal)));
            if (!(lateral.length() < 1.0E-6)) {
               lateral = lateral.normalized();
               Vec3 forward = lateral.cross(normal).normalized();
               double wheelMass = w.definition(wheel.body()).mass().mass();
               double load = load(wheel, chassisState, body, wheelMass, gravity, this.dampingScale);
               double normalLoad = load / Math.max(0.5, normal.dot(up));
               if (!(normalLoad <= 0.0)) {
                  double friction = Math.sqrt(wheel.definition().tire().peakFriction() * Math.max(1.0E-6, hit.friction()));
                  if (this.punctured.contains(wheel)) {
                     friction *= 0.35;
                  }

                  c.fx = forward.x();
                  c.fy = forward.y();
                  c.fz = forward.z();
                  c.lx = lateral.x();
                  c.ly = lateral.y();
                  c.lz = lateral.z();
                  c.nx = normal.x();
                  c.ny = normal.y();
                  c.nz = normal.z();
                  c.ax = -normal.x() * radius;
                  c.ay = -normal.y() * radius;
                  c.az = -normal.z() * radius;
                  double crown = mount.crownRadius();
                  if (crown > 0.0) {
                     Vec3 down = normal.multiply(-1.0).add(axle.multiply(normal.dot(axle)));
                     if (down.length() > 1.0E-6) {
                        down = down.normalized();
                        double ring = radius - crown;
                        c.ax = down.x() * ring - normal.x() * crown;
                        c.ay = down.y() * ring - normal.y() * crown;
                        c.az = down.z() * ring - normal.z() * crown;
                     }
                  }

                  c.radius = radius;
                  c.spin = w.definition(wheel.body()).mass().inertia().xx();
                  c.massLateral = Math.max(wheelMass, normalLoad / Math.max(1.0E-6, gravity));
                  c.massFree = 1.0 / (1.0 / c.massLateral + radius * radius / c.spin);
                  c.muLoad = friction * normalLoad;
                  c.normalLoad = normalLoad;
                  c.friction = friction;
                  Vec3 g = w.config().gravity();
                  c.holdForce = -c.massLateral * (g.x() * c.fx + g.y() * c.fy + g.z() * c.fz);
                  c.holdLateralForce = -c.massLateral * (g.x() * c.lx + g.y() * c.ly + g.z() * c.lz);
                  if (this.hullStamp != w.stepIndex()) {
                     MassProperties aggregate = w.aggregateMass(this.chassis);
                     this.hullMass = aggregate.mass();
                     this.hullCom = chassisState.worldPoint(aggregate.center());
                     this.hullInverseInertia = aggregate.inertia().rotated(chassisState.rotation()).inverse();
                     this.hullStamp = w.stepIndex();
                  }

                  Vec3 lever = (crown > 0.0 ? body.position().add(new Vec3(c.ax, c.ay, c.az)) : body.position().subtract(normal.multiply(radius)))
                     .subtract(this.hullCom);
                  Vec3 ql = lever.cross(lateral);
                  Vec3 qf = lever.cross(forward);
                  Vec3 tl = this.hullInverseInertia.multiply(ql);
                  Vec3 tf = this.hullInverseInertia.multiply(qf);
                  c.qlx = ql.x();
                  c.qly = ql.y();
                  c.qlz = ql.z();
                  c.qfx = qf.x();
                  c.qfy = qf.y();
                  c.qfz = qf.z();
                  c.tlx = tl.x();
                  c.tly = tl.y();
                  c.tlz = tl.z();
                  c.tfx = tf.x();
                  c.tfy = tf.y();
                  c.tfz = tf.z();
                  c.wLateral = 1.0 / this.hullMass + ql.dot(tl);
                  c.wForward = 1.0 / this.hullMass + qf.dot(tf);
                  c.usable = true;
               }
            }
         }
      }
   }

   private boolean slice(PhysicsWorld w, double dt, WheeledVehicle.Wheel wheel, TireSpec tire, BodyState chassisState, BodyState body, TireForces.Contact c) {
      PhysicsWorld.GroundHit hit = c.hit;
      double px = body.position().x();
      double py = body.position().y();
      double pz = body.position().z();
      Vec3 comDefinition = chassisState.centerOfMass();
      Vec3 hullV = chassisState.linearVelocity();
      Vec3 hullW = chassisState.angularVelocity();
      double rx = px - comDefinition.x();
      double ry = py - comDefinition.y();
      double rz = pz - comDefinition.z();
      double hx = hullV.x() + hullW.y() * rz - hullW.z() * ry;
      double hy = hullV.y() + hullW.z() * rx - hullW.x() * rz;
      double hz = hullV.z() + hullW.x() * ry - hullW.y() * rx;
      Vec3 wheelW = body.angularVelocity();
      double vx = hx + wheelW.y() * c.az - wheelW.z() * c.ay;
      double vy = hy + wheelW.z() * c.ax - wheelW.x() * c.az;
      double vz = hz + wheelW.x() * c.ay - wheelW.y() * c.ax;
      double gx = 0.0;
      double gy = 0.0;
      double gz = 0.0;
      if (hit.dynamic()) {
         Vec3 surface = w.state(hit.body()).pointVelocity(new Vec3(px + c.ax, py + c.ay, pz + c.az));
         gx = surface.x();
         gy = surface.y();
         gz = surface.z();
      }

      double hubForward = (hx - gx) * c.fx + (hy - gy) * c.fy + (hz - gz) * c.fz;
      double hubLateral = (hx - gx) * c.lx + (hy - gy) * c.ly + (hz - gz) * c.lz;
      Vec3 torque = w.appliedTorque(wheel.body());
      Vec3 axle = body.rotation().rotate(Vec3.X);
      double spinRate = torque.dot(axle) / c.spin * dt;
      double ahx = spinRate * (axle.y() * c.az - axle.z() * c.ay);
      double ahy = spinRate * (axle.z() * c.ax - axle.x() * c.az);
      double ahz = spinRate * (axle.x() * c.ay - axle.y() * c.ax);
      double sf = (vx - gx) * c.fx + (vy - gy) * c.fy + (vz - gz) * c.fz + ahx * c.fx + ahy * c.fy + ahz * c.fz;
      double sl = (vx - gx) * c.lx + (vy - gy) * c.ly + (vz - gz) * c.lz + ahx * c.lx + ahy * c.ly + ahz * c.lz;
      c.slipForward = sf;
      c.slipLateral = sl;
      c.groundSpeed = Math.hypot(hubForward, hubLateral);
      TireModel.Law law = TireModel.law(tire, dt, c.normalLoad, c.friction, sf, sl, Math.max(Math.abs(hubForward), 0.05));
      c.lawForward = law.forward();
      c.lawLateral = law.lateral();
      c.holdForward = c.holdForce * dt;
      c.holdLateral = c.holdLateralForce * dt;
      c.rolling = -tire.rollingResistance() * c.normalLoad * dt * Math.tanh(hubForward / 0.3);
      c.limit = c.muLoad * dt;
      c.brakeImpulse = Math.max(0.0, this.brake.applyAsDouble(wheel)) * dt / c.radius;
      return true;
   }

   private void solveAndApply(PhysicsWorld w, double dt, BodyState chassisState, int n) {
      double mass = this.hullMass;
      Mat3 inverseInertia = this.hullInverseInertia;
      double vx = 0.0;
      double vy = 0.0;
      double vz = 0.0;
      double ox = 0.0;
      double oy = 0.0;
      double oz = 0.0;
      double invMass = 1.0 / mass;

      for (int k = 0; k < n; k++) {
         TireForces.Contact c = this.contacts[this.active[k]];
         double room = Math.min(c.brakeImpulse, c.limit);
         c.holdLateral = clamp(c.holdLateral, c.limit);
         c.holdForward = clamp(c.holdForward, room);
         c.lateralImpulse = c.holdLateral;
         c.forwardImpulse = c.holdForward;
         vx += (c.lx * c.lateralImpulse + c.fx * c.forwardImpulse) * invMass;
         vy += (c.ly * c.lateralImpulse + c.fy * c.forwardImpulse) * invMass;
         vz += (c.lz * c.lateralImpulse + c.fz * c.forwardImpulse) * invMass;
         ox += c.tlx * c.lateralImpulse + c.tfx * c.forwardImpulse;
         oy += c.tly * c.lateralImpulse + c.tfy * c.forwardImpulse;
         oz += c.tlz * c.lateralImpulse + c.tfz * c.forwardImpulse;
      }

      for (int sweep = 0; sweep < 6; sweep++) {
         for (int k = 0; k < n; k++) {
            TireForces.Contact c = this.contacts[this.active[k]];
            double lateralSlip = c.slipLateral + c.lx * vx + c.ly * vy + c.lz * vz + c.qlx * ox + c.qly * oy + c.qlz * oz;
            double target = clamp(c.lateralImpulse - lateralSlip / c.wLateral, c.limit);
            double delta = target - c.lateralImpulse;
            c.lateralImpulse = target;
            vx += c.lx * delta * invMass;
            vy += c.ly * delta * invMass;
            vz += c.lz * delta * invMass;
            ox += c.tlx * delta;
            oy += c.tly * delta;
            oz += c.tlz * delta;
            double forwardSlip = c.slipForward + c.fx * vx + c.fy * vy + c.fz * vz + c.qfx * ox + c.qfy * oy + c.qfz * oz;
            double room = Math.min(c.brakeImpulse, c.limit);
            double goal = clamp(c.forwardImpulse - forwardSlip / c.wForward, room);
            delta = goal - c.forwardImpulse;
            c.forwardImpulse = goal;
            vx += c.fx * delta * invMass;
            vy += c.fy * delta * invMass;
            vz += c.fz * delta * invMass;
            ox += c.tfx * delta;
            oy += c.tfy * delta;
            oz += c.tfz * delta;
         }
      }

      for (int k = 0; k < n; k++) {
         int index = this.active[k];
         TireForces.Contact c = this.contacts[index];
         WheeledVehicle.Wheel wheel = this.wheels.get(index);
         double remaining = c.slipForward + c.fx * vx + c.fy * vy + c.fz * vz + c.qfx * ox + c.qfy * oy + c.qfz * oz;
         double forwardSign = Math.signum(c.lawForward);
         double lateralSign = Math.signum(c.lawLateral);
         double hullCorrection = Math.max(0.0, forwardSign * (c.forwardImpulse - c.holdForward));
         double wheelCap = c.massFree * Math.abs(remaining);
         double forwardMagnitude = Math.min(Math.abs(c.lawForward), hullCorrection + wheelCap);
         double viaHull = c.holdForward + forwardSign * Math.min(forwardMagnitude, hullCorrection);
         double viaWheel = forwardSign * forwardMagnitude - forwardSign * Math.min(forwardMagnitude, hullCorrection) + c.rolling;
         double lateralCorrection = Math.max(0.0, lateralSign * (c.lateralImpulse - c.holdLateral));
         double lateral = c.holdLateral + lateralSign * Math.min(Math.abs(c.lawLateral), lateralCorrection);
         double share = c.share;
         double spin = viaWheel * share;
         double hull = viaHull * share;
         double side = lateral * share;
         Vec3 patch = null;
         if (Math.abs(spin) > 1.0E-9) {
            patch = this.patch(w, wheel, c);
            Vec3 impulse = new Vec3(c.fx * spin, c.fy * spin, c.fz * spin);
            w.impulseInSlice(wheel.body(), impulse, patch);
            if (c.hit.dynamic()) {
               w.impulseInSlice(c.hit.body(), impulse.multiply(-1.0), patch);
            }
         }

         if (Math.abs(hull) > 1.0E-9 || Math.abs(side) > 1.0E-9) {
            if (patch == null) {
               patch = this.patch(w, wheel, c);
            }

            Vec3 impulse = new Vec3(c.fx * hull + c.lx * side, c.fy * hull + c.ly * side, c.fz * hull + c.lz * side);
            w.impulseInSlice(this.chassis, impulse, patch);
            if (c.hit.dynamic()) {
               w.impulseInSlice(c.hit.body(), impulse.multiply(-1.0), patch);
            }
         }
      }
   }

   private Vec3 patch(PhysicsWorld w, WheeledVehicle.Wheel wheel, TireForces.Contact c) {
      Vec3 position = w.state(wheel.body()).position();
      return new Vec3(position.x() + c.ax, position.y() + c.ay, position.z() + c.az);
   }

   private static double clamp(double value, double limit) {
      return Math.max(-limit, Math.min(limit, value));
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.world.removeSliceHook(this);
         this.probe.close();
      }
   }

   private static final class Contact {
      PhysicsWorld.GroundHit hit;
      long stamp = -1L;
      boolean usable;
      double fx;
      double fy;
      double fz;
      double lx;
      double ly;
      double lz;
      double ax;
      double ay;
      double az;
      double qlx;
      double qly;
      double qlz;
      double qfx;
      double qfy;
      double qfz;
      double tlx;
      double tly;
      double tlz;
      double tfx;
      double tfy;
      double tfz;
      double wLateral;
      double wForward;
      double muLoad;
      double normalLoad;
      double friction;
      double massLateral;
      double massFree;
      double spin;
      double radius;
      double holdForce;
      double holdLateralForce;
      double nx;
      double ny;
      double nz;
      double slipForward;
      double slipLateral;
      double limit;
      double holdForward;
      double holdLateral;
      double brakeImpulse;
      double groundSpeed;
      double share;
      double lawForward;
      double lawLateral;
      double rolling;
      double lateralImpulse;
      double forwardImpulse;
   }
}
