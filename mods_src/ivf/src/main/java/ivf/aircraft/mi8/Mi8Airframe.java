package ivf.aircraft.mi8;

import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.damage.StructuralIntegrity;
import ivf.aircraft.stores.Loadout;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.constraint.CompliantJointDefinition;
import ivf.physics.mass.MassElement;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class Mi8Airframe implements AutoCloseable {
   public static final Vec3 ROTOR_HUB = Mi8Points.ROTOR_HUB;
   public static final Vec3 TAIL_ROTOR_HUB = Mi8Points.TAIL_ROTOR_HUB;
   public static final double CLEAR = 20.0;
   public static final double SEPARATION = 3.0;
   public static final double DAMPING_RATIO = 0.05;
   public static final double LIMIT_LOAD_FACTOR = 3.0;
   public static final double SAFETY = 1.5;
   private static final double MAIN_BEND = 2300000.0;
   private static final double MAIN_STIFF = 6000000.0;
   private static final double MAIN_DAMPING = 130000.0;
   private static final double MAIN_BREAK = 450000.0;
   private static final double NOSE_BEND = 120000.0;
   private static final double NOSE_STIFF = 1500000.0;
   private static final double NOSE_DAMPING = 7000.0;
   private static final double NOSE_BREAK = 70000.0;
   private static final double WHEEL_FRICTION = 4.0E-4;
   public static final List<Mi8Airframe.Wheel> WHEELS = List.of(
      new Mi8Airframe.Wheel(Mi8Part.GEAR_LEFT, Mi8Geometry.WHEEL_LEFT, 0.43, 2.03, false),
      new Mi8Airframe.Wheel(Mi8Part.GEAR_RIGHT, Mi8Geometry.WHEEL_RIGHT, 0.43, 2.03, false),
      new Mi8Airframe.Wheel(Mi8Part.GEAR_NOSE, Mi8Geometry.WHEEL_NOSE, 0.3, 0.75, true)
   );
   public static final double TYRE_GRIP = 0.7;
   public static final double BRAKE_GRIP = 0.45;
   public static final double CASTOR_DRAG = 0.06;
   public static final double SLIP = 0.25;
   public static final double BRAKE_SLIP = 0.05;
   private volatile double brakes = 1.0;
   private final double[] wheelLoad = new double[3];
   private final double[] wheelSpeed = new double[3];
   public static final List<Mi8Airframe.Member> MEMBERS = List.of(
      new Mi8Airframe.Member(Mi8Part.TAIL_BOOM, new Vec3(0.0, 2.9, -6.6), Vec3.Z, Vec3.Y, 11.0, 6.0, 5.0, 185000.0, 175000.0),
      new Mi8Airframe.Member(
         Mi8Part.GEAR_LEFT, new Vec3(0.75, 0.6, -2.45), Vec3.X, Vec3.Y, 0.0, 0.0, 0.0, 450000.0, 450000.0, new Vec3(6000000.0, 6000000.0, 2300000.0), 130000.0
      ),
      new Mi8Airframe.Member(
         Mi8Part.GEAR_RIGHT,
         new Vec3(-0.75, 0.6, -2.45),
         Vec3.X.multiply(-1.0),
         Vec3.Y,
         0.0,
         0.0,
         0.0,
         450000.0,
         450000.0,
         new Vec3(6000000.0, 6000000.0, 2300000.0),
         130000.0
      ),
      new Mi8Airframe.Member(
         Mi8Part.GEAR_NOSE, new Vec3(0.0, 0.6, 2.2), Vec3.Z, Vec3.Y, 0.0, 0.0, 0.0, 70000.0, 70000.0, new Vec3(1500000.0, 1500000.0, 120000.0), 7000.0
      )
   );
   private static final int N = Mi8Part.values().length;
   private static final int M = 16;
   private final PhysicsWorld world;
   private final String id;
   private final BodyHandle[] handles = new BodyHandle[N];
   private final Map<Mi8Part, Mi8Airframe.Joint> joints = new EnumMap<>(Mi8Part.class);
   private final double[] motion = new double[N * 16];
   private final double[] bending = new double[N];
   private final double[] inPlane = new double[N];
   private final double[] moment = new double[N];
   private final double[] planeMoment = new double[N];
   private final double[] strength = new double[N];
   private final double[] loose = new double[N];
   private final boolean[] overloaded = new boolean[N];
   private final boolean[] broken = new boolean[N];
   private final StructuralIntegrity[] integrity = new StructuralIntegrity[N];
   private final AirframeContacts contacts;
   private final PhysicsWorld.SliceHook sliceHook = this::slice;
   private final PhysicsWorld.StepHook stepHook = this::step;
   private volatile Mi8Airframe.Flight flight;
   private boolean rotorLost;
   private boolean tailRotorLost;
   private boolean closed;
   private double fuel;
   public static final Vec3 FUEL_CELLS = new Vec3(0.07, 1.73, -0.85);
   public static final double FULL_FUEL = 2025.0;
   private final Set<String> carried = new HashSet<>();

   public Mi8Airframe(PhysicsWorld world, String id, Vec3 position, Quat rotation, Vec3 velocity, Vec3 angularVelocity) {
      this.world = Objects.requireNonNull(world);
      this.id = Objects.requireNonNull(id);
      Map<Mi8Part, Mi8MassModel.BodyParts> parts = Mi8MassModel.bodies();
      Arrays.fill(this.loose, Double.NaN);
      Arrays.fill(this.strength, 1.0);

      for (int n = 0; n < N; n++) {
         this.integrity[n] = new StructuralIntegrity();
      }

      PhysicsWorld.TopologyBatch topology = world.batchTopology();

      try {
         for (Mi8Part part : Mi8Part.values()) {
            Mi8MassModel.BodyParts body = parts.get(part);
            Vec3 com = position.add(rotation.rotate(body.mass().center()));
            Vec3 v = velocity.add(angularVelocity.cross(com.subtract(position)));
            this.handles[part.ordinal()] = world.addBody(
               new BodyDefinition(id + part.key(), body.shapes(), body.mass(), position, rotation, v, angularVelocity, part.gear() ? 4.0E-4 : 0.6, 0.05)
            );
         }

         for (Mi8Airframe.Member member : MEMBERS) {
            this.addJoint(member, position, rotation);
         }
      } finally {
         topology.close();
      }

      world.excludeInternalContacts(this.bodies());
      boolean[] var21 = new boolean[N];

      for (Mi8Part p : Mi8Part.values()) {
         var21[p.ordinal()] = p.gear();
      }

      this.contacts = new AirframeContacts(world, List.of(this.handles), this.integrity, var21);
      world.addStepHook(this.stepHook);
      world.addSliceHook(this.sliceHook);
   }

   private void addJoint(Mi8Airframe.Member member, Vec3 position, Quat rotation) {
      Mi8Part part = member.part();
      Vec3 x = member.axisX();
      Vec3 y = member.axisY();
      Vec3 z = x.cross(y);
      MassProperties mass = this.world.definition(this.handles[part.ordinal()]).mass();
      double ix = axial(mass.inertia(), mass.mass(), mass.center(), member.anchor(), x);
      double iy = axial(mass.inertia(), mass.mass(), mass.center(), member.anchor(), y);
      double iz = axial(mass.inertia(), mass.mass(), mass.center(), member.anchor(), z);
      double wt = (Math.PI * 2) * member.torsionHz();
      double wp = (Math.PI * 2) * member.inPlaneHz();
      double wb = (Math.PI * 2) * member.bendingHz();
      Vec3 k = member.stiffness() != null ? member.stiffness() : new Vec3(wt * wt * ix, wp * wp * iy, wb * wb * iz);
      Vec3 c = new Vec3(
         0.1 * Math.sqrt(k.x() * ix), 0.1 * Math.sqrt(k.y() * iy), member.bendingDamping() > 0.0 ? member.bendingDamping() : 0.1 * Math.sqrt(k.z() * iz)
      );
      double h = this.world.config().fixedStep() / 2.0;
      c = new Vec3(Math.max(c.x(), h * k.x()), Math.max(c.y(), h * k.y()), Math.max(c.z(), h * k.z()));
      String jid = this.id + "/joint" + part.key();
      this.world
         .addCompliantJoint(
            new CompliantJointDefinition(
               jid,
               this.handles[part.carrier().ordinal()],
               this.handles[part.ordinal()],
               position.add(rotation.rotate(member.anchor())),
               rotation.rotate(x),
               rotation.rotate(y),
               k,
               c
            )
         );
      this.joints.put(part, new Mi8Airframe.Joint(member, jid, k, c));
   }

   private static double axial(Mat3 inertia, double mass, Vec3 com, Vec3 point, Vec3 axis) {
      Vec3 d = com.subtract(point);
      Vec3 perp = d.subtract(axis.multiply(d.dot(axis)));
      return axis.dot(inertia.multiply(axis)) + mass * perp.dot(perp);
   }

   private void step(PhysicsWorld w) {
      if (!this.closed) {
         boolean[] disconnected = new boolean[N];

         for (Mi8Part p : Mi8Part.values()) {
            disconnected[p.ordinal()] = !this.attached(p);
         }

         this.contacts.step(disconnected);

         for (int n = 1; n < N; n++) {
            if (this.integrity[n].failed()) {
               this.overloaded[n] = true;
            }
         }

         for (Mi8Part part : Mi8Part.values()) {
            if (this.overloaded[part.ordinal()] && !this.broken[part.ordinal()]) {
               Mi8Airframe.Joint joint = this.joints.get(part);
               if (joint != null && w.hasCompliantJoint(joint.id())) {
                  w.breakCompliantJoint(joint.id(), false);
               }

               this.broken[part.ordinal()] = true;
               this.loose[part.ordinal()] = 0.0;
            }
         }

         BodyHandle fuselage = this.handles[0];

         for (Mi8Part partx : Mi8Part.values()) {
            if (!Double.isNaN(this.loose[partx.ordinal()])) {
               BodyHandle h = this.handles[partx.ordinal()];
               this.loose[partx.ordinal()] += w.config().fixedStep();
               if (!w.containsBody(h.id())) {
                  this.loose[partx.ordinal()] = Double.NaN;
               } else if (!(this.loose[partx.ordinal()] < 3.0) || !(w.state(h).position().subtract(w.state(fuselage).position()).length() < 20.0)) {
                  ArrayList<BodyHandle> freed = new ArrayList<>();

                  for (Mi8Part q : Mi8Part.values()) {
                     if (this.pieceOf(q) == partx && w.containsBody(this.handles[q.ordinal()].id())) {
                        freed.add(this.handles[q.ordinal()]);
                     }
                  }

                  w.releaseAssemblyMembers(freed);
                  this.loose[partx.ordinal()] = Double.NaN;
               }
            }
         }

         for (BodyHandle h : this.handles) {
            if (w.containsBody(h.id())) {
               w.setContinuousCollision(h, w.clearAir(h));
            }
         }
      }
   }

   private void slice(PhysicsWorld w, double dt) {
      if (!this.closed) {
         for (int b = 0; b < N; b++) {
            w.readMotion(this.handles[b], this.motion, b * 16);
         }

         this.monitorJoints(dt);
         this.tyres(w);
         Mi8Airframe.Flight f = this.flight;
         if (f != null) {
            f.slice(this, w, dt);
         }
      }
   }

   private void monitorJoints(double dt) {
      double mass = 0.0;

      for (Mi8Part p : Mi8Part.values()) {
         if (this.attached(p)) {
            mass += this.world.aggregateMass(this.handles[p.ordinal()]).mass();
         }
      }

      double factor = 13000.0 / Math.max(1.0, mass);
      double g = this.contacts.gRatio(3.0 * factor, 1.5 * factor);

      for (Mi8Airframe.Joint joint : this.joints.values()) {
         int b = joint.member().part().ordinal();
         if (this.attached(joint.member().part())) {
            int oa = joint.member().part().carrier().ordinal() * 16;
            int ob = b * 16;
            double ax = this.motion[oa + 3];
            double ay = this.motion[oa + 4];
            double az = this.motion[oa + 5];
            double aw = this.motion[oa + 6];
            double bx = this.motion[ob + 3];
            double by = this.motion[ob + 4];
            double bz = this.motion[ob + 5];
            double bw = this.motion[ob + 6];
            double rw = aw * bw + ax * bx + ay * by + az * bz;
            double rx = aw * bx - ax * bw - ay * bz + az * by;
            double ry = aw * by + ax * bz - ay * bw - az * bx;
            double rz = aw * bz - ax * by + ay * bx - az * bw;
            if (rw < 0.0) {
               rw = -rw;
               rx = -rx;
               ry = -ry;
               rz = -rz;
            }

            double s = Math.sqrt(rx * rx + ry * ry + rz * rz);
            double k = s < 1.0E-12 ? 2.0 : 2.0 * Math.atan2(s, rw) / s;
            double vx = rx * k;
            double vy = ry * k;
            double vz = rz * k;
            double wx = this.motion[ob + 13] - this.motion[oa + 13];
            double wy = this.motion[ob + 14] - this.motion[oa + 14];
            double wz = this.motion[ob + 15] - this.motion[oa + 15];
            double r00 = 1.0 - 2.0 * (ay * ay + az * az);
            double r01 = 2.0 * (ax * ay - az * aw);
            double r02 = 2.0 * (ax * az + ay * aw);
            double r10 = 2.0 * (ax * ay + az * aw);
            double r11 = 1.0 - 2.0 * (ax * ax + az * az);
            double r12 = 2.0 * (ay * az - ax * aw);
            double r20 = 2.0 * (ax * az - ay * aw);
            double r21 = 2.0 * (ay * az + ax * aw);
            double r22 = 1.0 - 2.0 * (ax * ax + ay * ay);
            double lx = r00 * wx + r10 * wy + r20 * wz;
            double ly = r01 * wx + r11 * wy + r21 * wz;
            double lz = r02 * wx + r12 * wy + r22 * wz;
            Mi8Airframe.Member m = joint.member();
            Vec3 y = m.axisY();
            Vec3 z = m.axisX().cross(y);
            this.inPlane[b] = vx * y.x() + vy * y.y() + vz * y.z();
            this.bending[b] = vx * z.x() + vy * z.y() + vz * z.z();
            this.moment[b] = joint.stiffness().z() * this.bending[b] + joint.damping().z() * (lx * z.x() + ly * z.y() + lz * z.z());
            this.planeMoment[b] = joint.stiffness().y() * this.inPlane[b] + joint.damping().y() * (lx * y.x() + ly * y.y() + lz * y.z());
            if (!this.world.frozen(this.handles[b]) || !this.world.frozen(this.handles[joint.member().part().carrier().ordinal()])) {
               boolean gear = m.part().gear();
               this.integrity[b]
                  .load(
                     dt,
                     this.moment[b] / m.breakMoment(),
                     this.planeMoment[b] / m.breakInPlaneMoment(),
                     this.strength[b],
                     gear ? 0.0 : g,
                     this.contacts.contactShock()
                  );
               if (this.integrity[b].failed()) {
                  this.overloaded[b] = true;
               }
            }
         }
      }
   }

   private void tyres(PhysicsWorld w) {
      double b = this.brakes;
      int o = 0;
      if (w.containsBody(this.handles[0].id())) {
         double qx = this.motion[o + 3];
         double qy = this.motion[o + 4];
         double qz = this.motion[o + 5];
         double qw = this.motion[o + 6];
         double r00 = 1.0 - 2.0 * (qy * qy + qz * qz);
         double r01 = 2.0 * (qx * qy - qz * qw);
         double r02 = 2.0 * (qx * qz + qy * qw);
         double r10 = 2.0 * (qx * qy + qz * qw);
         double r11 = 1.0 - 2.0 * (qx * qx + qz * qz);
         double r12 = 2.0 * (qy * qz - qx * qw);
         double r20 = 2.0 * (qx * qz - qy * qw);
         double r21 = 2.0 * (qy * qz + qx * qw);
         double r22 = 1.0 - 2.0 * (qx * qx + qy * qy);
         double al = Math.hypot(r00, r20);
         double fl = Math.hypot(r02, r22);
         if (!(al < 1.0E-6) && !(fl < 1.0E-6)) {
            double ax = r00 / al;
            double az = r20 / al;
            double fx = r02 / fl;
            double fz = r22 / fl;

            for (int i = 0; i < WHEELS.size(); i++) {
               Mi8Airframe.Wheel wheel = WHEELS.get(i);
               Mi8Part leg = wheel.leg();
               this.wheelLoad[i] = 0.0;
               this.wheelSpeed[i] = 0.0;
               Mi8Airframe.Joint joint = this.joints.get(leg);
               if (joint != null && this.attached(leg) && w.containsBody(this.handles[leg.ordinal()].id())) {
                  double load = joint.stiffness().z() * this.bending[leg.ordinal()] / wheel.arm();
                  if (load > 50.0) {
                     double cx = wheel.centre().x();
                     double cy = wheel.centre().y() - wheel.radius();
                     double cz = wheel.centre().z();
                     double px = this.motion[o] + r00 * cx + r01 * cy + r02 * cz;
                     double py = this.motion[o + 1] + r10 * cx + r11 * cy + r12 * cz;
                     double pz = this.motion[o + 2] + r20 * cx + r21 * cy + r22 * cz;
                     double dx = px - this.motion[o + 7];
                     double dy = py - this.motion[o + 8];
                     double dz = pz - this.motion[o + 9];
                     double wx = this.motion[o + 13];
                     double wy = this.motion[o + 14];
                     double wz = this.motion[o + 15];
                     double vx = this.motion[o + 10] + wy * dz - wz * dy;
                     double vz = this.motion[o + 12] + wx * dy - wy * dx;
                     double side = vx * ax + vz * az;
                     double roll = vx * fx + vz * fz;
                     this.wheelLoad[i] = load;
                     this.wheelSpeed[i] = roll;
                     double grip = wheel.castors() ? 0.06 : 0.7;
                     double across = -Math.max(-grip * load, Math.min(grip * load, grip * load * side / 0.25));
                     double along = !wheel.castors() && !(b <= 0.0)
                        ? -Math.max(-0.45 * b * load, Math.min(0.45 * b * load, 0.45 * b * load * roll / 0.05))
                        : 0.0;
                     double Fx = across * ax + along * fx;
                     double Fz = across * az + along * fz;
                     if (Math.abs(Fx) + Math.abs(Fz) > 1.0) {
                        w.forceInSlice(this.handles[0], Fx, 0.0, Fz, px, py, pz);
                     }
                  }
               }
            }
         }
      }
   }

   public void brakes(double amount) {
      this.brakes = Math.max(0.0, Math.min(1.0, amount));
   }

   public double brakes() {
      return this.brakes;
   }

   public double wheelLoad(int i) {
      return this.wheelLoad[i];
   }

   public double wheelSpeed(int i) {
      return this.wheelSpeed[i];
   }

   public void flight(Mi8Airframe.Flight flight) {
      this.flight = flight;
   }

   public void motion(Mi8Part part, double[] out, int o) {
      System.arraycopy(this.motion, part.ordinal() * 16, out, o, 16);
   }

   public void carry(PhysicsWorld w, Mi8Flight f) {
      Vec3 centre = f.centre();
      double wx = this.motion[13];
      double wy = this.motion[14];
      double wz = this.motion[15];
      double ax = f.turnX;
      double ay = f.turnY;
      double az = f.turnZ;

      for (Mi8Part part : Mi8Part.values()) {
         int b = part.ordinal();
         int o = b * 16;
         if (this.attached(part) && w.containsBody(this.handles[b].id())) {
            MassProperties mass = w.aggregateMass(this.handles[b]);
            double m = mass.mass();
            double dx = this.motion[o + 7] - centre.x();
            double dy = this.motion[o + 8] - centre.y();
            double dz = this.motion[o + 9] - centre.z();
            double cx = wy * dz - wz * dy;
            double cy = wz * dx - wx * dz;
            double cz = wx * dy - wy * dx;
            double fx = m * (f.carryX + ay * dz - az * dy + wy * cz - wz * cy);
            double fy = m * (f.carryY + az * dx - ax * dz + wz * cx - wx * cz);
            double fz = m * (f.carryZ + ax * dy - ay * dx + wx * cy - wy * cx);
            double qx = this.motion[o + 3];
            double qy = this.motion[o + 4];
            double qz = this.motion[o + 5];
            double qw = this.motion[o + 6];
            double r00 = 1.0 - 2.0 * (qy * qy + qz * qz);
            double r01 = 2.0 * (qx * qy - qz * qw);
            double r02 = 2.0 * (qx * qz + qy * qw);
            double r10 = 2.0 * (qx * qy + qz * qw);
            double r11 = 1.0 - 2.0 * (qx * qx + qz * qz);
            double r12 = 2.0 * (qy * qz - qx * qw);
            double r20 = 2.0 * (qx * qz - qy * qw);
            double r21 = 2.0 * (qy * qz + qx * qw);
            double r22 = 1.0 - 2.0 * (qx * qx + qy * qy);
            double lx = r00 * ax + r10 * ay + r20 * az;
            double ly = r01 * ax + r11 * ay + r21 * az;
            double lz = r02 * ax + r12 * ay + r22 * az;
            Mat3 I = mass.inertia();
            double tx = I.xx() * lx + I.xy() * ly + I.xz() * lz;
            double ty = I.yx() * lx + I.yy() * ly + I.yz() * lz;
            double tz = I.zx() * lx + I.zy() * ly + I.zz() * lz;
            w.forceAndTorqueInSlice(this.handles[b], fx, fy, fz, r00 * tx + r01 * ty + r02 * tz, r10 * tx + r11 * ty + r12 * tz, r20 * tx + r21 * ty + r22 * tz);
         }
      }
   }

   public boolean rotorIntact() {
      return !this.rotorLost;
   }

   public void loseRotor() {
      this.rotorLost = true;
   }

   public boolean tailRotorIntact() {
      return !this.tailRotorLost && !this.broken[Mi8Part.TAIL_BOOM.ordinal()];
   }

   public void loseTailRotor() {
      this.tailRotorLost = true;
   }

   public PhysicsWorld world() {
      return this.world;
   }

   public String id() {
      return this.id;
   }

   public BodyHandle body(Mi8Part part) {
      return this.handles[part.ordinal()];
   }

   public BodyHandle fuselage() {
      return this.handles[0];
   }

   public List<BodyHandle> bodies() {
      return List.of(this.handles);
   }

   public Mi8Airframe.Joint joint(Mi8Part part) {
      return this.joints.get(part);
   }

   public boolean broken(Mi8Part part) {
      return this.broken[part.ordinal()];
   }

   public boolean attached(Mi8Part part) {
      for (Mi8Part c = part; c != null; c = c.carrier()) {
         if (this.broken[c.ordinal()]) {
            return false;
         }
      }

      return true;
   }

   public Mi8Part pieceOf(Mi8Part part) {
      Mi8Part piece = null;

      for (Mi8Part c = part; c != null; c = c.carrier()) {
         if (this.broken[c.ordinal()]) {
            piece = c;
         }
      }

      return piece;
   }

   public void strength(Mi8Part part, double fraction) {
      if (part != Mi8Part.FUSELAGE) {
         this.strength[part.ordinal()] = Math.max(0.0, Math.min(1.0, fraction));
      }
   }

   public StructuralIntegrity integrity(Mi8Part part) {
      return this.integrity[part.ordinal()];
   }

   public AirframeContacts contacts() {
      return this.contacts;
   }

   public void tearOff(Mi8Part part) {
      if (part != Mi8Part.FUSELAGE) {
         this.strength[part.ordinal()] = 0.0;
         this.overloaded[part.ordinal()] = true;
         this.integrity[part.ordinal()].breakNow();
      }
   }

   public double jointMoment(Mi8Part part) {
      return this.moment[part.ordinal()];
   }

   public double jointInPlaneMoment(Mi8Part part) {
      return this.planeMoment[part.ordinal()];
   }

   public BodyHandle carrier(Vec3 point) {
      return this.body(point.z() < -6.6 ? Mi8Part.TAIL_BOOM : Mi8Part.FUSELAGE);
   }

   public Vec3 toWorld(Vec3 point) {
      return this.world.state(this.carrier(point)).worldPoint(point);
   }

   private void unload(BodyHandle body, String key) {
      if (this.world.carriedMass(body).containsKey(key)) {
         this.world.removeCarriedMass(body, key);
      }
   }

   public void fuel(double kilograms) {
      this.fuel = Math.max(0.0, Math.min(2025.0, kilograms));
      if (this.fuel <= 0.0) {
         this.unload(this.fuselage(), "fuel");
      } else {
         this.world.putCarriedMass(this.fuselage(), MassElement.box("fuel", this.fuel, FUEL_CELLS, Quat.IDENTITY, new Vec3(3.6, 1.6, 5.0)));
      }
   }

   public double fuel() {
      return this.fuel;
   }

   public void store(int station, Loadout.Slot slot, Mi8Loadout loadout) {
      String key = "store/" + station;
      if (slot.empty()) {
         if (this.carried.remove(key)) {
            this.unload(this.fuselage(), key);
         }
      } else {
         this.carried.add(key);
         this.world
            .putCarriedMass(
               this.fuselage(),
               MassElement.box(
                  key,
                  slot.mass(),
                  loadout.center(station),
                  Quat.IDENTITY,
                  new Vec3(Math.max(0.2, slot.type().diameter()), Math.max(0.2, slot.type().diameter()), slot.type().length())
               )
            );
      }
   }

   public void outriggers(Mi8Variant variant) {
      if (variant.outriggerMass <= 0.0) {
         if (this.carried.remove("outriggers")) {
            this.unload(this.fuselage(), "outriggers");
         }
      } else {
         this.carried.add("outriggers");
         this.world
            .putCarriedMass(
               this.fuselage(), MassElement.box("outriggers", variant.outriggerMass, new Vec3(0.0, 1.75, -0.65), Quat.IDENTITY, new Vec3(8.8, 1.4, 1.9))
            );
      }
   }

   public void crew(int station, boolean aboard) {
      String key = "crew/" + station;
      Vec3 seat = Mi8Definition.INSTANCE.crew().get(station).seat();
      if (aboard) {
         this.world.putCarriedMass(this.fuselage(), MassElement.box(key, 100.0, seat.add(new Vec3(0.0, 0.4, -0.05)), Quat.IDENTITY, new Vec3(0.45, 0.9, 0.4)));
      } else {
         this.unload(this.fuselage(), key);
      }
   }

   public double totalMass() {
      double m = 0.0;

      for (BodyHandle h : this.handles) {
         m += this.world.aggregateMass(h).mass();
      }

      return m;
   }

   public Vec3 centerOfMass() {
      double m = 0.0;
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      for (BodyHandle b : this.handles) {
         MassProperties mass = this.world.aggregateMass(b);
         Vec3 c = this.world.state(b).worldPoint(mass.center());
         m += mass.mass();
         x += mass.mass() * c.x();
         y += mass.mass() * c.y();
         z += mass.mass() * c.z();
      }

      return new Vec3(x / m, y / m, z / m);
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.contacts.close();
         this.world.removeSliceHook(this.sliceHook);
         this.world.removeStepHook(this.stepHook);

         for (Mi8Airframe.Joint joint : this.joints.values()) {
            if (this.world.hasCompliantJoint(joint.id())) {
               this.world.breakCompliantJoint(joint.id());
            }
         }

         for (BodyHandle h : this.handles) {
            if (this.world.containsBody(h.id())) {
               this.world.removeBody(h);
            }
         }
      }
   }

   @FunctionalInterface
   public interface Flight {
      void slice(Mi8Airframe var1, PhysicsWorld var2, double var3);
   }

   public record Joint(Mi8Airframe.Member member, String id, Vec3 stiffness, Vec3 damping) {
   }

   public record Member(
      Mi8Part part,
      Vec3 anchor,
      Vec3 axisX,
      Vec3 axisY,
      double torsionHz,
      double inPlaneHz,
      double bendingHz,
      double breakMoment,
      double breakInPlaneMoment,
      Vec3 stiffness,
      double bendingDamping
   ) {
      Member(
         Mi8Part part, Vec3 anchor, Vec3 axisX, Vec3 axisY, double torsionHz, double inPlaneHz, double bendingHz, double breakMoment, double breakInPlaneMoment
      ) {
         this(part, anchor, axisX, axisY, torsionHz, inPlaneHz, bendingHz, breakMoment, breakInPlaneMoment, null, 0.0);
      }
   }

   public record Wheel(Mi8Part leg, Vec3 centre, double radius, double arm, boolean castors) {
   }
}
