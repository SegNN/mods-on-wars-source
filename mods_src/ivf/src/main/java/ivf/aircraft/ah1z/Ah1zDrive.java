package ivf.aircraft.ah1z;

import ivf.aircraft.heli.Ah1zSpec;

public final class Ah1zDrive {
   public static final double ROTOR_RPM = Ah1zSpec.ROTOR.omega() * 30.0 / Math.PI;
   public static final double TAIL_RATIO = Ah1zSpec.TAIL.gearRatio();
   public static final double BLUR_START = 0.28;
   public static final double BLUR_FULL = 0.5;
   public static final double TURNING = 0.02;
   private final Ah1zDrive.Phase[] phase = new Ah1zDrive.Phase[]{Ah1zDrive.Phase.OFF, Ah1zDrive.Phase.OFF};
   private final double[] gas = new double[2];
   private double rotor;
   private double flapLongitudinal;
   private double flapLateral;
   private double held = Double.NaN;

   public Ah1zDrive.Phase phase(int engine) {
      return this.phase[engine];
   }

   public double gas(int engine) {
      return this.gas[engine];
   }

   public boolean running(int engine) {
      return this.phase[engine] == Ah1zDrive.Phase.RUNNING || this.phase[engine] == Ah1zDrive.Phase.STARTING;
   }

   public boolean anyRunning() {
      return this.running(0) || this.running(1);
   }

   public void engine(int engine, Ah1zDrive.Phase phase, double gas) {
      this.phase[engine] = phase;
      this.gas[engine] = Double.isFinite(gas) ? Math.max(0.0, Math.min(1.2, gas)) : 0.0;
   }

   public double rotor() {
      return this.rotor;
   }

   public void rotor(double fraction) {
      this.rotor = Double.isFinite(fraction) ? Math.max(0.0, Math.min(1.5, fraction)) : 0.0;
   }

   public void hold(double fraction) {
      this.held = Double.isNaN(fraction) ? Double.NaN : Math.max(0.0, Math.min(1.2, fraction));
      if (!Double.isNaN(this.held)) {
         this.rotor = this.held;
      }
   }

   public double held() {
      return this.held;
   }

   public double rotorRpm() {
      return this.rotor * ROTOR_RPM;
   }

   public double tailRpm() {
      return this.rotor * ROTOR_RPM * TAIL_RATIO;
   }

   public double flapLongitudinal() {
      return this.flapLongitudinal;
   }

   public double flapLateral() {
      return this.flapLateral;
   }

   public void flapping(double longitudinal, double lateral) {
      this.flapLongitudinal = clamp(longitudinal);
      this.flapLateral = clamp(lateral);
   }

   private static double clamp(double a) {
      return Double.isFinite(a) ? Math.max(-0.3, Math.min(0.3, a)) : 0.0;
   }

   public static double blur(double rotor) {
      double t = (rotor - 0.28) / 0.21999999999999997;
      return Math.max(0.0, Math.min(1.0, t));
   }

   public double[] save() {
      return new double[]{this.phase[0].ordinal(), this.phase[1].ordinal(), this.gas[0], this.gas[1], this.rotor};
   }

   public void load(double[] v) {
      if (v != null && v.length == 5) {
         for (int i = 0; i < 2; i++) {
            int p = (int)v[i];
            this.phase[i] = p >= 0 && p < Ah1zDrive.Phase.values().length ? Ah1zDrive.Phase.values()[p] : Ah1zDrive.Phase.OFF;
            this.gas[i] = Math.max(0.0, Math.min(1.2, v[2 + i]));
         }

         this.rotor = Math.max(0.0, Math.min(1.5, v[4]));
      }
   }

   public static enum Phase {
      OFF,
      STARTING,
      RUNNING,
      STOPPING;
   }
}
