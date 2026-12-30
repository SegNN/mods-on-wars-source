package ivf.aircraft.frame;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.IdentityHashMap;
import java.util.List;

public final class SbwFlight {
   private static final double G = 9.80665;
   public static final double KEY_PITCH = Math.toRadians(60.0);
   public static final double KEY_ROLL = Math.toRadians(120.0);
   public static final double PITCH_LEAD = 3.0;
   public static final double YAW_LEAD = 1.2;
   public static final double TURN_BANK = 2.0;
   public static final double MAX_TURN_BANK = Math.toRadians(70.0);
   private final double timeScale;
   private double pitchLead;
   private double yawLead;
   private double pitchRef = Double.NaN;
   private Vec3 held = Vec3.ZERO;
   public static final double RATE_GAIN = 6.0;
   public static final double MAX_ANGULAR_ACCELERATION = 5.0;
   public static final double ALIGN_TIME = 0.7;
   public static final double MAX_ALIGN = 58.8399;
   public static final double INTEGRAL_GAIN = 4.0;

   public SbwFlight(double timeScale) {
      this.timeScale = timeScale;
   }

   public void reset() {
      this.pitchLead = this.yawLead = 0.0;
      this.pitchRef = Double.NaN;
      this.held = Vec3.ZERO;
   }

   public double pitchLead() {
      return this.pitchLead;
   }

   public double yawLead() {
      return this.yawLead;
   }

   public SbwFlight.Command step(
      double dt,
      MouseAimInstructor.Sensors s,
      double mousePitch,
      double mouseYaw,
      double keyPitch,
      double keyRoll,
      boolean grounded,
      MouseAimInstructor.Limits limits
   ) {
      this.pitchLead = clamp(this.pitchLead + mousePitch, -0.6, 0.6);
      this.yawLead = clamp(this.yawLead + mouseYaw, -1.2, 1.2);
      Quat rot = s.rotation();
      Vec3 omega = rot.conjugate().rotate(s.angularVelocity());
      double pitchRate = -omega.x();
      double rollRate = omega.z();
      double yawRate = -omega.y();
      double upY = rot.rotate(Vec3.Y).y();
      double bank = Math.atan2(rot.rotate(Vec3.X).y(), upY);
      double pitch = Math.asin(clamp(rot.rotate(Vec3.Z).y(), -1.0, 1.0));
      if (grounded) {
         double rolling = clamp(Math.hypot(s.velocity().x(), s.velocity().z()) / 5.0, 0.0, 1.0);
         double steer = clamp(2.5 * this.yawLead, -1.0, 1.0) * rolling;
         this.yawLead = this.yawLead * Math.exp(-dt / 0.3);
         this.pitchLead = this.pitchLead * Math.exp(-dt / 0.3);
         return new SbwFlight.Command(0.0, 0.0, 0.0, clamp(keyPitch, -0.6, 1.0), 0.5 * keyRoll, steer, false);
      } else {
         double v = Math.max(30.0, s.airspeed());
         double rollCmd;
         if (Math.abs(keyRoll) > 0.02) {
            rollCmd = keyRoll * KEY_ROLL;
         } else {
            double turning = -s.angularVelocity().y();
            double wantBank = clamp(2.0 * (this.yawLead - 0.5 * turning), -MAX_TURN_BANK, MAX_TURN_BANK);
            if (Math.abs(bank) > Math.PI / 2 && Math.abs(wantBank) < 0.001) {
               wantBank = 0.0;
            }

            double e = wantBank - bank;
            e = Math.atan2(Math.sin(e), Math.cos(e));
            rollCmd = clamp(2.5 * e, -1.6, 1.6);
         }

         double pitchCmd = keyPitch * KEY_PITCH + 3.0 * this.pitchLead;
         double turn = Math.abs(bank) < Math.toRadians(80.0) ? this.timeScale * 9.80665 * Math.tan(bank) / v : 0.0;
         pitchCmd += turn * Math.sin(bank);
         boolean pitching = Math.abs(keyPitch) > 0.02 || Math.abs(this.pitchLead) > 0.005 || Math.abs(bank) > Math.toRadians(80.0);
         if (!pitching && !Double.isNaN(this.pitchRef)) {
            pitchCmd += clamp(1.5 * (this.pitchRef - pitch), -0.3, 0.3) * Math.cos(bank);
         } else {
            this.pitchRef = pitch;
         }

         double gravity = Math.cos(pitch) * Math.cos(bank);
         double maxRate = this.timeScale * 9.80665 * (limits.maxG() - gravity) / v;
         double minRate = this.timeScale * 9.80665 * (limits.minG() - gravity) / v;
         boolean gLimited = pitchCmd > maxRate;
         pitchCmd = clamp(pitchCmd, minRate, maxRate);
         double aoaRoom = limits.maxAoa() - s.angleOfAttack();
         if (aoaRoom < Math.toRadians(3.0)) {
            pitchCmd = Math.min(pitchCmd, this.timeScale * 0.6 * aoaRoom);
         }

         double yawCmd = turn * Math.cos(bank) + clamp(1.2 * this.yawLead, -0.35, 0.35);
         this.pitchLead = use(this.pitchLead, pitchRate * dt);
         this.yawLead = use(this.yawLead, -s.angularVelocity().y() * dt);
         double stick = clamp(pitchCmd / 1.6 + 0.3 * (pitchCmd - pitchRate), -1.0, 1.0);
         double roll = clamp(rollCmd / 2.6 + 0.3 * (rollCmd - rollRate), -1.0, 1.0);
         double pedals = clamp(2.0 * s.sideslip() + (yawCmd - yawRate), -1.0, 1.0);
         return new SbwFlight.Command(pitchCmd, rollCmd, yawCmd, stick, roll, pedals, gLimited);
      }
   }

