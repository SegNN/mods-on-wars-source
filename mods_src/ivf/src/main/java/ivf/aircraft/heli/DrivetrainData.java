package ivf.aircraft.heli;

public record DrivetrainData(
   double transmissionLimit,
   double oneEngineLimit,
   double efficiency,
   double accessoryPower,
   double governorGain,
   double governorIntegral,
   double droop,
   double loadLag,
   double brakeTorque
) {
   public DrivetrainData(
      double transmissionLimit,
      double oneEngineLimit,
      double efficiency,
      double accessoryPower,
      double governorGain,
      double governorIntegral,
      double droop,
      double loadLag,
      double brakeTorque
   ) {
      if (transmissionLimit > 0.0
         && oneEngineLimit > 0.0
         && efficiency > 0.0
         && efficiency <= 1.0
         && governorGain > 0.0
         && governorIntegral >= 0.0
         && loadLag > 0.0) {
         this.transmissionLimit = transmissionLimit;
         this.oneEngineLimit = oneEngineLimit;
         this.efficiency = efficiency;
         this.accessoryPower = accessoryPower;
         this.governorGain = governorGain;
         this.governorIntegral = governorIntegral;
         this.droop = droop;
         this.loadLag = loadLag;
         this.brakeTorque = brakeTorque;
      } else {
         throw new IllegalArgumentException("drivetrain data");
      }
   }
}
