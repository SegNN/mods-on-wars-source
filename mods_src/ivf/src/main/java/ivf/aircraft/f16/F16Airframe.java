package ivf.aircraft.f16;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.FuelFeed;
import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.damage.StructuralIntegrity;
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
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.DoubleSupplier;

public final class F16Airframe implements AirframeMounts, AutoCloseable {
   private static final F16Part[] PARTS = F16Part.values();
   private static final int N = PARTS.length;
   private static final int M = 16;
   private final PhysicsWorld world;
   private final F16Airframe.Options options;
   private final BodyHandle[] handles = new BodyHandle[N];
   private final Map<F16Part, F16Airframe.Joint> joints = new EnumMap<>(F16Part.class);
   private final F16Aerodynamics aero = new F16Aerodynamics();
   private final F16Actuators actuators = new F16Actuators(this.aero);
   private final F16Flcs flcs;
   private final F110 engine = new F110();
   private final double[] motion = new double[N * 16];
   private final double nozzleX = F16Points.NOZZLE_EXIT.x();
   private final double nozzleY = F16Points.NOZZLE_EXIT.y();
   private volatile F16Controls controls = F16Controls.PARKED;
   private Vec3 wind = Vec3.ZERO;
   private final PhysicsWorld.SliceHook sliceHook = this::slice;
   private final PhysicsWorld.StepHook stepHook = this::step;
   private boolean closed;
   private final double[] bending = new double[N];
   private final double[] inPlane = new double[N];
   private final double[] torsion = new double[N];
   private final double[] moment = new double[N];
   private final double[] planeMoment = new double[N];
   private final boolean[] overloaded = new boolean[N];
   private final boolean[] broken = new boolean[N];
   private final double[] strength = new double[N];
   private final StructuralIntegrity[] integrity = new StructuralIntegrity[N];
   private final AirframeContacts contacts;
   private final double[][] jointAxes = new double[N][];
   private final double[] loose = new double[N];
   public static final double CLEAR = 20.0;
   public static final double SEPARATION = 3.0;
   private double trueAirspeed;
   private double indicatedAirspeed;
   private double mach;
   private double altitude;
   private double verticalSpeed;
   private double loadFactor;
   private double angleOfAttack;
   private double sideslip;
   private double density;
   private double pressure;
   private double mass;
   private double specificForce;
   private double lastVx;
   private double lastVy;
   private double lastVz;
   private double filteredNz;
   private boolean haveVelocity;
   private long lastStep;
   private volatile boolean weightOnWheels;
   private static final int[] CARRIERS = Arrays.stream(F16Part.values()).mapToInt(p -> p.carrier() == null ? 0 : p.carrier().ordinal()).toArray();
   private boolean airless;
   private double settling;
   private volatile boolean engineFuel;

   public F16Airframe(PhysicsWorld world, Vec3 position, Quat rotation, Vec3 velocity, Vec3 angularVelocity, F16Airframe.Options options) {
      Arrays.fill(this.loose, Double.NaN);
      this.loadFactor = 1.0;
      this.density = 1.225;
      this.pressure = 101325.0;
      this.filteredNz = 1.0;
      this.lastStep = -1L;
      this.engineFuel = true;
      this.world = Objects.requireNonNull(world);
      this.options = Objects.requireNonNull(options);
      Map<F16Part, F16MassModel.BodyParts> parts = F16MassModel.bodies(options.pilot());
      PhysicsWorld.TopologyBatch topology = world.batchTopology();

      try {
         for (F16Part part : F16Part.values()) {
            F16MassModel.BodyParts body = parts.get(part);
            Vec3 com = position.add(rotation.rotate(body.mass().center()));
            Vec3 v = velocity.add(angularVelocity.cross(com.subtract(position)));
            this.handles[part.ordinal()] = world.addBody(
               new BodyDefinition(options.id() + "/" + part.name().toLowerCase(), body.shapes(), body.mass(), position, rotation, v, angularVelocity, 0.5, 0.05)
            );
            this.strength[part.ordinal()] = 1.0;
            this.integrity[part.ordinal()] = new StructuralIntegrity();
         }

         for (F16Structure.Member member : F16Structure.MEMBERS) {
            this.addJoint(member, position, rotation);
         }
      } finally {
         topology.close();
      }

      if (options.seal()) {
         world.excludeInternalContacts(this.bodies());
      }

      ArrayList<MassElement> elements = new ArrayList<>();

      for (F16Part part : F16Part.values()) {
         MassProperties m = parts.get(part).mass();
         elements.add(new MassElement(part.name(), m.mass(), m.center(), Quat.IDENTITY, m.inertia()));
      }

      MassProperties all = MassProperties.from(elements);
      this.mass = all.mass();
      this.flcs = new F16Flcs(this.aero, this.actuators, all.mass(), all.inertia().xx(), all.inertia().zz(), all.inertia().yy());
      this.flcs.mass = this.mass;
      this.contacts = new AirframeContacts(world, List.of(this.handles), this.integrity, new boolean[N]);
      world.addStepHook(this.stepHook);
      world.addSliceHook(this.sliceHook);
   }

