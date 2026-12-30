package ivf.forge.aircraft.loadout;

import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.forge.vehicle.VehicleRegistry;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class LoadoutItems {
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   private static final Map<String, RegistryObject<Item>> BY_STORE = new LinkedHashMap<>();

   private LoadoutItems() {
   }

   public static Item item(StoreType type) {
      return (Item)BY_STORE.get(type.id()).get();
   }

   public static void register(IEventBus bus) {
      ITEMS.register(bus);
      bus.<net.minecraftforge.event.BuildCreativeModeTabContentsEvent>addListener(event -> {
         if (event.getTabKey().equals(VehicleRegistry.TAB.getKey())) {
            BY_STORE.values().forEach(item -> event.accept((ItemLike)item.get()));
         }
      });
      LoadoutNetwork.register();
   }

   static {
      for (StoreType type : StoreCatalog.all()) {
         BY_STORE.put(type.id(), ITEMS.register(StoreItem.id(type), () -> new StoreItem(type)));
      }

      for (StoreType type : Ah1zStores.ALL) {
         BY_STORE.put(type.id(), ITEMS.register(StoreItem.id(type), () -> new StoreItem(type)));
      }

      for (StoreType type : Mi8Stores.OWN) {
         BY_STORE.put(type.id(), ITEMS.register(StoreItem.id(type), () -> new StoreItem(type)));
      }

      for (StoreType type : F16Stores.ALL) {
         BY_STORE.put(type.id(), ITEMS.register(StoreItem.id(type), () -> new StoreItem(type)));
      }
   }
}
