package ivf.forge.launcher;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class LauncherRegistry {
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "ivf");
   public static final Map<LauncherSpec, RegistryObject<Item>> LAUNCHERS = new EnumMap<>(LauncherSpec.class);
   public static final Map<LauncherSpec.Ammo, RegistryObject<Item>> AMMO = new EnumMap<>(LauncherSpec.Ammo.class);
   public static final RegistryObject<EntityType<RocketEntity>> ROCKET;
   public static final RegistryObject<Item> ZU23;
   public static final RegistryObject<Item> SEEKER_BATTERY;
   public static final RegistryObject<Item> ZU23_BOX;
   public static final RegistryObject<EntityType<Zu23Entity>> ZU23_ENTITY;
   public static final RegistryObject<EntityType<ShellEntity>> SHELL;
   public static final RegistryObject<EntityType<TowedGunEntity>> TOW_M220_ENTITY;
   public static final RegistryObject<EntityType<TowedGunEntity>> MORTAR_2B14_ENTITY;
   public static final RegistryObject<EntityType<TowedGunEntity>> MORTAR_2B11_ENTITY;
   public static final RegistryObject<Item> TOW_M220;
   public static final RegistryObject<Item> MORTAR_2B14;
   public static final RegistryObject<Item> MORTAR_2B11;
   public static final RegistryObject<Item> MORTAR_82_BOMB;
   public static final RegistryObject<Item> MORTAR_82_CRATE;
   public static final RegistryObject<Item> MORTAR_120_BOMB;
   public static final RegistryObject<SoundEvent> FIRE_RPG;
   public static final RegistryObject<SoundEvent> FIRE_RPG29;
   public static final RegistryObject<SoundEvent> FIRE_WEST;
   public static final RegistryObject<SoundEvent> FIRE_JAVELIN;
   public static final RegistryObject<SoundEvent> FIRE_SAM;
   public static final RegistryObject<SoundEvent> FIRE_FAR;
   public static final RegistryObject<SoundEvent> BOOM;
   public static final RegistryObject<SoundEvent> BOOM_FAR;
   public static final RegistryObject<SoundEvent> RELOAD;
   public static final RegistryObject<SoundEvent> EQUIP;
   public static final RegistryObject<SoundEvent> CLICK;
   public static final RegistryObject<SoundEvent> ZU23_SHOT;
   public static final RegistryObject<SoundEvent> ZU23_LAST;
   public static final RegistryObject<SoundEvent> MORTAR_DROP;

   private static RegistryObject<EntityType<TowedGunEntity>> towed(TowedGunEntity.Kind kind, float width, float height) {
      return ENTITIES.register(
         kind.id,
         () -> Builder.<TowedGunEntity>of((type, level) -> new TowedGunEntity(type, level, kind), MobCategory.MISC)
            .sized(width, height)
            .clientTrackingRange(10)
            .updateInterval(1)
            .fireImmune()
            .build("ivf:" + kind.id)
      );
   }

   private static RegistryObject<Item> named(String id, String name, Properties properties) {
      return ITEMS.register(id, () -> new Item(properties) {
         public Component getName(ItemStack stack) {
            return Component.literal(name);
         }
      });
   }

   private LauncherRegistry() {
   }

   private static RegistryObject<SoundEvent> sound(String id) {
      return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("ivf", id)));
   }

   public static void register(IEventBus bus) {
      ITEMS.register(bus);
      ENTITIES.register(bus);
      SOUNDS.register(bus);
   }

   public static List<Item> items() {
      List<Item> out = new ArrayList<>();
      LAUNCHERS.values().forEach(r -> out.add((Item)r.get()));
      AMMO.values().forEach(r -> out.add((Item)r.get()));
      out.add((Item)SEEKER_BATTERY.get());
      out.add((Item)ZU23.get());
      out.add((Item)ZU23_BOX.get());
      out.addAll(towedItems());
      return out;
   }

   public static List<Item> towedItems() {
      return List.of(
         (Item)TOW_M220.get(),
         (Item)MORTAR_2B14.get(),
         (Item)MORTAR_82_BOMB.get(),
         (Item)MORTAR_82_CRATE.get(),
         (Item)MORTAR_2B11.get(),
         (Item)MORTAR_120_BOMB.get()
      );
   }

   public static LauncherItem launcher(LauncherSpec spec) {
      return (LauncherItem)LAUNCHERS.get(spec).get();
   }

   public static Item ammo(LauncherSpec.Ammo a) {
      return (Item)AMMO.get(a).get();
   }

   public static SoundEvent fireSound(LauncherSpec spec) {
      return switch (spec.fire) {
         case RPG -> (SoundEvent)FIRE_RPG.get();
         case RPG29 -> (SoundEvent)FIRE_RPG29.get();
         case WEST -> (SoundEvent)FIRE_WEST.get();
         case JAVELIN -> (SoundEvent)FIRE_JAVELIN.get();
         case SAM -> (SoundEvent)FIRE_SAM.get();
      };
   }

   static {
      for (LauncherSpec s : LauncherSpec.values()) {
         LAUNCHERS.put(s, ITEMS.register(s.id, () -> new LauncherItem(s)));
      }

      for (LauncherSpec.Ammo a : LauncherSpec.Ammo.values()) {
         AMMO.put(a, ITEMS.register(a.id, () -> new LauncherItem.AmmoItem(a)));
      }

      ROCKET = ENTITIES.register(
         "launcher_rocket",
         () -> Builder.of(RocketEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(16)
            .updateInterval(1)
            .setShouldReceiveVelocityUpdates(true)
            .fireImmune()
            .build("ivf:launcher_rocket")
      );
      ZU23 = ITEMS.register("zu23", Zu23Item::new);
      SEEKER_BATTERY = ITEMS.register("seeker_battery", LauncherItem.BatteryItem::new);
      ZU23_BOX = ITEMS.register("zu23_box", () -> new Item(new Properties().stacksTo(8)) {
         public Component getName(ItemStack stack) {
            return Component.literal("Короб 23 мм (50 ОФЗ/БЗТ)");
         }
      });
      ZU23_ENTITY = ENTITIES.register(
         "zu23", () -> Builder.of(Zu23Entity::new, MobCategory.MISC).sized(2.2F, 1.5F).clientTrackingRange(10).updateInterval(1).fireImmune().build("ivf:zu23")
      );
      SHELL = ENTITIES.register(
         "zu23_shell",
         () -> Builder.of(ShellEntity::new, MobCategory.MISC)
            .sized(0.1F, 0.1F)
            .clientTrackingRange(16)
            .updateInterval(2)
            .setShouldReceiveVelocityUpdates(false)
            .fireImmune()
            .build("ivf:zu23_shell")
      );
      TOW_M220_ENTITY = towed(TowedGunEntity.Kind.TOW, 1.0F, 1.3F);
      MORTAR_2B14_ENTITY = towed(TowedGunEntity.Kind.MORTAR_82, 1.0F, 1.6F);
      MORTAR_2B11_ENTITY = towed(TowedGunEntity.Kind.MORTAR_120, 1.3F, 1.8F);
      TOW_M220 = ITEMS.register("tow_m220", () -> new TowedGunItem(TowedGunEntity.Kind.TOW, TOW_M220_ENTITY));
      MORTAR_2B14 = ITEMS.register("mortar_2b14", () -> new TowedGunItem(TowedGunEntity.Kind.MORTAR_82, MORTAR_2B14_ENTITY));
      MORTAR_2B11 = ITEMS.register("mortar_2b11", () -> new TowedGunItem(TowedGunEntity.Kind.MORTAR_120, MORTAR_2B11_ENTITY));
      MORTAR_82_BOMB = named("mortar_82_bomb", "Мина 82 мм О-832ДУ", new Properties().stacksTo(16));
      MORTAR_82_CRATE = named("mortar_82_crate", "Ящик мин 82 мм (10 шт.)", new Properties().durability(10));
      MORTAR_120_BOMB = named("mortar_120_bomb", "Мина 120 мм ОФ-843Б", new Properties().stacksTo(8));
      FIRE_RPG = sound("launcher.fire_rpg");
      FIRE_RPG29 = sound("launcher.fire_rpg29");
      FIRE_WEST = sound("launcher.fire_west");
      FIRE_JAVELIN = sound("launcher.fire_javelin");
      FIRE_SAM = sound("launcher.fire_sam");
      FIRE_FAR = sound("launcher.fire_far");
      BOOM = sound("launcher.boom");
      BOOM_FAR = sound("launcher.boom_far");
      RELOAD = sound("launcher.reload");
      EQUIP = sound("launcher.equip");
      CLICK = sound("launcher.click");
      ZU23_SHOT = sound("zu23.shot");
      ZU23_LAST = sound("zu23.last");
      MORTAR_DROP = sound("mortar.drop");
   }
}
