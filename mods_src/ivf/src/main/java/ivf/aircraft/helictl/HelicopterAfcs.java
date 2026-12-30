package ivf.aircraft.helictl;

public final class HelicopterAfcs {
   public static final int SCAS = 1;
   public static final int ATTITUDE = 2;
   public static final int HEADING = 4;
   public static final int HOVER = 8;
   public static final int AID_BITS = 4;
   public static final int DEFAULT_AIDS = 1;
   public static final HelicopterAfcs.Gains DEFAULT = new HelicopterAfcs.Gains(
      0.25, 0.5, 0.6, 2.0, 1.5, 0.1, 0.15, 1.0, 0.2, 0.2, 0.05, 1.0, 0.05, 20.0, 8.0, 0.02, 0.004, 0.17, 0.05, 0.02, 0.1, 0.5
   );
   private final HelicopterAfcs.Gains gains;
   private double pitchDelta;
   private double rollDelta;
   private double pedalDelta;
   private double collectiveDelta;
   private double slowP;
   private double slowQ;
   private double slowR;
   private boolean attitude;
   private boolean heading;
   private boolean hover;
   private boolean height;
   private double pitchRef;
   private double rollRef;
   private double pitchInt;
   private double rollInt;
   private double headingRef;
   private double driftForward;
   private double driftRight;
   private double heightError;
   private double lastCollective = Double.NaN;
   private double collectiveStillFor;

   public HelicopterAfcs() {
      this(DEFAULT);
   }

   public HelicopterAfcs(HelicopterAfcs.Gains gains) {
      this.gains = gains;
   }

   public HelicopterAfcs.Gains gains() {
      return this.gains;
   }

   public void reset() {
      this.pitchDelta = this.rollDelta = this.pedalDelta = this.collectiveDelta = 0.0;
      this.slowP = this.slowQ = this.slowR = 0.0;
      this.attitude = this.heading = this.hover = this.height = false;
      this.pitchRef = this.rollRef = this.pitchInt = this.rollInt = this.headingRef = this.driftForward = this.driftRight = this.heightError = 0.0;
      this.lastCollective = Double.NaN;
      this.collectiveStillFor = 0.0;
   }