   public void seal(Collection<BodyHandle> more) {
      ArrayList<BodyHandle> all = new ArrayList<>(this.bodies());
      all.addAll(more);
      this.world.excludeInternalContacts(all);
   }

   private void addJoint(F16Structure.Member member, Vec3 position, Quat rotation) {
      F16Part part = member.part();
      F16Part carrier = part.carrier();
      ArrayList<F16Part> swinging = new ArrayList<>();
      swinging.add(part);
      if (part == F16Part.TAIL) {
         swinging.add(F16Part.STAB_LEFT);
         swinging.add(F16Part.STAB_RIGHT);
         swinging.add(F16Part.FIN);
      }

      Vec3 x = member.axisX();
      Vec3 y = member.axisY();
      Vec3 z = x.cross(y);
      double ix = 0.0;
      double iy = 0.0;
      double iz = 0.0;

      for (F16Part p : swinging) {
         MassProperties mass = this.world.definition(this.handles[p.ordinal()]).mass();
         ix += axial(mass.inertia(), mass.mass(), mass.center(), member.anchor(), x);
         iy += axial(mass.inertia(), mass.mass(), mass.center(), member.anchor(), y);
         iz += axial(mass.inertia(), mass.mass(), mass.center(), member.anchor(), z);
      }

      double wt = (Math.PI * 2) * member.torsionHz();
      double wp = (Math.PI * 2) * member.inPlaneHz();
      double wb = (Math.PI * 2) * member.bendingHz();
      Vec3 k = new Vec3(wt * wt * ix, wp * wp * iy, wb * wb * iz);
      double zeta = 0.03;
      Vec3 c = new Vec3(2.0 * zeta * Math.sqrt(k.x() * ix), 2.0 * zeta * Math.sqrt(k.y() * iy), 2.0 * zeta * Math.sqrt(k.z() * iz));
      String id = this.options.id() + "/joint/" + part.name().toLowerCase();
      this.world
         .addCompliantJoint(
            new CompliantJointDefinition(
               id,
               this.handles[carrier.ordinal()],
               this.handles[part.ordinal()],
               position.add(rotation.rotate(member.anchor())),
               rotation.rotate(x),
               rotation.rotate(y),
               k,
               c
            )
         );
      this.joints.put(part, new F16Airframe.Joint(part, id, k, c, 1.5 * member.limitMoment(), 1.5 * member.limitInPlaneMoment(), member.anchor(), x, y));
      this.jointAxes[part.ordinal()] = new double[]{x.x(), x.y(), x.z(), y.x(), y.y(), y.z(), z.x(), z.y(), z.z()};
   }

   private boolean attached(F16Part part, F16Part root) {
      for (F16Part c = part; c != null; c = c.carrier()) {
         if (c == root) {
            return true;
         }

         if (this.broken[c.ordinal()]) {
            return false;
         }
      }

      return false;
   }

