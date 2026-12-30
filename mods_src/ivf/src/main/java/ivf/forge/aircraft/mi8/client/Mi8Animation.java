package ivf.forge.aircraft.mi8.client;

import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.aircraft.mi8.Mi8Points;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.Map;
import java.util.WeakHashMap;

public final class Mi8Animation {
   static volatile Mi8Animation.Controls forced;
   static final double STICK_PITCH = Math.toRadians(13.0);
   static final double STICK_ROLL = Math.toRadians(10.0);
   static final double COLLECTIVE_RAISE = Math.toRadians(20.0);
   static final double PEDAL_TRAVEL = 0.08;
   static final double TWIST = Math.toRadians(50.0);
   private static final double SMOOTH = 0.06;
   static final Vec3 STICK_LEFT = Mi8Points.STICK_LEFT_PIVOT;
   static final Vec3 STICK_RIGHT = Mi8Points.STICK_RIGHT_PIVOT;
   static final Vec3 GRIP_LEFT = Mi8Points.STICK_LEFT_GRIP;
   static final Vec3 GRIP_RIGHT = Mi8Points.STICK_RIGHT_GRIP;
   static final Vec3 PEDAL_LEFT_LEFT = new Vec3(0.7915, 1.519, 4.795);
   static final Vec3 PEDAL_LEFT_RIGHT = new Vec3(0.5445, 1.5205, 4.8165);
   static final double COLLECTIVE_LENGTH = 0.75;
   static final double COLLECTIVE_GRIP = 0.64;
   static final double COLLECTIVE_RISE = Math.toRadians(22.0);
   static final double COLLECTIVE_FLOOR = 1.43;
   static final Vec3 COLLECTIVE_DIRECTION = new Vec3(0.0, Math.sin(COLLECTIVE_RISE), Math.cos(COLLECTIVE_RISE));
   static final Vec3 CASTOR_PIVOT = new Vec3(0.0, 0.3, 3.157);
   private static final double TRAIL = 0.41;
   private static final double CASTOR_LIMIT = Math.toRadians(60.0);
   private static final double BLADES = 5.0;
   private static final double BLADE_MASS = 140.0;
   private static final double RADIUS = 10.645;
   private static final double BLADE_INERTIA = 5288.081166666666;
   private static final double WEIGHT_ARM = 4.79025;
   private static final double LIFT_ARM = 7.6644;
   static final double DROOP = Math.toRadians(4.0);
   static final double MOST_CONING = Math.toRadians(8.0);
   private static final double FLAT_THRUST = 0.08;
   private static final double HOVER_COLLECTIVE = 0.6;
   private static final double CONING_SMOOTH = 0.25;
   private static final Map<Mi8Entity, Mi8Animation.State> STATES = new WeakHashMap<>();

   private Mi8Animation() {
   }

   static Vec3 collectiveHinge(boolean commander) {
      Vec3 s = commander ? Mi8Points.SEAT_LEFT : Mi8Points.SEAT_RIGHT;
      return new Vec3(s.x() + (commander ? 0.37 : 0.38), 1.55, s.z() - 0.4);
   }

   static void clear() {
      STATES.clear();
   }

   private static Mi8Animation.State state(Mi8Entity e) {
      return STATES.computeIfAbsent(e, k -> new Mi8Animation.State());
   }

   private static Mi8Animation.Controls controls(Mi8Entity e) {
      Mi8Animation.Controls f = forced;
      if (f != null) {
         return f;
      } else if (HelicopterClient.active() == e && HelicopterClient.input() != null) {
         HelicopterControls c = HelicopterClient.input().snapshot();
         return new Mi8Animation.Controls(c.collective(), c.cyclicPitch(), c.cyclicRoll(), c.pedals(), levers(c));
      } else {
         HelicopterInstruments i = HelicopterClient.instruments(e);
         if (i != null && i.controls() != null) {
            HelicopterControls c = i.controls();
            return new Mi8Animation.Controls(c.collective(), c.cyclicPitch(), c.cyclicRoll(), c.pedals(), levers(c));
         } else {
            return null;
         }
      }
   }

   private static double levers(HelicopterControls c) {
      double sum = 0.0;

      for (int i = 0; i < c.engineCount(); i++) {
         sum += c.lever(i);
      }

      return sum / c.engineCount();
   }

