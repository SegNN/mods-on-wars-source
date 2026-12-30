package ivf.aircraft.ah1z;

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
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Ah1zAirframe implements AutoCloseable {
   public static final Vec3 ROTOR_HUB = Ah1zPoints.ROTOR_HUB;
   public static final Vec3 TAIL_ROTOR_HUB = Ah1zPoints.TAIL_ROTOR_HUB;
   public static final double CLEAR = 20.0;
   public static final double SEPARATION = 3.0;
   public static final double DAMPING_RATIO = 0.05;
   public static final double LIMIT_LOAD_FACTOR = 3.5;
   public static final double SAFETY = 1.5;
   public static final double TAIL_ROTOR_THRUST = 9500.0;
   private static final double SKID_BEND = 400000.0;
   private static final double SKID_STIFF = 5000000.0;
   private static final double SKID_DAMPING = 50000.0;
   private static final double SKID_BREAK = 300000.0;
   private static final double SKID_FRICTION = 0.35;
   private static final double TAIL_SKID_BEND = 90000.0;
   private static final double TAIL_SKID_STIFF = 1000000.0;
   private static final double TAIL_SKID_DAMPING = 2000.0;
   private static final double TAIL_SKID_BREAK = 25000.0;
   public static final List<Ah1zAirframe.Member> MEMBERS = List.of(
      new Ah1zAirframe.Member(Ah1zPart.TAIL_BOOM, new Vec3(0.0, 2.0, -3.2), Vec3.Z, Vec3.Y, 14.0, 8.0, 7.0, 119000.0, 127000.0),
      new Ah1zAirframe.Member(Ah1zPart.WING_LEFT, new Vec3(0.75, 2.1, 0.05), Vec3.X, Vec3.Y, 18.0, 14.0, 10.0, 59000.0, 40000.0),
      new Ah1zAirframe.Member(Ah1zPart.WING_RIGHT, new Vec3(-0.75, 2.1, 0.05), Vec3.X.multiply(-1.0), Vec3.Y, 18.0, 14.0, 10.0, 59000.0, 40000.0),
      new Ah1zAirframe.Member(
         Ah1zPart.SKID_LEFT, new Vec3(0.55, 1.1, 0.54), Vec3.X, Vec3.Y, 0.0, 0.0, 0.0, 300000.0, 300000.0, new Vec3(5000000.0, 5000000.0, 400000.0), 50000.0
      ),
      new Ah1zAirframe.Member(
         Ah1zPart.SKID_RIGHT,
         new Vec3(-0.55, 1.1, 0.54),
         Vec3.X.multiply(-1.0),
         Vec3.Y,
         0.0,
         0.0,
         0.0,
         300000.0,
         300000.0,
         new Vec3(5000000.0, 5000000.0, 400000.0),
         50000.0
      ),
      new Ah1zAirframe.Member(
         Ah1zPart.TAIL_SKID,
         new Vec3(0.0, 1.67, -11.17),
         Vec3.Z.multiply(-1.0),
         Vec3.Y,
         0.0,
         0.0,
         0.0,
         25000.0,
         25000.0,
         new Vec3(1000000.0, 1000000.0, 90000.0),
         2000.0
      )
   );
   private static final int N = Ah1zPart.values().length;
   private static final int M = 16;
   private final PhysicsWorld world;
   private final String id;
   private final BodyHandle[] handles = new BodyHandle[N];
   private final Map<Ah1zPart, Ah1zAirframe.Joint> joints = new EnumMap<>(Ah1zPart.class);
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
   private volatile Ah1zAirframe.Flight flight;
   private boolean rotorLost;
   private boolean tailRotorLost;
   private boolean closed;
   private double fuel;
   public static final Vec3 FUEL_CELLS = new Vec3(0.0, 1.4, -0.4);
   public static final double FULL_FUEL = 1250.0;
   private int rounds = -1;

   public Ah1zAirframe(PhysicsWorld world, String id, Vec3 position, Quat rotation, Vec3 velocity, Vec3 angularVelocity) {
      this.world = Objects.requireNonNull(world);
      this.id = Objects.requireNonNull(id);
      Map<Ah1zPart, Ah1zMassModel.BodyParts> parts = Ah1zMassModel.bodies();
      Arrays.fill(this.loose, Double.NaN);
      Arrays.fill(this.strength, 1.0);

      for (int n = 0; n < N; n++) {
         this.integrity[n] = new StructuralIntegrity();
      }

      PhysicsWorld.TopologyBatch topology = world.batchTopology();

      try {
         for (Ah1zPart part : Ah1zPart.values()) {
            Ah1zMassModel.BodyParts body = parts.get(part);
            Vec3 com = position.add(rotation.rotate(body.mass().center()));
            Vec3 v = velocity.add(angularVelocity.cross(com.subtract(position)));
            this.handles[part.ordinal()] = world.addBody(
               new BodyDefinition(
                  id + part.key(),
                  body.shapes(),
                  body.mass(),
                  position,
                  rotation,
                  v,
                  angularVelocity,
                  part != Ah1zPart.SKID_LEFT && part != Ah1zPart.SKID_RIGHT ? 0.6 : 0.35,
                  0.05
               )
            );
         }

         for (Ah1zAirframe.Member member : MEMBERS) {
            this.addJoint(member, position, rotation);
         }
      } finally {
         topology.close();
      }

      world.excludeInternalContacts(this.bodies());
      boolean[] skid = new boolean[N];
      skid[Ah1zPart.SKID_LEFT.ordinal()] = skid[Ah1zPart.SKID_RIGHT.ordinal()] = skid[Ah1zPart.TAIL_SKID.ordinal()] = true;
      this.contacts = new AirframeContacts(world, List.of(this.handles), this.integrity, skid);
      world.addStepHook(this.stepHook);
      world.addSliceHook(this.sliceHook);
   }

   private void addJoint(Ah1zAirframe.Member member, Vec3 position, Quat rotation) {
      Ah1zPart part = member.part();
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
      this.joints.put(part, new Ah1zAirframe.Joint(member, jid, k, c));
   }

   private static double axial(Mat3 inertia, double mass, Vec3 com, Vec3 point, Vec3 axis) {
      Vec3 d = com.subtract(point);
      Vec3 perp = d.subtract(axis.multiply(d.dot(axis)));
      return axis.dot(inertia.multiply(axis)) + mass * perp.dot(perp);
   }

   private void step(PhysicsWorld w) {
      if (!this.closed) {
         boolean[] disconnected = new boolean[N];

         for (Ah1zPart p : Ah1zPart.values()) {
            disconnected[p.ordinal()] = !this.attached(p);
         }

         this.contacts.step(disconnected);

         for (int n = 1; n < N; n++) {
            if (this.integrity[n].failed()) {
               this.overloaded[n] = true;
            }
         }

         for (Ah1zPart part : Ah1zPart.values()) {
            if (this.overloaded[part.ordinal()] && !this.broken[part.ordinal()]) {
               Ah1zAirframe.Joint joint = this.joints.get(part);
               if (joint != null && w.hasCompliantJoint(joint.id())) {
                  w.breakCompliantJoint(joint.id(), false);
               }

               this.broken[part.ordinal()] = true;
               this.loose[part.ordinal()] = 0.0;
            }
         }

         BodyHandle fuselage = this.handles[0];

         for (Ah1zPart partx : Ah1zPart.values()) {
            if (!Double.isNaN(this.loose[partx.ordinal()])) {
               BodyHandle h = this.handles[partx.ordinal()];
               this.loose[partx.ordinal()] += w.config().fixedStep();
               if (!w.containsBody(h.id())) {
                  this.loose[partx.ordinal()] = Double.NaN;
               } else if (!(this.loose[partx.ordinal()] < 3.0) || !(w.state(h).position().subtract(w.state(fuselage).position()).length() < 20.0)) {
                  ArrayList<BodyHandle> freed = new ArrayList<>();

                  for (Ah1zPart q : Ah1zPart.values()) {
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
         Ah1zAirframe.Flight f = this.flight;
         if (f != null) {
            f.slice(this, w, dt);
         }
      }
   }

   private void monitorJoints(double dt) {
      double mass = 0.0;

      for (Ah1zPart p : Ah1zPart.values()) {
         if (this.attached(p)) {
            mass += this.world.aggregateMass(this.handles[p.ordinal()]).mass();
         }
      }

      double factor = 8390.0 / Math.max(1.0, mass);
      double g = this.contacts.gRatio(3.5 * factor, 1.5 * factor);

      for (Ah1zAirframe.Joint joint : this.joints.values()) {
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
            Ah1zAirframe.Member m = joint.member();
            Vec3 y = m.axisY();
            Vec3 z = m.axisX().cross(y);
            this.inPlane[b] = vx * y.x() + vy * y.y() + vz * y.z();
            this.bending[b] = vx * z.x() + vy * z.y() + vz * z.z();
            this.moment[b] = joint.stiffness().z() * this.bending[b] + joint.damping().z() * (lx * z.x() + ly * z.y() + lz * z.z());
            this.planeMoment[b] = joint.stiffness().y() * this.inPlane[b] + joint.damping().y() * (lx * y.x() + ly * y.y() + lz * y.z());
            if (!this.world.frozen(this.handles[b]) || !this.world.frozen(this.handles[joint.member().part().carrier().ordinal()])) {
               boolean gear = m.part() == Ah1zPart.SKID_LEFT || m.part() == Ah1zPart.SKID_RIGHT || m.part() == Ah1zPart.TAIL_SKID;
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

   public void flight(Ah1zAirframe.Flight flight) {
      this.flight = flight;
   }

   public void motion(Ah1zPart part, double[] out, int o) {
      System.arraycopy(this.motion, part.ordinal() * 16, out, o, 16);
   }

   public boolean rotorIntact() {
      return !this.rotorLost;
   }

   public void loseRotor() {
      this.rotorLost = true;
   }

   public boolean tailRotorIntact() {
      return !this.tailRotorLost && !this.broken[Ah1zPart.TAIL_BOOM.ordinal()];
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

   public BodyHandle body(Ah1zPart part) {
      return this.handles[part.ordinal()];
   }

   public BodyHandle fuselage() {
      return this.handles[0];
   }

   public List<BodyHandle> bodies() {
      return List.of(this.handles);
   }

   public Ah1zAirframe.Joint joint(Ah1zPart part) {
      return this.joints.get(part);
   }

   public boolean broken(Ah1zPart part) {
      return this.broken[part.ordinal()];
   }

   public boolean attached(Ah1zPart part) {
      for (Ah1zPart c = part; c != null; c = c.carrier()) {
         if (this.broken[c.ordinal()]) {
            return false;
         }
      }

      return true;
   }

   public Ah1zPart pieceOf(Ah1zPart part) {
      Ah1zPart piece = null;

      for (Ah1zPart c = part; c != null; c = c.carrier()) {
         if (this.broken[c.ordinal()]) {
            piece = c;
         }
      }

      return piece;
   }

   public void strength(Ah1zPart part, double fraction) {
      if (part != Ah1zPart.FUSELAGE) {
         this.strength[part.ordinal()] = Math.max(0.0, Math.min(1.0, fraction));
      }
   }

   public StructuralIntegrity integrity(Ah1zPart part) {
      return this.integrity[part.ordinal()];
   }

   public AirframeContacts contacts() {
      return this.contacts;
   }

   public void tearOff(Ah1zPart part) {
      if (part != Ah1zPart.FUSELAGE) {
         this.strength[part.ordinal()] = 0.0;
         this.overloaded[part.ordinal()] = true;
         this.integrity[part.ordinal()].breakNow();
      }
   }

   public double jointMoment(Ah1zPart part) {
      return this.moment[part.ordinal()];
   }

   public double jointInPlaneMoment(Ah1zPart part) {
      return this.planeMoment[part.ordinal()];
   }

   public BodyHandle carrier(Vec3 point) {
      for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
         if (Ah1zPoints.PYLONS.get(i).subtract(point).length() < 1.0E-6) {
            return this.body(point.x() > 0.0 ? Ah1zPart.WING_LEFT : Ah1zPart.WING_RIGHT);
         }
      }

      return this.body(Ah1zPart.FUSELAGE);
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
      this.fuel = Math.max(0.0, Math.min(1250.0, kilograms));
      if (this.fuel <= 0.0) {
         this.unload(this.fuselage(), "fuel");
      } else {
         this.world.putCarriedMass(this.fuselage(), MassElement.box("fuel", this.fuel, FUEL_CELLS, Quat.IDENTITY, new Vec3(1.1, 0.7, 2.0)));
      }
   }

   public double fuel() {
      return this.fuel;
   }

   public void ammunition(int count) {
      count = Math.max(0, Math.min(750, count));
      if (count != this.rounds) {
         this.rounds = count;
         if (count == 0) {
            this.unload(this.fuselage(), "ammunition");
         } else {
            this.world
               .putCarriedMass(
                  this.fuselage(), MassElement.box("ammunition", count * 0.285, Ah1zMassModel.MAGAZINE, Quat.IDENTITY, Ah1zMassModel.MAGAZINE_SIZE)
               );
         }
      }
   }

   public int ammunition() {
      return this.rounds;
   }

   public void crew(int station, boolean aboard) {
      String key = "crew/" + station;
      Vec3 seat = Ah1zDefinition.INSTANCE.crew().get(station).seat();
      if (aboard) {
         this.world.putCarriedMass(this.fuselage(), MassElement.box(key, 100.0, seat.add(new Vec3(0.0, 0.4, -0.05)), Quat.IDENTITY, new Vec3(0.45, 0.9, 0.4)));
      } else {
         this.unload(this.fuselage(), key);
      }
   }

   public void store(int station, Loadout.Slot slot, Ah1zLoadout loadout) {
      String key = "store/" + station;
      BodyHandle wing = this.carrier(Ah1zPoints.PYLONS.get(station));
      if (slot.empty()) {
         this.unload(wing, key);
      } else {
         this.world
            .putCarriedMass(
               wing, MassElement.box(key, slot.mass(), loadout.center(station), Ah1zLoadout.rotation(station), new Vec3(0.4, 0.4, slot.type().length()))
            );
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

         for (Ah1zAirframe.Joint joint : this.joints.values()) {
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
      void slice(Ah1zAirframe var1, PhysicsWorld var2, double var3);
   }

   public record Joint(Ah1zAirframe.Member member, String id, Vec3 stiffness, Vec3 damping) {
   }

   public record Member(
      Ah1zPart part,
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
         Ah1zPart part,
         Vec3 anchor,
         Vec3 axisX,
         Vec3 axisY,
         double torsionHz,
         double inPlaneHz,
         double bendingHz,
         double breakMoment,
         double breakInPlaneMoment
      ) {
         this(part, anchor, axisX, axisY, torsionHz, inPlaneHz, bendingHz, breakMoment, breakInPlaneMoment, null, 0.0);
      }
   }
}
