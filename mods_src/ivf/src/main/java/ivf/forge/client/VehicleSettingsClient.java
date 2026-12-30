package ivf.forge.client;

import ivf.forge.vehicle.TrackMode;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class VehicleSettingsClient {
   private VehicleSettingsClient() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      VehicleNetwork.settingsReceiver = VehicleSettingsClient::receive;
   }

   private static void receive(VehicleNetwork.Settings settings) {
      Minecraft mc = Minecraft.getInstance();
      VehicleMode mode = VehicleMode.ofIndex(settings.mode());
      TrackMode tracks = TrackMode.ofIndex(settings.tracks());
      if (mc.screen instanceof VehicleSettingsScreen open) {
         open.update(mode, tracks, settings.canEdit());
      } else if (settings.open()) {
         mc.setScreen(new VehicleSettingsScreen(mode, tracks, settings.canEdit()));
      }
   }
}
