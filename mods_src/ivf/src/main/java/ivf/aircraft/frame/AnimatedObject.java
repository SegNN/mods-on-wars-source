package ivf.aircraft.frame;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Objects;

public record AnimatedObject(String object, String carrier, Vec3 pivot, Vec3 axis, double angle, double travelSeconds, Vec3 slide) {
   public AnimatedObject(String object, String carrier, Vec3 pivot, Vec3 axis, double angle, double travelSeconds, Vec3 slide) {
      Objects.requireNonNull(object);
      Objects.requireNonNull(carrier);
      Objects.requireNonNull(pivot);
      Objects.requireNonNull(axis);
      Objects.requireNonNull(slide);
      if (!object.isBlank() && axis.length() > 1.0E-9 && Double.isFinite(angle) && travelSeconds > 0.0 && Double.isFinite(slide.length())) {
         axis = axis.normalized();
         this.object = object;
         this.carrier = carrier;
         this.pivot = pivot;
         this.axis = axis;
         this.angle = angle;
         this.travelSeconds = travelSeconds;
         this.slide = slide;
      } else {
         throw new IllegalArgumentException("Animated object " + object);
      }
   }

   public AnimatedObject(String object, String carrier, Vec3 pivot, Vec3 axis, double angle, double travelSeconds) {
      this(object, carrier, pivot, axis, angle, travelSeconds, Vec3.ZERO);
   }

   public static AnimatedObject sliding(String object, String carrier, Vec3 travel, double travelSeconds) {
      return new AnimatedObject(object, carrier, Vec3.ZERO, Vec3.Y, 0.0, travelSeconds, travel);
   }

   public static AnimatedObject pack(String object, String carrier, Vec3 centerPoint, Vec3 axisDegrees, int durationTicks) {
      return new AnimatedObject(object, carrier, centerPoint, axisDegrees, Math.toRadians(axisDegrees.length()), durationTicks / 20.0);
   }

   public AnimatedObject.Placement at(double amount) {
      double t = Math.max(0.0, Math.min(1.0, amount));
      double a = t * this.angle;
      if (t == 0.0) {
         return AnimatedObject.Placement.SHUT;
      } else {
         Quat q = a == 0.0 ? Quat.IDENTITY : Quat.axisAngle(this.axis, a);
         return new AnimatedObject.Placement(this.pivot.subtract(q.rotate(this.pivot)).add(this.slide.multiply(t)), q);
      }
   }

   public record Placement(Vec3 offset, Quat rotation) {
      public static final AnimatedObject.Placement SHUT = new AnimatedObject.Placement(Vec3.ZERO, Quat.IDENTITY);

      public Vec3 apply(Vec3 p) {
         return this.offset.add(this.rotation.rotate(p));
      }
   }
}
