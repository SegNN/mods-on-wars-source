package ivf.aircraft.stores;

import ivf.aircraft.Su25Points;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Loadout {
   public static final int STATIONS = 10;
   private final Su25Variant variant;
   private final Loadout.Slot[] slots = new Loadout.Slot[10];

   public Loadout(Su25Variant variant) {
      this.variant = Objects.requireNonNull(variant);
      Arrays.fill(this.slots, Loadout.Slot.EMPTY);
   }

   public Su25Variant variant() {
      return this.variant;
   }

   public Loadout.Slot slot(int station) {
      return this.slots[check(station)];
   }

   public List<Loadout.Slot> slots() {
      return List.of(this.slots);
   }

   private static int check(int station) {
      if (station >= 0 && station < 10) {
         return station;
      } else {
         throw new IllegalArgumentException("Station " + station);
      }
   }

   public Loadout.Refusal canLoad(int station, StoreType type, double otherMass) {
      if (!this.variant.accepts(check(station), type)) {
         return Loadout.Refusal.NOT_CLEARED;
      } else if (!this.slots[station].empty()) {
         return Loadout.Refusal.OCCUPIED;
      } else {
         return otherMass + this.storesMass() + type.loadedMass() + (type.kind() == StoreType.Kind.DROP_TANK ? type.fuelLitres() * 0.78 : 0.0) > 17600.0
            ? Loadout.Refusal.OVER_MAX_TAKEOFF
            : null;
      }
   }

   public void load(int station, StoreType type) {
      if (!this.variant.accepts(check(station), type)) {
         throw new IllegalArgumentException(type.id() + " is not cleared for station " + (station + 1));
      } else if (!this.slots[station].empty()) {
         throw new IllegalStateException("Station " + (station + 1) + " is occupied");
      } else {
         this.slots[station] = new Loadout.Slot(type, type.rounds(), type.fuelLitres() * 0.78);
      }
   }

   public void set(int station, Loadout.Slot slot) {
      Objects.requireNonNull(slot);
      if (!slot.empty() && !this.variant.accepts(check(station), slot.type())) {
         throw new IllegalArgumentException("Not cleared");
      } else {
         this.slots[check(station)] = slot;
      }
   }

   public Loadout.Slot clear(int station) {
      Loadout.Slot old = this.slots[check(station)];
      this.slots[station] = Loadout.Slot.EMPTY;
      return old;
   }

   public double stationLimit(int station) {
      return this.variant.accepted(check(station)).stream().mapToDouble(t -> t.loadedMass() + t.fuelLitres() * 0.78).max().orElse(0.0);
   }

   public double storesMass() {
      double m = 0.0;

      for (Loadout.Slot s : this.slots) {
         m += s.mass();
      }

      return m;
   }

   public double rollingMoment() {
      double m = 0.0;

      for (int i = 0; i < 10; i++) {
         if (!this.slots[i].empty()) {
            m += this.slots[i].mass() * this.slots[i].center(i).x();
         }
      }

      return m;
   }

   public Vec3 firstMoment() {
      Vec3 m = Vec3.ZERO;

      for (int i = 0; i < 10; i++) {
         if (!this.slots[i].empty()) {
            m = m.add(this.slots[i].center(i).multiply(this.slots[i].mass()));
         }
      }

      return m;
   }

   public Loadout.Report report(double baseMass, Vec3 baseCenter) {
      double stores = this.storesMass();
      double total = baseMass + stores;
      Vec3 center = baseCenter.multiply(baseMass).add(this.firstMoment()).multiply(1.0 / total);
      double roll = this.rollingMoment();
      double magnitude = Math.abs(roll);
      Loadout.Severity severity = magnitude > 2800.0 ? Loadout.Severity.SEVERE : (magnitude > 1300.0 ? Loadout.Severity.WARNING : Loadout.Severity.NONE);
      ArrayList<String> problems = new ArrayList<>();
      if (total > 17600.0) {
         problems.add("overweight");
      }

      if (severity == Loadout.Severity.SEVERE) {
         problems.add("asymmetry");
      }

      return new Loadout.Report(total, 17600.0, center.z() - baseCenter.z(), center.x() - baseCenter.x(), roll, severity, List.copyOf(problems));
   }

   public static enum Refusal {
      NOT_CLEARED,
      OCCUPIED,
      OVER_MAX_TAKEOFF;
   }

   public record Report(
      double totalMass, double maxTakeoff, double forwardShift, double lateralShift, double rollingMoment, Loadout.Severity asymmetry, List<String> problems
   ) {
      public boolean overweight() {
         return this.totalMass > this.maxTakeoff;
      }

      public boolean fitForTakeoff() {
         return this.problems.isEmpty();
      }
   }

   public static enum Severity {
      NONE,
      WARNING,
      SEVERE;
   }

   public record Slot(StoreType type, int rounds, double fuel) {
      public static final Loadout.Slot EMPTY = new Loadout.Slot(null, 0, 0.0);

      public Slot(StoreType type, int rounds, double fuel) {
         if (type == null ? rounds == 0 && fuel == 0.0 : rounds >= 0 && rounds <= type.rounds() && fuel >= 0.0 && !(fuel > type.fuelLitres() * 0.78 + 1.0E-9)) {
            this.type = type;
            this.rounds = rounds;
            this.fuel = fuel;
         } else {
            throw new IllegalArgumentException("Station content");
         }
      }

      public static Loadout.Slot full(StoreType type) {
         return new Loadout.Slot(type, type.rounds(), type.fuelLitres() * 0.78);
      }

      public boolean empty() {
         return this.type == null;
      }

      public double mass() {
         return this.type == null ? 0.0 : this.type.mass(this.rounds, this.fuel);
      }

      public Vec3 center(int station) {
         return Su25Points.PYLONS.get(station).add(this.type.center(this.rounds, this.fuel));
      }
   }
}
