package ivf.forge.vehicle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class SeatBelts {
   public static final float FACTOR = 0.25F;
   private static final int COOLDOWN = 5;
   private static final Map<UUID, SeatBelts.Belt> BELTED = new HashMap<>();
   private static final Map<UUID, Long> LAST = new HashMap<>();

   private SeatBelts() {
   }

   private static int seatOf(Entity vehicle, Entity rider) {
      if (vehicle instanceof HumveeEntity h) {
         return h.seat(rider);
      } else {
         return vehicle instanceof Bmp2Entity b ? b.seat(rider) : -1;
      }
   }

   private static boolean fits(Entity vehicle, int seat) {
      return seat < 0 ? false : !(vehicle instanceof HumveeEntity h && (h.variant().bike() || h.variant().saddleSeat(seat) || h.variant().standingSeat(seat)));
   }

   public static boolean belted(Entity rider) {
      if (rider == null) {
         return false;
      } else {
         SeatBelts.Belt belt = BELTED.get(rider.getUUID());
         Entity vehicle = rider.getVehicle();
         return belt != null && vehicle != null && belt.vehicle() == vehicle.getId() && belt.seat() == seatOf(vehicle, rider);
      }
   }

   public static void toggle(ServerPlayer player) {
      if (player != null && !player.isSpectator()) {
         long now = player.level().getGameTime();
         Long last = LAST.get(player.getUUID());
         if (last == null || now - last >= 5L || now < last) {
            Entity vehicle = player.getVehicle();
            int seat = seatOf(vehicle, player);
            if (vehicle != null && seat >= 0) {
               LAST.put(player.getUUID(), now);
               if (!fits(vehicle, seat)) {
                  player.displayClientMessage(Component.translatable("message.ivf.belt_none"), true);
               } else {
                  if (belted(player)) {
                     BELTED.remove(player.getUUID());
                     player.displayClientMessage(Component.translatable("message.ivf.belt_off"), true);
                  } else {
                     BELTED.put(player.getUUID(), new SeatBelts.Belt(vehicle.getId(), seat));
                     player.displayClientMessage(Component.translatable("message.ivf.belt_on"), true);
                  }
               }
            } else {
               BELTED.remove(player.getUUID());
            }
         }
      }
   }

   public static float damage(double speed) {
      return Math.round(RiderKnockdown.damage(speed) * 0.25F * 2.0F) / 2.0F;
   }

   public static void release(Entity rider) {
      if (rider != null) {
         BELTED.remove(rider.getUUID());
      }
   }

   @SubscribeEvent
   public static void loggedOut(PlayerLoggedOutEvent event) {
      BELTED.remove(event.getEntity().getUUID());
      LAST.remove(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent event) {
      BELTED.clear();
      LAST.clear();
   }

   private record Belt(int vehicle, int seat) {
   }
}
