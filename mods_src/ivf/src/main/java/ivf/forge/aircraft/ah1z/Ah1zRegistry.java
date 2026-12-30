package ivf.forge.aircraft.ah1z;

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

public final class Ah1zRegistry {
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   public static final RegistryObject<Item> GUN_BELT = ITEMS.register("ah1z_20mm_belt", () -> new Item(new Properties().stacksTo(8)));
   public static final RegistryObject<EntityType<Ah1zEntity>> AH1Z = ENTITIES.register(
      "ah1z", () -> Builder.of(Ah1zEntity::new, MobCategory.MISC).sized(3.0F, 3.0F).clientTrackingRange(32).updateInterval(1).build("ivf:ah1z")
   );
   public static final RegistryObject<Item> AH1Z_ITEM = ITEMS.register(
      "ah1z",
      () -> new Item(new Properties().stacksTo(1)) {
         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.ivf.ah1z.help").withStyle(ChatFormatting.GRAY));
         }

         public InteractionResult useOn(UseOnContext c) {
            if (!c.getLevel().isClientSide) {
               BlockPos p = c.getClickedPos().relative(c.getClickedFace());
               Ah1zEntity e = Ah1zEntity.spawn(
                  c.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, c.getRotation(), c.getItemInHand().getTagElement("IvfPacked")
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
   );

   private Ah1zRegistry() {
   }

   public static void register(IEventBus modBus) {
      ENTITIES.register(modBus);
      ITEMS.register(modBus);
      Ah1zNetwork.register();
      Ah1zWeaponNetwork.register();
      modBus.<net.minecraftforge.event.BuildCreativeModeTabContentsEvent>addListener(event -> {
         if (event.getTabKey() == VehicleRegistry.TAB.getKey()) {
            event.accept((ItemLike)AH1Z_ITEM.get());
            event.accept((ItemLike)GUN_BELT.get());
         }
      });
   }
}
