package ivf.aircraft.mi8;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Mi8Loadout {
   public static final int SLOTS = Mi8Points.PYLONS.size();
   private final Loadout.Slot[] slots = new Loadout.Slot[SLOTS];
   private Mi8Variant variant;

   public Mi8Loadout(Mi8Variant variant) {
      this.variant = Objects.requireNonNull(variant);
      Arrays.fill(this.slots, Loadout.Slot.EMPTY);
   }

   public Mi8Variant variant() {
      return this.variant;
   }

   public List<Loadout.Slot> variant(Mi8Variant variant) {
      this.variant = Objects.requireNonNull(variant);
      ArrayList<Loadout.Slot> off = new ArrayList<>();

      for (int i = variant.stations(); i < SLOTS; i++) {
         if (!this.slots[i].empty()) {
            off.add(this.slots[i]);
            this.slots[i] = Loadout.Slot.EMPTY;
         }
      }

      return off;
   }

   public int stations() {
      return this.variant.stations();
   }

   private static int check(int station) {
      if (station >= 0 && station < SLOTS) {
         return station;
      } else {
         throw new IllegalArgumentException("Station " + station);
      }
   }

   public boolean accepts(int station, StoreType store) {
      return check(station) < this.variant.stations() && store != null && Mi8Stores.ACCEPTED.contains(store);
   }

   public Loadout.Slot slot(int station) {
      return this.slots[check(station)];
   }

   public List<Loadout.Slot> slots() {
      return List.of(this.slots);
   }

   public Mi8Loadout.Refusal canLoad(int station, StoreType type, double otherMass) {
      if (!this.accepts(station, type)) {
         return Mi8Loadout.Refusal.NOT_CLEARED;
      } else if (!this.slots[station].empty()) {
         return Mi8Loadout.Refusal.OCCUPIED;
      } else {
         return otherMass + this.storesMass() + type.loadedMass() > 13000.0 ? Mi8Loadout.Refusal.OVER_MAX_GROSS : null;
      }
   }

   public void set(int station, Loadout.Slot slot) {
      Objects.requireNonNull(slot);
      if (!slot.empty() && !this.accepts(station, slot.type())) {
         throw new IllegalArgumentException(slot.type().id() + " is not cleared for station " + (station + 1));
      } else {
         this.slots[check(station)] = slot;
      }
   }

   public Loadout.Slot clear(int station) {
      Loadout.Slot old = this.slots[check(station)];
      this.slots[station] = Loadout.Slot.EMPTY;
      return old;
   }

   public double storesMass() {
      double m = 0.0;

      for (Loadout.Slot s : this.slots) {
         m += s.mass();
      }

      return m;
   }

   public Vec3 center(int station) {
      Loadout.Slot s = this.slot(station);
      if (s.empty()) {
         throw new IllegalStateException("Station " + (station + 1) + " is empty");
      } else {
         return Mi8Points.PYLONS.get(station).add(Mi8Stores.centre(s.type(), s.rounds(), s.fuel()));
      }
   }

   public Vec3 front(int station) {
      Loadout.Slot s = this.slot(station);
      if (s.empty()) {
         throw new IllegalStateException("Station " + (station + 1) + " is empty");
      } else {
         return Mi8Points.PYLONS.get(station).add(Mi8Stores.front(s.type()));
      }
   }

   public List<StoreType> selectable() {
      return Mi8Stores.ACCEPTED.stream().filter(t -> Arrays.stream(this.slots).anyMatch(s -> !s.empty() && s.type() == t && s.rounds() > 0)).toList();
   }

   public int count(StoreType type) {
      int n = 0;

      for (Loadout.Slot s : this.slots) {
         if (!s.empty() && s.type() == type) {
            n += s.rounds();
         }
      }

      return n;
   }

   public List<Integer> stations(StoreType type, ReleaseMode mode) {
      ArrayList<Integer> out = new ArrayList<>();

      for (int i = 0; i < SLOTS; i++) {
         Loadout.Slot s = this.slots[i];
         if (!s.empty() && s.type() == type && s.rounds() > 0) {
            out.add(i);
         }
      }

      if (!out.isEmpty() && mode != ReleaseMode.SALVO) {
         if (mode == ReleaseMode.PAIR) {
            for (int ix : out) {
               int j = SLOTS - 1 - ix;
               if (out.contains(j)) {
                  return List.of(Math.min(ix, j), Math.max(ix, j));
               }
            }
         }

         int left = 0;
         int right = 0;

         for (int ixx : out) {
            if (ixx < SLOTS / 2) {
               left += this.slots[ixx].rounds();
            } else {
               right += this.slots[ixx].rounds();
            }
         }

         for (int ixxx : out) {
            if (ixxx < SLOTS / 2 == left >= right) {
               return List.of(ixxx);
            }
         }

         return List.of(out.get(0));
      } else {
         return out;
      }
   }

   public static enum Refusal {
      NOT_CLEARED,
      OCCUPIED,
      OVER_MAX_GROSS;
   }
}
