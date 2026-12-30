package ivf.forge.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class KeyTap {
   private static final Map<KeyMapping, Integer> HELD = new HashMap<>();

   private KeyTap() {
   }

   public static void tap(KeyMapping k) {
      k.setDown(true);
      HELD.put(k, 3);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END && !HELD.isEmpty()) {
         Iterator<Entry<KeyMapping, Integer>> it = HELD.entrySet().iterator();

         while (it.hasNext()) {
            Entry<KeyMapping, Integer> e = it.next();
            if (e.getValue() <= 1) {
               e.getKey().setDown(false);
               it.remove();
            } else {
               e.setValue(e.getValue() - 1);
            }
         }
      }
   }
}
