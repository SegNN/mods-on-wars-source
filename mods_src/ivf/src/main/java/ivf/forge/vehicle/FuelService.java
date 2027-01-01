package ivf.forge.vehicle;

import ivf.forge.IvfServerConfig;
import ivf.physics.vehicle.Fuel;
import ivf.physics.vehicle.FuelTank;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;

public final class FuelService {
   private static final Map<String, Map<String, Double>> DEFAULTS = Map.of(
      Fuel.DIESEL.id(),
      Map.of("lava", 1.0, "diesel", 1.0, "biodiesel", 0.8, "creosote", 0.7, "oil", 0.5),
      Fuel.PETROL.id(),
      Map.of("lava", 1.0, "gasoline", 1.0, "ethanol", 0.85)
   );

   private FuelService() {
   }

   public static double potency(Fuel fuel, String fluid) {
      if (fluid != null && !fluid.isEmpty()) {
         Map<String, Map<String, Double>> table = MtsCompat.fuels();
         Map<String, Double> row = table == null ? null : table.get(fuel.id());
         if (row == null) {
            row = DEFAULTS.get(fuel.id());
         }

         Double value = row == null ? null : row.get(fluid);
         return value != null && Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
      } else {
         return 0.0;
      }
   }

   public static double millibucketsPerLitre() {
      return IvfServerConfig.get(IvfServerConfig.MILLIBUCKETS_PER_LITRE);
   }

   public static FuelTank tank(Entity vehicle) {
      if(vehicle instanceof ru.front.field.CometRig c)return c.fuelTank();
      return vehicle instanceof HumveeEntity h ? h.fuelTank() : (vehicle instanceof Bmp2Entity b ? b.fuelTank() : null);
   }

   public static Fuel fuel(Entity vehicle) {
      FuelTank tank = tank(vehicle);
      return tank == null ? null : tank.spec().fuel();
   }

   public static double pour(Entity vehicle, String fluid, double litres) {
      FuelTank tank = tank(vehicle);
      if (tank != null && litres > 0.0) {
         double worth = potency(tank.spec().fuel(), fluid);
         if (worth <= 0.0) {
            return 0.0;
         } else {
            double taken = tank.fill(litres * worth) / worth;
            changed(vehicle);
            return taken;
         }
      } else {
         return 0.0;
      }
   }

   public static void changed(Entity vehicle) {
      if(vehicle instanceof ru.front.field.CometRig c)c.syncFuel();
      if (vehicle instanceof HumveeEntity h) {
         h.syncFuel(true);
      } else if (vehicle instanceof Bmp2Entity b) {
         b.syncFuel(true);
      }
   }

   public static Fluid fluid(String name) {
      if (name != null && !name.isEmpty()) {
         Fluid vanilla = (Fluid)ForgeRegistries.FLUIDS.getValue(new ResourceLocation("minecraft", name));
         if (vanilla != null && vanilla != Fluids.EMPTY) {
            return vanilla;
         } else {
            for (ResourceLocation key : ForgeRegistries.FLUIDS.getKeys()) {
               if (key.getPath().equals(name)) {
                  return (Fluid)ForgeRegistries.FLUIDS.getValue(key);
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static String name(Fluid fluid) {
      ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
      return key == null ? "" : key.getPath();
   }

   public static Component displayName(String name) {
      Fluid fluid = fluid(name);
      return (Component)(fluid != null ? fluid.getFluidType().getDescription() : Component.translatableWithFallback("fluid.ivf." + name, name));
   }

   public static Component vehicleName(Entity vehicle) {
      if(vehicle instanceof ru.front.field.CometRig)return vehicle.getName();
      return vehicle instanceof HumveeEntity h
         ? Component.translatable("entity.ivf." + h.variant().id())
         : (vehicle instanceof Bmp2Entity b ? Component.translatable("entity.ivf." + b.spec().entityId()) : Component.translatable("entity.ivf.bmp2"));
   }

   public static String litres(double value) {
      return value < 100.0 ? String.format(Locale.ROOT, "%.1f", value) : Long.toString(Math.round(value));
   }
}
