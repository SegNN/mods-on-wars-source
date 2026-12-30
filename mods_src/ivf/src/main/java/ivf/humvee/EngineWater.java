package ivf.humvee;

public final class EngineWater {
   static final double GULP = 0.25;
   static final double GULP_EXPONENT = 1.5;
   static final double SEEP = 1.5;
   static final double DRAIN = 0.4;
   static final double CARRY_FROM = 0.3;
   static final double CARRY = 0.0015;
   static final double BURN = 1.5;
   private final double displacement;
   private final double boxCapacity;
   private final double lockLitres;
   private double box;
   private double cylinder;
   private boolean locked;

   public EngineWater(double displacementLitres) {
      if (!(displacementLitres > 0.0)) {
         throw new IllegalArgumentException("Engine displacement");
      } else {
         this.displacement = displacementLitres;
         this.boxCapacity = Math.max(3.0, 2.5 * displacementLitres);
         this.lockLitres = 0.012 * displacementLitres;
      }
   }

   public static double displacement(HumveePowertrain.Profile p) {
      double peak = 0.0;

      for (double t : p.torqueNm()) {
         peak = Math.max(peak, t);
      }

      return Math.max(0.1, peak / 90.0);
   }

   public void step(double dt, double submerged, double rpm, boolean running) {
      if (dt > 0.0) {
         double f = Double.isFinite(submerged) ? Math.max(0.0, Math.min(1.0, submerged)) : 0.0;
         double air = running ? this.displacement * Math.max(0.0, rpm) / 120.0 * 0.85 : 0.0;
         double in = running ? Math.pow(f, 1.5) * air * 0.25 : f * 1.5;
         double out = f <= 0.0 ? 0.4 : 0.0;
         double next = this.box + (in - out) * dt;
         double overflow = Math.max(0.0, next - this.boxCapacity);
         this.box = Math.max(0.0, Math.min(this.boxCapacity, next));
         double fill = this.box / this.boxCapacity;
         double wet = Math.max(0.0, (fill - 0.3) / 0.7);
         double carried = (running ? air * 0.0015 * wet * wet * dt : 0.0) + (fill >= 0.999 ? overflow : 0.0);
         double burnt = running ? this.cylinder * (1.0 - Math.exp(-1.5 * Math.max(0.0, rpm) / 1000.0 * dt)) : 0.0;
         this.cylinder = Math.max(0.0, this.cylinder + carried - burnt);
         if (this.cylinder >= this.lockLitres && (running || fill >= 0.999)) {
            this.locked = true;
         }
      }
   }

   public double box() {
      return this.box;
   }

   public double boxCapacity() {
      return this.boxCapacity;
   }

   public double cylinder() {
      return this.cylinder;
   }

   public double lockLitres() {
      return this.lockLitres;
   }

   public double misfire() {
      return this.locked ? 1.0 : Math.min(1.0, this.cylinder / this.lockLitres);
   }

   public double power() {
      return this.locked ? 0.0 : Math.max(0.0, 1.0 - 1.2 * this.misfire());
   }

   public boolean locked() {
      return this.locked;
   }

   public void clear() {
      this.box = this.cylinder = 0.0;
      this.locked = false;
   }

   public void set(double boxLitres, double cylinderLitres, boolean locked) {
      this.box = Math.max(0.0, Math.min(this.boxCapacity, boxLitres));
      this.cylinder = Math.max(0.0, cylinderLitres);
      this.locked = locked;
   }
}
