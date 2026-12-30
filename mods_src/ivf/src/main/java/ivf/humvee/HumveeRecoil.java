package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.SplittableRandom;

public final class HumveeRecoil {
   private static final int MAX_IMPULSES = 24;
   private static final double LIFETIME = 1.5;
   private final ArrayDeque<HumveeRecoil.Impulse> impulses = new ArrayDeque<>();

   public void shot(HumveeRecoil.Profile profile, double seconds, long seed) {
      if (profile != null && Double.isFinite(seconds)) {
         SplittableRandom random = new SplittableRandom(seed);
         this.prune(seconds);
         if (this.impulses.size() == 24) {
            this.impulses.removeFirst();
         }

         this.impulses
            .addLast(new HumveeRecoil.Impulse(seconds, profile, random.nextDouble(0.94, 1.06), random.nextDouble(-1.0, 1.0), random.nextDouble(-1.0, 1.0)));
      } else {
         throw new IllegalArgumentException("Recoil impulse");
      }
   }

   public void prune(double seconds) {
      this.impulses.removeIf(impulse -> seconds - impulse.time() > 1.5);
   }

   public boolean empty() {
      return this.impulses.isEmpty();
   }

   public void clear() {
      this.impulses.clear();
   }

   public HumveeRecoil.Pose sample(double seconds) {
      if (!Double.isFinite(seconds)) {
         throw new IllegalArgumentException("Recoil sample time");
      } else {
         double back = 0.0;
         double pitch = 0.0;
         double yaw = 0.0;
         double roll = 0.0;
         double travel = 0.0;
         double gunPitch = 0.0;

         for (HumveeRecoil.Impulse impulse : this.impulses) {
            double age = seconds - impulse.time();
            if (!(age < 0.0) && !(age >= 1.5)) {
               HumveeRecoil.Profile p = impulse.profile();
               double strength = impulse.strength();
               double kick = pulse(age - 0.01, 0.005, p.returnTime) * fade(age);
               double axial = pulse(age - 0.01, 0.004, p.returnTime * 0.7) * fade(age);
               double mechanical = pulse(age, 0.003, 0.026);
               double flutter = age > 0.026 ? Math.sin((age - 0.026) * Math.PI * 2.0 * 26.0) * Math.exp(-(age - 0.026) / 0.052) * fade(age) : 0.0;
               back += p.back * axial * strength;
               pitch += (p.pitch * kick - p.counter * pulse(age - 0.078, 0.012, 0.04) * fade(age) + p.vibration * flutter) * strength;
               yaw += (p.yaw * kick + p.vibration * 0.4 * flutter) * strength * impulse.yaw();
               roll += p.roll * kick * strength * impulse.roll();
               travel += p.travel * mechanical * strength;
               gunPitch += p.gunPitch * mechanical * strength;
            }
         }

         return new HumveeRecoil.Pose(
            limit(back, 0.075, 0.1),
            limit(pitch, 4.5, 6.0),
            limit(yaw, 0.4, 0.65),
            limit(roll, 0.15, 0.25),
            limit(travel, 0.04, 0.055),
            limit(gunPitch, 1.25, 1.8)
         );
      }
   }

   public HumveeRecoil.Pose sampleCrew(double seconds) {
      if (!Double.isFinite(seconds)) {
         throw new IllegalArgumentException("Recoil sample time");
      } else {
         double back = 0.0;

         for (HumveeRecoil.Impulse impulse : this.impulses) {
            double age = seconds - impulse.time();
            if (!(age < 0.0) && !(age >= 1.5)) {
               back += impulse.profile().seatTap * pulse(age, 0.003, 0.024) * impulse.strength();
            }
         }

         HumveeRecoil.Pose gun = this.sample(seconds);
         return new HumveeRecoil.Pose(limit(back, 0.001, 0.0015), 0.0, 0.0, 0.0, gun.gunTravel(), gun.gunPitch());
      }
   }

   private static double pulse(double time, double rise, double decay) {
      if (!(time <= 0.0) && !(time >= 1.5)) {
         double peakTime = Math.log(decay / rise) / (1.0 / rise - 1.0 / decay);
         double peak = Math.exp(-peakTime / decay) - Math.exp(-peakTime / rise);
         return (Math.exp(-time / decay) - Math.exp(-time / rise)) / peak * fade(time);
      } else {
         return 0.0;
      }
   }

