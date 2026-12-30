package ivf.aircraft;

public record Su25Controls(
   double stickPitch,
   double stickRoll,
   double pedals,
   double throttleLeft,
   double throttleRight,
   boolean enginesOn,
   double flaps,
   boolean airbrake,
   boolean gearDown,
   double wheelBrakes,
   double pitchTrim
) {
   public static final Su25Controls PARKED = new Su25Controls(0.0, 0.0, 0.0, 0.0, 0.0, false, 0.0, false, true, 1.0, 0.0);

   public Su25Controls(
      double stickPitch,
      double stickRoll,
      double pedals,
      double throttleLeft,
      double throttleRight,
      boolean enginesOn,
      double flaps,
      boolean airbrake,
      boolean gearDown,
      double wheelBrakes,
      double pitchTrim
   ) {
      if (Math.abs(stickPitch) <= 1.0
         && Math.abs(stickRoll) <= 1.0
         && Math.abs(pedals) <= 1.0
         && Math.abs(pitchTrim) <= 1.0
         && throttleLeft >= 0.0
         && throttleLeft <= 1.0
         && throttleRight >= 0.0
         && throttleRight <= 1.0
         && flaps >= 0.0
         && flaps <= 1.0
         && wheelBrakes >= 0.0
         && wheelBrakes <= 1.0) {
         this.stickPitch = stickPitch;
         this.stickRoll = stickRoll;
         this.pedals = pedals;
         this.throttleLeft = throttleLeft;
         this.throttleRight = throttleRight;
         this.enginesOn = enginesOn;
         this.flaps = flaps;
         this.airbrake = airbrake;
         this.gearDown = gearDown;
         this.wheelBrakes = wheelBrakes;
         this.pitchTrim = pitchTrim;
      } else {
         throw new IllegalArgumentException("Su-25 control out of range");
      }
   }
}
