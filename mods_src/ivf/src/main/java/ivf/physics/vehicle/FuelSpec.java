package ivf.physics.vehicle;

public record FuelSpec(Fuel fuel, double capacity, double efficiency, double idle, double idleSpeed, double idleWork) {
   public FuelSpec(Fuel fuel, double capacity, double efficiency, double idle, double idleSpeed, double idleWork) {
      if (fuel != null && capacity > 0.0 && efficiency > 0.0 && !(efficiency >= 1.0) && idle > 0.0 && idleSpeed > 0.0 && idleWork >= 0.0) {
         if (idleWork / (efficiency * fuel.joulesPerLitre()) * 3600.0 >= idle) {
            throw new IllegalArgumentException("Idle consumption below the idle work");
         } else {
            this.fuel = fuel;
            this.capacity = capacity;
            this.efficiency = efficiency;
            this.idle = idle;
            this.idleSpeed = idleSpeed;
            this.idleWork = idleWork;
         }
      } else {
         throw new IllegalArgumentException("Fuel spec");
      }
   }

   public double parasitic() {
      return this.idle - this.idleWork / (this.efficiency * this.fuel.joulesPerLitre()) * 3600.0;
   }

   public double litres(double joules, double radians) {
      if (Double.isFinite(joules) && Double.isFinite(radians) && !(radians < 0.0)) {
         return Math.max(0.0, joules) / (this.efficiency * this.fuel.joulesPerLitre()) + this.parasitic() / 3600.0 * radians / this.idleSpeed;
      } else {
         throw new IllegalArgumentException("Fuel burn");
      }
   }
}
