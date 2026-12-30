package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.frame.AnimationState;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftNetwork;
import ivf.forge.client.SeatKeyMapping;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AircraftClient {
   private static final RenderAssembly.LocalPose IN_PLACE = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
   private static final RenderAssembly.LocalPose HIDDEN = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY, false);
   private static final Map<Integer, AircraftNetwork.Animations> PENDING = new LinkedHashMap<>();
   public static final IKeyConflictContext SHARED = AircraftClient.Context.SEATED;
   public static final KeyMapping CANOPY = new SeatKeyMapping(
      "key.ivf_aircraft.canopy", AircraftClient.Context.SEATED, Type.KEYSYM, 79, "key.categories.ivf_aircraft"
   );

   private AircraftClient() {
   }

   private static void receive(AircraftNetwork.Animations state) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (mc.level.getEntity(state.entity()) instanceof AircraftEntity e) {
            e.animations().restore(state.targets(), state.gone(), state.amounts());
         } else {
            PENDING.put(state.entity(), state);

            while (PENDING.size() > 16) {
               PENDING.remove(PENDING.keySet().iterator().next());
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            PENDING.clear();
         } else {
            while (CANOPY.consumeClick()) {
               if (mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof AircraftEntity e) {
                  AircraftNetwork.CHANNEL.sendToServer(new AircraftNetwork.Canopy(e.getId()));
               }
            }

            Iterator<Entry<Integer, AircraftNetwork.Animations>> it = PENDING.entrySet().iterator();

            while (it.hasNext()) {
               AircraftNetwork.Animations s = it.next().getValue();
               if (mc.level.getEntity(s.entity()) instanceof AircraftEntity e) {
                  e.animations().restore(s.targets(), s.gone(), s.amounts());
                  it.remove();
               }
            }
         }
      }
   }

   public static RenderAssembly.LocalPose pose(AircraftEntity entity, String object) {
      AnimationState a = entity.animations();
      int i = a.index(object);
      if (i < 0) {
         return IN_PLACE;
      } else if (a.gone(i)) {
         return HIDDEN;
      } else {
         AnimatedObject.Placement placement = a.objects().get(i).at(a.amount(i, Minecraft.getInstance().getFrameTime()));
         return placement == AnimatedObject.Placement.SHUT ? IN_PLACE : new RenderAssembly.LocalPose(placement.offset(), placement.rotation());
      }
   }

   static enum Context implements IKeyConflictContext {
      SEATED;

      public boolean isActive() {
         Minecraft mc = Minecraft.getInstance();
         return mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof AircraftEntity;
      }

      public boolean conflicts(IKeyConflictContext other) {
         return other == this || other instanceof AircraftClient.TypeContext;
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      static void setup(FMLClientSetupEvent event) {
         AircraftNetwork.clientReceiver = AircraftClient::receive;
         AircraftNetwork.scrapeReceiver = AircraftScrapeEffects::receive;
      }

      @SubscribeEvent
      static void keys(RegisterKeyMappingsEvent event) {
         event.register(AircraftClient.CANOPY);
      }
   }

   public interface TypeContext extends IKeyConflictContext {
      default boolean conflicts(IKeyConflictContext other) {
         return other == this || other == AircraftClient.SHARED;
      }
   }
}
