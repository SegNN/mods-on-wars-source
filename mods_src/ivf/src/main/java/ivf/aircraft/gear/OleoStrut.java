package ivf.aircraft.gear;

public record OleoStrut(
   double area,
   double stroke,
   double p0,
   double h,
   double p2,
   double h2,
   double compressionDamping,
   double reboundDamping,
   double laminarDamping,
   double sealFriction,
   double sealFixed
) {
   public static final double ATMOSPHERE = 101325.0;
   public static final double STICTION_RATE = 0.05;
   public static final double POLYTROPIC_RATE = 0.05;

   public OleoStrut(
      double area,
      double stroke,
      double p0,
      double h,
      double p2,
      double h2,
      double compressionDamping,
      double reboundDamping,
      double laminarDamping,
      double sealFriction,
      double sealFixed
   ) {
      if (area > 0.0
         && stroke > 0.0
         && p0 > 101325.0
         && h > stroke
         && p2 >= p0
         && h2 >= 0.0
         && compressionDamping >= 0.0
         && reboundDamping >= 0.0
         && laminarDamping >= 0.0
         && sealFriction >= 0.0
         && sealFixed >= 0.0) {
         this.area = area;
         this.stroke = stroke;
         this.p0 = p0;
         this.h = h;
         this.p2 = p2;
         this.h2 = h2;
         this.compressionDamping = compressionDamping;
         this.reboundDamping = reboundDamping;
         this.laminarDamping = laminarDamping;
         this.sealFriction = sealFriction;
         this.sealFixed = sealFixed;
      } else {
         throw new IllegalArgumentException("Oleo strut");
      }
   }

   public static double index(double rate) {
      return 1.0 + 0.3 * (1.0 - Math.exp(-Math.abs(rate) / 0.05));
   }

   public double pressure(double s, double n) {
      double x = Math.max(0.0, Math.min(this.stroke, s));
      double single = this.p0 * Math.pow(this.h / (this.h - x), n);
      if (!(single <= this.p2) && !(this.h2 <= 0.0)) {
         double switchAt = this.h - this.h * Math.pow(this.p0 / this.p2, 1.0 / n);
         return this.p2 * Math.pow((this.h - switchAt + this.h2) / (this.h - x + this.h2), n);
      } else {
         return single;
      }
   }

   public double column(double s, double n) {
      double x = Math.max(0.0, Math.min(this.stroke, s));
      return !(this.h2 <= 0.0) && !(this.p0 * Math.pow(this.h / (this.h - x), n) <= this.p2) ? this.h - x + this.h2 : this.h - x;
   }

   public double gasForce(double s, double n) {
      return (this.pressure(s, n) - 101325.0) * this.area;
   }

   public double gasStiffness(double s, double n) {
      return n * this.pressure(s, n) * this.area / this.column(s, n);
   }

   public double orificeForce(double rate) {
      return (rate > 0.0 ? this.compressionDamping : this.reboundDamping) * rate * Math.abs(rate) + this.laminarDamping * rate;
   }

   public double sealForce(double s, double n) {
      return this.sealFixed + this.sealFriction * this.pressure(s, n) * this.area;
   }

   public double damping(double s, double rate, double n) {
      double v = Math.abs(rate);
      return (rate > 0.0 ? this.compressionDamping : this.reboundDamping) * v + this.laminarDamping + this.sealForce(s, n) / Math.max(v, 0.05);
   }
}
