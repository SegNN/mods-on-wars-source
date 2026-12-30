package ivf.forge.aircraft.mi8.client;

import ivf.aircraft.mi8.Mi8Definition;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.humvee.HumveeDriverPose;
import ivf.physics.math.Vec3;
import net.minecraft.world.entity.Entity;

public final class Mi8CrewPose {
   private static final double RECLINE = -0.14;
   private static final double MOST_LEAN = 0.6;
   private static final double TORSO = 12.0;
   private static final double HIP_Y = 12.0;
   private static final double HIP_X = 1.9;
   private static final double UPPER_ARM = 6.0;
   private static final double FOREARM = 5.0;
   private static final double THIGH = 6.0;
   private static final double SHIN = 6.0;
   private static final double REACH = 0.98;

   private Mi8CrewPose() {
   }

   private static Vec3 seat(int station) {
      return Mi8Definition.INSTANCE.crew().get(station).seat();
   }

   public static boolean posed(int station) {
      return station == 0 || station == 1;
   }

   public static Vec3 anchor(int station) {
      return seat(station).add(new Vec3(0.0, 0.07999999999999996, 0.0));
   }

   public static Vec3 eye(int station) {
      return seat(station).add(new Vec3(0.0, 0.95, 0.0));
   }

   public static int station(Mi8Entity e, Entity rider) {
      return e.crewStation(rider);
   }

   public static HumveeDriverPose.Pose sample(Mi8Entity e, int station, boolean slim) {
      boolean left = station == 0;
      Vec3 anchor = anchor(station);
      HumveeDriverPose.Grip right = new HumveeDriverPose.Grip(Mi8Animation.stickGrip(e, left), 0.0);
      HumveeDriverPose.Grip leftHand = new HumveeDriverPose.Grip(Mi8Animation.collectiveGrip(e, left), 0.0);
      double shoulder = slim ? 5.5 : 6.0;
      Vec3 rightTarget = HumveeDriverPose.modelPoint(anchor, right.point());
      Vec3 leftTarget = HumveeDriverPose.modelPoint(anchor, leftHand.point());
      double lean = -0.14;

      while (lean < 0.6 && (!reaches(lean, shoulder, leftTarget) || !reaches(lean, -shoulder, rightTarget))) {
         lean += 0.01;
      }

      double y = 12.0 - 12.0 * Math.cos(lean);
      double z = -12.0 * Math.sin(lean);
      HumveeDriverPose.Bone la = arm(new Vec3(shoulder, y, z), leftTarget, true);
      HumveeDriverPose.Bone ra = arm(new Vec3(-shoulder, y, z), rightTarget, false);
      HumveeDriverPose.Bone ll = leg(anchor, true, Mi8Animation.pedalPlate(e, left, true));
      HumveeDriverPose.Bone rl = leg(anchor, false, Mi8Animation.pedalPlate(e, left, false));
      return new HumveeDriverPose.Pose(leftHand, right, la, ra, ll, rl, -y, z, lean, 1.0, 0.0, 0.0);
   }

   private static boolean reaches(double lean, double x, Vec3 target) {
      return target.subtract(new Vec3(x, 12.0 - 12.0 * Math.cos(lean), -12.0 * Math.sin(lean))).length() <= 10.78;
   }

   private static HumveeDriverPose.Bone arm(Vec3 start, Vec3 target, boolean left) {
      HumveeDriverPose.Bone b = HumveeDriverPose.solve(start, target, new Vec3(left ? 0.6 : -0.6, 1.0, 0.4), 6.0, 5.0, null);
      return new HumveeDriverPose.Bone(b.start(), b.elbow(), b.end(), b.upper(), b.lower(), b.elbow().add(b.lower().rotate(Vec3.Y.multiply(4.0))), b.lower());
   }

   private static HumveeDriverPose.Bone leg(Vec3 anchor, boolean left, Vec3 pedal) {
      Vec3 start = new Vec3(left ? 1.9 : -1.9, 12.0, 0.0);
      Vec3 target = HumveeDriverPose.modelPoint(anchor, pedal);
      Vec3 d = target.subtract(start);
      double most = 11.64;
      if (d.length() > most) {
         target = start.add(d.normalized().multiply(most));
      }

      return HumveeDriverPose.solve(start, target, new Vec3(left ? 0.2 : -0.2, -1.0, -0.5), 6.0, 6.0, null);
   }
}
