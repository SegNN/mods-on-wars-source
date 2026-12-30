package ivf.aircraft.helictl;

import ivf.aircraft.frame.MouseStickTuning;
import java.util.Arrays;

public final class HelicopterControlInput {
   public static final double COLLECTIVE_FINE = 0.08;
   public static final double COLLECTIVE_RATE = 0.4;
   public static final double COLLECTIVE_RAMP = 0.6;
   public static final double WHEEL_STEP = 0.01;
   public static final double COLLECTIVE_CREEP = 0.03;
   public static final double STICK_RATE = 2.0;
   public static final double CENTRE_RATE = 3.0;
   public static final double PEDAL_RATE = 1.5;
   public static final double PEDAL_CENTRE_RATE = 3.0;
   public static final double LEVER_RATE = 0.5;
   public static final double MOUSE_GAIN = 0.0022222222222222222;
   public static final double MOUSE_EXPO = 0.5;
   public static final double MOUSE_SMOOTH = 0.05;
   private final int engineCount;
   private final boolean assisted;
   public boolean mouseStick = true;
   public boolean assistedLevers;
   public boolean friction = true;
   public double mouseCentring;
   public MouseStickTuning tuning = MouseStickTuning.DEFAULT;
   private boolean aimed;
   private double aimPitch;
   private double aimRoll;
   private double aimPedals;
   private double collective;
   private double collectiveHeld;
   private double pitchOffset;
   private double rollOffset;
   private double pedalOffset;
   private double virtualPitch;
   private double virtualRoll;
   private double cyclicPitch;
   private double cyclicRoll;
   private double pedals;
   private double trimPitch;
   private double trimRoll;
   private double trimPedals;
   private final float[] levers;
   private int engines;
   private int aids = 1;
   private boolean rotorBrake;
   private boolean trimRelease;

   public void aim(double pitch, double roll, double pedals) {
      this.aimed = true;
      this.aimPitch = clamp(pitch, -1.0, 1.0);
      this.aimRoll = clamp(roll, -1.0, 1.0);
      this.aimPedals = clamp(pedals, -1.0, 1.0);
   }

   public void clearAim() {
      if (this.aimed) {
         this.aimed = false;
         this.virtualPitch = unexpo(this.pitchOffset);
         this.virtualRoll = unexpo(this.rollOffset);
      }
   }

   public boolean aimed() {
      return this.aimed;
   }

   public HelicopterControlInput(int engineCount) {
      this(engineCount, false);
   }

   public HelicopterControlInput(int engineCount, boolean assisted) {
      this.engineCount = Math.max(1, Math.min(4, engineCount));
      this.levers = new float[this.engineCount];
      this.assisted = assisted;
   }

   public boolean assisted() {
      return this.assisted;
   }

   public void load(HelicopterControls c) {
      this.collective = c.collective();
      this.trimPitch = c.trimPitch();
      this.trimRoll = c.trimRoll();
      this.trimPedals = c.trimPedals();
      this.cyclicPitch = c.cyclicPitch();
      this.cyclicRoll = c.cyclicRoll();
      this.pedals = c.pedals();
      this.pitchOffset = this.cyclicPitch - this.trimPitch;
      this.rollOffset = this.cyclicRoll - this.trimRoll;
      this.pedalOffset = this.pedals - this.trimPedals;
      this.virtualPitch = unexpo(this.pitchOffset);
      this.virtualRoll = unexpo(this.rollOffset);

      for (int i = 0; i < this.engineCount; i++) {
         this.levers[i] = i < c.engineCount() ? c.lever(i) : 0.0F;
      }

      this.engines = c.engines() & (1 << this.engineCount) - 1;
      this.aids = c.aids();
      this.rotorBrake = c.rotorBrake();
      this.trimRelease = false;
      this.collectiveHeld = 0.0;
      if (this.assisted) {
         this.collective = 0.5;
         this.cyclicPitch = this.cyclicRoll = this.pedals = this.trimPitch = this.trimRoll = this.trimPedals = 0.0;
         this.pitchOffset = this.rollOffset = this.pedalOffset = this.virtualPitch = this.virtualRoll = 0.0;
      }
   }

   public void mouse(double yaw, double pitch) {
      if (this.mouseStick) {
         double gain = this.tuning.gain(0.0022222222222222222);
         this.virtualRoll = virtual(this.virtualRoll + yaw * gain, this.trimRoll);
         this.virtualPitch = virtual(this.virtualPitch + pitch * gain, this.trimPitch);
      }
   }

   private static double virtual(double v, double trim) {
      return clamp(v, unexpo(-1.0 - trim), unexpo(1.0 - trim));
   }