   public void assist(PhysicsWorld world, List<BodyHandle> bodies, BodyHandle fuselage, SbwFlight.Command c, double authority) {
      if (!(authority <= 0.0) && c != null) {
         BodyState s = world.state(fuselage);
         Quat rot = s.rotation();
         Vec3 omega = rot.conjugate().rotate(s.angularVelocity());
         Vec3 want = new Vec3(-c.pitchRate(), -c.yawRate(), c.rollRate());
         Vec3 e = want.subtract(omega);
         double dt = world.config().fixedStep();
         this.held = clampEach(this.held.add(e.multiply(dt * authority)), 0.3);
         e = e.add(this.held.multiply(0.6666666666666666));
         Vec3 alpha = new Vec3(clamp(6.0 * e.x(), -5.0, 5.0), clamp(6.0 * e.y(), -5.0, 5.0), clamp(6.0 * e.z(), -5.0, 5.0)).multiply(authority);
         IdentityHashMap<MassProperties, Boolean> seen = new IdentityHashMap<>();
         double mass = 0.0;
         Vec3 moment = Vec3.ZERO;

         for (BodyHandle b : bodies) {
            if (world.containsBody(b.id())) {
               MassProperties m = world.aggregateMass(b);
               if (seen.put(m, true) == null) {
                  BodyState bs = world.state(b);
                  mass += m.mass();
                  moment = moment.add(bs.worldPoint(m.center()).multiply(m.mass()));
               }
            }
         }

         if (!(mass <= 0.0)) {
            Vec3 centre = moment.multiply(1.0 / mass);
            Vec3 aw0 = rot.rotate(alpha);
            seen.clear();

            for (BodyHandle bx : bodies) {
               if (world.containsBody(bx.id())) {
                  MassProperties m = world.aggregateMass(bx);
                  if (seen.put(m, true) == null) {
                     BodyState bs = world.state(bx);
                     Mat3 r3 = rotation(bs.rotation());
                     Mat3 local = r3.multiply(m.inertia()).multiply(r3.transpose());
                     world.addTorque(bx, local.multiply(aw0));
                     Vec3 r = bs.worldPoint(m.center()).subtract(centre);
                     world.addForce(bx, aw0.cross(r).multiply(m.mass()));
                  }
               }
            }

            Vec3 v = rot.conjugate().rotate(s.linearVelocity());
            Vec3 a = new Vec3(-v.x(), -v.y(), 0.0).multiply(authority / 0.7);
            double l = a.length();
            if (l > 58.8399) {
               a = a.multiply(58.8399 / l);
            }

            Vec3 aw = rot.rotate(a);
            seen.clear();

            for (BodyHandle bxx : bodies) {
               if (world.containsBody(bxx.id())) {
                  MassProperties m = world.aggregateMass(bxx);
                  if (seen.put(m, true) == null) {
                     world.addForce(bxx, aw.multiply(m.mass()));
                  }
               }
            }
         }
      } else {
         this.held = Vec3.ZERO;
      }
   }

   private static Vec3 clampEach(Vec3 v, double m) {
      return new Vec3(clamp(v.x(), -m, m), clamp(v.y(), -m, m), clamp(v.z(), -m, m));
   }

   private static Mat3 rotation(Quat q) {
      Vec3 x = q.rotate(Vec3.X);
      Vec3 y = q.rotate(Vec3.Y);
      Vec3 z = q.rotate(Vec3.Z);
      return new Mat3(x.x(), y.x(), z.x(), x.y(), y.y(), z.y(), x.z(), y.z(), z.z());
   }

   private static double use(double lead, double turned) {
      double left = lead - turned;
      return lead > 0.0 ? Math.max(0.0, left) : (lead < 0.0 ? Math.min(0.0, left) : 0.0);
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public record Command(double pitchRate, double rollRate, double yawRate, double stick, double roll, double pedals, boolean gLimited) {
      public static final SbwFlight.Command NONE = new SbwFlight.Command(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false);
   }
}
