package ivf.aircraft.frame;

import ivf.physics.math.Vec3;

public final class HandedBack {
   public static final double CARE = 6.0;
   private final ArcadeFlight law;
   private boolean driven;
   private double left;
   private Vec3 aim;

   public HandedBack(ArcadeFlight law) {
      this.law = law;
   }

   public boolean released(boolean drivenNow, boolean flies, Vec3 nose) {
      boolean begins = this.driven && !drivenNow && flies;
      this.driven = drivenNow;
      if (begins) {
         this.left = 6.0;
         this.aim = nose.y() < 0.0 ? new Vec3(nose.x(), 0.0, nose.z()).normalized() : nose;
      } else if (drivenNow || !flies) {
         this.left = 0.0;
      }

      return begins;
   }

   public boolean cares() {
      return this.left > 0.0;
   }

   public void step(double dt, boolean held, double power, boolean gearDown) {
      if (!held) {
         this.left -= dt;
      }

      this.law.step(new ArcadeFlight.Input(this.aim, 0.0, 0.0, 0.0, power, gearDown, false, false, Double.NEGATIVE_INFINITY));
   }
}
