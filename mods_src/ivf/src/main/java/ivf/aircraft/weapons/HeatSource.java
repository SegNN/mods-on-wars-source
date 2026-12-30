package ivf.aircraft.weapons;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public record HeatSource(Vec3 position, Vec3 axis, double intensity, double sharpness, double floor) {
   public HeatSource(Vec3 position, Vec3 axis, double intensity, double sharpness, double floor) {
      if (position != null && intensity >= 0.0 && sharpness >= 0.0 && floor >= 0.0 && floor <= 1.0) {
         this.position = position;
         this.axis = axis;
         this.intensity = intensity;
         this.sharpness = sharpness;
         this.floor = floor;
      } else {
         throw new IllegalArgumentException("Heat source");
      }
   }

   public static HeatSource glow(Vec3 position, double intensity) {
      return new HeatSource(position, null, intensity, 0.0, 1.0);
   }

   public double lobe(Vec3 toViewer) {
      if (this.axis == null) {
         return 1.0;
      } else {
         double c = Math.max(-1.0, Math.min(1.0, this.axis.dot(toViewer)));
         return this.floor + (1.0 - this.floor) * Math.pow((1.0 + c) / 2.0, this.sharpness);
      }
   }

   public double brightness(Vec3 viewer) {
      Vec3 d = viewer.subtract(this.position);
      double r = d.length();
      return r < 1.0E-9 ? this.intensity : this.intensity * this.lobe(d.multiply(1.0 / r));
   }

   public double signal(Vec3 viewer) {
      double r = Math.max(1.0, viewer.subtract(this.position).length());
      return this.brightness(viewer) / (r * r);
   }

   public HeatSource moved(Vec3 origin, Quat rotation) {
      return new HeatSource(
         origin.add(rotation.rotate(this.position)), this.axis == null ? null : rotation.rotate(this.axis), this.intensity, this.sharpness, this.floor
      );
   }

   public static double signal(Iterable<HeatSource> sources, Vec3 viewer) {
      double s = 0.0;

      for (HeatSource h : sources) {
         s += h.signal(viewer);
      }

      return s;
   }

   public static double brightness(Iterable<HeatSource> sources, Vec3 viewer) {
      double s = 0.0;

      for (HeatSource h : sources) {
         s += h.brightness(viewer);
      }

      return s;
   }
}
