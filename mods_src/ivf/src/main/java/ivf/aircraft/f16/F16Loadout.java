package ivf.aircraft.f16;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class F16Loadout {
   public static final int STATIONS = 9;
   private final Loadout.Slot[] slots = new Loadout.Slot[9];
   public static final double ASYMMETRY_WARNING = 3000.0;
   public static final double ASYMMETRY_SEVERE = 6000.0;

   public F16Loadout() {
      Arrays.fill(this.slots, Loadout.Slot.EMPTY);
   }

   public static F16Loadout standard() {
      F16Loadout l = new F16Loadout();

      for (int s : new int[]{1, 2, 8, 9}) {
         l.set(s - 1, Loadout.Slot.full(F16Stores.AIM9M));
      }

      for (int s : new int[]{3, 4, 6, 7}) {
         l.set(s - 1, Loadout.Slot.full(F16Stores.AIM120C));
      }

      return l;
   }

   public F16Loadout copy() {
      F16Loadout l = new F16Loadout();
      System.arraycopy(this.slots, 0, l.slots, 0, 9);
      return l;
   }

   private static int check(int index) {
      if (index >= 0 && index < 9) {
         return index;
      } else {
         throw new IllegalArgumentException("Station index " + index);
      }
   }

   public static boolean accepts(int index, StoreType type) {
      return F16Stores.accepts(check(index) + 1, type);
   }

   public Loadout.Slot slot(int index) {
      return this.slots[check(index)];
   }

   public List<Loadout.Slot> slots() {
      return List.of(this.slots);
   }

   public void set(int index, Loadout.Slot slot) {
      Objects.requireNonNull(slot);
      if (!slot.empty() && !accepts(index, slot.type())) {
         throw new IllegalArgumentException(slot.type().id() + " is not cleared for station " + (index + 1));
      } else {
         this.slots[check(index)] = slot;
      }
   }

   public Loadout.Slot clear(int index) {
      Loadout.Slot old = this.slots[check(index)];
      this.slots[index] = Loadout.Slot.EMPTY;
      return old;
   }

   public F16Loadout.Refusal canLoad(int index, StoreType type, double otherMass) {
      if (!accepts(index, type)) {
         return F16Loadout.Refusal.NOT_CLEARED;
      } else if (!this.slots[index].empty()) {
         return F16Loadout.Refusal.OCCUPIED;
      } else {
         return otherMass + this.storesMass() + fullMass(index, type) > 19187.0 ? F16Loadout.Refusal.OVER_MAX_TAKEOFF : null;
      }
   }

   public static double fullMass(int index, StoreType type) {
      return type.loadedMass() + type.fuelLitres() * 0.78 + F16Stores.launcherMass(index + 1, type);
   }

   public double stationMass(int index) {
      Loadout.Slot s = this.slot(index);
      return s.empty() ? 0.0 : s.mass() + F16Stores.launcherMass(index + 1, s.type());
   }

   public double storesMass() {
      double m = 0.0;

      for (int i = 0; i < 9; i++) {
         m += this.stationMass(i);
      }

      return m;
   }

   public Vec3 center(int index) {
      Loadout.Slot s = this.slot(index);
      if (s.empty()) {
         throw new IllegalStateException("Station " + (index + 1) + " is empty");
      } else {
         Vec3 p = F16Points.PYLONS.get(index);
         double rail = F16Stores.launcherMass(index + 1, s.type());
         double store = s.mass();
         Vec3 c = p.add(s.type().center(s.rounds(), s.fuel()));
         return !(rail <= 0.0) && !(store + rail <= 0.0)
            ? c.multiply(store / (store + rail)).add(p.add(new Vec3(0.0, -0.08, 0.0)).multiply(rail / (store + rail)))
            : c;
      }
   }

   public double rollingMoment() {
      double m = 0.0;

      for (int i = 0; i < 9; i++) {
         if (!this.slots[i].empty()) {
            m += this.stationMass(i) * this.center(i).x();
         }
      }

      return m;
   }

   public Vec3 firstMoment() {
      Vec3 m = Vec3.ZERO;

      for (int i = 0; i < 9; i++) {
         if (!this.slots[i].empty()) {
            m = m.add(this.center(i).multiply(this.stationMass(i)));
         }
      }

      return m;
   }

   public int count(StoreType type) {
      int n = 0;

      for (Loadout.Slot s : this.slots) {
         if (!s.empty() && s.type() == type) {
            n += type.kind() == StoreType.Kind.DROP_TANK ? 1 : s.rounds();
         }
      }

      return n;
   }

   public boolean ready(int index, StoreType type) {
      Loadout.Slot s = this.slot(index);
      return !s.empty() && s.type() == type && (s.rounds() > 0 || type.kind() == StoreType.Kind.DROP_TANK);
   }

   public List<StoreType> selectable() {
      ArrayList<StoreType> out = new ArrayList<>();

      for (StoreType t : F16Stores.ALL) {
         for (int i = 0; i < 9; i++) {
            if (this.ready(i, t)) {
               out.add(t);
               break;
            }
         }
      }

      return out;
   }

   public List<Integer> stations(StoreType type, ReleaseMode mode) {
      ArrayList<Integer> out = new ArrayList<>();
      if (type == null) {
         return out;
      } else {
         for (int i = 0; i < 9; i++) {
            if (this.ready(i, type)) {
               out.add(i);
            }
         }

         if (!out.isEmpty() && mode != ReleaseMode.SALVO) {
            double left = 0.0;
            double right = 0.0;

            for (int ix : out) {
               double n = Math.max(1, this.slots[ix].rounds());
               if (ix < 4) {
                  left += n;
               } else if (ix > 4) {
                  right += n;
               }
            }

            boolean fromLeft = left >= right;
            int best = -1;

            for (int k = 0; k <= 4 && best < 0; k++) {
               int ixx = fromLeft ? k : 8 - k;
               int j = 8 - ixx;
               if (out.contains(ixx)) {
                  best = ixx;
               } else if (out.contains(j)) {
                  best = j;
               }
            }

            ArrayList<Integer> picked = new ArrayList<>();
            picked.add(best);
            if (mode == ReleaseMode.PAIR) {
               int j = 8 - best;
               if (j != best && out.contains(j)) {
                  picked.add(j);
               }
            }

            return picked;
         } else {
            return out;
         }
      }
   }

   public F16Loadout.Report report(double baseMass, Vec3 baseCenter) {
      double stores = this.storesMass();
      double total = baseMass + stores;
      Vec3 c = baseCenter.multiply(baseMass).add(this.firstMoment()).multiply(1.0 / total);
      double roll = this.rollingMoment();
      double a = Math.abs(roll);
      Loadout.Severity severity = a > 6000.0 ? Loadout.Severity.SEVERE : (a > 3000.0 ? Loadout.Severity.WARNING : Loadout.Severity.NONE);
      double fuel = 0.0;

      for (Loadout.Slot s : this.slots) {
         if (!s.empty()) {
            fuel += s.fuel();
         }
      }

      return new F16Loadout.Report(total, 19187.0, c.z() - baseCenter.z(), c.x() - baseCenter.x(), roll, severity, fuel);
   }

   public static enum Refusal {
      NOT_CLEARED,
      OCCUPIED,
      OVER_MAX_TAKEOFF;
   }

   public record Report(
      double totalMass, double maxTakeoff, double forwardShift, double lateralShift, double rollingMoment, Loadout.Severity asymmetry, double externalFuel
   ) {
      public boolean overweight() {
         return this.totalMass > this.maxTakeoff;
      }
   }
}
