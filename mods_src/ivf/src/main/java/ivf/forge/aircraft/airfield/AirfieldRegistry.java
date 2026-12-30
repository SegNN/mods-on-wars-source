package ivf.forge.aircraft.airfield;

import ivf.forge.vehicle.VehicleRegistry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class AirfieldRegistry {
   private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "ivf");
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "ivf");
   public static final RegistryObject<Block> WINDSOCK = BLOCKS.register(
      "airfield_windsock",
      () -> new WindsockBlock(Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion())
   );
   public static final RegistryObject<Block> PAPI = BLOCKS.register("airfield_papi", () -> new PapiBlock(metal(7)));
   public static final RegistryObject<Block> THRESHOLD = BLOCKS.register(
      "airfield_threshold",
      () -> new ThresholdBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.0F, 3.0F).sound(SoundType.STONE).noOcclusion())
   );
   public static final RegistryObject<Block> EDGE_LIGHT = BLOCKS.register("airfield_edge_light", () -> new RunwayLightBlock(metal(9)));
   public static final RegistryObject<Block> THRESHOLD_LIGHT = BLOCKS.register("airfield_threshold_light", () -> new RunwayLightBlock.Threshold(metal(9)));
   public static final RegistryObject<BlockEntityType<WindsockBlockEntity>> WINDSOCK_ENTITY;
   public static final Key<BooleanValue> WIND_RULE;

   private static Properties metal(int light) {
      return Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> light);
   }

   private AirfieldRegistry() {
   }

   public static void register(IEventBus modBus) {
      BLOCKS.register(modBus);
      ITEMS.register(modBus);
      BLOCK_ENTITIES.register(modBus);
      AirfieldNetwork.register();
      modBus.<net.minecraftforge.event.BuildCreativeModeTabContentsEvent>addListener(event -> {
         if (event.getTabKey() == VehicleRegistry.TAB.getKey()) {
            for (RegistryObject<Block> b : List.of(WINDSOCK, PAPI, THRESHOLD, EDGE_LIGHT, THRESHOLD_LIGHT)) {
               event.accept(((Block)b.get()).asItem());
            }
         }
      });
   }

   static {
      for (RegistryObject<Block> b : List.of(WINDSOCK, PAPI, THRESHOLD, EDGE_LIGHT, THRESHOLD_LIGHT)) {
         ITEMS.register(b.getId().getPath(), () -> new BlockItem((Block)b.get(), new net.minecraft.world.item.Item.Properties()) {
            public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
               lines.add(Component.translatable("block.ivf." + b.getId().getPath() + ".help").withStyle(ChatFormatting.GRAY));
            }
         });
      }

      WINDSOCK_ENTITY = BLOCK_ENTITIES.register(
         "airfield_windsock", () -> Builder.of(WindsockBlockEntity::new, new Block[]{(Block)WINDSOCK.get()}).build(null)
      );
      WIND_RULE = GameRules.register("ivfAirfieldWind", Category.MISC, BooleanValue.create(true));
   }
}
