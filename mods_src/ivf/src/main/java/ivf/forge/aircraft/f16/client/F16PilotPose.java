package ivf.forge.aircraft.f16.client;

import ivf.aircraft.f16.F16Definition;
import ivf.aircraft.f16.F16Points;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.humvee.HumveeDriverPose;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import net.minecraft.world.entity.Entity;

public final class F16PilotPose {
   static final Vec3 STICK_GRIP = new Vec3(-0.36, 2.84, 6.72);
   static final Vec3 THROTTLE_GRIP = new Vec3(0.4, 2.82, 6.66);
   private static final Vec3 PEDAL = new Vec3(0.16, 2.22, 7.55);
   private static final double PEDAL_TRAVEL = 0.03;
   private static final double RUDDER_DEGREES = 30.0;
   public static final Vec3 ANCHOR = F16Points.SEAT.add(new Vec3(0.0, 0.07999999999999996, 0.0));
   public static final Vec3 EYE = F16Definition.EYE;
   private static final double RECLINE = -Math.toRadians(30.0);
   private static final double MOST_LEAN = 0.4;
   private static final double TORSO = 12.0;
   private static final double HIP_Y = 12.0;
   private static final double HIP_X = 1.9;
   private static final double UPPER_ARM = 6.0;
   private static final double FOREARM = 5.0;
   private static final double THIGH = 6.0;
   private static final double SHIN = 6.0;
   private static final double REACH = 0.98;
   private static final double STICK_LEAN = Math.toRadians(3.0);

   private F16PilotPose() {
   }

   public static boolean posed(F16Entity e, Entity rider) {
      return rider.getUUID().equals(e.pilotId());
   }

   public static HumveeDriverPose.Pose sample(F16Entity e, boolean slim) {
      F16Network.State s = e.shown();
      double rudder = s == null ? 0.0 : Math.max(-1.0, Math.min(1.0, s.surface("rudder") / 30.0));
      double pitch = s == null ? 0.0 : -(s.surface("stab_left") + s.surface("stab_right")) / 50.0F;
      double roll = s == null ? 0.0 : (s.surface("flaperon_left") - s.surface("flaperon_right")) / 43.0F;
      Vec3 stick = STICK_GRIP.add(new Vec3(-roll * STICK_LEAN * 0.1, 0.0, -pitch * STICK_LEAN * 0.1));
      double throttle = s == null ? 0.0 : Math.min(1.0F, s.throttle()) + 0.15 * s.afterburnerLever();
      HumveeDriverPose.Grip right = new HumveeDriverPose.Grip(stick, 0.0);
      HumveeDriverPose.Grip left = new HumveeDriverPose.Grip(THROTTLE_GRIP.add(new Vec3(0.0, 0.0, 0.08 * throttle)), 0.0);
      double shoulder = slim ? 5.5 : 6.0;
      Vec3 rightTarget = HumveeDriverPose.modelPoint(ANCHOR, right.point());
      Vec3 leftTarget = HumveeDriverPose.modelPoint(ANCHOR, left.point());
      double lean = RECLINE;

      while (lean < 0.4 && (!reaches(lean, shoulder, leftTarget) || !reaches(lean, -shoulder, rightTarget))) {
         lean += 0.01;
      }

      double y = 12.0 - 12.0 * Math.cos(lean);
      double z = -12.0 * Math.sin(lean);
      HumveeDriverPose.Bone la = arm(new Vec3(shoulder, y, z), leftTarget, true);
      HumveeDriverPose.Bone ra = arm(new Vec3(-shoulder, y, z), rightTarget, false);
      HumveeDriverPose.Bone ll = leg(true, new Vec3(PEDAL.x(), PEDAL.y(), PEDAL.z() - 0.03 * rudder));
      HumveeDriverPose.Bone rl = leg(false, new Vec3(-PEDAL.x(), PEDAL.y(), PEDAL.z() + 0.03 * rudder));
      return new HumveeDriverPose.Pose(left, right, la, ra, ll, rl, -y, z, lean, 1.0, 0.0, 0.0);
   }

   private static boolean reaches(double lean, double x, Vec3 target) {
      return target.subtract(new Vec3(x, 12.0 - 12.0 * Math.cos(lean), -12.0 * Math.sin(lean))).length() <= 10.78;
   }

   private static HumveeDriverPose.Bone arm(Vec3 start, Vec3 target, boolean left) {
      HumveeDriverPose.Bone b = HumveeDriverPose.solve(start, target, new Vec3(left ? 0.6 : -0.6, 1.0, 0.4), 6.0, 5.0, null);
      return new HumveeDriverPose.Bone(b.start(), b.elbow(), b.end(), b.upper(), b.lower(), b.elbow().add(b.lower().rotate(Vec3.Y.multiply(4.0))), b.lower());
   }

   private static HumveeDriverPose.Bone leg(boolean left, Vec3 pedal) {
      Vec3 start = new Vec3(left ? 1.9 : -1.9, 12.0, 0.0);
      Vec3 target = HumveeDriverPose.modelPoint(ANCHOR, pedal);
      Vec3 d = target.subtract(start);
      double most = 11.64;
      if (d.length() > most) {
         target = start.add(d.normalized().multiply(most));
      }

      return HumveeDriverPose.solve(start, target, new Vec3(left ? 0.2 : -0.2, -1.0, -0.5), 6.0, 6.0, null);
   }

   public static Quat view(Quat fuselage, Quat camera) {
      return fuselage.conjugate().multiply(camera);
   }
}
