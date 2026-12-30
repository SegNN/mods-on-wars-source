package ivf.physics.vehicle;

import java.util.Objects;

public final class FuelTank {
   public static final double DRY = 1.0E-4;
   private final FuelSpec spec;
   private double litres;

   public FuelTank(FuelSpec spec, double litres) {
      this.spec = Objects.requireNonNull(spec);
      this.set(litres);
   }

   public FuelSpec spec() {
      return this.spec;
   }

   public double litres() {
      return this.litres;
   }

   public double capacity() {
      return this.spec.capacity();
   }

   public double room() {
      return this.spec.capacity() - this.litres;
   }

   public double fraction() {
      return this.litres / this.spec.capacity();
   }

   public boolean dry() {
      return this.litres < 1.0E-4;
   }

   public boolean full() {
      return this.room() < 1.0E-4;
   }

   public void set(double value) {
      if (!Double.isFinite(value)) {
         throw new IllegalArgumentException("Fuel level");
      } else {
         this.litres = Math.max(0.0, Math.min(this.spec.capacity(), value));
      }
   }

   public double fill(double amount) {
      if (Double.isFinite(amount) && !(amount < 0.0)) {
         double taken = Math.min(amount, this.room());
         this.litres += taken;
         return taken;
      } else {
         throw new IllegalArgumentException("Fuel added");
      }
   }

   public boolean burn(double amount) {
      if (Double.isFinite(amount) && !(amount < 0.0)) {
         this.litres = Math.max(0.0, this.litres - amount);
         return !this.dry();
      } else {
         throw new IllegalArgumentException("Fuel burnt");
      }
   }
}
