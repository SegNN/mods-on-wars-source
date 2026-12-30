package ivf.forge.vehicle;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MtsCompat {
   private static final Logger LOG = LoggerFactory.getLogger(MtsCompat.class);

   private MtsCompat() {
   }

   public static boolean loaded() {
      return ModList.get() != null && ModList.get().isLoaded("mts");
   }

   public static void verify(ClassLoader loader) throws ReflectiveOperationException {
      new MtsCompat.Reflection(loader);
   }

   public static MtsCompat.Pump pump(BlockEntity block) {
      if (block == null) {
         return null;
      } else {
         MtsCompat.Reflection r = MtsCompat.Reflection.get().orElse(null);
         if (r != null && r.builder.isInstance(block)) {
            try {
               Object tile = r.tile.get(block);
               if (tile != null && r.fuelPump.isInstance(tile)) {
                  IFluidHandler tank = fluidHandler(block);
                  return tank == null ? null : new MtsCompat.Pump(block, tank, tile);
               } else {
                  return null;
               }
            } catch (RuntimeException | ReflectiveOperationException var4) {
               r.fail(var4);
               return null;
            }
         } else {
            return null;
         }
      }
   }

   public static boolean vehicle(Entity entity) {
      MtsCompat.Reflection r = MtsCompat.Reflection.get().orElse(null);
      if (r != null && entity != null && r.existing.isInstance(entity)) {
         try {
            return r.mtsVehicle.isInstance(r.entity.get(entity));
         } catch (RuntimeException | ReflectiveOperationException var3) {
            r.fail(var3);
            return false;
         }
      } else {
         return false;
      }
   }

   public static Map<String, Map<String, Double>> fuels() {
      MtsCompat.Reflection r = MtsCompat.Reflection.get().orElse(null);
      if (r == null) {
         return null;
      } else {
         try {
            Object settings = r.settings.get(null);
            if (settings == null) {
               return null;
            } else {
               Object fuel = r.fuel.get(settings);
               return fuel == null ? null : (Map)r.fuels.get(fuel);
            }
         } catch (RuntimeException | ReflectiveOperationException var3) {
            r.fail(var3);
            return null;
         }
      }
   }

   public static IFluidHandler fluidHandler(BlockEntity block) {
      if (block == null) {
         return null;
      } else {
         Optional<IFluidHandler> any = block.getCapability(ForgeCapabilities.FLUID_HANDLER, null).resolve();
         if (any.isPresent()) {
            return any.get();
         } else {
            for (Direction face : Direction.values()) {
               Optional<IFluidHandler> side = block.getCapability(ForgeCapabilities.FLUID_HANDLER, face).resolve();
               if (side.isPresent()) {
                  return side.get();
               }
            }

            return block instanceof IFluidHandler handler ? handler : null;
         }
      }
   }

   public record Pump(BlockEntity block, IFluidHandler tank, Object tile) {
      public boolean creative() {
         return MtsCompat.Reflection.get().map(r -> r.bool(r.creative, this.tile, true)).orElse(true);
      }

      public double rate() {
         return MtsCompat.Reflection.get().map(r -> {
            try {
               Object decor = r.decor.get(r.definition.get(this.tile));
               return (double)r.pumpRate.getFloat(decor);
            } catch (RuntimeException | ReflectiveOperationException var3) {
               return 10.0;
            }
         }).filter(v -> v > 0.0).orElse(10.0);
      }

      public void dispensed(double millibuckets) {
         if (!(millibuckets <= 0.0) && !this.creative()) {
            MtsCompat.Reflection.get().ifPresent(r -> {
               try {
                  r.dispensed.setDouble(this.tile, r.dispensed.getDouble(this.tile) + millibuckets);
               } catch (RuntimeException | ReflectiveOperationException var5) {
                  r.fail(var5);
               }
            });
         }
      }
   }

   private static final class Reflection {
      private static volatile Optional<MtsCompat.Reflection> instance;
      final Class<?> builder;
      final Class<?> fuelPump;
      final Class<?> existing;
      final Class<?> mtsVehicle;
      final Field tile;
      final Field creative;
      final Field dispensed;
      final Field definition;
      final Field decor;
      final Field pumpRate;
      final Field settings;
      final Field fuel;
      final Field fuels;
      final Field entity;
      private boolean warned;

      private Reflection(ClassLoader loader) throws ReflectiveOperationException {
         this.builder = Class.forName("mcinterface1201.BuilderTileEntity", false, loader);
         this.fuelPump = Class.forName("minecrafttransportsimulator.blocks.tileentities.instances.ATileEntityFuelPump", false, loader);
         this.existing = Class.forName("mcinterface1201.BuilderEntityExisting", false, loader);
         this.mtsVehicle = Class.forName("minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics", false, loader);
         this.tile = open(this.builder.getDeclaredField("tileEntity"));
         this.creative = this.fuelPump.getField("isCreative");
         this.dispensed = this.fuelPump.getField("fuelDispensedThisPurchase");
         this.definition = Class.forName("minecrafttransportsimulator.entities.components.AEntityD_Definable", false, loader).getField("definition");
         this.decor = Class.forName("minecrafttransportsimulator.jsondefs.JSONDecor", false, loader).getField("decor");
         this.pumpRate = Class.forName("minecrafttransportsimulator.jsondefs.JSONDecor$JSONDecorGeneric", false, loader).getField("pumpRate");
         this.settings = Class.forName("minecrafttransportsimulator.systems.ConfigSystem", false, loader).getField("settings");
         this.fuel = Class.forName("minecrafttransportsimulator.jsondefs.JSONConfigSettings", false, loader).getField("fuel");
         this.fuels = Class.forName("minecrafttransportsimulator.jsondefs.JSONConfigSettings$ConfigFuel", false, loader).getField("fuels");
         this.entity = open(this.existing.getDeclaredField("entity"));
      }

      private static Field open(Field f) {
         f.setAccessible(true);
         return f;
      }

      static Optional<MtsCompat.Reflection> get() {
         Optional<MtsCompat.Reflection> r = instance;
         if (r == null) {
            synchronized (MtsCompat.Reflection.class) {
               r = instance;
               if (r == null) {
                  if (!MtsCompat.loaded()) {
                     r = Optional.empty();
                  } else {
                     try {
                        ClassLoader loader = ModList.get()
                           .getModContainerById("mts")
                           .map(c -> c.getMod().getClass().getClassLoader())
                           .orElse(MtsCompat.class.getClassLoader());
                        r = Optional.of(new MtsCompat.Reflection(loader));
                        MtsCompat.LOG.info("IVF: Immersive Vehicles found; its fuel pumps fill IVF vehicles and jerrycans");
                     } catch (RuntimeException | LinkageError | ReflectiveOperationException var4) {
                        MtsCompat.LOG
                           .warn(
                              "IVF: Immersive Vehicles is loaded but its fuel pump classes are not the expected ones; MTS pumps will not refuel IVF vehicles",
                              var4
                           );
                        r = Optional.empty();
                     }
                  }

                  instance = r;
               }
            }
         }

         return r;
      }

      boolean bool(Field f, Object o, boolean fallback) {
         try {
            return f.getBoolean(o);
         } catch (RuntimeException | ReflectiveOperationException var5) {
            this.fail(var5);
            return fallback;
         }
      }

      void fail(Exception e) {
         if (!this.warned) {
            this.warned = true;
            MtsCompat.LOG.warn("IVF: reading an Immersive Vehicles fuel pump failed", e);
         }
      }
   }
}
