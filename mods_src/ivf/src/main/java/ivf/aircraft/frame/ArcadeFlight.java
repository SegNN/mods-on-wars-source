package ivf.aircraft.frame;

import ivf.aircraft.Su25Aircraft;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.f16.F16Aircraft;
import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.f16.F16Part;
import ivf.aircraft.gear.LandingGear;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;

public final class ArcadeFlight {
   private static final double G = 9.80665;
   private static final double D = Math.PI / 180.0;
   public static final double ROTATE = 13.0;
   public static final double LIFTS = 18.0;
   public static final double SINKS = 12.5;
   public static final double TOP = 135.0;
   public static final double DIVE = 150.0;
   public static final double THRUST = 11.0;
   public static final double TOUCH_SINK = 0.7;
   public static final double SINK_PER_METRE = 0.5;
   public static final double MAX_TURN_ACCELERATION = 50.0;
   private final ArcadeFlight.Craft aircraft;
   private final ArcadeFlight.Handling handling;
   private final PhysicsWorld world;
   private ArcadeFlight.State state = ArcadeFlight.State.WHEELS;
   private double airborne;
   private double rolling;
   private double stunned;
   private double level;
   private double touching;
   private double blocked;
   private double clearance = Double.POSITIVE_INFINITY;
   private boolean landed;
   private Vec3 commanded;
   private double pitchRate;
   private double rollRate;
   private double yawRate;

   private static ArcadeFlight.Craft craft(final Su25Aircraft aircraft) {
      return new ArcadeFlight.Craft() {
         @Override
         public PhysicsWorld world() {
            return aircraft.world();
         }

         @Override
         public BodyHandle fuselage() {
            return aircraft.airframe().body(Su25Part.FUSELAGE);
         }

         @Override
         public LandingGear gear() {
            return aircraft.gear();
         }

         @Override
         public AirframeContacts contacts() {
            return aircraft.airframe().contacts();
         }

         @Override
         public List<BodyHandle> parts() {
            Su25Airframe a = aircraft.airframe();
            ArrayList<BodyHandle> out = new ArrayList<>(aircraft.bodies().size());

            for (Su25Part part : Su25Part.values()) {
               boolean on = true;

               for (Su25Part c = part; c != null; c = c.carrier()) {
                  on &= !a.broken(c);
               }

               if (on && aircraft.world().containsBody(a.body(part).id())) {
                  out.add(a.body(part));
               }
            }

            return out;
         }
      };
   }

   private static ArcadeFlight.Craft craft(final F16Aircraft aircraft) {
      return new ArcadeFlight.Craft() {
         @Override
         public PhysicsWorld world() {
            return aircraft.world();
         }

         @Override
         public BodyHandle fuselage() {
            return aircraft.body(F16Part.FUSELAGE);
         }

         @Override
         public LandingGear gear() {
            return aircraft.gear();
         }

         @Override
         public AirframeContacts contacts() {
            return aircraft.airframe().contacts();
         }

         @Override
         public List<BodyHandle> parts() {
            F16Airframe a = aircraft.airframe();
            ArrayList<BodyHandle> out = new ArrayList<>(aircraft.bodies().size());

            for (F16Part part : F16Part.values()) {
               boolean on = true;

               for (F16Part c = part; c != null; c = c.carrier()) {
                  on &= !a.broken(c);
               }

               if (on && aircraft.world().containsBody(a.body(part).id())) {
                  out.add(a.body(part));
               }
            }

            return out;
         }
      };
   }

   public ArcadeFlight(Su25Aircraft aircraft) {
      this(craft(aircraft), ArcadeFlight.Handling.SU25);
   }

   public ArcadeFlight(F16Aircraft aircraft) {
      this(craft(aircraft), ArcadeFlight.Handling.F16);
   }

   public ArcadeFlight(ArcadeFlight.Craft aircraft, ArcadeFlight.Handling handling) {
      this.aircraft = aircraft;
      this.handling = handling;
      this.world = aircraft.world();
   }

   public ArcadeFlight.State state() {
      return this.state;
   }

   public boolean crashed() {
      return this.stunned > 0.0;
   }

   public double height() {
      return this.clearance;
   }

   public double airborne() {
      return this.state == ArcadeFlight.State.AIR ? this.airborne : 0.0;
   }

   public double pitchRate() {
      return this.pitchRate;
   }

   public double rollRate() {
      return this.rollRate;
   }

