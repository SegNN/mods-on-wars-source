package ivf.aircraft.stores;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record StoreType(
   String id,
   String name,
   StoreType.Kind kind,
   String packPart,
   String packSlot,
   double fixedMass,
   int rounds,
   double roundMass,
   double fuelLitres,
   double length,
   double diameter,
   double baseRatio,
   double finSpan,
   double finChord,
   Vec3 hang,
   Vec3 fixedHang,
   boolean realSu25,
   String sources
) {
   public StoreType(
      String id,
      String name,
      StoreType.Kind kind,
      String packPart,
      String packSlot,
      double fixedMass,
      int rounds,
      double roundMass,
      double fuelLitres,
      double length,
      double diameter,
      double baseRatio,
      double finSpan,
      double finChord,
      Vec3 hang,
      Vec3 fixedHang,
      boolean realSu25,
      String sources
   ) {
      Objects.requireNonNull(id);
      Objects.requireNonNull(name);
      Objects.requireNonNull(kind);
      Objects.requireNonNull(hang);
      Objects.requireNonNull(fixedHang);
      Objects.requireNonNull(sources);
      if (fixedMass >= 0.0
         && rounds >= 0
         && roundMass >= 0.0
         && fuelLitres >= 0.0
         && length > 0.0
         && diameter > 0.0
         && baseRatio >= 0.0
         && baseRatio <= 1.0
         && finSpan >= 0.0
         && finChord >= 0.0
         && rounds > 0 == roundMass > 0.0
         && !(fixedMass + rounds * roundMass <= 0.0)
         && kind == StoreType.Kind.DROP_TANK == fuelLitres > 0.0) {
         this.id = id;
         this.name = name;
         this.kind = kind;
         this.packPart = packPart;
         this.packSlot = packSlot;
         this.fixedMass = fixedMass;
         this.rounds = rounds;
         this.roundMass = roundMass;
         this.fuelLitres = fuelLitres;
         this.length = length;
         this.diameter = diameter;
         this.baseRatio = baseRatio;
         this.finSpan = finSpan;
         this.finChord = finChord;
         this.hang = hang;
         this.fixedHang = fixedHang;
         this.realSu25 = realSu25;
         this.sources = sources;
      } else {
         throw new IllegalArgumentException("Store " + id);
      }
   }

   public double loadedMass() {
      return this.fixedMass + this.rounds * this.roundMass;
   }

   public double mass(int roundsLeft, double fuelKilograms) {
      return this.fixedMass + roundsLeft * this.roundMass + fuelKilograms;
   }

   public Vec3 center(int roundsLeft, double fuelKilograms) {
      double fixed = this.fixedMass + fuelKilograms;
      double moving = roundsLeft * this.roundMass;
      double total = fixed + moving;
      return total <= 0.0 ? this.fixedHang : this.fixedHang.multiply(fixed / total).add(this.hang.multiply(moving / total));
   }

   public boolean dropsOnRelease() {
      return this.kind == StoreType.Kind.BOMB || this.kind == StoreType.Kind.DROP_TANK;
   }

   public double frontalArea() {
      return StoreAerodynamics.frontalArea(this.diameter);
   }

   public double finRootDiameter() {
      return Math.max(this.baseRatio, 0.3) * this.diameter;
   }

   public double finPairArea() {
      return this.finSpan > this.finRootDiameter() ? (this.finSpan - this.finRootDiameter()) * this.finChord : 0.0;
   }

   public double finArea() {
      return 2.0 * this.finPairArea();
   }

   public double centerFraction() {
      return this.kind == StoreType.Kind.BOMB ? 0.45 : 0.5;
   }

   public double carriedDragCoefficient() {
      return StoreAerodynamics.carriedDrag(this.length, this.diameter, this.baseRatio, this.finArea());
   }

   public double freeDragCoefficient() {
      return StoreAerodynamics.zeroLiftDrag(this.length, this.diameter, this.baseRatio, this.finArea());
   }

   public static enum Kind {
      BOMB,
      ROCKET_POD,
      ROCKET,
      MISSILE,
      AIR_TO_AIR,
      GUN_POD,
      DROP_TANK;
   }
}