   private static double axial(Mat3 inertia, double mass, Vec3 com, Vec3 point, Vec3 axis) {
      Vec3 d = com.subtract(point);
      Vec3 perp = d.subtract(axis.multiply(d.dot(axis)));
      return axis.dot(inertia.multiply(axis)) + mass * perp.dot(perp);
   }

   private void step(PhysicsWorld w) {
      if (!this.closed) {
         boolean[] disconnected = new boolean[N];

         for (F16Part p : F16Part.values()) {
            disconnected[p.ordinal()] = !this.attached(p, F16Part.FUSELAGE);
         }

         this.contacts.step(disconnected);

         for (int n = 1; n < N; n++) {
            if (this.integrity[n].failed()) {
               this.overloaded[n] = true;
            }
         }

         for (F16Part part : F16Part.values()) {
            if (this.overloaded[part.ordinal()] && !this.broken[part.ordinal()]) {
               F16Airframe.Joint joint = this.joints.get(part);
               if (w.hasCompliantJoint(joint.id())) {
                  w.breakCompliantJoint(joint.id(), false);
               }

               this.broken[part.ordinal()] = true;
               this.loose[part.ordinal()] = 0.0;
            }
         }

         BodyHandle fuselage = this.handles[F16Part.FUSELAGE.ordinal()];

         for (F16Part partx : F16Part.values()) {
            if (!Double.isNaN(this.loose[partx.ordinal()])) {
               BodyHandle h = this.handles[partx.ordinal()];
               this.loose[partx.ordinal()] += w.config().fixedStep();
               if (!w.containsBody(h.id())) {
                  this.loose[partx.ordinal()] = Double.NaN;
               } else if (!(this.loose[partx.ordinal()] < 3.0) || !(w.state(h).position().subtract(w.state(fuselage).position()).length() < 20.0)) {
                  ArrayList<BodyHandle> freed = new ArrayList<>();

                  for (F16Part q : F16Part.values()) {
                     if (this.attached(q, partx) && w.containsBody(this.handles[q.ordinal()].id())) {
                        freed.add(this.handles[q.ordinal()]);
                     }
                  }

                  w.releaseAssemblyMembers(freed);
                  this.loose[partx.ordinal()] = Double.NaN;
               }
            }
         }

         double m = 0.0;

         for (F16Part p : F16Part.values()) {
            if (this.attached(p, F16Part.FUSELAGE) && w.containsBody(this.handles[p.ordinal()].id())) {
               m += w.aggregateMass(this.handles[p.ordinal()]).mass();
            }
         }

         this.mass = m;
         this.flcs.mass = m;
         w.readMotion(fuselage, this.motion, 0);
         double h = this.motion[8] - this.options.seaLevelY();
         this.density = Atmosphere.density(h);
         this.aero.density = this.density;
         this.aero.speedOfSound = Atmosphere.speedOfSound(h);
         this.aero.kinematicViscosity = Atmosphere.viscosity(h) / this.density;
         double k = 4.0;
         double vx = (this.motion[10] - this.wind.x()) * k;
         double vy = (this.motion[11] - this.wind.y()) * k;
         double vz = (this.motion[12] - this.wind.z()) * k;
         double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
         this.pressure = Atmosphere.pressure(h);
         double temperature = Atmosphere.temperature(h);
         double flightMach = speed / this.aero.speedOfSound;
         this.aero.pressure = this.pressure;
         this.aero.intakeFlow = this.engine.airFlow(this.pressure, temperature, flightMach);
         this.aero.updateFriction(speed);
         double groundY = this.options.ground() == null ? this.options.seaLevelY() : this.options.ground().getAsDouble();
         this.aero.groundHeight = Double.isFinite(groundY) ? Math.max(0.1, this.motion[8] - groundY) : Double.POSITIVE_INFINITY;
         double dt = w.config().fixedStep();
         if (this.haveVelocity && w.stepIndex() == this.lastStep + 1L) {
            double ax = (this.motion[10] - this.lastVx) / dt;
            double ay = (this.motion[11] - this.lastVy) / dt + 9.80665;
            double az = (this.motion[12] - this.lastVz) / dt;
            double qx = this.motion[3];
            double qy = this.motion[4];
            double qz = this.motion[5];
            double qw = this.motion[6];
            double ux = 2.0 * (qx * qy - qz * qw);
            double uy = 1.0 - 2.0 * (qx * qx + qz * qz);
            double uz = 2.0 * (qy * qz + qx * qw);
            double nz = (ax * ux + ay * uy + az * uz) / 9.80665;
            this.filteredNz = this.filteredNz + (nz - this.filteredNz) * Math.min(1.0, dt / 0.1);
            this.loadFactor = this.filteredNz;
         }

         this.lastVx = this.motion[10];
         this.lastVy = this.motion[11];
         this.lastVz = this.motion[12];
         this.haveVelocity = true;
         this.trueAirspeed = speed;
         this.indicatedAirspeed = speed * Math.sqrt(this.density / 1.225);
         this.mach = flightMach;
         this.altitude = h;
         this.verticalSpeed = this.motion[11] * k;
         this.lastStep = w.stepIndex();
      }
   }

