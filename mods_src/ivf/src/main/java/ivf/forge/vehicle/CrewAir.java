package ivf.forge.vehicle;

import ivf.physics.tracks.TrackedSpec;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class CrewAir {
   static final double FLOODED = 0.8;

   private CrewAir() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void breathe(LivingBreatheEvent event) {
      if (!event.canBreathe() && event.getEntity().isPassenger() && sealed(event.getEntity())) {
         event.setCanBreathe(true);
         event.setCanRefillAir(true);
      }
   }

   public static boolean sealed(LivingEntity rider) {
      if (rider.getVehicle() instanceof Bmp2Entity b) {
         int seat = b.seat(rider);
         if (seat >= 0 && seat < b.spec().seats().size() && !(b.flooded() > 0.8)) {
            TrackedSpec.Seat at = b.spec().seat(seat);
            if (at.hatch() >= 0 && b.crew().open(at.hatch())) {
               return false;
            } else {
               for (int entry : at.entries()) {
                  if (entry >= 0 && b.crew().open(entry)) {
                     return false;
                  }
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return rider.getVehicle() instanceof HumveeEntity h && ivf.humvee.VehicleWater.hull(h.variant()).jetSpeed() > 0.0 && h.flooded() < 0.8;
      }
   }
}