   public void mouseStick(boolean on) {
      if (on != this.mouseStick) {
         this.mouseStick = on;
         if (on) {
            this.virtualPitch = unexpo(this.cyclicPitch - this.trimPitch);
            this.virtualRoll = unexpo(this.cyclicRoll - this.trimRoll);
         } else {
            this.pitchOffset = this.cyclicPitch - this.trimPitch;
            this.rollOffset = this.cyclicRoll - this.trimRoll;
         }
      }
   }

   public void toggleEngine(int engine) {
      if (engine >= 0 && engine < this.engineCount) {
         if (this.assisted) {
            this.engines = this.engines == 0 ? (1 << this.engineCount) - 1 : 0;
            Arrays.fill(this.levers, this.engines == 0 ? 0.0F : 1.0F);
         } else {
            this.engines ^= 1 << engine;
         }
      }
   }

   public void toggleAid(int bit) {
      if (!this.assisted) {
         this.aids ^= bit & 15;
      }
   }

   public void step(double dt, HelicopterControlInput.Keys k) {
      int dir = (k.collectiveUp ? 1 : 0) - (k.collectiveDown ? 1 : 0);
      if (dir != 0) {
         double before = this.collectiveHeld;
         this.collectiveHeld += dt;
         this.collective = this.collective + dir * (rampTravel(this.collectiveHeld) - rampTravel(before));
      } else {
         this.collectiveHeld = 0.0;
         if (!this.friction) {
            this.collective -= 0.03 * dt;
         }
      }

      this.collective = clamp(this.collective + k.wheel * 0.01, 0.0, 1.0);
      if (this.assisted) {
         this.collective = dir > 0 ? 1.0 : (dir < 0 ? 0.0 : 0.5);
      }

      boolean releasing = this.trimRelease && !k.trimRelease;
      this.trimRelease = k.trimRelease;
      if (releasing) {
         this.retrim(this.cyclicPitch, this.cyclicRoll, this.pedals);
      }

      if (k.trimReset) {
         this.retrim(0.0, 0.0, 0.0);
      }

      if (this.assisted) {
         this.trimRelease = false;
         this.trimPitch = this.trimRoll = this.trimPedals = 0.0;
         if (k.trimReset) {
            this.cyclicPitch = this.cyclicRoll = 0.0;
            this.pitchOffset = this.rollOffset = this.virtualPitch = this.virtualRoll = 0.0;
         }
      }

      int pitchKey = (k.cyclicAft ? 1 : 0) - (k.cyclicForward ? 1 : 0);
      int rollKey = (k.cyclicRight ? 1 : 0) - (k.cyclicLeft ? 1 : 0);
      if (this.mouseStick && this.aimed) {
         double smooth = MouseStickTuning.follow(this.tuning.lag(0.05), dt);
         this.cyclicPitch = this.cyclicPitch + (clamp(this.trimPitch + this.aimPitch + pitchKey, -1.0, 1.0) - this.cyclicPitch) * smooth;
         this.cyclicRoll = this.cyclicRoll + (clamp(this.trimRoll + this.aimRoll + rollKey, -1.0, 1.0) - this.cyclicRoll) * smooth;
         this.pitchOffset = this.cyclicPitch - this.trimPitch;
         this.rollOffset = this.cyclicRoll - this.trimRoll;
      } else if (this.mouseStick) {
         if (pitchKey != 0) {
            this.virtualPitch = virtual(this.virtualPitch + pitchKey * 2.0 * dt, this.trimPitch);
         }

         if (rollKey != 0) {
            this.virtualRoll = virtual(this.virtualRoll + rollKey * 2.0 * dt, this.trimRoll);
         }

         if (this.mouseCentring > 0.0 && !this.trimRelease) {
            double c = Math.exp(-dt / this.mouseCentring);
            if (pitchKey == 0) {
               this.virtualPitch *= c;
            }

            if (rollKey == 0) {
               this.virtualRoll *= c;
            }
         }

         double smooth = MouseStickTuning.follow(this.tuning.lag(0.05), dt);
         this.cyclicPitch = this.cyclicPitch + (clamp(this.trimPitch + expo(this.virtualPitch), -1.0, 1.0) - this.cyclicPitch) * smooth;
         this.cyclicRoll = this.cyclicRoll + (clamp(this.trimRoll + expo(this.virtualRoll), -1.0, 1.0) - this.cyclicRoll) * smooth;
         this.pitchOffset = this.cyclicPitch - this.trimPitch;
         this.rollOffset = this.cyclicRoll - this.trimRoll;
      } else {
         this.pitchOffset = this.keyed(this.pitchOffset, pitchKey, this.trimPitch, 2.0, 3.0, dt);
         this.rollOffset = this.keyed(this.rollOffset, rollKey, this.trimRoll, 2.0, 3.0, dt);
         this.cyclicPitch = clamp(this.trimPitch + this.pitchOffset, -1.0, 1.0);
         this.cyclicRoll = clamp(this.trimRoll + this.rollOffset, -1.0, 1.0);
      }

      int pedalKey = (k.pedalRight ? 1 : 0) - (k.pedalLeft ? 1 : 0);
      this.pedalOffset = this.keyed(this.pedalOffset, pedalKey, this.trimPedals, 1.5, 3.0, dt);
      this.pedals = clamp(this.trimPedals + this.pedalOffset + (this.mouseStick && this.aimed ? this.aimPedals : 0.0), -1.0, 1.0);
      int leverKey = (k.leversUp ? 1 : 0) - (k.leversDown ? 1 : 0);
      if ((!this.assisted || this.assistedLevers) && leverKey != 0) {
         for (int i = 0; i < this.engineCount; i++) {
            this.levers[i] = (float)clamp(this.levers[i] + leverKey * 0.5 * dt, 0.0, 1.0);
         }
      }

      this.rotorBrake = !this.assisted && k.rotorBrake;
   }

