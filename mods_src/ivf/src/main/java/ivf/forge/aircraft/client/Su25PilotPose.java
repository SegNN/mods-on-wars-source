package ivf.forge.aircraft.client;

import ivf.aircraft.Su25Points;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.humvee.HumveeDriverPose;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import net.minecraft.world.entity.Entity;

public final class Su25PilotPose {
   private static final Vec3 PEDAL = new Vec3(0.17, 0.82, 4.78);
   private static final double PEDAL_TRAVEL = 0.07;
   private static final double RUDDER_DEGREES = 25.0;
   public static final Vec3 ANCHOR = Su25Points.SEAT.add(new Vec3(0.0, 0.07999999999999996, 0.0));
   public static final Vec3 EYE = Su25Points.SEAT.add(new Vec3(0.0, 0.95, 0.0));
   private static final double RECLINE = -0.17;
   private static final double MOST_LEAN = 0.6;
   private static final double TORSO = 12.0;
   private static final double HIP_Y = 12.0;
   private static final double HIP_X = 1.9;
   private static final double UPPER_ARM = 6.0;
   private static final double FOREARM = 5.0;
   private static final double THIGH = 6.0;
   private static final double SHIN = 6.0;
   private static final double REACH = 0.98;

   private Su25PilotPose() {
   }

   public static boolean posed(Su25Entity e, Entity rider) {
      return rider.getUUID().equals(e.pilotId());
   }

   public static HumveeDriverPose.Pose sample(Su25Entity e, boolean slim) {
      Su25Network.State s = e.shown();
      double rudder = s == null ? 0.0 : Math.max(-1.0, Math.min(1.0, s.surface("w7") / 25.0));
      HumveeDriverPose.Grip right = new HumveeDriverPose.Grip(Su25Model.stickGrip(e), 0.0);
      HumveeDriverPose.Grip left = new HumveeDriverPose.Grip(Su25Model.throttleGrip(e), 0.0);
      double shoulder = slim ? 5.5 : 6.0;
      Vec3 rightTarget = HumveeDriverPose.modelPoint(ANCHOR, right.point());
      Vec3 leftTarget = HumveeDriverPose.modelPoint(ANCHOR, left.point());
      double lean = -0.17;

      while (lean < 0.6 && (!reaches(lean, shoulder, leftTarget) || !reaches(lean, -shoulder, rightTarget))) {
         lean += 0.01;
      }

      double y = 12.0 - 12.0 * Math.cos(lean);
      double z = -12.0 * Math.sin(lean);
      HumveeDriverPose.Bone la = arm(new Vec3(shoulder, y, z), leftTarget, true);
      HumveeDriverPose.Bone ra = arm(new Vec3(-shoulder, y, z), rightTarget, false);
      HumveeDriverPose.Bone ll = leg(true, new Vec3(PEDAL.x(), PEDAL.y(), PEDAL.z() - 0.07 * rudder));
      HumveeDriverPose.Bone rl = leg(false, new Vec3(-PEDAL.x(), PEDAL.y(), PEDAL.z() + 0.07 * rudder));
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
