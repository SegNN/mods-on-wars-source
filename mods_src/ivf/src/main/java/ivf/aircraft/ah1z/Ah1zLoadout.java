package ivf.aircraft.ah1z;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Ah1zLoadout {
   public static final int STATIONS = Ah1zPoints.PYLONS.size();
   private final Loadout.Slot[] slots = new Loadout.Slot[STATIONS];

   public Ah1zLoadout() {
      Arrays.fill(this.slots, Loadout.Slot.EMPTY);
   }

   private static int check(int station) {
      if (station >= 0 && station < STATIONS) {
         return station;
      } else {
         throw new IllegalArgumentException("Station " + station);
      }
   }

   public static boolean accepts(int station, StoreType store) {
      check(station);
      return Ah1zPoints.tipStation(station) ? store == Ah1zStores.AIM9 : store == Ah1zStores.HELLFIRE_X2 || store == Ah1zStores.HELLFIRE_X4;
   }

   public static List<StoreType> accepted(int station) {
      return Ah1zStores.ALL.stream().filter(s -> accepts(station, s)).toList();
   }

   public Loadout.Slot slot(int station) {
      return this.slots[check(station)];
   }

   public List<Loadout.Slot> slots() {
      return List.of(this.slots);
   }

   public Ah1zLoadout.Refusal canLoad(int station, StoreType type, double otherMass) {
      if (!accepts(station, type)) {
         return Ah1zLoadout.Refusal.NOT_CLEARED;
      } else if (!this.slots[station].empty()) {
         return Ah1zLoadout.Refusal.OCCUPIED;
      } else {
         return otherMass + this.storesMass() + type.loadedMass() > 8390.0 ? Ah1zLoadout.Refusal.OVER_MAX_GROSS : null;
      }
   }

   public void set(int station, Loadout.Slot slot) {
      Objects.requireNonNull(slot);
      if (!slot.empty() && !accepts(station, slot.type())) {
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

   public static Quat rotation(int station) {
      Quat q = Quat.axisAngle(Vec3.X, Math.toRadians(-5.0));
      return station == 0 ? q.multiply(Quat.axisAngle(Vec3.Z, Math.PI)) : q;
   }

   public Vec3 center(int station) {
      Loadout.Slot s = this.slot(station);
      if (s.empty()) {
         throw new IllegalStateException("Station " + (station + 1) + " is empty");
      } else {
         return Ah1zPoints.PYLONS.get(station).add(rotation(station).rotate(s.type().center(s.rounds(), s.fuel())));
      }
   }

   public Vec3 firstMoment() {
      Vec3 m = Vec3.ZERO;

      for (int i = 0; i < STATIONS; i++) {
         if (!this.slots[i].empty()) {
            m = m.add(this.center(i).multiply(this.slots[i].mass()));
         }
      }

      return m;
   }

   public static enum Refusal {
      NOT_CLEARED,
      OCCUPIED,
      OVER_MAX_GROSS;
   }
}