   private double keyed(double offset, int key, double trim, double rate, double centre, double dt) {
      if (key != 0) {
         return clamp(offset + key * rate * dt, -1.0 - trim, 1.0 - trim);
      } else if (this.trimRelease) {
         return offset;
      } else {
         double step = centre * dt;
         return offset > 0.0 ? Math.max(0.0, offset - step) : Math.min(0.0, offset + step);
      }
   }

   private void retrim(double pitch, double roll, double pedal) {
      this.trimPitch = pitch;
      this.trimRoll = roll;
      this.trimPedals = pedal;
      this.pitchOffset = this.cyclicPitch - this.trimPitch;
      this.rollOffset = this.cyclicRoll - this.trimRoll;
      this.pedalOffset = this.pedals - this.trimPedals;
      this.virtualPitch = unexpo(this.pitchOffset);
      this.virtualRoll = unexpo(this.rollOffset);
   }

   static double rampTravel(double t) {
      double r = Math.min(t, 0.6);
      double ramp = 0.08 * r + 0.32 * r * r / 1.2;
      return ramp + Math.max(0.0, t - 0.6) * 0.4;
   }

   static double expo(double x) {
      return x * 0.5 + x * x * x * 0.5;
   }

   static double unexpo(double y) {
      double lo = -2.0;
      double hi = 2.0;

      for (int i = 0; i < 60; i++) {
         double m = (lo + hi) / 2.0;
         if (expo(m) < y) {
            lo = m;
         } else {
            hi = m;
         }
      }

      return (lo + hi) / 2.0;
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public double collective() {
      return this.collective;
   }

   public double cyclicPitch() {
      return this.cyclicPitch;
   }

   public double cyclicRoll() {
      return this.cyclicRoll;
   }

   public double pedals() {
      return this.pedals;
   }

   public double trimPitch() {
      return this.trimPitch;
   }

   public double trimRoll() {
      return this.trimRoll;
   }

   public double trimPedals() {
      return this.trimPedals;
   }

   public double virtualPitch() {
      return clamp(this.trimPitch + expo(this.virtualPitch), -1.0, 1.0);
   }

   public double virtualRoll() {
      return clamp(this.trimRoll + expo(this.virtualRoll), -1.0, 1.0);
   }

   public int engineCount() {
      return this.engineCount;
   }

   public float lever(int engine) {
      return this.levers[engine];
   }

   public boolean engineOn(int engine) {
      return (this.engines >> engine & 1) != 0;
   }

   public int engines() {
      return this.engines;
   }

   public int aids() {
      return this.aids;
   }

   public boolean rotorBrake() {
      return this.rotorBrake;
   }

   public boolean trimRelease() {
      return this.trimRelease;
   }

   public HelicopterControls snapshot() {
      return new HelicopterControls(
         (float)this.collective,
         (float)this.cyclicPitch,
         (float)this.cyclicRoll,
         (float)this.pedals,
         (float)this.trimPitch,
         (float)this.trimRoll,
         (float)this.trimPedals,
         this.levers,
         this.engines,
         this.aids,
         this.rotorBrake,
         this.trimRelease
      );
   }

   public static final class Keys {
      public boolean collectiveUp;
      public boolean collectiveDown;
      public boolean cyclicForward;
      public boolean cyclicAft;
      public boolean cyclicLeft;
      public boolean cyclicRight;
      public boolean pedalLeft;
      public boolean pedalRight;
      public boolean leversUp;
      public boolean leversDown;
      public boolean rotorBrake;
      public boolean trimRelease;
      public boolean trimReset;
      public int wheel;

      public void clear() {
         this.collectiveUp = this.collectiveDown = this.cyclicForward = this.cyclicAft = this.cyclicLeft = this.cyclicRight = this.pedalLeft = this.pedalRight = this.leversUp = this.leversDown = this.rotorBrake = this.trimRelease = this.trimReset = false;
         this.wheel = 0;
      }
   }
}
