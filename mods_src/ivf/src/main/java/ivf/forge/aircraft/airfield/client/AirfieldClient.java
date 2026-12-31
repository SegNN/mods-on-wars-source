package ivf.forge.aircraft.airfield.client;

import ivf.forge.aircraft.airfield.AirfieldRegistry;
import ivf.forge.aircraft.airfield.AirfieldSites;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AirfieldClient {
   private AirfieldClient() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         CockpitWeather.update();
         CockpitRain.tick();
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         CockpitWeather.update();
      }
   }

   @SubscribeEvent
   public static void stage(RenderLevelStageEvent event) {
      AirfieldLights.stage(event);
      CockpitRain.stage(event);
   }

   @SubscribeEvent
   public static void out(LoggingOut event) {
      AirfieldSites.Known.SITES.clear();
      AirfieldSites.Known.revision++;
      CockpitRain.clear();
      VehicleWeather.clear();
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      private Setup() {
      }

      @SubscribeEvent
      public static void renderers(RegisterRenderers event) {
         event.registerBlockEntityRenderer((BlockEntityType)AirfieldRegistry.WINDSOCK_ENTITY.get(), WindsockRenderer::new);
      }

      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         event.enqueueWork(CockpitGlazing::registerTypes);
      }
   }
}
