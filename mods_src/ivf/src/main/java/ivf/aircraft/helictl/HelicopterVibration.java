package ivf.aircraft.helictl;

public final class HelicopterVibration {
   public static final double TRANSITION_LEVEL = 0.45;
   public static final double TRANSITION_SPEED = 10.5;
   public static final double TRANSITION_WIDTH = 5.5;
   public static final double HIGH_SPEED_FROM = 45.0;
   public static final double HIGH_SPEED_TO = 88.0;
   public static final double HIGH_SPEED_LEVEL = 0.35;
   public static final double TIP_FROM = 0.86;
   public static final double TIP_TO = 0.98;
   public static final double TIP_LEVEL = 0.25;
   public static final double BASE_LEVEL = 0.05;
   public static final double STALL_FROM = 0.02;
   public static final double STALL_FRACTION = 0.1;
   public static final double STALL_LEVEL = 0.6;
   public static final double VORTEX_LEVEL = 0.9;
   public static final double VORTEX_POWER = 0.7;
   public static final HelicopterVibration.Parts NONE = new HelicopterVibration.Parts(0.0, 0.0, 0.0);
   public static final double TONAL_PITCH = 0.5;
   public static final double TONAL_YAW = 0.175;
   public static final double TONAL_ROLL = 0.4;
   public static final double STALL_PITCH = 0.6;
   public static final double STALL_YAW = 0.25;
   public static final double STALL_ROLL = 0.5;
   public static final double VORTEX_PITCH = 0.7;
   public static final double VORTEX_YAW = 0.35;
   public static final double VORTEX_ROLL = 0.6;
   private static final double[] RING_HZ = new double[]{3.1, 5.3, 7.9, 11.7};
   private static final double[] RING_WEIGHT = new double[]{0.35, 0.3, 0.2, 0.15};

   private HelicopterVibration() {
   }

   public static double tonal(double speed, boolean onGround, double tipMach) {
      if (onGround) {
         return 0.0;
      } else {
         double level = 0.05;
         double d = (speed - 10.5) / 5.5;
         double high = Math.max(0.0, Math.min(1.0, (speed - 45.0) / 43.0));
         double tip = Math.max(0.0, Math.min(1.0, (tipMach - 0.86) / 0.12));
         level = Math.sqrt(
            level * level
               + Math.pow(0.45 * Math.exp(-d * d), 2.0)
               + Math.pow(0.35 * Math.pow(high * high * (3.0 - 2.0 * high), 1.3), 2.0)
               + Math.pow(0.25 * tip * tip * (3.0 - 2.0 * tip), 2.0)
         );
         return Math.min(1.0, level);
      }
   }

   public static double stall(double fraction) {
      return 0.6 * Math.pow(Math.max(0.0, Math.min(1.0, (fraction - 0.02) / 0.08)), 0.8);
   }

   public static double vortex(double depth) {
      return 0.9 * Math.pow(Math.max(0.0, Math.min(1.0, depth)), 0.7);
   }

   public static HelicopterVibration.Parts parts(HelicopterInstruments i) {
      double spool = Math.max(0.0, Math.min(1.15, (double)(i.rotorRpm() / 100.0F)));
      double k = spool * spool;
      return !(k < 0.02) && !i.onGround()
         ? new HelicopterVibration.Parts(k * tonal(i.indicatedAirspeed(), i.onGround(), i.tipMach()), k * stall(i.rotorStall()), k * vortex(i.vortexRing()))
         : NONE;
   }

   public static HelicopterVibration.Angles shake(double seconds, HelicopterVibration.Parts parts, double rotorHz) {
      double tau = Math.PI * 2;
      double tonePitch = 0.0;
      double toneYaw = 0.0;
      double toneRoll = 0.0;
      double stallPitch = 0.0;
      double stallYaw = 0.0;
      double stallRoll = 0.0;
      double ringPitch = 0.0;
      double ringYaw = 0.0;
      double ringRoll = 0.0;
      if (parts.tonal() > 0.0) {
         double f = 4.0 * rotorHz * tau * seconds;
         double s = Math.sin(f);
         double s2 = Math.sin(2.0 * f + 1.1);
         tonePitch = parts.tonal() * 0.5 * (0.8 * s + 0.2 * s2);
         toneYaw = parts.tonal() * 0.175 * Math.sin(f + 0.6);
         toneRoll = parts.tonal() * 0.4 * Math.sin(f + 1.9);
      }

      if (parts.stall() > 0.0) {
         double a = rotorHz * tau * seconds;
         double b = Math.sin(a);
         double c = Math.sin(2.0 * a + 0.5);
         stallPitch = parts.stall() * 0.6 * (0.6 * b + 0.4 * c);
         stallYaw = parts.stall() * 0.25 * Math.sin(a + 2.2);
         stallRoll = parts.stall() * 0.5 * (0.7 * Math.sin(a + 1.3) + 0.3 * Math.sin(2.0 * a + 2.9));
      }

      if (parts.vortex() > 0.0) {
         double pulse = 0.5
            + 0.5 * (0.5 * Math.sin(tau * 0.83 * seconds) + 0.3 * Math.sin(tau * 1.7 * seconds + 1.0) + 0.2 * Math.sin(tau * 2.9 * seconds + 2.0));
         double env = parts.vortex() * pulse * pulse * 1.6;
         if (env > parts.vortex()) {
            env = parts.vortex();
         }

         ringPitch = env * 0.7 * broad(seconds, 0.0);
         ringYaw = env * 0.35 * broad(seconds, 1.9);
         ringRoll = env * 0.6 * broad(seconds, 3.7);
      }

      return new HelicopterVibration.Angles(tonePitch + stallPitch + ringPitch, toneYaw + stallYaw + ringYaw, toneRoll + stallRoll + ringRoll);
   }

   private static double broad(double seconds, double phase) {
      double s = 0.0;

      for (int i = 0; i < RING_HZ.length; i++) {
         s += RING_WEIGHT[i] * Math.sin((Math.PI * 2) * RING_HZ[i] * seconds + phase * (i + 1));
      }

      return s;
   }

   public record Angles(double pitch, double yaw, double roll) {
   }

   public record Parts(double tonal, double stall, double vortex) {
      public double level() {
         return Math.min(1.0, Math.sqrt(this.tonal * this.tonal + this.stall * this.stall + this.vortex * this.vortex));
      }
   }
}
