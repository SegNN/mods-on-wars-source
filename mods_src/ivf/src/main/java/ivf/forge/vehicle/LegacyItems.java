package ivf.forge.vehicle;

import ivf.humvee.VehicleCatalog;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.ForgeRegistries.Keys;
import net.minecraftforge.registries.MissingMappingsEvent.Mapping;

@EventBusSubscriber(
   modid = "ivf"
)
public final class LegacyItems {
   private LegacyItems() {
   }

   @SubscribeEvent
   public static void remap(MissingMappingsEvent event) {
      if (Keys.ITEMS.equals(event.getKey())) {
         for (Mapping<Item> mapping : event.getMappings(Keys.ITEMS, "ivf")) {
            VehicleCatalog.legacyItemVariant(mapping.getKey().getPath()).ifPresent(variant -> mapping.remap(VehicleRegistry.vehicleItem(variant)));
         }
      }
   }
}
