package ivf.forge.aircraft.frame.client;

import ivf.forge.IvfClientConfig;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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
public final class AircraftKeyLayout {
   public static final int LAYOUT = 2;
   private static final Map<String, String> OLD = Map.ofEntries(
      Map.entry("key.ivf_su25.throttle_up", "key.keyboard.page.up"),
      Map.entry("key.ivf_su25.throttle_down", "key.keyboard.page.down"),
      Map.entry("key.ivf_su25.pedal_left", "key.keyboard.comma"),
      Map.entry("key.ivf_su25.pedal_right", "key.keyboard.period"),
      Map.entry("key.ivf_su25.engines", "key.keyboard.home"),
      Map.entry("key.ivf_su25.brakes", "key.keyboard.backspace"),
      Map.entry("key.ivf_su25.weapon", "key.keyboard.p"),
      Map.entry("key.ivf_su25.flares", "key.keyboard.right.control"),
      Map.entry("key.ivf_su25.eject", "key.keyboard.end"),
      Map.entry("key.ivf_su25.startup_chute", "key.keyboard.h"),
      Map.entry("key.ivf_f16.throttle_up", "key.keyboard.page.up"),
      Map.entry("key.ivf_f16.throttle_down", "key.keyboard.page.down"),
      Map.entry("key.ivf_f16.pedal_left", "key.keyboard.comma"),
      Map.entry("key.ivf_f16.pedal_right", "key.keyboard.period"),
      Map.entry("key.ivf_f16.engine", "key.keyboard.home"),
      Map.entry("key.ivf_f16.brakes", "key.keyboard.backspace"),
      Map.entry("key.ivf_f16.eject", "key.keyboard.end"),
      Map.entry("key.ivf_f16.weapon", "key.keyboard.p"),
      Map.entry("key.ivf_f16.release_mode", "key.keyboard.o"),
      Map.entry("key.ivf_f16.flares", "key.keyboard.right.control")
   );
   private static final Map<String, String> SECOND = Map.of(
      "key.ivf_f16.trim_left",
      "key.keyboard.semicolon",
      "key.ivf_f16.trim_right",
      "key.keyboard.apostrophe",
      "key.ivf_mi8.flares",
      "key.keyboard.right.control"
   );
   private static boolean done;

   private AircraftKeyLayout() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (!done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.options != null) {
            int was;
            try {
               was = (Integer)IvfClientConfig.AIRCRAFT_KEY_LAYOUT.get();
            } catch (IllegalStateException var9) {
               return;
            }

            done = true;
            if (was < 2) {
               int moved = 0;

               for (KeyMapping k : mc.options.keyMappings) {
                  String old = was < 1 ? OLD.get(k.getName()) : null;
                  if (old == null) {
                     old = SECOND.get(k.getName());
                  }

                  if (old != null && k.getKeyModifier() == KeyModifier.NONE && k.getKey().getName().equals(old) && !k.isDefault()) {
                     k.setKeyModifierAndCode(KeyModifier.NONE, k.getDefaultKey());
                     moved++;
                  }
               }

               if (moved > 0) {
                  KeyMapping.resetMapping();
                  mc.options.save();
               }

               IvfClientConfig.AIRCRAFT_KEY_LAYOUT.set(2);
               IvfClientConfig.SPEC.save();
               LoggerFactory.getLogger("ivf-aircraft").info("Aeroplane key layout {}: {} keys moved off their old defaults", 2, moved);
            }
         }
      }
   }
}
