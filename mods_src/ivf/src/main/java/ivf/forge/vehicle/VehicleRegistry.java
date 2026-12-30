package ivf.forge.vehicle;

import ivf.forge.launcher.LauncherItem;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.wreck.VehicleWrecks;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.ImpactFx;
import ivf.humvee.VehicleKit;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.Fuel;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class VehicleRegistry {
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "ivf");
   private static final Map<HumveeVariant, RegistryObject<Item>> VEHICLE_ITEMS = new LinkedHashMap<>();
   public static final RegistryObject<EntityType<HumveeEntity>> HUMVEE = ENTITIES.register(
      "humvee", () -> Builder.of(HumveeEntity::new, MobCategory.MISC).sized(3.0F, 2.3F).clientTrackingRange(12).updateInterval(1).build("ivf:humvee")
   );
   public static final RegistryObject<EntityType<Bmp2Entity>> BMP2 = ENTITIES.register(
      "bmp2", () -> Builder.<Bmp2Entity>of(Bmp2Entity::new, MobCategory.MISC).sized(3.8F, 2.8F).clientTrackingRange(12).updateInterval(1).build("ivf:bmp2")
   );
   public static final RegistryObject<Item> BMP2_ITEM = ITEMS.register("bmp2", () -> trackedVehicleItem(TrackedSpec.BMP2));
   private static final Map<TrackedSpec, RegistryObject<EntityType<Bmp2Entity>>> TRACKED_TYPES = new LinkedHashMap<>();
   private static final Map<TrackedSpec, RegistryObject<Item>> TRACKED_ITEMS = new LinkedHashMap<>();
   public static final RegistryObject<Item> HUMVEE_ITEM;
   public static final TagKey<Item> WRENCHES;
   public static final RegistryObject<Item> WRENCH;
   public static final RegistryObject<Item> MARKING_KIT;
   public static final RegistryObject<Item> CAGE_KIT;
   public static final RegistryObject<Item> TOW_ROPE;
   public static final RegistryObject<Item> PAINT_GUN;
   private static final Map<VehicleKit, RegistryObject<Item>> KIT_ITEMS;
   public static final RegistryObject<Item> WELDER;
   public static final RegistryObject<Item> JERRYCAN;
   public static final RegistryObject<SoundEvent> START;
   public static final RegistryObject<SoundEvent> STOP;
   public static final RegistryObject<SoundEvent> IDLE;
   public static final RegistryObject<SoundEvent> DOOR_OPEN;
   public static final RegistryObject<SoundEvent> DOOR_CLOSE;
   public static final List<RegistryObject<SoundEvent>> BIKE_SOUNDS;
   public static final Map<ImpactFx.Voice, RegistryObject<SoundEvent>> IMPACT_SOUNDS;
   private static final DeferredRegister<CreativeModeTab> TABS;
   public static final RegistryObject<CreativeModeTab> TAB;

   public static EntityType<Bmp2Entity> tracked(TrackedSpec spec) {
      RegistryObject<EntityType<Bmp2Entity>> type = TRACKED_TYPES.get(spec);
      if (type == null) {
         throw new IllegalArgumentException("No entity type for " + spec);
      } else {
         return (EntityType<Bmp2Entity>)type.get();
      }
   }

   public static Map<TrackedSpec, RegistryObject<EntityType<Bmp2Entity>>> trackedTypes() {
      return Collections.unmodifiableMap(TRACKED_TYPES);
   }

   public static Item trackedItem(TrackedSpec spec) {
      RegistryObject<Item> item = TRACKED_ITEMS.get(spec);
      if (item == null) {
         throw new IllegalArgumentException("No item for " + spec);
      } else {
         return (Item)item.get();
      }
   }

   private static Item trackedVehicleItem(final TrackedSpec spec) {
      return new Item(new Properties().stacksTo(1)) {
         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.ivf.bmp2.help").withStyle(ChatFormatting.GRAY));
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains("IvfBmp2Ammunition")) {
               lines.add(Component.translatable("item.ivf.bmp2.ammunition", new Object[]{tag.getInt("IvfBmp2Ammunition")}).withStyle(ChatFormatting.GRAY));
            }

            if (tag != null && tag.contains("IvfPaint")) {
               lines.add(
                  Component.translatable(
                        "message.ivf.paint_line", new Object[]{Component.translatable("paint.ivf." + VehicleCustomization.paintOf(spec.paintFamily(), tag).id())}
                     )
                     .withStyle(ChatFormatting.GRAY)
               );
            }

            if (tag != null && tag.getInt("IvfBmp2DamageMask") != 0) {
               lines.add(Component.translatable("item.ivf.bmp2.damaged").withStyle(ChatFormatting.RED));
            }
         }

         public InteractionResult useOn(UseOnContext c) {
            if (!c.getLevel().isClientSide) {
               BlockPos p = c.getClickedPos().relative(c.getClickedFace());
               Bmp2Entity e = Bmp2Entity.spawn(c.getLevel(), p.getX() + 0.5, p.getY() + 0.05, p.getZ() + 0.5, c.getRotation(), spec);
               if (e == null) {
                  return InteractionResult.FAIL;
               }

               e.restoreStored(c.getItemInHand().getTag());
               if (c.getPlayer() != null && !c.getPlayer().getAbilities().instabuild) {
                  c.getItemInHand().shrink(1);
               }
            }

            return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
         }
      };
   }

   private static RegistryObject<Item> registerVehicle(HumveeVariant variant) {
      RegistryObject<Item> registered = ITEMS.register(
         variant.id(),
         () -> new Item(new Properties().stacksTo(1)) {
            public Component getName(ItemStack stack) {
               return Component.translatable("item.ivf." + variant.id());
            }

            public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
               HumveeLivery paint = VehicleCustomization.paintOf(variant.family(), stack.getTag());
               lines.add(
                  Component.translatable("message.ivf.paint_line", new Object[]{Component.translatable("paint.ivf." + paint.id())}).withStyle(ChatFormatting.GRAY)
               );

               for (VehicleKit kit : VehicleCustomization.kitsOf(variant.family(), stack.getTag())) {
                  lines.add(
                     Component.translatable("message.ivf.kit_line", new Object[]{Component.translatable("kit.ivf." + kit.id())}).withStyle(ChatFormatting.GRAY)
                  );
               }
            }

            public InteractionResult useOn(UseOnContext c) {
               if (!c.getLevel().isClientSide()) {
                  BlockPos p = c.getClickedPos().relative(c.getClickedFace());
                  HumveeEntity entity = HumveeEntity.spawn(
                     c.getLevel(),
                     p.getX() + 0.5,
                     p.getY() + Math.max(0.25, variant.rootGround() + 0.1),
                     p.getZ() + 0.5,
                     c.getRotation(),
                     variant,
                     VehicleCustomization.paintOf(variant.family(), c.getItemInHand().getTag())
                  );
                  if (entity == null) {
                     return InteractionResult.FAIL;
                  }

                  entity.restoreStoredEquipment(c.getItemInHand());
                  if (c.getPlayer() != null && !c.getPlayer().getAbilities().instabuild) {
                     c.getItemInHand().shrink(1);
                  }
               }

               return InteractionResult.sidedSuccess(c.getLevel().isClientSide());
            }
         }
      );
      VEHICLE_ITEMS.put(variant, registered);
      return registered;
   }

   public static Item vehicleItem(HumveeVariant variant, HumveeLivery livery) {
      return vehicleItem(variant);
   }

   public static Item vehicleItem(HumveeVariant variant) {
      return (Item)Objects.requireNonNull(VEHICLE_ITEMS.get(variant), "Vehicle item").get();
   }

   public static boolean isWrench(ItemStack stack) {
      return stack.is((Item)WRENCH.get()) || stack.is(WRENCHES);
   }

   public static boolean isMarkingKit(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.is((Item)MARKING_KIT.get());
   }

   public static boolean isCageKit(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.is((Item)CAGE_KIT.get());
   }

   public static boolean isTowRope(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.is((Item)TOW_ROPE.get());
   }

   private static Component kitVehicleName(String key) {
      Optional<TrackedSpec> tracked = TrackedSpec.byModelId(key);
      if (tracked.isPresent()) {
         return Component.translatable("item.ivf." + tracked.get().itemId());
      } else {
         for (HumveeVariant variant : HumveeVariant.values()) {
            if (variant.family().equals(key)) {
               return Component.translatable("item.ivf." + variant.id());
            }
         }

         return null;
      }
   }

   public static Item kitItem(VehicleKit kit) {
      return (Item)Objects.requireNonNull(KIT_ITEMS.get(kit), "Kit item").get();
   }

   private VehicleRegistry() {
   }

   private static Map<ImpactFx.Voice, RegistryObject<SoundEvent>> impactSounds() {
      EnumMap<ImpactFx.Voice, RegistryObject<SoundEvent>> map = new EnumMap<>(ImpactFx.Voice.class);

      for (ImpactFx.Voice voice : ImpactFx.Voice.values()) {
         map.put(voice, sound("impact." + voice.name().toLowerCase(Locale.ROOT)));
      }

      return Collections.unmodifiableMap(map);
   }

   private static RegistryObject<SoundEvent> sound(String name) {
      return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("ivf", name)));
   }

   public static void register(IEventBus bus) {
      ENTITIES.register(bus);
      ITEMS.register(bus);
      SOUNDS.register(bus);
      TABS.register(bus);
      VehicleWrecks.register(bus);
   }

   static {
      TRACKED_TYPES.put(TrackedSpec.BMP2, BMP2);
      TRACKED_ITEMS.put(TrackedSpec.BMP2, BMP2_ITEM);

      for (TrackedSpec spec : TrackedSpec.all()) {
         if (spec != TrackedSpec.BMP2) {
            double[] size = spec.size();
            float width = (float)Math.min(4.5, size[0]);
            float height = (float)Math.min(3.2, size[1]);
            TRACKED_TYPES.put(
               spec,
               ENTITIES.register(
                  spec.entityId(),
                  () -> Builder.<Bmp2Entity>of((type, level) -> new Bmp2Entity(type, level, spec), MobCategory.MISC)
                     .sized(width, height)
                     .clientTrackingRange(12)
                     .updateInterval(1)
                     .build("ivf:" + spec.entityId())
               )
            );
            TRACKED_ITEMS.put(spec, ITEMS.register(spec.itemId(), () -> trackedVehicleItem(spec)));
         }
      }

      HUMVEE_ITEM = registerVehicle(HumveeVariant.M1167);

      for (HumveeVariant variant : HumveeVariant.values()) {
         if (variant != HumveeVariant.M1167) {
            registerVehicle(variant);
         }
      }

      WRENCHES = TagKey.create(Registries.ITEM, new ResourceLocation("ivf", "wrenches"));
      WRENCH = ITEMS.register("wrench", () -> new Item(new Properties().stacksTo(1)) {
         public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer server) {
               VehicleSettingsService.open(server);
            }

            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
         }

         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.ivf.wrench.help"));
         }
      });
      MARKING_KIT = ITEMS.register("marking_kit", () -> new Item(new Properties().stacksTo(1)) {
         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tooltip.ivf.marking_kit").withStyle(ChatFormatting.GRAY));
         }
      });
      CAGE_KIT = ITEMS.register("cage_kit", () -> new Item(new Properties().stacksTo(1)) {
         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tooltip.ivf.cage_kit").withStyle(ChatFormatting.GRAY));
         }
      });
      TOW_ROPE = ITEMS.register("tow_rope", () -> new TowRopeItem(new Properties().stacksTo(8)));
      PAINT_GUN = ITEMS.register("paint_gun", () -> new Item(new Properties().stacksTo(1)) {
         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.ivf.paint_gun.help").withStyle(ChatFormatting.GRAY));
         }
      });
      KIT_ITEMS = new LinkedHashMap<>();

      for (VehicleKit kit : VehicleKit.values()) {
         KIT_ITEMS.put(
            kit,
            ITEMS.register(
               "kit_" + kit.id(),
               () -> new Item(new Properties().stacksTo(16)) {
                  public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
                     lines.add(Component.translatable("item.ivf.kit.help").withStyle(ChatFormatting.GRAY));
                     MutableComponent names = Component.empty();
                     boolean first = true;

                     for (String key : kit.vehicles()) {
                        Component name = VehicleRegistry.kitVehicleName(key);
                        if (name != null) {
                           if (!first) {
                              names.append(", ");
                           }

                           names.append(name);
                           first = false;
                        }
                     }

                     lines.add(Component.translatable("item.ivf.kit.fits", new Object[]{names}).withStyle(ChatFormatting.GRAY));
                     VehicleKit.Protection p = kit.protection();
                     if (p.layer()) {
                        lines.add(
                           Component.translatable("item.ivf.kit.protection", new Object[]{Math.round((1.0 - p.blastFactor()) * 100.0)})
                              .withStyle(ChatFormatting.DARK_GREEN)
                        );
                     }
                  }
               }
            )
         );
      }

      WELDER = ITEMS.register("welder", () -> new Welder(new Properties()));
      JERRYCAN = ITEMS.register("jerrycan", () -> new Jerrycan(new Properties().stacksTo(1)));
      START = sound("humvee.start");
      STOP = sound("humvee.stop");
      IDLE = sound("humvee.idle");
      DOOR_OPEN = sound("humvee.door_open");
      DOOR_CLOSE = sound("humvee.door_close");
      BIKE_SOUNDS = List.of(
         sound("pitbike.engine_low"), sound("pitbike.engine_mid"), sound("pitbike.engine_high"), sound("pitbike.start"), sound("pitbike.stop")
      );
      IMPACT_SOUNDS = impactSounds();
      TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "ivf");
      TAB = TABS.register(
         "vehicles",
         () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ivf.vehicles"))
            .icon(() -> new ItemStack((ItemLike)HUMVEE_ITEM.get()))
            .displayItems((parameters, output) -> {
               VEHICLE_ITEMS.values().forEach(i -> output.accept((ItemLike)i.get()));
               TRACKED_ITEMS.values().forEach(i -> output.accept((ItemLike)i.get()));
               output.accept((ItemLike)WRENCH.get());
               output.accept((ItemLike)WELDER.get());
               output.accept((ItemLike)PAINT_GUN.get());
               output.accept((ItemLike)MARKING_KIT.get());
               output.accept((ItemLike)CAGE_KIT.get());
               output.accept((ItemLike)TOW_ROPE.get());
               output.accept((ItemLike)JERRYCAN.get());

               for (Fuel fuel : Fuel.values()) {
                  output.accept(Jerrycan.filled((Item)JERRYCAN.get(), fuel.id(), 20.0));
               }

               for (Item ammo : WeaponItems.ammunition()) {
                  output.accept(ammo);
               }

               KIT_ITEMS.values().forEach(i -> output.accept((ItemLike)i.get()));
               LauncherRegistry.LAUNCHERS.values().forEach(i -> output.accept(LauncherItem.loadedStack((LauncherItem)i.get())));
               LauncherRegistry.AMMO.values().forEach(i -> output.accept((ItemLike)i.get()));
               output.accept((ItemLike)LauncherRegistry.ZU23.get());
               output.accept((ItemLike)LauncherRegistry.ZU23_BOX.get());
               LauncherRegistry.towedItems().forEach(output::accept);
            })
            .build()
      );
   }
}
