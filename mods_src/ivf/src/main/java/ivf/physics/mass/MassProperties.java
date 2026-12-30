package ivf.physics.mass;

import ivf.physics.math.Mat3;
import ivf.physics.math.Vec3;
import java.util.HashSet;
import java.util.List;

public final class MassProperties {
   private final double mass;
   private final Vec3 center;
   private final Mat3 inertia;
   private final List<MassElement> elements;

   private MassProperties(double mass, Vec3 center, Mat3 inertia, List<MassElement> elements) {
      if (Double.isFinite(mass) && !(mass <= 0.0)) {
         inertia.requireInertia();
         this.mass = mass;
         this.center = center;
         this.inertia = inertia;
         this.elements = elements;
      } else {
         throw new IllegalArgumentException("Mass overflow");
      }
   }

   public double mass() {
      return this.mass;
   }

   public Vec3 center() {
      return this.center;
   }

   public Mat3 inertia() {
      return this.inertia;
   }

   public List<MassElement> elements() {
      return this.elements;
   }

   public static MassProperties from(List<MassElement> source) {
      List<MassElement> elements = List.copyOf(source);
      if (elements.isEmpty()) {
         throw new IllegalArgumentException("Empty material inventory");
      } else {
         HashSet<String> ids = new HashSet<>();
         double mass = 0.0;
         Vec3 weighted = Vec3.ZERO;

         for (MassElement e : elements) {
            if (!ids.add(e.id())) {
               throw new IllegalArgumentException("Duplicate material ID: " + e.id());
            }

            mass += e.mass();
            weighted = weighted.add(e.center().multiply(e.mass()));
         }

         Vec3 center = weighted.multiply(1.0 / mass);
         Mat3 inertia = Mat3.ZERO;

         for (MassElement e : elements) {
            Vec3 d = e.center().subtract(center);
            Mat3 transfer = Mat3.diagonal(d.dot(d), d.dot(d), d.dot(d)).add(Mat3.outer(d, d).multiply(-1.0)).multiply(e.mass());
            inertia = inertia.add(e.inertia().rotated(e.orientation())).add(transfer);
         }

         return new MassProperties(mass, center, inertia, elements);
      }
   }
}