   private void slice(PhysicsWorld w, double dt) {
      if (!this.closed) {
         for (int b = 0; b < N; b++) {
            BodyHandle handle = this.handles[b];
            int o = b * 16;
            w.readMotion(handle, this.motion, o);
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
            double k = 3.0;
            double wx = this.motion[o + 13];
            double wy = this.motion[o + 14];
            double wz = this.motion[o + 15];
            int r = b;

            while (r != 0 && !this.broken[r]) {
               r = CARRIERS[r];
            }

            r *= 16;
            double vx = this.motion[o + 10] - this.wind.x() + k * (this.motion[r + 10] - this.wind.x());
            double vy = this.motion[o + 11] - this.wind.y() + k * (this.motion[r + 11] - this.wind.y());
            double vz = this.motion[o + 12] - this.wind.z() + k * (this.motion[r + 12] - this.wind.z());
            this.aero.velocityX[b] = r00 * vx + r10 * vy + r20 * vz;
            this.aero.velocityY[b] = r01 * vx + r11 * vy + r21 * vz;
            this.aero.velocityZ[b] = r02 * vx + r12 * vy + r22 * vz;
            this.aero.omegaX[b] = r00 * wx + r10 * wy + r20 * wz;
            this.aero.omegaY[b] = r01 * wx + r11 * wy + r21 * wz;
            this.aero.omegaZ[b] = r02 * wx + r12 * wy + r22 * wz;
            Vec3 com = w.aggregateMass(handle).center();
            this.aero.comX[b] = com.x();
            this.aero.comY[b] = com.y();
            this.aero.comZ[b] = com.z();
         }

         F16Controls c = this.controls;
         int f = F16Part.FUSELAGE.ordinal();
         double airspeed = Math.sqrt(
            this.aero.velocityX[f] * this.aero.velocityX[f] + this.aero.velocityY[f] * this.aero.velocityY[f] + this.aero.velocityZ[f] * this.aero.velocityZ[f]
         );
         double m = airspeed / this.aero.speedOfSound;
         this.flcs.dynamicPressure = 0.5 * this.aero.density * airspeed * airspeed;
         this.flcs.airspeed = airspeed;
         this.flcs.mach = m;
         this.flcs.staticPressure = this.pressure;
         this.flcs.alpha = this.angleOfAttack;
         this.flcs.beta = this.sideslip;
         this.flcs.loadFactor = this.specificForce;
         this.flcs.weightOnWheels = this.weightOnWheels;
         this.flcs.rollRate = this.aero.omegaZ[f];
         this.flcs.pitchRate = -this.aero.omegaX[f];
         this.flcs.yawRate = -this.aero.omegaY[f];
         if (!this.airless && !w.frozen(this.handles[f])) {
            this.flcs.update(dt, c);
         } else {
            this.flcs.standBy(c);
         }

         this.actuators.update(dt);
         this.aero.slice(dt);
         this.engine.update(dt, c.throttle(), c.afterburner(), c.engineOn() && this.engineFuel, this.altitude, m, airspeed, this.options.fuel());
         double t = this.engine.thrust();
         double rx = this.nozzleX - this.aero.comX[f];
         double ry = this.nozzleY - this.aero.comY[f];
         this.aero.forceZ[f] = this.aero.forceZ[f] + t;
         this.aero.torqueX[f] = this.aero.torqueX[f] + ry * t;
         this.aero.torqueY[f] = this.aero.torqueY[f] - rx * t;
         double hr = this.engine.rotorMomentum();
         this.aero.torqueX[f] = this.aero.torqueX[f] - this.aero.omegaY[f] * hr;
         this.aero.torqueY[f] = this.aero.torqueY[f] + this.aero.omegaX[f] * hr;
         if (this.airless) {
            Arrays.fill(this.aero.forceX, 0.0);
            Arrays.fill(this.aero.forceY, 0.0);
            Arrays.fill(this.aero.forceZ, 0.0);
            Arrays.fill(this.aero.torqueX, 0.0);
            Arrays.fill(this.aero.torqueY, 0.0);
            Arrays.fill(this.aero.torqueZ, 0.0);
         }

         double up = 0.0;

         for (int b = 0; b < N; b++) {
            int o = b * 16;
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
            double fx = this.aero.forceX[b];
            double fy = this.aero.forceY[b];
            double fz = this.aero.forceZ[b];
            double tx = this.aero.torqueX[b];
            double ty = this.aero.torqueY[b];
            double tz = this.aero.torqueZ[b];
            if (this.attached(PARTS[b], F16Part.FUSELAGE)) {
               up += fy;
            }

            if ((fx != 0.0 || fy != 0.0 || fz != 0.0 || tx != 0.0 || ty != 0.0 || tz != 0.0)
               && (
                  !(Math.abs(fx) + Math.abs(fy) + Math.abs(fz) < 500.0)
                     || !(Math.abs(tx) + Math.abs(ty) + Math.abs(tz) < 500.0)
                     || !w.sleeping(this.handles[b])
               )) {
               w.forceAndTorqueInSlice(
                  this.handles[b],
                  r00 * fx + r01 * fy + r02 * fz,
                  r10 * fx + r11 * fy + r12 * fz,
                  r20 * fx + r21 * fy + r22 * fz,
                  r00 * tx + r01 * ty + r02 * tz,
                  r10 * tx + r11 * ty + r12 * tz,
                  r20 * tx + r21 * ty + r22 * tz
               );
            }
         }

         this.specificForce = up / (Math.max(1.0, this.mass) * 9.80665);
         this.monitorJoints(dt);
         if (this.settling > 0.0 && !this.world.frozen(this.handles[0])) {
            this.settling -= dt;
         }

         if (this.lastStep < 0L) {
            this.lastStep = w.stepIndex();
         }

         double vx = this.aero.velocityX[f];
         double vy = this.aero.velocityY[f];
         double vz = this.aero.velocityZ[f];
         this.angleOfAttack = Math.atan2(-vy, vz);
         this.sideslip = airspeed > 1.0E-6 ? Math.asin(Math.max(-1.0, Math.min(1.0, -vx / airspeed))) : 0.0;
      }
   }

