package ivf.physics.vehicle;

public record TireSpec(
   double peakFriction,
   double slideRatio,
   double corneringStiffness,
   double longitudinalStiffness,
   double rollingResistance,
   double bodyFriction,
   double speedFriction
) {
   public static final double STICK_SPEED = 0.3;
   public static final double SLIP_SPEED = 1.5;

   public TireSpec(
      double peakFriction, double slideRatio, double corneringStiffness, double longitudinalStiffness, double rollingResistance, double bodyFriction
   ) {
      this(peakFriction, slideRatio, corneringStiffness, longitudinalStiffness, rollingResistance, bodyFriction, 0.0);
   }

   public TireSpec(
      double peakFriction,
      double slideRatio,
      double corneringStiffness,
      double longitudinalStiffness,
      double rollingResistance,
      double bodyFriction,
      double speedFriction
   ) {
      for (double v : new double[]{peakFriction, slideRatio, corneringStiffness, longitudinalStiffness, rollingResistance, bodyFriction, speedFriction}) {
         if (!Double.isFinite(v)) {
            throw new IllegalArgumentException("Non-finite tire parameter");
         }
      }

      if (!(peakFriction <= 0.0)
         && !(peakFriction > 2.0)
         && !(slideRatio <= 0.0)
         && !(slideRatio > 1.0)
         && !(corneringStiffness <= 0.0)
         && !(corneringStiffness > 40.0)
         && !(longitudinalStiffness <= 0.0)
         && !(longitudinalStiffness > 60.0)
         && !(rollingResistance < 0.0)
         && !(rollingResistance > 0.2)
         && !(bodyFriction < 0.0)
         && !(bodyFriction > 1.0)
         && !(speedFriction < 0.0)
         && !(speedFriction > bodyFriction)) {
         this.peakFriction = peakFriction;
         this.slideRatio = slideRatio;
         this.corneringStiffness = corneringStiffness;
         this.longitudinalStiffness = longitudinalStiffness;
         this.rollingResistance = rollingResistance;
         this.bodyFriction = bodyFriction;
         this.speedFriction = speedFriction;
      } else {
         throw new IllegalArgumentException("Tire parameters");
      }
   }

   public static TireSpec truck() {
      return new TireSpec(0.9, 0.88, 11.0, 14.0, 0.012, 0.9, 0.01);
   }

   public static double stickShare(double groundSpeed) {
      double t = Math.min(1.0, Math.max(0.0, (groundSpeed - 0.3) / 1.2));
      return 1.0 - t * t * (3.0 - 2.0 * t);
   }
}
