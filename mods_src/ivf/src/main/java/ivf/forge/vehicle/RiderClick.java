package ivf.forge.vehicle;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class RiderClick {
   private RiderClick() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void interact(EntityInteract event) {
      if (!event.getLevel().isClientSide() && event.getHand() == InteractionHand.MAIN_HAND) {
         Player player = event.getEntity();
         if (event.getTarget().getVehicle() instanceof HumveeEntity vehicle && !vehicle.isRemoved() && player.getVehicle() != vehicle && !player.isSpectator()) {
            if (player.getMainHandItem().isEmpty()) {
               InteractionResult result = vehicle.clickPastRider(player);
               if (result.consumesAction()) {
                  event.setCancellationResult(result);
                  event.setCanceled(true);
               }
            }
         }
      }
   }
}
