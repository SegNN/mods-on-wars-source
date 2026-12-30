package ivf.humvee.acoustics;

public final class Space {
   public static final Space.Params OPEN = of(Space.Probe.OPEN);

   private Space() {
   }

   public static Space.Params of(Space.Probe p) {
      double e = Propagation.clamp(p.enclosure(), 0.0, 1.0);
      double sky = Propagation.clamp(p.sky(), 0.0, 1.0);
      double soft = Propagation.clamp(p.soft(), 0.0, 1.0);
      double l = Propagation.clamp(p.meanDistance(), 2.0, 64.0);
      double closed = (1.0 - sky) * Propagation.smooth(e, 0.3, 0.9);
      double walls = Propagation.smooth(e, 0.1, 0.7);
      double damp = 1.0 - 0.45 * soft;
      if (p.underwater()) {
         return new Space.Params(1.0, 1.0, 0.5, 0.15, 1.2, 0.3, 0.6, 0.004, 1.5, 0.01, 0.1, 0.0, 1.0);
      } else {
         double decay = (1.7 + (Propagation.clamp(0.3 + 0.07 * l, 0.4, 4.5) - 1.7) * closed) * damp;
         double reflections = Propagation.clamp((0.04 + 1.3 * walls * (1.0 - 0.5 * soft)) * (0.6 + 0.4 * closed + 0.4 * sky * walls), 0.0, 3.16);
         double near = Propagation.smooth(e, 0.05, 0.35);
         double reflectionsDelay = Propagation.clamp((closed > 0.5 ? 1.2 : 2.0) * l / 343.0 * near + 0.007 * (1.0 - near), 0.003, 0.3);
         double late = Propagation.clamp(2.0 + 2.5 * closed + 0.5 * walls, 0.0, 10.0);
         double lateDelay = Propagation.clamp(0.8 * l / 343.0 * near + 0.015 * (1.0 - near), 0.01, 0.1);
         double gainHf = 0.45 + 0.45 * (1.0 - soft);
         double decayHf = Propagation.clamp((0.35 + 0.4 * closed) * (1.0 - 0.4 * soft), 0.1, 2.0);
         double dense = Math.max(closed, soft);
         double echoTime = Propagation.clamp(2.0 * l / 343.0, 0.075, 0.25);
         double echoDepth = Propagation.clamp(0.4 * walls * sky * (1.0 - soft), 0.0, 1.0);
         double wet = Propagation.clamp(0.5 + 0.45 * closed + 0.15 * walls, 0.0, 1.0);
         double found = Propagation.smooth(e, 0.05, 0.6);
         return new Space.Params(
            0.35 + 0.65 * dense,
            1.0 - 0.3 * walls * (1.0 - dense),
            0.63 * found,
            gainHf,
            decay,
            decayHf,
            reflections,
            reflectionsDelay,
            late,
            lateDelay,
            echoTime,
            echoDepth,
            wet
         );
      }
   }

   public record Params(
      double density,
      double diffusion,
      double gain,
      double gainHf,
      double decayTime,
      double decayHfRatio,
      double reflectionsGain,
      double reflectionsDelay,
      double lateGain,
      double lateDelay,
      double echoTime,
      double echoDepth,
      double wet
   ) {
      public Space.Params lerp(Space.Params o, double t) {
         t = Propagation.clamp(t, 0.0, 1.0);
         return new Space.Params(
            l(this.density, o.density, t),
            l(this.diffusion, o.diffusion, t),
            l(this.gain, o.gain, t),
            l(this.gainHf, o.gainHf, t),
            l(this.decayTime, o.decayTime, t),
            l(this.decayHfRatio, o.decayHfRatio, t),
            l(this.reflectionsGain, o.reflectionsGain, t),
            l(this.reflectionsDelay, o.reflectionsDelay, t),
            l(this.lateGain, o.lateGain, t),
            l(this.lateDelay, o.lateDelay, t),
            l(this.echoTime, o.echoTime, t),
            l(this.echoDepth, o.echoDepth, t),
            l(this.wet, o.wet, t)
         );
      }

      private static double l(double a, double b, double t) {
         return a + (b - a) * t;
      }

      public boolean differs(Space.Params o) {
         return Math.abs(this.decayTime - o.decayTime) > 0.02
            || Math.abs(this.reflectionsGain - o.reflectionsGain) > 0.01
            || Math.abs(this.lateGain - o.lateGain) > 0.01
            || Math.abs(this.wet - o.wet) > 0.005
            || Math.abs(this.reflectionsDelay - o.reflectionsDelay) > 0.002
            || Math.abs(this.echoDepth - o.echoDepth) > 0.01
            || Math.abs(this.gainHf - o.gainHf) > 0.01
            || Math.abs(this.density - o.density) > 0.02;
      }
   }

   public record Probe(double enclosure, double meanDistance, double sky, double soft, boolean underwater) {
      public static final Space.Probe OPEN = new Space.Probe(0.0, 64.0, 1.0, 0.0, false);
   }
}
