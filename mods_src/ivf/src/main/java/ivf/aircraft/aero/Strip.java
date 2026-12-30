package ivf.aircraft.aero;

import ivf.aircraft.airframe.Su25Part;
import ivf.physics.math.Vec3;

public record Strip(
   Su25Part part,
   Vec3 a,
   Vec3 b,
   Vec3 span,
   Vec3 normal,
   Vec3 chordAxis,
   double chord,
   double width,
   double incidence,
   double thickness,
   double cosSweep,
   int control,
   double controlChord,
   boolean slat,
   double spanStation
) {
   public Vec3 middle() {
      return this.a.add(this.b).multiply(0.5);
   }

   public double area() {
      return this.chord * this.width;
   }
}
