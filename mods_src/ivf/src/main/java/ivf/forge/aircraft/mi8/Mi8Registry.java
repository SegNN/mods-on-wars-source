package ivf.forge.aircraft.mi8;

import ivf.aircraft.mi8.Mi8Variant;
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

public final class Mi8Registry {
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   public static final RegistryObject<EntityType<Mi8Entity>> MI8 = ENTITIES.register(
      "mi8", () -> Builder.of(Mi8Entity::new, MobCategory.MISC).sized(3.5F, 3.5F).clientTrackingRange(32).updateInterval(1).build("ivf:mi8")
   );
   public static final RegistryObject<Item> MI8_ITEM = ITEMS.register("mi8", () -> new Mi8Registry.SpawnItem(Mi8Variant.AMT, "item.ivf.mi8.help"));
   public static final RegistryObject<Item> MI8AMTSH_ITEM = ITEMS.register(
      "mi8amtsh", () -> new Mi8Registry.SpawnItem(Mi8Variant.AMTSH, "item.ivf.mi8amtsh.help")
   );

   private Mi8Registry() {
   }

   public static void register(IEventBus modBus) {
      ENTITIES.register(modBus);
      ITEMS.register(modBus);
      Mi8Network.register();
      modBus.<net.minecraftforge.event.BuildCreativeModeTabContentsEvent>addListener(event -> {
         if (event.getTabKey() == VehicleRegistry.TAB.getKey()) {
            event.accept((ItemLike)MI8_ITEM.get());
            event.accept((ItemLike)MI8AMTSH_ITEM.get());
         }
      });
   }

   private static final class SpawnItem extends Item {
      private final Mi8Variant variant;
      private final String help;

      SpawnItem(Mi8Variant variant, String help) {
         super(new Properties().stacksTo(1));
         this.variant = variant;
         this.help = help;
      }

      public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
         lines.add(Component.translatable(this.help).withStyle(ChatFormatting.GRAY));
      }

      public InteractionResult useOn(UseOnContext c) {
         if (!c.getLevel().isClientSide) {
            BlockPos p = c.getClickedPos().relative(c.getClickedFace());
            Mi8Entity e = Mi8Entity.spawn(
               c.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, c.getRotation(), c.getItemInHand().getTagElement("IvfPacked"), this.variant
            );
            if (e == null) {
               return InteractionResult.FAIL;
            }

            if (c.getPlayer() != null && !c.getPlayer().getAbilities().instabuild) {
               c.getItemInHand().shrink(1);
            }
         }

         return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
      }
   }
}