   public double yawRate() {
      return this.yawRate;
   }

   public void step(ArcadeFlight.Input in) {
      double dt = this.world.config().fixedStep();
      BodyHandle fuselage = this.aircraft.fuselage();
      BodyState s = this.world.state(fuselage);
      this.aircraft.gear().airDensity(0.0);
      if (this.world.frozen(fuselage)) {
         this.commanded = null;
      } else {
         Vec3 v = s.linearVelocity();
         boolean wheels = this.aircraft.gear().weightOnWheels();
         if (this.commanded != null && this.aircraft.contacts().contactShock() && v.subtract(this.commanded).length() > 3.0) {
            this.stunned = 1.5;
         }

         if (this.stunned > 0.0) {
            this.stunned -= dt;
            this.commanded = null;
            this.pitchRate = this.rollRate = this.yawRate = 0.0;
            this.state = wheels ? ArcadeFlight.State.WHEELS : ArcadeFlight.State.AIR;
         } else {
            this.clearance = this.clearance(in.ground());
            boolean stopped = this.state == ArcadeFlight.State.AIR
               && this.commanded != null
               && in.gearDown()
               && this.aircraft.gear().phase() == LandingGear.Phase.DOWN
               && (this.commanded.y() < -0.2 && v.y() - this.commanded.y() > 0.12 || this.clearance < 0.03);
            this.touching = stopped ? this.touching + dt : Math.max(0.0, this.touching - dt);
            wheels |= this.touching > 0.04;
            this.airborne = this.state == ArcadeFlight.State.AIR ? this.airborne + dt : 0.0;
            this.rolling = this.state == ArcadeFlight.State.WHEELS ? this.rolling + dt : 0.0;
            Vec3 nose = s.rotation().rotate(Vec3.Z);
            double forward = v.dot(nose);
            boolean climbs = in.aim() != null && in.aim().y() > Math.sin(0.06981317007977318) || in.keyPitch() > 0.2;
            if (this.state == ArcadeFlight.State.WHEELS) {
               if (!wheels || (!(forward > 13.0) || !climbs || !(in.power() > 0.1)) && (!(forward > 18.0) || !(in.power() > 0.6))) {
                  if (!wheels
                     && (this.clearance > 2.5 && (forward > 3.0 || this.clearance > 12.0) || forward > 13.0 && this.rolling > 1.0 && this.clearance > 0.6)) {
                     this.state = ArcadeFlight.State.AIR;
                  }
               } else {
                  this.state = ArcadeFlight.State.AIR;
               }
            } else if (wheels && this.airborne > 1.0 && v.y() < 0.3 && (!climbs || forward < 13.0)) {
               this.state = ArcadeFlight.State.WHEELS;
               this.touching = 0.0;
               this.landed = true;
            }

            if (this.state == ArcadeFlight.State.WHEELS) {
               this.roll(in, dt, s, fuselage);
            } else {
               this.fly(in, dt, s, this.clearance);
            }
         }
      }
   }

