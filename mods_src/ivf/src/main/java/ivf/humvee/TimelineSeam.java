package ivf.humvee;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class TimelineSeam {
   public static final double SECONDS = 0.9;
   private static final double SLACK = 1.0;
   private static final double DELAY = 0.5;
   private final Vec3 shift;
   private final Quat turn;
   private final long start;

   private TimelineSeam(Vec3 shift, Quat turn, long start) {
      this.shift = shift;
      this.turn = turn;
      this.start = start;
   }

   public static TimelineSeam between(BodyState drawn, double age, Vec3 origin, Quat rotation, long nanos) {
      Vec3 shift = drawn.position().add(drawn.linearVelocity().multiply(age)).subtract(origin);
      Quat turn = drawn.rotation().multiply(rotation.conjugate());
      return !(shift.length() > 1.0 + 0.5 * drawn.linearVelocity().length()) && (!(shift.length() < 0.001) || !(Math.abs(turn.w()) > 0.9999999))
         ? new TimelineSeam(shift, turn, nanos)
         : null;
   }

   public boolean leaps(BodyState drawn, double age, Vec3 origin, long nanos) {
      return this.origin(origin, nanos).subtract(drawn.position().add(drawn.linearVelocity().multiply(age))).length()
         > 0.1 + 0.6 * drawn.linearVelocity().length() * Math.abs(age);
   }

   public boolean over(long nanos) {
      return (nanos - this.start) * 1.0E-9 >= 0.9;
   }

   private double left(long nanos) {
      double t = Math.max(0.0, Math.min(1.0, (nanos - this.start) * 1.0E-9 / 0.9));
      return 1.0 - t * t * (3.0 - 2.0 * t);
   }

   public Vec3 origin(Vec3 origin, long nanos) {
      return origin.add(this.shift.multiply(this.left(nanos)));
   }

   public Quat rotation(Quat rotation, long nanos) {
      return Quat.IDENTITY.slerp(this.turn, this.left(nanos)).multiply(rotation);
   }
}