   private void monitorJoints(double dt) {
      double total = 0.0;

      for (F16Part p : PARTS) {
         if (this.attached(p, F16Part.FUSELAGE)) {
            total += this.world.aggregateMass(this.handles[p.ordinal()]).mass();
         }
      }

      double factor = 12020.0 / Math.max(1.0, total);
      double g = this.airless ? 0.0 : this.contacts.gRatio(9.0 * factor, 3.0 * factor);

      for (F16Part part : PARTS) {
         F16Airframe.Joint joint = this.joints.get(part);
         if (joint != null) {
            int b = joint.part().ordinal();
            int a = joint.part().carrier().ordinal();
            if (this.attached(joint.part(), F16Part.FUSELAGE)) {
               int oa = a * 16;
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
               double[] e = this.jointAxes[b];
               this.torsion[b] = vx * e[0] + vy * e[1] + vz * e[2];
               this.inPlane[b] = vx * e[3] + vy * e[4] + vz * e[5];
               this.bending[b] = vx * e[6] + vy * e[7] + vz * e[8];
               double rateY = lx * e[3] + ly * e[4] + lz * e[5];
               double rateZ = lx * e[6] + ly * e[7] + lz * e[8];
               this.moment[b] = joint.stiffness().z() * this.bending[b] + joint.damping().z() * rateZ;
               this.planeMoment[b] = joint.stiffness().y() * this.inPlane[b] + joint.damping().y() * rateY;
               if ((!this.world.frozen(this.handles[a]) || !this.world.frozen(this.handles[b]))
                  && (!(this.settling > 0.0) || this.contacts.contactShock() || !(this.strength[b] > 0.0))) {
                  this.integrity[b]
                     .load(
                        dt,
                        this.moment[b] / joint.breakMoment(),
                        this.planeMoment[b] / joint.breakInPlaneMoment(),
                        this.strength[b],
                        g,
                        this.contacts.contactShock()
                     );
                  if (this.integrity[b].failed()) {
                     this.overloaded[b] = true;
                  }
               }
            }
         }
      }
   }