   private void fly(ArcadeFlight.Input in, double dt, BodyState s, double clearance) {
      Quat rot = s.rotation();
      Vec3 v = s.linearVelocity();
      double speed = v.length();
      Vec3 nose = rot.rotate(Vec3.Z);
      double upY = rot.rotate(Vec3.Y).y();
      double bank = Math.atan2(rot.rotate(Vec3.X).y(), upY);
      double elevation = Math.asin(clamp(nose.y(), -1.0, 1.0));
      boolean landing = in.gearDown() && speed < 32.0 && clearance < 40.0 && in.power() < 0.6 && !(in.keyPitch() > 0.2);
      this.level = this.level + clamp((landing ? 1 : 0) - this.level, -dt, dt);
      Vec3 aim = in.aim() == null ? nose : in.aim();
      double up = Math.asin(clamp(aim.y(), -1.0, 1.0));
      double flare = this.level * clamp(1.0 - (clearance - 1.0) / 7.0, 0.0, 1.0);
      double hold = 0.10471975511965978 * this.level;
      if (this.level > 0.0) {
         double want = Math.min(up + hold, Math.max(up, Math.PI / 18));
         want += (clamp(want, 0.05235987755982989, 0.13962634015954636) - want) * flare;
         aim = raise(aim, want);
      }

      Vec3 b = rot.conjugate().rotate(aim);
      double off = Math.acos(clamp(b.z(), -1.0, 1.0));
      double across = Math.hypot(b.x(), b.y());
      double ux = across < 1.0E-9 ? 0.0 : -b.x() / across;
      double uy = across < 1.0E-9 ? (b.z() < 0.0 ? 1 : 0) : b.y() / across;
      double most = this.handling.turnRate(speed);
      double rate = Math.min(most, Math.min(3.2 * off, Math.sqrt(2.2 * off)));
      double heading = headingError(nose, aim);
      double steep = clamp((Math.cos(elevation) - 0.15) / 0.35, 0.0, 1.0);
      double MAX_BANK = this.handling.maxBank();
      double KEY_ROLL = this.handling.keyRoll();
      double TOP = this.handling.top();
      double THRUST = this.handling.thrust();
      double limit = MAX_BANK + (Math.min(MAX_BANK, (6.0 + 4.0 * Math.max(0.0, clearance)) * (Math.PI / 180.0)) - MAX_BANK) * this.level;
      double wantBank = clamp(2.6 * heading * steep, -limit, limit);
      double be = wrap(wantBank - bank);
      double free = 1.0 - Math.min(1.0, Math.abs(in.keyRoll()));
      double turned = 0.5 + 0.5 * Math.max(0.0, Math.cos(be));
      if (Math.abs(in.keyRoll()) > 0.02) {
         turned = 1.0;
      }

      double p = rate * uy * turned + in.keyPitch() * most;
      double y = rate * ux * turned + in.keyYaw() * 20.0 * (Math.PI / 180.0);
      double r = in.keyRoll() * KEY_ROLL + free * clamp(3.5 * be, -KEY_ROLL, KEY_ROLL) * Math.max(steep, 0.15);
      double lift = clamp(speed / 12.5 * (speed / 12.5), 0.0, 1.0);
      if (lift < 1.0 && elevation > -Math.PI / 12) {
         p -= (1.0 - lift) * (1.0 - flare) * 15.0 * (Math.PI / 180.0) * Math.max(0.0, Math.cos(bank));
      }

      Vec3 w = rot.conjugate().rotate(s.angularVelocity());
      double brisk = 0.16 / this.handling.pitchTau();
      this.pitchRate = ease(-w.x(), p, dt, this.handling.pitchTau(), 2.6 * brisk);
      this.yawRate = ease(-w.y(), y, dt, this.handling.pitchTau(), 2.6 * brisk);
      this.rollRate = ease(w.z(), r, dt, this.handling.rollTau(), 0.8400000000000001 / this.handling.rollTau());
      double share = Math.min(speed / TOP, 1.5);
      double a = THRUST * in.power() - THRUST * share * share - 6.0801229999999995 * (speed < 1.0E-6 ? 0.0 : v.y() / speed);
      a -= 0.07 * Math.hypot(this.pitchRate, this.yawRate) * speed;
      if (in.airbrake()) {
         a -= 1.6 + 14.0 * share * share;
      }

      if (in.gearDown()) {
         a -= 4.4 * share;
      }

      double idle = clamp(1.0 - 2.0 * in.power(), 0.0, 1.0);
      a -= 0.3 * (1.0 - in.power()) + idle * (0.3 + THRUST * share * share);
      double next = Math.min(speed + a * dt, this.handling.dive());
      next = Math.max(next, 0.0);
      Vec3 along = this.level > 0.0 ? raise(nose, elevation - hold * (1.0 - 0.5 * flare)) : nose;
      double follow = -Math.expm1(-dt / 0.25) * (0.15 + 0.85 * lift);
      Vec3 path = speed < 0.5 ? along : toward(v.multiply(1.0 / speed), along, follow);
      Vec3 to = path.multiply(next);
      double fall = lift < 1.0 ? (1.0 - lift) * 9.80665 * dt : 0.0;
      double vy = to.y() - fall;
      if (in.gearDown() && clearance < 25.0) {
         double sink = -(0.7 + 0.5 * Math.max(0.0, clearance));
         if (vy < sink) {
            vy = Math.max(vy, v.y() < sink ? v.y() + Math.max((sink - v.y()) * -Math.expm1(-dt / 0.18), Math.min(sink - v.y(), 9.0 * dt)) : sink);
         }

         double settle = -Math.min(0.7, 0.45 + 0.1 * clearance);
         if (this.level > 0.5 && in.power() < 0.15 && clearance < 6.0 && vy > settle) {
            vy = Math.max(settle, v.y() - 3.0 * dt);
         }
      }

      to = new Vec3(to.x(), vy, to.z());
      this.apply(s, to, new Vec3(-this.pitchRate, -this.yawRate, this.rollRate), true, dt);
      this.commanded = to;
   }

