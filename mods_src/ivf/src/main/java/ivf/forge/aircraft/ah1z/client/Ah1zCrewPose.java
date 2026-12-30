package ivf.forge.aircraft.ah1z.client;

import ivf.aircraft.ah1z.Ah1zDefinition;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.humvee.HumveeDriverPose;
import ivf.physics.math.Vec3;
import net.minecraft.world.entity.Entity;

public final class Ah1zCrewPose {
   private static final Vec3 PEDAL = new Vec3(0.17, -0.22, 1.0);
   private static final double RECLINE_REAR = -0.17;
   private static final double RECLINE_FRONT = -0.09;
   private static final double MOST_LEAN = 0.6;
   private static final double TORSO = 12.0;
   private static final double HIP_Y = 12.0;
   private static final double HIP_X = 1.9;
   private static final double UPPER_ARM = 6.0;
   private static final double FOREARM = 5.0;
   private static final double THIGH = 6.0;
   private static final double SHIN = 6.0;
   private static final double REACH = 0.98;

   private Ah1zCrewPose() {
   }

   private static Vec3 seat(int station) {
      return Ah1zDefinition.INSTANCE.crew().get(station).seat();
   }

   public static Vec3 anchor(int station) {
      return seat(station).add(new Vec3(0.0, 0.07999999999999996, 0.0));
   }

   public static Vec3 eye(int station) {
      return seat(station).add(new Vec3(0.0, 0.95, 0.0));
   }

   public static int station(Ah1zEntity e, Entity rider) {
      return e.crewStation(rider);
   }

   public static HumveeDriverPose.Pose sample(Ah1zEntity e, int station, boolean slim) {
      boolean rear = station == 0;
      Vec3 anchor = anchor(station);
      Vec3 seat = seat(station);
      HumveeDriverPose.Grip right = new HumveeDriverPose.Grip(rear ? Ah1zPoints.STICK_REAR_GRIP : Ah1zPoints.STICK_FRONT_GRIP, 0.0);
      HumveeDriverPose.Grip left = new HumveeDriverPose.Grip(rear ? Ah1zPoints.COLLECTIVE_REAR : Ah1zPoints.COLLECTIVE_FRONT, 0.0);
      double shoulder = slim ? 5.5 : 6.0;
      Vec3 rightTarget = HumveeDriverPose.modelPoint(anchor, right.point());
      Vec3 leftTarget = HumveeDriverPose.modelPoint(anchor, left.point());
      double lean = rear ? -0.17 : -0.09;

      while (lean < 0.6 && (!reaches(lean, shoulder, leftTarget) || !reaches(lean, -shoulder, rightTarget))) {
         lean += 0.01;
      }

      double y = 12.0 - 12.0 * Math.cos(lean);
      double z = -12.0 * Math.sin(lean);
      HumveeDriverPose.Bone la = arm(new Vec3(shoulder, y, z), leftTarget, true);
      HumveeDriverPose.Bone ra = arm(new Vec3(-shoulder, y, z), rightTarget, false);
      HumveeDriverPose.Bone ll = leg(anchor, true, seat.add(PEDAL));
      HumveeDriverPose.Bone rl = leg(anchor, false, seat.add(new Vec3(-PEDAL.x(), PEDAL.y(), PEDAL.z())));
      return new HumveeDriverPose.Pose(left, right, la, ra, ll, rl, -y, z, lean, 1.0, 0.0, 0.0);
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
