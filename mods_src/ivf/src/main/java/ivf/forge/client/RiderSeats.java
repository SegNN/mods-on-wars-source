package ivf.forge.client;

import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.client.Ah1zClient;
import ivf.forge.aircraft.client.Su25Client;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.client.F16Client;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.client.Mi8Client;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.math.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RiderSeats {
   static int hiddenShadows;

   private RiderSeats() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null && VehicleWorld.find(level) != null) {
            double partial = event.renderTickTime;
            BoardingClient.frame(partial);

            for (Entity vehicle : level.entitiesForRendering()) {
               if(vehicle instanceof ru.front.field.CometRig c && c.chassis!=null){
                  for(Entity rider:c.getPassengers())place(rider,ru.front.field.client.CometCabin.riderOrigin(c,rider,partial));
               } else if (vehicle instanceof HumveeEntity h) {
                  for (Entity rider : h.getPassengers()) {
                     place(rider, HumveeClient.Events.riderOrigin(h, rider, partial));
                  }
               } else if (vehicle instanceof Bmp2Entity b) {
                  for (Entity rider : b.getPassengers()) {
                     place(rider, Bmp2Client.riderOrigin(b, rider, partial));
                  }
               } else if (vehicle instanceof Su25Entity s) {
                  for (Entity rider : s.getPassengers()) {
                     place(rider, Su25Client.riderOrigin(s, partial));
                  }
               } else if (vehicle instanceof F16Entity f) {
                  for (Entity rider : f.getPassengers()) {
                     place(rider, F16Client.riderOrigin(f, partial));
                  }
               } else if (vehicle instanceof Ah1zEntity a) {
                  for (Entity rider : a.getPassengers()) {
                     place(rider, Ah1zClient.riderOrigin(a, rider, partial));
                  }
               } else if (vehicle instanceof Mi8Entity m) {
                  for (Entity rider : m.getPassengers()) {
                     place(rider, Mi8Client.riderOrigin(m, rider, partial));
                  }
               }
            }
         }
      }
   }

   private static void place(Entity rider, Vec3 seat) {
      if (seat == null) {
         seat = BoardingClient.waiting(rider);
      }

      if (seat != null) {
         rider.setPos(seat.x(), seat.y(), seat.z());
         rider.xo = rider.xOld = seat.x();
         rider.yo = rider.yOld = seat.y();
         rider.zo = rider.zOld = seat.z();
      }
   }

   public static boolean hideShadow(Entity entity) {
      Entity root = entity.getRootVehicle();
      if (root != entity
         && (
            root instanceof ru.front.field.CometRig || root instanceof HumveeEntity
               || root instanceof Bmp2Entity
               || root instanceof Su25Entity
               || root instanceof Ah1zEntity
               || root instanceof Mi8Entity
               || root instanceof F16Entity
         )) {
         hiddenShadows++;
         return true;
      } else {
         return false;
      }
   }
}
