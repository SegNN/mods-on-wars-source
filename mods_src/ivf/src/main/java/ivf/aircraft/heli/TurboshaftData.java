package ivf.aircraft.heli;

public record TurboshaftData(
   String name,
   double maxContinuous,
   double intermediate,
   double contingency,
   double zeroPowerNg,
   double idleNg,
   double maxNg,
   double lightOff,
   double startRate,
   double lag,
   double acceleration,
   double deceleration,
   double rundown,
   double fuelBase,
   double fuelPerPower,
   double dryMass,
   double flatLapse
) {
   public TurboshaftData(
      String name,
      double maxContinuous,
      double intermediate,
      double contingency,
      double zeroPowerNg,
      double idleNg,
      double maxNg,
      double lightOff,
      double startRate,
      double lag,
      double acceleration,
      double deceleration,
      double rundown,
      double fuelBase,
      double fuelPerPower,
      double dryMass,
      double flatLapse
   ) {
      if (zeroPowerNg < idleNg
         && idleNg < 1.0
         && maxNg >= 1.0
         && lightOff < zeroPowerNg
         && intermediate > 0.0
         && contingency >= intermediate
         && maxContinuous <= intermediate
         && flatLapse > 0.0
         && flatLapse <= 1.0) {
         this.name = name;
         this.maxContinuous = maxContinuous;
         this.intermediate = intermediate;
         this.contingency = contingency;
         this.zeroPowerNg = zeroPowerNg;
         this.idleNg = idleNg;
         this.maxNg = maxNg;
         this.lightOff = lightOff;
         this.startRate = startRate;
         this.lag = lag;
         this.acceleration = acceleration;
         this.deceleration = deceleration;
         this.rundown = rundown;
         this.fuelBase = fuelBase;
         this.fuelPerPower = fuelPerPower;
         this.dryMass = dryMass;
         this.flatLapse = flatLapse;
      } else {
         throw new IllegalArgumentException("turboshaft data");
      }
   }

   public TurboshaftData(
      String name,
      double maxContinuous,
      double intermediate,
      double contingency,
      double zeroPowerNg,
      double idleNg,
      double maxNg,
      double lightOff,
      double startRate,
      double lag,
      double acceleration,
      double deceleration,
      double rundown,
      double fuelBase,
      double fuelPerPower,
      double dryMass
   ) {
      this(
         name,
         maxContinuous,
         intermediate,
         contingency,
         zeroPowerNg,
         idleNg,
         maxNg,
         lightOff,
         startRate,
         lag,
         acceleration,
         deceleration,
         rundown,
         fuelBase,
         fuelPerPower,
         dryMass,
         1.0
      );
   }

   public double lapse(double plainLapse) {
      return Math.min(1.0, plainLapse / this.flatLapse);
   }

   public double gasPower(double ng) {
      double s = Math.max(0.0, (ng - this.zeroPowerNg) / (1.0 - this.zeroPowerNg));
      return this.intermediate * s * s;
   }

   public double speedFor(double power) {
      return this.zeroPowerNg + (1.0 - this.zeroPowerNg) * Math.sqrt(Math.max(0.0, power) / this.intermediate);
   }
}
