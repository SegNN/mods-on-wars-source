package com.flpv.decor;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FLPVDecor {
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "flpv");
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "flpv");
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "flpv");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "flpv");
   public static final List<FLPVDecor.Offer> GOODS = new ArrayList<>();
   private static final List<RegistryObject<Item>> SHOWN = new ArrayList<>();
   public static final RegistryObject<Block> TREE_BIG = floor(
      "tree_big", "Большая ёлка", 1, 700, 4, props(MapColor.PLANT, SoundType.GRASS, 14), -2.0, 0.0, -2.0, 18.0, 32.0, 18.0
   );
   public static final RegistryObject<Block> TREE = floor(
      "tree", "Ёлка", 1, 300, 3, props(MapColor.PLANT, SoundType.GRASS, 12), 1.0, 0.0, 1.0, 15.0, 32.0, 15.0
   );
   public static final RegistryObject<Block> TREE_SMALL = floor(
      "tree_small", "Ёлочка в горшке", 1, 120, 1, props(MapColor.PLANT, SoundType.GRASS, 10), 3.0, 0.0, 3.0, 13.0, 18.0, 13.0
   );
   public static final RegistryObject<Block> GIFT_GREEN = floor(
      "gift_green", "Подарок зелёный", 1, 60, 1, props(MapColor.COLOR_GREEN, SoundType.WOOL, 0), 1.5, 0.0, 1.5, 14.5, 14.0, 14.5
   );
   public static final RegistryObject<Block> GIFT_RED = floor(
      "gift_red", "Подарок красный", 1, 45, 1, props(MapColor.COLOR_RED, SoundType.WOOL, 0), 0.5, 0.0, 2.0, 15.5, 8.5, 14.0
   );
   public static final RegistryObject<Block> GIFT_BLUE = floor(
      "gift_blue", "Подарок синий", 1, 40, 1, props(MapColor.COLOR_BLUE, SoundType.WOOL, 0), 2.5, 0.0, 2.5, 13.5, 9.5, 13.5
   );
   public static final RegistryObject<Block> GIFT_PILE = floor(
      "gift_pile", "Гора подарков", 1, 140, 1, props(MapColor.COLOR_RED, SoundType.WOOL, 0), 0.0, 0.0, 0.0, 16.0, 10.0, 16.0
   );
   public static final RegistryObject<Block> SNOWMAN = floor(
      "snowman", "Снеговик", 1, 180, 2, props(MapColor.SNOW, SoundType.SNOW, 0), 1.0, 0.0, 1.0, 15.0, 30.0, 15.0
   );
   public static final RegistryObject<Block> WREATH = wall(
      "wreath", "Новогодний венок", 1, 90, props(MapColor.PLANT, SoundType.GRASS, 8), 0.0, 0.0, 10.0, 16.0, 16.0, 16.0
   );
   public static final RegistryObject<Block> ICICLES = wall(
      "icicles", "Огни-сосульки", 4, 100, props(MapColor.ICE, SoundType.GLASS, 10), 0.0, 2.0, 14.0, 16.0, 16.0, 16.0
   );
   public static final RegistryObject<Block> GARLAND_LIGHTS = garland("garland_lights", "Гирлянда с огнями", 120, 0, 11);
   public static final RegistryObject<Block> GARLAND_STARS = garland("garland_stars", "Гирлянда со звёздами", 140, 1, 8);
   public static final RegistryObject<Block> GARLAND_TINSEL = garland("garland_tinsel", "Мишура", 80, 2, 0);
   public static final RegistryObject<Block> SWAG = item(
      "swag",
      "Ветка на окно",
      3,
      150,
      BLOCKS.register("decor_swag", () -> new SwagBlock(props(MapColor.PLANT, SoundType.GRASS, 10).noCollission(), 0.0, 5.0, 9.0, 16.0, 16.0, 16.0))
   );
   public static final RegistryObject<Block> TREE_POT = floor(
      "tree_pot", "Ёлочка в белом кашпо", 1, 140, 2, props(MapColor.PLANT, SoundType.GRASS, 10), 2.0, 0.0, 2.0, 14.0, 29.0, 14.0
   );
   public static final RegistryObject<Block> HOUSES = floor(
      "houses", "Домики со светом", 1, 160, 1, props(MapColor.SNOW, SoundType.STONE, 9), 0.0, 0.0, 4.0, 16.0, 12.0, 13.0
   );
   public static final RegistryObject<Block> CANDLE = floor(
      "candle", "Свеча в стакане", 2, 50, 1, props(MapColor.SAND, SoundType.GLASS, 11), 5.0, 0.0, 5.0, 11.0, 7.5, 11.0
   );
   public static final RegistryObject<Block> NUTCRACKER = floor(
      "nutcracker", "Щелкунчик", 1, 150, 1, props(MapColor.COLOR_RED, SoundType.WOOD, 0), 4.0, 0.0, 5.0, 12.0, 21.0, 11.0
   );
   public static final RegistryObject<Block> BERRIES = floor(
      "berries", "Ваза с ягодами", 1, 70, 1, props(MapColor.COLOR_RED, SoundType.GLASS, 0), 4.0, 0.0, 4.0, 12.0, 19.0, 12.0
   );
   public static final RegistryObject<BlockEntityType<GarlandBlockEntity>> GARLAND = BLOCK_ENTITIES.register(
      "decor_garland",
      () -> Builder.of(GarlandBlockEntity::new, new Block[]{(Block)GARLAND_LIGHTS.get(), (Block)GARLAND_STARS.get(), (Block)GARLAND_TINSEL.get()})
         .build(null)
   );
   public static final RegistryObject<Block> FREE = BLOCKS.register(
      "decor_free",
      () -> new DecorFreeBlock(
         props(MapColor.PLANT, SoundType.GRASS, 0).lightLevel(var0 -> (Integer)var0.getValue(DecorFreeBlock.LIGHT)).dynamicShape().noLootTable()
      )
   );
   public static final RegistryObject<BlockEntityType<DecorFreeBlockEntity>> FREE_CELL = BLOCK_ENTITIES.register(
      "decor_free", () -> Builder.of(DecorFreeBlockEntity::new, new Block[]{(Block)FREE.get()}).build(null)
   );
   public static final RegistryObject<CreativeModeTab> TAB = TABS.register(
      "winter_decor",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.flpv.winter_decor"))
         .icon(() -> SHOWN.get(1).isPresent() ? new ItemStack((ItemLike)SHOWN.get(1).get()) : ItemStack.EMPTY)
         .displayItems((var0, var1) -> {
            for (RegistryObject var3 : SHOWN) {
               if (var3.isPresent()) {
                  var1.accept((ItemLike)var3.get());
               }
            }
         })
         .build()
   );

   private static Properties props(MapColor var0, SoundType var1, int var2) {
      return Properties.of()
         .mapColor(var0)
         .sound(var1)
         .strength(0.3F)
         .noOcclusion()
         .pushReaction(PushReaction.DESTROY)
         .lightLevel(var1x -> var2)
         .isSuffocating((var0x, var1x, var2x) -> false)
         .isViewBlocking((var0x, var1x, var2x) -> false)
         .isRedstoneConductor((var0x, var1x, var2x) -> false)
         .isValidSpawn((var0x, var1x, var2x, var3) -> false);
   }

   private FLPVDecor() {
   }

   private static RegistryObject<Block> item(String var0, String var1, int var2, int var3, RegistryObject<Block> var4) {
      SHOWN.add(ITEMS.register("decor_" + var0, () -> new DecorItem((Block)var4.get(), new net.minecraft.world.item.Item.Properties().stacksTo(16))));
      GOODS.add(new FLPVDecor.Offer("flpv:decor_" + var0, var1, var2, var3));
      return var4;
   }

   private static RegistryObject<Block> floor(String var0, String var1, int var2, int var3, int var4, Properties var5, double... var6) {
      return item(var0, var1, var2, var3, BLOCKS.register("decor_" + var0, () -> new DecorBlock(var5, false, var4, var6)));
   }

   private static RegistryObject<Block> wall(String var0, String var1, int var2, int var3, Properties var4, double... var5) {
      return item(var0, var1, var2, var3, BLOCKS.register("decor_" + var0, () -> new DecorBlock(var4.noCollission(), true, 1, var5)));
   }

   private static RegistryObject<Block> garland(String var0, String var1, int var2, int var3, int var4) {
      return item(
         var0, var1, 2, var2, BLOCKS.register("decor_" + var0, () -> new GarlandBlock(props(MapColor.GOLD, SoundType.CHAIN, var4).noCollission(), var3))
      );
   }

   public static void init(IEventBus var0) {
      BLOCKS.register(var0);
      ITEMS.register(var0);
      BLOCK_ENTITIES.register(var0);
      TABS.register(var0);
   }

   public record Offer(String item, String name, int count, int dollars) {
   }
}