   public void step(
      double dt,
      HelicopterAfcs.Sensors s,
      int aids,
      double collective,
      double cyclicPitch,
      double cyclicRoll,
      double pedals,
      double trimPitch,
      double trimRoll,
      double trimPedals,
      boolean trimRelease
   ) {
      if (dt > 0.0 && Double.isFinite(dt)) {
         HelicopterAfcs.Gains g = this.gains;
         double a = -Math.expm1(-dt / g.washout());
         double ay = -Math.expm1(-dt / g.yawWashout());
         this.slowP = this.slowP + (s.p - this.slowP) * a;
         this.slowQ = this.slowQ + (s.q - this.slowQ) * a;
         this.slowR = this.slowR + (s.r - this.slowR) * ay;
         boolean scas = (aids & 1) != 0;
         double scasPitch = 0.0;
         double scasRoll = 0.0;
         double scasYaw = 0.0;
         if (scas) {
            scasPitch = clamp(-g.pitchDamping() * (s.q - this.slowQ), g.scasAuthority());
            scasRoll = clamp(-g.rollDamping() * (s.p - this.slowP), g.scasAuthority());
            scasYaw = clamp(-g.yawDamping() * (s.r - this.slowR), g.scasYawAuthority());
         }

         boolean air = scas && !s.onGround;
         boolean cyclicFree = !trimRelease && Math.abs(cyclicPitch - trimPitch) < g.detent() && Math.abs(cyclicRoll - trimRoll) < g.detent();
         double ground = Math.hypot(s.velForward, s.velRight);
         boolean wantHover = air && cyclicFree && (aids & 8) != 0 && ground < g.hoverSpeed();
         boolean wantAttitude = air && cyclicFree && ((aids & 2) != 0 || wantHover);
         if (wantAttitude && !this.attitude) {
            this.pitchRef = s.pitch;
            this.rollRef = s.roll;
            this.pitchInt = this.rollInt = 0.0;
         }

         if (wantHover && !this.hover) {
            this.driftForward = this.driftRight = 0.0;
            if (this.attitude) {
               this.pitchRef = s.pitch;
               this.rollRef = s.roll;
            }
         }

         this.attitude = wantAttitude;
         this.hover = wantHover;
         double holdPitch = 0.0;
         double holdRoll = 0.0;
         if (this.attitude) {
            double pitchTarget = this.pitchRef;
            double rollTarget = this.rollRef;
            if (this.hover) {
               this.driftForward = this.driftForward + s.velForward * dt;
               this.driftRight = this.driftRight + s.velRight * dt;
               pitchTarget += clamp(g.hoverVelocityGain() * s.velForward + g.hoverIntegral() * this.driftForward, g.hoverTilt());
               rollTarget -= clamp(g.hoverVelocityGain() * s.velRight + g.hoverIntegral() * this.driftRight, g.hoverTilt());
               this.driftForward = clamp(this.driftForward, g.hoverTilt() / Math.max(1.0E-9, g.hoverIntegral()));
               this.driftRight = clamp(this.driftRight, g.hoverTilt() / Math.max(1.0E-9, g.hoverIntegral()));
            }

            double ep = s.pitch - pitchTarget;
            double er = s.roll - rollTarget;
            double up = -(g.attitudeGain() * ep + g.attitudeIntegral() * this.pitchInt);
            double ur = -(g.attitudeGain() * er + g.attitudeIntegral() * this.rollInt);
            if (Math.abs(up) < g.holdAuthority() || up * ep > 0.0) {
               this.pitchInt += ep * dt;
            }

            if (Math.abs(ur) < g.holdAuthority() || ur * er > 0.0) {
               this.rollInt += er * dt;
            }

            holdPitch = clamp(up, g.holdAuthority());
            holdRoll = clamp(ur, g.holdAuthority());
         }

         boolean wantHeading = air && (aids & 4) != 0 && !trimRelease && Math.abs(pedals - trimPedals) < g.detent() && s.airspeed < g.headingSpeed();
         if (!wantHeading) {
            this.heading = false;
         } else if (!this.heading) {
            this.headingRef = s.heading;
            this.heading = Math.abs(s.r) < g.headingCapture();
         }

         double holdYaw = this.heading ? clamp(-g.headingGain() * wrap(s.heading - this.headingRef), g.holdAuthority()) : 0.0;
         boolean collectiveMoved = Double.isNaN(this.lastCollective) || Math.abs(collective - this.lastCollective) > 1.0E-6;
         this.lastCollective = collective;
         this.collectiveStillFor = collectiveMoved ? 0.0 : this.collectiveStillFor + dt;
         boolean wantHeight = this.hover && this.collectiveStillFor >= g.collectiveStill();
         if (wantHeight && !this.height) {
            this.heightError = 0.0;
         }

         this.height = wantHeight;
         if (this.height) {
            this.heightError = this.heightError + s.velUp * dt;
            this.heightError = clamp(this.heightError, g.collectiveAuthority() / Math.max(1.0E-9, g.heightIntegral()));
         }

         this.collectiveDelta = this.height ? clamp(-(g.heightGain() * s.velUp + g.heightIntegral() * this.heightError), g.collectiveAuthority()) : 0.0;
         this.pitchDelta = scasPitch + holdPitch;
         this.rollDelta = scasRoll + holdRoll;
         this.pedalDelta = scasYaw + holdYaw;
         if (s.onGround) {
            this.pitchInt = this.rollInt = 0.0;
         }
      }
   }

   public double pitchDelta() {
      return this.pitchDelta;
   }

   public double rollDelta() {
      return this.rollDelta;
   }

   public double pedalDelta() {
      return this.pedalDelta;
   }

   public double collectiveDelta() {
      return this.collectiveDelta;
   }

   public boolean attitudeHolding() {
      return this.attitude && !this.hover;
   }

   public boolean hoverHolding() {
      return this.hover;
   }

   public boolean headingHolding() {
      return this.heading;
   }

   public boolean heightHolding() {
      return this.height;
   }

   public int engaged(int aids) {
      return aids & 1 | (this.attitudeHolding() ? 2 : 0) | (this.heading ? 4 : 0) | (this.hover ? 8 : 0);
   }

