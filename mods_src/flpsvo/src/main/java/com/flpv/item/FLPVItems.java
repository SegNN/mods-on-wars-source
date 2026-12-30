package com.flpv.item;

import com.flpv.block.FLPVBlocks;
import com.flpv.compat.FpNewArmor;
import com.flpv.config.WalkieTalkieConfig;
import com.flpv.face.SmokeKind;
import com.flpv.optics.OpticItem;
import com.flpv.optics.OpticKind;
import com.flpv.weed.WeedBucketItem;
import com.flpv.weed.WeedGeoBlockItem;
import com.flpv.weed.WeedGeoItem;
import com.flpv.weed.WeedPotItem;
import com.flpv.weed.WeedPrunerItem;
import com.flpv.weed.WeedSeedItem;
import com.flpv.weed.WeedWateringCanItem;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class FLPVItems {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "flpv");
   public static final RegistryObject<Item> WALKIETALKIE = ITEMS.register(
      "walkietalkie", () -> new WalkieTalkieItem(new Properties().stacksTo(1), WalkieTalkieConfig.walkieTalkieRange)
   );
   public static final RegistryObject<Item> HANDCUFFS = ITEMS.register("handcuffs", () -> new HandcuffsItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> MACHETE = ITEMS.register("machete", () -> new FLPVKnifeItem("machete", 3, -2.6F, new Properties().durability(400)));
   public static final RegistryObject<Item> KNIFE = ITEMS.register("knife", () -> new FLPVKnifeItem("knife", 1, -2.0F, new Properties().durability(300)));
   public static final RegistryObject<Item> HANDCUFF_KEY = ITEMS.register("handcuff_key", () -> new HandcuffKeyItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> BINOCULARS = ITEMS.register("binoculars", () -> new OpticItem(OpticKind.BINOCULARS));
   public static final RegistryObject<Item> RANGEFINDER = ITEMS.register("rangefinder", () -> new OpticItem(OpticKind.RANGEFINDER));
   public static final RegistryObject<Item> BERET_BLUE = ITEMS.register("beret_blue", () -> new FLPVBeretItem("beret_blue"));
   public static final RegistryObject<Item> BERET_VP = ITEMS.register("beret_vp", () -> new FLPVBeretItem("beret_vp"));
   public static final RegistryObject<Item> CIGARETTE = ITEMS.register("cigarette", () -> new CigaretteItem(new Properties().stacksTo(20), SmokeKind.CIGARETTE));
   public static final List<RegistryObject<Item>> SMOKES = Arrays.stream(SmokeKind.values())
      .filter(var0 -> !var0.always())
      .map(
         var0 -> ITEMS.register(
            var0.id,
            () -> (Item)(var0.vape() ? new VapeItem(new Properties().durability(10)) : new CigaretteItem(new Properties().stacksTo(var0.pipe ? 1 : 10), var0))
         )
      )
      .toList();
   public static final RegistryObject<Item> GUITAR = ITEMS.register("guitar", () -> new GuitarItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> WEDDING_RING = ITEMS.register("wedding_ring", () -> new WeddingRingItem(new Properties().stacksTo(4)));
   public static final RegistryObject<Item> LIGHTER = ITEMS.register("lighter", () -> new LighterItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> BURN_GREEN = ITEMS.register(
      "burn_green", () -> new EnergyDrinkItem(new Properties().stacksTo(8), EnergyDrinkItem.Kind.GREEN)
   );
   public static final RegistryObject<Item> BURN_YELLOW = ITEMS.register(
      "burn_yellow", () -> new EnergyDrinkItem(new Properties().stacksTo(8), EnergyDrinkItem.Kind.YELLOW)
   );
   public static final RegistryObject<Item> BANDAGE = ITEMS.register("bandage", () -> new MedicalItem(new Properties().stacksTo(20), false));
   public static final RegistryObject<Item> MEDKIT = ITEMS.register("medkit", () -> new MedicalItem(new Properties().durability(3), true));
   public static final RegistryObject<Item> SHOVEL = ITEMS.register("shovel", () -> new FLPVShovelItem(new Properties().durability(500)));
   public static final RegistryObject<Item> PICKAXE = ITEMS.register("pickaxe", () -> new FLPVPickaxeItem(new Properties().durability(500)));
   public static final RegistryObject<Item> LUMBER_AXE = ITEMS.register("lumber_axe", () -> new FLPVAxeItem(new Properties().durability(500)));
   public static final RegistryObject<Item> LOCKPICK = ITEMS.register("lockpick", () -> new LockpickItem(new Properties().durability(5)));
   public static final RegistryObject<Item> SHORT_DRY_GRASS = ITEMS.register(
      "short_dry_grass", () -> new BlockItem((Block)FLPVBlocks.SHORT_DRY_GRASS.get(), new Properties())
   );
   public static final RegistryObject<Item> TALL_DRY_GRASS = ITEMS.register(
      "tall_dry_grass", () -> new BlockItem((Block)FLPVBlocks.TALL_DRY_GRASS.get(), new Properties())
   );
   public static final RegistryObject<Item> SPEAKER = ITEMS.register("speaker", () -> new BlockItem((Block)FLPVBlocks.SPEAKER.get(), new Properties()));
   public static final RegistryObject<Item> MAIN_TENT = ITEMS.register("main_tent", () -> new BlockItem((Block)FLPVBlocks.MAIN_TENT.get(), new Properties()));
   public static final RegistryObject<Item> GARAGE_TERMINAL = ITEMS.register(
      "garageterminal", () -> new BlockItem((Block)FLPVBlocks.GARAGE_TERMINAL.get(), new Properties())
   );
   public static final RegistryObject<Item> WEAPON_CASE = ITEMS.register("weapon_case", () -> new Item(new Properties().stacksTo(64)));
   public static final RegistryObject<Item> KNIFE_CASE = ITEMS.register("knife_case", () -> new Item(new Properties().stacksTo(64)));
   public static final RegistryObject<Item> ATTACHMENT_CASE = ITEMS.register("attachment_case", () -> new Item(new Properties().stacksTo(64)));
   public static final RegistryObject<Item> VEHICLE_ATTACHMENT_CASE = ITEMS.register("vehicle_attachment_case", () -> new Item(new Properties().stacksTo(64)));
   public static final RegistryObject<Item> SECONDARY_WEAPON_CASE = ITEMS.register("secondary_weapon_case", () -> new Item(new Properties().stacksTo(64)));
   public static final RegistryObject<Item> WEED_POT = ITEMS.register("weed_pot", () -> new WeedPotItem((Block)FLPVBlocks.WEED_POT.get(), new Properties()));
   public static final RegistryObject<Item> WEED_TABLE = ITEMS.register(
      "weed_table", () -> new WeedGeoBlockItem((Block)FLPVBlocks.WEED_TABLE.get(), new Properties(), "weed_table", Set.of())
   );
   public static final RegistryObject<Item> WEED_SEED = ITEMS.register("weed_seed", () -> new WeedSeedItem(new Properties()));
   public static final RegistryObject<Item> WEED_WATERING_CAN = ITEMS.register("weed_watering_can", () -> new WeedWateringCanItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> WEED_BUCKET = ITEMS.register("weed_bucket", () -> new WeedBucketItem(new Properties().stacksTo(1)));
   public static final RegistryObject<Item> WEED_PRUNER = ITEMS.register("weed_pruner", () -> new WeedPrunerItem(new Properties().durability(100)));
   public static final RegistryObject<Item> WEED_BUD = ITEMS.register("weed_bud", () -> new WeedGeoItem(new Properties(), "weed_bud"));
   public static final RegistryObject<Item> WEED_ZIPBAG = ITEMS.register(
      "weed_zipbag", () -> new WeedGeoItem(new Properties(), "weed_zipbag", var0 -> Set.of("weed"))
   );
   public static final RegistryObject<Item> WEED_ZIPBAG_FULL = ITEMS.register("weed_zipbag_full", () -> new WeedGeoItem(new Properties(), "weed_zipbag"));
   public static final RegistryObject<Item> WEED_TAPE_BLACK = ITEMS.register(
      "weed_tape_black", () -> new WeedGeoItem(new Properties().durability(35), "weed_tape_black")
   );
   public static final RegistryObject<Item> WEED_TAPE_ORANGE = ITEMS.register(
      "weed_tape_orange", () -> new WeedGeoItem(new Properties().durability(35), "weed_tape_orange")
   );
   public static final RegistryObject<Item> WEED_STASH = ITEMS.register(
      "weed_stash",
      () -> new WeedGeoItem(new Properties(), "weed_stash", var0 -> var0.hasTag() && var0.getTag().getBoolean("Cocoon") ? Set.of("bands") : Set.of())
   );
   public static final RegistryObject<Item> JOINT = ITEMS.register("joint", () -> new CigaretteItem(new Properties().stacksTo(20), SmokeKind.JOINT));
   public static final RegistryObject<Item> TOBACCO_SEED = ITEMS.register("tobacco_seed", () -> new WeedSeedItem(new Properties()));
   public static final RegistryObject<Item> TOBACCO_LEAF = ITEMS.register("tobacco_leaf", () -> new WeedGeoItem(new Properties(), "tobacco_leaf"));
   public static final RegistryObject<Item> PIPE_BLANK = ITEMS.register("pipe_blank", () -> new WeedGeoItem(new Properties().stacksTo(16), "pipe_blank"));
   public static final RegistryObject<Item> NICOTINE = ITEMS.register("nicotine", () -> new WeedGeoItem(new Properties().stacksTo(16), "nicotine"));
   public static final RegistryObject<Item> S40_SIREN = ITEMS.register("s40_siren", () -> new BlockItem((Block)FLPVBlocks.S40_SIREN.get(), new Properties()));
   public static final RegistryObject<Item> SIREN_PANEL = ITEMS.register(
      "siren_panel", () -> new BlockItem((Block)FLPVBlocks.SIREN_PANEL.get(), new Properties())
   );
   public static final RegistryObject<Item> WARDROBE = ITEMS.register(
      "wardrobe", () -> new DoubleHighBlockItem((Block)FLPVBlocks.WARDROBE.get(), new Properties())
   );
   public static final DeferredRegister<Item> MTS_ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "mts");
   public static final RegistryObject<Item> MTS_SCREWDRIVER = MTS_ITEMS.register("mts.screwdriver", () -> new Item(new Properties()));

   public static void register(IEventBus var0) {
      ITEMS.register(var0);
      MTS_ITEMS.register(var0);
      if (ModList.get().isLoaded("fracturepoint")) {
         FpNewArmor.register(var0);
      }
   }
}
