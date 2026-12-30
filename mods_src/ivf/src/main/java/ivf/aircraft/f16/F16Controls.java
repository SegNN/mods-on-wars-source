package ivf.aircraft.f16;

public record F16Controls(
   double stickPitch,
   double stickRoll,
   double pedals,
   double throttle,
   double afterburner,
   boolean engineOn,
   double speedbrake,
   boolean gearDown,
   double wheelBrakes,
   boolean nwsEngaged,
   double pitchTrim,
   double rollTrim,
   boolean altFlaps
) {
   public static final F16Controls PARKED = new F16Controls(0.0, 0.0, 0.0, 0.0, 0.0, false, 0.0, true, 1.0, false, 0.0, 0.0, false);

   public F16Controls(
      double stickPitch,
      double stickRoll,
      double pedals,
      double throttle,
      double afterburner,
      boolean engineOn,
      double speedbrake,
      boolean gearDown,
      double wheelBrakes,
      boolean nwsEngaged,
      double pitchTrim,
      double rollTrim,
      boolean altFlaps
   ) {
      if (Math.abs(stickPitch) <= 1.0
         && Math.abs(stickRoll) <= 1.0
         && Math.abs(pedals) <= 1.0
         && Math.abs(pitchTrim) <= 1.0
         && Math.abs(rollTrim) <= 1.0
         && throttle >= 0.0
         && throttle <= 1.0
         && afterburner >= 0.0
         && afterburner <= 1.0
         && speedbrake >= 0.0
         && speedbrake <= 1.0
         && wheelBrakes >= 0.0
         && wheelBrakes <= 1.0) {
         this.stickPitch = stickPitch;
         this.stickRoll = stickRoll;
         this.pedals = pedals;
         this.throttle = throttle;
         this.afterburner = afterburner;
         this.engineOn = engineOn;
         this.speedbrake = speedbrake;
         this.gearDown = gearDown;
         this.wheelBrakes = wheelBrakes;
         this.nwsEngaged = nwsEngaged;
         this.pitchTrim = pitchTrim;
         this.rollTrim = rollTrim;
         this.altFlaps = altFlaps;
      } else {
         throw new IllegalArgumentException("F-16 control out of range");
      }
   }
}