   static void update(Mi8Entity e, BodyState root, double dt, boolean ground) {
      Mi8Animation.State s = state(e);
      Mi8Animation.Controls c = controls(e);
      if (c == null) {
         c = new Mi8Animation.Controls(0.0, 0.0, 0.0, 0.0, Mi8Model.lit(e) ? 1.0 : 0.0);
      }

      double a = s.primed ? 1.0 - Math.exp(-dt / 0.06) : 1.0;
      s.primed = true;
      s.collective = s.collective + (clamp(c.collective(), 0.0, 1.0) - s.collective) * a;
      s.pitch = s.pitch + (clamp(c.pitch(), -1.0, 1.0) - s.pitch) * a;
      s.roll = s.roll + (clamp(c.roll(), -1.0, 1.0) - s.roll) * a;
      s.pedals = s.pedals + (clamp(c.pedals(), -1.0, 1.0) - s.pedals) * a;
      s.throttle = s.throttle + (clamp(c.throttle(), 0.0, 1.0) - s.throttle) * a;
      Mi8Drive d = e.drive();
      double omega = d.rotorRpm() * 2.0 * Math.PI / 60.0;
      double weight = Math.max(1000.0, e.mass()) * 9.81;
      double load;
      if (ground) {
         load = (0.08 + 0.92 * clamp(s.collective / 0.6, 0.0, 1.0)) * d.rotor() * d.rotor();
      } else {
         HelicopterInstruments i = HelicopterClient.instruments(e);
         load = i == null ? 1.0 : clamp(i.loadFactor(), 0.0, 3.0);
      }

      double moment = load * weight / 5.0 * 7.6644 - 6578.929350000001;
      double coning = clamp(Math.atan2(moment, 5288.081166666666 * omega * omega), -DROOP, MOST_CONING);
      s.coning = s.coning + (coning - s.coning) * (dt > 0.0 ? 1.0 - Math.exp(-dt / 0.25) : 0.0);
      if (root != null) {
         Vec3 v = root.rotation().conjugate().rotate(root.pointVelocity(root.worldPoint(CASTOR_PIVOT)));
         double speed = Math.hypot(v.x(), v.z());
         if (ground && speed > 0.15 && dt > 0.0) {
            double target = v.z() >= 0.0
               ? clamp(Math.atan2(v.x(), v.z()), -CASTOR_LIMIT, CASTOR_LIMIT)
               : Math.copySign(CASTOR_LIMIT, s.castor == 0.0 ? v.x() : s.castor);
            s.castor = s.castor + (target - s.castor) * (1.0 - Math.exp(-speed / 0.41 * dt));
         }

         s.noseRoll = ground ? v.x() * Math.sin(s.castor) + v.z() * Math.cos(s.castor) : 0.0;
      }
   }

   private static double clamp(double v, double lo, double hi) {
      return Double.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : 0.0;
   }

   static double coning(Mi8Entity e) {
      Mi8Animation.State s = STATES.get(e);
      return s == null ? -DROOP : s.coning;
   }

   static double castor(Mi8Entity e) {
      Mi8Animation.State s = STATES.get(e);
      return s == null ? 0.0 : s.castor;
   }

   static double noseRoll(Mi8Entity e) {
      Mi8Animation.State s = STATES.get(e);
      return s == null ? 0.0 : s.noseRoll;
   }

   static double[] shown(Mi8Entity e) {
      Mi8Animation.State s = STATES.get(e);
      return s == null ? new double[5] : new double[]{s.collective, s.pitch, s.roll, s.pedals, s.throttle};
   }

   static RenderAssembly.LocalPose about(Vec3 centre, Quat q) {
      return new RenderAssembly.LocalPose(centre.subtract(q.rotate(centre)), q);
   }

   static RenderAssembly.LocalPose then(RenderAssembly.LocalPose outer, RenderAssembly.LocalPose inner) {
      return new RenderAssembly.LocalPose(outer.offset().add(outer.rotation().rotate(inner.offset())), outer.rotation().multiply(inner.rotation()));
   }

   static Vec3 apply(RenderAssembly.LocalPose p, Vec3 v) {
      return p.offset().add(p.rotation().rotate(v));
   }

   static RenderAssembly.LocalPose stick(Mi8Entity e, boolean commander) {
      Mi8Animation.State s = STATES.get(e);
      return s == null
         ? about(Vec3.ZERO, Quat.IDENTITY)
         : about(commander ? STICK_LEFT : STICK_RIGHT, Quat.axisAngle(Vec3.Z, STICK_ROLL * s.roll).multiply(Quat.axisAngle(Vec3.X, -STICK_PITCH * s.pitch)));
   }

   static RenderAssembly.LocalPose collective(Mi8Entity e, boolean commander) {
      Mi8Animation.State s = STATES.get(e);
      double c = s == null ? 0.0 : s.collective;
      return about(collectiveHinge(commander), Quat.axisAngle(Vec3.X, -COLLECTIVE_RAISE * c));
   }

   static RenderAssembly.LocalPose twist(Mi8Entity e, boolean commander) {
      Mi8Animation.State s = STATES.get(e);
      double t = s == null ? 0.0 : s.throttle;
      return then(collective(e, commander), about(collectiveHinge(commander), Quat.axisAngle(COLLECTIVE_DIRECTION, -TWIST * t)));
   }

   static RenderAssembly.LocalPose pedal(Mi8Entity e, boolean left) {
      Mi8Animation.State s = STATES.get(e);
      double p = s == null ? 0.0 : s.pedals;
      return new RenderAssembly.LocalPose(new Vec3(0.0, 0.0, (left ? -1 : 1) * 0.08 * p), Quat.IDENTITY);
   }

   static Vec3 stickGrip(Mi8Entity e, boolean commander) {
      return apply(stick(e, commander), commander ? GRIP_LEFT : GRIP_RIGHT);
   }

   static Vec3 collectiveGrip(Mi8Entity e, boolean commander) {
      return apply(collective(e, commander), collectiveHinge(commander).add(COLLECTIVE_DIRECTION.multiply(0.64)));
   }

   static Vec3 pedalPlate(Mi8Entity e, boolean commander, boolean left) {
      Vec3 source = commander == left ? PEDAL_LEFT_LEFT : PEDAL_LEFT_RIGHT;
      Vec3 plate = commander ? source : new Vec3(-source.x(), source.y(), source.z());
      return apply(pedal(e, left), plate);
   }

   public record Controls(double collective, double pitch, double roll, double pedals, double throttle) {
   }

   private static final class State {
      double collective;
      double pitch;
      double roll;
      double pedals;
      double throttle;
      double coning = -Mi8Animation.DROOP;
      double castor;
      double noseRoll;
      boolean primed;
   }
}
