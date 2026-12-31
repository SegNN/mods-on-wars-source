package ru.frontpole.salut;

import com.mojang.logging.LogUtils;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import ru.frontpole.salut.client.ClientInit;

@Mod("fpsalut")
public final class Salut {
   public static final String ID = "fpsalut";
   public static final Logger LOG = LogUtils.getLogger();
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "fpsalut");
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "fpsalut");
   private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "fpsalut");
   private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "fpsalut");
   public static final Map<Kind, RegistryObject<Item>> ITEM = new EnumMap<>(Kind.class);
   public static final RegistryObject<EntityType<DeviceEntity>> DEVICE = ENTITIES.register(
      "device", () -> Builder.of(DeviceEntity::new, MobCategory.MISC).sized(0.75F, 0.9F).clientTrackingRange(6).updateInterval(3).build("device")
   );
   public static final RegistryObject<EntityType<StashEntity>> STASH = ENTITIES.register(
      "stash", () -> Builder.of(StashEntity::new, MobCategory.MISC).sized(1.0F, 0.8F).clientTrackingRange(4).updateInterval(20).noSave().build("stash")
   );

   public static SoundEvent sound(String id) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("fpsalut", id));
   }

   public Salut() {
      IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
      ITEMS.register(bus);
      ENTITIES.register(bus);
      SOUNDS.register(bus);
      TABS.register(bus);
      Net.init();
      MinecraftForge.EVENT_BUS.register(Server.class);
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientInit.init(bus));
   }

   static {
      for (Kind k : Kind.values()) {
         ITEM.put(k, ITEMS.register(k.id, () -> new SalutItem(k)));
      }

      for (String s : new String[]{"petard", "grom", "tsar", "lift", "lift_big", "burst", "burst_big", "crackle", "whistle", "fountain", "fuse", "star"}) {
         SOUNDS.register(s, () -> SoundEvent.createFixedRangeEvent(new ResourceLocation("fpsalut", s), 1024.0F));
      }

      TABS.register(
         "tab",
         () -> CreativeModeTab.builder()
               .title(Component.literal("Фейерверки"))
               .icon(() -> new ItemStack((ItemLike)ITEM.get(Kind.BAT).get()))
               .displayItems((p, out) -> {
                  for (Kind k : Kind.values()) {
                     out.accept((ItemLike)ITEM.get(k).get());
                  }
               })
               .build()
      );
   }
}
