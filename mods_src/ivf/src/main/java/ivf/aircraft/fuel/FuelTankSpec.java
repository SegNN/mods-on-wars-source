package ivf.aircraft.fuel;

import ivf.physics.math.Vec3;
import java.util.List;

public record FuelTankSpec(String id, double litres, Vec3 center, Vec3 size) {
   public static final FuelTankSpec FUSELAGE_FORWARD = new FuelTankSpec("tank1", 1128.0, new Vec3(0.0, 1.6, 0.5), new Vec3(1.0, 0.9, 3.4));
   public static final FuelTankSpec FUSELAGE_CONSUMABLE = new FuelTankSpec("tank2", 1258.0, new Vec3(0.0, 1.6, -2.0), new Vec3(1.1, 1.0, 2.4));
   public static final FuelTankSpec WING_LEFT = new FuelTankSpec("wing_left", 637.0, new Vec3(2.9, 1.05, -0.35), new Vec3(3.6, 0.25, 1.1));
   public static final FuelTankSpec WING_RIGHT = new FuelTankSpec("wing_right", 637.0, new Vec3(-2.9, 1.05, -0.35), new Vec3(3.6, 0.25, 1.1));
   public static final List<FuelTankSpec> SU25 = List.of(FUSELAGE_FORWARD, FUSELAGE_CONSUMABLE, WING_LEFT, WING_RIGHT);

   public FuelTankSpec(String id, double litres, Vec3 center, Vec3 size) {
      if (!(litres > 0.0)) {
         throw new IllegalArgumentException("Tank " + id);
      } else {
         this.id = id;
         this.litres = litres;
         this.center = center;
         this.size = size;
      }
   }

   public double capacity() {
      return JetFuel.kilograms(this.litres);
   }
}