   public static double turnRate(double speed) {
      return ArcadeFlight.Handling.SU25.turnRate(speed);
   }

   private void roll(ArcadeFlight.Input in, double dt, BodyState s, BodyHandle fuselage) {
      this.level = 1.0;
      Quat rot = s.rotation();
      Vec3 v = s.linearVelocity();
      Vec3 nose = rot.rotate(Vec3.Z);
      double h = Math.hypot(nose.x(), nose.z());
      if (h < 0.3) {
         this.commanded = null;
      } else {
         Vec3 ahead = new Vec3(nose.x() / h, 0.0, nose.z() / h);
         double speed = v.dot(ahead);
         double share = Math.max(0.0, speed) / 135.0;
         double a = 3.4 * in.power() - 3.4 * share * share - 0.2;
         if (in.airbrake()) {
            a--;
         }

         if (in.power() > 0.4) {
            this.landed = false;
         }

         boolean stop = in.brake() || in.power() < (this.landed ? 0.4 : 0.08);
         if (stop) {
            a -= in.brake() ? 7.0 : 4.0;
         }

         double next = !(speed > 0.0) && (!(in.power() > 0.02) || in.brake()) ? Math.min(0.0, speed + 4.0 * dt) : Math.max(0.0, speed + a * dt);
         if (stop && Math.abs(next) < 0.12) {
            next = 0.0;
         }

         double steer = 0.0;
         if (in.aim() != null) {
            steer = 1.6 * clamp(headingError(nose, in.aim()), -0.6, 0.6);
         }

         if (Math.abs(in.keyRoll()) > 0.02) {
            steer = in.keyRoll();
         }

         steer = clamp(steer + in.keyYaw(), -1.0, 1.0) * Math.min(0.55, 0.16 * Math.max(0.0, next)) * Math.min(1.0, 9.0 / Math.max(9.0, next));
         Vec3 w = rot.conjugate().rotate(s.angularVelocity());
         this.yawRate = ease(-w.y(), steer, dt, 0.12, 3.0);
         double keep = Math.exp(-dt * (this.rolling < 1.5 ? 7 : 3));
         double vy = v.y();
         if (this.rolling < 1.5 && vy > 0.12) {
            vy = 0.12;
         }

         if (this.clearance > 0.1 && next < 3.0) {
            vy = Math.max(vy, -(0.7 + 0.5 * this.clearance));
         }

         boolean stuck = this.commanded != null && !stop && Math.hypot(this.commanded.x(), this.commanded.z()) - speed > 0.05 && speed < 1.0;
         this.blocked = stuck ? this.blocked + dt : Math.max(0.0, this.blocked - dt * 0.7);
         if (this.blocked > 0.35 && this.clearance < 0.75) {
            vy = Math.max(vy, 1.7);
            next = Math.max(next, 1.6);
            if (this.blocked > 0.8) {
               this.blocked = 0.8;
            }
         }

         this.pitchRate = -w.x() * keep;
         this.rollRate = w.z() * keep;
         if (next == 0.0 && Math.abs(vy) < 0.02 && Math.abs(w.x()) + Math.abs(w.z()) < 0.02) {
            this.pitchRate = this.rollRate = 0.0;
            this.yawRate = 0.0;
         }

         Vec3 to = new Vec3(ahead.x() * next, vy, ahead.z() * next);
         this.apply(s, to, new Vec3(-this.pitchRate, -this.yawRate, this.rollRate), false, dt);
         this.commanded = to;
      }
   }

   private void apply(BodyState s, Vec3 to, Vec3 rates, boolean weightless, double dt) {
      Vec3 dw = s.rotation().rotate(rates).subtract(s.angularVelocity());
      Vec3 dv = to.subtract(s.linearVelocity());
      Vec3 centre = s.centerOfMass();

      for (BodyHandle b : this.attached()) {
         BodyState bs = this.world.state(b);
         MassProperties m = this.world.aggregateMass(b);
         Vec3 com = bs.worldPoint(m.center());
         Vec3 change = dv.add(dw.cross(com.subtract(centre)));
         this.world.addImpulse(b, change.multiply(m.mass()), com);
         Mat3 r = matrix(bs.rotation());
         this.world.addAngularImpulse(b, r.multiply(m.inertia()).multiply(r.transpose()).multiply(dw));
         if (weightless) {
            this.world.addForce(b, new Vec3(0.0, m.mass() * 9.80665, 0.0));
         }
      }
   }

