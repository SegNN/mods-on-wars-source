package ivf.forge.aircraft.helictl;

import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.helictl.HelicopterSpec;
import ivf.forge.aircraft.frame.AircraftEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class Helicopters {
   private Helicopters() {
   }

   public static boolean isHelicopter(Entity e) {
      return e instanceof AircraftEntity a && a.definition().controlScheme() == AircraftDefinition.ControlScheme.HELICOPTER;
   }

   public static HelicopterSpec spec(AircraftEntity e) {
      return e.definition() instanceof HelicopterSpec s ? s : HelicopterSpec.DEFAULT;
   }

   public static int engineCount(AircraftEntity e) {
      return Math.max(1, Math.min(4, spec(e).engineCount()));
   }

   public static LivingEntity pilot(AircraftEntity e) {
      LivingEntity c = e.getControllingPassenger();
      return c != null ? c : e.crewMember(spec(e).pilotStation());
   }

   public static AircraftEntity flownBy(Entity rider) {
      if (rider != null && rider.getVehicle() instanceof AircraftEntity e && isHelicopter(e)) {
         return pilot(e) == rider ? e : null;
      } else {
         return null;
      }
   }
}