   static double clamp(double v, double limit) {
      return Math.max(-limit, Math.min(limit, v));
   }

   static double wrap(double angle) {
      return Math.IEEEremainder(angle, Math.PI * 2);
   }

   public record Gains(
      double rollDamping,
      double pitchDamping,
      double yawDamping,
      double washout,
      double yawWashout,
      double scasAuthority,
      double scasYawAuthority,
      double attitudeGain,
      double attitudeIntegral,
      double holdAuthority,
      double detent,
      double headingGain,
      double headingCapture,
      double headingSpeed,
      double hoverSpeed,
      double hoverVelocityGain,
      double hoverIntegral,
      double hoverTilt,
      double heightGain,
      double heightIntegral,
      double collectiveAuthority,
      double collectiveStill
   ) {
      public Gains(
         double rollDamping,
         double pitchDamping,
         double yawDamping,
         double washout,
         double yawWashout,
         double scasAuthority,
         double scasYawAuthority,
         double attitudeGain,
         double attitudeIntegral,
         double holdAuthority,
         double detent,
         double headingGain,
         double headingCapture,
         double headingSpeed,
         double hoverSpeed,
         double hoverVelocityGain,
         double hoverIntegral,
         double hoverTilt,
         double heightGain,
         double heightIntegral,
         double collectiveAuthority,
         double collectiveStill
      ) {
         for (double v : new double[]{
            rollDamping,
            pitchDamping,
            yawDamping,
            washout,
            yawWashout,
            scasAuthority,
            scasYawAuthority,
            attitudeGain,
            attitudeIntegral,
            holdAuthority,
            detent,
            headingGain,
            headingCapture,
            headingSpeed,
            hoverSpeed,
            hoverVelocityGain,
            hoverIntegral,
            hoverTilt,
            heightGain,
            heightIntegral,
            collectiveAuthority,
            collectiveStill
         }) {
            if (!Double.isFinite(v) || v < 0.0) {
               throw new IllegalArgumentException("AFCS gains");
            }
         }

         if (!(washout <= 0.0)
            && !(yawWashout <= 0.0)
            && !(scasAuthority > 1.0)
            && !(scasYawAuthority > 1.0)
            && !(holdAuthority > 1.0)
            && !(collectiveAuthority > 1.0)) {
            this.rollDamping = rollDamping;
            this.pitchDamping = pitchDamping;
            this.yawDamping = yawDamping;
            this.washout = washout;
            this.yawWashout = yawWashout;
            this.scasAuthority = scasAuthority;
            this.scasYawAuthority = scasYawAuthority;
            this.attitudeGain = attitudeGain;
            this.attitudeIntegral = attitudeIntegral;
            this.holdAuthority = holdAuthority;
            this.detent = detent;
            this.headingGain = headingGain;
            this.headingCapture = headingCapture;
            this.headingSpeed = headingSpeed;
            this.hoverSpeed = hoverSpeed;
            this.hoverVelocityGain = hoverVelocityGain;
            this.hoverIntegral = hoverIntegral;
            this.hoverTilt = hoverTilt;
            this.heightGain = heightGain;
            this.heightIntegral = heightIntegral;
            this.collectiveAuthority = collectiveAuthority;
            this.collectiveStill = collectiveStill;
         } else {
            throw new IllegalArgumentException("AFCS gains");
         }
      }
   }

   public static final class Sensors {
      public double p;
      public double q;
      public double r;
      public double pitch;
      public double roll;
      public double heading;
      public double velForward;
      public double velRight;
      public double velUp;
      public double airspeed;
      public boolean onGround;

      public HelicopterAfcs.Sensors set(
         double p,
         double q,
         double r,
         double pitch,
         double roll,
         double heading,
         double velForward,
         double velRight,
         double velUp,
         double airspeed,
         boolean onGround
      ) {
         this.p = p;
         this.q = q;
         this.r = r;
         this.pitch = pitch;
         this.roll = roll;
         this.heading = heading;
         this.velForward = velForward;
         this.velRight = velRight;
         this.velUp = velUp;
         this.airspeed = airspeed;
         this.onGround = onGround;
         return this;
      }
   }
}