   private List<BodyHandle> attached() {
      ArrayList<BodyHandle> out = new ArrayList<>(this.aircraft.parts());

      for (LandingGear.Leg leg : this.aircraft.gear().legs()) {
         if (!leg.collapsed()) {
            out.add(leg.strut());
            if (leg.fork() != null) {
               out.add(leg.fork());
            }

            out.add(leg.lever());
            out.add(leg.wheel());
         }
      }

      return out;
   }

   private double clearance(double ground) {
      if (!Double.isFinite(ground)) {
         return Double.POSITIVE_INFINITY;
      } else {
         double low = this.world.state(this.aircraft.fuselage()).position().y() - this.aircraft.belly();

         for (LandingGear.Leg leg : this.aircraft.gear().legs()) {
            if (!leg.collapsed() && leg.extension() > 0.5) {
               low = Math.min(low, this.world.state(leg.wheel()).position().y() - leg.spec().wheelRadius());
            }
         }

         return low - ground;
      }
   }

   private static double ease(double now, double want, double dt, double tau, double most) {
      return now + clamp((want - now) * -Math.expm1(-dt / tau), -most * dt, most * dt);
   }

   private static double headingError(Vec3 nose, Vec3 aim) {
      return wrap(Math.atan2(-aim.x(), aim.z()) - Math.atan2(-nose.x(), nose.z()));
   }

   private static Vec3 raise(Vec3 d, double up) {
      double h = Math.hypot(d.x(), d.z());
      if (h < 1.0E-6) {
         return d;
      } else {
         up = clamp(up, -1.53588974175501, 1.53588974175501);
         return new Vec3(d.x() / h * Math.cos(up), Math.sin(up), d.z() / h * Math.cos(up));
      }
   }

   private static Vec3 toward(Vec3 a, Vec3 b, double f) {
      Vec3 n = a.add(b.subtract(a).multiply(f));
      double l = n.length();
      return l < 1.0E-6 ? b : n.multiply(1.0 / l);
   }

   private static double wrap(double a) {
      return Math.atan2(Math.sin(a), Math.cos(a));
   }

   private static Mat3 matrix(Quat q) {
      Vec3 x = q.rotate(Vec3.X);
      Vec3 y = q.rotate(Vec3.Y);
      Vec3 z = q.rotate(Vec3.Z);
      return new Mat3(x.x(), y.x(), z.x(), x.y(), y.y(), z.y(), x.z(), y.z(), z.z());
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public interface Craft {
      PhysicsWorld world();

      BodyHandle fuselage();

      LandingGear gear();

      AirframeContacts contacts();

      List<BodyHandle> parts();

      default double belly() {
         return 0.3;
      }
   }

   public record Handling(
      double top,
      double dive,
      double thrust,
      double slowTurn,
      double bestTurn,
      double turnAcceleration,
      double keyRoll,
      double maxBank,
      double pitchTau,
      double rollTau
   ) {
      public static final ArcadeFlight.Handling SU25 = new ArcadeFlight.Handling(
         135.0, 150.0, 11.0, 14.0, 38.0, 50.0, Math.PI * 5.0 / 6.0, Math.PI * 5.0 / 12.0, 0.16, 0.14
      );
      public static final ArcadeFlight.Handling F16 = new ArcadeFlight.Handling(
         150.0, 165.0, 15.0, 20.0, 52.0, 66.0, Math.PI * 11.0 / 9.0, 1.4311699866353502, 0.12, 0.1
      );

      public double turnRate(double speed) {
         return Math.min(
            (this.slowTurn + (this.bestTurn - this.slowTurn) * ArcadeFlight.clamp((speed - 11.0) / 28.0, 0.0, 1.0)) * (Math.PI / 180.0),
            this.turnAcceleration / Math.max(speed, 1.0)
         );
      }
   }

   public record Input(Vec3 aim, double keyPitch, double keyRoll, double keyYaw, double power, boolean gearDown, boolean brake, boolean airbrake, double ground) {
   }

   public static enum State {
      WHEELS,
      AIR;
   }
}