   public void setControls(F16Controls controls) {
      this.controls = Objects.requireNonNull(controls);
   }

   public F16Controls controls() {
      return this.controls;
   }

   public void airless(boolean on) {
      this.airless = on;
   }

   public boolean airless() {
      return this.airless;
   }

   public void settle(double seconds) {
      this.settling = Math.max(this.settling, seconds);
   }

   public void setWind(Vec3 wind) {
      this.wind = Objects.requireNonNull(wind);
   }

   public void startEngine(double power) {
      this.engine.setRunning(power);
   }

   public void setWeightOnWheels(boolean onWheels) {
      this.weightOnWheels = onWheels;
   }

   public boolean weightOnWheels() {
      return this.weightOnWheels;
   }

   public BodyHandle body(F16Part part) {
      return this.handles[part.ordinal()];
   }

   public F16Airframe.Joint joint(F16Part part) {
      return this.joints.get(part);
   }

   public F16Aerodynamics aerodynamics() {
      return this.aero;
   }

   public F16Actuators actuators() {
      return this.actuators;
   }

   public F16Flcs flcs() {
      return this.flcs;
   }

   public F110 engine() {
      return this.engine;
   }

   public void engineFuel(boolean on) {
      this.engineFuel = on;
   }

   public boolean engineFuel() {
      return this.engineFuel;
   }

   public boolean broken(F16Part part) {
      return this.broken[part.ordinal()];
   }

   public void strength(F16Part part, double fraction) {
      if (part != F16Part.FUSELAGE) {
         this.strength[part.ordinal()] = Math.max(0.0, Math.min(1.0, fraction));
      }
   }

   public double strength(F16Part part) {
      return part == F16Part.FUSELAGE ? 1.0 : this.strength[part.ordinal()];
   }

   public StructuralIntegrity integrity(F16Part part) {
      return this.integrity[part.ordinal()];
   }

   public AirframeContacts contacts() {
      return this.contacts;
   }

   public void tearOff(F16Part part) {
      if (part != F16Part.FUSELAGE) {
         this.strength[part.ordinal()] = 0.0;
         this.overloaded[part.ordinal()] = true;
         this.integrity[part.ordinal()].breakNow();
      }
   }

   public double bendingAngle(F16Part part) {
      return this.bending[part.ordinal()];
   }

   public double inPlaneAngle(F16Part part) {
      return this.inPlane[part.ordinal()];
   }

