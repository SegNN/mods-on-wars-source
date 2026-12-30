package ivf.forge.aircraft.preflight;

import ivf.aircraft.preflight.CoverSpot;
import ivf.aircraft.preflight.GroundCovers;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.vehicle.VehicleRegistry;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PreflightItems {
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   public static final RegistryObject<Item> KIT = ITEMS.register("preflight_kit", PreflightItems.KitItem::new);
   public static final RegistryObject<Item> CHUTE_PACKED = ITEMS.register(
      "chute_su25_packed", () -> new PreflightItems.HelpItem(new Properties().stacksTo(1), "item.ivf.chute_su25_packed.help")
   );
   public static final RegistryObject<Item> CHUTE_LOOSE = ITEMS.register("chute_su25_loose", PreflightItems.LooseChuteItem::new);
   public static final RegistryObject<Item> KNEEBOARD = ITEMS.register(
      "preflight_kneeboard", () -> new PreflightItems.HelpItem(new Properties().stacksTo(1), "item.ivf.preflight_kneeboard.help")
   );
   public static final RegistryObject<EntityType<ChuteEntity>> CHUTE = ENTITIES.register(
      "chute_su25", () -> Builder.of(ChuteEntity::new, MobCategory.MISC).sized(3.0F, 0.3F).clientTrackingRange(10).updateInterval(20).build("ivf:chute_su25")
   );

   private PreflightItems() {
   }

   public static void register(IEventBus modBus) {
      ITEMS.register(modBus);
      ENTITIES.register(modBus);
      PreflightNetwork.register();
      modBus.<net.minecraftforge.event.BuildCreativeModeTabContentsEvent>addListener(event -> {
         if (event.getTabKey() == VehicleRegistry.TAB.getKey()) {
            event.accept((ItemLike)KIT.get());
            event.accept((ItemLike)CHUTE_PACKED.get());
            event.accept((ItemLike)CHUTE_LOOSE.get());
            event.accept((ItemLike)KNEEBOARD.get());
         }
      });
      MinecraftForge.EVENT_BUS.<net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract>addListener(event -> {
         if (event.getTarget() instanceof AircraftEntity e && event.getEntity() instanceof ServerPlayer p) {
            Preflight.tracked(e, p);
         }
      });
   }

   static class HelpItem extends Item {
      private final String help;

      HelpItem(Properties p, String help) {
         super(p);
         this.help = help;
      }

      public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
         lines.add(Component.translatable(this.help).withStyle(ChatFormatting.GRAY));
      }
   }

   public static final class KitItem extends Item {
      KitItem() {
         super(new Properties().stacksTo(1));
      }

      static List<CoverSpot> spots(PreflightState.Type type) {
         return type == PreflightState.Type.SU25 ? GroundCovers.SU25 : GroundCovers.F16;
      }

      static boolean whole(ItemStack kit) {
         return kit.getTag() == null || !kit.getTag().contains("Pieces");
      }

      static boolean fits(ItemStack kit, PreflightState.Type type) {
         return whole(kit) || kit.getTag().getString("Type").equals(type.name());
      }

      static boolean holds(ItemStack kit, int spot) {
         return whole(kit) || (kit.getTag().getLong("Pieces") >> spot & 1L) != 0L;
      }

      static void take(ItemStack kit, int spot) {
         if (!whole(kit)) {
            kit.getTag().putLong("Pieces", kit.getTag().getLong("Pieces") & ~(1L << spot));
         }
      }

      static boolean empty(ItemStack kit) {
         return !whole(kit) && kit.getTag().getLong("Pieces") == 0L;
      }

      static void add(Player player, PreflightState.Type type, int spot) {
         Inventory inv = player.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof PreflightItems.KitItem && !whole(s) && s.getTag().getString("Type").equals(type.name())) {
               s.getTag().putLong("Pieces", s.getTag().getLong("Pieces") | 1L << spot);
               return;
            }
         }

         ItemStack kit = new ItemStack((ItemLike)PreflightItems.KIT.get());
         kit.getOrCreateTag().putString("Type", type.name());
         kit.getTag().putLong("Pieces", 1L << spot);
         if (!player.getInventory().add(kit)) {
            player.drop(kit, false);
         }
      }

      public Component getName(ItemStack stack) {
         return whole(stack)
            ? Component.translatable("item.ivf.preflight_kit")
            : Component.translatable(
               "item.ivf.preflight_kit.of",
               new Object[]{Component.translatable("preflight.ivf.type." + stack.getTag().getString("Type").toLowerCase(Locale.ROOT))}
            );
      }

      public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
         if (whole(stack)) {
            lines.add(Component.translatable("item.ivf.preflight_kit.whole").withStyle(ChatFormatting.GRAY));
         } else {
            PreflightState.Type type = PreflightState.Type.valueOf(stack.getTag().getString("Type"));
            List<CoverSpot> spots = spots(type);
            long m = stack.getTag().getLong("Pieces");

            for (int i = 0; i < spots.size(); i++) {
               if ((m >> i & 1L) != 0L) {
                  CoverSpot c = spots.get(i);
                  lines.add(
                     Component.translatable("preflight.ivf.piece." + c.kind().name().toLowerCase(Locale.ROOT), new Object[]{c.index() + 1})
                        .withStyle(ChatFormatting.RED)
                  );
               }
            }
         }

         lines.add(Component.translatable("item.ivf.preflight_kit.help").withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   static final class LooseChuteItem extends PreflightItems.HelpItem {
      static final int PACK_TICKS = 100;

      LooseChuteItem() {
         super(new Properties().stacksTo(1), "item.ivf.chute_su25_loose.help");
      }

      public int getUseDuration(ItemStack stack) {
         return 100;
      }

      public UseAnim getUseAnimation(ItemStack stack) {
         return UseAnim.BOW;
      }

      public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
         player.startUsingItem(hand);
         if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("chute.ivf.packing"), true);
         }

         return InteractionResultHolder.consume(player.getItemInHand(hand));
      }

      public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
         if (!level.isClientSide && left % 20 == 0 && left > 0) {
            level.playSound(
               null,
               user.getX(),
               user.getY(),
               user.getZ(),
               SoundEvents.WOOL_PLACE,
               SoundSource.PLAYERS,
               0.6F,
               0.8F + level.random.nextFloat() * 0.3F
            );
         }
      }

      public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
         if (user instanceof Player p && !level.isClientSide) {
            p.displayClientMessage(Component.translatable("chute.ivf.packed"), true);
            Preflight.LOG.info("PREFLIGHT brake chute packed by {}", p.getGameProfile().getName());
         }

         return new ItemStack((ItemLike)PreflightItems.CHUTE_PACKED.get());
      }
   }
}
