package ivf.aircraft.damage;

public final class StructuralIntegrity {
   private double bend;
   private double plane;
   private double overloadTime;
   private double damage;
   private double deformation;
   private double wear;
   private boolean failed;

   public void load(double dt, double bendingUltimate, double planeUltimate, double weaponStrength, double gRatio, boolean contactShock) {
      if (!this.failed) {
         double k = -Math.expm1(-dt / 0.1);
         this.bend = this.bend + (bendingUltimate - this.bend) * k;
         this.plane = this.plane + (planeUltimate - this.plane) * k;
         double reserve = Math.max(0.08, weaponStrength * (1.0 - 0.65 * this.damage));
         double stress = Math.max(Math.abs(this.bend), Math.abs(this.plane)) / reserve;
         if (contactShock) {
            stress = 0.0;
            this.bend = this.plane = 0.0;
         }

         double ratio = Math.max(stress, gRatio / reserve / 1.5);
         double excess = Math.max(0.0, ratio * 1.5 - 1.0);
         if (excess > 0.0) {
            this.deformation = Math.min(1.0, this.deformation + dt * excess * 0.12);
            this.damage = Math.min(1.0, this.damage + dt * excess * excess * 0.025);
         }

         if (ratio > 1.0) {
            this.overloadTime = this.overloadTime + dt * Math.min(12.0, 1.0 + 8.0 * (ratio - 1.0));
         } else {
            this.overloadTime = Math.max(0.0, this.overloadTime - 2.0 * dt);
         }

         if (this.overloadTime >= 0.16 || this.damage >= 1.0) {
            this.failed = true;
         }
      }
   }

   public void impact(double normalSpeed, double reducedMass, double memberMass, double yieldSpeed) {
      this.impact(impactSeverity(normalSpeed, reducedMass, memberMass, yieldSpeed), 0.0);
   }

   static double impactSeverity(double normalSpeed, double reducedMass, double memberMass, double yieldSpeed) {
      if (normalSpeed <= 1.0) {
         return 0.0;
      } else {
         double energy = 0.5 * Math.max(0.0, reducedMass) * normalSpeed * normalSpeed;
         double onset = 0.5 * Math.max(20.0, memberMass) * yieldSpeed * yieldSpeed;
         return energy / onset;
      }
   }

   void impact(double severity, double previousSeverity) {
      if (!this.failed && !(severity <= 1.0) && !(severity <= previousSeverity)) {
         double excess = severity - 1.0;
         double previousExcess = Math.max(0.0, previousSeverity - 1.0);
         this.deformation = Math.min(1.0, this.deformation + 0.1 * (excess - previousExcess));
         this.damage = Math.min(1.0, this.damage + 0.12 * (Math.pow(excess, 1.3) - Math.pow(previousExcess, 1.3)));
         if (this.damage >= 1.0) {
            this.failed = true;
         }
      }
   }

   public void scrape(double dt, double speed) {
      if (speed > 0.4) {
         this.wear = Math.min(1.0, this.wear + dt * Math.min(40.0, speed) * 8.0E-4);
      }
   }

   public boolean failed() {
      return this.failed;
   }

   public double damage() {
      return this.damage;
   }

   public double deformation() {
      return this.deformation;
   }

   public double wear() {
      return this.wear;
   }

   public void breakNow() {
      this.failed = true;
      this.damage = 1.0;
   }

   public double[] save() {
      return new double[]{this.failed ? 1.0 : this.damage, this.deformation, this.wear};
   }

   public void restore(double damage, double deformation, double wear) {
      this.damage = unit(damage);
      this.deformation = unit(deformation);
      this.wear = unit(wear);
      this.failed = this.damage >= 1.0;
      this.bend = this.plane = this.overloadTime = 0.0;
   }

   private static double unit(double v) {
      return Double.isFinite(v) ? Math.max(0.0, Math.min(1.0, v)) : 0.0;
   }
}
