package ivf.aircraft.helictl;

public final class HelicopterControlState {
   private final int engineCount;
   private final HelicopterAfcs afcs;
   private long sequence = -1L;
   private float collective;
   private float cyclicPitch;
   private float cyclicRoll;
   private float pedals;
   private float trimPitch;
   private float trimRoll;
   private float trimPedals;
   private final float[] levers;
   private int engines;
   private int aids = 1;
   private boolean rotorBrake;
   private boolean trimRelease;
   private boolean updated;
   private double effCollective;
   private double effPitch;
   private double effRoll;
   private double effPedals;

   public HelicopterControlState(int engineCount) {
      this(engineCount, HelicopterAfcs.DEFAULT);
   }

   public HelicopterControlState(int engineCount, HelicopterAfcs.Gains gains) {
      this.engineCount = Math.max(1, Math.min(4, engineCount));
      this.levers = new float[this.engineCount];
      this.afcs = new HelicopterAfcs(gains);
   }

   public boolean accept(long sequence, HelicopterControls c) {
      if (sequence <= this.sequence) {
         return false;
      } else {
         this.sequence = sequence;
         HelicopterControls k = c.clamped();
         this.collective = k.collective();
         this.cyclicPitch = k.cyclicPitch();
         this.cyclicRoll = k.cyclicRoll();
         this.pedals = k.pedals();
         this.trimPitch = k.trimPitch();
         this.trimRoll = k.trimRoll();
         this.trimPedals = k.trimPedals();

         for (int i = 0; i < this.engineCount; i++) {
            this.levers[i] = i < k.engineCount() ? k.lever(i) : this.levers[i];
         }

         this.engines = k.engines() & (1 << this.engineCount) - 1;
         this.aids = k.aids();
         this.rotorBrake = k.rotorBrake();
         this.trimRelease = k.trimRelease();
         return true;
      }
   }

   public void newPilot(long sequence) {
      this.sequence = sequence;
      this.afcs.reset();
   }

   public void handsOff() {
      this.cyclicPitch = this.trimPitch;
      this.cyclicRoll = this.trimRoll;
      this.pedals = this.trimPedals;
      this.trimRelease = false;
   }

   public void assistedHandsOff() {
      this.collective = 0.5F;
      this.cyclicPitch = this.cyclicRoll = this.pedals = this.trimPitch = this.trimRoll = this.trimPedals = 0.0F;
      this.trimRelease = false;
   }

   public void update(double dt, HelicopterAfcs.Sensors sensors) {
      this.afcs
         .step(
            dt,
            sensors,
            this.aids,
            this.collective,
            this.cyclicPitch,
            this.cyclicRoll,
            this.pedals,
            this.trimPitch,
            this.trimRoll,
            this.trimPedals,
            this.trimRelease
         );
      this.updated = true;
      this.effCollective = clamp(this.collective + this.afcs.collectiveDelta(), 0.0, 1.0);
      this.effPitch = clamp(this.cyclicPitch + this.afcs.pitchDelta(), -1.0, 1.0);
      this.effRoll = clamp(this.cyclicRoll + this.afcs.rollDelta(), -1.0, 1.0);
      this.effPedals = clamp(this.pedals + this.afcs.pedalDelta(), -1.0, 1.0);
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public double collective() {
      return this.updated ? this.effCollective : this.collective;
   }

   public double cyclicPitch() {
      return this.updated ? this.effPitch : this.cyclicPitch;
   }

   public double cyclicRoll() {
      return this.updated ? this.effRoll : this.cyclicRoll;
   }

   public double pedals() {
      return this.updated ? this.effPedals : this.pedals;
   }

   public double commandCollective() {
      return this.collective;
   }

   public double commandPitch() {
      return this.cyclicPitch;
   }

   public double commandRoll() {
      return this.cyclicRoll;
   }

   public double commandYaw() {
      return this.pedals;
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

   public long sequence() {
      return this.sequence;
   }

   public HelicopterAfcs afcs() {
      return this.afcs;
   }

   public HelicopterControls pilot() {
      return new HelicopterControls(
         this.collective,
         this.cyclicPitch,
         this.cyclicRoll,
         this.pedals,
         this.trimPitch,
         this.trimRoll,
         this.trimPedals,
         this.levers,
         this.engines,
         this.aids,
         this.rotorBrake,
         this.trimRelease
      );
   }

   public void set(HelicopterControls c) {
      long s = this.sequence;
      this.sequence = -1L;
      this.accept(0L, c);
      this.sequence = s;
   }
}
