package ivf.forge.client.cage;

import ivf.forge.vehicle.CageNetwork;
import ivf.forge.vehicle.VehicleCages;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class CageClient {
   private CageClient() {
   }

   static void sync(CageNetwork.Sync s) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         if (level.getEntity(s.entity()) instanceof VehicleCages.Carrier c) {
            c.cages().replace(s.panels());
         }
      }
   }

   static void open(CageNetwork.Open o) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Entity e = mc.level.getEntity(o.entity());
         if (e instanceof VehicleCages.Carrier c) {
            c.cages().replace(o.panels());
            mc.setScreen(new CageScreen(e, c.cages().panels(), mc.screen));
         }
      }
   }

   static List<VehicleCages.Panel> preview(Entity e, List<VehicleCages.Panel> own) {
      return Minecraft.getInstance().screen instanceof CageScreen s && s.vehicle() == e ? s.working() : own;
   }

   static int chosen(Entity e) {
      return Minecraft.getInstance().screen instanceof CageScreen s && s.vehicle() == e ? s.selected() : -1;
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      static void setup(FMLClientSetupEvent e) {
         CageNetwork.syncReceiver = CageClient::sync;
         CageNetwork.openReceiver = CageClient::open;
      }
   }
}
