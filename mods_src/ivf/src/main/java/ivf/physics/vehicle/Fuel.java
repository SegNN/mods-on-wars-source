package ivf.physics.vehicle;

public enum Fuel {
   DIESEL("diesel", 0.835, 4.3E7),
   PETROL("gasoline", 0.745, 4.34E7);

   private final String id;
   private final double density;
   private final double heatingValue;

   private Fuel(String id, double density, double heatingValue) {
      this.id = id;
      this.density = density;
      this.heatingValue = heatingValue;
   }

   public String id() {
      return this.id;
   }

   public double density() {
      return this.density;
   }

   public double heatingValue() {
      return this.heatingValue;
   }

   public double joulesPerLitre() {
      return this.density * this.heatingValue;
   }
}
