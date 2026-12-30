package ivf.forge.aircraft;

import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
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

public final class Su25Registry {
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   public static final RegistryObject<EntityType<Su25Entity>> SU25 = ENTITIES.register(
      "su25", () -> Builder.of(Su25Entity::new, MobCategory.MISC).sized(4.0F, 3.0F).clientTrackingRange(32).updateInterval(1).build("ivf:su25")
   );
   public static final RegistryObject<Item> SU25_ITEM = ITEMS.register(
      "su25",
      () -> new Item(new Properties().stacksTo(1)) {
         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.ivf.su25.help").withStyle(ChatFormatting.GRAY));
         }

         public InteractionResult useOn(UseOnContext c) {
            if (!c.getLevel().isClientSide) {
               BlockPos p = c.getClickedPos().relative(c.getClickedFace());
               Su25Entity e = Su25Entity.spawn(
                  c.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, c.getRotation(), c.getItemInHand().getTagElement("IvfPacked")
               );
               if (e == null) {
                  return InteractionResult.FAIL;
               }

               Preflight.parkFromItem(e);
               if (c.getPlayer() != null && !c.getPlayer().getAbilities().instabuild) {
                  c.getItemInHand().shrink(1);
               }
            }

            return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
         }
      }
   );

   private Su25Registry() {
   }

   public static void register(IEventBus modBus) {
      ENTITIES.register(modBus);
      ITEMS.register(modBus);
      Su25Network.register();
      AircraftWeaponNetwork.register();
      Su25Escape.register(modBus);
      modBus.<net.minecraftforge.event.BuildCreativeModeTabContentsEvent>addListener(event -> {
         if (event.getTabKey() == VehicleRegistry.TAB.getKey()) {
            event.accept((ItemLike)SU25_ITEM.get());
         }
      });
   }
}
