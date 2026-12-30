package ivf.forge.client.audio;

import ivf.forge.client.ProjectileClient;
import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

final class MortarWhistle {
   static final double SEARCH = 450.0;
   static final int LOOKS = 6;
   private final Vec3 impact;
   private long locked = -1L;
   private boolean gone;
   private int looks;
   private Map<Long, Double> before;
   private Vec3 found;

   MortarWhistle(Vec3 impact) {
      this.impact = impact;
   }

   Vec3 position() {
      if (this.gone) {
         return this.impact;
      } else {
         this.found = null;
         if (this.locked >= 0L) {
            ProjectileClient.flights((id, vehicle, shooter, weapon, profile, point, time) -> {
               if (id == this.locked) {
                  this.found = point;
               }
            });
            if (this.found == null) {
               this.gone = true;
               return this.impact;
            } else {
               return this.found;
            }
         } else if (++this.looks > 6) {
            this.gone = true;
            return this.impact;
         } else {
            HashMap<Long, Double> now = new HashMap<>();
            HashMap<Long, Vec3> points = new HashMap<>();
            ProjectileClient.flights((id, vehicle, shooter, weapon, profile, point, time) -> {
               if ("mortar".equals(profile)) {
                  double d = point.subtract(this.impact).length();
                  if (d < 450.0) {
                     now.put(id, d);
                     points.put(id, point);
                  }
               }
            });
            long best = -1L;
            if (now.size() == 1) {
               best = now.keySet().iterator().next();
            } else if (this.before != null) {
               double closing = 0.5;

               for (Entry<Long, Double> e : now.entrySet()) {
                  Double was = this.before.get(e.getKey());
                  if (was != null && was - e.getValue() > closing) {
                     closing = was - e.getValue();
                     best = e.getKey();
                  }
               }
            }

            this.before = now;
            if (best < 0L) {
               return this.impact;
            } else {
               this.locked = best;
               this.before = null;
               return points.get(best);
            }
         }
      }
   }
}
