package ivf.forge.client.light;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleLightsNetwork;
import ivf.humvee.light.LightMode;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class HeadlightControls {
   private static boolean migrated;
   private static LightMode pending;
   private static int pendingEntity;
   private static long pendingUntil;

   private HeadlightControls() {
   }

   private static HumveeEntity driven(Minecraft mc) {
      return mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.seat(mc.player) == 0 ? h : null;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (event.phase == Phase.START) {
         if (!migrated && mc.options != null) {
            migrateKeys(mc);
         }

         if (mc.screen == null && driven(mc) != null && LightClientSetup.LIGHTS.getKey().equals(mc.options.keyAdvancements.getKey())) {
            while (mc.options.keyAdvancements.consumeClick()) {
            }
         }
      } else {
         int presses = 0;

         while (LightClientSetup.LIGHTS.consumeClick()) {
            presses++;
         }

         HumveeEntity vehicle = driven(mc);
         if (presses != 0 && vehicle != null && mc.screen == null && mc.level != null) {
            long now = mc.level.getGameTime();
            LightMode from = pending != null && pendingEntity == vehicle.getId() && now < pendingUntil ? pending : vehicle.lightMode();
            LightMode to = from;

            for (int i = 0; i < presses; i++) {
               to = to.next();
            }

            if (to != from) {
               pending = to;
               pendingEntity = vehicle.getId();
               pendingUntil = now + 20L;
               VehicleLightsNetwork.CHANNEL.sendToServer(new VehicleLightsNetwork.Switch(vehicle.getId(), to));
               boolean running = vehicle.telemetry != null && vehicle.telemetry.running();
               if (running || !to.on()) {
                  mc.gui.setOverlayMessage(Component.translatable("message.ivf.lights_" + to.name().toLowerCase(Locale.ROOT)), false);
               }
            }
         }
      }
   }

   private static void migrateKeys(Minecraft mc) {
      migrated = true;
      KeyMapping range = null;

      for (KeyMapping mapping : mc.options.keyMappings) {
         if (mapping.getName().equals("key.ivf.range")) {
            range = mapping;
         }
      }

      if (range != null) {
         Key l = Type.KEYSYM.getOrCreate(76);
         KeyMapping lights = LightClientSetup.LIGHTS;
         if (range.getKey().equals(l) && lights.getKey().equals(l) && range.getKeyModifier() == KeyModifier.NONE && lights.getKeyModifier() == KeyModifier.NONE
            )
          {
            range.setKey(Type.KEYSYM.getOrCreate(74));
            KeyMapping.resetMapping();
            mc.options.save();
            LoggerFactory.getLogger(HeadlightControls.class)
               .info("IVF: the range switch was on L together with the new headlight key; moved to J (rebind in Controls if wanted)");
         }
      }
   }
}
