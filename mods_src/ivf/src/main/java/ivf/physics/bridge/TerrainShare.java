package ivf.physics.bridge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.DoubleSupplier;

public final class TerrainShare<K> {
   public static final int DRIVEN = 0;
   public static final int MOVING = 1;
   public static final int PARKED = 2;
   public static final int REVIEW_TICKS = 20;
   public static final int RETURN_TICKS = 40;
   public static final double RETURN_SHARE = 0.9;
   private final GroupedBlockColliderCache cache;
   private final int perBox;
   private final Map<K, Long> waiting = new HashMap<>();
   private final Set<K> blind = new HashSet<>();
   private long nextReview;
   private long reviews;

   public TerrainShare(GroupedBlockColliderCache cache, int maximumCellsPerBox) {
      this.cache = Objects.requireNonNull(cache);
      this.perBox = maximumCellsPerBox;
   }

   public long reviews() {
      return this.reviews;
   }

   public boolean[] prepare(long tick, List<TerrainShare.Request<K>> requests, BlockColliderCache.Source source) {
      int n = requests.size();
      boolean[] served = new boolean[n];
      boolean urgent = false;
      boolean alone = false;

      for (int i = 0; i < n; i++) {
         TerrainShare.Request<K> r = requests.get(i);
         if (!this.cache.fits(r.box(), 1, this.perBox)) {
            alone = true;
         } else {
            served[i] = true;
            if (!this.waiting.isEmpty() && this.waiting.containsKey(r.key())) {
               served[i] = false;
               urgent |= r.rank() == 0;
            }
         }
      }

      boolean pressed = !this.waiting.isEmpty() || !this.blind.isEmpty();
      if (!pressed || tick < this.nextReview && !urgent && tick >= this.nextReview - 20L) {
         try {
            this.cache.synchronizeBounds(this.boxes(requests, served), 1, this.perBox, source);
            return served;
         } catch (BlockColliderCache.UnavailableRegionException var22) {
            throw var22;
         } catch (IllegalArgumentException var23) {
         }
      }

      this.reviews++;
      this.nextReview = tick + 20L;
      if (this.waiting.size() > 0) {
         HashSet<K> asking = new HashSet<>();

         for (TerrainShare.Request<K> r : requests) {
            asking.add(r.key());
         }

         this.waiting.keySet().retainAll(asking);
      }

      ArrayList<Integer> order = new ArrayList<>(n);
      double[] distance = new double[n];

      for (int ix = 0; ix < n; ix++) {
         if (!alone || this.cache.fits(requests.get(ix).box(), 1, this.perBox)) {
            order.add(ix);
            distance[ix] = requests.get(ix).distance().getAsDouble();
         }
      }

      order.sort(
         Comparator.<Integer>comparingInt(ixx -> requests.get(ixx).rank())
            .thenComparing(ixx -> this.waiting.containsKey(requests.get(ixx).key()))
            .thenComparingDouble(ixx -> distance[ixx])
      );
      double share = 1.0;

      while (true) {
         Arrays.fill(served, false);
         this.blind.clear();
         GroupedBlockColliderCache.Admission admission = this.cache.admission();
         if (share > 0.3) {
            for (int ixx : order) {
               TerrainShare.Request<K> r = requests.get(ixx);
               Long since = this.waiting.get(r.key());
               boolean back = since != null && r.rank() != 0;
               if (!back || tick - since >= 40L || tick < since) {
                  served[ixx] = admission.admit(r.box(), 1, back ? share * 0.9 : share);
               }
            }

            for (int ixxx : order) {
               TerrainShare.Request<K> r = requests.get(ixxx);
               if (served[ixxx] && r.ahead() != null && this.cache.fits(r.ahead(), 1, this.perBox) && !admission.admit(r.ahead(), 1, share * 0.9)) {
                  this.blind.add(r.key());
               }
            }
         }

         try {
            this.cache.synchronizeBounds(this.boxes(requests, served), 1, this.perBox, source);
            break;
         } catch (BlockColliderCache.UnavailableRegionException var20) {
            throw var20;
         } catch (IllegalArgumentException var21) {
            if (share <= 0.3) {
               throw var21;
            }

            share *= 0.85;
         }
      }

      for (int ixxxx : order) {
         K key = requests.get(ixxxx).key();
         if (served[ixxxx]) {
            this.waiting.remove(key);
         } else {
            this.waiting.putIfAbsent(key, tick);
         }
      }

      return served;
   }

   private List<CollisionBox> boxes(List<TerrainShare.Request<K>> requests, boolean[] served) {
      ArrayList<CollisionBox> boxes = new ArrayList<>(requests.size() + 8);

      for (int i = 0; i < served.length; i++) {
         if (served[i]) {
            boxes.add(requests.get(i).box());
         }
      }

      for (int ix = 0; ix < served.length; ix++) {
         TerrainShare.Request<K> r = requests.get(ix);
         if (served[ix] && r.ahead() != null && (this.blind.isEmpty() || !this.blind.contains(r.key())) && this.cache.fits(r.ahead(), 1, this.perBox)) {
            boxes.add(r.ahead());
         }
      }

      return boxes;
   }

   public record Request<K>(K key, CollisionBox box, CollisionBox ahead, int rank, DoubleSupplier distance) {
   }
}
