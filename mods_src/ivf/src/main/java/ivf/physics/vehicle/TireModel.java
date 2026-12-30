package ivf.physics.vehicle;

public final class TireModel {
   private TireModel() {
   }

   public static TireModel.Result impulses(
      TireSpec tire,
      double dt,
      double load,
      double friction,
      double slipForward,
      double slipLateral,
      double aheadForward,
      double aheadLateral,
      double referenceSpeed,
      double massLocked,
      double massFree,
      double brakeImpulse,
      double massLateral
   ) {
      double sf = slipForward + aheadForward;
      double sl = slipLateral + aheadLateral;
      TireModel.Law wish = law(tire, dt, load, friction, sf, sl, referenceSpeed);
      if (wish.demandRatio() == 0.0) {
         return new TireModel.Result(0.0, 0.0, 0.0);
      } else {
         double forward = cap(wish.forward(), forwardLimit(Math.abs(sf), massLocked, massFree, brakeImpulse), sf);
         double lateral = cap(wish.lateral(), massLateral * Math.abs(sl), sl);
         double viaBrake = Math.signum(forward) * Math.min(Math.abs(forward), Math.max(0.0, brakeImpulse));
         return new TireModel.Result(forward, lateral, wish.demandRatio(), viaBrake);
      }
   }

   public static TireModel.Law law(TireSpec tire, double dt, double load, double friction, double sf, double sl, double referenceSpeed) {
      if (load > 0.0 && friction > 0.0 && dt > 0.0) {
         double u = Math.max(referenceSpeed, 0.001);
         double kappa = sf / u;
         double alpha = Math.atan(sl / u);
         double fx = tire.longitudinalStiffness() * load * kappa;
         double fy = tire.corneringStiffness() * load * alpha;
         double demand = Math.hypot(fx, fy);
         double limit = friction * load;
         if (demand < 1.0E-12) {
            return new TireModel.Law(0.0, 0.0, 0.0);
         } else {
            double ratio = demand / limit;
            double force = limit * curve(ratio, tire.slideRatio());
            return new TireModel.Law(-fx / demand * force * dt, -fy / demand * force * dt, ratio);
         }
      } else {
         return new TireModel.Law(0.0, 0.0, 0.0);
      }
   }

   static double forwardLimit(double slip, double massLocked, double massFree, double brakeImpulse) {
      if (brakeImpulse <= 0.0) {
         return massFree * slip;
      } else {
         double lockedSlip = brakeImpulse / massLocked;
         return slip <= lockedSlip ? massLocked * slip : brakeImpulse + massFree * (slip - lockedSlip);
      }
   }

   public static double curve(double ratio, double slide) {
      if (ratio <= 0.0) {
         return 0.0;
      } else {
         double r2 = ratio * ratio;
         double saturated = ratio / Math.sqrt(Math.sqrt(1.0 + r2 * r2));
         double t = Math.min(1.0, Math.max(0.0, (ratio - 2.0) / 3.0));
         t = t * t * (3.0 - 2.0 * t);
         return saturated * (1.0 - (1.0 - slide) * t);
      }
   }

   private static double cap(double impulse, double maximum, double slip) {
      double magnitude = Math.min(Math.abs(impulse), maximum);
      return slip > 0.0 ? -magnitude : magnitude;
   }

   public record Law(double forward, double lateral, double demandRatio) {
   }

   public record Result(double forward, double lateral, double demandRatio, double forwardViaBrake) {
      Result(double forward, double lateral, double demandRatio) {
         this(forward, lateral, demandRatio, 0.0);
      }
   }
}
