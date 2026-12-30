package ivf.aircraft.preflight;

import ivf.aircraft.Su25Points;
import ivf.aircraft.f16.F16Points;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class GroundCovers {
   static final Vec3 PIN_SU25 = new Vec3(0.0, 0.14, 0.55);
   static final Vec3 PIN_F16 = new Vec3(0.0, 0.17, 0.85);
   private static final Vec3 PIN_BOX = new Vec3(0.14, 0.2, 0.14);
   public static final List<CoverSpot> SU25 = su25();
   public static final List<CoverSpot> F16 = f16();
   private final List<CoverSpot> spots;
   private long installed;

   private static List<CoverSpot> su25() {
      ArrayList<CoverSpot> out = new ArrayList<>();
      out.add(new CoverSpot("intake/0", CoverSpot.Kind.INTAKE, 0, new Vec3(1.145, 1.08, 2.3), new Vec3(0.42, 0.5, 0.16)));
      out.add(new CoverSpot("intake/1", CoverSpot.Kind.INTAKE, 1, new Vec3(-1.148, 1.08, 2.3), new Vec3(0.42, 0.5, 0.16)));
      out.add(new CoverSpot("pitot/0", CoverSpot.Kind.PITOT, 0, new Vec3(0.335, 0.708, 9.17), new Vec3(0.1, 0.1, 0.2)));
      out.add(new CoverSpot("pitot/1", CoverSpot.Kind.PITOT, 1, new Vec3(-0.337, 0.704, 9.25), new Vec3(0.1, 0.1, 0.2)));
      out.add(new CoverSpot("seat", CoverSpot.Kind.SEAT_PIN, 0, new Vec3(-0.45, 2.02, 3.3), new Vec3(0.2, 0.2, 0.2)));

      for (int i = 0; i < Su25Points.PYLONS.size(); i++) {
         out.add(new CoverSpot("pylon/" + i, CoverSpot.Kind.PYLON_PIN, i, Su25Points.PYLONS.get(i).add(PIN_SU25), PIN_BOX));
      }

      return List.copyOf(out);
   }

   private static List<CoverSpot> f16() {
      ArrayList<CoverSpot> out = new ArrayList<>();
      out.add(new CoverSpot("intake/0", CoverSpot.Kind.INTAKE, 0, new Vec3(0.0, 1.66, 5.78), new Vec3(0.95, 0.36, 0.16)));
      out.add(new CoverSpot("pitot/0", CoverSpot.Kind.PITOT, 0, new Vec3(0.0, 2.16, 11.0), new Vec3(0.1, 0.1, 0.22)));
      out.add(new CoverSpot("seat", CoverSpot.Kind.SEAT_PIN, 0, new Vec3(-0.66, 2.72, 6.2), new Vec3(0.2, 0.2, 0.2)));

      for (int i = 0; i < F16Points.PYLONS.size(); i++) {
         out.add(new CoverSpot("pylon/" + i, CoverSpot.Kind.PYLON_PIN, i, F16Points.PYLONS.get(i).add(PIN_F16), PIN_BOX));
      }

      return List.copyOf(out);
   }

   public GroundCovers(List<CoverSpot> spots) {
      if (spots.size() > 63) {
         throw new IllegalArgumentException("too many covers");
      } else {
         this.spots = List.copyOf(spots);
      }
   }

   public List<CoverSpot> spots() {
      return this.spots;
   }

   public long mask() {
      return this.installed;
   }

   public void mask(long mask) {
      this.installed = mask & (1L << this.spots.size()) - 1L;
   }

   public boolean installed(int spot) {
      return spot >= 0 && spot < this.spots.size() && (this.installed >> spot & 1L) != 0L;
   }

   public void install(int spot) {
      if (spot >= 0 && spot < this.spots.size()) {
         this.installed |= 1L << spot;
      }
   }

   public void remove(int spot) {
      if (spot >= 0) {
         this.installed &= ~(1L << spot);
      }
   }

   public int count() {
      return Long.bitCount(this.installed);
   }

   public boolean clear() {
      return this.installed == 0L;
   }

   public int find(CoverSpot.Kind kind, int index) {
      for (int i = 0; i < this.spots.size(); i++) {
         CoverSpot s = this.spots.get(i);
         if (s.kind() == kind && s.index() == index) {
            return i;
         }
      }

      return -1;
   }

   public boolean has(CoverSpot.Kind kind, int index) {
      return this.installed(this.find(kind, index));
   }

   public boolean any(CoverSpot.Kind kind) {
      for (int i = 0; i < this.spots.size(); i++) {
         if (this.spots.get(i).kind() == kind && this.installed(i)) {
            return true;
         }
      }

      return false;
   }

   public boolean intakePlugged(int engine) {
      return this.has(CoverSpot.Kind.INTAKE, engine);
   }

   public boolean pitotCovered() {
      return this.any(CoverSpot.Kind.PITOT);
   }

   public boolean seatPinned() {
      return this.has(CoverSpot.Kind.SEAT_PIN, 0);
   }

   public boolean pylonPinned(int station) {
      return this.has(CoverSpot.Kind.PYLON_PIN, station);
   }

   public void parked(boolean[] loaded) {
      this.installed = 0L;

      for (int i = 0; i < this.spots.size(); i++) {
         CoverSpot s = this.spots.get(i);
         if (s.kind() != CoverSpot.Kind.PYLON_PIN || s.index() < loaded.length && loaded[s.index()]) {
            this.install(i);
         }
      }
   }

   public GroundCovers.Hit cast(Vec3 from, Vec3 direction, boolean present) {
      GroundCovers.Hit best = null;

      for (int i = 0; i < this.spots.size(); i++) {
         if (!present || this.installed(i)) {
            double t = this.spots.get(i).cast(from, direction);
            if (!Double.isNaN(t) && (best == null || t < best.t())) {
               best = new GroundCovers.Hit(i, t);
            }
         }
      }

      return best;
   }

   public record Hit(int spot, double t) {
   }
}
