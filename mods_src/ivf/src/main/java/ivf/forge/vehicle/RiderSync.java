package ivf.forge.vehicle;

import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

final class RiderSync {
   private RiderSync() {
   }

   static void boarded(Entity vehicle, Entity rider) {
      if (rider instanceof ServerPlayer player
         && !vehicle.level().isClientSide
         && player.connection != null
         && player.level() == vehicle.level()
         && vehicle.hasPassenger(player)) {
         player.connection.send(new ClientboundSetPassengersPacket(vehicle));
      }
   }
}