   private static double fade(double time) {
      if (time <= 1.3) {
         return 1.0;
      } else {
         double tail = Math.max(0.0, (1.5 - time) / 0.2);
         return tail * tail * (3.0 - 2.0 * tail);
      }
   }

   private static double limit(double value, double threshold, double cap) {
      double magnitude = Math.abs(value);
      return magnitude <= threshold ? value : Math.copySign(threshold + (cap - threshold) * Math.tanh((magnitude - threshold) / (cap - threshold)), value);
   }

   private record Impulse(double time, HumveeRecoil.Profile profile, double strength, double yaw, double roll) {
   }

   public record Pose(double back, double pitch, double yaw, double roll, double gunTravel, double gunPitch) {
      public static final HumveeRecoil.Pose ZERO = new HumveeRecoil.Pose(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

      public Vec3 translation() {
         return new Vec3(0.0, 0.0, -this.back);
      }

      public Quat rotation() {
         return Quat.axisAngle(Vec3.Y, Math.toRadians(this.yaw))
            .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(-this.pitch)))
            .multiply(Quat.axisAngle(Vec3.Z, Math.toRadians(this.roll)));
      }

      public HumveeRecoil.Pose scaled(double scale) {
         return new HumveeRecoil.Pose(this.back * scale, this.pitch * scale, this.yaw * scale, this.roll * scale, this.gunTravel, this.gunPitch);
      }
   }

   public static enum Profile {
      M2(0.045, 2.6, 0.22, 0.08, 0.02, 0.085, 8.0E-4, 0.22, 0.15, 0.7),
      DSHK(0.052, 3.0, 0.27, 0.1, 0.024, 0.092, 8.5E-4, 0.25, 0.17, 0.8),
      MK19(0.06, 3.4, 0.24, 0.09, 0.026, 0.105, 9.0E-4, 0.28, 0.18, 0.85),
      CROWS(0.0035, 0.1, 0.02, 0.008, 0.012, 0.04, 1.2E-4, 0.0, 0.0, 0.1),
      TOW(0.004, 0.05, 0.009, 0.003, 0.0, 0.06, 2.0E-4, 0.0, 0.0, 0.0),
      KPVT(0.03, 1.8, 0.18, 0.07, 0.03, 0.1, 9.0E-4, 0.2, 0.14, 0.6),
      S60(0.05, 2.8, 0.26, 0.1, 0.15, 0.11, 0.0011, 0.26, 0.18, 0.9),
      SPRUT(0.07, 4.2, 0.3, 0.12, 0.45, 0.1, 0.0014, 0.3, 0.22, 1.1);

      private final double back;
      private final double pitch;
      private final double yaw;
      private final double roll;
      private final double travel;
      private final double returnTime;
      private final double seatTap;
      private final double counter;
      private final double vibration;
      private final double gunPitch;

      private Profile(
         double back,
         double pitch,
         double yaw,
         double roll,
         double travel,
         double returnTime,
         double seatTap,
         double counter,
         double vibration,
         double gunPitch
      ) {
         this.back = back;
         this.pitch = pitch;
         this.yaw = yaw;
         this.roll = roll;
         this.travel = travel;
         this.returnTime = returnTime;
         this.seatTap = seatTap;
         this.counter = counter;
         this.vibration = vibration;
         this.gunPitch = gunPitch;
      }

      public static HumveeRecoil.Profile forVariant(HumveeVariant variant) {
         String var1 = variant.defaultWeapon();

         return switch (var1) {
            case "m2" -> M2;
            case "dshk" -> DSHK;
            case "mk19", "ags" -> MK19;
            case "crows", "kord" -> CROWS;
            case "tow", "grad", "turntable" -> TOW;
            case "kpvt", "2a72" -> KPVT;
            case "s60" -> S60;
            case "2a45m" -> SPRUT;
            default -> throw new IllegalArgumentException("Unarmed variant has no recoil");
         };
      }
   }
}
