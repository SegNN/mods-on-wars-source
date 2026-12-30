package ivf.humvee.light;

public record BeamSpec(double tanH, double tanV, double pitchDown, double range, double falloff, double intensity) {
   public static final BeamSpec LOW = new BeamSpec(Math.tan(Math.toRadians(32.0)), Math.tan(Math.toRadians(16.0)), Math.toRadians(4.5), 48.0, 9.0, 1.0);
   public static final BeamSpec HIGH = new BeamSpec(Math.tan(Math.toRadians(22.0)), Math.tan(Math.toRadians(12.0)), Math.toRadians(1.5), 95.0, 16.0, 1.55);

   public BeamSpec(double tanH, double tanV, double pitchDown, double range, double falloff, double intensity) {
      if (tanH > 0.0 && tanV > 0.0 && range > 1.0 && falloff > 0.0 && intensity > 0.0 && Double.isFinite(pitchDown)) {
         this.tanH = tanH;
         this.tanV = tanV;
         this.pitchDown = pitchDown;
         this.range = range;
         this.falloff = falloff;
         this.intensity = intensity;
      } else {
         throw new IllegalArgumentException("Beam");
      }
   }

   public double tanMax() {
      return Math.max(this.tanH, this.tanV);
   }
}
