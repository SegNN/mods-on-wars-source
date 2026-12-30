package ivf.forge.vehicle;

import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;

public final class VehicleSafeZones {
   public static volatile Predicate<Entity> gate;
   private static int cachedId = Integer.MIN_VALUE;
   private static long cachedTick = Long.MIN_VALUE;
   private static boolean cached;

   private VehicleSafeZones() {
   }

   public static boolean safe(Entity vehicle) {
      Predicate<Entity> g = gate;
      if (g != null && vehicle != null && !vehicle.level().isClientSide) {
         long now = vehicle.level().getGameTime();
         if (vehicle.getId() == cachedId && now == cachedTick) {
            return cached;
         } else {
            boolean s;
            try {
               s = g.test(vehicle);
            } catch (Throwable var6) {
               s = false;
            }

            cachedId = vehicle.getId();
            cachedTick = now;
            cached = s;
            return s;
         }
      } else {
         return false;
      }
   }
}
