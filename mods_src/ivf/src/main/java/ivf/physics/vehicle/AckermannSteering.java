package ivf.physics.vehicle;

public record AckermannSteering(double rearAxleZ, double wheelbase, double rearHalfSpan, double steeredSpan) {
   public AckermannSteering(double rearAxleZ, double wheelbase) {
      this(rearAxleZ, wheelbase, 0.0, 0.0);
   }

   public AckermannSteering(double rearAxleZ, double wheelbase, double rearHalfSpan) {
      this(rearAxleZ, wheelbase, rearHalfSpan, 0.0);
   }

   public AckermannSteering(double rearAxleZ, double wheelbase, double rearHalfSpan, double steeredSpan) {
      if (Double.isFinite(rearAxleZ)
         && Double.isFinite(wheelbase)
         && !(wheelbase <= 0.0)
         && Double.isFinite(rearHalfSpan)
         && !(rearHalfSpan < 0.0)
         && Double.isFinite(steeredSpan)
         && !(steeredSpan < 0.0)
         && !(steeredSpan >= wheelbase)) {
         this.rearAxleZ = rearAxleZ;
         this.wheelbase = wheelbase;
         this.rearHalfSpan = rearHalfSpan;
         this.steeredSpan = steeredSpan;
      } else {
         throw new IllegalArgumentException("Ackermann geometry");
      }
   }

   public double angle(double centerAngle, double wheelX) {
      if (Double.isFinite(centerAngle) && !(Math.abs(centerAngle) >= Math.PI / 2) && Double.isFinite(wheelX)) {
         double tangent = Math.tan(centerAngle);
         double denominator = this.wheelbase - wheelX * tangent;
         if (denominator <= 0.0) {
            throw new IllegalArgumentException("Turn center lies inside steering axle");
         } else {
            return Math.atan(this.wheelbase * tangent / denominator);
         }
      } else {
         throw new IllegalArgumentException("Steering command");
      }
   }

   public double angle(double centerAngle, double wheelX, double wheelZ) {
      double reach = wheelZ - this.rearAxleZ;
      if (!Double.isFinite(reach) || Math.abs(reach - this.wheelbase) < 1.0E-6) {
         return this.angle(centerAngle, wheelX);
      } else if (!(reach <= 0.0) && !(reach > this.wheelbase + 1.0E-6)) {
         this.angle(centerAngle, wheelX);
         double tangent = Math.tan(centerAngle);
         return Math.atan(reach * tangent / (this.wheelbase - wheelX * tangent));
      } else {
         throw new IllegalArgumentException("Steered wheel outside the steered axles");
      }
   }

   public double maximumCenterAngle(double wheelX, double wheelZ, double maximumWheelAngle) {
      double reach = wheelZ - this.rearAxleZ;
      if (!Double.isFinite(reach) || Math.abs(reach - this.wheelbase) < 1.0E-6 || reach > this.wheelbase) {
         return this.maximumCenterAngle(wheelX, maximumWheelAngle);
      } else if (Double.isFinite(wheelX)
         && Double.isFinite(maximumWheelAngle)
         && !(maximumWheelAngle <= 0.0)
         && !(maximumWheelAngle >= Math.PI / 2)
         && !(reach <= 0.0)) {
         double tangent = Math.tan(maximumWheelAngle);
         return Math.atan(this.wheelbase * tangent / (reach + Math.abs(wheelX) * tangent));
      } else {
         throw new IllegalArgumentException("Steering travel");
      }
   }

   public double maximumCenterAngle(double wheelX, double maximumWheelAngle) {
      if (Double.isFinite(wheelX) && Double.isFinite(maximumWheelAngle) && !(maximumWheelAngle <= 0.0) && !(maximumWheelAngle >= Math.PI / 2)) {
         double tangent = Math.tan(maximumWheelAngle);
         return Math.atan(this.wheelbase * tangent / (this.wheelbase + Math.abs(wheelX) * tangent));
      } else {
         throw new IllegalArgumentException("Steering travel");
      }
   }
}