   public double torsionAngle(F16Part part) {
      return this.torsion[part.ordinal()];
   }

   public double jointMoment(F16Part part) {
      return this.moment[part.ordinal()];
   }

   public double jointInPlaneMoment(F16Part part) {
      return this.planeMoment[part.ordinal()];
   }

   public double trueAirspeed() {
      return this.trueAirspeed;
   }

   public double indicatedAirspeed() {
      return this.indicatedAirspeed;
   }

   public double mach() {
      return this.mach;
   }

   public double altitude() {
      return this.altitude;
   }

   public double verticalSpeed() {
      return this.verticalSpeed;
   }

   public double loadFactor() {
      return this.loadFactor;
   }

   public double angleOfAttack() {
      return this.angleOfAttack;
   }

   public double sideslip() {
      return this.sideslip;
   }

   public double deflection(String object) {
      List<F16Geometry.Control> controls = F16Geometry.CONTROLS;

      for (int k = 0; k < controls.size(); k++) {
         if (controls.get(k).object().equals(object)) {
            return this.aero.deflection[k];
         }
      }

      throw new IllegalArgumentException(object);
   }

   public double lefAngle() {
      return this.deflection("lef_left");
   }

   public double speedbrakeAngle() {
      return this.actuators.speedbrake;
   }

   public double totalMass() {
      double m = 0.0;

      for (BodyHandle h : this.handles) {
         m += this.world.aggregateMass(h).mass();
      }

      return m;
   }

   @Override
   public PhysicsWorld world() {
      return this.world;
   }

   @Override
   public BodyHandle carrier(Vec3 point) {
      return this.handles[F16Structure.partAt(point.x(), point.y(), point.z()).ordinal()];
   }

   @Override
   public Vec3 toWorld(Vec3 point) {
      return this.world.state(this.carrier(point)).worldPoint(point);
   }

   @Override
   public List<BodyHandle> bodies() {
      return List.of(this.handles);
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.contacts.close();
         this.world.removeSliceHook(this.sliceHook);
         this.world.removeStepHook(this.stepHook);

         for (F16Airframe.Joint joint : this.joints.values()) {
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

   public record Joint(
      F16Part part, String id, Vec3 stiffness, Vec3 damping, double breakMoment, double breakInPlaneMoment, Vec3 anchor, Vec3 axisX, Vec3 axisY
   ) {
   }

   public record Options(String id, FuelFeed fuel, double seaLevelY, DoubleSupplier ground, boolean pilot, boolean seal) {
      public Options(String id, FuelFeed fuel, double seaLevelY, DoubleSupplier ground, boolean pilot, boolean seal) {
         Objects.requireNonNull(id);
         Objects.requireNonNull(fuel);
         this.id = id;
         this.fuel = fuel;
         this.seaLevelY = seaLevelY;
         this.ground = ground;
         this.pilot = pilot;
         this.seal = seal;
      }

      public static F16Airframe.Options defaults(String id) {
         return new F16Airframe.Options(id, FuelFeed.UNLIMITED, 63.0, null, true, true);
      }

      public F16Airframe.Options withSeaLevel(double y) {
         return new F16Airframe.Options(this.id, this.fuel, y, this.ground, this.pilot, this.seal);
      }

      public F16Airframe.Options withFuel(FuelFeed f) {
         return new F16Airframe.Options(this.id, f, this.seaLevelY, this.ground, this.pilot, this.seal);
      }

      public F16Airframe.Options withGround(DoubleSupplier g) {
         return new F16Airframe.Options(this.id, this.fuel, this.seaLevelY, g, this.pilot, this.seal);
      }

      public F16Airframe.Options withPilot(boolean p) {
         return new F16Airframe.Options(this.id, this.fuel, this.seaLevelY, this.ground, p, this.seal);
      }

      public F16Airframe.Options unsealed() {
         return new F16Airframe.Options(this.id, this.fuel, this.seaLevelY, this.ground, this.pilot, false);
      }
   }
}
