package ivf.humvee;

import ivf.physics.vehicle.Fuel;
import ivf.physics.vehicle.FuelSpec;

public final class VehicleFuel {
   public static final FuelSpec HUMVEE = spec(Fuel.DIESEL, 95.0, 0.4, 2.0, HumveePowertrain.HUMVEE);
   public static final FuelSpec M939 = spec(Fuel.DIESEL, 295.0, 0.43, 2.6, HumveePowertrain.M939);
   public static final FuelSpec TOYOTA = spec(Fuel.DIESEL, 80.0, 0.45, 0.9, HumveePowertrain.TOYOTA);
   public static final FuelSpec TIGR = spec(Fuel.DIESEL, 138.0, 0.42, 1.5, HumveePowertrain.TIGR);
   public static final FuelSpec MAXXPRO = spec(Fuel.DIESEL, 288.0, 0.43, 2.4, HumveePowertrain.MAXXPRO);
   public static final FuelSpec PITBIKE = spec(Fuel.PETROL, 4.0, 0.28, 0.15, HumveePowertrain.PITBIKE);
   public static final FuelSpec BRDM2 = spec(Fuel.PETROL, 280.0, 0.28, 3.0, HumveePowertrain.BRDM2);
   public static final FuelSpec URAL4320 = spec(Fuel.DIESEL, 360.0, 0.4, 2.2, HumveePowertrain.URAL4320);
   public static final FuelSpec BTR80UP = spec(Fuel.DIESEL, 300.0, 0.42, 2.4, HumveePowertrain.BTR80UP);
   public static final FuelSpec VARTA = spec(Fuel.DIESEL, 350.0, 0.43, 2.4, HumveePowertrain.MAXXPRO);
   public static final FuelSpec UAZ469 = spec(Fuel.PETROL, 78.0, 0.26, 1.1, HumveePowertrain.UAZ469);
   public static final FuelSpec UAZ452 = spec(Fuel.PETROL, 56.0, 0.26, 1.1, HumveePowertrain.UAZ452);
   public static final FuelSpec VAZ2107 = spec(Fuel.PETROL, 39.0, 0.27, 0.8, HumveePowertrain.VAZ2107);
   public static final FuelSpec PAZ3205 = spec(Fuel.PETROL, 105.0, 0.27, 2.0, HumveePowertrain.PAZ3205);
   public static final FuelSpec GAZELLE = spec(Fuel.PETROL, 64.0, 0.28, 1.0, HumveePowertrain.GAZELLE);
   public static final FuelSpec LANDCRUISER = spec(Fuel.DIESEL, 95.0, 0.42, 1.2, HumveePowertrain.LANDCRUISER);
   public static final FuelSpec SUBURBAN = spec(Fuel.PETROL, 117.0, 0.3, 1.6, HumveePowertrain.SUBURBAN);
   public static final FuelSpec SPRUTB = spec(Fuel.PETROL, 40.0, 0.26, 0.6, HumveePowertrain.SPRUTB);
   public static final FuelSpec BM21 = spec(Fuel.PETROL, 360.0, 0.32, 3.5, HumveePowertrain.BM21);
   public static final FuelSpec KAMAZ4350 = spec(Fuel.DIESEL, 295.0, 0.41, 2.2, HumveePowertrain.KAMAZ4350);
   public static final FuelSpec SCORPION = spec(Fuel.DIESEL, 150.0, 0.42, 1.6, HumveePowertrain.SCORPION);
   public static final FuelSpec HIMARS = spec(Fuel.DIESEL, 212.0, 0.42, 2.8, HumveePowertrain.HIMARS);

   private VehicleFuel() {
   }

   private static FuelSpec spec(Fuel fuel, double litres, double efficiency, double idlePerHour, HumveePowertrain.Profile engine) {
      return new FuelSpec(fuel, litres, efficiency, idlePerHour, engine.idleRpm() * Math.PI / 30.0, engine.idleWork());
   }

   public static FuelSpec of(HumveeVariant variant) {
      String var1 = variant.family();

      return switch (var1) {
         case "m939" -> M939;
         case "toyota" -> TOYOTA;
         case "tigr" -> TIGR;
         case "maxxpro" -> MAXXPRO;
         case "pitbike" -> PITBIKE;
         case "brdm2" -> BRDM2;
         case "ural4320", "ural4320_s60" -> URAL4320;
         case "btr80" -> BTR80UP;
         case "uaz469" -> UAZ469;
         case "uaz452" -> UAZ452;
         case "vaz2107" -> VAZ2107;
         case "paz3205" -> PAZ3205;
         case "gazelle" -> GAZELLE;
         case "landcruiser" -> LANDCRUISER;
         case "suburban" -> SUBURBAN;
         case "varta" -> VARTA;
         case "sprutb" -> SPRUTB;
         case "kamaz4350" -> KAMAZ4350;
         case "scorpion" -> SCORPION;
         case "bm21" -> BM21;
         case "himars" -> HIMARS;
         default -> HUMVEE;
      };
   }
}
