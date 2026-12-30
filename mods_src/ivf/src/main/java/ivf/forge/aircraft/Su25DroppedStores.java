package ivf.forge.aircraft;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class Su25DroppedStores {
   private static final double KEEP = 1.0;
   private final Map<Integer, String> stores = new LinkedHashMap<>();
   private final Map<Integer, ArrayDeque<Su25DroppedStores.Sample>> samples = new HashMap<>();

   public void accept(List<Su25Network.Dropped> dropped, double time) {
      HashSet<Integer> alive = new HashSet<>();

      for (Su25Network.Dropped d : dropped) {
         alive.add(d.id());
         this.stores.put(d.id(), d.store());
         ArrayDeque<Su25DroppedStores.Sample> q = this.samples.computeIfAbsent(d.id(), k -> new ArrayDeque<>());
         if (q.isEmpty() || !(q.peekLast().time() >= time)) {
            q.addLast(new Su25DroppedStores.Sample(time, d.position(), d.rotation()));

            while (q.size() > 2 && q.peekFirst().time() < time - 1.0) {
               q.removeFirst();
            }
         }
      }

      this.stores.keySet().retainAll(alive);
      this.samples.keySet().retainAll(alive);
   }

   public boolean isEmpty() {
      return this.stores.isEmpty();
   }

   public List<Su25DroppedStores.Shown> sample(double time) {
      ArrayList<Su25DroppedStores.Shown> out = new ArrayList<>(this.stores.size());

      for (Entry<Integer, String> e : this.stores.entrySet()) {
         ArrayDeque<Su25DroppedStores.Sample> q = this.samples.get(e.getKey());
         if (q != null && !q.isEmpty() && !(time < q.peekFirst().time())) {
            Su25DroppedStores.Sample a = null;
            Su25DroppedStores.Sample b = null;

            for (Su25DroppedStores.Sample s : q) {
               if (!(s.time() <= time)) {
                  b = s;
                  break;
               }

               a = s;
            }

            if (b == null) {
               out.add(new Su25DroppedStores.Shown(e.getKey(), e.getValue(), a.position(), a.rotation()));
            } else {
               double t = (time - a.time()) / (b.time() - a.time());
               out.add(
                  new Su25DroppedStores.Shown(
                     e.getKey(), e.getValue(), a.position().add(b.position().subtract(a.position()).multiply(t)), nlerp(a.rotation(), b.rotation(), t)
                  )
               );
            }
         }
      }

      return out;
   }

   private static Quat nlerp(Quat a, Quat b, double t) {
      double dot = a.x() * b.x() + a.y() * b.y() + a.z() * b.z() + a.w() * b.w();
      double s = dot < 0.0 ? -1.0 : 1.0;
      double x = a.x() + (s * b.x() - a.x()) * t;
      double y = a.y() + (s * b.y() - a.y()) * t;
      double z = a.z() + (s * b.z() - a.z()) * t;
      double w = a.w() + (s * b.w() - a.w()) * t;
      double n = Math.sqrt(x * x + y * y + z * z + w * w);
      return new Quat(x / n, y / n, z / n, w / n);
   }

   private record Sample(double time, Vec3 position, Quat rotation) {
   }

   public record Shown(int id, String store, Vec3 position, Quat rotation) {
   }
}
